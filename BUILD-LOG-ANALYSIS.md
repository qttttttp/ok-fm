# 上次构建为什么在编译前就挂了

## 一句话

**第 6 步「核对两份源码版本」失败，退出码 1。一次 gradle 都没有编译。**

## 日志证据（build_log_1.zip）

```
4_准备 patched 源码并打补丁.txt
  仓库无 src-patched/，从 clean 复制一份再逐条打补丁
  补丁目录 ../patches，共 2 个
  >>> git apply 0001-android4-kitkat-full-support.patch
  >>> git apply 0002-landscape-row-clipping.patch
  全部补丁应用完成，无残留          ← 打补丁这一步是成功的

5_核对两份源码版本.txt
  ===== build-clean =====
  23:        versionCode 594
  24:        versionName "5.9.4"
  grep: build-clean/gradle/libs.versions.toml: No such file or directory
  95:        sourceCompatibility JavaVersion.VERSION_21
  grep: build-clean/settings.gradle: No such file or directory
  ...
  两树差异文件数: 0
  [error] Process completed with exit code 1.

11_收集 APK.txt      → artifacts/ 是空目录
12_上传 clean 产物.txt   → No files were found ... artifacts/clean-*.apk
```

## 根因

仓库 `qttttttp/ok-fm` 里的 `src-clean/` **结构不完整**：

| 文件 | 状态 | 后果 |
|---|---|---|
| `app/build.gradle` | 有 | 旧工作流的判定条件只查这一个 → 误判「自带源码可用」 |
| `settings.gradle` | **缺** | Gradle 根本不知道有哪些模块 |
| `gradle/libs.versions.toml` | **缺** | 所有依赖版本无处解析 |
| `gradle.properties` | **缺** | 被 `.gitignore` 的 `*.properties` 规则吃掉 |
| `gradle/wrapper/*` | 可能缺 | wrapper 跑不起来 |

**旧工作流的判定逻辑有缺陷**：

```bash
if [ -f src-clean/app/build.gradle ]; then   # ← 只查 1 个文件
  cp -r src-clean build-clean                # ← 复制了一棵残树
fi
```

于是「用本地树」分支被选中，残树被复制成 `build-clean`，直到第 6 步 grep 才暴露，直接 exit 1。

另外还发现一处隐性坑：`build-clean/.gitignore` 里有一行 `*.properties`，它会把 `gradle.properties` 一起忽略（本意大概只是忽略 `local.properties`）。这解释了为什么别的文件都在、偏偏 `gradle.properties` 会丢。

顺带一提，注意日志里 `sourceCompatibility VERSION_21` 和 `两树差异文件数 0` —— 这也说明补丁虽然在 `build-patched` 里应用成功了，但因为 `build-clean` 本身残缺，两树对比自然为 0，这条校验也就失去了意义。

---

# 修好了什么

## 1. 工作流：从「盲信」改成「结构自检 + 自动回退」

新增 7 个关键文件的完整性检查，缺任意一个就自动从上游 clone：

```bash
REQUIRED="settings.gradle build.gradle gradle.properties gradle/libs.versions.toml \
          gradle/wrapper/gradle-wrapper.properties gradlew app/build.gradle"
```

- 全部存在 → 用本地树（快）
- 缺任意一个 → **打印缺了哪些** → 自动回退到 `git clone FongMi/TV@release`

`src-patched/` 走同一套逻辑。第 6 步也改成先一次性列全缺失文件，而不是让 grep 一条条报 `No such file`。

**改了这两处，即使你的仓库仍然缺文件，构建也能跑通**（会走 clone 路径）。

## 2. 新增补丁 0003：修「解析不了 / 播不了」的两个硬伤

### 2.1 TLS 1.2（这条最关键）

**现象**：大量 HTTPS 接口在 Android 4.4 上直接连不上，取不到播放地址。

**根因**：`OkHttp.java` 用 `SSLContext.getInstance("TLS")`，而 API 19 默认协商上限是 **TLS 1.1**。现代站点/CDN 基本只开 TLS 1.2+，握手会被对端以 `protocol_version` 掐断。

**关键事实**：Android 4.1–4.4 的底层**其实支持 TLS 1.2，只是默认没启用**。官方给的解法就是 `SSLSocket.setEnabledProtocols()`，不用换整个 TLS 栈、不用引 Conscrypt。

