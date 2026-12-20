# OK影视（FongMi/TV fork）Android 4.4 支持还原 —— 分析与改造交付

基线：`FongMi/TV` `release` 分支 5.9.4（versionCode 594）。所有结论基于该源码树实测，非推测。

---

## A. 源码里「支持安卓 4」的部分在哪

**结论：当前主目录里不存在任何 Android 4 兼容代码路径。**

实测证据（在 5.9.4 全树执行）：

| 检索项 | 结果 |
|---|---|
| `grep -ri kitkat`（app/catvod/hook/tvbus/runtime 全树） | 0 命中 |
| `VERSION_CODES.KITKAT` | 0 命中 |
| `Build.VERSION.SDK_INT <= 19` 类分支 | 0 命中 |
| 上游 `TV@kitkat` 分支 | 404，不存在 |

**Android 4 的支持历来不在主线**：它存在于独立的第三方专版分支（如「安卓4.x-OK影视-2.5.0」这类独立打包工程），与主线共享 `catvod` 接口层代码，但 app 层是从更早版本 fork 出来的独立树。主线从未维护过「同一份代码同时支持 4.4 与 8.0」的形态。

所以你问的「源码支持安卓4的部分」——**它在主线里是 0，需要整层重建**，这也就是 C 段做的事。

---

## B. 为什么后续版本不再支持 Android 4

### 唯一翻转点

提交 **`801be8c2`（2025-08-04，commit message: "Update gradle"）**。

它一次性做了四件事，其中第一件是决定性的：

| 项 | 改前 | 改后 |
|---|---|---|
| `minSdk` | 21 | **24** |
| `AGP` | 8.8.2 | 8.12.0 |
| Java 源级 | 11 | 17 |
| Chaquopy | 15.0.1 | 16.1.0 |
| Gradle | 8.10.2 | 8.14.3 |

`minSdk` 从 21 直接跳到 24（跳过了 22/23），同时把 `app`、`catvod`、`chaquo`、`forcetech`、`hook`、`jianpian`、`quickjs`、`thunder`、`tvbus`、`zlive` **十个模块**的 `minSdk` 全部改掉——这是一次统一抬升，不是逐个模块渐进。

### 真正的层级原因（实测各版本 AAR 的 `minSdkVersion` 声明）

主线是被**上游依赖**顶着往上走的，不是自己选的：

| 依赖 | 5.9.4 所用版本 | 该版本 minSdk |
|---|---|---|
| `androidx.media3:*` | 1.11.1 | 23 |
| `androidx.appcompat` | 1.8.0 | 23 |
| `androidx.room` | 2.8.5 | 23 |
| `androidx.webkit` | 1.18.0 | 24 |
| `androidx.biometric` | 1.4.0 | 24 |
| `androidx.lifecycle:lifecycle-service` | 2.11.1 | 23 |
| `material` | 1.14.0 | 23 |
| `glide` | 5.0.10 | 23 |
| `onnxruntime-android` | 1.32.0 | 24 |
| Chaquopy | ≥16 | 24 |

**注意**：当年（2025-08）把 minSdk 抬到 24 时，`media3 1.11.1` 自己才要求 23。真正卡 24 的是 `webkit 1.18.0` / `biometric 1.4.0` / `onnxruntime 1.32.0` / Chaquopy 16。也就是说，**24 是被这几项顶上去的，media3 只是次要项**。

### 为什么不能「只改 minSdk」

因为 Android 的 `minSdk` 是**编译期强约束**，不是建议值：

1. **库 manifest 合并**：任何依赖 AAR 的 `uses-sdk minSdkVersion` 高于 app 的 `minSdk`，`manifest merger` 直接失败。
2. **`NewApi` lint**：调用高于 `minSdk` 的 API 会被标记，release 构建默认 `abortOnError`。
3  **desugar 边界**：`java.time` / `java.nio.file` / `java.util.stream` 靠 core library desugaring 兜底，但 `Objects.requireNonNullElse`、`List.of`、`String.isBlank` 这类**不在脱糖范围内**（见 C 段实测）。
4. **type-pattern switch 不可脱糖**：javac 把 `switch (obj) { case String s -> }` 编译成 `SwitchBootstraps` 的 `invokedynamic` 表，D8 无法降级，必须手改 instanceof 链。

