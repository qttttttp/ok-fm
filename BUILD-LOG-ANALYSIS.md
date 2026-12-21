# 三次构建为什么失败（build_log_1 / 2 / 3 逐条复盘）

## 一句话

- **第一次**：第 6 步「核对两份源码版本」退出码 1，**一次 gradle 都没编译**（仓库里 `src-clean/` 是残树）。
- **第二次**：结构自检修好了，补丁全部应用成功，`clean` 树**编译成功**（`BUILD SUCCESSFUL in 13m 7s`），`patched` 树在**配置阶段** 30 秒即失败 —— `:catvod` 缺 multidex。
- **第三次**：multidex 修好了，配置阶段通过、**真的进了编译**（47s / 34 task），但报 8 个 `cannot find symbol` —— 补丁 0001 降级依赖后源码没跟着改。

第三次的失败点是本次要修的（补丁 0005）。

---

# 第一轮：build_log_1 —— 编译前就挂了

## 日志证据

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

# 第二轮：build_log_2 —— 结构修好了，编译挂了

## 「第一轮修法」生效的证据

```
3_准备 clean 源码.txt
  !! src-clean/ 结构不完整，缺少: settings.gradle build.gradle gradle.properties
     gradle/libs.versions.toml gradle/wrapper/gradle-wrapper.properties gradlew
  !! 自动回退：从 FongMi/TV@release 现场 clone
  上游检出完成：9d41f2e0c803c1ebf03e5b1fb6f9b0dd9245ac50 Merge fongmi into release

5_核对两份源码版本.txt
  clean.minSdk=24  patched.minSdk=19
  两树差异文件数: 50
```

补丁链 `0001 → 0002 → 0003` 在 CI 上全部应用成功，minSdk 硬校验通过。第一轮的问题彻底闭环了。

## 决定性对照：clean 成功、patched 失败

```
9_编译 clean（不打补丁）.txt
  > Task :app:assembleLeanbackRelease
  > Task :app:assembleMobileRelease
  BUILD SUCCESSFUL in 13m 7s
  141 actionable tasks: 135 executed, 6 from cache     ← clean 跑通了

10_编译 patched（已打 Android 4 补丁）.txt
  > Task :buildSrc:jar
  FAILURE: Build failed with an exception.
  * What went wrong:
  A problem occurred configuring project ':catvod'.
  > In order to use core library desugaring, please enable multidex.
  Caused by: com.android.builder.errors.EvalIssueException:
      In order to use core library desugaring, please enable multidex.
      at ...DexingImpl.isCoreLibraryDesugaringEnabled(DexingImpl.kt:157)
      at ...DexingImpl.getShouldPackageDesugarLibDex(DexingImpl.kt:69)
      at ...TaskManager.maybeCreateDesugarLibTask(TaskManager.kt:1969)
      at ...AndroidTestTaskManager.createTasks(AndroidTestTaskManager.kt:183)
  BUILD FAILED in 30s
  ##[error]Process completed with exit code 1.
```

**这个对照把责任钉死了**：同一份 workflow、同一个 JDK 21、同一个 SDK、同一台 runner，唯一差异就是补丁。所以失败来自补丁引入的 `minSdk 19 + desugar` 组合，不是环境问题、不是上游问题。

注意 `30s` —— 一行代码都没编译，是 **configuration 阶段**（`afterEvaluate` 里创建 task 时）抛的异常。

## 根因

AGP 9.5.3 的 `DexingImpl.isCoreLibraryDesugaringEnabled()`：下面三条同时成立就报错。

1. `coreLibraryDesugaringEnabled = true`
2. `minSdk < 21`
3. `multiDexEnabled != true`

补丁 0001 只给 `:app` 加了 `multiDexEnabled true`，但**开了 desugaring 的模块不止 `:app`**。

全模块扫描（补 0004 之前）：

| 模块 | desugar | multiDex | minSdk | 判定 |
|---|---|---|---|---|
| app | yes | yes | 19 | OK |
| **catvod** | yes | **NO** | 19 | **报错** |
| **hook** | yes | **NO** | 19 | **报错** |
| nodejs | yes | NO | 19 | 潜在（当前未 include） |
| quickjs | yes | NO | 19 | 潜在（当前未 include） |
| thunder | yes | NO | 19 | 潜在（当前未 include） |
| chaquo | yes | NO | 24 | OK（≥21 走 native multidex） |
| runtime | hasCode | NO | 逐 module ≥21 | OK |
| tvbus | - | NO | 19 | OK（未开 desugar） |

`settings.gradle` 实际 include 的是 `:app :catvod :hook :tvbus`。`:catvod` 是第一个撞上的，`[error]` 只报了它 —— **修完 catvod 大概会接着报 hook**，这就是有人反复重跑却一直挂的原因。

还有一个容易忽略的点：堆栈里是 `AndroidTestTaskManager.createTasks`。这条规则对**所有 variant（含 androidTest）**都生效，所以即使只构建 release，library 的 test variant 一样会被检查。这正是 library 模块也必须开 multidex 的原因。

## 修法：补丁 0004

给 5 个模块的 `defaultConfig` 各补一行：

```gradle
defaultConfig {
    // AGP 9 的硬性规则：coreLibraryDesugaringEnabled=true 且 minSdk<21 时，
    // 任何开了 desugaring 的组件都必须开 multidex，否则配置阶段直接
    // 抛 EvalIssueException: In order to use core library desugaring, please enable multidex.
    // 注意这条判定对所有 variant（含 androidTest）都生效，library 模块也不例外，
    // 所以不能只在 :app 里开。
    multiDexEnabled true
    minSdk libs.versions.minSdk.get().toInteger()
    ...
}
```

覆盖 `catvod` / `hook`（当前会挂）+ `nodejs` / `quickjs` / `thunder`（同类缺陷，一旦 include 就挂）。