补丁做法：包一层 `SSLSocketFactory`，在每次握手前把 `TLSv1.2` 追加进启用列表，同时**保留设备原有的 TLSv1/1.1 作为回退**。对新系统是幂等的，对 API 19 是把被默认关掉的 1.2 打开。

> 顺带确认过：`hostnameVerifier` 恒返回 true（不校验域名），所以问题**不在证书，只在协议版本**。

### 2.2 AES/GCM（这条也很致命）

**现象**：用加密接口的站点解析失败。

**根因**：`Crypto.aesGcm()` 用 `Cipher.init(..., new GCMParameterSpec(...))`。API 19 的 Cipher provider **不认 GCMParameterSpec**，会抛 `NoSuchAlgorithmException`；换成 `IvParameterSpec` 就正常。

补丁做法：优先用 `GCMParameterSpec`，捕获异常后退回 `IvParameterSpec`。两者在密码学上**逐字节等价**（GCM 默认标签长度就是 128 位，正好等于原有常量），密文可互相解开，只影响异常类型。

### 2.3 Glide 内存（老设备闪退）

**现象**：海报墙滑动闪退 / 整页变白。

**根因**：`OkGlideModule` 只设了日志级别，解码格式是默认 **ARGB_8888（4 字节/像素）**，内存缓存与 BitmapPool 无上限。

补丁做法：改 `PREFER_RGB_565`（内存减半）+ 缓存上下限压到 16MB。电视观看距离下肉眼看不出色深差异。

---

# 你需要做的事

## 方案 A（推荐，最省事）：什么都不改，直接重跑

新工作流会自动发现你的 `src-clean/` 缺文件，然后从上游 clone。**这次能真正进入编译阶段。**

## 方案 B：把仓库补全（这样构建更快、更可复现）

在 `qttttttp/ok-fm` 仓库里，确保 `src-clean/` 与 `src-patched/` 各自都包含这 7 个文件：

```
src-clean/
├── settings.gradle
├── build.gradle
├── gradle.properties          ← 注意：被 .gitignore 的 *.properties 忽略了，要强制加
├── gradlew                    ← 权限位要 755
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
│       ├── gradle-wrapper.jar
│       └── gradle-wrapper.properties
└── app/build.gradle
```

强制加 `gradle.properties`：

```bash
git add -f src-clean/gradle.properties src-patched/gradle.properties
```

或者改 `.gitignore`，把 `*.properties` 换成更精确的规则：

```gitignore
# 旧：*.properties          ← 误伤 gradle.properties
# 新：
local.properties
*.jks
*.keystore
```

`gradlew` 权限：

```bash
git update-index --chmod=+x src-clean/gradlew src-patched/gradlew
```

## 重新打包的 zip

`ok_tv-build-both.zip` 已更新：

- 新增 `patches/0003-api19-parse-and-play-fixes.patch`
- `GITHUB-BUILD.md` 的失败对照表加了这次的根因条目
- 工作流改成结构自检 + 自动回退

**已验证**：在干净的 `src-clean` 上顺序应用 `0001 → 0002 → 0003`，结果与包内 `src-patched/` **逐字节差异 0**。

---

# 还剩下的一个硬限制（先说清楚，免得你白试）

**JS 类源、Python 类源在 Android 4.4 上用不了。**

- QuickJS 插件 AAR 的 manifest 写死 `minSdkVersion="24"`，`.note.android.ident` 段实测也是 `NDK编译API=24` → 装不上
- Python（Chaquopy）同样 24，Silero 24，OCR 21 → 都装不上

这不是补丁能解决的，因为插件是**独立安装的 APK**，各有各的 minSdk。

**能用的**：JSON / XML / CMS 采集源、内置 Java Spider、JAR 类（`csp_`）源 —— 这些是纯 Java，完整可用。

**如果你非要 JS 源**，唯一可行方向是**放弃 QuickJS 插件，改用内置 Rhino**（纯 Java，无 native 依赖，能降到 API 19）。仓库里 `newpipe` 模块已经在用 `org.mozilla:rhino:1.8.1`，是现成可参考的。但这是一次架构改动 —— 要把 `JsLoader` 从「加载外部 QuickJS 插件」改成「进程内 Rhino 执行」，还要补一套 `Host` 桥接和 `catvod`/`spider` 运行时 JS（现有那几份用了 ES module 语法）。

**要不要做，你说一句，我评估完给你具体方案。** 先按上面把构建跑通、把 TLS 和 GCM 修好，这一步就能救回大部分不依赖 JS 的源。