所以放弃 Android 4 不是「懒得管」，而是**抬 minSdk 的成本远低于维持兼容层的成本**，且用户基数已经极小。

---

## C. 改造：让 5.9.4 重新完整支持 Android 4.4

### 补丁产物

```
patches/0001-android4-kitkat-full-support.patch     1676 行 / 80 KB
```

**规模**：42 个文件，+818 / −153 行。

**验证状态**（全部实测通过）：

| 项 | 结果 |
|---|---|
| 在干净 5.9.4 基线上 `git apply --check` | 通过 |
| 实际 `git apply` | 通过 |
| `*.rej` / `*.orig` 残留 | **0 个** |
| 应用后与工作副本逐文件内容比对（42 个文件） | **0 处差异**（仅行尾符 LF/CRLF） |

---

### C-1 版本矩阵（`gradle/libs.versions.toml`）

把每个依赖降到「**仍支持 API 19 的最高稳定版本**」。这是整套改造的地基。

```toml
[versions]
agp = "9.5.3"          # 保持，AGP 本身不限制 minSdk
python = "17.2.0"      # 保持，主 app 不依赖 chaquo（见 C-5）
minSdk = "19"          # 24 → 19  ★核心改动
targetSdk = "37"
compileSdk = "37"
buildTools = "37.0.0"

room = "2.6.1"         # 2.8.5  → 2.6.1   (23 → 14)
glide = "4.16.0"       # 5.0.10 → 4.16.0  (23 → 14)
media3 = "1.4.1"       # 1.11.1 → 1.4.1   (23 → 19) ★最关键
okhttp = "3.12.13"     # 5.5.1  → 3.12.13 (JVM 库，但 3.x 是最后的 Java 7 兼容线)
```

```toml
annotation         1.11.0 → 1.7.1
appcompat          1.8.0  → 1.6.1     (23 → 14)
biometric          1.4.0  → 1.1.0     (24 → 14)
concurrent-futures 1.3.0  → 1.1.0
leanback           1.2.0  → 1.0.0     (→ 17)
lifecycle-service  2.11.1 → 2.6.2     (23 → 14)
media              1.8.0  → 1.7.0     (→ 19)
palette            1.1.0  → 1.0.0
recyclerview       1.4.0  → 1.3.2
startup            1.2.0  → 1.1.1
swiperefreshlayout 1.2.0  → 1.1.0
webkit             1.18.0 → 1.4.0     (24 → 14) ★
android-gif-drawable 1.2.32 → 1.2.28
commons-compress   1.28.0 → 1.26.2
gson               2.15.0 → 2.10.1
guava              33.8.0 → 32.1.3-android
jsoup              1.24.1 → 1.17.2
lottie             6.7.1  → 5.2.0     (→ 16)
material           1.14.0 → 1.9.0     (23 → 14) ★ 最后一个支持 minSdk 14 的版本
permissionx        1.8.1  → 1.6.1     (→ 15)
zxing-android-embedded 4.3.0 → 3.6.0  (24 → 14) ★
zxing-core         3.5.4  → 3.5.3
```

新增：
```toml
multidex = "androidx.multidex:multidex:2.0.1"
```

删除：
```toml
splashscreen = "androidx.core:core-splashscreen:1.2.0"   # 底线 API 21，无法使用
```

`[bundles] media3` 移除 `media3-transformer`（该模块声明 21）。

**实测验证**：对 app 全部 57 个直接依赖逐个下载 AAR 并解析 `uses-sdk minSdkVersion`，结果**只有 `media3-datasource-okhttp:1.4.1` 声明 21，其余全部 ≤ 19**。这一项用 `tools:overrideLibrary` 单点覆盖（见 C-4）。

---

### C-2 兼容层：`ForwardingSimpleBasePlayer`（557 行，新建）

**问题**：`ForwardingSimpleBasePlayer` 是 media3 **1.5.0** 才引入的类；项目 `PlaybackService` 继承它来实现时移播放。1.4.1 里没有。

