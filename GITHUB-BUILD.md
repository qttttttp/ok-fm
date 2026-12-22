# 在 GitHub 上同时构建「原版」「原版改进」「Android 4.4 兼容」三份 OK影视

一次 workflow 跑完，产出三组 APK：

| 产物 | 来源 | minSdk | Java | 用途 |
|---|---|---|---|---|
| `clean-*.apk` | 上游纯净源码，**不打补丁** | 24 | 21 | 对照组 / Android 7.0+ 原版 |
| `improved-*.apk` | 上游原版 + 原版改进补丁 0011–0013 | 24 | 21 | Android 7.0+ 原版改进版（触摸滑动不回弹、按钮单击触发、模块签名校验修复、7 个模块离线释放） |
| `patched-*.apk` | 上游原版 + Android 4.4 兼容补丁 0001–0010 | 19 | 17 | Android 4.4 可用版（**不含** 0011–0013 改进） |

三组同构建、同签名、同 flavor、同 ABI，方便直接对比差异。**两组补丁互不叠加**：`kitkat`（0001–0010）只进 `src-patched/`（4.4 版），`improved`（0011–0013）只进 `src-improved/`（原版改进版），二者都以 `src-clean/` 上游原版为基线。

---

## 一、交付包里有什么

```
ok-tv-build-both.zip
├── .github/workflows/build-both.yml        # 三构建 + 发布工作流（build 17 步 + release 4 步）
├── patches/
│   ├── kitkat/                              # Android 4.4 兼容补丁（只用于 src-patched）
│   │   ├── 0001-android4-kitkat-full-support.patch    # 41 文件 +819 −151
│   │   ├── 0002-landscape-row-clipping.patch          #  6 文件 +177  −17
│   │   ├── 0003-api19-parse-and-play-fixes.patch      #  3 文件  TLS 1.2 / GCM 回退 / Glide 内存
│   │   ├── 0004-enable-multidex-for-desugared-libs.patch  #  5 文件  库模块补 multiDexEnabled
│   │   ├── 0005-downgraded-dependency-api-fixes.patch    #  5 文件  降级依赖的 API 等价改写（修 8 个编译错）
│   │   ├── 0006-restore-imports-after-dependency-downgrade.patch  # 4 文件 恢复误删 import（修 7 个编译错）
│   │   ├── 0007-app-module-api-compat-fixes.patch        # 17 文件 app 模块 38 个错误的兼容改写（修 37 个编译错）
│   │   ├── 0008-artwork-loader-no-builder.patch          #  1 文件 补 0007 遗漏：media3 1.4.1 的 DataSourceBitmapLoader 无 Builder（修 1 个编译错）
│   │   ├── 0009-vector-drawable-literal-colors.patch      # 111 文件 vector drawable 资源引用改字面量（修 minSdk19 构建期 PNG 生成报错 + 避免图标被渲染成黑块）
│   │   └── 0010-scan-activity-barcode-callback.patch      #  1 文件 补 zxing 3.6.0 的 BarcodeCallback.possibleResultPoints 抽象方法（修 1 个编译错）
│   └── improved/                            # 原版改进补丁（只用于 src-improved，不用于 4.4 版）
│       ├── 0011-leanback-touch-and-single-tap.patch       # 53 文件 leanback 触摸滑动不回弹（自定义网格 + 布局换类）与去掉 focusableInTouchMode（按钮单击即触发）
│       ├── 0012-runtime-module-official-signer.patch      #  1 文件 运行时模块签名校验额外信任官方 FongMi 证书（修 100% 后 Invalid runtime signer）
│       └── 0013-offline-runtime-modules.patch             #  4 文件 7 个运行时模块 APK 随包预置，点安装时离线释放（不联网下载、仍走系统安装器）
├── GITHUB-BUILD.md                          # 本文件
├── ANDROID4-SUPPORT.md                      # 安卓4 改造总说明
├── ANDROID4-FEATURE-IMPACT.md               # 改造对解析能力的影响（哪些源能用/不能用）
├── COMPARE-2.5.0.md                         # 与老专版「安卓4.x-OK影视-2.5.0」的逐项差异对照
├── src-clean/                               # 精简上游原版源码树（11M，不打补丁）
├── src-improved/                            # 原版 + patches/improved（0011–0013）的源码树（11M）
└── src-patched/                             # 原版 + patches/kitkat（0001–0010）的源码树（11M，Android 4.4 版）
```

`src-patched/` 与 `src-clean/` 差 **177 个条目**（`diff -rq` 口径，含 `Only in` 的增删条目；校验时带 `--exclude=.gitignore`，兼容源码树里残留的 `.gitignore`）。注意不是 41+6+3+5+5+4+17+1+111+1=194 —— 有大量重叠：补丁 0003（3 文件）、0004（5 个 build.gradle）、0005 的 `OkHttp.java`、0006 的 3 个 `Timeshift*.java`、0007 的 `TimeshiftPlayback.java`/`PlaybackRegionObserver.java`/`PlaybackPreparationTimeout.java`/`SeekKeyDispatcher.java`/`TimeshiftSession.java`/`ForwardingSimpleBasePlayer.java`/`ArtworkBitmapLoader.java`/`gradle/libs.versions.toml`/`app/build.gradle` 都已被前序补丁改过，同一个文件只计一次。新增差异来自：0005 另外 4 个 Java 文件（Json/Net/OkProxySelector/ProxyRedirectInterceptor）、0006 的 `ConfigDao.java`、0007 首次触碰的文件（`PermissionUtil.java`/`ModuleUtil.java`/`ModuleActivity.java`/`ModuleFragment.java`/`BaseSideSheetDialog.java`/`CustomWallView.java`/`AppDatabase.java`），以及 0001 把 `Timeshift*.java` 从 `com.fongmi.android.tv.player` 搬进 `androidx.media3.common` 产生的 1 条 `Only in`（`java: androidx`）+ 3 条 `Only in`（`player: TimeshiftXxx.java`）+ 0001 新增 drawable 的 1 条 `Only in`（`res/drawable: ic_browse_keep_filled.xml`）。补丁 0009 改的 111 个 vector drawable 里，`ic_browse_keep_filled.xml` 已是上述 `Only in` 条目，所以只净增 110 条（5 条 `Only in` + 171 条 `Files ... differ` = 176）。补丁 0010 只改 `ScanActivity.java`，该文件之前未被任何补丁触碰，净增 1 条 `Files ... differ` → **177**（5 条 `Only in` + 172 条 `Files ... differ`）。