`chaquo`（minSdk 硬写 24）和 `runtime`（逐 module 固定，最低 ocr=21）**不动** —— 走 native multidex，这个开关没有意义。

### library 模块开 multidex 为什么没副作用

`androidx.multidex` 依赖只需要落在最终**打包成 APK 的 application 模块**（`:app`，0001 已加）。library 的 `multiDexEnabled` 只影响 D8 的 dex 拆分策略，不要求它自身声明 `androidx.multidex`，也不影响 AAR 的 ABI 兼容性。

已核对 AGP 9.5.3 的 DSL：`multiDexEnabled` 定义在 `LibraryVariantDimension` 与 `ApplicationVariantDimension` 上（字节码常量池实测），library 模块写这一行合法。

### 验证

干净 `src-clean` 上顺序应用，四个补丁全部 `OK`，结果与包内 `src-patched/` **`diff -rq` 差异 0 行**。

另外单独验证：0004 从 `src-clean` 出发也能独立 `--check` + `apply` 通过（不依赖 0002/0003）；重复应用会正确报 `patch does not apply`，不会静默跳过。

## 本次日志里没有第二个错

全文 grep 告警（`grep -niE "warning:|failed|error|could not"`），除 `BUILD FAILED` / `##[error]Process completed` / `Deprecated Gradle features`（Gradle 10 兼容提示，无害）之外**没有其它错误**。

multidex 是本次唯一的阻塞点，修完就能进编译。

---

# 第三轮：build_log_3 —— 进了编译，栽在依赖降级

## 进展证据

```
4_准备 patched 源码并打补丁.txt
  补丁目录 ../patches，共 4 个
  >>> git apply 0001 / 0002 / 0003 / 0004   —— 全部 OK
  === 检查残留 === 无

5_核对两份源码版本.txt
  clean.minSdk=24  patched.minSdk=19
  两树差异文件数 = 50        ← 0004 的 5 个 build.gradle 已被 0001 改过，不新增差异

9_编译 clean（不打补丁）.txt
  BUILD SUCCESSFUL           ← clean 仍然成功

10_编译 patched（已打 Android 4 补丁）.txt
  > Task :catvod:compileReleaseJavaWithJavac
  FAILURE: Build failed with an exception.
  BUILD FAILED in 47s
  34 actionable tasks
```

**关键变化**：这次不再是 30 秒的配置期失败，而是**真正开始编译 Java**。multidex 补丁（0004）生效了，第一、二轮的问题彻底闭环。

## 8 个错误，一个根因

```
Json.java:10          cannot find symbol: class Strictness          (package com.google.gson)
Json.java:23          cannot find symbol: variable Strictness        (class Json)
Net.java:834          cannot find symbol: webSocketCloseTimeout(int,TimeUnit)   (class Builder)
ProxyRedirectInterceptor.java:37   cannot find symbol: withProxySelector(Policy)   (Chain)
ProxyRedirectInterceptor.java:44   cannot find symbol: getFollowSslRedirects()    (Chain)
ProxyRedirectInterceptor.java:50   cannot find symbol: variable EMPTY             (ResponseBody)
ProxyRedirectInterceptor.java:57   cannot find symbol: getProxy()                 (Chain)
ProxyRedirectInterceptor.java:57   cannot find symbol: getProxySelector()         (Chain)
```

**根因**：补丁 0001 为了兼容 API 19，把依赖降级了：

```
okhttp  5.5.1  → 3.12.13     （5.x 依赖 kotlin-stdlib，API 19 不兼容）
gson    2.15.0 → 2.10.1      （Strictness 是 2.11 才引入的）
```

但这 3 个源文件是上游按**新版 API** 写的，降级后 API 就没了。clean 树同环境、同 JDK、同 SDK 编译成功 —— 责任钉死在补丁的降级上。

字节码实测版本边界：

```
gson   2.10.1  Strictness: 无      2.11.0+: 有
okhttp 3.12.13  webSocketCloseTimeout/withProxySelector/ResponseBody.EMPTY: 全无
okhttp 5.5.1    上述 API + Chain 的 getProxy/getProxySelector/getFollowSslRedirects: 全有
```

## 为什么不能升回 okhttp 5

okhttp 5.5.1 是 Kotlin multiplatform 项目，实测依赖 `kotlin-stdlib 2.1.21`（1.72MB）+ `okio-jvm 3.18.1`（392KB），classfile 版本更高。API 19 的 Dalvik 对 Kotlin 运行时有已知兼容问题，且体积 +2.1MB。**为了几个 API 把整个运行时拖垮不值当** —— 正确做法是把这 8 处调用改写成旧版等价实现。

## 修法：补丁 0005

| 原（新版 API） | 替代（降级后可用） | 等价性 |
|---|---|---|
| `GsonBuilder.setStrictness(STRICT)` | `JsonReader.setLenient(false)` + `JsonParser.parseReader` + `peek()==END_DOCUMENT` | 严格解析等价，拒绝非法语法与尾随内容 |
| `webSocketCloseTimeout(t, unit)` | 删除 | 回退到引擎默认 10s 关闭超时，不影响解析/播放 |
| `chain.withProxySelector(policy)` | OkProxySelector 的 ThreadLocal override，`select()` 里优先取 | 同线程内 proceed→select 等价 |
| `chain.getFollowSslRedirects()` | 构造时传入（本场景恒为 true） | 等价 |
| `ResponseBody.EMPTY` | `ResponseBody.create(null, new byte[0])` | 空 body 等价 |
| `chain.getProxy()` / `getProxySelector()` | 条件恒真，直接算 policy | 该 client 统一装配 selector，等价 |

**覆盖 5 个文件**：`Json.java`、`Net.java`、`OkHttp.java`、`OkProxySelector.java`、`ProxyRedirectInterceptor.java`。其中 `OkHttp.java` 已被 0003 改过，其余 4 个是新增差异文件 —— 所以两树差异数由 50 变为 **54**。