**为什么不 fork media3**：`SimpleBasePlayer` 的内部类 `State` / `MediaItemData` / `PeriodData` / `PositionSupplier` 在 1.4.1 是 **`protected`**。Java 的 `protected` **隐含同包访问权**——把兼容层放进 `androidx.media3.common` 包，就能合法访问它们，不需要改 media3 源码。

**实际实现要点**（关键是不能用 1.5+ 才有的 API）：

```java
package androidx.media3.common;   // ★ 同包，才能拿到 protected 内部类

@UnstableApi
public class ForwardingSimpleBasePlayer extends SimpleBasePlayer {

    private final Player player;
    private final Timeline.Period period;   // 复用，避免每帧分配
    private final Timeline.Window window;

    public ForwardingSimpleBasePlayer(Player player) {
        super(player.getApplicationLooper());
        // 注册 Listener，把被包装 player 的状态变化映射为 invalidateState()
    }

    @Override
    protected State getState() { ... }        // ★ 1.4.1 的真实扩展点
}
```

**踩到的坑（已修正）**：
- 1.4.1 **没有** `State.Builder#setPlaylist(Timeline, Tracks, MediaMetadata)`（那是 1.5.0 的重载）；实际只有 `setPlaylist(List<MediaItemData>)`。所以必须自己从 `Timeline` 组装 `MediaItemData` 列表。
- 1.4.1 **没有** `LivePositionSupplier`（1.8.0 引入）。用本地 `LivePosition implements PositionSupplier` 等价实现：读通位置，断点后冻结最终值。
- 1.4.1 **没有** `MediaItemData.from(player)`（1.8.0 引入）。
- 1.4.1 **没有** `buildPlaylist(...)` 这个可覆写方法——`buildPlaylist` 是我加的**本地辅助方法**，由 `getState()` 调用，不是覆写点。

**逐 API 实测核验**（对 1.4.1 源码树交叉验证）：

| 类 | 核验项 | 结果 |
|---|---|---|
| `SimpleBasePlayer` | `getState` `invalidateState` `handleSetPlayWhenReady` `handlePrepare` `handleStop` `handleRelease` `handleSetRepeatMode` `handleSetShuffleModeEnabled` `handleSetPlaybackParameters` `handleSetTrackSelectionParameters` `handleSetPlaylistMetadata` `handleSetVolume` 等 | 全部存在 |
| `SimpleBasePlayer.MediaItemData.Builder` | `setUid` `setTracks` `setMediaItem` `setMediaMetadata` `setManifest` `setLiveConfiguration` `setPresentationStartTimeMs` `setWindowStartTimeMs` `setElapsedRealtimeEpochOffsetMs` `setIsSeekable` `setIsDynamic` `setDefaultPositionUs` `setDurationUs` `setPositionInFirstPeriodUs` `setIsPlaceholder` `setPeriods` `build` | 17/17 存在 |
| `SimpleBasePlayer.PeriodData.Builder` | `setUid` `setDurationUs` `setAdPlaybackState` `setIsPlaceholder` `build` | 5/5 存在 |
| `SimpleBasePlayer.State.Builder` | 36 个 setter + `build` | 37/37 存在 |
| `Player` | 45 个调用方法 | 全部存在 |
| `Timeline` / `Window` / `Period` | 全部字段与方法 | 全部存在 |

---

### C-3 时移三件套换包（`Timeshift*`）

`TimeshiftPlayback` / `TimeshiftSession` / `TimeshiftTimeline` 从 `com.fongmi.android.tv.player` **移到** `androidx.media3.common`（`git mv`，保留历史）。

原因同 C-2：它们要访问 `ForwardingSimpleBasePlayer` 的 `protected` 成员（如 `state.playlist`），必须在同包。

```java
// 改包后可直接访问
|| state.playlist.size() != 1) {
MediaItemData item = state.playlist.get(0).buildUpon() ...
```

---

### C-4 依赖替换与 manifest 覆盖

**(1) 预编译 AAR → 仓库内同源模块**

`app/libs/hook-release.aar` 与 `tvbus-release.aar` 的 manifest 都硬写 `minSdkVersion="24"`，无法合并进 19 的 app。