`src-improved/` 与 `src-clean/` 差 **58 个条目**（2 条 `Only in` + 56 条 `Files ... differ`）：0011 改 53 个文件（48 个 leanback 布局 + `styles.xml` + `CustomVerticalGridView.java` + `CustomLiveListView.java` + `activity_home.xml` + `activity_file.xml`，相对原版全部 differ → 53）；0012 改 `RuntimeModule.java`（+1）；0013 改 `app/build.gradle`（+1）、`RuntimeInstaller.java`（+1），并新增 `buildSrc/.../PrepareRuntimeAssetsTask.groovy` 与 `app/src/main/assets/runtime/` 目录（`Only in` +2）→ 53+1+1+1+2 = **58**。

> 注意：早先的版本把 0011–0013 叠加在 4.4 patched 树上（两树差异 232、patched 内置模块）。现已按「改进补丁只针对原版」拆开：4.4 版只剩 0001–0010（差异回到 177、不预置模块），原版改进单独成 `improved-*` 产物（差异 58）。

### 精简包里删了什么、为什么安全

参与构建的只有这 10 个：

```
app/  catvod/  hook/  tvbus/  buildSrc/  gradle/  + 根级 settings.gradle / build.gradle / gradle.properties / gradlew*
```

删掉的（体积 130M → 11M）：`nodejs/`(88M)、`other/`(14M)、`thunder/`(12M)、`quickjs/`、`runtime/`、`website/`、`newpipe/`、`.git/`。

删掉不影响构建，依据是 `settings.gradle` 里只有 4 个 include：

```gradle
include ':app'
include ':catvod'
include ':hook'      # 仅 patched 树有
include ':tvbus'     # 仅 patched 树有
```

`nodejs` 等模块的引用全部是**运行时动态加载**（`RuntimeModule.java`、`ModuleViewModel.java`），不是编译期依赖，所以 `assembleRelease` 不会触碰它们。

`app/src` 里一个 `.so` 都没有，原生库全部来自依赖 AAR，也用不到 NDK。

> 保留 `chaquo/build.gradle`、`nodejs/build.gradle`、`quickjs/build.gradle`、`runtime/build.gradle`、`thunder/build.gradle` 这 5 个**单文件**（不是整个目录）—— 因为补丁 0001 要改它们。删了会让 `git apply` 报 `No such file or directory`。已实测：补齐后五个补丁 `--check` 与 `apply` 全部 exit 0。

---

## 二、硬约束表（踩了必挂）

| 项 | 要求 | 依据 |
|---|---|---|
| 源码分支 | `FongMi/TV` 的 **`release`** | 补丁基线 `versionCode 594` / `5.9.4`；`fongmi` 分支是 595 / 5.9.5，结构不同 |
| **JDK** | **21** | clean / improved 树 `sourceCompatibility VERSION_21` + `gradle-daemon-jvm.properties: toolchainVersion=21`；patched（4.4）树被补丁降到 17。用 21 能同时满足三边 |
| compileSdk / targetSdk | **37** | `gradle/libs.versions.toml` |
| buildTools | **37.0.0** | 同上，stable 通道 |
| `material` | **1.14.0** | `libs.versions.toml` 现值（旧文档写的 1.11.0 已过时） |
| Gradle wrapper | **9.9.4** | `gradle-wrapper.properties` |
| AGP | **9.5.3** | `libs.versions.toml` |
| `local.properties` | **必须存在** | `app/build.gradle:10` 用 `rootProject.file(...).withInputStream` 无条件读，缺文件在配置阶段抛 `FileNotFoundException` |
| 签名 | 必须有 keystore | `debug` 和 `release` 都指向 `signingConfigs.release`；字段名是 `storeFile`/`keyAlias`/`storePassword` |
| 补丁顺序（4.4 版） | `patches/kitkat/`：0001 → 0002 → … → 0010，应用到上游原版 | 后一个补丁的上下文依赖前一个改完的结果，顺序错会 `patch does not apply`；这组只用于 `src-patched/`（`patched-*.apk`），**不包含** 0011–0013 |
| 补丁顺序（原版改进） | `patches/improved/`：0011 → 0012 → 0013，应用到上游原版 | 这组只用于 `src-improved/`（`improved-*.apk`），与 kitkat 组互不叠加；已实测 0011–0013 直接 `git apply --check` 到纯上游通过 |
| 离线模块开关（可选） | `-PtvRuntimeBundleAbi=arm64-v8a,armeabi-v7a`（默认两个都打）、`-PtvRuntimeBundle=false`（关闭预置，回到联网下载） | `improved` 树（含 0013）的 `app/build.gradle` 注册 `PrepareRuntimeAssetsTask`，按 `src/main/assets/runtime/catalog.json` 下载校验 7 个模块 APK 并放进生成 assets；CI 已对 improved 按 ABI 分两轮调用，各自只带本机架构的模块。4.4 patched 树不含此任务 |
| 补丁工具 | `git apply` | 要零 fuzz、零 `.rej`。实测在**非 git 仓库**目录下也能正常用 |