### 验证

干净 `src-clean` 上顺序应用 `0001 → 0002 → 0003 → 0004 → 0005`，五个补丁全部 `OK`，结果与包内 `src-patched/` **`diff -rq` 差异 0 行**。另外做了括号平衡、残留 API 扫描、import 使用检查，确认没有遗留新版 API 调用。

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

现在包里是 4 个补丁，两个历史问题都已修。你只要把新包推上去重跑即可。

## 方案 A（最省事）：什么都不改，直接重跑

仓库结构不用动 —— 工作流会自动发现 `src-clean/` 缺文件并从上游 clone。
第一轮已验证这条路能走通（`clean` 树 13 分钟编译成功），这一轮 multidex 修完后 `patched` 树也能编译。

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

- 新增 `patches/0004-enable-multidex-for-desugared-libs.patch`（5 个模块补 `multiDexEnabled true`）
- 新增 `patches/0005-downgraded-dependency-api-fixes.patch`（5 文件，修 8 个降级依赖导致的编译错）
- `GITHUB-BUILD.md` 的失败对照表新增「`:catvod` 缺 multidex」与「降级依赖 API 错配」两条，差异文件数最终为 **54**
- 工作流第 4 步的差异文件数提示改为 54，保留软校验告警（不 exit，避免误伤）
- 本文档按三轮日志重写成完整复盘

**已验证**：干净 `src-clean` 上顺序应用 `0001 → 0002 → 0003 → 0004 → 0005`，五个补丁全部 `--check` 与 `apply` 通过，结果与包内 `src-patched/` **`diff -rq` 差异 0 行**。

---

# 还剩下的一个硬限制（先说清楚，免得你白试）

**JS 类源、Python 类源在 Android 4.4 上用不了。**

- QuickJS 插件 AAR 的 manifest 写死 `minSdkVersion="24"`，`.note.android.ident` 段实测也是 `NDK编译API=24` → 装不上
- Python（Chaquopy）同样 24，Silero 24，OCR 21 → 都装不上

这不是补丁能解决的，因为插件是**独立安装的 APK**，各有各的 minSdk。

**能用的**：JSON / XML / CMS 采集源、内置 Java Spider、JAR 类（`csp_`）源 —— 这些是纯 Java，完整可用。

**如果你非要 JS 源**，唯一可行方向是**放弃 QuickJS 插件，改用内置 Rhino**（纯 Java，无 native 依赖，能降到 API 19）。仓库里 `newpipe` 模块已经在用 `org.mozilla:rhino:1.8.1`，是现成可参考的。但这是一次架构改动 —— 要把 `JsLoader` 从「加载外部 QuickJS 插件」改成「进程内 Rhino 执行」，还要补一套 `Host` 桥接和 `catvod`/`spider` 运行时 JS（现有那几份用了 ES module 语法）。

**要不要做，你说一句，我评估完给你具体方案。** 先按上面把构建跑通、把 TLS 和 GCM 修好，这一步就能救回大部分不依赖 JS 的源。
---

# build_log_4（14:25 UTC 重跑版）分析

## 一句话

**0005 已生效：catvod 模块全部通过，错误推进到 app 模块 7 处——全部是 0001 降级依赖时误删 import / 引用了旧版不存在的常量。已新增补丁 0006 修复，补丁链 0001→0006 实测零 fuzz、结果与 `src-patched` 逐字节一致。**

## 日志证据（build_log_4.zip，14:25–14:35 UTC）

```
4_准备 patched 源码并打补丁.txt
  补丁目录 ../patches，共 5 个
  >>> git apply 0001 ... 0005   全部成功，无残留

9_编译 clean           BUILD SUCCESSFUL in 8m 11s
10_编译 patched        :app:compileLeanbackReleaseJavaWithJavac FAILED（7 errors）
  TimeshiftPlayback.java:80     cannot find symbol: class State  (×2)
  TimeshiftSession.java:137     cannot find symbol: class State  (×2)
  TimeshiftTimeline.java:112    cannot find symbol: class State  (×2)
  ConfigDao.java:20             cannot find symbol: variable QUERY_MISMATCH (RoomWarnings)
  → BUILD FAILED in 54s
```

注意：这轮 catvod 的 8 个错（0005 修的）已全部消失，说明 0005 打上并生效了。这是**进展**，不是倒退。

## 根因（两条，均已实证）

### 1. `SimpleBasePlayer.State` 找不到（6 处）

0001 把 `TimeshiftPlayback/Session/Timeline.java` 从 `com.fongmi.android.tv.player` 移进 `androidx.media3.common` 包，并删掉了这三行 import：

```java
import androidx.media3.common.SimpleBasePlayer.State;          // 三个文件都删了
import androidx.media3.common.SimpleBasePlayer.MediaItemData;  // Timeline 删了
import androidx.media3.common.SimpleBasePlayer.PositionSupplier;// Timeline 删了
```

0001 的原注释写「同包即可访问 protected 成员」——这对**成员**成立，但 `State`/`MediaItemData`/`PositionSupplier` 是 `SimpleBasePlayer` 的**嵌套类**，不是顶层类：同包下裸名 `State` 依然解析不到，必须 `SimpleBasePlayer.State` 或显式 import。

实证：下载 media3 1.4.1 的 `media3-common` AAR，从 `classes.jar` 的 `SimpleBasePlayer.class` 常量池里确认 `SimpleBasePlayer$State`、`$State$Builder`、`$MediaItemData`、`$PositionSupplier` 全部存在——类在，是 import 丢了。

### 2. `RoomWarnings.QUERY_MISMATCH` 找不到（1 处）