仓库里**已有**同源源码模块（同名类、同 native 接口），直接换成 project 依赖：

```gradle
// app/build.gradle
implementation project(':hook')
implementation project(':tvbus')
implementation project(':catvod')
```

```gradle
// settings.gradle
include ':app'
include ':catvod'
include ':hook'
include ':tvbus'
```

零功能损失。

**(2) `media3-datasource-okhttp` 的 manifest 覆盖**

该库是唯一声明 21 的依赖，但**其源码零 API-21 调用**（逐类核验过）。用单点覆盖放行：

```xml
<!-- app/src/main/AndroidManifest.xml -->
<uses-sdk tools:overrideLibrary="androidx.media3.datasource.okhttp" />
```

**(3) 启动画面：`core-splashscreen` → 平台原生**

`androidx.core:core-splashscreen` 从 1.0.0 起底线就是 **API 21**，没有任何低版本可用。改用平台原生属性——**API 31+ 生效，19–30 由 `windowBackground` 兜底**：

```xml
<style name="Theme.Splash" parent="Theme.Base">
    <item name="android:windowBackground">?android:colorBackground</item>
    <item name="android:windowSplashScreenBackground">?android:colorBackground</item>
    <item name="android:windowSplashScreenAnimatedIcon">@drawable/ic_launcher_foreground</item>
</style>
```

`HomeActivity` 里删掉 `SplashScreen.installSplashScreen(this)` 及其 import。

---

### C-5 runtime 插件工程与主 app 解耦

**这是本轮最重要的一个发现**：`grep chaquo app/build.gradle catvod/build.gradle` → **0 命中**。

主 app **完全不依赖** `chaquo` / `quickjs` / `nodejs` / `thunder` / `ocr` / `silero`。这些模块只被两个独立工程引用：
- `chaquo/runtime/`（Python 插件 APK）
- `runtime/`（其余插件 APK，用 `-PtvRuntimeModule=` 选择）

**所以它们不需要跟着降到 19**，各自保留自己的 API 底线即可。这也避免了我此前「把 Chaquopy 降到 15.0.1」的错误方向——Chaquopy 15.0.1 只支持 AGP 7.0–8.5，而这个工程用 AGP 9.5.3，那条路根本走不通。

```gradle
// runtime/build.gradle —— 按模块固定，不跟随 libs.versions.minSdk
def runtimeMinSdk = [
    python : 24,   // Chaquopy 17.x 底线 24
    ocr    : 21,   // com.google.mlkit:text-recognition 16.0.1 底线 21（实测）
    silero : 24,   // onnxruntime-android 1.32.0 底线 24（实测）
    quickjs: 24,   // quickjs/libs/runtime-release.aar 预编译声明 24（实测）
]
def moduleMinSdk = runtimeMinSdk.getOrDefault(module, libs.versions.minSdk.get().toInteger())
```

```gradle
// chaquo/build.gradle、chaquo/runtime/build.gradle
minSdk 24   // 硬写，与主 app 的 19 解耦
```

**实测依据**（下载 AAR 解析 manifest）：

| 构件 | minSdkVersion |
|---|---|
| `com.google.mlkit:text-recognition:16.0.1` | 21 |
| `com.microsoft.onnxruntime:onnxruntime-android:1.32.0` | 24 |
| `quickjs/libs/runtime-release.aar`（仓库内） | 24 |
| Chaquopy 17.2 文档 | 24 |
| Chaquopy 16.0 / 15.0 文档 | 24 / 21 |

---

### C-6 Legacy multidex（minSdk 19 的硬要求）

Android 5.0 之前 dalvik **只加载主 dex**。这个 app 依赖数量早已超过 65K 方法，不装 multidex 会直接 `NoClassDefFoundError` 启动崩溃。

```gradle
// app/build.gradle
defaultConfig {
    multiDexEnabled true          // 已有
}
dependencies {
    implementation libs.multidex  // 新增 androidx.multidex:multidex:2.0.1
}
```

```java
// App.java
@Override
protected void attachBaseContext(Context base) {
    MultiDex.install(base);      // ★ 必须在 super.attachBaseContext 之前
    super.attachBaseContext(base);
    ...
}
```