### Android SDK 的两个坑（上一份日志就死在这）

**坑 1：`tools` 包不存在**

`android-actions/setup-android@v3` 默认装 `tools platform-tools`，而 `tools` 在新版仓库（`repository2-3.xml`）里**已经没有了**，报：

```
Warning: Failed to find package 'tools'
Error: ... failed with exit code 1
```

本工作流**不用这个 action**，直接用 runner 自带的 `sdkmanager`。

**坑 2：`platforms;android-37` 不存在**

仓库里 API 37 的目录名是 `android-37.0` / `android-37.1` / `android-37.2` / `android-37.2-beta1~3` / `android-37.2-ext25`，**没有裸 `android-37`**。

工作流按 `android-37` → `android-37.0` → `android-37.1` → `android-37.2` 顺序尝试，装到哪个就把哪个软链成 `android-37`：

```bash
ln -sfn "$BASE/platforms/$INSTALLED" "$BASE/platforms/android-37"
```

AGP 9 认数字形式的目录名（`SdkUtilsKt` 的报错文案里 `android-36.2` 这类就是合法格式），所以软链后能正常解析 `compileSdk 37`。

---

## 三、怎么用

### 步骤 1：建空仓库

1. 打开 `https://github.com/new`
2. 名字随意，例如 `ok-tv-both`
3. **不要**勾 README、不要选模板，保持全空
4. 创建

不要 Fork 上游：`release` 分支不会跟着 Fork 过来，`fongmi` 分支自身也不自洽。

### 步骤 2：把包推上去

解压 `ok-tv-build-both.zip`，在该目录执行：

```bash
cd /path/to/解压出来的目录

git init
git add .github patches src-clean src-improved src-patched GITHUB-BUILD.md
git commit -m "Build clean, improved and patched variants"
git branch -M main
git remote add origin https://github.com/<你的用户名>/ok-tv-both.git
git push -u origin main
```

> `.github` 是点开头目录，Windows 资源管理器默认隐藏。用 `git add .github` 显式加，别 `git add .` 就以为加上了。

> **如果仓库之前推过旧版**：重新上传/解压覆盖不会删除旧文件。请先删掉旧仓库里残留的 `.github/workflows/android.yml`（旧版单变体工作流）、`patches/` 根目录下的扁平 `*.patch`（旧结构），以及旧 `src-patched/` 里 0013 留下的 `buildSrc/src/main/groovy/com/fongmi/gradle/PrepareRuntimeAssetsTask.groovy` 与 `app/src/main/assets/runtime/`（新结构里 4.4 版不该有）。最稳妥的做法是清空仓库后直接推新版 zip 解压出来的全部内容。

**只想放补丁、不带源码？** 也行，只 add `.github patches GITHUB-BUILD.md` 即可。工作流发现没有完整的 `src-clean/` 会按**固定快照提交** `9d41f2e0c803c1ebf03e5b1fb6f9b0dd9245ac50` 拉上游（先 `git fetch --depth 1 origin <sha>`，失败再走 codeload tarball）；随后 `src-patched/` 缺失就用 build-clean 依次打 `patches/kitkat/*.patch`（0001–0010），`src-improved/` 缺失就用 build-clean 依次打 `patches/improved/*.patch`（0011–0013）。不能拉 `release` HEAD，上游 2026-12-21 已前进到 `633bc82a`（多了 newpipe/other/scripts/website、改了 `app/build.gradle`/`OkHttpStreamClient`/`SocketHttpStreamServer`/`libs.versions.toml`），0001 会 4 个 hunk 全部 apply failed。

### 步骤 3：配签名（公开分发时必配，仅自用可选）

不配也能出包：现场生成 `ci123456` 密码的自签 keystore。缺点是包签名每次构建都随机，**覆盖安装旧版会失败**（`INSTALL_FAILED_UPDATE_INCOMPATIBLE`）。如果要发布给别人下载，必须配固定 keystore。

配真签名：`Settings` → `Secrets and variables` → `Actions` → `New repository secret`

| Secret | 值 |
|---|---|
| `KEYSTORE_BASE64` | `my.jks` 的 base64（**不要换行**） |
| `KEYSTORE_PASSWORD` | storePassword |
| `KEYSTORE_ALIAS` | 可选，默认 `ci` |

转 base64：

```bash
# Linux / macOS
base64 -w0 my.jks > my.jks.b64

# Windows PowerShell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("my.jks")) | Set-Content -NoNewline my.jks.b64
```

### 步骤 4：触发

仓库页 → **Actions** → 左侧 **Build All Variants (clean + improved + patched)** → **Run workflow**

- `flavors`：`leanback,mobile`（默认，电视+手机都出）
- `build_type`：`release`（默认）或 `debug`
- `release_tag`：要发 Release 时填 `v1.0.0` 这类标签（留空只构建不发布）

push 到 `main` 会自动触发（只构建不发布）；推送 `v*` 标签（`git push origin v1.0.0`）或 `release_tag` 非空时会额外发布 Release。

