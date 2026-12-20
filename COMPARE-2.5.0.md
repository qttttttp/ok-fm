# 与「安卓4.x-OK影视-2.5.0」老专版的差异对照

对照对象：**FusionTV-KitKat（显示名「极速影视」）v2.5.0-kitkat.2**，作者 `dhicoc`，GPL-3.0，2026-10-04 发布，versionCode 251。
本文对照对象：**本次改造的 FongMi/TV 5.9.4（versionCode 594）+ 安卓4补丁**。

---

## 零、本质区别：方向相反

这是理解全部差异的前提。

| | 老专版 2.5.0 | 本次改造 |
|---|---|---|
| 起点 | 上游 **5.x 之前的旧版本**（2.5.0 时代的代码） | 上游 **5.9.4**（2025 年的最新 release） |
| 手段 | 旧代码本来就支持 4.4，只需**维护 + 优化** | 新代码 minSdk 24，要**反向降级整层依赖** |
| 结果 | 功能集是 2.5.0 时代的 | 功能集是 5.9.4 时代的 |
| 工作量 | 4 个 commit，1 人维护 | 47 文件、+996 −168 的补丁 |

**一句话**：老专版是「老车修好继续开」，本次是「新车换老底盘」。所以下面所有差异，本质都是 **2.5.0 与 5.9.4 两个时代的代差**。

---

## 一、播放器内核：最大的实质差异

| | 老专版 2.5.0 | 本次改造 5.9.4 |
|---|---|---|
| 默认内核 | **IJK（ijkplayer）** | **ExoPlayer（media3 1.4.1）** |
| 可选内核 | 基本只有 IJK | ExoPlayer + **MPV 插件**（`RuntimeModule.MPV`） |
| IJK 依赖 | 有 | **全仓 0 处**（`grep ijk` 无命中） |

源码实证（`PlayerSetting.java`）：

```java
public static final int ENGINE_EXO = 0;
public static final int ENGINE_MPV = 1;
public static int getEngine() { return ENGINE_EXO; }   // 默认 Exo
```

**影响**：
- IJK 是 ffmpeg 全家桶，格式兼容性极强，老设备上「什么都能放」；但体积大、内存高。
- ExoPlayer 依赖系统 MediaCodec，**在 API 19 老芯片上解码器支持面窄**，某些编码（尤其 HEVC、部分 TS 流）可能放不了。
- 老专版选 IJK 正是因为这点——这是它面向 1GB 内存老电视的核心决策之一。
- 本次改造**没有引 IJK**，所以老设备上的格式兼容性不如 2.5.0。这是**真实劣势**，不是可以忽略的点。

MPV 插件在本改造里保留（`RUNTIME_PROFILES.mpv`），但 MPV 插件自身 minSdk 见第四节——API 19 上用不了。

---

## 二、老设备专项优化：老专版明显更强

老专版做了四类针对 1GB 内存 / ARM32 的优化，本次改造**一项都没做**。

### 2.1 海报内存（差异最大）

老专版：RGB_565 解码、160dp×240dp 下采样、图片缓存与 Bitmap Pool 各限 16MiB。

本次改造的 `OkGlideModule.java` 全文只有两件事：

```java
@Override
public void applyOptions(Context context, GlideBuilder builder) {
    builder.setLogLevel(Log.ERROR);          // 只有日志级别
}

@Override
public void registerComponents(...) {
    registry.replace(GlideUrl.class, InputStream.class, new OkHttpUrlLoader.Factory(OkHttp.client()));
}
```

**没有 `setMemoryCache`、没有 `setBitmapPool`、没有 `DecodeFormat.RGB_565`、没有下采样**。

`ImgUtil.load()` 只用 `override(dp2px(96), dp2px(96))` 做尺寸约束，解码格式仍是 Glide 默认的 **ARGB_8888（4 字节/像素）**，是 RGB_565 的两倍内存。

**影响**：在老电视上滑动海报墙时，本次改造的版本更容易 OOM。这是可以补的，但当前没补。

### 2.2 HTTPS 老系统适配

老专版：`LegacyTlsSocket` + **Mbed TLS 1.2**，专门解决 API 19 老系统 TLS 握手失败。

本次改造：`grep LegacyTls / TlsSocket / MbedTLS` → **0 命中**。实际实现（`OkHttp.java:253`）：

```java
private static SSLSocketFactory createSslSocketFactory(X509TrustManager trustManager) {
    SSLContext context = SSLContext.getInstance("TLS");   // 走系统 TLS 栈
    context.init(null, new TrustManager[]{trustManager}, new SecureRandom());
    return context.getSocketFactory();
}
```

注意它还配了 `hostnameVerifier((hostname, session) -> true)` —— 不校验域名。所以**证书本身不是问题**，问题在**协议版本**：`SSLContext.getInstance("TLS")` 在 API 19 上最高协商到 TLS 1.1。而现在的站点/CDN 基本只开 TLS 1.2+。

**影响是硬性的**：Android 4.4 系统的 TLS 栈只到 TLS 1.0/1.1，很多现代站点只接受 TLS 1.2+。本次改造的版本在 API 19 上访问这类 HTTPS 站点会**握手失败**（不是「可能」），而老专版有 Mbed TLS 1.2 适配层专门解决这个。

这条对「解析视频地址」影响最直接——解析接口只要是 HTTPS 且强制 TLS 1.2，就直接连不上，比播放器格式兼容性的问题更致命，因为它发生在**取地址阶段**，连地址都拿不到。

### 2.3 聚合搜索线程数

老专版：最多 5 个工作线程 + 界面刷新节流。

本次改造：沿用 5.9.4 的并发实现，**未针对老设备收窄**。线程数在旧双核 CPU 上会造成明显卡顿。