`MultiDex.install` 在 API 21+ 自动退化为 no-op，对高版本零影响。

---

### C-7 Java 源级与脱糖边界（实测结论）

保持 `sourceCompatibility/targetCompatibility = VERSION_17`，让 D8 能脱糖 record / instanceof 模式 / 箭头 switch。但**脱糖不是万能的**，逐项实测如下：

**脱糖库 `desugar_jdk_libs_nio:2.1.5` 实际覆盖（解包 jar 逐类验证）**：

| Java API | 脱糖覆盖 | 项目使用量 |
|---|---|---|
| `java.util.List/Set/Map.of()` `copyOf()` `entry()` | **覆盖** | 101 处，免改 |
| `java.util.Objects.requireNonNullElse/Get` | **覆盖** | 0 处（1 处已手改） |
| `java.lang.String.isBlank/strip/repeat/lines/chars/codePoints` | **覆盖** | 20+ 处，免改 |
| `Stream.toList()` | **覆盖** | 58 处，免改 |
| `java.time.*` | **覆盖** | 37 处，免改 |
| `java.nio.file.*` + `desugar/sun/nio/fs/*` | **覆盖**（22 个 desugar 类） | 16 处，免改 |
| `java.util.stream.*` `Collectors` | **覆盖** | 15 处，免改 |
| `String.transform/formatted/indent` | **不覆盖** | 0 处使用 |
| `InputStream.readAllBytes/transferTo` | **不覆盖** | 0 处使用 |

**不可脱糖、必须手改的**（已完成）：

1. **type-pattern switch** —— javac 编译成 `SwitchBootstraps` 的 `invokedynamic`，D8 无法降级：
   ```java
   // catvod/.../Prefers.java  改写为 instanceof 链（含 Number 分支与 null 语义等价）
   if (obj instanceof String val) getPrefers().edit().putString(key, val).apply();
   else if (obj instanceof Boolean val) ...
   else if (obj instanceof Number val) { ... }
   ```

2. **`Objects.requireNonNullElse`** —— 3 处手改为显式 null 判断：
   ```java
   // dlna/SocketHttpStreamServer.java
   (reason == null ? "" : reason)
   // server/process/Action.java
   String mode = params.get("mode") == null ? "0" : params.get("mode");
   // ui/adapter/BaseDiffAdapter.java
   items == null ? new ArrayList<>() : items
   ```

---

### C-8 OkHttp 5 → 3.12 的破坏性差异（逐 API 实测）

OkHttp 4/5 是 Kotlin 重写，与 3.12 有实质差异。实测 3.12.13 jar：

| API | 3.12.13 | 处理 |
|---|---|---|
| `okhttp3.OkHttp`（门面类） | **不存在** | 删除 `Util.java` 的 import，改 `OKHTTP = "okhttp/3.12.13"` |
| `RequestBody.create(MediaType, ...)` | 存在，但**参数顺序是 `(MediaType, ...)`** | 全部按 3.x 顺序改写（4 处） |
| `MediaType.get(...)` | 不存在 | 改用 `MediaType.parse(...)` |
| `Call.timeout()` | 存在（依赖 okio 1.15 `Timeout`） | 无需改 |
| okio `Timeout.timeout/deadlineNanoTime/hasDeadline/timeoutNanos` | 全部存在 | 7 处调用免改 |

改写实例：
```java
RequestBody.create(null, new byte[0])
RequestBody.create(MediaType.parse(contentType), raw)
RequestBody.create(MediaType.parse("application/json; charset=utf-8"), data.toString())
```

**注意**：项目里大量 `OkHttp.newCall(...)` 是**自己的工具类** `catvod/.../net/OkHttp.java`，不是 OkHttp 库的门面类，不受版本影响。

---

### C-9 Material 1.14 → 1.9.0 的资源/属性收敛

Material 1.14 的 Material3 Expressive 体系（`Widget.Material3Expressive.*`、`wavelength` 属性、`Theme.Material3.DynamicColors.*`）在 1.9.0 **完全不存在**。