### 步骤 5：看日志确认关键点

**① 「核对三份源码版本」应打出：**

```
===== build-clean =====
versionCode 594
versionName "5.9.4"
minSdk = "24"
compileSdk = "37"
sourceCompatibility JavaVersion.VERSION_21
===== build-improved =====
versionCode 594
versionName "5.9.4"
minSdk = "24"
compileSdk = "37"
sourceCompatibility JavaVersion.VERSION_21
===== build-patched =====
versionCode 594
versionName "5.9.4"
minSdk = "19"
compileSdk = "37"
sourceCompatibility JavaVersion.VERSION_17
===== clean ↔ patched 差异条目数 = 177（期望 177）=====
===== clean ↔ improved 差异条目数 = 58（期望 58）=====
clean.minSdk=24  improved.minSdk=24  patched.minSdk=19
```

打出 `595` / `5.9.5` 说明分支错了，立刻停。
差异数不是 177 / 58 说明补丁没打全或打重了（软告警，补丁漏应用的硬拦截在 `git apply` 那步）：177 是 4.4 树相对原版（kitkat 0001–0010），58 是原版改进树相对原版（improved 0011–0013）；两棵树各自独立从原版出发，没有哪棵同时含两组补丁。
这一步有硬校验：`minSdk` 不是 24/24/19 会直接 `exit 1`；improved 树必须含 0013 的离线模块 catalog 与 `PrepareRuntimeAssetsTask`、4.4 patched 树必须**不含**它们，否则 `exit 1`。

**② 若走「不带源码、现场打补丁」路线，两个准备步骤应分别打出：**

```
补丁目录 ../patches/kitkat（Android 4.4 兼容补丁 0001–0010），共 10 个
>>> git apply --check 0001-android4-kitkat-full-support.patch
>>> git apply 0001-android4-kitkat-full-support.patch
>>> git apply --check 0002-landscape-row-clipping.patch
>>> git apply 0002-landscape-row-clipping.patch
...（0003 ~ 0009 同格式）...
>>> git apply --check 0010-scan-activity-barcode-callback.patch
>>> git apply 0010-scan-activity-barcode-callback.patch
=== 检查残留 ===
全部补丁应用完成，无残留
```

```
补丁目录 ../patches/improved（原版改进补丁 0011–0013），共 3 个
>>> git apply --check 0011-leanback-touch-and-single-tap.patch
>>> git apply 0011-leanback-touch-and-single-tap.patch
>>> git apply --check 0012-runtime-module-official-signer.patch
>>> git apply 0012-runtime-module-official-signer.patch
>>> git apply --check 0013-offline-runtime-modules.patch
>>> git apply 0013-offline-runtime-modules.patch
=== 检查残留 ===
全部补丁应用完成，无残留
```

两组各自按编号顺序应用。kitkat 组内部有依赖：0002 改的是 0001 之后的内容；0004 的上下文依赖 0001 已经改过 `catvod/hook/...` 的 `compileOptions` 段，顺序错了会 `patch does not apply`。improved 组的 0011（只动 leanback 资源/自定义 View）、0012（只动 `RuntimeModule.java`）、0013（只动 `RuntimeInstaller.java`/`app/build.gradle` 并新增构建任务与内置 catalog）互不重叠，且与 kitkat 组无交集，已实测直接 `git apply --check` 到纯上游 `src-clean` 全部通过。

### 步骤 6：下载

**Actions** → 本次运行 → 页面底部 **Artifacts**，三个独立包：

| Artifact | 内容 |
|---|---|
| `apk-clean-<运行号>` | `clean-leanback-arm64_v8a.apk`、`clean-leanback-armeabi_v7a.apk`、`clean-mobile-arm64_v8a.apk`、`clean-mobile-armeabi_v7a.apk` |
| `apk-improved-<运行号>` | 同上，前缀为 `improved-`（原版改进，内置 7 个运行时模块） |
| `apk-patched-<运行号>` | 同上，前缀为 `patched-`（Android 4.4 兼容，无内置模块） |

文件名规则来自 `buildSrc/.../AbiApkPackaging.groovy` 的 `hostFileName()`：

```groovy
release -> "${device}-${abi.replace('-', '_')}.apk"    // leanback-arm64_v8a.apk
debug   -> "app-${device}-${abi}-${buildType}.apk"
```

`splits.abi` 里 `universalApk = false`，一次 `assemble<Flavor><Type>` 会同时出 arm64-v8a 和 armeabi-v7a 两个包，不用按 ABI 分别调用。

> **improved 树的编译（含 0013 离线释放）**：为了把 7 个离线模块按 ABI 塞进各自 APK，`编译 improved` 步骤会对同一组 `assemble<Flavor><Type>` 任务跑两轮，分别加 `-PtvRuntimeBundleAbi=arm64-v8a` 与 `-PtvRuntimeBundleAbi=armeabi-v7a`；每轮只把本次 ABI 对应的产物暂存到 `improved-stage/`（另一 ABI 的 split APK 也会生成，但里面带的是本次预置架构的模块，不能发布）。第二轮会复用第一轮已编译的类，只重跑资源合并与打包签名。`PrepareRuntimeAssetsTask` 的下载结果缓存在 `app/build/runtime-cache/`，同一轮构建的两个 flavor 共享，不重复下载（7 个模块单 ABI：armeabi-v7a 约 130.4MB、arm64-v8a 约 162.7MB，两 ABI 合计约 293MB）。clean 与 patched（4.4 版）都不预置模块，各只跑一轮构建。improved 的 arm64 包因内置模块比 clean 大约多 163MB、armv7 包大约多 130MB；patched（4.4 版）体积与 clean 相近。

