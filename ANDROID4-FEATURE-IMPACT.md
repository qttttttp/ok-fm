# 安卓 4.4 改造对功能的影响 —— 尤其「解析视频地址」

结论先说：**主 app 的播放链路完整保留；解析能力的上限取决于「装没装 QuickJS 插件」，而不取决于主 app 降到 minSdk 19。**

---

## 一、为什么「解析视频地址」是唯一需要单独说清的功能

项目中所有 JS 源解析都收敛到同一个入口：

```java
// catvod/src/main/java/com/github/catvod/utils/Js.java
public synchronized CompletableFuture<String> evalAsync(String source, String options) {
    if (closed) throw new IllegalStateException("Script owner closed");
    CompletableFuture<String> result =
        RuntimeModule.QUICKJS.entry(QuickJsRuntime.class).evaluate(source, options);
    ...
}
```

而 `Spider` 里是直接持有它的：

```java
// catvod/src/main/java/com/github/catvod/crawler/Spider.java:31
public final Js js = new Js();
```

全仓库检索确认：**没有第二套 JS 引擎**（无 Rhino、无 `ScriptEngine`、无 WebView `evaluateJavascript` 兜底）。所以：

> JS 解析能力 = QuickJS 插件能力。插件在，解析在；插件不在，JS 类源全部失效。

---

## 二、关键机制：插件是独立 APK，不随主 app 降级

`runtime/build.gradle` 里对每个 runtime 插件 APK 的 API 底线做了**逐模块硬编码**，注释原文：

```gradle
// 各独立 runtime 插件 APK 的 API 底线。主 app 已降到 19，但插件 APK 是单独安装的应用，
// 各自受其上游约束（Chaquopy / MLKit / ONNX Runtime），因此在这里逐模块固定，
// 不跟随 libs.versions.minSdk。
def runtimeMinSdk = [
        python : 24,   // Chaquopy 17.x 底线 24
        ocr    : 21,   // com.google.mlkit:text-recognition 16.0.1 底线 21
        silero : 24,   // com.microsoft.onnxruntime:onnxruntime-android 1.32.0 底线 24
        quickjs: 24,   // quickjs/libs/runtime-release.aar 预编译声明 minSdkVersion=24，无法随主 app 降到 19
]
def moduleMinSdk = runtimeMinSdk.getOrDefault(module, libs.versions.minSdk.get().toInteger())
```

这带来一个**必须接受的分层事实**：

| 组件 | minSdk | 说明 |
|---|---|---|
| 主 app | **19** | 已改造，Android 4.4 可装可跑 |
| QuickJS 插件 | **24** | 预编译 AAR 声明 24，动不了 |
| Python 插件 | **24** | Chaquopy 上游底线 |
| Silero 插件 | **24** | ONNX Runtime 上游底线 |
| OCR 插件 | **21** | MLKit 上游底线 |

**含义**：在 Android 4.4（API 19）上，主 app 能装能启动能播放，但**装不上 QuickJS 插件**（系统会拒绝安装 minSdk 24 的 APK）。所以在 API 19 上，JS 类型的源无法解析。

---

## 三、API 19 上「解析视频地址」到底还剩什么

按源的类型分，结论不同。这是最容易误判的地方：

| 源类型 | 依赖 | API 19 可用性 | 说明 |
|---|---|---|---|
| **JSON / 规则类源**（`type:0`、`type:1`） | 纯 `Net` + `OkHttp` + Gson | **完整可用** | 走 HTTP 请求 + JSON 字段映射，不碰 JS 引擎 |
| **XML/CMS 采集源** | `Net` + 解析器 | **完整可用** | 同上 |
| **JS 类源**（`type:3`，spider 为 js 文件） | **QuickJS 插件** | **不可用**（API 19） | 插件 minSdk 24，装不上 |
| **Python 类源** | Python 插件 | **不可用**（API 19） | 插件 minSdk 24 |
| **内置 `Spider`（Java）** | 主 app dex | **完整可用** | 编译进主 app |

也就是说：改造**没有削弱解析逻辑本身**，被限制的是「在 API 19 上运行 JS/Python 插件」这一能力——而这个限制来自插件上游，不是本次改造引入的。

---

## 四、插件加载机制对 API 19 本身是兼容的

有人会担心「就算能装上，插件在旧系统上也加载不了」。源码里这块是**专门处理过低版本**的：

```java
// RuntimeModule.java — 低版本必须显式给 DEX 优化目录
private String optimizedDirectory(Metadata metadata) throws IOException {
    if (this == PYTHON) return directory(metadata).getPath();
    if (Build.VERSION.SDK_INT >= 26) return null;      // 26+ 由系统托管
    File directory = new File(Runtime.context().getCodeCacheDir(),
            "runtimes/" + id + "/" + metadata.abi + "/" + metadata.digest);
    if (!directory.isDirectory() && !directory.mkdirs() && !directory.isDirectory())
        throw new IOException("Unable to create runtime DEX cache");
    return directory.getPath();
}
```

`DexClassLoader` 的 `optimizedDirectory` 参数在 API 26 起才允许传 null，这段正是为 API < 26 兜的。