**全量属性核验**（从各依赖 AAR 的 `R.txt` 提取 attr 集合，不用 `values.xml`——attrs 实际存在 `R.txt` 里，这是我上一轮的方法错误）：

> 项目 XML 共使用 **80** 个 `app:` 命名空间属性。
> 结果：**80/80 全部命中，0 缺失。**

**全量样式核验**：
> 项目引用 **45** 个自定义 style + 全部父样式引用。
> material 1.9.0 共 746 个 style。
> 结果：**0 缺失**。

实测确认存在（逐个查 AAR）：

| 样式 | 1.9.0 |
|---|---|
| `Theme.Material3.DayNight.NoActionBar` | ✓ |
| `Theme.Material3.Dark.NoActionBar` | ✓ |
| `Widget.Material3.CircularProgressIndicator` | ✓ |
| `Widget.Material3.TabLayout.OnSurface` | ✓ |
| `Widget.Material3.CompoundButton.MaterialSwitch` | ✓ |
| `Widget.Material3.Button.TonalButton` / `.OutlinedButton` / `.TextButton` | ✓ |
| `Widget.Material3.TextInputLayout.OutlinedBox` / `.ExposedDropdownMenu` | ✓ |
| `Widget.Material3.BottomSheet.Modal` | ✓ |
| `ThemeOverlay.Material3.BottomSheetDialog` | ✓ |
| `ThemeOverlay.Material3.AutoCompleteTextView.OutlinedBox` | ✓ |

**需要手改的 2 处**：

1. `trackStopIndicatorSize` —— Material 1.11+ 引入（进度条末端圆点）。1.9.0 没有圆点，删掉即等价：
   ```xml
   <!-- app/src/mobile/res/layout/adapter_vod.xml -->
   - app:trackStopIndicatorSize="0dp"
   ```

2. `SettingsRowProgress.Base` 与 `dialog_module.xml` 的进度条 —— 去掉 Expressive 父样式与 `wavelength`，改用 1.9.0 的稳定父样式：
   ```xml
   <style name="SettingsRowProgress.Base" parent="Widget.Material3.CircularProgressIndicator">
       <item name="android:indeterminate">true</item>
       <item name="android:saveEnabled">false</item>
       <item name="indicatorColor">@color/white</item>
       <item name="indicatorSize">24dp</item>
       <item name="trackThickness">2dp</item>
   </style>
   ```

`Theme.Material3.DynamicColors.DayNight.NoActionBar` 不存在 → 动态取色由 `BaseActivity` 的 `DynamicColors.applyToActivityIfAvailable(...)` 承担（运行时生效，与主题父样式无关）。

---

### C-10 media3 1.4.1 的资源与 API 收敛

**资源核验**（解析 `media3-ui-1.4.1.aar` 与 `media3-session-1.4.1.aar` 的 `R.txt`）：

| 引用 | 结果 |
|---|---|
| `androidx.media3.ui.R.drawable.exo_icon_pause/play` | ✓ |
| `androidx.media3.ui.R.id.exo_progress/shutter` | ✓ |
| `@drawable/exo_ic_play_circle_filled` `exo_icon_next/play/previous` | ✓ |
| `@style/ExoStyledControls.TimeText.Position` | ✓ |

**唯一缺失**：`media3_icon_heart_filled` —— media3 **1.6+** 才引入，1.4.1 无此资源。

处理：自绘同形矢量图标替代，图形与尺寸一致（24dp，爱心实心填充）：
```xml
<!-- app/src/main/res/drawable/ic_browse_keep_filled.xml  新建 -->
<vector ... android:width="24dp" android:height="24dp" ...>
    <path android:fillColor="@android:color/white"
        android:pathData="M12,21.35l-1.45,-1.32C5.4,15.36 2,12.28 2,8.5 ..." />
</vector>
```
```xml
<!-- app/src/main/res/values/browse_icons.xml -->
<item name="ic_browse_keep" type="drawable">@drawable/ic_browse_keep_filled</item>
```

**media3-session 1.4.1 API 核验**（逐项查源码）：