0001 把 room 从 2.8.5 降到 2.6.1。下载两个版本的 `room-common` 对比：`RoomWarnings` 在 2.6.1 的常量池里只有 `CURSOR_MISMATCH`/`RELATION_TYPE_MISMATCH` 等，**没有 `QUERY_MISMATCH`**（2.8.x 才加入）。所以 `@SuppressWarnings(RoomWarnings.QUERY_MISMATCH)` 直接编译不过。

## 0006 补丁内容

| 文件 | 修改 |
|---|---|
| `androidx/media3/common/TimeshiftPlayback.java` | 恢复 `import ...SimpleBasePlayer.State` |
| `androidx/media3/common/TimeshiftSession.java` | 恢复 `import ...SimpleBasePlayer.State` |
| `androidx/media3/common/TimeshiftTimeline.java` | 恢复 `State` / `MediaItemData` / `PositionSupplier` 三个 import |
| `com/fongmi/android/tv/db/dao/ConfigDao.java` | 删除 `import androidx.room.RoomWarnings` 与 `@SuppressWarnings(RoomWarnings.QUERY_MISMATCH)`（该注解只是压警告，删掉不影响功能） |

## 已验证

- 6 个补丁在干净 `src-clean` 上按序 `git apply --check` + `apply` 全部 exit 0，零 fuzz、零 `.rej`/`.orig`。
- 打完 0001–0006 的树与交付包内 `src-patched/`（1243 文件）`diff -qr` 零差异。
- 两树差异文件数由 54 → **55**（ConfigDao 是新增差异项；3 个 Timeshift 文件 0001 已计过），workflow 与文档的期望值已同步更新。

## 下一步

把 `ok-tv-build-both.zip` 里的 `patches/0006-restore-imports-after-dependency-downgrade.patch` 上传仓库 `patches/` 目录后重跑。理论上这轮 app 模块应能通过；若还有新错，继续发日志。

---

# build_log_5 分析（14:46–15:00 UTC）

## 一句话

**补丁 0006 已生效：catvod 模块全部通过、Timeshift 的 `State` import 错误消失，错误推进到 app 模块 38 个（35 个唯一文件:行，全部在 `:app:compileLeanbackReleaseJavaWithJavac`）。已新增补丁 0007（17 文件，修其中 37 个）与 0008（补 0007 遗漏的 `DataSourceBitmapLoader.Builder`，修最后 1 个）。补丁链 0001→0008 实测零 fuzz、结果与 `src-patched` 逐字节一致。**

## 日志证据

```
4_准备 patched 源码并打补丁.txt
  补丁目录 ../patches，共 6 个
  >>> git apply 0001 ... 0006   全部成功，无残留

9_编译 clean           BUILD SUCCESSFUL in 8m 11s
10_编译 patched        :app:compileLeanbackReleaseJavaWithJavac FAILED（38 errors）
```

38 个错误按根因归类：

| 类别 | 错误（文件:行） | 根因 | 修法 |
|---|---|---|---|
| Timeshift 跨包可见性 | `PlayerManager.java:82/89/266/292/296/391/400/409/570`（构造函数 / `clear` / `getDuration` / `getPosition` / `start` 不可见）、`TimeshiftPlayback.java:48`（泛型推断失败） | 0001 把 `TimeshiftPlayback` 移进 `androidx.media3.common` 包，但构造函数与方法仍是 package-private；调用方在 `com.fongmi.android.tv.player` 包，跨包不可见；`PlayerManager` 的 `applyTimeshift/onTimeshiftChanged/onTimeshiftError` 同为 package-private，无法作为方法引用传给 `TimeshiftSession<>` 导致类型推断失败 | 0007：`TimeshiftPlayback` 两个构造函数与 `start`/`clear`/`onSourceRestart`/`getDuration`/`getPosition` 改 `public`；`PlayerManager` 三个回调方法改 `public` |
| media3 HandlerWrapper 无 `removeCallbacks(Runnable)` | `PlaybackRegionObserver.java:120/137`、`PlaybackPreparationTimeout.java:63`、`TimeshiftSession.java:88`、`SeekKeyDispatcher.java:100/118` | 1.4.1 的 `HandlerWrapper` 只提供 `removeCallbacksAndMessages(Object)` | 0007：6 处改为 `removeCallbacksAndMessages(null)` |
| 用到 media3 1.5.0+ API | `ForwardingSimpleBasePlayer.java:218`（`Period.adPlaybackState` private）、`PlaybackService.java:653`（`SessionPlayer.setPlayer`） | 1.4.1 的 `Period.adPlaybackState` 是 private（1.5.0 才 public）；1.5.0 的 `ForwardingSimpleBasePlayer.setPlayer` 在 1.4.1 不存在 | 0007：删除 `.setAdPlaybackState(...)`（`PeriodData.Builder` 默认即 `AdPlaybackState.NONE`，语义等价）；在项目自带的 `ForwardingSimpleBasePlayer` 补 `protected final void setPlayer(Player)` |
| media3 1.9.0+ API 缺失 | `ArtworkBitmapLoader.java:36/36/72`（`MediaSession.getBitmapDimensionLimit`、`DataSourceBitmapLoader.Builder`） | `MediaSession.getBitmapDimensionLimit(Context)` 1.9.0 才引入；`DataSourceBitmapLoader.Builder` 与 `setMaximumOutputDimension` 是 1.5.0 才引入，1.4.1 只有 3 个公开构造函数 | 0007：本地复现 `bitmapDimensionLimit(Context)`（读取 `config_mediaMetadataBitmapMaxSize`，API<27 取 320dp 下限）；**0008**：新增 `LimitedBitmapLoader implements BitmapLoader`，用 1.4.1 的 `DataSourceBitmapLoader` 构造函数 + `inSampleSize` 上限解码（等价 1.5.0 行为）。已从 media3-datasource 1.4.1/1.5.0 sources 逐一核对 |
| 降级依赖 API 缺失 | `VodBrowse.java:56/62`、`LiveBrowse.java:36/97`（`ImmutableList.toImmutableList()` 非 public）；`VerificationWebView.java:76`（`WebMessageCompat.getType/TYPE_STRING`）；`UpdateService.java:63`（`ServiceCompat.startForeground` 4 参）；`ResUtil.java:130`（`ContextCompat.getDisplayOrDefault`）；`TrackDialog.java:172`（`dismissNow()`） | 0001 为 API 19 降级后：guava 32.1.3-android 的 `toImmutableList` 是 package-private（33.8.0 起 public）；webkit 1.4.0 无 `WebMessageCompat.getType()`；core 1.9.0 无 4 参 `startForeground`/`getDisplayOrDefault`（1.12.0 起）；appcompat 传递的 fragment 太旧无 `dismissNow()`（1.6.2 起） | 0007：`gradle/libs.versions.toml` 升 `guava 33.8.0-android` / `webkit 1.12.0`，新增 `core 1.13.1`、`fragment 1.6.2` 并在 `app/build.gradle` 显式 `implementation`。以上版本均满足 minSdk 19 |
| Material 组件 API 变更 | `ModuleUtil.java:67`（两处符号）、`ModuleActivity.java:79`（以及 `ModuleFragment` 同款） | material 1.11.0 的 `CircularProgressIndicator` 没有 `setWaveSpeed()` | 0007：直接删除该行调用（原作用仅 onDestroy 时关波形），不改用语义不同的 `setIndeterminate` |
| 其他 API 变更 | `PermissionUtil.java:52/53`（`PermissionX.permission.POST_NOTIFICATIONS`）、`AppDatabase.java:47`（`fallbackToDestructiveMigration(true)`）、`BaseSideSheetDialog.java:64`（`SideSheetDialog.setFitsSystemWindows`）、`CustomWallView.java:157`（`Player.mute()`） | PermissionX 1.6.1 无 `PermissionX.permission` 嵌套类；room 2.6.1 的 `fallbackToDestructiveMigration` 只有无参版；`SideSheetDialog` 无 `setFitsSystemWindows`；media3 1.4.1 无 `Player.mute()`（1.9.0 才加） | 0007：改用 `Manifest.permission.POST_NOTIFICATIONS`；改无参 `fallbackToDestructiveMigration()`；改为 `window.getDecorView().setFitsSystemWindows(false)`；改为 `player.setVolume(0f)` |