### 步骤 7（可选）：发布到 GitHub Releases，公开下载

Artifacts 要登录 GitHub 才能下、30 天过期。要让别人直接点链接下载，工作流自带发布 job：

**两种触发方式（任一）**

1. **推标签**（推荐，规范版本号）：
   ```bash
   git tag v1.0.0
   git push origin v1.0.0
   ```
2. **手动**：Actions → Run workflow → `build_type` 选 `release` → `release_tag` 填 `v1.0.0`（不填就只构建不发布）。

构建成功（clean + improved + patched 都过）后，`release` job 自动：
- 下载本次全部 APK（`patched-*.apk` ×4、`improved-*.apk` ×4 与 `clean-*.apk` ×4，共 12 个）；
- 生成 Release 说明（三组包的适用范围、文件大小、SHA-256、签名证书 SHA-256、GPLv3 源码说明、当前运行链接）；
- 创建 Release `v1.0.0` 并挂上所有 APK；**同名 Release 已存在时改为覆盖上传产物并更新说明**（可安全重跑）。

之后任何人访问 `https://github.com/<用户名>/<仓库>/releases` 即可免登录直接下载。

**发布前必须做的两件事**

| 项 | 要求 |
|---|---|
| 仓库可见性 | 仓库需为 **Public**，Release 才对所有人可见可下。私有仓库的 Release 只有有权限的人能看 |
| 固定签名 | 配好 `KEYSTORE_BASE64` / `KEYSTORE_PASSWORD` / `KEYSTORE_ALIAS` 三个 Secrets。不配也能发，但每次构建都是随机自签，**签名不同用户无法覆盖安装**，Release 说明里也会打警告 |

**GPLv3 义务**：上游源码 `LICENSE.md` 是 GPLv3，发布修改版 APK 属于分发，必须同时提供对应完整源码。本仓库里的 `src-patched/`（原版 + `patches/kitkat/`）+ `src-improved/`（原版 + `patches/improved/`）+ `src-clean/`（原版，连同固定上游提交 `9d41f2e0…`）就是对应源码，Release 说明里已自动写明这一点——别把源码树从仓库删掉只留 APK。

**权限**：构建 job 仍是 `contents: read`，只有 `release` job 申请 `contents: write`。若 Actions 里报 `403 Resource not accessible by integration`，到仓库 **Settings → Actions → General → Workflow permissions** 勾上 **Read and write permissions** 再重跑。

**只构建不发布的情况**：push `main`、pull_request、`build_type=debug`、`release_tag` 留空、或任一构建 job 失败——`release` job 都不会运行。

---

## 四、失败对照表