### 2.4 IJK 缓冲参数

老专版：128KiB 探测 / 500,000μs / 最大缓冲 5MiB，针对老设备内存调过。

本次改造：ExoPlayer 默认缓冲策略，未按老设备下调。

---

## 三、功能集：本次改造更全（5.9.4 时代的全部功能）

老专版是 2.5.0 的代码，本次是 5.9.4。以下功能老专版**没有或较旧**：

| 功能 | 老专版 2.5.0 | 本次 5.9.4 |
|---|---|---|
| 直播时移（暂停/回看） | 无（2.5.0 时代未实现） | **有**（`TimeshiftSession` / `TimeshiftTimeline` / `TimeshiftPlayback` + 557 行 `ForwardingSimpleBasePlayer` 兼容层） |
| 媒体通知自定义按钮 | 基础 | `setCustomLayout` 自定义按钮（倍速、收藏） |
| 弹幕 | 基础 | 完整 |
| 多 runtime 插件体系 | 无 | Python / Node / QuickJS / Thunder / MPV / BD-J / OCR / Silero / NewPipe 九种 |
| DLNA 投屏 | 有 | 有（OkHttp 3.12 适配改写） |
| 扫码配置 | **有**（这是它的招牌功能） | **有**（`QRCode.java` + `LocalConnectDialog`） |
| WebDAV / SMB | 有 | 有 |
| 本地 HTTP 服务器 | 有 | 有（`java.nio.file` 脱糖路径） |
| 字幕解压 | 有 | 有（`SubtitleArchive`） |
| 动态取色 | 无 | 有（Material 1.9.0 `DynamicColors`） |
| 横屏行裁剪修复 | 无 | 有（补丁 0002） |

---

## 四、API 19 上「能不能用」的关键分歧

老专版：**只打包 armeabi-v7a**，功能自洽，因为它的 runtime 体系还没发展起来。

本次改造：主 app minSdk 19，但插件是独立 APK，各自 minSdk 固定：

| 插件 | minSdk | API 19 可用 |
|---|---|---|
| QuickJS | **24** | 否（AAR manifest 实测 `minSdkVersion="24"`） |
| Python | **24** | 否 |
| Silero | **24** | 否 |
| OCR | **21** | 否（API 19） |
| MPV | 跟随主 app | 视插件包而定 |

**结论**：本次改造在 API 19 上，JS 类源、Python 类源都用不了；老专版因为代码里根本还没这套插件体系，反而不存在「插件装不上」的问题——但它也就没有这些能力。

---

## 五、架构支持

| | 老专版 | 本次改造 |
|---|---|---|
| ABI | **仅 armeabi-v7a** | **arm64-v8a + armeabi-v7a 双架构** |
| universalApk | — | `false`（按 ABI 拆分） |

本次改造多出 **arm64** 支持。对老设备无影响（老设备都是 arm32），但同一份代码能同时覆盖新老机器。

---

## 六、包名与签名

| | 老专版 | 本次改造 |
|---|---|---|
| 包名 | `com.fongmi.android.tv`（沿用上游） | `com.fongmi.android.tv`（同） |
| 签名 | Android debug 证书（debuggable） | 你提供的签名（CI secrets）或现场自签 |

**两者包名相同、签名不同 → 不能互相覆盖安装**。要换用必须先卸载，卸载会清数据。

---

## 七、逐项打分（老设备体验视角）

| 维度 | 老专版 2.5.0 | 本次改造 5.9.4 | 谁更好 |
|---|---|---|---|
| 格式兼容性（IJK vs Exo） | 强 | 弱（API 19 上） | **老专版** |
| HTTPS 老系统握手 | 有 Mbed TLS 适配 | 无适配 | **老专版** |
| 海报内存占用 | RGB_565 + 16MiB 上限 | ARGB_8888 无上限 | **老专版** |
| 低内存稳定性 | 专项优化 | 未优化 | **老专版** |
| 聚合搜索负载 | 5 线程 + 节流 | 未收窄 | **老专版** |
| 功能完整度 | 2.5.0 水平 | 5.9.4 水平（时移、弹幕、插件） | **本次** |
| 架构覆盖 | 仅 arm32 | arm32 + arm64 | **本次** |
| 代码可维护性 | 独立 fork，4 个 commit | 上游主线 + 可复用补丁 | **本次** |
| 后续可跟随上游 | 否（已脱轨） | 是（补丁可重打） | **本次** |

---

## 八、给你的实际建议

**如果你手上是 1GB 内存的 ARM32 老电视，只想稳定看片** → 用老专版 2.5.0 更省心。它的每一项优化都是冲着这台机器去的。

**如果你要 5.9.4 的新功能（时移、插件、弹幕），且能接受在 API 19 上格式兼容性差一些** → 用本次改造版，但要补三件事：

1. **补 RGB_565 + 内存上限**：`OkGlideModule.applyOptions` 里加
   ```java
   builder.setDefaultRequestOptions(
       new RequestOptions().format(DecodeFormat.PREFER_RGB_565));
   builder.setMemoryCache(new LruResourceCache(16 * 1024 * 1024));
   builder.setBitmapPool(new LruBitmapPool(16 * 1024 * 1024));
   ```
2. **补 TLS 适配**：API 19 上 OkHttp 默认握手可能失败，需要引 Conscrypt 或自己封 Mbed TLS。（这条最麻烦，也是最影响解析成功率的）
3. **可选补 IJK**：如果格式兼容性是硬需求，得把 ijkplayer 引回来，但会牺牲 ExoPlayer 路径。

这三条要不要做，我可以直接改。**第 2 条最关键**——不补的话，API 19 上大量 HTTPS 接口会连不上，解析成功率会明显低于老专版。