## 0008 补充说明

0007 自查时只替换了 `ArtworkBitmapLoader` 中的 `MediaSession.getBitmapDimensionLimit`，遗漏了同一行的 `new DataSourceBitmapLoader.Builder(context)`——1.4.1 的 `DataSourceBitmapLoader` 没有 `Builder` 类（源码实证：只有 `DataSourceBitmapLoader(Context)` 等 3 个构造函数，`DataSourceBitmapLoader$Builder` 在 1.4.1 classes.jar 中不存在，1.5.0 才引入）。0008 用内部类 `LimitedBitmapLoader` 桥接 1.4.1 的 `DataSourceBitmapLoader`/`DefaultDataSource.Factory`/`DataSourceUtil.readToEnd`/`BitmapUtil.decode`，保留「最大输出尺寸 = bitmapDimensionLimit * 2 - 1」的原有语义。补丁只改 `ArtworkBitmapLoader.java`（0001 已计过该文件差异），两树差异条目数仍为 **66**。

## 已验证

- 8 个补丁在干净 `src-clean` 上按序 `git apply --check` + `apply` 全部 exit 0，零 fuzz、零 `.rej`/`.orig`。
- 打完 0001–0008 的树与 `src-patched/` `diff -qr` **差异 0**。
- 两树差异条目数（`diff -rq` 口径）稳定为 **66**。
- 全部 38 条日志错误已逐条映射到 0007/0008 的改动点。

## 下一步

把 `ok-tv-build-both.zip` 里的 `patches/0007-app-module-api-compat-fixes.patch` 与 `patches/0008-artwork-loader-no-builder.patch` 一并上传仓库 `patches/` 目录（若之前已上传 0007 也建议用新版覆盖，确保 0007 含 `bitmapDimensionLimit` 本地复现），再重跑。若还有新错，继续发日志。

---

# build_log_7 分析（2026-12-21 01:59–02:00 UTC）

## 一句话

**这次不是编译失败：8 个补丁全部 `git apply` 成功（日志明确 `补丁目录 patches，共 8 个`、`全部补丁应用完成，无残留`），失败发生在「配置 Android SDK」步骤——`android-actions/setup-android@v3` 默认执行 `sdkmanager tools platform-tools`，而新版 SDK 仓库已移除 `tools` 包，报 `Warning: Failed to find package 'tools'` 后 exit 1。**

## 日志证据

```
5_应用补丁.txt
  补丁目录 patches，共 8 个
  >>> git apply patches/0001 ... 0008
  === 检查残留 ===
  全部补丁应用完成，无残留

6_设置 JDK 17.txt          actions/setup-java@v4 temurin 17 OK
7_配置 Android SDK.txt
  Found preinstalled sdkmanager ... Pkg.Revision=20.0
  Wrong version in preinstalled sdkmanager
  Downloading commandline tools ...12266719...
  [command] .../cmdline-tools/16.0/bin/sdkmanager tools
  Warning: Failed to find package 'tools'
  Error: The process '.../sdkmanager' failed with exit code 1
  → ##[error]Process completed with exit code 1
```

后续的 `安装 SDK 平台与构建工具`、「生成 local.properties」、「编译 APK」因默认 `if: success()` 全部被跳过；`收集 APK` 为空、无 APK artifact。

## 根因与修法

`android.yml` 里：

```yaml
- name: 配置 Android SDK
  uses: android-actions/setup-android@v3
```

该 action 的默认输入 `packages` 是 `tools platform-tools`。Google 新版 SDK 仓库已没有旧版 `tools` 包，所以 `sdkmanager tools` 直接报错。改为不使用该 action，直接用 runner 自带的 `sdkmanager`：