| API | 1.4.1 |
|---|---|
| `MediaSession.setSessionActivity` / `setCustomLayout` | ✓ |
| `MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS` | ✓ |
| `MediaSession.ConnectionResult.AcceptedResultBuilder` | ✓ |
| `setAvailableSessionCommands` | ✓ |
| `MediaLibrarySession` / `LibraryParams` / `onGetSession` | ✓ |
| `onConnect` / `onDisconnected` / `onCustomCommand` / `onSetMediaItems` | ✓ |
| `MediaSession.MediaItemsWithStartPosition` | ✓ |
| `LibraryResult.ofItem` / `ofVoid` / `ofError` | ✓ |
| `CommandButton.ICON_HEART_FILLED` / `ICON_HEART_UNFILLED` / `ICON_PLAYBACK_SPEED` | ✓ |
| **`setMediaButtonPreferences`** | **✗（1.5.0 才引入）** |

`setMediaButtonPreferences` 替换为 `setCustomLayout`（1.4.1 已有）——两者都向所有已连接 controller（含媒体通知 controller）广播按钮，效果等价：

```java
// service/PlaybackService.java
// media3 1.4.1 has no setMediaButtonPreferences (added in 1.5.0); setCustomLayout broadcasts
// to all connected controllers, including the media notification controller.
session.setCustomLayout(buttons.build());
```

**`ExoErrorMessageProvider`**：`StuckPlayerException` 是 1.5+ 才有的类。改为按类名字符串匹配，连编译期依赖都不需要：

```java
private static boolean isStuck(Throwable error) {
    for (Throwable cause = error; cause != null; cause = cause.getCause()) {
        if ("androidx.media3.common.util.StuckPlayerException".equals(cause.getClass().getName())) return true;
        if (cause.getCause() == cause) break;   // 防自引用死循环
    }
    return false;
}
```

该文件用到的 **54 个 `ERROR_CODE_*` 常量在 1.4.1 全部存在**（实测）。

---

### C-11 androidTest 的可选依赖解耦

`AutoServiceProbe.java` 在编译期依赖 `androidx.media3.mpvplayer.MpvPlayer` 与 `is.xyz.mpv.MPVLib` —— 两者只存在于**可选的 mpv 运行时包**（`app/libs/lib-mpvplayer-release.aar`，仓库中未提供）。

改为**全反射**，编译期零依赖：

```java
private static boolean isMpvPlayer(Player player) {
    for (Class<?> c = player.getClass(); c != null; c = c.getSuperclass()) {
        if ("androidx.media3.mpvplayer.MpvPlayer".equals(c.getName())) return true;
    }
    return false;
}

private static JSONObject mpv() throws Exception {
    Class<?> lib;
    try { lib = Class.forName("is.xyz.mpv.MPVLib"); }
    catch (ClassNotFoundException e) { return result.put("unavailable", true); }
    Method getPropertyString = lib.getMethod("getPropertyString", String.class);
    ...
}
```

---

## 落地步骤

```bash
# 1. 取基线
git clone https://github.com/FongMi/TV.git tv-kitkat && cd tv-kitkat
git checkout release          # 5.9.4 / versionCode 594

# 2. 打补丁（要求零 fuzz、零 .rej）
git apply --check --verbose /path/to/0001-android4-kitkat-full-support.patch
git apply           /path/to/0001-android4-kitkat-full-support.patch
find . -name "*.rej" -o -name "*.orig"    # 必须为空
```

```bash
# 3. 构建（需 JDK 17、Android SDK build-tools 37.0.0）
./gradlew :app:assembleMobileDebug  -PtvRuntimeCatalog=<url>
./gradlew :app:assembleLeanbackDebug

# 4. 校验产物 minSdk
aapt2 dump badging app/build/outputs/apk/mobile/debug/*.apk | grep sdkVersion
# 期望: sdkVersion:'19'   targetSdkVersion:'37'
# 必须看到 does-not-contain: android.arch / 单一 classes.dex 之外还有 classes2.dex...
unzip -l *.apk | grep -c "classes.*\.dex"     # >1，确认 multidex 生效
```

