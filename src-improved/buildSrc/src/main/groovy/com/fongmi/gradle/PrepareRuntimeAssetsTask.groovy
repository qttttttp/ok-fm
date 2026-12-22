package com.fongmi.gradle

import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.HexFormat
import java.util.UUID

/**
 * 离线释放：按固定的运行时目录（assets/runtime/catalog.json）下载官方 FongMi 模块 APK，
 * 校验 sha256 与大小后放入生成的 assets 目录（runtime/<versionCode>-runtime-<id>-<abi>.apk），
 * 由 AGP 合并进主 APK。构建时可单独排除 newpipe / bdj（见 BUNDLED_MODULES）。
 * 下载结果先进入项目级共享缓存（cacheDirectory），各 flavor/variant 的生成目录只做复制，
 * 因此一次构建（两套 flavor × 多个 ABI 分批）只下载一遍。
 */
@CacheableTask
abstract class PrepareRuntimeAssetsTask extends DefaultTask {

    static final List<String> BUNDLED_MODULES = ['python', 'nodejs', 'quickjs', 'thunder', 'mpv', 'ocr', 'silero'].asImmutable()
    static final int MAX_REDIRECTS = 5
    static final int ATTEMPTS = 3

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getCatalogFile()

    @Input
    abstract ListProperty<String> getAbis()

    @Input
    abstract Property<Boolean> getBundleEnabled()

    @Internal
    abstract DirectoryProperty getCacheDirectory()

    @OutputDirectory
    abstract DirectoryProperty getOutputDirectory()

    @TaskAction
    void prepare() {
        File output = outputDirectory.get().asFile
        if (output.exists()) output.deleteDir()
        File runtime = new File(output, 'runtime')
        if (!runtime.mkdirs() && !runtime.isDirectory()) throw new GradleException("Unable to create ${runtime}")
        if (!bundleEnabled.get()) {
            logger.lifecycle('Runtime module bundling disabled (tvRuntimeBundle=false)')
            return
        }
        File cache = cacheDirectory.get().asFile
        if (!cache.isDirectory() && !cache.mkdirs()) throw new GradleException("Unable to create ${cache}")
        def catalog = new JsonSlurper().parse(catalogFile.get().asFile)
        if (!(catalog instanceof Map) || catalog.schema != 1 || !(catalog.modules instanceof List)) throw new GradleException('Unsupported runtime catalog')
        List<String> abis = abis.get()
        Set<String> expected = [] as Set
        BUNDLED_MODULES.each { id -> abis.each { abi -> expected << "${id}@${abi}".toString() } }
        Set<String> prepared = [] as Set
        catalog.modules.each { module ->
            String id = module?.id?.toString()
            if (id == null || !(id in BUNDLED_MODULES)) return
            if (!(module.artifacts instanceof List)) throw new GradleException("Invalid runtime catalog module ${id}")
            long code = (module.versionCode as Number).longValue()
            module.artifacts.each { artifact ->
                String abi = artifact?.abi?.toString()
                if (abi == null || !(abi in abis)) return
                long size = (artifact.size as Number).longValue()
                String sha256 = artifact.sha256.toString().toLowerCase()
                String url = artifact.url.toString()
                String name = "${code}-runtime-${id}-${abi.replace('-', '_')}.apk"
                File cached = new File(cache, name)
                if (!isValid(cached, size, sha256)) download(url, cached, size, sha256)
                File target = new File(runtime, name)
                Files.copy(cached.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
                prepared << "${id}@${abi}".toString()
                logger.lifecycle("Runtime asset ready: runtime/${name} (${target.length()} bytes)")
            }
        }
        Set<String> missing = expected - prepared
        if (!missing.isEmpty()) throw new GradleException("Runtime catalog is missing bundled modules: ${missing.join(', ')}")
        logger.lifecycle("Prepared ${prepared.size()} runtime module APK(s) for ${abis.join(', ')} in ${runtime}")
    }

    // 注意：这些辅助方法必须是 public（不能写 private）。TaskAction 里的闭包调用会走 Gradle
    // 装饰过的 Task 的动态分派（AbstractDynamicObject），它只解析 public 方法，private 方法会抛
    // MissingMethodException（build_log_15 里的 "Could not find method isValid()"）。
    static boolean isValid(File file, long size, String sha256) {
        if (!file.isFile() || file.length() != size) return false
        try {
            return sha256.equals(digest(file))
        } catch (IOException ignored) {
            return false
        }
    }

    static String digest(File file) {
        MessageDigest digest = MessageDigest.getInstance('SHA-256')
        file.withInputStream { input ->
            byte[] buffer = new byte[64 * 1024]
            int read
            while ((read = input.read(buffer)) != -1) digest.update(buffer, 0, read)
        }
        return HexFormat.of().formatHex(digest.digest())
    }

    void download(String url, File target, long size, String sha256) {
        File temp = new File(target.parentFile, target.name + '.' + UUID.randomUUID() + '.part')
        GradleException failure = null
        for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
            try {
                if (temp.exists()) temp.delete()
                logger.lifecycle("Downloading ${url} (attempt ${attempt}/${ATTEMPTS})")
                HttpURLConnection connection = open(url)
                try {
                    int status = connection.responseCode
                    if (status != HttpURLConnection.HTTP_OK) throw new IOException("HTTP ${status}")
                    long total = connection.contentLengthLong
                    if (total > 0 && total != size) throw new IOException("Unexpected size ${total} (expected ${size})")
                    InputStream input = connection.inputStream
                    try {
                        temp.withOutputStream { output ->
                            byte[] buffer = new byte[64 * 1024]
                            int read
                            while ((read = input.read(buffer)) != -1) output.write(buffer, 0, read)
                        }
                    } finally {
                        input.close()
                    }
                } finally {
                    connection.disconnect()
                }
                if (!isValid(temp, size, sha256)) throw new IOException("Checksum or size mismatch")
                if (target.exists() && !target.delete()) throw new IOException("Unable to replace ${target}")
                if (!temp.renameTo(target)) throw new IOException("Unable to move ${temp} to ${target}")
                return
            } catch (IOException e) {
                failure = new GradleException("Unable to download runtime module ${url}: ${e.message}", e)
                if (temp.exists()) temp.delete()
                if (attempt < ATTEMPTS) Thread.sleep(2000L * attempt)
            }
        }
        throw failure
    }

    static HttpURLConnection open(String url) {
        String current = url
        for (int i = 0; i <= MAX_REDIRECTS; i++) {
            HttpURLConnection connection = (HttpURLConnection) new URL(current).openConnection()
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 30000
            connection.readTimeout = 120000
            connection.setRequestProperty('User-Agent', 'ok-tv-runtime-bundler')
            int status = connection.responseCode
            if (status == 301 || status == 302 || status == 303 || status == 307 || status == 308) {
                String location = connection.getHeaderField('Location')
                connection.disconnect()
                if (location == null || location.isEmpty()) throw new IOException("Redirect without location for ${current}")
                current = new URL(new URL(current), location).toString()
                continue
            }
            return connection
        }
        throw new IOException("Too many redirects for ${url}")
    }
}