1. 解析 `$SDKMANAGER`（优先 `$BASE/cmdline-tools/latest/bin/sdkmanager`，兜底 `find`）并导出到 `GITHUB_ENV`；
2. `yes | "$SDKMANAGER" --licenses` 接受许可；
3. 显式安装 `build-tools;37.0.0`、`platform-tools`；
4. `platforms;android-37` 依次回退 `android-37.0 / 37.1 / 37.2`，装到后软链成 `android-37`（与 `build-both.yml` 的兜底逻辑一致）。

已更新 `ok_tv_kitkat/ci/android.yml`（用户仓库当前使用的版本）与 `_e2e/.github/workflows/android.yml`。

## 下一步

把 `ok_tv_kitkat/ci/android.yml` 覆盖仓库的 `.github/workflows/android.yml` 后重跑。补丁与源码方面本轮无新增改动（仍为 0001–0008）。

---

# build_log_7 分析（第二轮，双构建 build-both.yml，2026-12-21 04:09–04:21 UTC）

## 一句话

**这次已经走到资源合并阶段：clean 树（minSdk 24）`BUILD SUCCESSFUL in 8m 28s`，两个 flavor 全部产出；patched 树 Java 编译已通过（0007/0008 生效），失败在 `:app:mergeMobileReleaseResources`——minSdk 19 触发 AGP 构建期把 vector drawable 预渲染成 PNG，而 `mobile/res/drawable/ic_seek_chevron.xml` 里 `android:strokeColor="@color/black"` 是资源引用，AGP 的 `VdPath` 解析器不支持。**

## 日志证据

```
0_build.txt
  # clean 构建（无补丁）
  > Task :app:assembleLeanbackRelease
  > Task :app:assembleMobileRelease
  BUILD SUCCESSFUL in 8m 28s
  141 actionable tasks: 135 executed, 6 from cache

  # patched 构建（0001-0008 已应用，日志无 .rej）
  > Task :app:mergeMobileReleaseResources FAILED
  Execution failed for task ':app:mergeMobileReleaseResources'
  > Error while processing .../build-patched/app/src/mobile/res/drawable/ic_seek_chevron.xml :
      Can't process attribute android:strokeColor="@color/black":
      references to other resources are not supported by build-time PNG generation.
    File was preprocessed as vector drawable support was added in Android 5.0 (API level 21)
  Caused by: com.android.ide.common.vectordrawable.ResourcesNotSupportedException
    at com.android.build.gradle.tasks.MergeResources$MergeResourcesVectorDrawableRenderer.generateFile
  161 actionable tasks: 149 executed, 12 from cache
  BUILD FAILED in 3m 59s
```

另：`leanback` 的 vector 没有 `strokeColor="@..."`，所以 leanback 的资源合并没有报这个错；只有 `mobile/drawable/ic_seek_chevron.xml` 踩中。`strings.xml` 的 `Ignoring element '{...}g'` 与 `Multiple substitutions specified in non-positional format of string resource` 都只是告警，不阻塞构建。

## 根因（查 AGP 源码确认）

反查本地 AGP 8.1.4 的 `gradle-8.1.4.jar` → `MergeResources$MergeResourcesVectorDrawableRenderer.generateFile`（AGP 9.5.3 同为该路径），异常来自 `sdk-common` 的 `com.android.ide.common.vectordrawable.VdPath.setNameValue`：

```java
if (value.startsWith(SdkConstants.PREFIX_RESOURCE_REF) && PATH_FILL.equals(name)) {
    // Ignore the android resource in "android:fillColor" present in the new material icons.
    value = "#000000";
}
if (value.startsWith(SdkConstants.PREFIX_RESOURCE_REF)) {   // PREFIX_RESOURCE_REF = "@"
    throw new ResourcesNotSupportedException(name, value);
}
```

按源码逐条核对全部 vector drawable（main/mobile/leanback 共 124 个）后，受影响的三类：

| 属性 | 现象 | 处理 |
|---|---|---|
| `path android:strokeColor="@..."` | **硬失败**：抛 `ResourcesNotSupportedException`（本次 `ic_seek_chevron.xml` 的 `@color/black`、`@color/white`） | 改字面量 `#000000` / `#FFFFFF` |
| `path android:fillColor="@..."` | **不报错但静默改写成 `#000000`**：110 个图标原本 `@android:color/white`，在 API<21 的生成 PNG 里会变成黑色（深色 TV 界面上直接看不见）；`ic_seek_chevron` 的 `@android:color/transparent` 会被填成实心黑 | 改字面量 `#FFFFFF` / `#00000000` |
| `vector android:tint="@..."` | `VdTree.parseSize` 只在 `value.startsWith("#")` 时才设置 `mRootTint`，`@color/white`（71 个）在 API<21 的 PNG 上被忽略 | 改字面量 `#FFFFFF` |

另有 24 个 `tint="?attr/colorControlNormal"`（21）/`?attr/colorOnSurface`（2）/`@color/amber_300`（1，定义不在这棵树里，来自依赖 AAR）保持原样：`?attr` 依赖主题无法静态求值；`amber_300` 无法离线拿到确切值。它们在 API<21 上只是 tint 被忽略，按 fillColor 字面量（白色）渲染，不影响构建、不影响 API≥21。

> 为什么不用 `vectorDrawables.useSupportLibrary = true` 绕开 PNG 生成：本项目大量图标用在 `RemoteViews`（桌面小部件 `ic_widget_*`）、通知 `ic_notification` 等不走 AppCompat 的地方，API 19 上没有 PNG 会直接崩/空白。

## 修法：补丁 0009-vector-drawable-literal-colors.patch