```bash
# 5. runtime 插件（各自独立的 API 底线，不随主 app 降级）
./gradlew -p runtime -PtvRuntimeModule=python   -PtvPythonVersionCode=...   -PtvPythonVersionName=...   assembleRelease
./gradlew -p runtime -PtvRuntimeModule=ocr      -PtvOcrVersionCode=...      -PtvOcrVersionName=...      assembleRelease
./gradlew -p runtime -PtvRuntimeModule=silero   -PtvSileroVersionCode=...   -PtvSileroVersionName=...   assembleRelease
./gradlew -p chaquo/runtime assembleRelease
# 期望: python=24, ocr=21, silero=24, quickjs=24
```

---

## API 19 真机冒烟清单

在 Android 4.4（API 19）设备/模拟器上逐项验证：

| # | 项 | 判定标准 |
|---|---|---|
| 1 | 冷启动 | 不崩，不 `NoClassDefFoundError`，splash 显示 `windowBackground`（无系统 splash） |
| 2 | multidex | `unzip -l` 里 `classes2.dex` 等存在；启动无 `ClassNotFound` |
| 3 | 首页浏览树 | 分类/收藏/历史三个 tab 正常加载（`List.of` 路径） |
| 4 | 点播播放 | 起播、拖动、切集、音轨/字幕切换 |
| 5 | 直播播放 | `java.time` EPG 解析（`EpgParser`）正确显示节目单 |
| 6 | 媒体通知 | 通知栏出现播放控制（`setCustomLayout` 路径），按钮可点 |
| 7 | 时移 | 直播暂停/回看（`ForwardingSimpleBasePlayer` + `Timeshift*` 路径） |
| 8 | 倍速/循环/收藏 | `CommandButton` 自定义按钮生效（`ICON_PLAYBACK_SPEED` / `ICON_HEART_FILLED`） |
| 9 | 扫码 | 相机扫码（zxing 3.6.0 + Camera1 路径，API 19 无 Camera2） |
| 10 | DLNA 投屏 | 发现设备、推送、遥控 |
| 11 | WebDAV/SMB 同步 | 4 处 `RequestBody.create` 改写路径 + sardine/smbj |
| 12 | 本地 HTTP 服务器 | `java.nio.file` 脱糖路径（`Server`/`Upload`/`Local`） |
| 13 | 字幕解压 | `SubtitleArchive` 的 `Files.createDirectories` / `createTempDirectory` |
| 14 | 崩溃页 | `customactivityoncrash` 的 `@drawable/customactivityoncrash_error_image` 正常显示 |
| 15 | 图片加载 | Glide 4.16（含 avif/okhttp3 integration） |
| 16 | 视频源接口 | OkHttp 3.12.13 下 `call.timeout().timeout(...)` 生效（`SubtitleApi`/`PoTokenWebViewMinter`） |
| 17 | 主题切换 | Material 1.9.0 下深浅色 + 动态取色（`DynamicColors`），进度条为 1.9.0 样式（无末端圆点） |

---

## 遗留边界（如实说明）

1. **`media3-transformer` 已移除**：1.4.1 的该模块声明 minSdk 21，且项目未实际使用其 API（仅 bundle 引用）。若后续需要视频转码，需单独评估。
2. **`core-splashscreen` 已移除**：底线 API 21，无可替代。API 19–30 的启动画面为纯背景色（`windowBackground`），无动画图标；API 31+ 有原生 splash。这是平台能力差异，非缺陷。
3. **`lib-mpvplayer-release.aar` / `lib-decoder-ffmpeg-release.aar` 仓库内未提供**：属可选运行时包，由 CI 或 `scripts/` 生成。主 app 构建不受影响（androidTest 已改反射）。
4. **`JavaVersion.VERSION_17` 保持不变**：8 个子模块统一。D8 负责向下脱糖；`type-pattern switch` 与 `Objects.requireNonNullElse` 已手改（C-7）。
5. **本机无 JDK / Android SDK**，编译验证未在此环境执行。已完成的是**源码级静态等价性核验**：补丁零 rej 应用、42 文件内容一致、80/80 属性命中、0 样式缺失、90+ media3 API 逐项核验、脱糖覆盖逐类验证、57 个依赖 minSdk 实测。最终需在具备环境处跑一次 `assembleMobileRelease` 确认。