但加载流程里有一句硬校验，会把版本不够的插件挡掉：

```java
// verifyMetadata 附近
if (!getEntryClass().isEmpty())
    if (!getEntryClass().equals(json.getString("entryClass"))
        || !Integer.valueOf(1).equals(json.opt("javaApi"))
        || (info.applicationInfo.flags & ApplicationInfo.FLAG_HAS_CODE) == 0)
        throw new IOException("Incompatible Java runtime");
```

结论：**加载器兼容 API 19，但插件包自己的 minSdk 24 决定了它在 API 19 上根本装不进来。** 两层限制叠加，结果一样。

---

## 五、主 app 侧被改造动过的、与解析相关的点

补丁 0001 对解析链路有 4 处直接改动，全部是**降级适配**，不是功能删减：

### 1. OkHttp 5 → 3.12.13（`NetRequest.java`）

```java
// 旧：RequestBody.create(MediaType, String) 已被 OkHttp 5 移除
// 新：网盘/DLNA 共 4 处改为 3.12 的签名
RequestBody.create(MediaType.parse(...), bytes)
```

影响面：`SubtitleApi`、`PoTokenWebViewMinter` 里的 `call.timeout().timeout(...)` 语法在 3.12 仍成立，**请求超时控制不受影响**。

### 2. `type-pattern switch` 与 `Objects.requireNonNullElse`

Java 17 语法糖在 API 19 的 D8 上脱糖不完全，已手改为 `if-else` 与显式判空。逻辑等价，无行为变化。

### 3. `java.nio.file` 全量走 core library desugaring

`SubtitleArchive`、`Server`、`Upload`、`Local` 里的 `Files.createDirectories` / `createTempDirectory` 依赖 `desugar_jdk_libs_nio:2.1.5`。已在 `catvod/build.gradle` 打开 `coreLibraryDesugaringEnabled = true`。

**风险点**：脱糖对 `Files` 的支持是**模拟实现**，在 API 19 上 `createTempDirectory` 的原子性与权限位语义与真 JVM 有差异。字幕解压这类操作用得到，建议真机验证（冒烟清单第 13 项）。

### 4. `media3` 1.4.1 的时移三件套

`TimeshiftSession` / `TimeshiftTimeline` / `TimeshiftPlayback` 移入 `androidx.media3.common` 包，配 `ForwardingSimpleBasePlayer`（557 行兼容层）。这是**直播时移**能力，与点播地址解析无关，但同属播放链路。

---

## 六、逐一回答「有没有影响」

| 功能 | 有无影响 | 依据 |
|---|---|---|
| JSON / XML 类源的地址解析 | **无** | 不经过 JS 引擎 |
| JS 类源的地址解析（API 24+） | **无** | 装 QuickJS 插件即可，与改造前一致 |
| JS 类源的地址解析（API 19–23） | **不可用** | 插件 minSdk 24，上游限制 |
| Python 类源（API 19–23） | **不可用** | 同上 |
| 点播起播/拖动/切集 | **无** | media3 1.4.1 + 兼容层 |
| 直播 + 时移 | **无**（API 21+） | `ForwardingSimpleBasePlayer` 路径 |
| 音轨/字幕切换 | **无** | media3 1.4.1 原生 API |
| 字幕解压 | **需真机验证** | `java.nio.file` 脱糖为模拟实现 |
| 扫码 | **无** | zxing 3.6.0 + Camera1（API 19 无 Camera2） |
| DLNA 投屏 | **无** | OkHttp 3.12 签名改写 |
| WebDAV/SMB | **无** | sardine/smbj 均支持 API 19 |
| 本地 HTTP 服务器 | **需真机验证** | 同上，`java.nio.file` 脱糖 |
| 媒体通知控制 | **无** | `setCustomLayout` 是 1.9.0 已有 API |
| 视频转码 | **已移除** | `media3-transformer` minSdk 21，项目未实际使用 |
| 启动动画 | **降级** | `core-splashscreen` 底线 21，API 19–30 只有纯背景色 |

---

## 七、给 API 19 用户的实际建议

1. **优先用 JSON/CMS 类源**。这类源在 API 19 上功能完整，解析链路与高版本无差异。
2. **不要在 API 19 上指望 JS 源**。这不是 bug，是 QuickJS AAR 的 minSdk 24 决定的，改不动（除非自己重编 QuickJS AAR 并把 minSdk 降到 19 —— 那要重编 NDK 产物，工作量远超本次改造）。
3. **API 21–23**：OCR 插件可用（minSdk 21），其余插件仍不可用。
4. **API 24+**：所有插件可用，与改造前完全一致。

---

## 八、一句话总结

> 本次改造把**主 app 的壳**降到 API 19，播放、UI、网络、投屏、字幕、扫码全部保留；
> **解析能力没有被削弱**，只是「JS/Python 插件」这条腿受插件自身 minSdk 24 限制，在 API 19–23 上装不上。
> 换句话说：**能装上的机器上，功能一个没少；装不上的机器上，缺的是插件而不是功能。**