- 修改 `app/src/{main,mobile,leanback}/res/**` 下 **111 个 vector drawable**（main 26、mobile 53、leanback 32），仅替换上述 4 类属性值，不动结构和 `pathData`：
  - `fillColor="@android:color/white"` → `#FFFFFF`
  - `fillColor="@android:color/transparent"` → `#00000000`
  - `strokeColor="@color/black"` → `#000000`，`strokeColor="@color/white"` → `#FFFFFF`
  - `tint="@color/white"` → `#FFFFFF`
- 修改后复核：所有 vector 中已无 `strokeColor="@..."`、`fillColor="@..."`、gradient `<item android:color="@...">`（硬阻塞 0）。
- 补丁 0009 大小 108 KB；与 0001–0008 无文件交集（`ic_browse_keep_filled.xml` 是 0001 新增文件，0009 只是继续改它）。

## 已验证

- `_tools/verify0009`：在干净 `src-clean` 上按序 `git -c core.autocrlf=false apply` 0001→0009 全部 exit 0，零 fuzz、零 `.rej`/`.orig`；与 `src-patched` `diff -rq` 差异 0。
- 两树差异条目数（`diff -rq` 口径）= **176**（`Files differ` 171 + `Only in` 5），workflow 期望值已同步 66→176。
- 按 `VdPath`/`VdTree` 规则重扫全部 vector：硬阻塞 0；剩余 24 个非字面量 tint 已记录在案。

## 下一步

把 `ok-tv-build-both.zip` 里的 `patches/0009-vector-drawable-literal-colors.patch` 上传仓库 `patches/` 目录后重跑 `build-both.yml`。若资源合并通过后链接阶段还有新错（例如 minSdk 19 下其它资源属性被 aapt2 拒绝），继续发日志。

---

# logs_137128893646 分析（build-both.yml，2026-12-21 07:31 UTC）

## 一句话

**连编译都没进：仓库里的 `src-clean/` 不完整（缺 `gradle/libs.versions.toml` 与 `gradle/wrapper/gradle-wrapper.properties`），工作流回退去 clone 上游 `release` HEAD，而上游已从补丁基线 `9d41f2e0` 前进到 `633bc82a`，0001 的 4 个 hunk 全部 `patch does not apply`。**

## 日志证据

```
1_准备 clean 源码
  !! src-clean/ 结构不完整，缺少: gradle/libs.versions.toml gradle/wrapper/gradle-wrapper.properties
  !! 自动回退：从 FongMi/TV@release 现场 clone
  上游检出完成：633bc82a93d427edf70b757cb5c1183e7459c039 Merge fongmi into release
  === 最终 build-clean 顶层 ===
  app build.gradle buildSrc catvod chaquo gradle ... newpipe nodejs other ... scripts ... website

2_准备 patched 源码并打补丁
  仓库无 src-patched/，从 clean 复制一份再逐条打补丁
  补丁目录 ../patches，共 9 个
  >>> git apply --check 0001-android4-kitkat-full-support.patch
  error: patch failed: app/build.gradle:20
  error: patch failed: app/src/main/java/com/fongmi/android/tv/dlna/OkHttpStreamClient.java:55
  error: patch failed: app/src/main/java/com/fongmi/android/tv/dlna/SocketHttpStreamServer.java:30
  error: patch failed: gradle/libs.versions.toml:1
  ##[error]Process completed with exit code 1
```

之后编译/收集 APK 全部未发生（无 `BUILD SUCCESSFUL`、无 `*_build.txt`，artifacts 为空）。

## 两个根因

**① 仓库里的 `src-clean/` 缺文件。** 交付树里上游自带的 `src-clean/.gitignore` 含 `*.properties` 规则，实测（`git init && git add -A` 后 `git status --ignored`）会忽略：

```
s/gradle.properties
s/gradle/gradle-daemon-jvm.properties
s/gradle/wrapper/gradle-wrapper.properties
s/app/src/androidTest/
```

所以把 `src-clean/` 直接推进 git 时，gradle 相关文件会被静默丢掉，工作流的结构检查判「不完整」并走回退。

**② 回退 clone 用的是会漂移的 `release` HEAD。** 上一轮（04:08 UTC）clone 到的还是 `9d41f2e0 Merge fongmi into release`，0001–0008 零 fuzz；这一轮（07:31 UTC）上游已推到 `633bc82a`，目录多了 `newpipe/other/scripts/website`，并改动了 `app/build.gradle`、`OkHttpStreamClient.java`、`SocketHttpStreamServer.java`、`gradle/libs.versions.toml` —— 正好是 0001 报错的 4 个文件。补丁是针对快照写的，回退不能再跟 HEAD。

## 修法

1. **workflow 回退钉死快照**：`env.UPSTREAM_COMMIT: 9d41f2e0c803c1ebf03e5b1fb6f9b0dd9245ac50`；回退时 `git init` + `git fetch --depth 1 origin $UPSTREAM_COMMIT` + `checkout FETCH_HEAD`，失败再走 `codeload.github.com/.../tar.gz/$UPSTREAM_COMMIT` 解包；拉完再用 `missing_in build-clean` 做一次结构防呆。
2. **交付树删除嵌套忽略文件**：`src-clean/.gitignore`、`src-patched/.gitignore` 移除（两份同时删，两树差异条目数仍为 176；补丁链不涉及它们）。这样用户重新推送整棵源码树时 `gradle.properties` / `gradle-wrapper.properties` 不会再被 `*.properties` 吞掉。
3. 仓库现状**不必先修**：就算 `src-clean/` 仍是残缺的、`src-patched/` 仍缺失，新 workflow 也会直接从固定快照 `9d41f2e0` 拉取并现场应用 0001–0009。

## 已验证

- 删除 `.gitignore` 后重新在干净 `src-clean` 上按序 `git apply` 0001→0009：全部 exit 0，零 `.rej`/`.orig`，与 `src-patched` `diff -rq` 差异 0；两树条目数仍为 176。
- 0009 在上一轮已验证（111 个 vector 字面量化，硬阻塞 0）。
- workflow YAML 解析通过。