| 现象 | 原因 | 处理 |
|---|---|---|
| **第 6 步报 `build-clean/gradle/libs.versions.toml: No such file or directory` / `build-clean/settings.gradle: No such file or directory`，一次都没编译** | 仓库里 `src-clean/` **结构不完整**：有 `app/build.gradle` 但没有 `settings.gradle`、`gradle/libs.versions.toml`、`gradle.properties`。旧工作流只判 `-f src-clean/app/build.gradle` 就认定「自带可用」，于是复制了一份残树 | 已改为**结构完整性检查**（7 个关键文件全在才用本地树），缺任意一个就自动回退到从上游固定快照提交拉取。**根因是上游自带的 `src-clean/.gitignore` 里 `*.properties` 规则会把 `gradle.properties`、`gradle/wrapper/gradle-wrapper.properties`、`gradle/gradle-daemon-jvm.properties` 全部忽略，push 整棵树时直接漏掉**；交付包已把 `src-clean/.gitignore`、`src-improved/.gitignore`、`src-patched/.gitignore` 删掉 |
| **编译阶段报 8 个 `cannot find symbol`：`Strictness`、`webSocketCloseTimeout`、`withProxySelector`、`getFollowSslRedirects`、`ResponseBody.EMPTY`、`getProxy`/`getProxySelector`（build_log_3）** | 补丁 0001 为兼容 API 19 把 okhttp 从 5.5.1 降到 3.12.13、gson 从 2.15.0 降到 2.10.1，但这 3 个源文件是上游按**新版 API** 写的。clean 树同环境编译成功，责任在降级后的 API 错配 | 补丁 **0005** 把这 8 处调用改成旧版等价实现：gson 用 `JsonReader.setLenient(false)`、okhttp 用 `ResponseBody.create(null,new byte[0])` + selector 的 ThreadLocal override 替代 `withProxySelector`、`webSocketCloseTimeout` 删除走默认值。**不能升回 okhttp 5**（带 kotlin-stdlib，API 19 不兼容且 +2.1MB） |
| **`A problem occurred configuring project ':catvod'. > In order to use core library desugaring, please enable multidex.`，编译 30 秒即失败** | AGP 9.5.3 的 `DexingImpl.isCoreLibraryDesugaringEnabled()` 规定：`coreLibraryDesugaringEnabled = true` 且 `minSdk < 21` 时，**每一个**开了 desugaring 的组件（含 library 的 androidTest variant）都必须开 multidex。补丁 0001 只给 `:app` 加了 `multiDexEnabled true`，而 `:catvod` / `:hook` 同样开了 desugaring 又跟随 `minSdk = 19` | 补丁 **0004** 给 `catvod` / `hook` / `nodejs` / `quickjs` / `thunder` 五个模块的 `defaultConfig` 补上 `multiDexEnabled true`。`chaquo`（minSdk 24）与 `runtime`（逐 module 固定 ≥21）走 native multidex，不需要 |
| `Failed to find package 'tools'` | 用了 `android-actions/setup-android` | 本工作流已换掉，若你改回去会重现 |
| `Failed to find package 'platforms;android-37'` | 裸 `android-37` 不存在 | 已做 4 级 fallback + 软链 |
| `patch does not apply` @ `app/build.gradle:20`（同时 `OkHttpStreamClient.java:55`、`SocketHttpStreamServer.java:30`、`gradle/libs.versions.toml:1` 一起失败） | 走了上游 clone 回退，而上游 `release` HEAD 已从补丁基线漂移（2026-12-21 前进到 `633bc82a`） | 工作流已把回退钉死到 `UPSTREAM_COMMIT=9d41f2e0c803c1ebf03e5b1fb6f9b0dd9245ac50`（补丁验证过的快照）；若仓库里残留残缺 `src-clean/` 也会自动走这条回退 |
| `No such file or directory` × 6（`chaquo/build.gradle` 等） | 精简包删了补丁要改的文件 | 已保留那 5 个单文件；若你自己再精简，别删它们 |
| `Can't process attribute android:strokeColor="@color/black": references to other resources are not supported by build-time PNG generation`（`:app:mergeMobileReleaseResources` 失败，build_log_7 第二轮；leanback 无 `strokeColor` 引用所以未报） | minSdk 降到 19 后 AGP 在构建期把 vector drawable 预渲染成 PNG，其解析器 `VdPath`（sdk-common）对 `strokeColor` 等属性里的 `@xxx` 资源引用直接抛 `ResourcesNotSupportedException`；`fillColor` 的 `@xxx` 则被**静默改写为 `#000000`**（黑块），`android:tint` 只有 `#RRGGBB` 字面量才生效 | 补丁 **0009**：app/src/{main,mobile,leanback}/res 下 111 个 vector drawable 里 `fillColor="@android:color/white"` → `#FFFFFF`、`@android:color/transparent` → `#00000000`、`strokeColor="@color/black|white"` → `#000000` / `#FFFFFF`、`tint="@color/white"` → `#FFFFFF`。仍保留 24 个 `tint="?attr/colorControlNormal"`（21 个）/`"colorOnSurface"`（2 个） 与 1 个 `tint="@color/amber_300"`（主题/依赖库色，API<21 上忽略 tint，按 fillColor 字面量白色渲染） |
| **`:app:compileMobileReleaseJavaWithJavac` 报 `ScanActivity is not abstract and does not override abstract method possibleResultPoints(List<ResultPoint>) in BarcodeCallback`（1 error，build_log_10）** | 补丁 0001 为兼容 API 19 把 `com.journeyapps:zxing-android-embedded` 从 4.3.0 降到 3.6.0；3.x 的 `BarcodeCallback` 接口把 `possibleResultPoints(List<ResultPoint>)` 声明为**抽象方法**，4.x 才给了默认空实现。上游 `ScanActivity` 是按 4.x 写的，没实现这个方法 | 补丁 **0010**：`ScanActivity.java` 加 `import com.google.zxing.ResultPoint;` 并补一个空的 `possibleResultPoints` 实现（该回调仅用于扫描框结果点装饰，不影响扫码） |
| `.rej` / `.orig` 出现 | 基线不对或补丁顺序错（或把 improved 补丁混进了 4.4 树） | 看哪一行，回到「差异条目数 177（clean↔patched）/ 58（clean↔improved）」校验；kitkat 只打给 `src-patched`，improved 只打给 `src-improved` |
| **push 后 `android.yml` 作业报 `error: patch failed: app/build.gradle:20`（同时 `OkHttpStreamClient.java:55`、`SocketHttpStreamServer.java:30`、`gradle/libs.versions.toml:1`），日志显示 `补丁目录 patches，共 10 个`、`versionCode 598` / `5.9.8`（build_log_14）** | 仓库里还留着旧版单变体工作流 `.github/workflows/android.yml`（不是本包的 `build-both.yml`）：它直接检出 `FongMi/TV` 的 `release` 分支且**没有钉提交**，上游 release 已前进到 5.9.8 / 598（`633bc82a`），而补丁基线是 5.9.4 / 594（`9d41f2e0`），0001 的 4 个 hunk 全部失败；日志里 `patches/` 根目录那 10 个扁平补丁也是旧版结构 | 在仓库里**删除 `.github/workflows/android.yml`**（只保留 `build-both.yml`，它已把上游钉死到 `9d41f2e0` 并优先用自带源码树），同时删掉 `patches/` 根下的旧扁平 `*.patch`（新结构只有 `patches/kitkat/` 与 `patches/improved/`）；按上面「仓库之前推过旧版」那条清理残留后重跑 |
| improved 编译卡在 `prepare*RuntimeAssets` / 报 `Unable to download runtime module ...` | 构建机连 `github.com` Release 下载模块失败，或 catalog 里的 sha256/size 与线上文件不一致（仅 improved 树含 0013 此任务，4.4 patched 树没有） | 任务会重试 3 次并校验 size + SHA-256；网络问题重跑即可。临时不预置可加 `-PtvRuntimeBundle=false`（APK 里没有 modules，安装时退回联网下载） |
| **`:app:prepareLeanbackReleaseRuntimeAssets` 报 `Could not find method isValid() for arguments [.../-runtime-python-arm64_v8a.apk, 39135305, 93c8a08b...] on task ... of type com.fongmi.gradle.PrepareRuntimeAssetsTask`（`AbstractDynamicObject$CustomMessageMissingMethodException`，build_log_15）** | `PrepareRuntimeAssetsTask.groovy` 把 `isValid` / `digest` / `download` / `open` 写成了 `private`，却在 `@TaskAction` 的 `module.artifacts.each { ... }` 闭包里调用；Gradle 装饰过的 Task 走 `AbstractDynamicObject` 动态分派，**只认 public 方法**，闭包里看不到 private。日志里缓存路径/大小/hash 都对得上（`115-runtime-python-arm64_v8a.apk`），说明 catalog 解析、任务注册、下载校验逻辑都没问题 | 0013 已改：`isValid` / `digest` / `download` / `open` 与 `MAX_REDIRECTS` / `ATTEMPTS` 全部改为 public（`static boolean isValid(...)` 等），并重新生成 `patches/improved/0013-offline-runtime-modules.patch` 与 `src-improved/` 里的同名文件。覆盖仓库里的 `src-improved/buildSrc/.../PrepareRuntimeAssetsTask.groovy` 与 `patches/improved/0013-*.patch` 后重跑 |
| **干净的 clean 树在 `:buildSrc:compileGroovy` 就失败：`Could not resolve org.apache.commons:commons-compress:1.28.0` → `Could not GET .../commons-compress-1.28.0.pom` → `Received status code 429 from server: Too Many Requests`，20 秒结束，improved/patched 两步完全没跑（build_log_16）** | GitHub 托管 runner 共享出口 IP 访问 `repo.maven.apache.org`（Maven Central）被限流，属于**网络瞬时错误**，与补丁/源码无关（同一套源码在 build_log_15 里 clean 编译成功 5m40s）。此时 `setup-java` 的 gradle 缓存未命中，需要现场下载 commons-compress 的 pom | 工作流新增第 9 步「写入 Gradle 重试辅助脚本」：clean/improved/patched 编译改为经 `run_gradle` 调用 gradlew，只有日志出现 `status code 429/5xx`、`Could not GET`、`Could not resolve`、`Read timed out`、`Connection reset` 等下载类错误才重试（最多 3 次，退避 30s/60s），真正的编译错误立刻失败不重试。遇到此报错直接 **Re-run failed jobs** 也能过；修好 0013 后的目标仍是让 clean/improved/patched 三步连续跑完 |
| improved 包比 clean 大约多 130–163MB / 构建下载约 293MB | 0013 离线释放把 python/nodejs/quickjs/thunder/mpv/ocr/silero 七个模块 APK 内置进 improved 的 assets（按 ABI 分包：armeabi-v7a 约 130.4MB、arm64-v8a 约 162.7MB，合计约 293MB） | 预期行为；`tvRuntimeBundle=false` 可关闭，`bdj` 与 `newpipe` 未内置仍走联网下载。模块本身要求 Android 7.0+（catalog `minSdk:24`），故只放进原版改进版（minSdk 24），4.4 版不预置 |
| 发布 job 报 `403 Resource not accessible by integration` 或 `GitHub Releases` 无权限 | 仓库默认 token 权限是只读，`GITHUB_TOKEN` 没拿到 `contents: write` | 仓库 **Settings → Actions → General → Workflow permissions** 勾选 **Read and write permissions** 后重跑 |
| Release 里没有 `patched-*.apk` / `improved-*.apk` / `clean-*.apk` 或发布 job 报「没有 xxx-*.apk，无法发布」 | 对应构建失败或未产出 APK（发布 job 依赖 build 成功） | 先修构建；发布 job 在 build 失败时本来就不会跑，只有产物缺失才会触发这条硬校验（三组各至少 1 个） |
| 用户反馈新版本装不上、`INSTALL_FAILED_UPDATE_INCOMPATIBLE` | 没配固定 keystore，每次构建随机自签 | 配置 `KEYSTORE_BASE64` / `KEYSTORE_PASSWORD` / `KEYSTORE_ALIAS` 三个 Secrets 后重发；旧版需先卸载一次 |
| **编译 app 模块报 7 个 `cannot find symbol`：`SimpleBasePlayer.State`（Timeshift×3 文件各 2 处）与 `RoomWarnings.QUERY_MISMATCH`（ConfigDao）（build_log_4 第二轮）** | 0001 把 Timeshift*.java 从 `com.fongmi.android.tv.player` 移进 `androidx.media3.common` 时删掉了 `import ...SimpleBasePlayer.State/MediaItemData/PositionSupplier`——它们是 `SimpleBasePlayer` 的**嵌套类**，同包也必须用 `SimpleBasePlayer.X` 或显式 import，裸名解析不到；另外 room 从 2.8.5 降到 2.6.1，后者 `RoomWarnings` 没有 `QUERY_MISMATCH` 常量 | 补丁 **0006** 恢复 3 个 Timeshift 文件被误删的 import，并移除 ConfigDao 上降级 room 不支持的 `@SuppressWarnings(RoomWarnings.QUERY_MISMATCH)`。已核对 media3 1.4.1 的 `SimpleBasePlayer$State` 确实存在、room 2.6.1 确实无此常量 |

| `FileNotFoundException: local.properties` | 没生成 `local.properties` | 工作流第 8 步无条件给三棵树都写 |
| `Unsupported class file major version 65` / `VERSION_21` 报错 | JDK 用了 17 | 改 JDK **21** |
| `module jdk.compiler does not export ...` | 覆盖了 `org.gradle.jvmargs` 丢掉 `--add-exports` | 本工作流只改 `-Xmx`，保留原参数 |
| `Missing or unsupported ABI for ...` | `splits.abi` 被关掉 | `AbiApkPackaging.configureOutput()` 强制要求每个 output 有 ABI filter |
| `storeFile` 为空 / `Keystore was tampered` | 签名字段名不对 | 必须是 `storeFile` / `keyAlias` / `storePassword` |
| 三组 artifact 都空 | `find` 路径不对 | 产物在 `app/build/outputs/apk/<flavor>/<type>/` |

---

## 五、工作流的步骤

`build` job（17 步）：

```
 1  检出本仓库
 2  准备 clean 源码          （有完整 src-clean/ 就复制，否则按 UPSTREAM_COMMIT 固定快照拉取）
 3  准备 patched 源码并打补丁 （4.4 版：有 src-patched/ 就复制，否则复制 clean 后逐条打 patches/kitkat/*.patch）
 4  准备 improved 源码并打补丁（原版改进：有 src-improved/ 就复制，否则复制 clean 后逐条打 patches/improved/*.patch）
 5  核对三份源码版本          （打印 + minSdk 24/24/19 硬校验 + 差异数 clean↔patched=177 / clean↔improved=58 + 0013 只在 improved 树）
 6  设置 JDK 21
 7  安装 Android SDK 组件     （不用 setup-android，platform 4 级 fallback + 软链）
 8  生成 local.properties 与签名（三棵树都写）
 9  写入 Gradle 重试辅助脚本   （生成 run_gradle：只在 429/5xx/超时等下载类网络错误时重试 3 次，退避 30s/60s）
10  编译 clean
11  编译 improved             （按 ABI 跑两轮 -PtvRuntimeBundleAbi，产物暂存 improved-stage/）
12  编译 patched（4.4）       （单轮，不预置模块）
13  收集 APK                  （clean 取 build-clean，improved 取 improved-stage，patched 取 build-patched，加前缀防重名）
14  上传 clean 产物            → artifact apk-clean-<run>
15  上传 improved 产物         → artifact apk-improved-<run>
16  上传 patched 产物          → artifact apk-patched-<run>
17  失败时上传日志
```