## 下一步

用新版 `ok-tv-build-both.zip` 里的 `.github/workflows/build-both.yml` 覆盖仓库的工作流（`patches/` 已含 0009，无需再动；`src-clean/` 残缺也不影响，会走固定快照回退），重跑即可。更彻底的做法：把 zip 里的 `src-clean/`、`src-patched/` 完整覆盖进仓库（新版已去掉 `.gitignore` 陷阱）。

---

# build_log_10 分析（build-both.yml，2026-12-21 10:35–10:52 UTC）

## 这一轮走到了哪

| 步骤 | 结果 |
|---|---|
| 3 准备 clean 源码 | `src-clean/ 结构完整，使用仓库自带源码树`（不再回退 clone） |
| 4 准备 patched 源码并打补丁 | `src-patched/ 结构完整，使用仓库自带源码树（已含补丁）` → `自带补丁版本，跳过 git apply` |
| 5 核对两份源码版本 | `两树差异条目数 = 177`（期望写的是 176 → 软告警）；`clean.minSdk=24  patched.minSdk=19` |
| 6/7/8 JDK21 + SDK + local.properties | 全部通过 |
| 9 编译 clean | **`BUILD SUCCESSFUL in 10m 44s`**，`141 actionable tasks: 135 executed, 6 from cache` |
| 11 收集 APK | 4 个 clean APK：`clean-mobile-armeabi_v7a.apk`(9.7M)、`clean-mobile-arm64_v8a.apk`(9.9M)、`clean-leanback-arm64_v8a.apk`(9.9M)、`clean-leanback-armeabi_v7a.apk`(9.7M) |
| 12 上传 clean | `apk-clean-10` 上传成功，33056775 bytes，Artifact ID 17430362356 |
| 10 编译 patched | `:app:mergeMobileReleaseResources` **已通过**（0009 生效，不再报 strokeColor）；停在 `:app:compileMobileReleaseJavaWithJavac FAILED`，**1 error**，`BUILD FAILED in 6m`（169 tasks: 156 executed, 13 from cache） |
| 13 上传 patched | 无文件，跳过 |

结论：**clean 对照组已经能用**；patched 从「资源合并失败」推进到「Java 编译最后一个错」。

## 唯一报错

```
app/src/mobile/java/com/fongmi/android/tv/ui/activity/ScanActivity.java:22: error:
ScanActivity is not abstract and does not override abstract method
possibleResultPoints(List<ResultPoint>) in BarcodeCallback
public class ScanActivity extends BaseActivity implements BarcodeCallback {
1 error  5 warnings
```

## 根因

补丁 0001 为兼容老设备把 `com.journeyapps:zxing-android-embedded` 从 4.3.0 降到 3.6.0（连带 `com.google.zxing:core` 3.5.4 → 3.5.3，`ANDROID4-SUPPORT.md` 记为 minSdk 24→14）。两个大版本的 `BarcodeCallback` 接口不同：

- 4.x：`possibleResultPoints(List<ResultPoint>)` 有默认空实现，实现类可以不写；
- 3.x：它是**抽象方法**，`ScanActivity implements BarcodeCallback` 只实现了 `barcodeResult(...)`，于是 javac 报「不是抽象类且未覆盖抽象方法」。

`ScanActivity` 来自 `src/mobile`，而 `leanback` 没有这个源集文件，所以这一轮只报 mobile 的错（leanback 的 Java 编译在 mobile 之后，本轮未走到）。

## 修法：补丁 0010

`patches/0010-scan-activity-barcode-callback.patch`（1 文件，+6 行）：

- 加 `import com.google.zxing.ResultPoint;`
- 在 `barcodeResult` 之后补空实现：

```java
@Override
public void possibleResultPoints(List<ResultPoint> resultPoints) {
    // zxing-android-embedded 3.x 的 BarcodeCallback 把该回调声明为抽象方法，4.x 才给了默认实现
}
```

该回调只用于给扫码取景框画「结果点」装饰，空实现不影响扫码/权限/结果处理。

## 差异条目数与 `.gitignore`

本轮打印 177 但 workflow 期望 176，软告警。多出来的 1 条不是补丁问题，而是**仓库里旧的 `src-clean/.gitignore` 还留着**（新交付树已删掉两边的 `.gitignore`，但 push 不会删除远端旧文件），`diff -rq` 把它算成一条 `Only in src-clean: .gitignore`。

处理：workflow 校验改为 `diff -rq --exclude=.gitignore`，期望值同步为 **177**（176 + 0010 对 `ScanActivity.java` 的 1 条新 `Files differ`）。以后无论仓库里有没有残留 `.gitignore` 都稳定。

## 已验证

- `_pkg/src-clean` 干净树按序 `git apply` 0001→0010（含 `--check`）：全部通过，零 `.rej`/`.orig`，与 `_pkg/src-patched` `diff -rq` = 0。
- `diff -rq --exclude=.gitignore _pkg/src-clean _pkg/src-patched` = 177。
- workflow YAML 解析通过；交付包重建并端到端复验通过。

## 重要：只传 patch 不会生效

这一轮工作流走的是 **「仓库自带 src-patched/ → 跳过 git apply」** 分支，所以只把 `0010-*.patch` 传到 `patches/` **不会**被应用，必须二选一：

1. 把新版交付包里的 `src-patched/`（至少 `app/src/mobile/java/com/fongmi/android/tv/ui/activity/ScanActivity.java`）一起推到仓库；或
2. 删掉仓库里的 `src-patched/` 目录（或用旧版 workflow 走现场打补丁），让工作流改走「复制 clean → 按序 git apply 0001–0010」。

推荐做完第 1 种后再核对一次「两树差异条目数 = 177（期望 177）」，说明带的 patched 树确实是含 0010 的新版。