`release` job（4 步，`needs: build`，仅在 `v*` 标签或 `workflow_dispatch` 填了 `release_tag` 且 `build_type=release` 时运行，`contents: write`）：

```
 1  检出本仓库
 2  下载构建产物              （pattern: apk-*，合并到 release-assets/）
 3  校验产物、签名与生成 Release 说明（至少各有 1 个 patched/improved/clean APK；算 sha256 与签名指纹；GPLv3 声明）
 4  创建 / 更新 GitHub Release （gh release create，已存在则 upload --clobber + edit notes）
```

第 10/11/12 步经 `run_gradle` 调用 gradlew，参数都是 `--no-daemon --no-configuration-cache --stacktrace`；遇到 HTTP 429/5xx、`Could not GET`、`Could not resolve`、超时/连接重置这类依赖下载瞬时错误会自动重试（最多 3 次，退避 30s、60s），真正的编译错误不重试、直接失败。

两个容易写错的地方（已修正）：

- 关 configuration cache 要命令行开关 `--no-configuration-cache`，写 `-Dorg.gradle.configuration-cache=false` 无效
- 不要用 `-Dorg.gradle.jvmargs` 整体覆盖，上游 `gradle.properties` 里带 `--add-exports jdk.compiler/com.sun.tools.javac.code=ALL-UNNAMED`，覆盖掉 buildSrc 会编不过。只 sed 改 `-Xmx`

---

## 六、删分支

```bash
# 删本地分支
git branch -d 分支名        # 已合并
git branch -D 分支名        # 强删

# 删远程分支
git push origin --delete 分支名

# 远端引用已删但本地还看得见时
git fetch --prune
```

GitHub 网页端：仓库 → **Branches** → 目标分支右侧 🗑。

若该分支是默认分支，先到 **Settings** → **Default branch** 改成别的，再删。

查看全部分支：

```bash
git branch -a
git ls-remote --heads origin
```

---

## 七、和老专版 2.5.0 是什么关系

社区里流传的「安卓4.x-OK影视-2.5.0」不是本项目的前身，是另一个独立 fork：

| 项 | 老专版 | 本项目 |
|---|---|---|
| 仓库 | `dhicoc/FusionTV-KitKat` | `FongMi/TV` release 分支 + 本补丁 |
| 显示名 | 极速影视 | OK影视 |
| 版本 | `v2.5.0-kitkat.2` / versionCode **251** | 5.9.4 / versionCode **594** |
| 起点 | 上游 **5.x 之前的旧代码**，本来就支持 4.4 | 上游 **5.9.4**，需要反向降级 |
| 方向 | 老车修好继续开 | 新车换老底盘 |

**两者包名相同（`com.fongmi.android.tv`）、签名不同，不能互相覆盖安装。**

完整逐项对照（播放器内核、海报内存、TLS 握手、线程数、ABI、打分表）见同目录 **`COMPARE-2.5.0.md`**。

一句话结论：老专版在**老设备体验**上更强（IJK 格式兼容、Mbed TLS 1.2 适配、RGB_565 内存优化），本项目在**功能完整度与可维护性**上更强（时移、弹幕、九种 runtime 插件、可跟随上游）。最需要注意的差异是 **TLS**——API 19 系统 TLS 栈只到 1.1，本项目未做适配，取地址阶段就会失败，这条比播放器格式兼容性更致命。
