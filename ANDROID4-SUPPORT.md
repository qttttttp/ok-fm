# OK影视 2.5.8 — Android 4.4（KitKat / API 19）兼容改造说明

本文档说明 `patches/kitkat/` 七十一个补丁对 **OK影视**（`okcaptain/TV`，版本 `2.5.8` / `versionCode 258`）做了哪些改动，以及改动的依据与已知边界。

- 上游仓库：`https://github.com/okcaptain/TV`
- 固定提交：`2362d6845f4b91b7846b5cd77f947cd5884e0894`
- 应用名：`OK影视`（`values-zh-rCN`）/ `OKTV`（默认 `values`）
- 改造范围：**Android 4.4 兼容**（0001–0003）+ 使用体验修复（0004：去掉应用自更新，修复电视版选择本地接口文件；0005：电视版鼠标/飞鼠/触摸屏单击按钮即生效；0006：电视版触摸滑动列表不再回弹；0007：合并上游 java/python 两个 api flavor 为单一通用包 universal）+ 直播解析增强（0008：移植影视 5.9.x 的多日 EPG/XMLTV 解析与直播源解析增强；不改变播放器等核心功能）+ 在线字幕搜索与播放器细节（0009：四源字幕搜索/下载/应用；字幕缩放 50–400%、字幕偏移 ±10s、单集重复按钮、剧集两列、跳过片段 opening/middle/ending）+ 直播 EPG 全局设置（0010：直播源未配置 EPG 时使用设置里的 EPG 地址）+ EPG 后台静默下载与历史记录（0011：EPG 改为当日首次加载时后台静默下载、后台超时放宽到 3 分钟；EPG 设置新增历史记录）+ 投屏原始地址与广告倒退跳过（0012：手机版投屏改为发送当前原始播放地址与请求头、接收端直接播放；点播非手动后退 ≥3 秒自动跳到后退前进度 + 1 秒跳过广告）+ Android 4.4 播放页/X5 内核安装崩溃修复（0013：5.0 以下 MediaSession 显式绑定媒体键接收器；TBS 安装/初始化回调切回主线程）+ 文件调试日志（0014：配置加载、jar 加载、首页请求异常与崩溃栈写入 `/sdcard/oktv/oktv-debug.log`）+ jar/爬虫加载失败可见化与下载重试（0015：记录失败原因并在首页弹 Toast「加载失败：…」；jar 下载最多 2 次尝试、单次 120 秒超时、校验 zip 头并记录 md5 比对）+ Android 4.4 播放解析增强（0016：API<21 默认启用已内置 X5 内核、补 API19 嗅探回调、解析失败写日志并自动回退线路）+ 手机批量解析直链并推送老电视端（0017：一次解析当前线路全部剧集，局域网推送后在老电视生成标准剧集列表，不依赖 JS/WebView）+ 手机版 AI 增强（0018：参考影视 5.9.x，新增 AI 字幕翻译、AI 音轨翻译、字幕 OCR 识别并翻译、AI 设置弹窗与手机设置页入口；**保持 minSdk 19**，新功能按系统版本运行时门控——AI 字幕/音轨翻译需 API 21+、OCR 需 API 24+，低版本点击时提示；电视版不提供入口，仅保持编译兼容）+ 推送剧集局域网发现可靠性（0019：服务端新增 UDP 9979 发现应答；扫描改为 UDP 广播 + 各网卡 /24 段并行 TCP 探测 + 已知地址复探；推送弹窗打开即自动扫描并显示本机 IP/进度/结果，新增手动输入电视端 IP、推送超时放宽到 15 秒；声明并申请 Android 16/17 本地网络权限，解决「推送到电视找不到设备」）+ 播放器崩溃兜底与爬虫加载回退（0020：IJK 原生方法缺失如旧版 `libplayer.so` 残留导致的 `_stop` `UnsatisfiedLinkError` 不再崩溃，直播页切换接口/点停止自动降级 EXO 并提示；加固爬虫 jar 如 `np.protect` 初始化失败换新 `DexClassLoader` 重试一次并提示兼容性；首页站点爬虫加载失败自动尝试其他已缓存站点并临时切换首页，不写回配置）+ 加固爬虫 dex 兼容自动补丁（0021：Android 4.4 加载爬虫 jar 前自动把 dex 中指向高版本平台类 `SigningInfo`/`Base64$Decoder`/`Base64$Encoder`/`Path`/`ThreadLocalRandom` 的 `check-cast` 改写为 `Object` 并重算 dex 校验值，修复 `np.protect`/`SignGate` 加固的 `csp_Yidong4K` 等站点在 4.4 上因类校验失败导致的 `init` NPE，原 jar 不改动，Android 5.0+ 不处理）+ 空播放地址防御与可读错误提示（0022：`Url.replace` 兼容空 `values` 列表避免 `IndexOutOfBoundsException`；爬虫/解析接口返回空播放地址时给出可读提示，不再只显示「错误代码：-1」）
- 原始工程：AGP 8.5.0 / Gradle 8.8 / compileSdk 35 / targetSdk 28 / Java 11 / `minSdk 21`（全部 12 个模块）
- 改造结果：`minSdk 19`，`targetSdk 28` 不变，`compileSdk 35` 不变（仍用 AGP 8.5.0 + Gradle 8.8 + JDK 17 构建）

> 注意：本补丁基于 OK影视 2.5.8 源码。它不是 FongMi/TV 5.9.x（影视）的补丁，两者源码结构、依赖版本、资源布局均不同，补丁不可互换。

---

## 一、补丁清单

| 补丁 | 文件数 | 内容 |
|---|---:|---|
| `0001-oktv-kitkat-build-config.patch` | 15 | 根 `build.gradle`、全部模块 `build.gradle`、`app/build.gradle`、`AndroidManifest.xml`、`App.java` |
| `0002-oktv-kitkat-api19-source-compat.patch` | 20 | 运行期 API 兼容修复（Java 源码，含新增 1 个类） |
| `0003-oktv-kitkat-vector-literal-colors.patch` | 79 | vector drawable 中颜色资源引用改为字面量 |
| `0004-oktv-remove-updater-and-local-file-picker.patch` | 18 | 去掉应用自更新（Updater）；电视版配置对话框增加「选择文件」按钮；本地接口读取适配 Android 17 分区存储（SAF + 所有文件访问权限） |
| `0005-oktv-kitkat-tv-single-click.patch` | 54 | 去掉电视版布局中导致触摸模式首次点击只聚焦的 `focusableInTouchMode="true"`，鼠标/飞鼠/触屏点按钮一次生效 |
| `0006-oktv-kitkat-tv-touch-scroll.patch` | 22（新增 21） | 内置修改版 leanback-grid 源码，修复电视版列表触摸滑动松开后回弹到原焦点位置 |
| `0007-oktv-kitkat-single-universal-flavor.patch` | 1 | 合并上游 `java` / `python` 两个 api flavor 为单一通用包 `universal` |
| `0008-oktv-kitkat-epg-live-parser.patch` | 10 | 移植影视 5.9.x 的多日 EPG/XMLTV 解析增强（多天、多时间格式/时区、`tvg-id`/`display-name` 别名、多 XML/GZ、跨午夜、接口 JSON/XML）与直播源解析增强（`tvg-id`/`tvg-chno`/`url-tvg`/`http-user-agent`/`catchup-replace`/`referrer`/`cookie`/DRM 头与 `forceKey`） |
| `0009-oktv-kitkat-subtitle-search-player.patch` | 52（新增 32） | A3 在线字幕搜索与下载（SubtitleDB / 射手 Shooter / 迅雷 Xunlei / ASSRT 四源，搜索对话框、服务开关与 token、分页、zip 解压、ASSRT 详情）与 A5 播放器细节（字幕缩放 50–400%、字幕偏移 ±10s、单集重复按钮、长标题两列剧集、跳过片段） |
| `0010-oktv-kitkat-live-epg-setting.patch` | 16（新增 5） | 直播 EPG 全局设置：设置页新增「EPG 地址」，直播源未配置 EPG 时自动使用该地址（多个地址、XMLTV `.xml/.gz`、含 `{date}` 的接口模板、`serverTimeZone=` 时区；源自带 EPG 时仍优先用源） |
| `0011-oktv-kitkat-epg-daily-silent-history.patch` | 14（新增 4） | EPG 当日首次加载时后台静默下载（按自然日缓存、延时 3 秒避开起播、后台超时 15s→180s、下载连接/读取超时放宽并可中断取消）；EPG 设置新增历史记录（保存自动记录、历史弹窗点选切换/删除，电视/手机版同步） |
| `0012-oktv-kitkat-cast-original-url-ad-rewind-skip.patch` | 9（均为修改） | 手机版投屏发送当前正在播放的原始地址与请求头（DLNA 设备与本应用设备均直接播放该地址，`proxy://`/本机 `/proxy?url=` 本地代理地址自动还原原始直链）；点播新增广告插播倒退检测（非手动 Seek 下进度异常后退 ≥3 秒时自动跳到后退前进度 + 1 秒以跳过广告，暂停/缓冲/手动 Seek 不误触发） |
| `0013-oktv-kitkat-api19-media-button-tbs-ui-thread.patch` | 4（新增 1） | 修复 Android 4.4 进入播放页崩溃（5.0 以下 `MediaSessionCompat` 需显式媒体键接收组件：新增 `MediaButtonReceiver` 接收器、清单注册、`Players` 在 `SDK_INT<21` 走四参构造）与 X5 内核安装回调在后台线程刷新界面崩溃（`Tbs` 回调经 `App.post` 切回主线程） |
| `0014-oktv-kitkat-file-debug-log.patch` | 7（新增 1） | 新增文件调试日志 `LogFile`（`/sdcard/oktv/oktv-debug.log`，1 MB 轮转）；记录设备/版本、配置加载与解析、`JarLoader` 加载 jar/实例化爬虫失败、`SiteViewModel` 任务异常与耗时/结果数量、爬虫返回片段、`OkHttp.string` 异常与未捕获崩溃栈 |
| `0015-oktv-kitkat-jar-load-error-diagnostics.patch` | 2（均为修改） | jar/爬虫加载失败不再静默：`JarLoader` 记录最近一次失败原因，`download()` 重试一次 + 120 秒超时 + 校验 zip 头 + 记录 md5 比对，失败抛出带原因的异常；`SiteViewModel` 失败时写日志并弹 Toast「加载失败：…」，`type==3` 拿到 `SpiderNull` 时抛出带 `JarLoader.lastError()` 的异常 |
| `0016-oktv-kitkat-parse-webview-fallback.patch` | 3（均为修改） | Android 4.4 播放解析增强：API<21 默认选 X5 内核；`CustomWebView` 补 `shouldInterceptRequest(WebView, String)`（API 19）与内核/嗅探日志；`ParseJob` 解析失败写日志 + 弹「解析失败：…」并自动回退其他线路（JSON 优先，最多 4 条），内层任务改用 cached 线程池避免互等超时 |
| `0017-oktv-kitkat-episode-pack-push.patch` | 12（新增 2） | 手机端批量解析推送剧集包：新增 `EpisodePack` 与手机 `PushEpisodesDialog`；`SiteViewModel` 抽出 `parseEpisode()` 复用取链逻辑并让 `push_agent` 详情/播放支持标准剧集包；`Action` 新增 `/action?do=episodes` 接收，`ServerEvent` 新增 `EPISODES`；手机选集弹窗加「推送到电视」，两端首页收到后进入标准播放页 |
| `0019-oktv-kitkat-lan-discovery-reliability.patch` | 9（新增 3） | 局域网发现可靠性：新增 `LanDiscover`（本机 IPv4 排序、/24 前缀、广播地址）；`Server` 新增 UDP 9979 发现应答并修复端口重试空指针；`ScanTask` 重写为 UDP 广播 + 多网卡 /24 段并行探测（24 线程、800ms 超时）+ 已知地址复探，新增 `onScanStart/onScanProgress/onScanDone` 回调；手机 `PushEpisodesDialog` 换独立布局（自动扫描、状态提示、手动输入电视 IP、推送超时 15 秒）；清单声明 `ACCESS_LOCAL_NETWORK` 并在 Android 16+ 申请 |
| `0018-oktv-kitkat-mobile-ai-subtitle-audio-ocr.patch` | 21（新增 9） | 手机版 AI 增强：`FeatureGate`（按系统版本门控）、`AiConfig`、`AiClient`（OpenAI 兼容 / Gemini）、`AiSubtitleManager`（外挂字幕批量翻译为译文 SRT 并挂载）、`PcmTapAudioProcessor` + `AiAudioTranslator`（EXO 音频管线旁路采样→16k 单声道 WAV→识别+翻译）、`AiOcr`（截当前帧交多模态模型识别硬字幕并翻译）、手机 `AiSettingDialog` 与设置页入口、控制栏「AI音轨」、字幕对话框「AI译」「OCR」、双端字符串 |
| `0020-oktv-kitkat-ijk-crash-crawler-fallback.patch` | 7（均为修改） | 播放器崩溃兜底与爬虫加载回退：`IjkMediaPlayer`/`IjkVideoView`/`IjkLibLoader` 保护所有关键 native 调用，IJK 不可用时回退系统播放器；`Players` 选择 IJK 但不可用时自动改用 EXO 并提示；`JarLoader` 加载失败清理旧加载器后用新 `DexClassLoader` 重试一次、记录 init 失败与加固壳兼容性提示；`SiteViewModel`/`VodConfig` 首页站点失败时自动尝试其他已缓存站点并临时切换首页（不写回配置） |
| `0021-oktv-kitkat-dex-compat-patch.patch` | 2（新增 1、修改 1） | Android 4.4 加固爬虫 dex 兼容自动补丁：新增 `DexCompatPatcher`，`JarLoader` 在 `DexClassLoader` 加载前调用——扫描 jar 内 `classes*.dex`，把对 API 19 缺失平台类（`android.content.pm.SigningInfo`、`java.util.Base64$Decoder/$Encoder`、`java.nio.file.Path`、`java.util.concurrent.ThreadLocalRandom`）的 `check-cast` 类型索引改写为 `java.lang.Object` 并重算 dex 的 SHA-1/Adler32，生成 `*.p21.jar` 副本加载（原 jar 不动，API≥21 跳过），修复 `csp_Yidong4K` 等加固站点在 4.4 上的 `init` NPE |
| `0022-oktv-kitkat-empty-play-url-guard.patch` | 2（均为修改） | 空播放地址防御与可读错误提示：`Url.replace(String)` 在 `values` 为空/位置越界时不再抛 `IndexOutOfBoundsException`；`SiteViewModel.fetchPlayer` 对爬虫/解析接口返回空 `url` 且无 `msg` 的结果写入可读提示（避免只显示「错误代码：-1」），保留自动切换下一条线路逻辑 |
| `0023-oktv-kitkat-episode-pack-priority.patch` | 1（修改） | 推送剧集包优先于配置内 `csp_Push` 站点，修复电视端只显示 1 条假剧集 |
| `0024-oktv-kitkat-mobile-diagnostics-and-scan-guard.patch` | 5（修改） | 空配置 NPE、空地址日志补 site key、扫描取消与 UDP 快路径、推送并发锁 |
| `0025-oktv-kitkat-drop-install-permission.patch` | 1（修改） | 移除 `REQUEST_INSTALL_PACKAGES` 权限，降低安装期误报 |
| `0026-oktv-kitkat-remove-trojan-signals.patch` | 5（修改/删除） | 移除内嵌 ELF 代理 `go_proxy_video`、嵌套 `x5.tbs.apk`、`chmod 777`、DUMP receiver 与定位权限 |
| `0027-oktv-kitkat-independent-appid.patch` | 2（修改） | 独立 `applicationId` `com.oktv.kitkat` 并随动 QuickJS Provider authority |
| `0028-oktv-kitkat-shorten-appid.patch` | 1（修改） | `applicationId` 缩短为 `com.ok` |
| `0029-oktv-kitkat-default-config-and-epg.patch` | 4（修改） | 默认本地点播/直播 `file://tvbox/api.json` 与默认 EPG `https://epg.zsdc.eu.org/t.xml.gz` |
| `0030-oktv-kitkat-push-progressive.patch` | 10（新增 1） | 推送剧集停播、电视端状态查询续播与后台分批增量推送，电视端静默刷新 |
| `0031-oktv-kitkat-mobile-python-pyramid.patch` | 4（修改） | 手机版接回 `:pyramid`（Chaquopy Python 3.8，mobile `minSdk 21`） |
| `0032-oktv-kitkat-push-direct-source-switch.patch` | 4（修改） | 推送剧集前直链探测与自动换源 |
| `0033-oktv-kitkat-leanback-python-full-parser.patch` | 1（修改） | 电视端完整解析版 `leanbackPy`（`minSdk 21`、包名 `com.okp`） |
| `0035-oktv-kitkat-local-jar-direct-load.patch` | 3（修改） | 本地 jar 直接加载、远程失败回退已校验缓存、全局 spider 预载失败不再拖垮配置解析、dex 兼容副本改写到内部 `cache/jar` |
| `0036-oktv-kitkat-signgate-compat.patch` | 2（新增 1、修改 1） | Android 4.4 加固 jar `SignGate` 兼容：应用类加载器提供同名替代类（`catvod`）并 proguard 保留 |
| `0037-oktv-kitkat-jar-classloader-tls.patch` | 5（新增 1、修改 4） | 修复「分类有、列表全空」：jar 子优先类加载器 + `SSLCompat` 将带 `upgradeTLS` 的 `this` 设为 `HttpsURLConnection` 默认工厂 |
| `0038-oktv-kitkat-sni-cipher-diag.patch` | 3（修改） | Android 4.4 HTTPS 兼容与诊断：补 SNI 反射、启用全量 TLS cipher、启动网络自检与子优先命中日志 |
| `0039-oktv-kitkat-bctls-gcm.patch` | 5（修改） | 捆绑 BouncyCastle BCTLS 1.68 纯 Java JSSE，补齐 API 19 系统 TLS 栈缺失的 TLS1.2 GCM/SHA256/SHA384 套件 |
| `0040-oktv-kitkat-fullscreen-4k-tuning.patch` | 4（修改） | 4.4 播放界面关闭半透明系统栏并强制全屏铺满消除上/右/下白边；4K 缓冲加大与 ChaCha20 优先降低 BCTLS 解密开销 |
| `0041-oktv-kitkat-player-border-white.patch` | 3（修改） | 移除 API 19 无法清除的 `selector_video` 白色焦点描边、关闭 4.4 `fitSystemWindows` 与易偏移沉浸标志、全屏强制 Zoom 并输出 `KitkatUI` 诊断日志 |
| `0042-oktv-kitkat-detail-black-fix.patch` | 2（修改） | 修复 4.4 详情/剧集页整页变黑：窗口背景改为仅全屏播放时置黑、退出全屏 `refreshWall()` 恢复壁纸；移除 0041 的 `setFitsSystemWindows(false)`；修正 `exitFullscreen()` 缩放时序；`KitkatUI` 诊断扩展到详情页各视图 |
| `0043-oktv-kitkat-spider-reset-loader-reuse.patch` | 2（修改） | 豆瓣等加固 jar 站点「列表时有时无、配置重载后全空」修复：一个加固 spider 失败只 `resetSpider` 重置自身（不再 `resetLoader` 清空整个 jar 的类加载器与全部站点实例）；`JarLoader.clear()` 保留 DexClassLoader/proxy 方法（配置重载时 `parseJar` 直接复用，同进程加固壳只需成功初始化一次）；首页/分类/详情/搜索空结果记录原始返回长度与 spider 类名 |
| `0044-oktv-kitkat-keep-spider-reopen.patch` | 2（修改） | 修复「第一次打开有列表、再次打开就没了」：同进程重开（Activity 重建、进程未重启、无 `App: onCreate`）时 `JarLoader.clear()` 不再销毁/清空已成功创建的 spider 实例，`createSpider()` 按 `ext`+类名复用（仅站点 ext/类名变化或失败重试才重建）；`SSLCompat.createSocket` 失败时记录 `createSocket failed provider=... host=... port=...` 诊断 |
| `0045-oktv-kitkat-exo-live-epg.patch` | 11（新增 1、修改 10） | 电视端 EXO 1080p 直播卡顿（IJK 不卡）与设置里 EPG 无效修复：直播不再强制最高码率（关闭 `setForceHighestSupportedBitrate`，多码率 HLS 可按带宽选档）、直播缓冲改为 25000/60000/2000/4000 + 96MB 与 `LiveConfiguration`（min 5s/max 60s）兜底、媒体数据源超时改为连接 15s / 读 60s、新增 `ExoDiag` 限频播放诊断（格式/解码器/丢帧/带宽/加载）、两端 `LiveActivity` 标记 `setLive(true)`；用户显式保存的 EPG 设置优先于直播源自带 `url-tvg`（`Setting.hasCustomEpg()`）、XMLTV 下载/解析移出会被 `onCleared()` `shutdownNow` 中断的线程池改为进程级单线程 `epg-loader`（重复请求去重合并回调、当天已绑定跳过、`DOWNLOAD_DELAY` 3s→0），全链路写 `LogFile`（`EpgParser: start/download done/parsed/start done bound=`、`Setting: putEpg`） |
| `0046-oktv-kitkat-text-inject-receiver.patch` | 9（新增 2、修改 7） | 电视端外部文本注入：新增 `receiver/TextInputReceiver`（`exported`，action `com.fongmi.android.tv.text` / `${applicationId}.text`），其它应用 / 遥控器语音 / 扫码枪通过广播把文本送进来，直接写入当前正在输入的输入框并**整段替换**（`setText` 一次替换、光标置尾，不弹窗/不切页/不模拟按键，避免触发输入法组合输入）；新增 `utils/TextInput` 按「前台窗口 → 谁持有焦点 → 窗口内唯一输入框」定位目标输入框，`BaseActivity.setContentView` 登记 Activity 窗口、`BaseDialog` 与 EPG/UA/代理/接口四个弹窗登记对话框窗口，因此搜索框与各类设置/密码/字幕服务输入框都可注入；无输入框聚焦时先暂存 5 分钟，等输入框获得焦点或页面回到前台后自动填入；单行输入框把换行折成空格，单次上限 8 KB |
| `0047-oktv-kitkat-epg-fast-parse.patch` | 2（修改） | EPG 解析提速：`EpgParser` 不再用 simple-xml `Persister` 反射映射解析 7MB XMLTV（4.4 电视实测 79 秒），改为 `XmlPullParser`（KXmlParser）流式只遍历 `<channel>` / `<programme>` 的 id/icon/display-name/title/start/stop；解析完写紧凑二进制索引 `xxx.xml.idx`，当天 `cache hit` 直接读索引（`source=index`）不再重解析 XML，索引缺失/过期/损坏回退解析并补写；`formatTime`/`parseTime` 的 `SimpleDateFormat` 改线程内复用（原来每条节目 new 4 个） |
| `0048-oktv-kitkat-portal-vod-pages.patch` | 15（新增 5 修改 10） | 新增两个外部可直接打开的固定源点播页（听歌 / 短剧）：复用点播同一个接口（`VodConfig`）与完整点播 UI，在「设置 → 自定义」新增「听歌页源」「短剧页源」从接口 `sites` 分别选固定源（存 `portal_music_site` / `portal_drama_site`）；外部按 `com.fongmi.android.tv.music` / `.drama`（或 `${applicationId}.music` / `.drama`）打开，配置加载完成后 `PortalSite.apply` 用 `setHomeTemp` 内存级临时切源、不写回接口配置，退出自动恢复默认首页；页面内禁止切站以免误改默认首页 |
| `0049-oktv-kitkat-live-import-source.patch` | 13（新增 1 修改 12） | 直播接口末尾追加「直播(导入)」源作为原有直播源的补充：LiveConfig 解析完接口 lives 后由 LiveImport.append 追加或原地更新同名 Live，路径指向 `/sdcard/tvbox/live_import.txt`；直播源弹窗底部新增「导入 txt / m3u8」按钮，选文件后导入并立即由 LiveParser 按内容自动识别 m3u8 / txt 解析分组，自动选中「直播(导入)」源；电视端 + 手机端均支持 |
| `0050-oktv-kitkat-live-import-url-m3u.patch` | 8（修改 8） | 直播导入增强（电视端 + 手机端）：`LiveImport.importUrl` 后台用 OkHttp 下载 http/https 的 txt / m3u / m3u8 并写入 `/sdcard/tvbox/live_import.txt`；直播源弹窗新增「网络导入 URL」按钮与地址输入弹窗（支持 0046 广播注入），本地导入按钮同时显式支持 `.m3u` MIME；`LiveParser` 兼容无 `#EXTM3U` 头（仅有 `#EXTINF`）与相对/本地路径行。导入成功后自动选中「直播(导入)」源 |
| `0051-oktv-kitkat-live-subscribe.patch` | 8（新增 1 修改 7） | 直播接口末尾在「直播(导入)」后追加「直播(订阅)」源：新增 `LiveSubscribe` 保存网络订阅地址（`live_subscribe_url`）与缓存 `/sdcard/tvbox/live_subscribe.txt`，弹窗「订阅网络地址」设置/清空地址，每次打开直播页后台自动重新下载并更新列表（下载失败保留上次缓存）；电视端 + 手机端均支持 |
| `0052-oktv-kitkat-live-cross-source.patch` | 6（新增 1 修改 5） | 直播换源失败后跨源补线：当前源（如直播1）某频道线路全部换源失败时，新增 `LiveCross` 在后台扫描其他直播源（直播2…）同名频道（中央/央视/CCTV + 数字归一匹配，如「中央1台」「CCTV-1综合」都归一为 `cctv1`），把未尝试过的线路追加到当前频道换源列表末尾继续自动换源；追加线路使用其源频道自己的请求头/格式/DRM，当前直播源与频道列表不变（仍是直播1）；长按「换源」可开关（`cross_source`，默认开）；电视端 + 手机端均支持 |
| `0053-oktv-kitkat-live-subscribe-refresh-sync.patch` | 3（修改 3） | 修复订阅源后台刷新后列表与内容不一致（点击列表播错频道）：`LiveSubscribe` 改为下载/解析在后台、替换「直播(订阅)」分组在主线程（应用前复查地址未变）；两端 `LiveActivity` 的 `onSubscribeUpdated` 不再在播放中跳过刷新，播放中走 `refreshGroup` 静默重建分组/频道适配器，按当前分组名/频道名/线路 URL 把 `mChannel` 绑定到新对象且不重新起播；电视端 + 手机端均支持 |
| `0054-oktv-kitkat-live-subscribe-fresh-before-play.patch` | 4（修改 4） | 订阅源（直播(订阅)）进入/切回时先等本次网络刷新出结果再展示列表并起播，不再拿旧缓存线路起播（旧缓存地址失效/易主会播成广告台/别的台）；刷新失败才回退缓存并提示 `live_subscribe_stale`；同步等待方排队回调（`onUpdated`/`onFailed`）；播放中列表刷新后若当前频道线路已变化则 `fetch()` 用新线路重新起播；电视端 + 手机端均支持 |
| `0055-oktv-kitkat-live-dialog-buttons-visible.patch` | 3（修改 3） | 修复部分直播源下直播源选择弹窗只有「直播(导入) / 直播(订阅)」而看不到底部「本地导入 / 订阅网络地址」按钮：`CustomRecyclerView.getNewSpec()` 直接比较两个 MeasureSpec 原始 int（AT_MOST 高位为符号位，比较恒为 false）导致 `maxHeight` 不生效，改为按 `MeasureSpec.getMode/getSize` 判断并新增 `setMaxHeight()`；两端 `LiveDialog.setRecyclerView()` 按屏幕高度动态限制列表高度（取 dp(296)/dp(264) 与「屏幕高度 - dp(240)」的较小值，最少 dp(96)） |
| `0056-oktv-kitkat-live-subscribe-meta-group.patch` | 1（修改 1） | 订阅源（`guovin/iptv-api` 的 `ipv4.txt` 等聚合源）剔除「🕘️更新时间」元数据伪分组：该分组排在第一位，组内只有一行 `2026-10-12 11:25:50,http://...cctv1hd.m3u8`，默认选中/从别的直播源切回订阅源时会落到这个假频道（内容恰好是 cctv1），列表里也多出一个无意义分组；`LiveSubscribe` 新增 `parse()` 统一解析并在网络同步与缓存恢复两处过滤 `isMetaGroup()` 判定的伪分组 |
| `0057-oktv-kitkat-live-blacklist.patch` | 11（新增 1，修改 10） | 直播连接黑名单：在直播控制栏新增「拉黑」按钮，点击把当前正在播放的线路地址加入黑名单并立即跳到当前频道下一条未拉黑线路；长按打开黑名单管理（列出当前源命中的线路，可清空或逐条移除）；持久化在 `live_blacklist`；播放/选频道/手动与自动换源/跨源补线/订阅刷新重绑都会跳过黑名单地址，当前频道全部被拉黑时提示而不播放 |
| `0058-oktv-kitkat-live-autoswitch-line-memory.patch` | 7（新增 1，修改 6） | 直播加载地址失败立即续换源 + 跨源线路标注来源接口名 + 按频道记住播放成功的线路：任何加载地址错误（错误代码 -1 或 Exo/IJK 任意错误码）直接按当前线路不可用处理，不再同线路反复重试/切播放器，立刻换下一条线路，本接口全部失败后直接跨源补线、跨源也失败才换台；失败上限随线路数放宽避免中途停掉自动换源；跨源补入的线路在线路标注后附带来源接口名（如「线路 6 · 直播2」）；播放成功（STATE_READY）按频道记住线路（序号+地址），下次打开直播/重建列表/跨源补线自动恢复 |
| `0059-oktv-kitkat-live-remember-cross-line.patch` | 4（修改 4） | 跨源线路也记住并在下次打开频道时直接恢复：线路记忆新增来源直播接口名（如「直播2」），记住的是跨源线路而当前接口列表没有该地址时，打开频道自动跨源补线并定位到这条线路再起播（补不到才退回本接口第 1 条，且本次不再重复补线）；跨源补线恢复失败标记 `crossFailed` 在重新选频道/换台时重置 |
| `0060-oktv-kitkat-text-broadcast-clear.patch` | 2（修改 2） | 文本广播允许空文本整段写入以清空当前输入框：`TextInput.replace()` 不再跳过空串（null 规整为空串）、新增 `hasPending` 使空文本也能在输入框尚未出现时暂存 5 分钟；`TextInputReceiver.getText()` 按 `== null` 回退取 text/value/content/EXTRA_TEXT，全空返回空串，不再忽略 |
| `0061-oktv-kitkat-text-broadcast-prefix.patch` | 1（修改 1） | 外部广播统一在文本前加字母 a 避免空文本被工具丢弃：`TextInputReceiver.onReceive()` 剥掉最前面的一个 a 后整段写入；只剩 a（剥完为空串）同样执行替换清空；不带 a 前缀的旧调用（含空串）仍兼容 |
| `0062-oktv-kitkat-text-broadcast-append.patch` | 2（修改 2） | text 广播新增 `append` 扩展（`--ez append true` 或 `--es append true`）：`TextInputReceiver.isAppend()` 识别后走 `TextInput.insert(text)` 在光标前插入而不整段替换；`TextInput` 新增 `insert()` / `insertWrite()`，保留光标前后原有内容并把光标移到插入末尾，暂存 `pendingAppend` 支持无输入框时按追加模式延迟写入 |
| `0063-oktv-kitkat-live-dialog-fit-screen.patch` | 2（修改 2） | 直播源选择弹窗按屏幕分辨率自适应：两端 `LiveDialog` 显示后按窗口可见区域实测可用高、按钮区与根内边距动态校正 `CustomRecyclerView` 最大高度（`fitRecyclerHeight`），按钮文字折行时自动改为上下排列（`prepareButtons`）；电视端弹窗宽度改为「屏宽 40% 且至少 300dp、不超过屏宽 - 24dp」 |
| `0064-oktv-kitkat-mobile-live-buttons-vod-home.patch` | 4（修改 4） | 手机版直播源弹窗导入/订阅按钮与点播首页列表修复：两端 `LiveDialog` 去掉空直播源列表不弹窗的拦截（空源也能打开弹窗导入/订阅），列表高度在预算基础上按按钮实测屏幕坐标闭环微调（`fitRecyclerHeight`），手机端弹窗宽度自适应加宽（上限 420dp）、根内边距调为 16dp；手机端 `VodFragment.handle` 在 `categories` 为空或未匹配时保留蜘蛛全部首页分类，ViewPager `PageAdapter` 改为 `POSITION_NONE` 并用 `super.destroyItem` 销毁旧页，切站后不再复用旧参数 Fragment |
| `0065-oktv-kitkat-dialog-inset-vod-pager.patch` | 4（修改 4） | 直播弹窗背景 inset 与手机豆瓣列表二次修复：两端 `LiveDialog` 四向 `backgroundInset` 全部置 0（消除 Material3 背景缩进导致底部按钮画在弹窗卡片外的问题），`show()` 后显式 `setLayout(width, WRAP_CONTENT)` 并按实测非列表总高度计算列表上限、保留按钮底边屏幕坐标闭环复核；手机端 `VodAdapter.addAll` 插入位置修正为 `mItems.size()`（原 `+1` 使首插全部错位），`VodFragment` 改为同步移除全部旧 `TypeFragment` 后再挂全新 `PageAdapter`（消除旧 tag 找回旧参数 Fragment） |
| `0066-oktv-kitkat-live-dialog-tv-align-vod-first-load.patch` | 6（修改 6） | 手机直播弹窗整体对齐电视端 + 点播页首次空白根治：手机 `LiveDialog` 复用电视端 builder 参数顺序、宽度公式、`SpaceItemDecoration(1,16)`、296dp 列表结构与 `setDialog()` 流程，弹窗主题显式指定 `LiveSourceDialog`（parent `Theme.MaterialComponents.Light.Dialog.Alert`，与电视端 MaterialComponents 弹窗一致，摆脱手机 Material3 弹窗样式差异），首帧前即按可视高扣除 140dp 预留计算列表上限；手机点播页补 `initData()` 首次主动 `homeContent()`（同站请求中去重、空 home key 等配置完成广播），首页推荐 Tab 订阅父页 `getResultLiveData()`（数据晚到自动刷新），`SiteViewModel.execute` 改用局部 final 线程池引用避免跨池提交取消 |
| `0067-oktv-kitkat-home-retry-empty-np-protect.patch` | 1（修改 1） | 电视/手机两端点播首页首次空白根治：`SiteViewModel.loadHome` 的 type==3（spider jar）分支对「首页列表为空」自动重试至多 2 次（间隔 500ms），规避 np.protect 加固 spider（如 DoubanSearch）首次网络调用在 TLS 层前静默失败返回空 list（其 `homeList` 内部 catch 异常返回空 ArrayList、不向上抛）的问题；缓存实例 warm up 后重试即可成功，不再出现「首次打开没列表、切源两次才出来」 |
| `0068-oktv-kitkat-tv-category-tab-click-switch.patch` | 1（修改 1） | 电视端触摸点击分类 tab 误弹「选择主页源」对话框修复：`HomeActivity.onItemClick(Class)` 上游原实现按「第 0 页弹 SiteDialog / 分类页切换筛选」处理，触摸屏点任一分类都弹选源对话框；改为 `mAdapter.indexOf(item)` 定位后 `mBinding.pager.setCurrentItem(position)` 直接切到对应分类页（与手机端一致） |
| `0069-oktv-kitkat-home-fallback-empty-list.patch` | 1（修改 1） | 首页源返回空推荐列表时兜底切换可用源：豆瓣 `frodo.douban.com` API 已强制 HMAC-SHA1 签名（`apiKey` 不再够，返回 `code=997 签名缺失`），`DoubanSearch` 等 spider 只有固定 apiKey、首页列表恒为空但**不抛异常**，旧 fallback 只在「抛异常」时触发故首页推荐区空白；改为 `homeContent()` 里 `loadHome` 返回 `list` 为空时同样走 `tryFallbackHome`，且兜底优先选「list 非空」的源（次选 types 非空），抽取 `pickHome` 复用临时切换+提示逻辑 |
| `0070-oktv-kitkat-home-fallback-title-hint.patch` | 5（修改 5） | 首页兜底分类/标题/来源同源修复：方案 1 在兜底结果到达后同步手机端 `setSiteText()` 与电视端 `mBinding.title`，并在两端标题栏下方新增小字 `@+id/fallbackHint` 显示「已从 X 自动跳转至 Y」（`SiteViewModel.fallbackFrom` 内存态记录来源站点）；去掉 `VodFragment.homeContent()` 中异步结果到达前的提前 `rebuildPages()`，使 `Result.types`、`PageAdapter` key、`VodConfig.home` 同源；方案 2 改 `tryFallbackHome` 优先选 list 与 types 同时非空的源，并分别保留 typesSite/listSite 候选，不再因后续 list 非空源丢弃已记录的 typesSite |
| `0071-oktv-kitkat-remember-home-and-portal-bind.patch` | 16（新增 2，修改 14） | 首页站点记忆修复 + 首页一键绑定专页源：`VodConfig` 区分用户持久化 `home` 与 `tempHome`/`portalHome`，`getHome()` 按「页面固定源 > 自动兜底临时源 > 用户首页」返回，`getSavedHome()` 与 `getHomeIndex()` 只认用户保存的站点；`SiteViewModel.homeContent()` 每次主动加载前 `clearTempHome()`，兜底只写 `setTempHome()` 不改 `home` 与 `activated`，设置页高亮与重启后仍保留用户选择；首页两端新增 `@+id/portalSite`「专页源」入口，`PortalSite.bindCurrent()` 一键把当前站点设为短剧/音乐/动漫站点（再次点击取消绑定），新增 `SLOT_ANIME` 与两端 `AnimeActivity`，并从设置页移除旧的「听歌页源/短剧页源」挑选入口 |
| `0072-oktv-kitkat-persist-home-site.patch` | 5（修改 5） | 首页站点重启后记忆修复：`VodConfig` 新增按接口地址隔离的独立 Prefers 偏好 `vod_home_<url>`，`setHome()` 同步写入该偏好，`initSite()` 用 `getSavedHomeKey()` 读回（Prefers 优先、数据库兜底），`initOther()` 在本接口缺少所选站点时仅内存回退不覆写记忆；新增 `clearPortalHome()` 并在手机 `MainActivity.onResume` / 电视 `HomeActivity.onResume` 调用，从短剧/音乐/动漫专页返回主页时清除固定页源；两端首页「专页源」入口由顶栏移到分类导航下方，遥控器从分类栏向下即可聚焦 |


七十一个补丁按 0001 → 0002 → … → 0072 顺序应用到上游提交即得到当前可构建版本（0034 为纯工作流修复，没有独立补丁文件；0035、0036、0037、0038、0039、0040、0041、0042、0043、0044、0045、0046、0047、0048、0049、0050、0051、0052、0053、0054、0055、0056、0057、0058、0059、0060、0061、0062、0063、0064、0065、0066、0067、0068、0069、0070、0071、0072 见下文第三十七、三十八、三十九、四十、四十二、四十四、四十五、四十六、四十七、四十八、四十九、五十一、五十二、五十三、五十四、五十五、五十六、五十七、五十八、五十九、六十一、六十二、六十三、六十四、六十五、六十六、六十七、六十八、六十九、七十、七十一、七十二、七十三、七十四、七十五、七十六、七十七节，验证记录见第三十九节）（0004 会删除 0001–0003 中未涉及的上游 `Updater` 等文件）。

---

## 二、0001：构建配置与依赖降级

### 2.1 minSdk 21 → 19

全部 12 个 `*/build.gradle` 的 `minSdk` 由 `21` 改为 `19`：

```
app  catvod  hook  tvbus  zlive  quickjs  thunder
youtube  jianpian  forcetech  ijkplayer  pyramid
```

`compileSdk 35`、`targetSdk 28`、Java 11 编译选项保持不变（JDK 17 可编译 Java 11 目标）。

### 2.2 multidex 与 native 库解压

Android 4.4 的 Dalvik 单个 dex 上限 65536 方法。打开 `multiDexEnabled true`，加入 `androidx.multidex:multidex:2.0.1`，并在 `App.attachBaseContext` 调用 `MultiDex.install(this)`。同时设置 `packagingOptions.jniLibs.useLegacyPackaging true`（`extractNativeLibs=true`），保证 API 19 从 APK 解压加载 `.so`。

### 2.3 依赖降级（全部以“运行在 Android 4.4 上”为唯一目的）

原 OK影视 2.5.8 的依赖组合面向 `minSdk 21`。本次改为：

| 依赖 | 原版本 | 改为 | 原因 |
|---|---|---|---|
| `androidx.media3:*` | 1.3.1 | **1.4.1** | 1.4.1 是最后一个 manifest 声明 `minSdk 19` 的 media3；同时修复上游源码使用较新 `SubtitleView` 增量 API 导致的编译失败 |
| `com.squareup.okhttp3:okhttp` / `okhttp-dnsoverhttps` | 5.0.0-alpha.14 | **3.12.13** | OkHttp 4/5 只支持 API 21+；3.12.13 是最后一个完整支持 Android 4.4 的版本，且 `cronet-okhttp:0.1.0` 本身依赖 3.12.13 |
| `androidx.appcompat:appcompat` | 1.7.0 | **1.6.1** | 1.7.0 的 AAR manifest 要求 `minSdk 21`；1.6.1 声明 `minSdk 14` |
| `com.guolindev.permissionx:permissionx` | 1.8.0 | **1.7.0** | 1.8.0 声明 `minSdk 21`；1.7.0 声明 `minSdk 15`，且保留 `PermissionX.isGranted(Context, String)` 与 `init(FragmentActivity/Fragment)` |
| `com.google.code.gson:gson` | 2.11.0 | **2.10.1** | 2.10.1 为 API 19 稳妥版本；本工程只用到 `ToNumberPolicy.LAZILY_PARSED_NUMBER`，2.10.1 已具备 |

依赖降级后，manifest merger 仍报以下 3 个 AAR 声明 `minSdk 21`，在 `app/src/main/AndroidManifest.xml` 以 `tools:overrideLibrary` 放行：

```xml
<uses-sdk tools:overrideLibrary="androidx.media3.datasource.okhttp,io.github.anilbeesetti.nextlib.media3ext,com.whl.quickjs.android" />
```

- `androidx.media3.datasource.okhttp:1.4.1`：薄封装 OkHttp 的 DataSource，源码无 API 21 专属调用（与 OkHttp 3.12 兼容）。
- `io.github.anilbeesetti.nextlib:nextlib-media3ext:0.8.2`：FFmpeg 解码扩展；其 Java 侧实例化失败已在 0002 中改为优雅回退到内置解码器。
- `com.whl.quickjs.android`（`quickjs/libs/wrapper-android-release.aar`）：QuickJS JNI 包装；仅 manifest 声明 21，源码未用到 API 21 专属接口。

其余依赖（material 1.11.0、biometric 1.1.0、room 2.6.1、media 1.7.0、leanback 1.2.0-alpha04、glide 4.16.0、zxing 4.3.0、cronet-embedded 76.3809.111 等）manifest 的 `minSdk` 本身就 ≤ 19，无需改动。

### 2.4 release 签名读取（构建基础设施）

补丁在 `app/build.gradle` 增加可选的 `signingConfigs.release`：当根目录 `local.properties` 中存在 `storeFile/keyAlias/storePassword` 时，release 变体自动使用该签名；不存在时保持上游行为（unsigned release）。这是为了让 CI 产出的 APK 可直接安装，不改变应用代码。

---

## 三、0002：运行期 API 19 兼容修复（20 个文件）

| 文件 | 问题 | 修复 |
|---|---|---|
| `catvod/.../utils/Util.java` | `okhttp3.OkHttp.VERSION` 只存在于 OkHttp 4/5 | 版本串固定为 `okhttp/3.12.13` |
| `quickjs/.../utils/Connect.java` | `RequestBody.create(String, MediaType)` 为 OkHttp 4+ 重载 | 改为 3.12 的 `create(MediaType, String)`；空 body 改为 `create(null, "")` |
| `youtube/.../DownloaderImpl.java` | 同上 | 改为 `create(MediaType, String)` |
| `catvod/.../net/OkHttp.java` | DoH 子客户端未使用 `SSLCompat`，API 19 默认不启用 TLS 1.2，DoH 握手易失败 | DoH 客户端 builder 同样挂 `sslSocketFactory(new SSLCompat(), SSLCompat.TM)` |
| `app/.../player/Players.java`、`receiver/ActionReceiver.java`、`mobile/.../MainActivity.java` | `PendingIntent.FLAG_IMMUTABLE` 为 API 23 常量 | 仅 `SDK_INT >= M` 时附加该 flag |
| `app/.../ui/dialog/SubtitleDialog.java` | ① `Drawable.setTint` 为 API 21；② 使用 media3 1.4.1 不存在的 `SubtitleView.addBottomPadding/getBottomPadding/subBottomPadding/addTextSize/getTextSize/subTextSize` | ① 改 `DrawableCompat.setTint(drawable.mutate(), …)`；② 用 1.4.1 的 `setFractionalTextSize` / `setBottomPaddingFraction` 配合 `Setting` 持久值实现等价增减（0 表示默认值，分别取 `SubtitleView.DEFAULT_TEXT_SIZE_FRACTION` / `DEFAULT_BOTTOM_PADDING_FRACTION`） |
| `app/.../receiver/BootReceiver.java` + 新增 `NetworkCallbackCompat.java` | API 19 不存在 `ConnectivityManager.NetworkCallback` / `registerNetworkCallback` | 将 API 21+ 回调实现拆到单独类 `NetworkCallbackCompat`（避免 API 19 验证/加载 `NetworkCallback` 父类），`BootReceiver` 在 `SDK_INT >= 21` 时才调用；API 19 走 `CONNECTIVITY_CHANGE` 广播（`LegacyReceiver`），等网络可用后执行同样的初始化任务 |
| `app/.../utils/Tbs.java` | `Build.SUPPORTED_ABIS` 为 API 21 | API < 21 回退到 `Build.CPU_ABI` |
| `app/.../utils/Util.java` | `BatteryManager.getIntProperty` 为 API 21 | API < 21 回退读取 sticky broadcast `ACTION_BATTERY_CHANGED` 的 `EXTRA_LEVEL/EXTRA_SCALE` 计算百分比 |
| `app/.../ui/custom/CustomWebView.java` | `WebSettings.setMixedContentMode` 为 API 21 | `SDK_INT >= LOLLIPOP` 时才调用 |
| `ijkplayer/.../ui/IjkVideoView.java` | `Context.getDrawable(int)` 为 API 21 | 改 `ContextCompat.getDrawable(context, resId)` |
| `app/leanback/.../VideoActivity.java` | `View.setForeground` 为 API 23 | 封装 `setVideoForeground()`，仅 API 23+ 调用；API 19–22 跳过装饰性遮罩（不崩溃） |
| `app/mobile/.../base/BaseActivity.java` | `Window.setStatusBarColor` 为 API 21 | `SDK_INT >= LOLLIPOP` 时才调用 |
| `app/.../server/process/Action.java`、`Cache.java` | `Objects.requireNonNullElse` 为 Java 9 API（Android 高版本才有） | 改成三元表达式 |
| `app/.../player/exo/NextRenderersFactory.java` | `FfmpegAudioRenderer/FfmpegVideoRenderer` 构造失败直接抛 `RuntimeException`；在 API 19 上若 native 扩展加载失败会崩溃 | 改为捕获 `Throwable` 并记录 warning，跳过 FFmpeg 扩展，保留内置/媒体解码渲染器 |
| `app/.../utils/FileChooser.java` | `MediaStore.VOLUME_EXTERNAL` 常量（API 29） | 用等价字符串 `"external"` |

> `SSLCompat` 本身已把系统支持的协议（含 API 19 上的 `TLSv1.2`）全部启用到 SSLSocket；补丁只保证 OkHttp 主客户端与 DoH 子客户端都走它。

---

## 四、0003：vector drawable 颜色引用字面量化（79 个文件）

OK影视 `app/src/{main,leanback,mobile}/res` 中共 115 个 `<vector>`，其中 79 个在 `fillColor` / `android:tint` 中使用 `@android:color/white`、`@color/white`、`@color/grey_600` 等资源引用。Android 4.4 没有框架 VectorDrawable，由 AppCompat 的 `VectorDrawableCompat` 解析；部分颜色引用（尤其库资源/主题属性引用）在 API 19 上无法解析或渲染成黑块。

补丁把 vector 中的颜色引用替换为字面量：

- `@android:color/white` / `@color/white` → `#FFFFFFFF`
- `@color/grey_600` → `#FF757575`

不改动布局里的 `app:tint="@color/..."`（布局 tint 由 AppCompat 处理，不属于 vector 资源解析）。

---

## 五、0004：去掉应用自更新 + 电视版本地接口选文件（18 个文件）

### 5.1 去掉应用自更新

上游启动时会异步访问 `https://my.t4tv.hz.cz` 拉取版本 JSON，有新版本就弹窗、下载 `update.apk` 并拉起安装；设置页点击版本号/长按也会触发更新。这次全部移除：

| 文件 | 改动 |
|---|---|
| `app/src/leanback/.../Updater.java`、`app/src/mobile/.../Updater.java` | 删除 |
| `app/src/leanback/.../HomeActivity.java`、`app/src/mobile/.../MainActivity.java` | 启动时不再调用 `Updater.get().release().start(...)` |
| `app/src/leanback/.../SettingActivity.java`、`app/src/mobile/.../SettingFragment.java` | 移除版本号行的单击/长按更新入口及 `onVersion/onVersionDev`；版本号仍正常显示 |
| `app/src/{leanback,mobile}/res/layout/dialog_update.xml` | 删除更新弹窗布局 |
| `app/src/main/res/values*/strings.xml` | 删除 `update_version` / `update_check` / `update_confirm` |
| `app/src/main/java/.../Setting.java` | 删除 `getUpdate/putUpdate` |
| `catvod/.../utils/Github.java` | 删除更新服务地址 `my.t4tv.hz.cz` 及 `getJson/getApk`（保留 `getSo` 给 TVBus 使用） |

去掉后应用不再联网检查更新、不再下载/安装 APK，也不会因启动时的更新提示装回非 4.4 版本；`AndroidManifest.xml` 中的 `REQUEST_INSTALL_PACKAGES` 仍保留给本地服务的 `.apk` 推送安装功能使用（本补丁未改该功能）。

### 5.2 电视版「选择文件」按钮 + Android 17 存储适配

**现象**：电视版（leanback）2.5.8 原版配置对话框只有「权限 / 确定 / 取消」三个按钮，没有任何选文件入口；在 Android 17 上即使授予了 `WRITE_EXTERNAL_STORAGE`，分区存储（Scoped Storage）已不允许 targetSdk 28 应用通过原始路径读取 `/sdcard`，本地接口也无法加载。

**改动**：

1. **新增「选择文件」按钮**：`app/src/leanback/res/layout/dialog_config.xml` 增加 `@+id/choose`，文字 `dialog_choose_file`（中文「选择文件」/英文 "Choose file" / 繁体「選擇檔案」）。
2. **SAF 优先**：点击「选择文件」先调用系统文件选择器（`ACTION_OPEN_DOCUMENT`，`FileChooser.pickConfigIntent()`）。选择文件本身不需要存储权限，Android 17 上可用且不会读取整个存储。结果回到 `SettingActivity.onActivityResult`（请求码 `REQUEST_PICK_CONFIG`），用 `FileChooser.getPathFromUri` 解析为真实路径，再拼成 `file:/` 本地接口地址交给 `setConfig`。
3. **电视盒无 DocumentsUI 时回退内置文件浏览器**：`FileChooser.hasPicker()` 检测不到系统选择器时，使用已有的 `com.obsez.android.lib.filechooser`（`ChooserDialog`）从 `/sdcard` 浏览并过滤 `json/txt`。
4. **新增 `StoragePermission.java` 自适应权限**：
   - Android 4.4–10：使用原有的运行时 `WRITE_EXTERNAL_STORAGE`（4.4/5.x 为安装时权限，直接可读）。
   - Android 11–16：`targetSdk 28 + requestLegacyExternalStorage` 仍生效，授权 `WRITE_EXTERNAL_STORAGE` 后可继续用原始路径读取。
   - Android 17+：先检查旧版权限与根目录是否可列；如果分区存储已屏蔽原始路径（`isScopedBlocked()` 检测），跳转系统「所有文件访问权限」页面申请 `MANAGE_EXTERNAL_STORAGE`（`Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION`，失败回退 `ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION`）。授权返回后 `SettingActivity/HomeActivity.onActivityResult` 重新调用 `load(config)`。
   - `AndroidManifest.xml` 增加 `android.permission.MANAGE_EXTERNAL_STORAGE`（本地资源包 `api.json + spider.jar` 需要原始路径访问，所以需要该权限；Android 4.4 会忽略未知权限）。
5. **权限按钮逻辑**：`ConfigDialog` 的「权限」按钮改为走 `StoragePermission`（未授权时先申请 `WRITE_EXTERNAL_STORAGE`，Android 17 被分区存储屏蔽时再跳「所有文件访问权限」）；`SettingActivity.setConfig` 与 `HomeActivity.setConfig` 同样接入这套判断，避免之前只判断 `WRITE_EXTERNAL_STORAGE` 导致授权后仍然读取失败。
6. **加载本地接口后的行为不变**：仍调用 `VodConfig/LiveConfig/WallConfig.load(config)`；`Path.local`、内置 NanoHTTPD 的 `/file` 服务、spider.jar 相对路径解析都不需要改。

> 说明：`MANAGE_EXTERNAL_STORAGE` 在 Google Play 上架需要专项声明，本项目是自编译/侧载的电视应用，不涉及 Play 上架。若设备没有「所有文件访问权限」设置页（部分定制 TV ROM），系统文件选择器仍可把单个接口 JSON 复制到应用缓存后加载，但本地资源包中的 `spider.jar` 需要可读的原始路径，此时只能手动把 `TVBoxOSC` 放进应用可读目录或改用在线接口。

---

## 六、0005：电视版按钮单击即生效（54 个布局文件）

**现象**：电视盒子/电视接鼠标、飞鼠或触摸屏时，电视版（leanback）按钮第一次点击只让按钮获得焦点（出现选中态），要再点一次才真正触发；遥控器方向键 + 确定键不受影响。

**原因**：`app/src/leanback/res` 下的布局几乎在所有可点击控件上都写了 `android:focusableInTouchMode="true"`（166 处）。触摸模式下，带该属性的 View 首次点击会被系统用于 `requestFocus()`（`View.onTouchEvent` 的 ACTION_UP 分支里 `focusTaken` 为真时跳过本次 `performClick`），于是第一次只聚焦、第二次才点击。手机版（mobile）布局没有这个属性，所以没有该现象。

**改动**：删除 `app/src/leanback/res` 布局中 162 处 `android:focusableInTouchMode="true"`，保留 `android:focusable="true"`，遥控器 D-pad 焦点导航与选中样式不变；仅保留 `activity_search.xml` 中搜索输入框 `CustomSearchView` 的 1 处（文本输入需要触摸时获得焦点弹出键盘，且 `EditText` 默认即 `focusableInTouchMode=true`）；`adapter_buttons` / `adapter_display` / `adapter_site` 中原有的 3 处 `focusableInTouchMode="false"` 未改动。

**影响面**：仅电视版布局资源；Java 源码、手机版（mobile）、配置对话框逻辑、播放/解析逻辑均未改动。

---

## 七、0006：电视版触摸滑动列表不再回弹（22 个文件，其中新增 21 个）

**现象**：主页面列表用鼠标/飞鼠/触摸屏向上滑动、把屏幕下方的条目拉起后，一松手（或列表项图片加载触发重排时）列表弹回原来的焦点位置，刚拉上来的条目又缩回屏幕下方。

**原因**：Leanback 的 `VerticalGridView`/`HorizontalGridView`（内部 `GridLayoutManager`）是面向遥控器焦点设计的。触摸拖动时焦点位置 `mFocusPosition` 不变，而滚动过程中列表项图片加载等 `requestLayout` 会触发 `onLayoutChildren()`；默认策略 `FOCUS_SCROLL_ALIGNED` 下 `scrollToFocus` 为真，`focusToViewInLayout()` 会把列表重新对齐回旧焦点，于是出现回弹。

**改动**：
1. 把与 `leanback:1.2.0-alpha04` 配套的 `androidx.leanback:leanback-grid:1.0.0-alpha03`（minSdk 19）的 20 个源码文件内置到 `app/src/leanback/java/androidx/leanback/widget/`；`app/build.gradle` 中 `leanbackImplementation('androidx.leanback:leanback:1.2.0-alpha04')` 排除 `leanback-grid`（避免重复类）。同时把该 AAR 的 styleable 资源内置为 `app/src/leanback/res/values/attrs_leanback_grid.xml`（`focusOutFront/focusOutEnd/focusOutSideStart/focusOutSideEnd/horizontalMargin/verticalMargin/rowHeight/numberOfRows/columnWidth/numberOfColumns`），三个引用 `R` 的类改为导入 `com.fongmi.android.tv.R`。
2. 参考新版 androidx `leanback-grid` 的触摸修复，在 `GridLayoutManager` 回移最小改动：
   - 新增 `PF_IN_DRAGGING_AND_SETTLING` / `PF_IN_MOTION_SCROLL` / `PF_IN_DRAGGING_OR_MOTION_SCROLL` 标记；覆写 `onScrollStateChanged`，在 `SCROLL_STATE_DRAGGING` 置位、`SCROLL_STATE_IDLE` 清除；拖动与 fling 落定期间 `onLayoutChildren` 的 `scrollToFocus` 为 false，布局刷新不再把列表拉回旧焦点。
   - 拖动/fling 期间 `scrollDirectionPrimary()` 持续把 `mFocusPosition` 更新为最接近对齐位置的可见子项（GridView 有焦点时同步 `requestFocus()`），滚动静止后再派发选中回调；之后即使再有延迟的图片加载/重排，也对齐当前可见锚点，不会隔一会儿再回弹。
   - `BaseGridView.onGenericMotionEvent` 在 `ACTION_SCROLL` 期间打开 `PF_IN_MOTION_SCROLL`，鼠标滚轮滚动同样不会回弹。
3. 仅影响电视版（`app/src/leanback`）；手机版代码、依赖与 APK 均未改动，遥控器方向键 + 确定键的焦点对齐行为保持不变。

---

## 八、0007：合并 java/python 为单一通用包 universal（1 个文件）

**背景**：上游 OK影视/TV 的 `api` flavor 维度原本有 `java` 和 `python` 两个值，对应历史上「Java 爬虫（jar / csp_）」和「Python 爬虫（Chaquopy + `pyramid` 模块，`.py` 站点）」两条解析引擎。但 OK影视 2.5.8 已经不再编译 Python 引擎：

- 根 `build.gradle` 虽保留 `id 'com.chaquo.python' version '14.0.2' apply false`，但 `settings.gradle` 并未 `include ':pyramid'`，`app/build.gradle` 也没有依赖 `:pyramid`；
- 两个 flavor 在 `app/build.gradle` 里只是两个空壳，没有任何 flavor 专属源码目录（`app/src/java`、`app/src/python` 都不存在），也没有 `javaImplementation` / `pythonImplementation` 差异；
- `BaseLoader` 对 `api` 含 `.py` 的站点走 `PyLoader`，其 `init()` 反射 `com.undcover.freedom.pyramid.Loader` 必然失败，`getSpider()` 返回 `SpiderNull`。

因此上游构建出的 `*-java-*.apk` 与 `*-python-*.apk` **功能完全一致**，两者都只能加载 Java jar（`spider.jar`）与 JS 爬虫，都不能运行 `.py` 站点；差别仅在 `BuildConfig.FLAVOR_api` 字符串和输出文件名。

**为什么不能在 4.4 兼容版里恢复 Python 引擎**：真正运行 `.py` 站点需要把 `:pyramid` + Chaquopy 接回构建，而 Chaquopy 14 要求 `minSdkVersion >= 21`（Android 5.0+，官方 Gradle 插件文档明确要求），且其 Python 3.8 运行时、`lxml` 等 pip 原生包也不支持 Android 4.4；强行 `overrideLibrary` 绕过清单合并，在 4.4 上调用 `Python.start()` 仍会失败，同时每个 ABI 会增加数十 MB 体积与 Chaquopy 构建期下载/编译 pip 包的复杂度。在「Android 4.4 兼容」这个目标下，Python 引擎无法支持。

**改动**：`app/build.gradle` 的 `productFlavors` 中删除空的 `java { dimension "api" }` 与 `python { dimension "api" }`，替换为单一 `universal { dimension "api" }`。`flavorDimensions` 仍为 `["mode", "api", "abi"]`，因此变体任务与输出名从 `LeanbackJavaArmeabi_v7aRelease` / `leanback-java-armeabi_v7a.apk` 变为 `LeanbackUniversalArmeabi_v7aRelease` / `leanback-universal-armeabi_v7a.apk`。

**影响面**：仅 `app/build.gradle` 的 api flavor 定义；Java 源码、依赖、`BuildConfig` 字段、以及原有的 Java jar / JS 爬虫加载逻辑均未改动。手机版（mobile）与电视版（leanback）同样只剩一个通用包 `universal`，构建变体数量减半；设置页底部的版本信息会显示 `leanback-universal-armeabi_v7a`。

**能力边界（不要误解为同时支持 Python 爬虫）**：`universal` 是「Java jar + JS 爬虫 + 应用全部既有功能」的单一通用包，与原 `java` 包能力完全相同；`.py` 站点（`api` 以 `.py` 结尾）需要 Python 引擎，本版本不支持，仍会返回空结果（与上游 2.5.8 的 `java`/`python` 两个包一致）。

---

## 九、0008：多日 EPG/XMLTV 解析与直播源解析增强（10 个文件）

> 移植自影视（FongMi/TV）5.9.x 的 EPG 与直播源解析改进（A1+A2），按 Android 4.4（API 19）可用的 Java 7 写法改写，不使用 `java.time` / `record` / `List.of` / `stream` / Java 8 集合默认方法。

### 9.1 多日 EPG / XMLTV（A1）

原版 `api/EpgParser.java`（90 行）只解析「当天」：`yyyyMMddHHmmss Z` 单一时间格式、只按 `display-name == tvgName` 匹配、单文件、只保留当天条目，跨午夜节目在次日不显示。

改动后：

- **多日解析**：一次解析 XMLTV 中所有日期节目，按 `yyyy-MM-dd` 分组存入 `Channel.dataList`（`Channel.setData(Epg)` 同日期合并去重）；`Channel.getData()` 返回「今天」视图，自动并入前一天开始、跨午夜仍在播的节目（`start < 今天0点 < end`）并按开始时间排序。leanback/mobile `LiveActivity` 无需改动即可显示当天节目表，且不丢跨午夜内容。
- **多种时间格式**：`yyyyMMddHHmmss`、`yyyyMMddHHmm`、缺省日/月/年，以及 ` Z` / ` UTC` / ` GMT` / `+08:00` / `+0800` / `-0500` 等时区偏移；无偏移按系统时区解析（`live.getEpg()` 含 `serverTimeZone=` 时按该时区）。
- **频道匹配**：新增 `Channel.tvgId`（`tvg-id`）；匹配时先用 XMLTV `channel id` 直配 `tvg-id` / `tvg-name` / 频道名，再用 `display-name`（支持多个）匹配；`<icon src>` 在频道无 logo 时补全。
- **多 XML / gzip / 缓存**：`Live.getEpgXml()` 解析逗号分隔的多个 EPG 地址（`url-tvg` / `x-tvg-url` / `tvg-url`）；按 gzip 魔数识别 `.gz`（不依赖后缀）；缓存文件按 URL md5 命名，当天且 6 小时内有效，缓存损坏自动重下；单个地址失败不影响其他地址。
- **接口 EPG 兼容 JSON 与 XML**：`LiveViewModel.getEpg` 对含 `{date}` 的 EPG 接口模板拉取「昨天/今天/明天」三天并缓存到 `dataList`（已有日期不重复请求）；`Epg.objectFrom` 在响应不是 JSON 时按 XMLTV 文本解析（`EpgParser.getEpg`）。
- **其他**：`Tv` 模型支持 `<tv date>`、多个 `display-name`、`<icon src>`、多语言 `title`；`EpgData` 跨午夜结束时间顺延（`checkDay`）；`isInRange` 改为 `start <= now < end` 半开区间。

### 9.2 直播源解析增强（A2）

`api/LiveParser.java` 在保留原逻辑的基础上补齐：

- M3U 属性：`tvg-id`、`tvg-chno`（保留指定频道号，不再被自动编号覆盖）、`http-user-agent`（频道级 UA）、`catchup-replace`、`tvg-url` / `url-tvg`（逗号分隔多个 EPG 地址）；`#EXTM3U` 与 `#EXTINF` 均支持 `catchup` / `catchup-source` / `catchup-replace`。
- 设置行：`forceKey=`；`#EXTVLCOPT:http-cookie`、`#EXTVLCOPT:http-referrer`；`#KODIPROP:inputstream.adaptive.drm_legacy=type|key`（兼容 `widevine|http://license|Header=..`）；`#KODIPROP:inputstream.adaptive.common_headers`；`#EXTHTTP:` / `header=` 与 `stream_headers` 累加合并而不是覆盖。
- URL 行与 TXT 每行的 `|` 头信息：支持 `User-Agent=..&Referer=..`、多个 `|` 分段，以及 `drmScheme=` / `drmLicense=` 内联 DRM 头；TXT 多个源以 `#` 分隔时逐个解析（不再把 `|` 头拼进播放地址）。
- `Catchup`：新增 `replace` 字段（append 回看时先按 `源,目标` 正则替换，替代写死的 `/PLTV/ → /TVOD/`）；`${(b)格式}` / `${(e)格式}` 使用开始/结束时间戳格式化，支持 `|UTC` 后缀、`timestamp` 及 `${utc:..}` / `${utcend:..}` 占位。
- `Drm`：新增 `forceKey`、`header`；`Drm.get()` 把 header 作为 `setLicenseRequestHeaders`、`forceKey` 作为 `setForceDefaultLicenseUri(true)` 传给 media3（1.4.1 均支持）；旧签名 `Drm.create(key, type)` 保留。

**影响面**：仅直播 EPG / 频道解析与数据 bean；不新增依赖、不改 UI、不改 Room 数据库结构（`Channel` 不是 Room 实体，新增字段只影响配置 JSON 序列化，缺字段按空处理，旧配置兼容）。

---

## 十、0009：在线字幕搜索 + 播放器细节（52 个文件，其中新增 32 个）

> 移植自影视（FongMi/TV）5.9.x 的 A3（在线字幕搜索与下载）与 A5（播放器细节），按 Android 4.4（API 19）可用的 Java 7 写法改写（无 `record` / `switch` 表达式 / `List.of` / `Map.of` / `stream().toList()` / `String.isBlank` / lambda；OkHttp 3.12；media3 1.4.1），不新增依赖、不改 Room 数据库结构。

### 10.1 在线字幕搜索与下载（A3）

- **四个字幕源**（`api/SubtitleServiceSource.java`、`api/AssrtSource.java`）：
  - **SubtitleDB**（`api.thesubtitledb.org/v1/by-title`，有集数时走 `season/{s}/episode/{e}`，支持 `offset` 分页与 404 空结果）；
  - **射手 Shooter**（`www.shooter.cn/api/subapi.php` POST `format=json&lang=Chn&pathinfo=`，`0xff` 视为无结果）；
  - **迅雷字幕 Xunlei**（`api-shoulei-ssl.xunlei.com/oracle/subtitle?name=`，按 `title` 或 `title SxxEyy` 查询，下载域名 `subtitle.v.geilijiasu.com`）；
  - **ASSRT**（`api.assrt.net/v1/sub/search|detail`，需要用户填写 API token；主域名失败自动切换备用 `api.makedie.me`；下载链接只接受 `file0/file1.assrt.net` 的 `download/{id}/{file}` 或 `onthefly/{id}/...` 形式并转 https，附加 `Authorization: Bearer`）。
- **查询构造**（`api/SubtitleQuery.java`）：关键词自动识别 `S01E02`；集数输入框支持 `S1E2`、`第1季第2集`、`第2集`、`E2`、纯数字，NFKC 归一化；非法集数输入提示 `subtitle_search_episode_invalid`；集数留空只按片名搜索。默认从当前 `History.vodName` 与当前集名预填（如「第01集」→ 第 1 集）。
- **搜索对话框**（`ui/dialog/SubtitleSearchDialog.java` + leanback/mobile `dialog_subtitle_search.xml`、`adapter_subtitle.xml`、`ui/adapter/SubtitleAdapter.java`）：
  - 关键词 / 集数输入（IME 搜索键触发）；「来源」按钮在「全部」与各已启用源之间轮换并立即重搜；「服务」按钮打开 `SubtitleServicesDialog`；「搜索」按钮；状态文本 + 进度条；
  - 结果列表到底自动加载更多（按各源 `nextOffset` 分页；单个源失败时在状态栏列出失败源，不阻塞其他源结果）；
  - 点击远程结果 → 后台下载到 `Path.cache("subtitle/...")`（上限 32MB）；`.zip` 用 `ZipInputStream` 解压到缓存目录（上限 256 项 / 128MB，过滤非字幕文件并做路径穿越检查），多文件时在列表里二次选择；ASSRT 搜索结果是详情条目（无直链）→ 调 `detail` 拉取 `filelist`/`sub` 后下载；下载完成后调用 `Players.setSub(Sub)` 立即切换字幕并提示 `subtitle_search_applied`（ijk 播放器提示 `subtitle_search_need_exo`）。
  - 关闭对话框会取消所有进行中的 OkHttp `Call` 与下载循环（`SubtitleApi.cancel()` + `SubtitleArchive.Cancel` 取消标记）。
- **服务设置**（`setting/SubtitleServiceSetting.java`、`ui/dialog/SubtitleServicesDialog.java`）：SubtitleDB / 迅雷 / 射手默认启用，ASSRT 需填 token 后启用（token 存于既有 `Prefers`：`subtitle_search_token`，点击保存时校验可打印 ASCII 字符）；`getReadyOptions()` 只返回已启用且凭据有效的源。
- **入口**：播放页字幕轨对话框（`TrackDialog`）在「字幕」页新增两个图标按钮——放大镜（在线搜索）与偏移（见 10.2）；`TrackDialog.Listener` 新增 `default onSubtitleSearchClick()/onOffsetClick()`，leanback/mobile `VideoActivity` 覆盖实现，`LiveActivity`/`CastActivity` 不受影响。
- **网络与线程**（`api/SubtitleApi.java`、`api/SubtitleRequest.java`、`utils/SubtitleArchive.java`、`utils/SubtitleFile.java`）：查询请求 8s 超时，响应解析在 OkHttp 线程，结果经 `App.post` 回主线程且校验请求代号（旧请求结果自动丢弃）；下载/解压用 `App.execute` 后台线程；全部使用 `OkHttp.client(ms).newCall(request)` + `call.enqueue/cancel`（本版 `OkHttp.client(int)` 单位为毫秒）。
- **字幕文件与 MIME**（`utils/SubtitleFile.java`、`bean/SubtitleSearchItem.java`、`bean/Sub.java` 新增 `Sub.from(name, url, lang, format)`）：支持 `.srt/.ass/.ssa/.vtt/.ttml/.xml/.dfxp`（及 zip 内这些文件）；`Sub.format` 按扩展名写入 `application/x-subrip` / `text/x-ssa` / `text/vtt` / `application/ttml+xml`，供 exo 单文件字幕解析器选择。字幕缓存文件按 URL md5 命名并保留扩展名。

### 10.2 播放器细节（A5）

- **字幕缩放 50–400%**（`Setting.subtitle_scale`，默认 1.0，范围 0.5–4.0；`ExoUtil.getSubtitleTextSizeFraction()` = 原字号（0 表示 `SubtitleView.DEFAULT_TEXT_SIZE_FRACTION`）× 缩放）：
  - `SubtitleDialog` 的「大 / 小」按钮改为缩放 ±10%，实时显示百分比（布局新增 `@id/percent`）；「重置」同时把缩放恢复 100%；
  - exo 与 ijk 的 `SubtitleView` 均在 `setSubtitleView` 时按「字号 × 缩放」设置 `setFractionalTextSize`。
- **字幕偏移 ±10s（步进 0.1s）**（`Setting.subtitle_text_offset_ms`，默认 0，范围 ±10000ms）：
  - media3 1.4.1 没有 `Player.setTextOffsetMs` 且 `TextRenderer` 为 final，因此新增 `player/exo/OffsetSubtitleParserFactory.java` 包装 `DefaultSubtitleParserFactory`，在 `SubtitleParser.parse(...)` 产出 `CuesWithTiming` 时把 `startTimeUs` 平移 `offsetMs × 1000`（不小于 0，`durationUs` 不变；`startTimeUs == C.TIME_UNSET` 原样透传），并挂到 `MediaSourceFactory` 的 `DefaultExtractorsFactory.setSubtitleParserFactory(...)`；外挂字幕文件（播放器 `.sid` 字幕 / `Players.checkSub` 注入的字幕）解析时生效；
  - `Players.refreshSubtitle()`：保存当前播放位置后 `setMediaSource()` 重建媒体源，使新的偏移量立即重解析生效；`Players.checkSub` 增加首项去重，避免重复刷新时叠加同一条字幕；
  - `OffsetDialog`（`dialog_offset.xml`，电视/手机各一份）：当前值显示（`%+d ms`）、`-0.1s` / `+0.1s` / `重置` / `确定`；关闭时若值有变化才触发 `refreshSubtitle()`；入口同样是 `TrackDialog` 字幕页的偏移图标；
  - **音频偏移不支持**：本版 media3 1.4.1 的 `DefaultAudioSink` 未实现 `AudioSink.setOutputStreamOffsetUs`，音频偏移无法生效，因此对话框只提供字幕偏移，并在布局中以 `offset_audio_unsupported` 字符串明确提示（不呈现无效的音频偏移按钮）。
- **单集重复按钮**：`Setting.isRepeatOne()/putRepeatOne(boolean)`（`play_repeat_one`，默认 false）；leanback `view_control_vod.xml` 在「循环」后新增 `@id/repeat`，mobile `view_control_vod_action.xml` 在循环按钮后新增 `@id/repeat`（文案 `play_repeat`）；点击切换并 `setActivated` 高亮；`checkEnded()` 改为 `Setting.isRepeatOne() || 循环按钮激活` 时 `onReset(true)` 重播当前集（「循环」按钮原有语义不变）。
- **剧集两列 grid**：leanback `VideoActivity.setEpisodeView` 去掉「剧名长度 > 40 退化为 1 列」分支，长标题固定最多两列（`EpisodeDialog` 本就是最多 2 列）。
- **跳过片段 opening / middle / ending**：
  - `bean/SkipSegment.java`（`type=opening|middle|ending`、`start`、`end`，`end` 为空表示到片尾；`isValid()`：`start >= 0`、未知 type 无效、非 `end=null` 时要求 `end > start`）；
  - `gson/SkipAdapter.java` + `bean/Result.java` 新增 `@SerializedName("skips") @JsonAdapter(SkipAdapter.class) List<SkipSegment> skipSegments` 与 `getSkipSegments()`（无 `skips` 字段时返回空列表；解析时丢弃非法项）；
  - leanback/mobile `VideoActivity`：`mSkipSegments` 在 `setPlayer` / 切换画质时从 `Result` 读取，换集/换播放器时清空；`onTimeChanged` 每秒（位置/时长有效时）调用 `skipSegment`：命中 `middle` 总是跳过；命中 `opening` 仅当 `History.opening == 0`（用户未手设片头）时跳过；命中 `ending` 仅当 `History.ending == 0`（未手设片尾）时跳过；普通片段 `seekTo(end)`（不超过 `duration - 500ms`）；`ending` 且到片尾（`end == null` 或 `end >= duration - 1000ms`）时直接 `checkNext()` 切下一集/触发结尾逻辑。
  - 跳过片段来自爬虫 `Result` 的 `skips` 字段（影视 5.9.x 同款格式）；不修改 `History` 表结构，用户手设的片头/片尾优先级更高。

**影响面**：新增 19 个 Java 类与 13 个布局/图标 XML（共 32 个新文件）；三套字符串（默认/简中/繁中）同步新增；修改 `Setting`、`Result`、`Sub`、`Players`、`ExoUtil`、`IjkUtil`、`MediaSourceFactory`、`SubtitleDialog`、`TrackDialog`、两套 `VideoActivity` 及对应布局（20 个修改文件）；未新增 `focusableInTouchMode="true"`（电视版布局仍仅 `activity_search.xml` 1 处）。

---

## 十一、0010：直播 EPG 默认地址设置（16 个文件，其中新增 5 个）

### 11.1 需求与行为

直播源（M3U 的 `x-tvg-url`/`tvg-url`/`url-tvg` 或 JSON 的 `lives[].epg`）没有配置 EPG 时播放页看不到节目单；部分直播源本身不带 EPG 或 EPG 已失效，需要用户自己补一个通用 EPG 地址。

- 设置页（电视版 `SettingActivity` / 手机版 `SettingFragment`）新增「EPG 地址」一项，当前值显示在右侧（未设置时显示「未设置」），点击弹出输入对话框（`EpgDialog`），保存到 `Prefers` 的 `live_epg`（`Setting.getEpg()` / `Setting.putEpg()`）。
- **回退规则**：`Live.getEpgFallback()` —— 直播源自带的 `epg` 非空时优先用源；源没有（`Live.getEpg()` 为空）时才使用设置里的地址。源解析阶段（`LiveParser` 读取 `x-tvg-url`）仍只看源字段，不会被设置值干扰。
- 设置地址支持与源内 `epg` 相同的写法：多个地址英文逗号分隔、XMLTV 地址（`.xml` / `.xml.gz` 等，支持 gzip 魔数识别）、含 `{date}` 的接口模板（按天替换、返回 XMLTV 或 JSON）、地址中 `serverTimeZone=Asia/Shanghai` 指定时区。来自设置的 XMLTV 地址不强制包含 `xml`/`gz` 字样（`Live.getEpgXml()` 逐个尝试解析，失败自动跳过）。
- 生效链路：`EpgParser.start(Live)` 通过 `live.getEpgXml()` / `live.getEpgTimeZone()` 解析并绑定频道节目（`Channel.dataList`）；接口模板经 `Channel.live(Live)` 的 `live.getEpgApi()` 替换 `{name}`/`{epg}`，`LiveViewModel.getEpg(Channel)` 替换 `{date}` 拉取；`LiveViewModel.getLive()` 的时区解析同样使用 `getEpgFallback()`。
- 保存后提示「EPG 已保存，重新进入直播生效」（下一次进入直播 Activity 会重新执行 `getXml(live)`）。

### 11.2 改动清单

| 文件 | 改动 |
|---|---|
| `Setting.java` | 新增 `getEpg()` / `putEpg(String)`（key `live_epg`，trim） |
| `bean/Live.java` | 新增 `getEpgFallback()`（源 `epg` 为空时回退 `Setting.getEpg()`）；`getEpgApi()` / `getEpgXml()` / `getEpgTimeZone()` 改用回退值；回退地址不要求含 `xml`/`gz` |
| `bean/Channel.java` | `live(Live)` 的接口模板判断改用 `live.getEpgApi()`（支持设置的模板地址） |
| `model/LiveViewModel.java` | `getLive` 的 `setTimeZone` 改用 `item.getEpgFallback()` |
| `impl/EpgCallback.java`（新） | 设置回调接口 `setEpg(String)` |
| `ui/dialog/EpgDialog.java`（leanback/mobile 各一，新） | EPG 地址输入对话框（标题、输入框、说明、确定/取消；电视版 `CustomEditText` + `selector_text`，手机版 `TextInputLayout` + Material 对话框） |
| `res/layout/dialog_epg.xml`（leanback/mobile 各一，新） | 对话框布局 |
| `leanback/.../SettingActivity.java` + `activity_setting.xml` | 直播行下方新增「EPG 地址」行（`focusable="true"`，显示当前值），点击弹 `EpgDialog`，保存回调 `setEpg` |
| `mobile/.../SettingFragment.java` + `fragment_setting.xml` | 同上（手机版样式） |
| `res/values{,-zh-rCN,-zh-rTW}/strings.xml` | 新增 `setting_epg`、`epg_none`、`epg_hint_url`、`epg_hint`、`epg_saved`（三语同步） |

**影响面**：新增 5 个文件（2 个 `EpgDialog`、2 个 `dialog_epg.xml`、1 个 `EpgCallback`），修改 11 个文件；未新增依赖、未改 Room 实体/列、未新增 `focusableInTouchMode="true"`；设置页 EPG 行使用 `focusable="true"`（电视版）。

**已知边界**：直播源自带 EPG 时仍以源为准（设置不会覆盖）；设置修改后在下次进入直播页时生效；`EpgParser` 的 XMLTV 文件缓存按 URL md5 存放（`Path.epg()`）；0011 起改为按自然日有效（当日首次加载时下载一次，当天其余时间复用，次日首次加载重新下载），详见第十二节。

---

## 十二、0011：EPG 当日首次后台静默下载与历史记录（14 个文件，其中新增 4 个）

### 12.1 需求与行为

- **当日首次加载后台静默下载**：`EpgParser` 的缓存策略由「6 小时有效」改为「按自然日有效」（`isFresh()` 只校验缓存文件存在、非空且 `lastModified` 属于今天）。当天第一次进入直播、缓存未命中时，后台线程先 `Thread.sleep(3000)` 再开始下载（避开起播/切源瞬间的 CPU 与带宽竞争），下载、解压、解析、绑定全部在 `LiveViewModel` 的 XML 后台执行器里完成；不显示进度、失败不弹提示，只写 `EpgParser` 日志（`cache hit` / `download start` / `download done bytes=` / `start done elapsed=ms`）。当天其余时间再进入直播直接复用缓存（`cache hit`），不再重复下载。
- **后台超时放宽**：`Constant.TIMEOUT_XML` 由 `15 * 1000` 放宽到 `180 * 1000`（3 分钟），覆盖数 MB 级 EPG 下载 + 弱机解析耗时；EPG 下载单独使用 OkHttp 客户端（连接/写入 15 秒、读取 60 秒，原默认 30 秒），并在流式读取循环里检查线程中断，`shutdownNow()` 时立即 `call.cancel()` 中止请求，退出页面/切换直播源不会长期占用连接。
- **EPG 设置历史**：与设置页直播行的历史按钮一致，在「EPG 地址」行右侧新增历史图标（`@+id/epgHistory`，`ic_setting_history`）。`Setting.putEpg()` 保存非空地址时自动调用 `addEpgHistory()`（key `live_epg_history`，换行分隔，去重、最新在前、最多 10 条）；打开历史弹窗时也会把当前生效地址补记到最前。点击历史图标弹出 `EpgHistoryDialog`（复用 `dialog_history.xml` 列表布局）：点击某条通过 `EpgCallback.setEpg()` 立即切换并保存，右侧删除按钮移除单条，无记录时提示 `epg_history_empty`（暂无 EPG 历史记录）。
- 生效链路与 0010 相同：保存后提示「EPG 已保存，重新进入直播生效」；进入直播后 `LiveViewModel.getXml(live)` → `EpgParser.start(live)` 在后台执行。

### 12.2 改动清单

| 文件 | 改动 |
|---|---|
| `Constant.java` | `TIMEOUT_XML` 15s → 180s，注释改为「EPG 後台靜默下載時間（當日首次加載，放寬到 3 分鐘）」 |
| `api/EpgParser.java` | 移除 `CACHE_TTL`，`isFresh()` 改为当日有效；新增 `DOWNLOAD_DELAY=3s`、`delayBeforeDownload()`（可中断）；`download()` 使用 `OkHttp.client().newBuilder()` 放宽连接/读取超时，读取循环检查中断并 `call.cancel()`；补充 `cache hit` / `download start` / `download done bytes=` 日志 |
| `Setting.java` | 新增 `getEpgHistory()` / `addEpgHistory()` / `removeEpgHistory()`（key `live_epg_history`，上限 10 条）；`putEpg()` 保存非空地址时自动记录历史 |
| `leanback/.../SettingActivity.java` + `activity_setting.xml` | EPG 行改为「EPG 项（weight 1）+ `epgHistory` 历史图标」横向布局（`focusable="true"`，样式与直播行一致）；点击历史图标打开 `EpgHistoryDialog` |
| `mobile/.../SettingFragment.java` + `fragment_setting.xml` | 同上（手机版 `shape_item` 样式） |
| `leanback/.../ui/adapter/EpgHistoryAdapter.java`（新） | EPG 历史列表适配器，复用 `AdapterConfigBinding`（文字 + 删除） |
| `leanback/.../ui/dialog/EpgHistoryDialog.java`（新） | 电视版 EPG 历史弹窗：点击切换 `EpgCallback.setEpg`、删除 `Setting.removeEpgHistory`，空列表提示 |
| `mobile/.../ui/adapter/EpgHistoryAdapter.java`（新） | 手机版 EPG 历史列表适配器 |
| `mobile/.../ui/dialog/EpgHistoryDialog.java`（新） | 手机版 EPG 历史弹窗（`Fragment` 入口，复用 `DialogHistoryBinding`） |
| `res/values{,-zh-rCN,-zh-rTW}/strings.xml` | 新增 `epg_history_empty`（No EPG history / 暂无 EPG 历史记录 / 暫無 EPG 歷史記錄） |

**影响面**：新增 4 个文件（双端 `EpgHistoryAdapter`、`EpgHistoryDialog`），修改 10 个文件；未新增依赖、未改 Room 实体/列、未新增 `focusableInTouchMode="true"`；EPG 历史保存在 `Prefers`（`live_epg_history`），最多 10 条。

**已知边界**：同一自然日内 EPG 地址的内容更新不会重新下载（当天复用首次下载的缓存；次日首次加载或清除应用数据后重新拉取）；下载或解析失败不会写入缓存，下次进入直播会再次尝试；历史记录只保存地址字符串，不保存解析结果；记录上限 10 条，超出后丢弃最旧一条。

---

## 十三、0012：手机版投屏发送原始播放地址与点播广告倒退跳过（9 个文件，均为修改）

### 13.1 调查结论：手机版投屏原来发送什么

手机版投屏（`CastDialog`）有两条链路：

- **DLNA 设备**：`CastDialog.onConnected()` 调用 `control.setAVTransportURI(video.getUrl(), ...)`，`video` 由 `CastVideo.get(name, mPlayers.getUrl())` 构造，`mPlayers.getUrl()` 就是当前实际播放地址（解析后的原始直链）。但 `CastVideo` 原来只处理 `file://`（转手机本地服务地址）和 `http://127.0.0.1:7777?...`（取 `url` 参数），并把 `127.0.0.1` 替换为手机局域网 IP；**没有还原 `proxy://` 与本机 `http://127.0.0.1:端口/proxy?url=xxx` 这类本地代理地址**，遇到代理播放的源时投屏发出的是手机本地代理地址而不是原始播放地址。
- **同款本应用设备（电视端 OK影视，`fm=true`）**：手机版向设备 `/action?do=cast` POST 的表单原来只有 `device` / `config` / `history`，**完全没有发送手机当前播放的 URL**；接收端按 `history` 的站点与 `vodId` 重新走一遍详情/播放解析，电视端解析出的线路可能与手机不同，也可能解析失败。

### 13.2 改动

| 文件 | 改动 |
|---|---|
| `main/.../bean/CastVideo.java` | 新增 `original()` / `queryUrl()`：`proxy://...` 与 `http://127.0.0.1|localhost|本机IP/proxy?url=xxx` 还原出 `url` 参数作为原始播放地址；本地文件仍转为手机本地服务地址（否则接收端无法访问）；保留 7777 与 `127.0.0.1` 替换兜底 |
| `main/.../event/CastEvent.java` | 新增 `url` / `header` 字段与 `getUrl()` / `getHeader()`；保留原构造与 `post()` 重载（默认空串），兼容旧调用 |
| `main/.../server/process/Action.java` | `onCast()` 读取表单 `url` / `header` 并传给 `CastEvent.post(...)` |
| `mobile/.../ui/dialog/CastDialog.java` | `video(CastVideo)` 把 `video.getUrl()` 作为 `url` 加入投屏表单；新增 `header(Map)` 把当前播放请求头（`App.gson().toJson`）作为 `header` 加入表单（仅非空时） |
| `mobile/.../ui/activity/VideoActivity.java` | `onCast()` 追加 `.header(mPlayers.getHeaders())`；新增 `cast(activity, history, url, header)`；新增 `getCastUrl()` / `getCastHeader()`；`getPlayer()` 若存在 `cast_url` 则不再调用 `playerContent` 解析，直接构造 `Result`（`setParse(0)`、`setUrl(castUrl)`、`setFlag`、`setKey`、请求头 → `setHeader`）调用 `setPlayer()` 播放，并清除 extra（后续切集仍走正常解析）；`onTimeChanged()` 接入 `mPlayers.checkAdRewind(position)` |
| `mobile/.../ui/dialog/ReceiveDialog.java` | `onReceiveCast()` 改为 `VideoActivity.cast(getActivity(), history, event.getUrl(), event.getHeader())` |
| `leanback/.../ui/activity/HomeActivity.java` | `onCastEvent()` 改为 `VideoActivity.cast(this, history, event.getUrl(), event.getHeader())` |
| `leanback/.../ui/activity/VideoActivity.java` | 与手机版相同：新增带 `url`/`header` 的 `cast(...)`、`getCastUrl()`/`getCastHeader()`、`getPlayer()` 优先用 `cast_url` 直接播放、`onTimeChanged()` 接入 `mPlayers.checkAdRewind(position)` |
| `main/.../player/Players.java` | 新增广告倒退检测与自动跳过（见 13.3）；`seekTo(long)` 记录手动 Seek 时间并清理检测基准；`reset()` / `setMediaSource(...)` 调用 `resetAdState()` |

**投屏兼容性**：旧电视端收到新手机端多出来的 `url`/`header` 字段会忽略，继续按 `history` 解析；新电视端收到旧手机端（没有 `url` 字段）时 `cast_url` 为空，也继续按 `history` 流程解析。DLNA 链路无需接收端配合。

### 13.3 点播广告倒退跳过：可以实现，已实现

**原理**：双端 `VideoActivity.onTimeChanged()` 由 `Clock` 每秒回调一次（`PlayerEvent.prepare()` 时注册）。`Players.checkAdRewind(long current)` 记录上一次采样位置 `adPosition` / 时间 `adTime`：

- 判定条件：`isVod()`（时长 > 5 分钟）且正在播放（`isPlaying()`）；距上次手动 Seek ≥ 3 秒；距上次采样 `elapsed` 在 `(0, 15000]` ms 内；`last - current >= 3000ms`（异常后退）。
- 命中后：`target = last + 1000ms`（即「后退之前的播放进度推进一秒」，并限制不超过 `duration - 500ms`）；调用 `seekInternal(target)`（不记为手动 Seek），`adPosition` 直接更新为 `target`，返回 `true` 让本轮 `onTimeChanged()` 提前返回（不把倒退位置写入历史）；日志输出 `ad rewind last -> current, skip to target`。
- 若 Seek 到 `target` 后再次遇到同一广告触发点回退（说明上次采样点离真实触发点不足 1 秒），下一秒会继续以 `target + 1 秒` 前进，直至越过触发点；`adSeekTime` 在自动 Seek 后 2 秒内若位置仍低于目标则不重复触发，避免连续刷 Seek。

**防误触**：

- 所有界面手动 Seek 都经由 `Players.seekTo(long)`（手势快进/快退、进度条拖动、遥控器、MediaSession、跳过片段），统一记录 `manualSeekTime` 并清空 `adPosition`；手动 Seek 后 3 秒内不做判定。
- 暂停/缓冲（`!isPlaying()`）不判定：位置未变或前进时刷新基准；如果缓冲期间位置已倒退（插播回退导致缓冲），保留回退前基准，恢复播放后 `elapsed ≤ 15s` 仍可识别。
- 切集、切换解码/播放器、重设媒体源时 `reset()` / `setMediaSource()` 调 `resetAdState()` 清空基准；`reset()` 也会清空手动 Seek 时间。
- 只有 `isVod()` 时长超过 5 分钟的点播启用；直播页（`LiveActivity`）不接入；正常前进（含倍速）、暂停、拖动进度条不会触发。

**已知边界**：只依据播放器上报的播放位置变化判断，不解析流内广告标记；如果回退同时卡顿缓冲超过 15 秒或 `Clock` 采样中断，本次不触发；后退幅度小于 3 秒的轻微抖动不处理；该功能常开，没有单独的设置开关；触发后若广告机制持续把位置拉回，会每秒推进 1 秒直至越过。

---

## 十四、0013：Android 4.4 播放页与 X5 安装崩溃修复（4 个文件，其中新增 1 个）

### 14.1 问题现象（Android 4.4.2 / API 19 真机 ZTE KerryBox 实录）

| 现象 | 崩溃栈要点 | 根因 |
|---|---|---|
| 打开直播（`LiveActivity`）/ 点播播放页即闪退 | `Unable to start activity ... LiveActivity` → `java.lang.IllegalArgumentException: MediaButtonReceiver component may not be null`（`android.support.v4.media.session.MediaSessionCompat` 构造，`LiveActivity` 里 `Players.create()` → `createSession()`） | Android 5.0 以下 `MediaSessionCompat` 必须有媒体键接收组件：2 参构造会调用 `androidx.media.session.MediaButtonReceiver.getMediaButtonReceiverComponent()` 在清单里查找带 `ACTION_MEDIA_BUTTON` 的接收器；电视版清单没有该接收器 → 返回 null → `MediaSessionImplBase` 构造直接抛异常。上游 `minSdk 21` 永远走不到这段代码，0001 降级到 19 后才暴露 |
| 设置页安装 X5 内核后闪退 | `android.view.ViewRootImpl$CalledFromWrongThreadException: Only the original thread that created a view hierarchy can touch its views` ← `Tbs$2.onInstallFinish`（内联了 `SettingCustomActivity.onX5Success/onX5Error` 的 `setText`）← `QbSdk$5.onInstallFinish` ← `HandlerThread.run` | TBS 在后台 `HandlerThread` 回调 `TbsListener.onInstallFinish`，回调里直接刷新设置页 `TextView`；`Tbs.init` 的 `PreInitCallback.onViewInitFinished` 也可能在后台线程调用 `Notify.show`（Toast） |

### 14.2 改动

| 文件 | 改动 |
|---|---|
| `app/src/main/java/com/fongmi/android/tv/receiver/MediaButtonReceiver.java`（新增） | 轻量媒体键接收器：收到 `ACTION_MEDIA_BUTTON` 后取 `EXTRA_KEY_EVENT` 的 `KeyEvent`，经 `App.post` 交给当前播放器的 `session.getController().dispatchMediaButtonEvent(event)`（走 `SessionCallback` 的播放/暂停/切集/停止逻辑）；没有播放器或会话时安全忽略。不使用 `androidx.media.session.MediaButtonReceiver`（它在 `onReceive` 里要求存在处理 `MEDIA_BUTTON` 的 Service 或 MediaBrowserService，电视版没有 `PlaybackService`，按键时会抛 `IllegalStateException`） |
| `app/src/main/java/com/fongmi/android/tv/player/Players.java` | `createSession()` 拆出 `createSession(activity, tag)`：`SDK_INT >= 21` 仍用 `new MediaSessionCompat(activity, "TV")`；`SDK_INT < 21` 显式传入 `ComponentName(App.get(), MediaButtonReceiver.class)` 与 `PendingIntent.getBroadcast(..., ACTION_MEDIA_BUTTON ...)`，走四参构造 `MediaSessionCompat(Context, String, ComponentName, PendingIntent)`，不再依赖清单查找 |
| `app/src/main/java/com/fongmi/android/tv/utils/Tbs.java` | `TbsListener.onInstallFinish` 的 `callback.onX5Success()/onX5Error()` 与 `PreInitCallback.onViewInitFinished` 的 `Notify.show` 改为经 `App.post(...)` 切回主线程 |
| `app/src/main/AndroidManifest.xml` | 注册 `.receiver.MediaButtonReceiver`（`exported="false"`，无 intent-filter，仅由应用内 `PendingIntent` 显式投递；手机版原有 `androidx.media.session.MediaButtonReceiver` 与 `PlaybackService` 不受影响） |

**已知边界**：5.0 以下媒体键由系统通过 `AudioManager` 投递给本接收器再转给会话（`SessionCallback` 处理）；5.0 及以上仍走系统原生 `MediaSession`，行为不变。

---

## 十五、0014：文件调试日志（7 个文件，其中新增 1 个）

### 15.1 背景

ZTE KerryBox（Android 4.4.2 / API 19）真机上使用 jar 源时首页列表为空且没有任何提示（同一配置在 Android 9 / 17 设备上列表正常），设备又无法取 logcat。原应用所有日志只走 `Logger`（`AndroidLogAdapter`）与 `printStackTrace()`，不落盘，因此新增文件日志用于定位。

### 15.2 改动

| 文件 | 改动 |
|---|---|
| `catvod/src/main/java/com/github/catvod/utils/LogFile.java`（新增） | 轻量文件日志：初始化时优先选择 `/sdcard/oktv/oktv-debug.log`，不可写则依次回退 `Android/data/<包名>/files/logs/`、应用内部 `files/logs/`；`synchronized` 追加写入，单文件超过 1 MB 自动轮转为 `.old`；每次启动写入 `===== session start =====` 分隔行；写入失败静默忽略，不影响主流程 |
| `app/src/main/java/com/fongmi/android/tv/App.java` | `onCreate` 中调用 `LogFile.init(this)` 并记录包名、版本名、SDK、系统版本、机型与日志路径；包装 `Thread.UncaughtExceptionHandler`，未捕获崩溃先写日志再交给原处理器（保留 CrashActivity 行为） |
| `app/src/main/java/com/fongmi/android/tv/api/config/VodConfig.java` | 记录配置加载 URL、网络加载失败异常、缓存回退、缓存命中，以及配置解析成功后的首页 key / 站点数 / 解析数；解析失败记录异常 |
| `app/src/main/java/com/fongmi/android/tv/api/loader/JarLoader.java` | 记录 jar 解析 key 与来源（截断显示）、`DexClassLoader` 加载结果（文件路径/是否存在/大小）、`dex failed` 异常、`invokeInit` 异常、jar 下载失败异常、`getSpider` 成功/失败（含 `key/api/jar` 与完整异常栈）；`loader == null` 也记录一行 |
| `app/src/main/java/com/fongmi/android/tv/model/SiteViewModel.java` | 首页请求前记录站点 `key/api/type/jar`；任务完成后记录耗时、列表数、分类数与 `msg`；任务失败（含 30 秒超时）记录耗时与完整异常栈，再按原逻辑投递 `Result.empty()`/`Result.error()` |
| `catvod/src/main/java/com/github/catvod/crawler/SpiderDebug.java` | `SpiderDebug.log(String)` 同时写入日志文件（单条截断 4000 字符）；`SpiderDebug.log(Throwable)` 记录完整异常栈 |
| `catvod/src/main/java/com/github/catvod/net/OkHttp.java` | `OkHttp.string(url)` 与 `OkHttp.string(url, headers)` 的异常分支记录 URL 与异常栈 |

**日志内容示例**：启动设备信息 → `VodConfig loadConfig/parseConfig ok home=...` → `SiteViewModel home site=...` → `JarLoader parseJar/load/spider ok` 或 `getSpider failed`（带完整异常栈）→ `SpiderDebug` 记录的首页返回片段 → `SiteViewModel done in ...ms list=...`。

**已知边界**：日志仅用于排查，会包含配置地址、站点 key 与爬虫返回的片段（通常为影视列表 JSON）；不额外记录账号密码。反馈后如不想保留，可删除 `/sdcard/oktv/` 目录或清除应用数据。

---

## 十六、0015：jar/爬虫加载失败可见化 + jar 下载重试校验（2 个文件，均为修改）

### 16.1 背景：用户真机配置包的静态核查

针对 ZTE KerryBox（Android 4.4.2 / API 19）上「用 jar 源首页列表为空且无任何提示、同配置在 Android 9 / 17 设备正常」的问题，对用户提供的配置包 `tvbox_local_20261121_192955.zip`（`api.json` + 旧版 `jar/spider.jar`）与配置实际指向的远程 jar（`www.gitlink.org.cn/api/cykj/cy/raw/spider.jar`，`;md5;48c01f41f2295c2fae7ce86df4d5bd68`，实测 4,780,302 B）逐项核查：

| 核查项 | 结果 |
|---|---|
| 配置结构 | `api.json` 无 `home` 字段，首页取第一个站点 `cy_douban_search`（`type:3`，`api: csp_DoubanSearch`，`DoubanSearch` 类在远程 jar 中存在）；顶层 `spider` 字段为 `https://www.gitlink.org.cn/attachments/entries/get_file?download_url=...;md5;48c01f…`，首次使用需下载 4.78 MB jar 到 `cache/jar/<md5(url)>.jar` |
| 远程 jar 形态 | 4,780,302 B（`classes.dex` 22,426,620 B，dex 035，1204 个类）；含 256 个 `np/protect` 保护类与 `SignGate`（`enabled` 初始 `false`，`allow()` 在其为 `false` 时返回 `true` 并异步刷新） |
| API 19 可链接性 | 用 `sdkmanager` 安装 `platforms;android-19`，解析其 `android.jar`（3412 个类）建立类/方法/字段索引（含父类与接口继承链），与远程 jar 的 15,717 条成员引用逐条比对：**缺失方法 0、缺失字段 0**；缺失类 11 个全部由宿主 APK 提供（`com.github.catvod.crawler/Spider`、gson、zxing、smbj、sardine、zstd，宿主 `app/build.gradle` 均已引入）；`java.util.function` / `java.util.stream` / `java.time` / `java.nio.file` / `java.util.Base64` / `java.lang.invoke` 等 Java 8+ API 均 0 引用；`SignGate` 的 `SigningInfo` 分支仅在 `SDK_INT>=28` 走 |
| 远程下载地址可达性 | 本机实测 HTTPS 200 返回完整 jar（md5 与配置一致），默认协商 `TLSv1.2 ECDHE-RSA-AES256-GCM-SHA384`，同时接受 `ECDHE-RSA-AES128-SHA` / `AES128-SHA` 等 CBC 套件（Android 4.4 + 宿主 `SSLCompat` 可协商）；`http://` 301 跳转到 https |
| 为什么「无任何提示」 | `JarLoader.download()` 失败只记日志并把**不存在的文件路径**交给 `load()`；`getSpider()` 的 `catch (Throwable)` 吞掉异常返回 `SpiderNull`；`SpiderNull.homeContent()` 返回空串，`SiteViewModel.execute()` 得到 `Result.empty()` → 首页静默空白；30 秒超时同理只落 `Result.empty()` |

结论：静态层面未发现该 jar 在 API 19 上的链接级不兼容；真机差异更可能来自**设备侧 jar 下载/载入失败（网络、超时、TLS 协商）**或**爬虫保护壳在 Dalvik 上的运行期异常**。原实现把所有失败都吞掉，界面上无法区分，因此 0015 先让失败原因可见，同时加固 jar 下载。

### 16.2 改动

| 文件 | 改动 |
|---|---|
| `app/src/main/java/com/fongmi/android/tv/api/loader/JarLoader.java` | 新增 `static volatile String lastError` 与 `lastError()` 记录最近一次失败原因（下载失败 / 文件不存在或为空 / `DexClassLoader` 失败 / 爬虫类加载或 `init` 异常 / `loader == null`），`clear()` 与 `parseJar` 入口清空；`download()` 改为最多 2 次尝试、`OkHttp.client(120 * 1000)` 单次 120 秒超时、校验下载内容为有效 zip（`PK` 头且 ≥1 KB），失败抛出带原因的 `RuntimeException` 不再返回假路径；下载成功后按配置 md5 记录 `jar md5 got=... want=... match=...`，不一致仅告警；`load()` 对缺失/空文件直接报错，`putProxy` 失败补日志；`getSpider` 各失败分支写入 `lastError` |
| `app/src/main/java/com/fongmi/android/tv/model/SiteViewModel.java` | `execute()` 失败分支（非 `ExtractException`）先 `LogFile.e("SiteViewModel", "load failed: ...")` 再 `App.post(() -> Notify.show("加载失败：" + msg))` 弹 Toast；`describe()` 展开 `ExecutionException` 因果链（最多 5 层）并特判 30 秒 `TimeoutException`（「请求超时（超过 30 秒）」）；新增 `getSpider(site, recent)` 辅助方法，`type==3` 且拿到 `SpiderNull` 时抛出携带 `JarLoader.lastError()` 的 `IllegalStateException`，替换原有 7 处 `site.spider()` / `site.recent().spider()` 直接调用 |

**行为变化**：jar 下载/载入失败、爬虫类加载失败、`init` 抛异常、首页任务超时或抛异常时，① 原因写入 `/sdcard/oktv/oktv-debug.log`；② 屏幕弹 Toast 显示具体原因（如「加载失败：爬虫加载失败：爬虫 csp_DoubanSearch 加载失败: java.lang.NoSuchMethodError: …」「加载失败：请求超时（超过 30 秒）」「加载失败：爬虫加载失败：jar 下载失败: java.net.SocketTimeoutException…」）。配置解析阶段 jar 下载/载入失败会抛到 `VodConfig.parseConfig` 的 `catch`，走原有配置错误提示。

**已知边界**：Toast 只显示最近一次失败，不改变空列表时的页面样式；若 jar 下载、`getSpider` 都成功而爬虫自身返回空列表且不抛异常，不会弹 Toast（需看日志中的 `done in ... list=0` 与 `SpiderDebug` 片段）。

---

## 十七、0016：Android 4.4 解析内核与失败回退增强（3 个文件，均为修改）

### 17.1 为什么默认选 X5 而不是系统 WebView

Android 4.4 系统 WebView 是 Chromium 33 且无法像 5.0+ 那样通过应用商店独立更新，对现代 HTTPS 解析页的 JS / TLS 支持较弱；而 leanback APK 已内置 47.4 MB 的 `assets/x5.tbs.apk`（TBS 44286 SDK + 46914/46279 内核），由宿主内置 HTTP 服务 `/x5.tbs.apk` 提供，无需外网下载。X5 官方当前最新版已只支持 Android 6.0+，因此**必须保留现有旧版内核，不要升级 TBS SDK 或 x5.tbs.apk**。

其他内核对比：Crosswalk 已停更且需向 APK 增加约 20–30 MB/ABI；UC U4 需额外动态下载内核；GeckoView 最低 API 21。对 4.4 而言，已内置的 X5 就是最现实、最好的 WebView 选择。更稳的策略仍是**优先用 type=1 JSON 解析（纯 OkHttp，完全不碰 WebView）**，把 WebView 嗅探当兜底。

### 17.2 改动

| 文件 | 改动 |
|---|---|
| `app/src/main/java/com/fongmi/android/tv/Setting.java` | `getParseWebView()` 默认值改为 `SDK_INT < 21 ? 1 : 0`，即 API 19 默认选 X5（仍尊重用户手动设置） |
| `app/src/main/java/com/fongmi/android/tv/ui/custom/CustomWebView.java` | 补齐 `shouldInterceptRequest(WebView, String)` 重载（TBS 44286 已提供该签名，API 19 系统 WebView 只回调此重载），与 `WebResourceRequest` 版本共用 `intercept()`；新增 `parsed` 守卫避免双回调重复成功；记录实际内核（X5/system）与嗅探命中的视频 URL 到调试日志 |
| `app/src/main/java/com/fongmi/android/tv/player/ParseJob.java` | 解析线路候选列表（当前线路优先，其余按 JSON 优先排序，最多 4 条）；失败写入 `LogFile` 并弹 Toast「解析失败：全部解析线路失败（已尝试 N 条）」，随后自动切到下一条线路；外层改用单线程、内层提交到 cached 线程池消除互等超时；成功/失败均记录线路、attempt、URL |

**行为变化**：4.4 上首次启动 `Tbs.init()` 会预初始化 X5；若内核未就绪则回退系统 WebView 并在日志中记录 `X5 内核不可用，Android 4.4 已回退系统 WebView`，可在设置「嗅探内核」切换触发从内置 `/x5.tbs.apk` 安装。解析失败不再一闪而过，日志中可看到每条线路的尝试与失败原因。

---

## 十九、0017：手机端批量解析直链 + 推送老电视端生成标准剧集列表（12 个文件，其中新增 2 个）

### 19.1 思路

Android 5 / 9 以下的老电视跑不了现代 JS 源与新版 WebView，与其在 4.4 上硬移植 QuickJS，不如把「解析」放在 Android 9+ 的手机上：手机一次把同一节目当前线路的全部剧集解析成直链，通过已有的局域网 9978 端口推给电视；电视端把包还原成标准 `Result/Vod/Flag/Episode`，**完全复用**现有选集弹窗、自动连播下一集、历史续播与遥控器导航，不需要新增播放列表 UI，也不碰 JS/WebView。

### 19.2 数据流与文件

| 端 | 文件 | 改动 |
|---|---|---|
| 共用 | `bean/EpisodePack.java`（新增） | 剧集包模型 `{title, pic, ts, flags:[{flag, episodes:[{name, url, header, parse}]}]}`；校验上限 2 MB / 500 集；`save()` 写入 `cache/push-episodes.json` 并记 `lastFile`；`toResult()` 构造标准 `Vod/Flag/Episode`；`player()` 按 url 返回带 header/parse 的播放 `Result`；`build()` 供手机端组包 |
| 共用 | `server/process/Action.java`、`event/ServerEvent.java` | 新增 `POST /action?do=episodes`（读 `postData`、校验并保存、记录 `LogFile`）与 `ServerEvent.Type.EPISODES` |
| 共用 | `model/SiteViewModel.java` | 抽出 `fetchPlayer()`；`executePlayer()` 在其前后保持原行为；新增 `parseEpisode()` 供手机批量解析时不停止当前播放；`push_agent` 详情分支识别剧集包返回 `pack.toResult()`，播放分支按包返回带 header/parse 的直链 |
| 电视端 | `leanback/.../HomeActivity.java`、`mobile/.../MainActivity.java` | `onServerEvent` 收到 `EPISODES` 后加载包并以 `key="push_agent"`、`id=包路径`、`name=标题` 启动 `VideoActivity`，之后与正常点播完全一致 |
| 手机端 | `mobile/.../dialog/EpisodeGridDialog.java`、`res/layout/dialog_episode_grid.xml` | 选集弹窗标题行新增「推送到电视」按钮（下载模式隐藏），点击回调 `Listener.onPushEpisodes()` |
| 手机端 | `mobile/.../activity/VideoActivity.java`、`ui/dialog/PushEpisodesDialog.java`（新增）、`strings.xml` / `values-zh-rCN/strings.xml` | `onPushEpisodes()` 后台逐集调 `parseEpisode()`（限 500 集，失败集跳过并提示），组包后弹出设备列表（复用 `Device.getAll()`/`ScanTask`/`DialogDeviceBinding`），点选电视 POST `/action?do=episodes` |

**使用**：手机端打开任一剧集 → 点击「选集」→ 点右上「推送到电视」→ 选择局域网内已安装本应用的电视。电视端收到后直接进入该剧集页面，自动播放第一集，播完自动下一集，选集切集与历史记录与原先一致。

**注意**：推送依赖两端处于同一局域网且电视端 `Server`（端口 9978）已启动；若电视未出现在列表，可点「扫描」或手动在手机配置推送处添加电视 IP。直链带 token/时效时以手机解析时刻为准，失效后重新推送即可。

---

## 二十、0018：手机版 AI 字幕翻译 / 音轨翻译 / 字幕 OCR（21 个文件，其中新增 9 个）

### 20.1 需求与版本策略

参考影视 5.9.x 的手机端能力，把效果明显的 AI 功能加入手机版：外挂字幕翻译、音轨实时识别翻译、硬字幕 OCR 识别翻译。**本版不提高 minSdk（仍为 19）**，手机版与电视版仍可安装到 Android 4.4；这些新功能在运行时按系统版本开关：

| 功能 | 最低系统 | 说明 |
|---|---|---|
| AI 字幕翻译 | Android 5.0（API 21） | 需要 OkHttp/JSON 能力与正则等运行环境；低版本提示需要 Android 5.0 |
| AI 音轨翻译 | Android 5.0（API 21） | 同上 |
| 字幕 OCR | Android 7.0（API 24） | 依赖 `MediaMetadataRetriever` 改进的取帧能力与 JPEG 编码路径；低版本提示需要 Android 7.0 |

`FeatureGate`（`utils/FeatureGate.java`）定义 `Feature` 枚举（名称、最低 API、对应 Android 版本号），`check()` 在不满足时用 `Notify.show` 提示「该功能需要 Android X 以上（当前 Android Y）」并返回 false，调用处直接 return；电视版没有这些按钮入口，其代码路径不受影响。

> 为什么不是「低版本直接裁剪掉」：保持单一 APK、单一手机版安装包；低版本用户点按钮时得到明确提示，而不是界面缺失或崩溃。电视版（leanback）布局与交互保持原样（`dialog_track.xml` 仅加隐藏占位与 `TrackDialog.Listener` 默认方法，`NextRenderersFactory` 挂载的采样处理器无监听器时零回调透传）。

### 20.2 文件与改动

| 文件 | 改动 |
|---|---|
| `main/.../utils/FeatureGate.java`（新增） | 功能门控枚举与 `isSupported/check` |
| `main/.../utils/AiConfig.java`（新增） | 基于 `Prefers` 保存：协议（OpenAI 兼容 / Gemini）、API 地址、文本模型、语音模型、API Key、目标语言（简体中文/繁體中文/English/日本語/한국어）；各字段默认值与回显；`isConfigured()`、`getSummary()` |
| `main/.../api/AiClient.java`（新增） | OkHttp 3.12 同步客户端：`test()`、`translateText()`、`translateLines()`（要求模型返回同数量同序的 JSON 字符串数组，否则报错）、`transcribe()`（OpenAI 走 `/audio/transcriptions` multipart 后再翻译；Gemini 一次 `generateContent` 完成识别+翻译）、`ocrTranslate()`（返回 `{source, translation}`）；统一错误提取（`error.message` 截断 240 字） |
| `main/.../player/AiSubtitleManager.java`（新增） | 读取当前外挂字幕（http/本地/缓存），用 media3 1.4.1 `DefaultSubtitleParserFactory` 解析为文本条目，去标签后按 24 条一批调用 `translateLines`；单批失败时二分递归降级，尽量保住已有结果；补齐缺失时长、生成 UTF-8 SRT 写入 `cache/ai/sub_<md5>.srt` 并 `Sub.from()` 返回；相同字幕+模型+语言命中缓存直接复用 |
| `main/.../player/exo/PcmTapAudioProcessor.java`（新增） | `BaseAudioProcessor` 子类：仅在 PCM 16bit 输入时透传，同时把数据复制回调给监听器（单例 `get()`，无监听器零开销） |
| `main/.../player/exo/NextRenderersFactory.java` | 覆写 `buildAudioSink`，在 `DefaultAudioSink.Builder` 上 `setAudioProcessors(new AudioProcessor[]{PcmTapAudioProcessor.get()})` |
| `main/.../player/AiAudioTranslator.java`（新增） | 实现采样监听：按约 4 秒窗（`sampleRate × channels × 2 × 4s`）切 PCM，单线程串行提交；降混单声道、静音检测（能量均值低于阈值直接丢弃）、线性插值重采样到 16kHz、封装 WAV，交 `AiClient.transcribe()`；结果带 generation 防过期，错误 15 秒限流；`start/stop/reset/isRunning` |
| `main/.../player/AiOcr.java`（新增） | 后台线程用 `MediaMetadataRetriever` 取当前播放进度帧（`OPTION_CLOSEST`，失败回退 `OPTION_CLOSEST_SYNC`；`http/https/content` 用 `setDataSource(url, headers)`，本地用 `setDataSource(path)`），宽度 >1280 等比缩放、JPEG 质量 82，交 `AiClient.ocrTranslate()`，回调 `onResult(source, translation)` / `onEmpty` / `onError`；`finally` 回收 Bitmap 与 retriever |
| `main/.../ui/dialog/TrackDialog.java` | 字幕页新增「AI译」「OCR」两个按钮（仅字幕类型且 `Listener.isSubtitleToolsVisible()` 为真时显示）；新增 `Listener` 默认方法 `isSubtitleToolsVisible/isSubtitleAiOn/isSubtitleOcrOn/onSubtitleAiClick/onSubtitleOcrClick`，电视版不实现即隐藏 |
| `mobile/res/layout/dialog_track.xml`、`leanback/res/layout/dialog_track.xml` | 手机版标题行加 `@+id/translate`、`@+id/ocr` 按钮；电视版加同 id 隐藏占位（保证共享 `TrackDialog` 的 ViewBinding 双端编译） |
| `mobile/.../ui/dialog/AiSettingDialog.java`（新增）、`mobile/res/layout/dialog_ai_setting.xml`（新增） | AI 设置弹窗：协议单选、API 地址、文本模型、语音模型、API Key（密码框）、目标语言点击轮换；「保存」校验 Key 非空后写入并提示；「测试」后台调 `AiClient.test()` 显示成功/失败原因；保存失败不关闭弹窗 |
| `mobile/.../ui/fragment/SettingFragment.java`、`mobile/res/layout/fragment_setting.xml` | 手机设置页新增「AI 翻译与字幕识别」行，右侧显示当前协议·模型摘要或「未配置」，点击弹出 AI 设置 |
| `mobile/.../ui/activity/VideoActivity.java` | 播放页接入：控制栏「AI音轨」按钮；`onSubtitleAiClick`（门控→需 EXO→需配置 Key→开关切换，开启时未选字幕提示、后台翻译并显示进度，成功后 `setSub(译文)` 并保存原字幕用于关闭还原）；`onSubtitleOcrClick`（门控→需配置→开关，循环调度 `AiOcr`：约 1 秒级截帧，识别为空 0.5 秒后重试，忙碌时 500ms 重试，暂停时 800ms 重试，出错每 10 秒最多提示一次）；`showAiOverlay` 在画面下方显示半透明结果条并定时隐藏；`setPlayerView` 切到非 EXO 时自动停止音轨翻译；`onDestroy` 停止 OCR/音轨翻译并清理回调 |
| `main/.../player/Players.java` | 新增 `getSub()` 以便记录/还原原字幕 |
| `main/res/values/strings.xml`、`values-zh-rCN/strings.xml` | 0018 界面文案（中/英） |

### 20.3 使用方式

1. 手机版「设置 → AI 翻译与字幕识别」：选择协议（OpenAI 兼容或 Gemini），填 API Key；OpenAI 兼容可改接口地址（如 DeepSeek `https://api.deepseek.com/v1`、硅基流动 `https://api.siliconflow.cn/v1`）与模型名（默认 `gpt-4o-mini` / `whisper-1`）；Gemini 默认 `gemini-2.0-flash`；点「目标语言」切换，点「测试」确认可用后「保存」。
2. 播放（EXO 播放器）→ 打开字幕/音轨对话框 → 字幕页点「AI译」：把当前外挂字幕翻译成目标语言并立即切换为译文 SRT；再点一次还原原字幕。若还没有外挂字幕，先用在线字幕搜索选一条。
3. 播放页控制栏点「AI音轨」：约 6 秒延迟后画面下方出现识别并翻译后的字幕条，再次点击关闭。
4. 字幕/音轨对话框字幕页点「OCR」：约 1 秒级截取当前画面识别硬字幕并翻译，再次点击关闭。适用于没有外挂字幕的硬字幕片源。

### 20.4 未移植的部分（说明）

- **mpv 引擎 / libass 字幕渲染**：影视 5.9.x 使用 `androidx.media3.mpvplayer` 与闭源 `lib-mpvplayer-release.aar`，本版 media3 锁定 1.4.1（Android 4.4 兼容），本地依赖缓存与上游仓库均无该 AAR，无法直接移植；现有 EXO/IJK 渲染 + AI 字幕翻译/OCR 已覆盖主要观感需求。
- **模块化爬虫运行时（Python/Node/QuickJS 可安装模块）**：需要 Chaquopy（minSdk 21+）与整代替换爬虫架构，且本版 `PyLoader` 反射的 pyramid 类在 2.5.8 已不存在；工程量大且与 Android 4.4 冲突，本次未做。
- **本地 ONNX 翻译 / 更多云服务商 / 实时流式音轨翻译**：需要额外 native 库或实时 WebSocket，对低端机性能与包体积影响大，后续如有需要可在 `AiClient`/`AiAudioTranslator` 上扩展。

---

## 二十一、0019：推送剧集局域网发现可靠性（9 个文件，其中新增 3 个）

### 21.1 问题

0017 的「推送到电视」依赖 `ScanTask` 扫描手机所在 /24 网段（254 个地址各起一个线程，1 秒超时）以及 `Server.get().getAddress()`（内部 `catvod.Util.getIp()` 取 Wi-Fi IP）。实测出现「找不到设备」，可能原因与代码缺陷：

| 原因 | 说明 |
|---|---|
| 弹窗不自动扫描 | 打开弹窗只读数据库里以前连过的设备，必须手动点右上角刷新图标才会扫描；没连过的用户看到空列表 |
| `Util.getIp()` 失败时返回空串 | 取 IP 异常直接 `return ""`，不回落网卡枚举；此时 `base` 为空，生成的全是非法地址，扫描必然 0 结果 |
| 只扫一个网段 | 手机同时有 Wi-Fi / 热点 / 有线等多个 IPv4 时只取 Wi-Fi 一个 /24；跨网段或 Wi-Fi 非默认网络时扫不到 |
| 254 个裸线程 | 一次性创建 254 个线程 + 254 个 OkHttp 调用，低端机或省电模式下容易失败且无任何提示 |
| 没有发现结果反馈 | 扫描中/扫描完/失败界面完全一样，用户无法判断是在扫、扫完了还是手机没拿到 IP |
| 推送超时过短 | 原用 `Constant.TIMEOUT_SYNC = 2000ms`，剧集包最大 2 MB，Wi-Fi 稍慢就写超时 |
| Android 16/17 本地网络保护 | 新系统可能要求本地网络权限，未声明/未申请时局域网访问被拦 |
| 弹窗被其他 BottomSheet 挡住后静默不显示 | `show()` 发现任意 BottomSheet 存在就直接 return，没有提示 |

### 21.2 改动

| 文件 | 改动 |
|---|---|
| `main/.../utils/LanDiscover.java`（新增） | `localIps()` 枚举所有非回环 IPv4，按「wlan/wifi/eth 优先、rmnet/tun 靠后」排序并合并 `WifiManager` 取得的 IP（取不到不再返回空）；`localIp()`/`base24()`/`broadcastAddresses()`（255.255.255.255 + 各网卡广播 + 各 /24 的 .255）；`localUrl()`；常量 `TCP_PORT=9978`、`UDP_PORT=9979`、探测包 `OKTV_DISCOVER_V1` |
| `main/.../server/Server.java` | `start()` 成功后启动 UDP 发现应答线程（绑定 UDP 9979，收到 `OKTV_DISCOVER_V1` 回本机 `Device.get()` JSON；停止服务时关闭）；修复端口重试时 `nano.stop()` 可能空指针；启动日志记录 `port` 与 `ip` |
| `main/.../utils/ScanTask.java` | 重写扫描：`start(List)` = UDP 广播发现（向所有广播地址发 2 轮探测包，按应答来源 IP 校正设备地址）+ 已知/已保存地址 + 各本机网卡所在 /24（最多 3 个子网、最多 768 地址）并行探测（24 线程、800ms 超时、自动跳过本机 IP 与自身 uuid）+ 结果去重保存；`start(String)` = 只探测单个地址（扫码/手动输入）；新增 `normalizeUrl()`（补 `http://`、补默认端口 9978、去掉多余路径）；`Listener` 新增默认方法 `onScanStart/onScanProgress/onScanDone`（不影响既有 4 处调用）；扫描结束写 `oktv-debug.log`（`ScanTask scan done self=... targets=... found=... cost=...ms`） |
| `mobile/.../ui/dialog/PushEpisodesDialog.java`、`mobile/res/layout/dialog_push_episodes.xml`（新增）、`mobile/res/drawable/ic_action_add.xml`（新增） | 独立布局：标题「选择电视」+ 三个图标（`+` 手动添加、扫码、重新扫描）+ 状态行 + 设备列表。打开即自动扫描，状态行显示「正在扫描局域网… 本机 IP：x.x.x.x」→「正在扫描局域网 done/total…」→「已找到 N 台设备」或「未找到设备：…（含 AP 隔离/手动添加提示）」；本机无 IP 时提示检查 Wi-Fi；`+` 弹窗输入 IP（支持 `192.168.1.7`、`192.168.1.7:9978`、带 `http://`），后台探测 `/device` 成功后保存并加入列表；推送改用 15 秒超时客户端并在状态行显示「正在推送到 …」/失败地址；`show()` 用 tag 判重，不再被其他 BottomSheet 静默拦截；Android 16+ 检查/申请 `ACCESS_LOCAL_NETWORK`，授权回调后重新扫描 |
| `main/AndroidManifest.xml` | 声明 `android.permission.ACCESS_LOCAL_NETWORK`（旧系统忽略） |
| `main/res/values/strings.xml`、`values-zh-rCN/strings.xml` | 0019 新增 16 条中英文案（扫描状态、未找到提示、手动添加等） |

### 21.3 使用与排查

1. 手机播放页 → 选集 → 「推送到电视」，弹窗打开即自动扫描，1–3 秒内显示电视设备；点电视即推送。
2. 找不到时：点标题栏「+」输入电视端显示的地址（电视端「推送/配置」页有 `http://192.168.x.x:9978`），或点相机图标扫电视二维码。
3. 常见环境问题（非程序问题）：电视端应用未运行/被系统杀掉；手机与电视不在同一路由器（访客网络、AP 隔离、光猫与路由分层）；手机连了需登录的公共 Wi-Fi 导致本机 IP 为空；Android 16/17 未允许本地网络权限。
4. 排查日志：`oktv-debug.log` 中 `D/Server: started port=9978 ip=...`（电视端是否启动及端口）、`D/ScanTask: scan done self=... targets=... found=... cost=...ms`（手机端扫描了哪些网段、找到几个、耗时）。

---

## 二十二、0020：播放器 IJK 崩溃兜底与爬虫加载失败回退（7 个文件，均为修改）

### 22.1 问题

真机日志（电视端 `oktv-debug.log`，Android 4.4）记录到两类问题：

| 现象 | 原因 |
|---|---|
| 直播页切换直播接口或点停止时应用闪退，崩溃栈 `java.lang.UnsatisfiedLinkError: Native method not found: tv.danmaku.ijk.media.player.IjkMediaPlayer._stop:()V` | 设备实际加载的 `libplayer.so` 与当前 APK 的 Java 层不匹配（常见于覆盖安装后残留的旧版 so）：Java 层声明的 `_stop` 等 native 方法在旧 so 中不存在，调用即抛 `UnsatisfiedLinkError`。`IjkMediaPlayer` 的 native 调用原无任何异常保护，直播页 `Players.setPlayer()`/`stop()`/`reset()` 与 `IjkVideoView.stop()` 均在主线程直接调用，异常直接导致进程退出；切换直播接口与点停止都会走到 `_stop`，因此表现为「切换接口后崩溃」 |
| 首页弹「加载失败」，日志 `spider init failed`，异常栈含 `np.protect` 与 `csp_Yidong4K.init` | 该站点爬虫 jar 经 `np.protect`（NP 管理器加固壳）处理，其 `init` 在 Android 4.4/Dalvik 上抛空指针；异常发生在第三方加固字节码内部，无法从本仓库源码修复。原 `JarLoader` 加载失败后不重试，首页站点失败后也不尝试其他站点，首页直接空白 |

### 22.2 改动

| 文件 | 改动 |
|---|---|
| `ijkplayer/.../IjkLibLoader.java` | 记录原生库加载失败原因 `failure`，新增 `getFailure()` 供上层日志显示 |
| `ijkplayer/.../IjkMediaPlayer.java` | 新增静态标记 `sNativeBroken`/`sNativeError` 与 `isNativeAvailable()`/`getNativeError()`/`markNativeBroken(method, t)`；`initNativeOnce()`/`initPlayer()`/`setDisplay()`/`setSurface()`/`prepareAsync()`/`start()`/`stop()`/`pause()`/`release()`/`reset()`/`setLooping()`/`isLooping()`/`setSpeed()`/`getSpeed()`/`finalize()` 的 native 调用全部包 `try/catch (LinkageError)`（`UnsatisfiedLinkError` 为其子类），捕获后标记 IJK 不可用、写入 `LogFile` 并安全返回（`prepareAsync` 继续抛出由上层回调错误；`start` 失败回调 `onError`） |
| `ijkplayer/.../IjkVideoView.java` | `setPlayer(PLAYER_IJK)` 时若 `IjkMediaPlayer.isNativeAvailable()` 为 false 或构造抛异常，自动改用系统播放器并记录日志；`stop()`/`pause()`/`release()`/`seekTo()`/`start()`/`getAudioSessionId()` 增加 try/catch 保护，不再因播放器内部异常崩溃 |
| `app/.../player/Players.java` | 新增 `checkPlayer()`：选择 IJK 但 IJK 不可用时自动改为 EXO，首次通过 `Notify` 提示「IJK 播放器不可用，已自动切换为 EXO 播放器」并写 `LogFile`；构造函数与 `setPlayer(int)` 入口均调用，覆盖直播页切换接口/点停止/自动换源等全部路径 |
| `app/.../api/loader/JarLoader.java` | `getSpider` 拆出 `createSpider`：首次失败（含 `init` 抛异常）时 `resetLoader(Util.md5(jar))` 清理该 jar 的旧加载器/方法/已实例化爬虫，再用新 `DexClassLoader` 重试一次；`spider.init` 失败单独记录 `api/class/ext`；最终失败原因附 `hint()`——异常栈类名含 `np.protect` 时提示「该爬虫 jar 经过 np.protect 加固，其内部异常多与 Android 4.4/Dalvik 不兼容有关，建议更换其他首页站点」；`lastError` 携带上述提示 |
| `app/.../api/config/VodConfig.java` | 新增 `setHomeTemp(Site)`：仅内存切换当前首页站点，不写回配置与数据库 |
| `app/.../model/SiteViewModel.java` | `homeContent()` 拆出 `loadHome(site)`；首页站点失败时 `tryFallbackHome(site)` 依次尝试配置中其他站点（最多 4 个，跳过空 api、非 0/1/3/4 类型、jar 未缓存的 type 3），成功且返回列表/分类非空时调用 `setHomeTemp` 临时切换首页并弹「首页站点 X 不可用，已临时切换到 Y」、写日志；全部失败仍抛原异常走原有「加载失败：…」提示 |

### 22.3 说明与限制

1. IJK 不可用多为旧安装残留的旧版 `libplayer.so` 与当前版本不匹配；降级为 EXO 后点播/直播均可继续播放，仅少数仅 IJK 支持的场景不可用；重装应用或清除应用数据可清掉旧原生库残留，一般可恢复 IJK。
2. `isNativeAvailable()` 只在首次调用时尝试加载原生库（结果由 `IjkLibLoader` 缓存），后续判断为常量开销，不会在 UI 线程反复加载。
3. `np.protect` 等加固爬虫 jar 的初始化异常位于第三方字节码内部；0020 只做重试、日志可见与首页临时回退。其常见根因（dex 中 `check-cast` 引用了 Android 4.4 不存在的平台类，类校验失败被加固壳吞成 null 后在反射调用处抛 NPE）已由 0021 在加载前自动做字节补丁修复，详见第二十三节。
4. 首页临时切换不写回配置：下次启动仍按用户原首页站点尝试，仍失败会再次自动回退；若想长期使用回退站点，请在设置中手动更换首页站点。

---

## 二十三、0021：Android 4.4 加固爬虫 dex 兼容自动补丁（2 个文件，新增 1）

### 23.1 问题与根因

配置中的 `csp_Yidong4K` 等站点使用经 `np.protect` + `SignGate` 加固的 `spider.jar`（内含 22,426,620 字节的 `classes.dex`、1204 个类）。真机日志中 `csp_Yidong4K.init` 抛 NPE，栈顶位于加固壳的反射分派方法。对真实 jar 反编译（jadx/baksmali）并在桌面 JVM 复现调用链后确认：

- dex 中 `com.github.catvod.spider.SignGate` 等类存在对高版本平台类的 `check-cast` 引用（仅出现在 `check-cast`，没有任何 invoke/字段/构造/异常引用）：`android.content.pm.SigningInfo`（API 28，3 处）、`java.util.Base64$Decoder`（21 处）与 `java.util.Base64$Encoder`（30 处，API 26）、`java.nio.file.Path`（API 26，2 处）、`java.util.concurrent.ThreadLocalRandom`（API 21，1 处），共 57 处。
- Android 4.4 的 Dalvik 校验类时会解析这些不存在的类型并失败（`VerifyError`/`NoClassDefFoundError`）；加固壳 `SignGate.boot` 的 `Class.forName` 包在 `try/catch (Error/Exception)` 中被吞掉并返回 null，`np.protect` 分派层随后对 null `Method` 调用 `Method.invoke` 抛 `NullPointerException`，导致 `Yidong4K.init` 失败。在桌面 JVM（存在 `SignGate` 类）中同一调用链可正常返回，说明失败点就在 dex 引用了 4.4 不存在的平台类型。
- dex 中另有仅出现在方法签名/注解里的 Java 8 类型（`java.util.function.*`、`javax.annotation.*`、`dalvik.annotation.*`），未触发当前失败，本次不做改写（见 23.3）。

### 23.2 改动

| 文件 | 改动 |
|---|---|
| `app/.../api/loader/DexCompatPatcher.java`（新增） | dex 字节补丁工具：`patch(File jarFile)` 在 `Build.VERSION.SDK_INT >= 21` 直接返回原 jar；API<21 时用 `ZipInputStream/ZipOutputStream` 逐条复制 jar，对 `classes*.dex` 读全量字节调 `patchDex()`：解析 dex 头定位 `java.lang.Object` 与 5 个缺失类型在 `type_ids` 中的索引；按 `map_list` 中 `TYPE_CODE_ITEM`（0x2001）逐个 code_item 扫描指令（按 Dalvik 指令宽度表推进，正确处理 packed-switch/sparse-switch/fill-array-data 伪指令及 try/catch handler 区与对齐），把目标为缺失类型的 `check-cast`（操作码 0x1f，21c 格式）的类型索引改写为 `Object` 索引；有改动时重算 SHA-1（自偏移 32 起）写入 `signature`、重算 Adler32（自偏移 12 起）写入 `checksum`；输出同目录 `<原jar名去.jar>.p21.jar`（先写 `.tmp` 再改名；已存在且不旧于原 jar 时直接复用），无改动/异常时返回原 jar（异常写入 `LogFile`）；日志标签 `DexPatch`，记录 `dex=`/`changed=`/`detail=`（各类型替换处数）与输出文件名 |
| `app/.../api/loader/JarLoader.java` | `load()` 中创建 `DexClassLoader` 前调用 `DexCompatPatcher.patch(file)`，改用返回的 jar 加载，并写 `JarLoader: load dexFile=... patched=...` 日志；其余逻辑不变 |

### 23.3 验证与说明

1. **真实 jar 实测**：对配置包里的 `spider.jar` 运行补丁，命中 57 处（`SigningInfo;=3, Base64$Decoder;=21, Base64$Encoder;=30, Path;=2, ThreadLocalRandom;=1`），输出 dex 与原 dex 等长，SHA-1 由 `072c9d94…` 变为 `e148fee7…`，改写后的 dex 经 dexlib2 重新解析通过（1204 个类），`SignGate` smali 中已无 `SigningInfo`。
2. **Java 版与验证原型一致**：宿主 Java 实现（`DexCompatPatcher.patch`）与验证用 Python 原型对同一 `classes.dex` 的输出逐字节一致（`cmp` 相同），确认指令宽度表、伪指令与 try/handler 跳过逻辑正确；jar 内条目以默认 DEFLATE 写入，原 jar 不受影响。
3. **安全性**：被改写的类型只出现在 `check-cast` 中，相关分支只在 API 21+/26+/28+ 才会执行；改为 `Object` 后该类校验恒通过，4.4 上不进入这些方法，不影响实际业务逻辑。`java.lang.Object` 在所有 dex 的 `type_ids` 中必然存在。
4. **限制**：只处理 `check-cast` 中出现的上述 5 个平台类型；dex 中其他 Java 8 类型（如 `HostUi`/`UiBridge` 方法签名里的 `java.util.function.*`）未改写，若真有站点在 4.4 上执行到这些方法仍可能 `VerifyError`/`NoClassDefFoundError`，后续可按需扩展 `MISSING_TYPES`。首次加载需要解压/重新压缩整个 jar（约 22 MB dex → 约 4.8 MB），耗时约 1 秒到数秒（视设备性能），之后直接复用 `*.p21.jar` 缓存；`*.p21.jar` 与缓存 jar 位于同一目录（`Path.jar()`），清除应用数据/缓存即一并清理。

---

## 二十四、0022：空播放地址防御与可读错误提示（2 个文件，均为修改）

### 24.1 问题

手机端日志（`oktv-debug.log`，Android 17，配置 `TVBoxOSC/tvbox/api.json`）中出现两类与播放地址相关的现象：

1. 多次 `D/SpiderDebug: {"url":"","parse":0,"jx":0,"danmaku":"..."}` 且耗时约 10.1 秒，随后界面弹「播放地址加载失败 / 错误代码：-1」。实测该配置中的「半日 • APP」（`csp_App99`，`ext.host=http://103.217.190.91:19987/app/bn`）通过 `/app/systemInit` 下发的 16 条播放线路中 10 条 `type=1/4` 必须调用 `/app/vodParser` 走远端解析接口；其 `parser_api` 的 9 个解析接口目前全部失效（超时 / 403 / 连接失败 / 空结果，其中 `co_egg` 花絮线路用的「咖啡解析」稳定耗时 10.09 秒后返回 `解析接口请求超时`、`data:"error"`）。`App99.playerContent` 在所有解析接口均未返回 `http` 开头地址时返回空 `url`，宿主 `ErrorEvent.url(0)` 固定显示错误码 `-1`，用户无法分辨是源站解析失效还是自身网络问题。
2. `E/SiteViewModel: task failed … IndexOutOfBoundsException: Index 0 out of bounds for length 0`，栈顶 `com.fongmi.android.tv.bean.Url.replace` → `Result.setUrl` → `SiteViewModel.fetchPlayer`：当解析/爬虫返回空 `url` 时，`Url.values` 为空列表，`replace()` 直接 `get(position)` 抛异常，导致解析流程异常中断而非优雅提示。

### 24.2 改动

| 文件 | 改动 |
|---|---|
| `app/.../bean/Url.java` | `replace(String)` 先判断 `getValues().isEmpty()`，为空则 `add(url)`；否则把位置钳制到 `[0, size-1]` 后再 `setV(url)`，避免空列表/越界崩溃 |
| `app/.../model/SiteViewModel.java` | 新增 `emptyUrlHint(Result)`，在 `fetchPlayer` 的 type 3/4 分支 `Source.get().fetch(result)` 之后调用：当结果 `url` 为空、无 `msg` 且未启用聚合解析时，写入可读提示「该线路未返回播放地址（源站或解析服务不可用），请切换其他线路或站点」并写 `LogFile.d`，由 `Players.start` 的 `ErrorEvent.extract` 显示；原有 `startFlow() → checkFlag()` 自动切换下一条线路逻辑保持不变 |

### 24.3 说明与限制

1. 该补丁只改善宿主侧的空地址防御与提示可读性，**不能修复第三方配置/爬虫失效的远端解析接口**。上例「半日 • APP」的 9 个解析接口均为外部服务，宿主无法代其解析；该源中 `type=0` 的直连线路（如 `lzm3u8`/`xiguam3u8`/`ffm3u8`）仍可正常得到 m3u8，而仅提供 `type=1/4` 线路的影片（如「美顺与长生」「悲惨世界」只有 `co_egg` 花絮线路）在源站解析恢复前无法播放，需在设置中改用其他站点（如「剧圈 • APP」「华谊 • APP」「天堂 • APP」等有直连线路的源）。
2. 若结果本身带 `msg`（爬虫已给出原因）或当前线路走聚合解析（`VodConfig.hasParse()` 且命中解析线路列表 / `jx==1`），不覆盖原提示，避免干扰正常解析流程。

---

## 二十五、0023：推送剧集包优先于配置内 csp_Push 站点（1 个文件，修改）

### 25.1 问题

电视端（BLA-AL00，Android 9 / sdk=28，版本 2.5.8）收到手机推送的剧集后只显示一个视频、点开无法播放。日志关键链路：

```text
D/Action: episodes pack saved /data/user/0/com.fongmi.android.tv/cache/push-episodes.json size=7360
D/JarLoader: spider ok key=push_agent api=csp_Push class=com.github.catvod.spider.Push
D/SiteViewModel: home site=豆瓣 api=csp_Douban ...   # 配置 sites=114 parses=10
D/SpiderDebug: {"list":[{"vod_id":"/data/.../push-episodes.json","vod_name":"在线视频",
  "vod_play_from":"直连$$$嗅探$$$解析",
  "vod_play_url":"/data/.../push-episodes.json$$$/data/.../push-episodes.json$$$/data/.../push-episodes.json"}]}
D/SpiderDebug: {"url":"/data/.../push-episodes.json","parse":0,"jx":0}
D/ParseJob: start web=/data/.../push-episodes.json routes=4 first=name= type=0 url=
E/ParseJob: route failed ... / E/ParseJob: task failed ... java.lang.InterruptedException
D/ParseWeb: sniff video url=https://p6-tt.byteimg.com/obj/tos-cn-i-jcdsk5yqko/...?kj_77flv.js
```

根因是 **key 冲突**：部分配置（本例 `TVBoxOSC/tvbox/api.json`）内置了隐藏站点 `{"key": "push_agent", "name": "手机 • 推送", "type": 3, "api": "csp_Push", "hide": 1}`，与 0017 剧集包使用的 `EpisodePack.KEY = "push_agent"` 相同。`SiteViewModel.detailContent()` / `fetchPlayer()` 原来把 `site.getType() == 3` 判断放在 `site.isEmpty() && "push_agent".equals(key)` 之前，因此 `VodConfig.get().getSite("push_agent")` 返回该真实爬虫站点后，剧集包分支完全不会执行：

1. `detailContent` 走 `csp_Push.detailContent`，它按旧版「单条推送链接」语义处理本地 JSON 文件路径，只返回 **1 个视频**，且三条线路的地址都是 `push-episodes.json` 的文件路径本身（`直连$$$嗅探$$$解析`），包内全部已解析剧集/请求头/parse 标记被忽略。
2. `playerContent` 走 `csp_Push.playerContent`，返回 `{"url":"/data/.../push-episodes.json","parse":0,"jx":0}`，把剧集包文件当成网页交给 `ParseJob` 嗅探；嗅探器从包内容里误取到 `...?kj_77flv.js`（JS 而非视频），其余线路被取消抛 `InterruptedException`，最终所有解析线路失败，播放器无法播放。

### 25.2 改动

| 文件 | 改动 |
|---|---|
| `app/.../model/SiteViewModel.java` | `detailContent()` 在 `site.getType() == 3` 之前先判断 `EpisodePack.KEY.equals(key)`，若 `EpisodePack.load(new File(id))` 返回有效剧集包则直接 `pack.toResult()`（完整保留全部集数、线路名、请求头与 parse 标记）；`fetchPlayer()` 同样优先用 `EpisodePack.current().player(id, flag)` 查包内直链，命中后 `Source.get().fetch` + `emptyUrlHint` 返回，不再把剧集地址交给 `csp_Push` 或嗅探流程。仅当文件不是有效剧集包 / 包内查不到该地址时才回退到原有 `csp_Push` 或旧版推送逻辑，保持向后兼容 |

### 25.3 说明与限制

1. 本补丁只改变电视端对 `push_agent` key 的分发优先级，不改手机端推送协议与包格式；已推送过的 `push-episodes.json` 只要仍在缓存中，升级后重新进入该推送剧集即可直接显示完整选集，无需手机重新推送。
2. 剧集包内的地址仍是手机解析时刻的直链，若资源有时效/防盗链（例如 `cy_xpg` 的签名 m3u8），过期后仍需在手机上重新解析再推送；这是上游资源限制，与 0023 的分发优先级无关。

---

---

## 二十六、0024：手机端日志诊断与扫描/推送并发防护（5 个文件，均为修改）

### 26.1 问题与依据

手机端日志（Android 17 / sdk=37 / `25053RT47C`，版本 2.5.8）暴露出四类宿主侧问题：

1. 首次启动未配置接口时打印 `E/VodConfig: loadConfig failed url=null` 并附带 `String.contains(null)` NPE 堆栈（`Decoder.getJson(null)`）；虽被 `loadConfig` 的 `catch (Throwable)` 兜住，但每次启动都刷整段异常栈。
2. 0022 的空地址日志 `player empty url flag=线路二 (点击换线) key=` 中 `key` 为空：type 3 分支在 `emptyUrlHint()` 之后才 `setKey(key)`，type 4 分支完全没有 `setKey`，不利于定位是哪个站点返回空地址。
3. 局域网扫描重复触发：`D/ScanTask: scan done self=192.168.2.26 targets=507 found=1 cost=18909ms` 连续出现 3 次（约 18.7 秒 × 3），而 UDP 早在 1 秒内就已 `udp found http://192.168.2.27:9978`；原因是 `initView` 与权限回调各启动一次 `startScan()`，且 `ScanTask.run()` 在 UDP 已命中后仍全量扫描 507 个地址，旧扫描也没有取消机制。
4. 批量解析推送期间 `SpiderDebug` 中同一批剧集的 `vodIndex` 序列交错的重复出现，并伴随两次 `PushEpisodes: to=... response=OK`：连续点击「推送到电视」会并发启动多条全量解析循环，各自生成不同签名的直链并重复弹窗推送。

### 26.2 改动

| 文件 | 改动 |
|---|---|
| `app/.../api/config/VodConfig.java` | `loadConfig()` 开头判断 `TextUtils.isEmpty(config.getUrl())`，为空时直接 `App.post(() -> callback.error(""))` 返回，不再调用 `Decoder.getJson(null)` 产生 NPE 堆栈 |
| `app/.../model/SiteViewModel.java` | `fetchPlayer()` 的 type 3 / type 4 分支把 `result.setKey(key)` 提到 `emptyUrlHint(result)` 之前，空地址诊断日志带上站点 key |
| `app/.../utils/ScanTask.java` | 新增静态 `current` 与实例 `cancelled`：新扫描先 `cancel()` 旧扫描，旧扫描不再提交/执行探测与回调；`buildTargets` 增加 `sweepSubnets` 参数，UDP 已发现设备时只复探已知种子地址（跳过 507 地址 /24 全量扫描），UDP 未命中时仍走完整子网扫描；`sweep()` 与 `discoverUdp()` 循环检查 `cancelled` |
| `app/src/mobile/.../dialog/PushEpisodesDialog.java` | 增加 `scanned` / `scanTask` 字段：权限回调与初始化不重复触发扫描，弹窗销毁时 `cancel()` 扫描 |
| `app/src/mobile/.../activity/VideoActivity.java` | `onPushEpisodes()` 增加 `AtomicBoolean pushing` 并发锁，正在解析/推送时忽略重复点击，`finally` 释放锁 |

### 26.3 说明

UDP 快路径不改变路由器屏蔽广播时的兜底能力（UDP 无结果时完整扫描依旧执行）；若需要发现另一子网中的设备，可手动输入电视 IP（0019 已有入口）。

---

## 二十七、0025：移除冗余安装权限，降低安装期「木马/病毒」误报（1 个文件，修改）

### 27.1 问题与依据

国产 ROM/手机安全中心安装本应用时可能提示「发现木马/病毒」。此前归因于自签证书 CN=CI、旧自更新下载 APK、动态加载外部 `spider.jar`（`DexClassLoader`）、以及安装应用/存储等权限组合触发的启发式告警（非实际恶意代码）。核查当前源码发现：**0004 已删除应用自更新（`Updater.java` 与 `my.t4tv.hz.cz`），全项目已无任何 `ACTION_INSTALL_PACKAGE` / `PackageInstaller` 调用，但主清单仍保留 `REQUEST_INSTALL_PACKAGES` 权限**——这是安全引擎判定「具备静默安装/更新能力」的高权重信号，属于典型的冗余高危权限。

### 27.2 改动

| 文件 | 改动 |
|---|---|
| `app/src/main/AndroidManifest.xml` | 删除未使用的 `android.permission.REQUEST_INSTALL_PACKAGES`，并注明 0004 已移除自更新的原因 |
| `.github/workflows/build-both.yml`（非补丁，构建侧） | 未配置 `KEYSTORE_BASE64` 时的兜底自签证书 DN 从 `CN=CI, OU=CI, ...` 改为 `CN=OKTV KitKat Self-Build, OU=Personal Build, ...`，避免占位式 DN 加重自动化打包嫌疑；同时在 FAQ / release notes 中明确正式签名配置方式 |

### 27.3 边界

移除冗余权限能实质降低启发式评分，但**无法保证所有安全引擎都完全不告警**：动态加载 `spider.jar`、`usesCleartextTraffic=true`（大量 HTTP 影视源必需）、`MANAGE_EXTERNAL_STORAGE`（Android 17 读取本地资源包必需）、`RECEIVE_BOOT_COMPLETED`（电视端开机加载直播/EPG）以及「非官方签名 + TVBox/OK影视类应用」仍是常见误报因素。最有效的消警手段是按 `GITHUB-BUILD.md` 第四节配置仓库 Secrets 使用自己的固定正式 keystore 签名，且不要直接覆盖安装官方原版（先卸载）。

---

---

## 二十八、0026：移除内嵌 ELF 代理/嵌套 APK 等安装期木马启发式特征（5 个文件，1 删除 + 4 修改）

### 28.1 问题与依据

0025 仅移除了 `REQUEST_INSTALL_PACKAGES`，用户反馈安装仍提示「木马」。对合并后的 release 产物做静态盘点，发现三项比权限权重更高的报毒特征：

1. **从 assets 释放并执行 ARM ELF 二进制**：`Go.java`（由 `Nano.start()` 在每次 HTTP 服务启动时调用）把 `app/src/armeabi_v7a/assets/go_proxy_video`（8,497,492 字节，Go 编译的 ARM ELF，内含 `SERVER_LISTEN` / `http` / `proxy` 等）复制到缓存目录，再执行 `Shell.exec("killall -9 go_proxy_video")` 与 `Shell.exec("nohup <file>")` 后台常驻。这是安全引擎判定「木马/恶意载荷」的头号行为特征，且本工程的手机→电视推送、局域网发现、Java 侧 `/proxy`（`BaseLoader.proxyLocal`）**完全不依赖**这个 7777 端口代理。
2. **嵌套 APK**：`app/src/armeabi_v7a/assets/x5.tbs.apk` 达 46 MB；0026 前只在 `mobile` release 的 `mergeAssets` 中删除，`leanback` release 仍将其打入 APK，形成「APK 内嵌 APK」特征。X5 为可选 WebView 内核，`Tbs.url()` 仍支持从外部目录（`TV/` 或 `Download/`）加载，可在设置中按需下载。
3. **shell 放权与高危清单项**：`catvod/.../Path.create()` 对每个新建文件执行 `Shell.exec("chmod 777 ...")`；`androidx.profileinstaller` 带入 `exported="true"` + `android:permission="android.permission.DUMP"` 的 `ProfileInstallReceiver`（仅 benchmark 用）；`dlna-core` 带入 `ACCESS_FINE_LOCATION`/`ACCESS_COARSE_LOCATION`（本项目局域网发现与投屏不读取位置）。

### 28.2 改动

| 文件 | 改动 |
|---|---|
| `app/src/main/java/com/fongmi/android/tv/server/Go.java` | 删除（内嵌 ELF 代理启动器） |
| `app/src/main/java/com/fongmi/android/tv/server/Nano.java` | 删除 `/go` 路由、`go()` 方法及 `start()`/`stop()` 中的 `Go.start()`/`Go.stop()`；注释说明 Java 侧 `/proxy` 不依赖该二进制 |
| `app/build.gradle` | `mergeAssets.doLast` 从仅 `mobile` 扩展到**所有 release 变体**，排除 `['x5.tbs.apk', 'go_proxy_video']` |
| `catvod/src/main/java/com/github/catvod/utils/Path.java` | `Path.create()` 去掉 `Shell.exec("chmod 777 " + file)`，改为 `file.setReadable(true, false); file.setWritable(true, false);` |
| `app/src/main/AndroidManifest.xml` | 用 `tools:node="remove"` 移除 `androidx.profileinstaller.ProfileInstallReceiver`、`ACCESS_FINE_LOCATION`、`ACCESS_COARSE_LOCATION` |

### 28.3 验证与边界

- 合并后 manifest：leanback 14 项权限、mobile 13 项权限，均无 `REQUEST_INSTALL_PACKAGES`、定位、`DUMP`；`ProfileInstallReceiver` 计数 0。
- 合并后 release assets：两个 flavor 均已无 `x5.tbs.apk` 与 `go_proxy_video`。
- 功能影响：Java 侧 `/proxy`、UDP/TCP 局域网发现、手机推送剧集包、直播/EPG、播放器与爬虫加载均不受影响；仅移除上游旧的 `127.0.0.1:7777` Go 视频代理（投屏地址转换 `CastVideo` 中兼容旧 URL 的代码仍保留，无副作用）与 leanback 内置的 46 MB X5 内核（改为按需下载）。
- 仍存在的必要风险特征：动态加载 `spider.jar`（`DexClassLoader`）、`usesCleartextTraffic="true"`、`MANAGE_EXTERNAL_STORAGE`、`RECEIVE_BOOT_COMPLETED`、`libmitv.so`、`com.fongmi.android.tv` 官方包名 + 非官方签名。若安全引擎仍按包名/签名黑名单拦截，只能配置自有正式 keystore、改用独立 applicationId，或向安全引擎申诉误报。

---

---

## 二十九、0027：独立 applicationId 避开官方包名黑名单（2 个文件，均为修改）

### 29.1 问题与依据

0025/0026 已从权限、内嵌 ELF、嵌套 APK、shell 放权等静态特征逐项收敛，但用户仍反馈安装时提示「木马」。这类提示在国产 ROM/安全中心里还有一层**包名 + 证书黑名单**：`com.fongmi.android.tv` 是 OK影视/TVBox 官方包名，大量第三方修改版与盗版聚合应用共用此包名和非官方签名，安全引擎会直接按包名或签名信誉拦截，仅清理权限/载荷特征不足以消除。

### 29.2 改动

| 文件 | 改动 |
|---|---|
| `app/build.gradle` | `defaultConfig.applicationId` 由 `com.fongmi.android.tv` 改为 `com.oktv.kitkat`；`namespace` 保持 `com.fongmi.android.tv`，Java 源码包路径零改动 |
| `app/src/main/AndroidManifest.xml` | `com.fongmi.quickjs.Provider` 的 `android:authorities` 由硬编码 `com.fongmi.quickjs.provider` 改为 `${applicationId}.quickjs.provider` |

其余随包名自动跟随、无需改代码：`ActionEvent` 的广播 action 基于 `BuildConfig.APPLICATION_ID`、`FileProvider` 基于 `App.get().getPackageName() + ".provider"`、各 `${applicationId}.xxx` 清单占位符、局域网发现/手机推送剧集协议（UDP 9979 / HTTP 9978，与包名无关）。

### 29.3 验证与迁移说明

- `verify16` 合并后 leanback/mobile manifest 均为 `package="com.oktv.kitkat"`，所有 provider authorities 均变为 `com.oktv.kitkat.*`，无 `com.fongmi.quickjs.provider` 残留；两个 flavor 生成的 `BuildConfig.APPLICATION_ID = "com.oktv.kitkat"`。
- 升级安装时**必须先卸载旧版 `com.fongmi.android.tv`**（包名不同无法覆盖安装）；外部配置目录 `TVBoxOSC/tvbox`、`/sdcard/oktv/oktv-debug.log`、剧集包与已缓存 `spider.jar` 均不受影响；应用内部 Room 数据库（收藏/历史等）位于 `/data/data/<包名>`，不会自动迁移。

---

## 三十、0028：包名缩短为 `com.ok`（1 个文件，修改）

### 30.1 依据

用户安装 0025–0027 的构建后反馈「现在没有提示了」，同时要求把包名改短为 `com.ok`。`com.ok` 为合法的两段 Android `applicationId`（`namespace` 与 Java 包名仍为 `com.fongmi.android.tv` 不变），广播 action、`FileProvider`、QuickJS Provider 等 authority 继续由 `${applicationId}` / `BuildConfig.APPLICATION_ID` 自动跟随。

### 30.2 改动

| 文件 | 改动 |
|---|---|
| `app/build.gradle` | `defaultConfig.applicationId` 由 `com.oktv.kitkat` 改为 `com.ok`（注释合并 0027/0028 说明） |

### 30.3 验证与迁移

- 合并清单：leanback / mobile 均为 `package="com.ok"`，authorities 为 `com.ok.provider`、`com.ok.quickjs.provider`、`com.ok.customactivityoncrashinitprovider`、`com.ok.androidx-startup`（mobile）。
- 与 `com.fongmi.android.tv`、`com.oktv.kitkat` 均不同，升级需先卸载旧版；外部配置目录 `TVBoxOSC/tvbox`、`/sdcard/oktv/oktv-debug.log` 不受影响。
- 本地以 0027 源码打包（含 0028/0029 前）复扫 Jotti：由旧交付包的 2/14（Ikarus `PUA.AndroidOS.Jiagu` + Trend Micro `PUA.AndroidOS.NpRepack.A`）降为 1/14（仅 Ikarus `Jiagu`）。

---

## 三十一、0029：默认本地点播/直播配置与默认 EPG（4 个文件，均为修改）

### 31.1 需求

设置页默认地址：本地点播 `file://tvbox/api.json`，直播使用同一地址（同一份 TVBox 配置同时含 `sites` 与 `lives`），EPG 默认 `https://epg.zsdc.eu.org/t.xml.gz`。

### 31.2 改动

| 文件 | 改动 |
|---|---|
| `app/src/main/java/com/fongmi/android/tv/bean/Config.java` | 新增常量 `DEFAULT_VOD_URL = "file://tvbox/api.json"`、`DEFAULT_LIVE_URL = "file://tvbox/api.json"` 与 `isDefaultLocal(url)`；`Config.vod()`/`Config.live()` 数据库无记录时返回带默认 URL 的内存配置（未写入数据库，设置页直接显示并预填、启动即按该地址尝试加载） |
| `app/src/main/java/com/fongmi/android/tv/Setting.java` | 新增 `DEFAULT_EPG = "https://epg.zsdc.eu.org/t.xml.gz"`；`getEpg()` 在 `live_epg` 从未保存时返回默认地址（用户主动清空保存为 `""` 后保持为空，不再回填默认） |
| `app/src/main/java/com/fongmi/android/tv/api/config/VodConfig.java` | `loadConfig` 失败且 URL 为默认本地地址、文件不存在时静默 `callback.error("")`（不弹「配置获取失败」），不写异常栈 |
| `app/src/main/java/com/fongmi/android/tv/api/config/LiveConfig.java` | 同上，`LiveConfig.loadConfig` 对默认本地地址缺失时静默失败 |

### 31.3 路径解析与验证

- `file://tvbox/api.json` 经 `Path.local()` 解析为 `<外部存储根>/tvbox/api.json`（即 `/sdcard/tvbox/api.json`，与 `TVBoxOSC/tvbox` 目录一致）；用户把 TVBox 配置放到该路径即可在未手动配置的情况下直接加载点播+直播。
- 默认配置文件尚未放置时启动不弹错；设置页「点播地址/直播地址/EPG 地址」分别显示默认值，点击弹窗预填默认地址。
- `verify16` 双端 `compile*JavaWithJavac` BUILD SUCCESSFUL。

---

## 三十二、0030：推送剧集渐进式更新、停播、续播与电视端静默刷新（10 个文件，1 新增 + 9 修改）

### 32.1 需求

1. 推送剧集时手机端先停止当前播放，避免占用解码/带宽或手机与电视互相干扰，让电视端正常播放；
2. 同一部电视剧多次推送时，电视端记住最后播放的集数与进度并接着播放；
3. 推送前先与电视端交互查询播放记录：播放过的剧优先更新「当前集 + 后面一部分（限定数量）」，其余后段和前段在后台继续获取地址并分批推送给电视端更新，直到全部完成，整个过程不影响播放，以加快首屏可播速度。

### 32.2 改动

| 文件 | 改动 |
|---|---|
| `app/src/main/java/com/fongmi/android/tv/bean/EpisodeState.java`（新增） | 推送前电视端状态查询结果 bean：`title/played/episode/position/duration/flag/key`，`objectFrom(json)` 解析失败返回 null |
| `app/src/main/java/com/fongmi/android/tv/db/dao/HistoryDao.java` | 新增 `findLatestPushByName(vodName)`（优先 `key LIKE 'push_agent%'` 的最后一条推送记录）与 `findLatestByName(vodName)`（任意最后一条），供 `episodes_info` 查询 |
| `app/src/main/java/com/fongmi/android/tv/server/process/Action.java` | 新增 `do=episodes_info` 查询（返回 `EpisodeState` JSON）；`do=episodes` 支持 `mode=update` 增量包：校验标题与 `sid` 一致（旧包无 sid 时放行）不符返回 `IGNORED`，保存后发 `ServerEvent.episodesUpdate(path)` 而非重新打开推送页 |
| `app/src/main/java/com/fongmi/android/tv/event/ServerEvent.java` | 新增 `episodesUpdate(text)` 与 `Type.EPISODE_UPDATE` |
| `app/src/main/java/com/fongmi/android/tv/bean/EpisodePack.java` | 新增 `sid` 字段与 `build(..., sid)` 重载；`isValid()` 允许未解析集以空 `url` 占位（至少 1 集有 url、总数 ≤ 500）；`toResult()`/`find()` 跳过空 url 占位集；`save()` 改为先写 `.tmp` 再替换，避免电视端读到半写包 |
| `app/src/leanback/java/com/fongmi/android/tv/ui/activity/VideoActivity.java` | `getHistoryKey()` 对推送剧集追加剧名（区分不同剧共用同一剧集包文件的历史）；`updateHistory` 对同名集保留原进度（直链更新不再清零）；新增 `onServerEvent(EPISODE_UPDATE)` → `onEpisodesUpdated(path)`：仅刷新 Flag/选集适配器并保持当前播放集（按集名匹配），详情页未加载完时暂存 `mPendingEpisodes` 待 `setDetail` 后补刷；当前集不在新包中则忽略 |
| `app/src/mobile/java/com/fongmi/android/tv/ui/activity/VideoActivity.java` | 新增 `stopPlaybackForPush()`（选中电视后保存本机播放进度到历史、`mPlayers.stop()`、刷新播放按钮）；`onPushEpisodes()` 改为委托 `PushEpisodesDialog` 选择设备后启动 `startPushTask`：先 `queryTvState` 查询电视端最后播放集数决定起点，首包解析「当前集 + 后 2 集」立即 `POST /action?do=episodes`，其余后段与前段每 5 集一批后台解析并以 `mode=update` 增量推送整包（带 `sid`），首包成功即关闭对话框并提示后台更新，完成/中断/失败均 Toast 提示；`getHistoryKey()` 同步追加剧名 |
| `app/src/mobile/java/com/fongmi/android/tv/ui/dialog/PushEpisodesDialog.java` | 改为纯设备选择器：`Listener.onDeviceSelected(device, url)` / `onDismiss()`，新增 `status(text)` 供外部更新状态文案；设备扫描/手动 IP/二维码逻辑不变 |
| `app/src/main/res/values/strings.xml`、`values-zh-rCN/strings.xml` | 新增 4 条文案：`push_episodes_background`、`push_episodes_done`、`push_episodes_done_partial`、`push_episodes_interrupted` |

### 32.3 协议与策略

- **查询电视状态**：`GET <tv>/action?do=episodes_info&title=<URLEncoder(UTF-8, trim(title))>`，响应 JSON `{title, played, episode, position, duration, flag, key}`；电视端优先取最近一条手机推送产生的历史（`push_agent%`），没有则取该剧任意最近一条记录。查询失败或未播放过时从第 0 集开始。
- **首包**：`POST <tv>/action?do=episodes`，body 为完整剧集包 JSON（含 `sid`，取自手机推送任务开始时间戳）；整包始终包含全部剧集顺序，未解析集以空 `url` 占位，电视端 `toResult()` 只展示已解析可播的集。
- **增量包**：`POST <tv>/action?do=episodes&mode=update`；电视端校验 `title` 与 `sid` 一致，不符返回 `IGNORED`（防止旧任务覆盖新任务）；单包失败最多重试 1 次（共 2 次尝试）。
- **分批策略（手机端常量）**：`PUSH_FIRST_NEXT = 2`（首包 = 当前集 + 后 2 集）、`PUSH_BATCH_SIZE = 5`（其余每批 5 集）、`PUSH_TIMEOUT = 15000ms`、`PUSH_INFO_TIMEOUT = 5000ms`；顺序为：首包 → 起点之后剩余部分每 5 集一批向后推进 → 起点之前的剧集每 5 集一批向前补齐。
- **解析前不阻塞 UI**：全部解析与 HTTP 推送均在 `App.execute` 后台线程执行，首包成功即关闭手机推送对话框，手机可继续使用。
- **电视端刷新不打断播放**：增量包只发 `ServerEvent.EPISODE_UPDATE`，由播放中的 `VideoActivity` 自行订阅处理：按当前集名在新列表中找到对应集，切换 Flag 并 `toggle(true, target)` 后替换适配器与选中位置，当前播放不重开；详情页尚未加载完成时暂存路径，待 `setDetail` 后再刷新。

### 32.4 续播历史与验证

- 推送历史键由 0017 的固定 `push_agent://push-episodes.json` 改为追加剧名（`key + SYMBOL + id + SYMBOL + name.trim() + SYMBOL + cid`），手机端与电视端同步修改：不同剧共用同一个剧集包文件时历史互不覆盖；同一部剧多次推送时键稳定，可接着上次进度播放。
- 升级前的旧历史键不含剧名，仍可由 `History.find()`（按 `cid + vodName`）及 `findEpisode`（按集名）恢复集名与进度；极端情况下若旧记录的 `vodName` 与当前推送剧名不一致则无法匹配。
- `verify16` 双端 `compile*JavaWithJavac` BUILD SUCCESSFUL（0 error）。

---

## 三十三、0031：手机版接回 pyramid Python 引擎（4 个文件，修改）

**背景**：上游 OK影视 2.5.8 的 `pyramid` 模块源码完整保留在仓库中，但 `settings.gradle` 不再 `include ':pyramid'`、`app/build.gradle` 也不再依赖，导致 `PyLoader` 反射的 `com.undcover.freedom.pyramid.Loader` 找不到，`.py` 站点走 `SpiderNull`。上游并未发布正式说明解释移除原因；从 GitHub 提交历史看，2023-09「Fix build」首次移除、2024-01 重新加回并加 `pythonImplementation`、2024-07 升级 AGP 8.5、2024-09「Fix build」又加回、2.5.8 最终移除，属于 Chaquopy 与 Gradle/AGP 版本升级的构建维护反复，而非功能公告；同期新版影视已把 Python 改为独立可安装的 runtime 模块。

**改动（仅手机端）**：
- `settings.gradle`：重新 `include ':pyramid'`。
- `app/build.gradle`：`mobile` flavor 设 `minSdk 21`（Chaquopy 14 硬性要求），并加 `mobileImplementation project(':pyramid')`；`leanback` 仍为 `minSdk 19` 且不依赖 `:pyramid`，电视包不含任何 Python 运行时。
- `pyramid/build.gradle`：`minSdk 21`；支持 `-PchaquopyBuildPython=<path>` 指定构建机 Python（Chaquopy 14 内置 pip 与 Python 3.13 不兼容，本机/CI 用 3.8）；pip 增加阿里云 extra-index 与超时/重试（仅用于纯 Python 包，Android 原生 wheel 仍来自 `chaquo.com/pypi-7.0`）；`pyquery` 固定 `1.4.3`，避免新版 pyquery 要求 `cssselect>=1.5.0` 而 Chaquopy PyPI 最高只有 `1.2.0` 导致依赖解析失败。
- `app/proguard-rules.pro`：保留 `com.undcover.freedom.pyramid.**` 与 `com.chaquo.python.**`，避免 R8 混淆 `PyLoader` 反射调用的类名与 `spider()` 方法名。

**与推送链路的关系**：手机端 `parseEpisode()` → `fetchPlayer()` → `BaseLoader.getSpider()`（`.py` 走 `PyLoader`）解析出的直链、`header` 与 `parse` 标记，直接由 0030 的分批剧集包机制发到电视端；电视端只播成品直链，不需要 Python 引擎。若源站返回 `proxy://` 本地代理地址或 `parse=1` 二次嗅探链接，仍受既有代理/二次解析边界约束（0032 对推送链路进一步做了直链探测与自动换源）。

---

## 三十四、0032：推送剧集前直链探测与自动换源（4 个文件，修改）

**背景**：0031 后手机端已能运行 `.py` 源，但不少源在 `playerContent` 返回 `proxy://` 或 `http://127.0.0.1:<port>/proxy?...` 本地代理地址（`Source.get().fetch()` 会把 `proxy://` 转成手机 LAN IP 的 `/proxy?`）。这类地址推给电视端后需要手机常驻代播；若用户不希望依赖手机代理，应改用能直接出直链的源。设置里的「代理」是出站网络代理（`ProxyDialog` → `OkHttp.setProxy`，http/socks5），与本地 `proxy://` 无关，无需为此配置。

**改动**：
- `app/src/main/java/com/fongmi/android/tv/model/SiteViewModel.java`：新增 `PushSource` 与 `resolvePushSource()`、`isDirectPushUrl()`/`isDirectResult()`。推送前先解析代表集（优先当前激活/选中集，否则首集），若结果不是可直连的 http(s) 地址（拦截 `proxy://`、`127.0.0.1`/`localhost`/本机 IP 的 `/proxy`，以及空地址与非 http 协议），则按 `VodConfig.getSites()` 配置顺序最多试探 8 个其他源（每源 12 秒预算，跳过当前源/`push_agent`/禁用搜索的源）：`searchContent` 搜同名剧 → 规范化标题匹配 → `detailContent` → 选集数最多的线路 → 抽 1 集 `fetchPlayer` 验证可直连；命中后返回新源的 `key/flag/episodes/pic`，并在结束时恢复原源 `recent`。全部失败返回 `null`。
- `app/src/mobile/java/com/fongmi/android/tv/ui/activity/VideoActivity.java`：`startPushTask()` 改为后台先 `resolvePushSource()`，原 0030 推送逻辑保留为 `startPushTaskResolved()`；探测期间弹窗显示「正在检测可直连源…」，换源成功提示「已换用可直连源：<源名>」，返回 `null` 时直接提示「当前剧集需要本地代理且没有可用直链源，已取消推送」并复位推送锁；`parseEpisodeInto()` 同时拒绝任何非直链地址，保证不会把本机代理地址推送到电视端。
- `app/src/main/res/values/strings.xml` 与 `values-zh-rCN/strings.xml`：新增 `push_episodes_switching`、`push_episodes_switched`、`push_episodes_proxy_fail` 三个文案。

**边界**：换源依赖候选源搜索结果，集数/顺序/画质可能与原源不同；探测只抽 1 集，若命中源个别集仍需代理会在 `parseEpisodeInto` 被跳过并计入失败数；4.4 版电视端仍不含 Python，手机端不代播代理流。

---

## 三十五、0033：电视端完整解析版 `leanbackPy`（1 个文件，修改）

**背景**：4.4 兼容电视版 `leanback` 为保持 `minSdk 19` 无法内置 Chaquopy（要求 `minSdk 21`）；对 Android 5.0+ 电视用户，希望电视端本身具备与手机端一致的 Java jar / JS / Python 解析能力，本机执行 `.py` 源的 `localProxy`，不再依赖手机常驻代播。

**改动（`app/build.gradle`）**：
- 新增 `mode` flavor `leanbackPy`：`minSdk 21`、`applicationId "com.okp"`（独立短包名，沿用 0027/0028 避开官方包名黑名单的策略，可与 `com.ok` 的 4.4 电视版并存安装）。
- `sourceSets.leanbackPy` 复用 `src/leanback/AndroidManifest.xml`、`src/leanback/java`、`src/leanback/res`，电视端 UI 只维护一份。
- `leanbackPyImplementation project(':pyramid')` 与三项 leanback 专属依赖（`androidx.leanback:leanback:1.2.0-alpha04` 排除 `leanback-grid`、`android-file-chooser`、`AndroidAutoSize`）；`leanback` 仍 `minSdk 19` 且不含任何 Python 运行时，4.4 兼容不受影响。
- CI `build-both.yml` 的 `modes` 默认改为 `leanback,leanbackPy,mobile`，按 flavor 校验 badging（leanbackPy `minSdk 21`、`com.okp`），结构校验与 release notes 同步。

---

## 三十六、0034：CI 构建环境修复（仅 `.github/workflows/build-both.yml`）

**现象（build_log_49）**：`build` job 在「设置构建机 Python 3.8」步骤直接失败：

```
##[error]The version '3.8' with architecture 'x64' was not found for Ubuntu 26.04.
```

日志头部显示托管 runner 已是 `Image: ubuntu-26.04`（`ubuntu-latest` 已切到 26.04），而 `actions/setup-python` 的 `versions-manifest.json` 中 Python 3.8 系列（最高 3.8.18）只提供 Linux 20.04 / 22.04 / 24.04 三个平台版本，没有 26.04；后续 `backup` job 因 `build` 未产出 `oktv-upstream-snapshot` artifact 而提示找不到快照（正常降级跳过），并非独立故障。0031 起 Chaquopy 14 要求构建机 Python 必须是与 Android 端一致的 3.8，所以不能改回 3.12/3.13，只能把 runner 钉到还带 3.8 包的镜像。

**修复**：
- `build` job：`runs-on: ubuntu-latest` → `runs-on: ubuntu-24.04`（`backup`/`release` 不需要 Python 3.8，仍用 `ubuntu-latest`）。
- 构建步骤：启动 Gradle 前解析 `PY38="$(command -v python3.8 || command -v python || true)"`，断言存在且 `sys.version_info[:2]==(3,8)`，并把 `-PchaquopyBuildPython="$PY38"` 显式传入 `run_gradle`（不再依赖 Chaquopy 自己从 PATH 猜解释器；缺 3.8 时给出可读报错）。
- 顺带补齐 `push` 触发的默认构建形态：`MODE_INPUT` 兜底从 `leanback,mobile` 改为 `leanback,leanbackPy,mobile`（与 `workflow_dispatch` 的 `modes` 默认值一致，否则 push 自动发布漏掉 0033 的电视完整解析版）。

**未改动**：所有补丁（0001–0033）、各端源码与 `pyramid/build.gradle` 的 `chaquopyBuildPython` 读取逻辑（0031 已支持 `-PchaquopyBuildPython`）均不变；本次只改工作流。

---

## 三十七、0035：本地 jar 直接加载与容错（3 个文件，修改）

**背景（4.4 现网日志）**：用户配置的点播 `spider` 为相对路径 `./jar/spider.jar`，经 `Decoder.fix` 改写为 `http://<本机IP>:9978/file/jar/spider.jar` 后仍走“本机 HTTP 自下载”，而缓存配置里旧的本机 IP 已失效，导致 jar 下载失败、加固站点全部无法加载；同时 `VodConfig.parseConfig` 里全局 spider 预载异常会让整份配置解析失败。

**改动**：
- `JarLoader`（`app/src/main/java/com/fongmi/android/tv/api/loader/JarLoader.java`）：
  - 新增 `localFile()`：`./jar/...`（被改写成 `http://<IP>:9978/file/...` 的本机地址）、`file://`、`/sdcard/...` 直接映射为 `/sdcard` 下的真实文件交给 `DexClassLoader`，不再走本机 HTTP 自下载；
  - 远程 jar 下载失败时回退到已校验的缓存 jar（日志 `reuse cached jar`），并把接口 `message` 摘要进日志；`parseJar` 消除未匹配协议时的自递归；
- `VodConfig.parseConfig`：全局 spider 预载用 try/catch 包裹，失败只记录（`spider preload failed, continue`），配置继续解析、站点照常列出；
- `DexCompatPatcher`：0021 的 dex 补丁副本改写到应用内部 `Path.jar()`（`cache/jar/dex-<md5>.p21.jar`），本地 jar 同样可补丁且不污染用户目录。

**实测（用户 `oktv-debug-2.log` / `oktv-debug-3.log`）**：0035 生效——`local jar key=... file=/storage/emulated/0/tvbox/jar/spider.jar size=4780302`，`load dexFile=dex-5df796fa1f79dee4f8aa38879038c1f4.p21.jar patched=true`；`parseConfig ok home=cy_douban_search sites=93`。剩余失败点见下一节 0036。

---

## 三十八、0036：Android 4.4 加固 jar `SignGate` 兼容（2 个文件，新增 1 + 修改 1）

**现象（`oktv-debug-3.log`）**：`JarDiag` 捕获堆栈：

```
java.lang.ClassNotFoundException: com.github.catvod.spider.SignGate
  Caused by: java.lang.NoClassDefFoundError
    Caused by: java.lang.VerifyError: com/github/catvod/spider/SignGate   (DexFile.defineClassNative)
E/JarDiag: SignGate load(noInit) failed
E/JarDiag: np lookup SignGate.boot -> null
```

加固爬虫 jar（`np.protect`）里 `com.github.catvod.spider.SignGate` 在 Android 4.4 的 Dalvik 校验器上被直接拒绝（`VerifyError`），`DexClassLoader` 在 `defineClassNative` 阶段就失败。`np.protect` 的 256 个保护类通过 `Class.forName`/`getDeclaredMethod` 反射分发，其中 46 个 key 指向 `SignGate` 成员：57 个加固站点的 `init` 通过 key `29948` 调 `SignGate.boot(Context)`，286 个 `$raw` 方法通过 key `88391` 调 `SignGate.blocked()`；反射查找返回 null 后在 `Method.invoke` 处抛 NPE，57 个加固站点 `init` 全部失败。静态核对（`sg_refcheck.py`，按 `android-19/android.jar` 解析引用）显示 jar 内 `SignGate` 对 API 19 与 dex 内成员的引用都能解析，问题在于 Dalvik 更严格的校验。

**改动**：
- 新增 `catvod/src/main/java/com/github/catvod/spider/SignGate.java`：在应用自身类加载器（`catvod` 模块，`minSdk 19`）提供**同名同包**的替代类，public API 与原类一致（`boot`/`blocked`/`allow`/`verify`/`apply`/`certSha256`/`cacheFile`/`bootedInProcess`/`markBootedInProcess`/`fetchRemote`/`get`/`hex`/`kick`/`loadCache`/`norm`/`pkgOf`/`refreshAsync`/`same`/`saveCache`/`toast`/`toastLater`/`toastUpdate`/`unwrap` 及静态字段）。行为为“放行”：`blocked()` 返回 `false`，`allow()/verify()` 返回 `true`，不联网拉公告/更新、不弹 Toast；`certSha256` 真实用 `PackageManager.GET_SIGNATURES` + SHA-256 计算。
- `app/proguard-rules.pro`：`-keep class com.github.catvod.spider.SignGate { *; }`，保证 R8 不重命名/裁剪。
- **为什么生效**：`JarLoader` 用 `new DexClassLoader(..., App.get().getClassLoader())` 加载 jar，`DexClassLoader` 继承 `ClassLoader.loadClass`，加载任何类时**先委托父加载器**（应用 `PathClassLoader`）；父加载器命中 `catvod` 里的替代类后就不再加载加固 dex 中的原 `SignGate`，加固 dex 里对 `SignGate` 的引用和 `np.protect` 的反射查找都解析到这份实现，从而绕过 `VerifyError`。

**未改动**：0021 的 `DexCompatPatcher`（对 `check-cast` 指向的 5 个缺失平台类做改写）保留；加固 jar 内其它类正常加载。替代类对三端 flavor 与所有 Android 版本一致生效。

---

## 三十九、验证记录（本机实测，2026-12-23 / 24 / 25 / 26）

构建环境：JDK 17（Temurin 17.0.21.1+2）、Gradle 8.8、Android SDK Platform 35 / Build-Tools 35.0.0、AGP 8.5.0。

| 验证项 | 结果 |
|---|---|
| 补丁 0001–0004 对上游 commit `2362d684` 依次 `git apply --check` 并逐字节比对（LF） | 全部通过，0 fuzz / 0 reject，与工作树一致 |
| `:app:assembleLeanbackJavaArmeabi_v7aDebug` | BUILD SUCCESSFUL（初版编译 209 tasks） |
| `:app:assembleMobileJavaArmeabi_v7aDebug` | BUILD SUCCESSFUL（材质手机版编译通过） |
| `:app:assembleLeanbackJavaArmeabi_v7aRelease`（带签名） | BUILD SUCCESSFUL；APK 约 79 MB，`minSdkVersion:'19'`，`versionName='2.5.8'` |
| `apksigner verify` | v1 + v2 签名验证通过 |
| `:app:assembleMobileJavaArmeabi_v7aRelease`（带签名） | BUILD SUCCESSFUL |
| `:app:assembleLeanbackJavaArm64_v8aDebug` | BUILD SUCCESSFUL（arm64 资源/原生库合并通过） |
| Debug APK 结构 | `classes.dex` + `classes2..5.dex`（multidex 生效），`extractNativeLibs=true`，含 `libquickjs-android-wrapper.so` / `libmedia3ext.so` / `libcronet...so` |
| Release APK 结构 | R8 压缩后单个 `classes.dex`（方法数低于 65536），`minSdkVersion:'19'` |
| Lint (`NewApi` / `InlinedApi`) | 改造前 8 处、改造后 app 模块 0 处（`lint` 剩余错误仅上游自带的 `Notify` MissingPermission，与 4.4 兼容无关） |
| vector 颜色引用扫描 | 改造后 `app/src` 下无 `fillColor="@` / `strokeColor="@` / `android:tint="@` |
| 0004 后重新编译 `:app:assembleLeanbackJavaArmeabi_v7aDebug` / `:app:assembleMobileJavaArmeabi_v7aDebug` | BUILD SUCCESSFUL（通过） |
| 0004 后重新构建 `:app:assembleLeanbackJavaArmeabi_v7aRelease` / `:app:assembleMobileJavaArmeabi_v7aRelease` | BUILD SUCCESSFUL；`apksigner verify` v1+v2 通过 |
| 新 release APK 检查 | 已无 `Lcom/fongmi/android/tv/Updater;` 类与 `my.t4tv.hz.cz` 字符串；Manifest 含 `MANAGE_EXTERNAL_STORAGE`；`minSdkVersion:'19'`、`versionName:'2.5.8'` |
| GitHub Actions 首次实跑（`build_log_20`，2026-12-22） | 上游 `git fetch` 检出成功、4 个补丁 `git apply` 成功、结构校验通过、JDK/SDK/`local.properties`（Secrets 签名）均正常；在第一个变体 `:app:assembleLeanbackJavaArmeabi_v7aRelease` 处报 `ci-gradle.sh: line 10: ./gradlew: Permission denied`（退出码 126）——上游 `gradlew` 的 git 权限位是 `100644`，checkout 后无执行位 |
| 0005 补丁对 0001→0004 状态 `git apply --check` 并比对 171 个 leanback 资源 XML（LF） | 通过，0 reject，与工作树一致 |
| 0005 后布局检查 | `app/src/leanback/res` 中 `android:focusableInTouchMode="true"` 仅剩 1 处（`activity_search.xml` 的 `CustomSearchView` 输入框）；全部 leanback XML 解析通过 |
| 0005 后重新构建 `:app:assembleLeanbackJavaArmeabi_v7aRelease`（带签名） | BUILD SUCCESSFUL（1m52s）；`apksigner verify` v1+v2 通过；APK 82,240,620 B，sha256 `e4eab655f6bd3644e0be018545659595698d3d03fe15393bf8bc9b2d41dad318` |
| 0006 补丁对 0001→0005 状态 `git apply --check` 并比对 22 个文件（LF） | 通过，0 reject，与工作树一致 |
| 0006 后重新构建 `:app:assembleLeanbackJavaArmeabi_v7aRelease`（带签名） | BUILD SUCCESSFUL（5m6s）；`apksigner verify` v1+v2 通过；APK 82,240,950 B，sha256 `ce0be639184d04bb4a0c2458576b09720b922235157aea72555fcd57761e093b` |
| 0007 补丁对 0001→0006 状态 `git apply --check` 并比对 `app/build.gradle`（LF） | 通过，0 reject，与工作树一致 |
| 0007 后重新构建 `:app:assembleLeanbackUniversalArmeabi_v7aRelease` / `:app:assembleMobileUniversalArmeabi_v7aRelease`（带签名，一次 Gradle 调用共 9m25s） | 两个任务均 BUILD SUCCESSFUL；`apksigner verify` v1+v2 通过；`aapt2` 显示 `minSdkVersion:'19'`、`versionName='2.5.8'` |
| 新 universal APK | `leanback-universal-armeabi_v7a.apk` 82,240,973 B，sha256 `7d4492b040c9de13ac19bab0b2710b59552a4da3ceac6048cb17d5d8ef733864`；`mobile-universal-armeabi_v7a.apk` 35,425,005 B，sha256 `01dc4d8fef6cc03368eeacaf07be54ec43cdd318c9ba98d964fefdc55c97f2a0` |
| 0008 补丁对 0001→0007 状态 `git apply --check` 并比对 10 个文件（LF） | 通过，0 reject，与工作树一致 |
| 0008 后 JVM 验证 SimpleXML（`Tv` 新模型）与时间格式解析 | `Tv` 的 `<tv date>`、多 `display-name`、`<icon src>`、多语言 `title` 解析正确；时间解析 11 组用例（`yyyyMMddHHmmss`/缺秒/缺日/缺月/缺年、` +0800`/` -0500`/` UTC`/` +0000`/`Z`、非法输入）全部通过，非法输入返回 null |
| 0008 后 Java 编译 `:app:compileLeanbackUniversalArmeabi_v7aReleaseJavaWithJavac` / `:app:compileMobileUniversalArmeabi_v7aReleaseJavaWithJavac` | 两个任务 BUILD SUCCESSFUL（1m13s） |
| 0008 后重新构建 `:app:assembleLeanbackUniversalArmeabi_v7aRelease` / `:app:assembleMobileUniversalArmeabi_v7aRelease`（带签名，一次 Gradle 调用共 7m24s） | 两个任务均 BUILD SUCCESSFUL；`apksigner verify` v1+v2 通过；`aapt2` 显示 `minSdkVersion:'19'`、`versionName='2.5.8'` |
| 0008 后 universal APK | `leanback-universal-armeabi_v7a.apk` 82,247,153 B，sha256 `c7c6ed7ceb04f18431016344fc0cf6ea12345a42a6996f5617e7f9a44b59f43d`；`mobile-universal-armeabi_v7a.apk` 35,428,344 B，sha256 `0d6e90eb836710adcfc8fe58af7e5fcb5ba687c4b69c2eefb5d8c52c70a47357` |
| 0009 补丁对 0001→0008 状态（`verify5` 干净树）`git apply --check` / `git apply` | 通过，0 fuzz / 0 reject；52 个文件（新增 32、修改 20） |
| 0009 应用后 `app/src` 全量比对（872 个文件，归一 CRLF） | 与 `_ok/work` 逐字节一致，0 差异 |
| 0009 后电视版 `focusableInTouchMode="true"` 计数 | 仍为 1（仅 `activity_search.xml`）；新布局均使用 `focusable="true"` |
| 0009 后 Java 编译 `:app:compileLeanbackUniversalArmeabi_v7aReleaseJavaWithJavac` / `:app:compileMobileUniversalArmeabi_v7aReleaseJavaWithJavac` | 两个任务 BUILD SUCCESSFUL；修正 `SubtitleQuery` 访问器名与 `SubtitleServiceSource` 分页判断后增量编译 16s 通过 |
| 0009 后重新构建 `:app:assembleLeanbackUniversalArmeabi_v7aRelease` / `:app:assembleMobileUniversalArmeabi_v7aRelease`（带签名） | 两个任务均 BUILD SUCCESSFUL（4m49s）；`apksigner verify` v1+v2 通过；`aapt2` 显示 `minSdkVersion:'19'`、`targetSdkVersion:'28'`、`versionName='2.5.8'`、`versionCode='258'` |
| 0009 后 universal APK | 修正图标字面量颜色后重打（见下方 CI 修复行）；修正前为 `leanback` 82,295,425 B / `mobile` 35,476,634 B |
| 0009 静态检查 | 未新增依赖（无 `build.gradle` 改动）；未改 Room 实体/列；新增类未使用 `record` / `switch` 表达式 / `List.of` / `Map.of` / `stream` / `String.isBlank` / lambda（沿用本版 Java 7 匿名类写法）；`SubtitleApi` 回调全部经 `App.post` 回主线程 |
| 0010 补丁对 0001→0009 状态（`verify6` 干净树）`git apply --check` / `git apply` | 通过，0 fuzz / 0 reject；16 个文件（新增 5、修改 11） |
| 0010 应用后 `app/src` 全量比对（877 个文件，归一 CRLF） | 与 `_ok/work` 逐字节一致，0 差异 |
| 0010 后电视版 `focusableInTouchMode="true"` 计数 | 仍为 1（仅 `activity_search.xml`）；新布局均使用 `focusable="true"` |
| 0010 后 Java 编译 `:app:compileLeanbackUniversalArmeabi_v7aReleaseJavaWithJavac` / `:app:compileMobileUniversalArmeabi_v7aReleaseJavaWithJavac` | 两个任务 BUILD SUCCESSFUL（1m41s） |
| 0010 后重新构建 `:app:assembleLeanbackUniversalArmeabi_v7aRelease` / `:app:assembleMobileUniversalArmeabi_v7aRelease`（带签名） | 两个任务均 BUILD SUCCESSFUL（7m10s）；`apksigner verify` v1+v2 通过；`aapt2` 显示 `minSdkVersion:'19'`、`targetSdkVersion:'28'`、`versionName:'2.5.8'`、`versionCode='258'` |
| 0010 后 universal APK | `leanback-universal-armeabi_v7a.apk` 82,301,860 B，sha256 `55b38918c1dbe3f5de0087266a525c8830733ca0d3e32bc0de5761de314a4f94`；`mobile-universal-armeabi_v7a.apk` 35,481,903 B，sha256 `960e915d758254ba8f97ae9cb5af4423c5d0a16d71a90934eeb3fe4aca7f8add` |
| CI 修复（build_log_29）：0009 的 `ic_action_offset.xml` 颜色引用 | CI 结构校验拦截：`app/src/leanback/res/drawable/ic_action_offset.xml` 含 `android:tint="@color/white"`、`fillColor="@android:color/white"`，`mobile` 版含 `fillColor="@android:color/white"`（API 19 vector 显示黑块风险）。已改为字面量 `#FFFFFF` / `#FFFFFFFF`（`mobile` 的 `?attr/colorControlNormal` tint 保留），修正并入 0009 补丁并重生成 0009/0010；`verify7` 干净树重放 0009+0010 后 `app/src` 877 文件与 `_ok/work` 逐字节一致，vector 颜色检查 0 命中，`focusableInTouchMode="true"` 仍仅 1 处；APK 已重打（上述 0010 行） |
| 0010 静态检查 | 未新增依赖（无 `build.gradle` 改动）；未改 Room 实体/列；新增类未使用 `record` / `switch` 表达式 / `List.of` / `Map.of` / `stream` / `String.isBlank`（沿用本版 Java 7 写法）；`Setting.getEpg()` key 为 `live_epg`，回退逻辑集中在 `Live.getEpgFallback()` |
| 0011 补丁对 0001→0010 状态（`verify8` 干净上游 + 全部 11 补丁）`git apply` | 通过，0 reject；11 个补丁按序全部干净应用；0011 共 14 个文件（新增 4、修改 10） |
| 0011 应用后 `app/src` 全量比对（881 个文件，归一 CRLF） | 与 `_ok/work` 逐字节一致，0 差异 |
| 0011 后静态检查 | vector 颜色引用检查 0 命中；电视版 `focusableInTouchMode="true"` 计数仍为 1（仅 `activity_search.xml`）；无 `.rej` |
| 0011 后 Java 编译 `:app:compileLeanbackUniversalArmeabi_v7aReleaseJavaWithJavac` / `:app:compileMobileUniversalArmeabi_v7aReleaseJavaWithJavac` | 两个任务 BUILD SUCCESSFUL（1m23s） |
| 0011 后重新构建 `:app:assembleLeanbackUniversalArmeabi_v7aRelease` / `:app:assembleMobileUniversalArmeabi_v7aRelease`（带签名） | 两个任务均 BUILD SUCCESSFUL（6m35s）；`apksigner verify` v1+v2 通过；`aapt2` 显示 `minSdkVersion:'19'`、`targetSdkVersion:'28'`、`versionName:'2.5.8'`、`versionCode='258'` |
| 0011 后 universal APK | `leanback-universal-armeabi_v7a.apk` 82,303,330 B，sha256 `c55ac0f1d01c6679c64bb5103bc41df78b4de00bb6140184b77c6b36d6d7a479`；`mobile-universal-armeabi_v7a.apk` 35,483,188 B，sha256 `a0295ed2df1770ccb003b95ae5ba51fa33f968408d57aeef466a76c13bccb6b9` |
| 0011 静态检查 | 未新增依赖（无 `build.gradle` 改动）；未改 Room 实体/列；`Setting` 历史使用 `Prefers` 换行字符串（key `live_epg_history`）；`EpgParser` 读取循环响应线程中断并取消 OkHttp 请求；新增代码仅沿用既有 lambda 写法（与 `ConfigAdapter` 一致，D8 已脱糖） |
| 0012 补丁对 0001→0011 状态（`verify9` 干净上游 + 全部 12 补丁）`git apply` | 通过，0 reject；12 个补丁按序全部干净应用；0012 共 9 个文件（均为修改） |
| 0012 应用后 `app/src` 全量比对（881 个文件，归一 CRLF） | 与 `_ok/work` 逐字节一致，0 差异 |
| 0012 后静态检查 | vector 颜色引用检查 0 命中；电视版 `focusableInTouchMode="true"` 计数仍为 1（仅 `activity_search.xml`）；无 `.rej` |
| 0012 后 Java 编译 `:app:compileLeanbackUniversalArmeabi_v7aReleaseJavaWithJavac` / `:app:compileMobileUniversalArmeabi_v7aReleaseJavaWithJavac` | 两个任务 BUILD SUCCESSFUL（1m04s） |
| 0012 后重新构建 `:app:assembleLeanbackUniversalArmeabi_v7aRelease` / `:app:assembleMobileUniversalArmeabi_v7aRelease`（带签名） | 两个任务均 BUILD SUCCESSFUL（7m10s）；`apksigner verify` v1+v2 通过；`aapt2` 显示 `minSdkVersion:'19'`、`targetSdkVersion:'28'`、`versionName:'2.5.8'`、`versionCode='258'` |
| 0012 后 universal APK | `leanback-universal-armeabi_v7a.apk` 82,304,542 B，sha256 `a07073357857799bbf146915ff1182adfe5ce14c9c7a35bb9b92fe6b9c566f13`；`mobile-universal-armeabi_v7a.apk` 35,483,921 B，sha256 `908e4ba4002991dc622c9c0331871ddce8175915c6687400de4adfcdd3383e00` |
| 0012 静态检查 | 未新增依赖（无 `build.gradle` 改动）；未改 Room 实体/列、未改任何布局/字符串资源；`CastEvent` 新字段有默认构造兼容旧调用；`checkAdRewind` 仅在双端 `VideoActivity.onTimeChanged()` 调用；新增代码均为 Java 7 匿名类/普通方法，无 `record`/switch 表达式/`List.of`/`stream` |
| 0013 补丁对 0001→0012 状态（`verify10` 干净上游 + 全部 13 补丁）`git apply` | 通过，0 reject；13 个补丁按序全部干净应用；0013 共 4 个文件（新增 1、修改 3） |
| 0013 应用后 `app/src` 全量比对（882 个文件，归一 CRLF） | 与 `_ok/work` 逐字节一致，0 差异 |
| 0013 后静态检查 | vector 颜色引用检查 0 命中；电视版 `focusableInTouchMode="true"` 计数仍为 1（仅 `activity_search.xml`）；无 `.rej` |
| 0013 后 Java 编译 `:app:compileLeanbackUniversalArmeabi_v7aReleaseJavaWithJavac` / `:app:compileMobileUniversalArmeabi_v7aReleaseJavaWithJavac` | 两个任务 BUILD SUCCESSFUL（1m05s） |
| 0013 后重新构建 `:app:assembleLeanbackUniversalArmeabi_v7aRelease` / `:app:assembleMobileUniversalArmeabi_v7aRelease`（带签名） | 两个任务均 BUILD SUCCESSFUL（6m39s）；`apksigner verify` v1+v2 通过；`aapt2` 显示 `minSdkVersion:'19'`、`targetSdkVersion:'28'`、`versionName:'2.5.8'`、`versionCode='258'` |
| 0013 后 universal APK | `leanback-universal-armeabi_v7a.apk` 82,305,910 B，sha256 `c12a34c79cf3c0c27519076a81e9422d0ec1aac816a84fdc4142a266217dfcda`；`mobile-universal-armeabi_v7a.apk` 35,484,634 B，sha256 `2ae43e3e50f5291822534071b017671857b647a51ae40c8a5a982e09fbaee8af` |
| 0013 静态检查 | 未新增依赖（无 `build.gradle` 改动）；新增接收器在 `app/src/main`（双端共用），清单仅新增 1 个 `exported="false"` 接收器；`Players` 在 SDK≥21 的构造路径未改（字节码确认 `SDK_INT<21` 走四参 `MediaSessionCompat(Context,String,ComponentName,PendingIntent)`）；`Tbs` 回调均经 `App.post`；未改 Room 实体/列、布局与字符串资源 |
| 0014 补丁对 0001→0013 状态（`verify11` 干净上游 + 全部 14 补丁）`git apply` | 通过，0 reject；14 个补丁按序全部干净应用；0014 共 7 个文件（新增 1、修改 6，含 `catvod` 模块 4 个） |
| 0014 应用后 `app/src` + `catvod/src` 全量比对（882 + 25 个文件，归一 CRLF） | 与 `_ok/work` 逐字节一致，0 差异 |
| 0014 后静态检查 | vector 颜色引用检查 0 命中；电视版 `focusableInTouchMode="true"` 计数仍为 1；无 `.rej` |
| 0014 后 Java 编译 `:app:compileLeanbackUniversalArmeabi_v7aReleaseJavaWithJavac` / `:app:compileMobileUniversalArmeabi_v7aReleaseJavaWithJavac` | 两个任务 BUILD SUCCESSFUL（1m11s） |
| 0014 后重新构建 `:app:assembleLeanbackUniversalArmeabi_v7aRelease` / `:app:assembleMobileUniversalArmeabi_v7aRelease`（带签名） | 两个任务均 BUILD SUCCESSFUL（7m23s）；`apksigner verify` v1+v2 通过；`aapt2` 显示 `minSdkVersion:'19'`、`versionName:'2.5.8'`、`versionCode='258'`；mapping 中保留 `com.github.catvod.utils.LogFile`（未被 R8 移除） |
| 0014 后 universal APK | `leanback-universal-armeabi_v7a.apk` 82,307,929 B，sha256 `d43c6732ea364551d36a5268463bbd3d6e566d5f97fe3c0ede0c75dfbe3358f4`；`mobile-universal-armeabi_v7a.apk` 35,485,526 B，sha256 `d0cee3e866f1d56629103b51cea2a977e2aed2e3a25c618655af87f5e6268ea3` |
| 0014 静态检查 | 未新增依赖（无 `build.gradle` 改动）；未改 Room 实体/列、布局、清单与字符串资源；新增代码均为 Java 7 兼容写法（匿名类/普通方法）；日志写入失败全部 `catch (Throwable)` 静默忽略，不抛出到主流程 |
| 0015 补丁对上游干净树（`verify12`：`_ok/clean` + 全部 15 个补丁）`git apply` | 通过，0 reject；15 个补丁按序全部干净应用；0015 共 2 个文件（均为修改）；`verify12` 中 `.rej`/`.orig` 0 个 |
| 0015 应用后 `app/src` + `catvod/src` 全量比对（882 + 25 = 907 个文件，归一 CRLF） | 与 `_ok/work` 逐字节一致，0 差异 |
| 0015 后 Java 编译 `:app:compileLeanbackUniversalArmeabi_v7aReleaseJavaWithJavac` / `:app:compileMobileUniversalArmeabi_v7aReleaseJavaWithJavac`（`verify12`） | 两个任务 BUILD SUCCESSFUL（2m13s，0 error） |
| 0015 后重新构建 `:app:assembleLeanbackUniversalArmeabi_v7aRelease` / `:app:assembleMobileUniversalArmeabi_v7aRelease`（带签名） | 两个任务 BUILD SUCCESSFUL（7m42s）；`apksigner verify` v1+v2 通过；`aapt2` 显示 `minSdkVersion:'19'`、`targetSdkVersion:'28'`、`versionName:'2.5.8'`、`versionCode='258'`；mapping 中保留 `JarLoader.lastError()` 方法名（未被 R8 移除） |
| 0015 后 universal APK | `leanback-universal-armeabi_v7a.apk` 82,309,161 B，sha256 `8f8c6adc7c0306f4fbfe4c15ba8e2b6c6308905cfc152f5525c2985ba45cd666`；`mobile-universal-armeabi_v7a.apk` 35,486,431 B，sha256 `3c675f90b811fe89b076ee3fbad34721aeae60557d41ad247fa1d5a0ecbe5973` |
| 0015 静态检查 | 未新增依赖、未改布局/清单/字符串/Room 实体；新增代码均为 Java 7 兼容写法；`OkHttp.client(int)` 为宿主既有公有静态方法；`RuntimeException(String, Throwable)`、`String.isEmpty` 等 API 19 均可用 |
| 0015 前的配置包分析 | 远程 jar 15,717 条引用比对 API 19 `android.jar` 索引：缺失方法 0、缺失字段 0、缺失类 11 个全部由宿主提供；`java.util.function`/`stream`/`time`/`nio.file`/`Base64`/`invoke` 均 0 引用 |
| 0016 补丁对上游干净树（`verify13`：`_ok/clean` + 全部 16 个补丁）`git apply` | 通过，0 reject；16 个补丁按序全部干净应用；0016 共 3 个文件（均为修改）；`.rej`/`.orig` 0 个 |
| 0016 应用后 `app/src` + `catvod/src` 全量比对（907 个文件，归一 CRLF） | 与 `_ok/work` 逐字节一致，0 差异 |
| 0016 后双端 Java 编译（`:app:compileLeanbackUniversalArmeabi_v7aReleaseJavaWithJavac` / `:app:compileMobileUniversalArmeabi_v7aReleaseJavaWithJavac`，`verify13`） | 两个任务 BUILD SUCCESSFUL（2m52s，0 error）；按用户要求本次不本地打包 APK，由 GitHub Actions 完成最终构建 |
| GitHub Actions #36 构建错误修复 | 16 个补丁全部应用成功，但结构校验 `0013 清单缺少媒体键接收器` 失败：清单实际写法为相对类名 `android:name=".receiver.MediaButtonReceiver"`，原校验误用全限定名；已改为精确匹配相对类名，并逐条复核工作流全部结构校验条件（64 条，含上游动态 `$m` 展开）全部通过 |
| 0017 补丁对上游干净树（`verify14`：`_ok/clean` + 全部 17 个补丁）`git apply` | 通过，0 reject；17 个补丁按序全部干净应用；0017 共 12 个文件（新增 2）；`.rej`/`.orig` 0 个 |
| 0017 应用后 `app/src` + `catvod/src` 全量比对（909 个文件，归一 CRLF） | 与 `_ok/work` 逐字节一致，0 差异 |
| 0017 后双端 Java/资源编译（`verify14`） | 两个任务 BUILD SUCCESSFUL（1m48s，0 error）；按用户要求不本地打包 APK，由 GitHub Actions 完成最终构建 |
| 0018 补丁对上游干净树（`verify15`：`_ok/clean` + 全部 18 个补丁）`git apply` | 通过，0 reject；18 个补丁按序全部干净应用；0018 共 21 个文件（新增 9、修改 12）；`.rej`/`.orig` 0 个 |
| 0018 应用后 `app/src` 全量比对（归一 CRLF） | 与 `_ok/patchgen8`/`_ok/work` 0 差异 |
| 0018 后双端 Java 编译（`verify15`：`:app:compileMobileUniversalArmeabi_v7aReleaseJavaWithJavac` + `:app:compileLeanbackUniversalArmeabi_v7aReleaseJavaWithJavac`） | 两个任务 BUILD SUCCESSFUL（1m48s，0 error）；patchgen8 二次增量编译 10s 成功；不本地打包 APK，由 GitHub Actions 完成最终构建 |
| 0019 补丁对上游干净树（`verify16`：`_ok/clean` + 全部 19 个补丁）`git apply` | 通过，0 reject；19 个补丁按序全部干净应用；0019 共 9 个文件（新增 3、修改 6）；`.rej`/`.orig` 0 个；与 `_ok/patchgen8`/`_ok/work` 的 `app/src` 0 差异 |
| 0019 后双端 Java 编译（`verify16`） | 两个任务 BUILD SUCCESSFUL（1m57s，0 error）；不本地打包 APK，由 GitHub Actions 完成最终构建 |
| 0020 补丁对上游干净树（`verify16`：`_ok/clean` + 全部 20 个补丁）`git apply` | 通过，0 reject；20 个补丁按序全部干净应用；0020 共 7 个文件（均为修改）；`.rej`/`.orig` 0 个；与 `_ok/patchgen8`/`_ok/work` 0 差异 |
| 0020 后双端 Java 编译（`verify16`） | 两个任务 BUILD SUCCESSFUL（17s，0 error）；不本地打包 APK，由 GitHub Actions 完成最终构建 |
| 0021 补丁对上游干净树（`verify16`：`_ok/clean` + 全部 20 个补丁）`git apply` | 通过，0 reject；21 个补丁按序全部干净应用；0021 共 2 个文件（新增 1、修改 1）；`.rej`/`.orig` 0 个；与 `_ok/patchgen8`/`_ok/work` 0 差异（仅换行符 LF/CRLF） |
| 0021 后双端 Java 编译（`verify16`） | 两个任务 BUILD SUCCESSFUL（0 error），生成 `DexCompatPatcher.class`；不本地打包 APK，由 GitHub Actions 完成最终构建 |
| 0021 桌面 JVM 实测（真实 `spider.jar` 的 `classes.dex`，22,426,620 字节） | 补丁命中 57 处（`SigningInfo;=3, Base64$Decoder;=21, Base64$Encoder;=30, Path;=2, ThreadLocalRandom;=1`）；输出与 Python 原型逐字节一致（sha1 `e148fee7694014942c71edf00cd063abd21c2ac4`）；dexlib2 重新解析 1204 个类通过；生成的 `*.p21.jar` 约 4.77 MB |
| 0022 补丁对上游干净树（`verify16`：`_ok/clean` + 全部 21 个补丁）`git apply` | 通过，0 reject；22 个补丁按序全部干净应用；0022 共 2 个文件（均为修改）；`.rej`/`.orig` 0 个；与 `_ok/patchgen8`/`_ok/work` 0 差异（仅换行符 LF/CRLF） |
| 0022 后双端 Java 编译（`verify16`） | 两个任务 BUILD SUCCESSFUL（24s，0 error）；不本地打包 APK，由 GitHub Actions 完成最终构建 |
| 0022 真机日志复现（手机 Android 17，`TVBoxOSC/tvbox/api.json`） | 「半日 • APP」`csp_App99` 的 9 个 `/app/vodParser` 远端解析接口全部返回 `data:"error"`（2/9 咖啡解析 10.09s 超时），复现空 `url` 与 `IndexOutOfBoundsException: Url.replace`；0022 对空地址做防御并给出可读提示 |
| 0023 真机日志复现（BLA-AL00 / Android 9 / sdk=28） | 配置含隐藏站点 `push_agent(api=csp_Push)`；`Action` 已保存 7360 B 剧集包，但 `SiteViewModel` 走 `csp_Push`，`detailContent` 只返回 1 条以 `push-episodes.json` 路径为地址的假剧集，`playerContent` 返回该本地路径并被 `ParseJob` 送去嗅探，误命中 `...?kj_77flv.js` 后全部线路失败 |
| 0023 补丁对上游干净树（`verify16`：`_ok/clean` + 全部 22 个补丁）`git apply` | 通过，0 reject；23 个补丁按序全部干净应用；0023 共 1 个文件（修改）；与 `_ok/patchgen8`/`_ok/work` 0 差异（仅换行符 LF/CRLF） |
| 0023 后双端 Java 编译（`verify16`） | 两个任务 BUILD SUCCESSFUL（43s，0 error）；不本地打包 APK，由 GitHub Actions 完成最终构建 |
| 0024 补丁对上游干净树（`verify16`：`_ok/clean` + 全部 23 个补丁）`git apply` | 通过，0 reject；24 个补丁按序全部干净应用；0024 共 5 个文件（均为修改）；与 `_ok/patchgen8`/`_ok/work` 0 差异（仅换行符 LF/CRLF） |
| 0024 后双端 Java 编译（`verify16`） | 两个任务 BUILD SUCCESSFUL；不本地打包 APK，由 GitHub Actions 完成最终构建 |
| 0025 补丁对上游干净树（`verify16`：`_ok/clean` + 全部 24 个补丁）`git apply` | 通过，0 reject；25 个补丁按序全部干净应用；0025 共 1 个文件（修改） |
| 0025 后双端 Java 编译 + 合并清单核验（`verify16`） | 两个任务 BUILD SUCCESSFUL（53s，0 error）；leanback/mobile 合并后 `AndroidManifest.xml` 权限列表中已无 `REQUEST_INSTALL_PACKAGES`；不本地打包 APK，由 GitHub Actions 完成最终构建 |
| 0026 补丁对上游干净树（`verify16`）`git apply` | 通过，0 reject；26 个补丁按序全部干净应用；0026 共 5 个文件（1 删除 + 4 修改） |
| 0026 后双端编译 + 合并清单/资产核验（`verify16`） | `compile*JavaWithJavac`、`process*ReleaseManifest`、`merge*ReleaseAssets` 全部 BUILD SUCCESSFUL（73s）；合并清单无 `REQUEST_INSTALL_PACKAGES`/定位/`DUMP`、`ProfileInstallReceiver` 计数 0；两个 release flavor 合并 assets 均无 `x5.tbs.apk` 与 `go_proxy_video`；不本地打包 APK，由 GitHub Actions 完成最终构建 |
| 0027 补丁对上游干净树（`verify16`）`git apply` | 通过，0 reject；27 个补丁按序全部干净应用；0027 共 2 个文件（均为修改） |
| 0028 补丁对上游干净树（`verify16`）`git apply` | 通过，0 reject；28 个补丁按序全部干净应用；0028 共 1 个文件（修改） |
| 0028 后双端编译 + 清单核验（`verify16`） | `process*ReleaseManifest` BUILD SUCCESSFUL（38s）；leanback/mobile 合并清单 `package="com.ok"`，authorities 均为 `com.ok.*`；`assembleMobileUniversalArmeabi_v7aRelease` BUILD SUCCESSFUL（4m48s，30,720,559 B，不含 `x5.tbs.apk`/`go_proxy_video`）；Jotti 14 引擎复扫 1/14（仅 Ikarus `PUA.AndroidOS.Jiagu`，Trend Micro `NpRepack.A` 已消失） |
| 0029 补丁对上游干净树（`verify16`）`git apply` | 通过，0 reject；29 个补丁按序全部干净应用；0029 共 4 个文件（均为修改） |
| 0029 后双端 Java 编译（`verify16`） | `compile*JavaWithJavac` BUILD SUCCESSFUL（41s，0 error） |
| 0030 补丁对上游干净树（`verify16`）：`git apply patches/kitkat/0030-*.patch` | 补丁由 `_ok/patchgen8` 提交 `8fd62ec` `git show` 生成，925 行、10 个 `diff --git`（1 新增 `EpisodeState.java` + 9 修改）；全部文件已同步至 `verify16` 并与 `patchgen8` 逐字节一致（LF） |
| 0030 后双端 Java 编译（`verify16`） | `compileMobileUniversalArmeabi_v7aReleaseJavaWithJavac`、`compileLeanbackUniversalArmeabi_v7aReleaseJavaWithJavac` BUILD SUCCESSFUL（0 error；仅既有 Config Room/unchecked/deprecation 注记） |
| 0030 后双端完整打包（`verify16`） | `:app:assembleMobileUniversalArmeabi_v7aRelease :app:assembleLeanbackUniversalArmeabi_v7aRelease -x lint` BUILD SUCCESSFUL；`mobile` 30,725,779 B、`leanback` 30,582,823 B |
| 0031 补丁对 0030 快照 `git apply --check` | `_ok/patchgen8` 提交 `2f72ecf` `git show` 生成，78 行、4 个 `diff --git`；在 `HEAD~1` 快照上 `git apply --check` 通过（0 reject） |
| 0031 完整打包与产物核验（`verify16`） | 双端 `assemble*Release -x lint` BUILD SUCCESSFUL；`mobile-universal-armeabi_v7a.apk` 42,492,802 B（+11.77 MB），含 `libpython3.8.so`/`libchaquopy_java.so`/`libssl_chaquopy.so`/`libcrypto_chaquopy.so`/`libsqlite3_chaquopy.so`、15 个 Python 扩展 `.so`、`assets/chaquopy/` 18 项（10.03 MB）及 `pyramid.Loader`；`leanback-universal-armeabi_v7a.apk` 30,582,823 B（与 0030 相同，无 chaquopy 资产/so）；androguard 读包：`com.ok`，mobile `minSdk=21` / leanback `minSdk=19`，`targetSdk=28`，15 项权限（未新增） |
| 0031 工作流结构校验与 YAML | 在 0031 源码上逐条跑完整结构校验 `TOTAL_FAIL=0`；YAML 解析通过（jobs: build/backup/release） |
| 0032 补丁对 0031 快照 `git apply --check` | `_ok/patchgen8` 提交 `e4fe66c` `git show` 生成，275 行、4 个 `diff --git`（198 行新增、1 行删除）；在 0031 基线 4 文件上正向 `git apply --check` 通过（0 reject） |
| 0032 后双端完整打包（`verify16`） | `:app:assembleMobileUniversalArmeabi_v7aRelease :app:assembleLeanbackUniversalArmeabi_v7aRelease` BUILD SUCCESSFUL（7m4s，0 error）；`mobile` 42,495,890 B、`leanback` 30,584,399 B |
| 0033 补丁对 0032 快照 `git apply --check` | `_ok/patchgen8` 生成，65 行、1 个 `diff --git`（`app/build.gradle`）；反向 `git apply --check` 通过（0 reject） |
| 0033 三端完整打包与产物核验（`verify16`） | `:app:assembleLeanbackPyUniversalArmeabi_v7aRelease` 首次因缺少 leanback 专属依赖失败（找不到 `androidx.leanback.widget.Presenter`），补齐 3 项 `leanbackPyImplementation` 后 BUILD SUCCESSFUL（3m5s，0 error）；aapt2 badging：4.4 电视版 `com.ok` `minSdk 19` 30,584,399 B（0 项 chaquopy）、手机版 `com.ok` `minSdk 21` 42,495,890 B、`leanbackPy` `com.okp` `minSdk 21` 42,449,432 B（含 `libpython3.8.so`、`libquickjs-android-wrapper.so` 与 `assets/chaquopy/`）；0032/0033 结构校验项全通过 |
| 0034 工作流 CI 修复 | `actions/python-versions` 清单核对：3.8 系列（最高 3.8.18）Linux 仅 20.04/22.04/24.04，无 26.04（与 build_log_49 报错一致）；改后工作流 YAML 解析通过（jobs: build/backup/release，`build.runs-on = ubuntu-24.04`），提取构建步骤脚本 `bash -n` 通过；`MODE_INPUT` 兜底为 `leanback,leanbackPy,mobile` |
| 0035 补丁与三端打包（`verify16`） | `0035-oktv-kitkat-local-jar-direct-load.patch` 278 行、3 文件；三端 `assemble*Release -x lint` BUILD SUCCESSFUL；APK 因本地无签名配置曾为未签名，已用 `test-ci.jks` zipalign+apksigner 重签（v1+v2 通过）；现网 `oktv-debug-2.log` 显示本地 jar 直接加载与 `p21` 补丁生效 |
| 0037 补丁对 0036 快照 `git apply --check` | `_ok/patchgen8` 提交 `4507876`+`0685ba7` 生成，151 行、5 个 `diff --git`（新增 `JarDexClassLoader.java` + 修改 `JarLoader.java`/`App.java`/`SSLCompat.java`/`app/proguard-rules.pro`）；在 0036 快照上 `git apply --check` 通过（0 reject），应用后 5 文件与 patchgen8 逐字一致（忽略 CRLF）；工作流结构校验 `ALL_STRUCT_OK`、YAML 解析通过 |
| 0037 三端完整打包与产物核验（`verify16`） | `:app:assembleLeanbackUniversalArmeabi_v7aRelease :app:assembleMobileUniversalArmeabi_v7aRelease :app:assembleLeanbackPyUniversalArmeabi_v7aRelease -x lint` BUILD SUCCESSFUL；产物 `leanback` 30749478 B / `mobile` 42635933 B / `leanbackPy` 42588766 B；`apksigner verify` v1+v2 通过；`aapt2 badging` 包名 `com.ok`/`com.ok`/`com.okp`、`minSdk 19/21/21`；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`f6609ec9…` / `e6ceae24…` / `58840ae0…`） |
| 0038 补丁对 0037 快照 `git apply --check` | `_ok/patchgen8` 提交 `c4d2b55` 生成，197 行、3 个 `diff --git`（`App.java`/`JarDexClassLoader.java`/`SSLCompat.java`）；在 0037 快照上 `git apply --check` 通过（0 reject），应用后 3 文件与 patchgen8 逐字一致（忽略 CRLF）；工作流结构校验 `ALL_STRUCT_OK`、YAML 3 jobs 通过 |
| 0038 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL；产物 `leanback` 30750384 B / `mobile` 42637184 B / `leanbackPy` 42589796 B；`apksigner verify` v1+v2 通过；badging `com.ok`/`com.ok`/`com.okp`、`minSdk 19/21/21`；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`3fd377ec…` / `3e27398b…` / `7c2254a3…`） |
| 0039 补丁对 0038 快照 `git apply --check` | `_ok/patchgen8` 提交 `5fdb1f7` + `bcfc2f5` 生成，198 行、5 个 `diff --git`（`SSLCompat.java`/`catvod/build.gradle`/`app/build.gradle`/`app/proguard-rules.pro`/`App.java`）；在 0038 快照上 `git apply --check` 通过（0 reject），应用后 5 文件与 patchgen8 逐字一致（忽略 CRLF）；工作流结构校验 `ALL_STRUCT_OK`、YAML 3 jobs 通过 |
| 0039 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL；产物 `leanback` 31171867 B / `mobile` 43044217 B / `leanbackPy` 42997787 B；`apksigner verify` v1+v2 通过；badging `com.ok`/`com.ok`/`com.okp`、`minSdk 19/21/21`；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`d76eacad…` / `ab42968f…` / `41767959…`） |
| 0040 补丁对 0039 快照 `git apply --check` | `_ok/patchgen8` 提交 `37960ec` 生成，127 行、4 个 `diff --git`（`styles.xml`/`VideoActivity.java`/`ExoUtil.java`/`SSLCompat.java`）；在 0039 快照上 `git apply --check` 通过（0 reject），应用后 4 文件与 patchgen8 逐字一致（忽略 CRLF）；工作流结构校验 `ALL_STRUCT_OK`、YAML 3 jobs 通过 |
| 0041 补丁对 0040 快照 `git apply --check` | `_ok/patchgen8` 提交生成，113 行、3 个 `diff --git`（`VideoActivity.java`/`activity_video.xml`/`Util.java`）；在 0040 快照上 `git apply --check` 通过（0 reject），工作流结构校验 `ALL_STRUCT_OK`、YAML 3 jobs 通过 |
| 0043 补丁对 0042 快照 `git apply --check` | `_ok/patchgen8` 提交 `3262ffd` 生成，129 行、2 个 `diff --git`（`JarLoader.java`/`SiteViewModel.java`）；在 0042 全量补丁树（`wfcheck43`）上 `git apply` 干净应用（0 reject），应用后两文件与 patchgen8 逐字一致（忽略 CRLF）；工作流 0043 结构校验四项通过 |
| 0043 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL；产物 `leanback` 31173456 B / `mobile` 43044936 B / `leanbackPy` 42997866 B；`apksigner verify` 通过；badging `com.ok`/`com.ok`/`com.okp`、`minSdk 19/21/21`；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`7cfd8623…` / `1306ae6d…` / `2d688446…`） |
| 0044 补丁对 0043 快照 `git apply --check` | `_ok/patchgen8` 提交 `dc134dc` 生成，133 行、2 个 `diff --git`（`JarLoader.java`/`SSLCompat.java`）；在 0043 全量补丁树（`wfcheck43`）上 `git apply` 干净应用（0 reject），应用后两文件与 patchgen8 逐字一致（忽略 CRLF）；工作流 0043+0044 结构校验 `check0044.sh` 输出「结构校验通过」 |
| 0044 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：61 executed / 468 up-to-date）；产物 `leanback` 31173409 B / `mobile` 43044994 B / `leanbackPy` 42997959 B；`apksigner verify` 通过；badging `com.ok`/`com.ok`/`com.okp`、`minSdk 19/21/21`；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`7b662926…` / `6f5ff6eb…` / `42f2c267…`） |
| 0045 补丁对 0044 快照 `git apply` | `_ok/patchgen8` 提交 `0117020` 生成，32349 B、11 个 `diff --git`（新增 `ExoDiag.java`；修改 `EpgParser`/`LiveViewModel`/`Setting`/`Live`/`Players`/`ExoUtil`/`MediaSourceFactory`/两端 `LiveActivity`/`catvod LogFile.java`）；在 0044 全量补丁树（`wfcheck43`）上 `git apply` 干净应用（0 reject），应用后 11 文件与 patchgen8 逐字一致（忽略 CRLF）；工作流 0043+0044+0045 结构校验 `check0045.sh` 输出「结构校验通过」；YAML 3 jobs 解析通过 |
| 0045 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：71 executed / 458 up-to-date，13m17s）；签名产物 `leanback` 31,169,113 B / `mobile` 43,040,356 B / `leanbackPy` 42,991,634 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.ok`/`com.okp`、`minSdk 19/21/21`、`targetSdk 28`、`versionName 2.5.8 (258)`；三包 `classes.dex` 字面量核验命中 `epg-loader`/`ExoDiag`/`startAsync`/`allBound`/`hasCustomEpg`/`video fmt`/`decoder name=`/`bandwidth=`/`start skip bound`/`download done url=`/`putEpg value=`；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`3b9d03d1…` / `412372c8…` / `43fe0aff…`） |
| 0046 补丁对 0045 快照 `git apply` | `_ok/patchgen8` 提交 `e92e591` 生成，23039 B、9 个 `diff --git`（新增 `TextInputReceiver.java` / `TextInput.java`；修改 leanback `AndroidManifest.xml`、`BaseActivity`、`ConfigDialog`/`EpgDialog`/`ProxyDialog`/`UaDialog`、`BaseDialog`）；在 0045 全量补丁树（`wfcheck43`）上 `git apply` 干净应用（0 reject、无 `.rej`），应用后 9 文件与 patchgen8 逐字一致（忽略 CRLF）；工作流 0043+0044+0045+0046 结构校验 `check0046.sh` 输出「结构校验通过」；YAML 解析 3 jobs 通过 |
| 0046 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：38 executed / 491 up-to-date，12m09s）；签名产物 `leanback` 31,169,113 B / `mobile` 43,040,356 B / `leanbackPy` 42,995,730 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.ok`/`com.okp`、`targetSdk 28`、`versionName 2.5.8 (258)`；`aapt2 dump xmltree` 确认 `TextInputReceiver` `exported=true` 且 action 为 `com.fongmi.android.tv.text` + `com.ok.text`；`classes.dex` 命中 `TextInput`/`TextInputReceiver`/`replace no input` 字面量（mobile 无该接收器类，符合只在电视端注册的预期）；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`29b3c3f4…` / `71bbd126…` / `9b5d9688…`）|
| 0047 补丁对 0046 快照 `git apply` | `_ok/patchgen8` 提交 `c0f929a` 生成，24029 B、2 个 `diff --git`（`EpgParser.java` / `Tv.java`）；在 0046 全量补丁树（`wfcheck43`）上 `git apply` 干净应用（0 reject、无 `.rej`），应用后 2 文件与 patchgen8 逐字一致（忽略 CRLF）；工作流 0043+0044+0045+0046+0047 结构校验 `check0047.sh` 输出「结构校验通过」；YAML 解析 3 jobs 通过 |
| 0047 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：25 executed / 504 up-to-date，12m42s）；签名产物 `leanback` 31,169,113 B / `mobile` 43,044,452 B / `leanbackPy` 42,995,730 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.ok`/`com.okp`、`targetSdk 28`、`versionName 2.5.8 (258)`；`classes.dex` 命中 `XmlPullParserFactory`/`writeIndex`/`readIndex`/`index written` 字面量；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`78659ea3…` / `ae5abe56…` / `12721468…`）|
| 0048 补丁对 0047 快照 `git apply` | `_ok/patchgen8` 提交 `6f25bb8` 生成，29814 B、15 个 `diff --git`（新增 5 文件、修改 10 文件）；在 0047 全量补丁树（`wfcheck43`）上 `git apply` 干净应用（0 reject、无 `.rej`），应用后 15 文件与 patchgen8 逐字一致（忽略 CRLF）；工作流 0001…0048 结构校验 `check0048.sh` 输出「结构校验通过」 |
| 0048 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：28 executed / 501 up-to-date，12m55s）；签名产物 `leanback` 31,173,209 B / `leanbackPy` 43,003,922 B / `mobile` 43,044,452 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.okp`/`com.ok`、`targetSdk 28`、`versionName 2.5.8 (258)`；`classes.dex` 命中 `PortalSite`/`portal_music_site`/`portal_drama_site`/`activity/MusicActivity`/`activity/ShortDramaActivity`；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`247e3387…` / `8055a686…` / `e8787f3b…`）|
| 0049 补丁对 0048 快照 `git apply` | `_ok/patchgen8` 提交 `2ef8b17` 生成，26358 B、13 个 `diff --git`（新增 1 文件、修改 12 文件）；在 0048 全量补丁树（`wfcheck43`）上 `git apply` 干净应用（0 reject、无 `.rej`），工作流 0001…0049 结构校验 `check0049.sh` 输出「结构校验通过」；YAML 解析 3 jobs 通过 |
| 0049 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：42 executed / 487 up-to-date，13m11s）；签名产物 `leanback` 31,177,305 B / `leanbackPy` 43,003,922 B / `mobile` 43,044,452 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.okp`/`com.ok`、`targetSdk 28`、`versionName 2.5.8 (258)`；`classes.dex` 命中 `LiveImport`；`resources.arsc` 两端均含 `id/importBtn` 与 `string/live_import_button|failed|ok`；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`c7558536…` / `da97ecc6…` / `906066ad…`）|
| 0050 补丁对 0049 快照 `git apply` | `_ok/patchgen8` 提交 `780beb9` 生成，19883 B、8 个 `diff --git`（修改 8 文件）；在 0049 干净快照（`wf0050apply`）上 `git apply --check` / `git apply` 零 reject、无 `.rej`，工作流 0001…0050 结构校验 `check0050.sh` 输出「结构校验通过」；YAML 解析 3 jobs 通过 |
| 0050 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：42 executed / 487 up-to-date，13m40s）；签名产物 `leanback` 31,181,401 B / `leanbackPy` 43,008,018 B / `mobile` 43,048,548 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.okp`/`com.ok`、`targetSdk 28`、`versionName 2.5.8 (258)`；`classes.dex` 命中 `LiveImport` / `importUrl`；`resources.arsc` 两端均含 `id/importBtn`、`id/importUrlBtn` 与 `string/live_import_button|failed|ok|url_button|url_empty|url_hint|url_title`；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`501d12fe…` / `9751b9dc…` / `8c56d60e…`）|
| 0051 补丁对 0050 快照 `git apply` | `_ok/patchgen8` 提交 `b407829` 生成，19045 B、8 个 `diff --git`（新增 1 文件、修改 7 文件）；在 0050 干净快照（`wf0050apply`）上 `git apply --check` / `git apply` 零 reject、无 `.rej`，工作流 0001…0051 结构校验 `check0051.sh` 输出「结构校验通过」；YAML 解析 3 jobs 通过 |
| 0051 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：42 executed / 487 up-to-date，12m56s）；签名产物 `leanback` 31,185,497 B / `leanbackPy` 43,012,114 B / `mobile` 43,052,644 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.okp`/`com.ok`、`targetSdk 28`、`versionName 2.5.8 (258)`；`classes.dex` 命中 `LiveSubscribe` / `syncAsync`；`resources.arsc` 两端均含 `string/live_subscribe_saved|cleared|invalid|ok`；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`b828e1e1…` / `c0adcd96…` / `4fc07367…`）|
| 0052 补丁对 0051 快照 `git apply` | `_ok/patchgen8` 提交 `bde83b7` 生成，22691 B、6 个 `diff --git`（新增 1 文件、修改 5 文件）；在 0051 干净快照（`wf0051apply`）上 `git apply --check` / `git apply` 零 reject、无 `.rej`，工作流 0001…0052 结构校验 `check0052.sh` 输出「结构校验通过」；YAML 解析 3 jobs 通过 |
| 0052 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：41 executed / 488 up-to-date，13m38s）；签名产物 `leanback` 31,189,593 B / `leanbackPy` 43,016,210 B / `mobile` 43,056,740 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.okp`/`com.ok`、`targetSdk 28`、`versionName 2.5.8 (258)`；`classes.dex` 命中 `LiveCross` / `addCrossUrl` / `getCrossSource`；`resources.arsc` 两端均含 `string/live_cross_on|off`；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`98e8b8aa…` / `9a0ea991…` / `dd371813…`）|
| 0053 补丁对 0052 快照 `git apply` | `_ok/patchgen8` 提交 `afe38a7` 生成，12841 B、3 个 `diff --git`（修改 3：`LiveSubscribe.java`、电视端/手机端 `LiveActivity.java`）；在 0052 干净快照（`wf0052apply`）上 `git apply --check` / `git apply` 零 reject、无 `.rej`，工作流 0001…0053 结构校验 `check0053.sh` 输出「结构校验通过」；YAML 解析 3 jobs 通过 |
| 0053 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：8 executed / 521 up-to-date，5m51s；首次打包 `leanbackPy` R8 因被杀任务残留的 `usage.txt` 状态失败，重跑成功）；签名产物 `leanback` 31,189,593 B / `leanbackPy` 43,016,210 B / `mobile` 43,056,740 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.okp`/`com.ok`、`targetSdk 28`、`versionName 2.5.8 (258)`；三端 `classes*.dex` 均命中 `LiveCross` / `sync skip stale` / `LiveSubscribe`；`resources.arsc` 两端均含 `string/live_cross_on|off` 与 `live_subscribe_*`；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`eb27b93e…` / `846dc863…` / `96b2d880…`）|
| 0054 补丁对 0053 快照 `git apply` | `_ok/patchgen8` 提交 `518ac89` 生成，19394 B、4 个 `diff --git`（修改 4：`LiveSubscribe.java`、`strings.xml`、电视端/手机端 `LiveActivity.java`）；在 0053 干净快照（`wf0053apply`）上 `git apply --check` / `git apply` 零 reject、无 `.rej`，工作流 0001…0054 结构校验 `check0054.sh` 输出「结构校验通过」；YAML 解析 3 jobs 通过 |
| 0054 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：41 executed / 488 up-to-date，12m43s）；签名产物 `leanback` 31,189,593 B / `leanbackPy` 43,016,210 B / `mobile` 43,060,836 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.okp`/`com.ok`、`targetSdk 28`、`versionName 2.5.8 (258)`；R8 `mapping.txt` 三端均含 `LiveSubscribe.isFresh(long)`、`LiveActivity.refreshSubscribeThenLoad()`、`failureListeners` 及对应 lambda（新代码已编入）；`resources.arsc` 两端均含 `string/live_subscribe_stale` 等 `live_subscribe_*`；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`0d0f7697…` / `2fcd5ff9…` / `6bf77275…`）|
| 0055 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：28 executed / 501 up-to-date，13m3s）；签名产物 `leanback` 31,189,593 B / `leanbackPy` 43,016,210 B / `mobile` 43,060,836 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.okp`/`com.ok`、`targetSdk 28`、`versionName 2.5.8 (258)`；R8 `mapping.txt` 三端均含 `CustomRecyclerView.setMaxHeight(int)` 与 `getNewSpec`（新代码已编入）；resources 含 `live_cross_*` / `live_subscribe_*`；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`57b60e06…` / `097ceb99…` / `940c0bb0…`）|
| 0056 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：28 executed / 501 up-to-date，12m36s）；签名产物 `leanback` 31,189,593 B / `leanbackPy` 43,020,306 B / `mobile` 43,060,836 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.okp`/`com.ok`、`targetSdk 28`、`versionName 2.5.8 (258)`；R8 `mapping.txt` 三端均含 `LiveSubscribe.isMetaGroup(Group)`、`LiveSubscribe.parse(String,String)`、`TIME_CHANNEL` 及对应 lambda（新代码已编入）；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`e6624f31…` / `153eb972…` / `a7a7ff8e…`）|
| 0057 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：42 executed / 487 up-to-date，13m23s）；签名产物 `leanback` 31,197,785 B / `leanbackPy` 43,028,498 B / `mobile` 43,069,028 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.okp`/`com.ok`、`targetSdk 28`、`versionName 2.5.8 (258)`；`aapt2 dump resources` 两端均含 `live_blacklist_title` 与 `play_blacklist`；R8 `mapping.txt` 三端均含 `LiveBlacklist` 类（`showManage`/`getLiveBlacklist`/`onBlacklist`/`prevLine` 及对应 lambda，`isBlocked`/`skipBlocked`/`nextLine` 已被内联混淆）；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`b1ba048a…` / `0cdfe6ae…` / `9e6478ff…`）|
| 0058 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：28 executed / 501 up-to-date，12m51s）；签名产物 `leanback` 31,201,881 B / `leanbackPy` 43,028,498 B / `mobile` 43,073,124 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.okp`/`com.ok`、`targetSdk 28`、`versionName 2.5.8 (258)`；R8 `mapping.txt` 三端均含 `LiveLines` 类（`remember`/`restore`/`restoreAll`/`rememberedUrl`/`getLiveLines`/`putLiveLines`/`getMaxError`/`onErrorEvent`，`getCrossSourceName`/`findLine` 已内联混淆）；`git apply --check` 在 `wf0058apply`（0054+0056+0057 基线）零冲突，`wf0058apply` 运行 `check0058.sh` 输出「结构校验通过」；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`82af6b78…` / `247a84d5…` / `186f12aa…`）|
| 0059 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：28 executed / 501 up-to-date，13m7s）；签名产物 `leanback` 31,201,881 B / `leanbackPy` 43,028,498 B / `mobile` 43,073,124 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.okp`/`com.ok`、`targetSdk 28`、`versionName 2.5.8 (258)`；R8 `mapping.txt` 三端计数 `LiveLines` 类=1 / `needsCross`=1 / `restoreCross`=2 / `onErrorEvent`=376/376/309（`rememberedSource`/`isCrossFailed`/`setCrossFailed` 已被内联混淆）；`git apply --check` 在 `wf0059apply`（0057 基线 + 0058）零冲突，`wf0059apply` 运行 `check0059.sh` 输出「结构校验通过」；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`ea91f4ea…` / `aad75050…` / `6773d7b0…`）|
| 0060/0061 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：21 executed / 508 up-to-date，9m40s）；签名产物 `leanback` 31,201,881 B / `leanbackPy` 43,028,498 B / `mobile` 43,069,028 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.okp`/`com.ok`、`targetSdk 28`、`versionName 2.5.8 (258)`；R8 `mapping.txt` 三端计数 `LiveLines` 类=1 / `needsCross`=1 / `restoreCross`=2 / `TextInputReceiver` 类=1（leanback/leanbackPy，mobile 无广播接收器）/ `hasPending`=12/12/11 / `onErrorEvent`=376/376/309；`git apply --check` 在 `wf0061apply`（0059 基线 + 0060 + 0061）零冲突，`wf0061apply` 运行 `check0061.sh` 输出「结构校验通过」；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（87ef48e7 / 30475528 / 6ef64de5）|
| 0062 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：25 executed / 504 up-to-date，12m40s）；签名产物 `leanback` 31,201,881 B / `leanbackPy` 43,028,498 B / `mobile` 43,069,028 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.okp`/`com.ok`、`targetSdk 28`、`versionName 2.5.8 (258)`；R8 `mapping.txt` 三端计数 `LiveLines` 类=1 / `TextInputReceiver` 类=1（leanback/leanbackPy，mobile 无广播接收器）/ `isAppend`=1 / `insertWrite`=1 / `hasPending`=12/12/11 / `needsCross`=1 / `onErrorEvent`=376/376/309；`git apply --check` 在 `wf0062apply`（0059 基线 + 0060 + 0061 + 0062）零冲突，`wf0062apply` 运行 `check0062.sh` 输出「结构校验通过」；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（1d420fa2 / 5270ce9c / 6ef64de5）|
| 0063 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：27 executed / 502 up-to-date，13m34s）；签名产物 `leanback` 31,201,881 B / `leanbackPy` 43,028,498 B / `mobile` 43,073,124 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.okp`/`com.ok`、`targetSdk 28`、`versionName 2.5.8 (258)`；R8 `mapping.txt` 三端计数 `LiveDialog`=85/85/52 / `prepareButtons`=7 / `fitRecyclerHeight`=10；`git apply --check` 在 `wf0063apply`（0059 基线 + 0060 + 0061 + 0062 + 0063）零冲突，`wf0063apply` 运行 `check0063.sh` 输出「结构校验通过」；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（85a887cc / 1582a48e / c1bef2cb）|
| 0064 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL（529 tasks：30 executed / 499 up-to-date，13m21s）；签名产物 `leanback` 31,201,881 B / `leanbackPy` 43,028,498 B / `mobile` 43,073,124 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.okp`/`com.ok`、`targetSdk 28`、`versionName 2.5.8 (258)`；R8 `mapping.txt` 三端计数 `LiveDialog`=78/78/51 / `fitRecyclerHeight`=4 / `VodFragment`=103/103/145；签名手机 APK dex 中确认含 `home result list=` 与 `getItemPosition`；`git apply --check` 在 `wf0064apply`（0063 应用基线 + 0064）零冲突，运行 `check0063.sh` 与 `check0064.sh` 均输出「结构校验通过」，workflow 0064 断言块单独运行通过；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（50b0e021 / f66c52a6 / 71f095f2）|
| 0065 三端完整打包与产物核验 | 编译 1m07s 通过；三端 `assembleLeanbackUniversalArmeabi_v7aRelease` / `assembleMobileUniversalArmeabi_v7aRelease` / `assembleLeanbackPyUniversalArmeabi_v7aRelease` BUILD SUCCESSFUL（13m27s，529 tasks：28 executed / 501 up-to-date）；zipalign + apksigner v1+v2 签名通过，证书 SHA-256 `6dd0c411…751fc06d` 不变；本次手机端 mapping 中 `LiveDialog -> h3.B` 含 `setBackgroundInsetStart/Top/End/Bottom` 四处调用映射、`VodFragment -> i3.v` 含 `rebuildPages` 映射，且 `Lh3/B;`、`Li3/v;` 两个类已核实存在于签名手机 APK `classes.dex`；0065 补丁在 0064 应用基线上 `git apply --check` 零冲突，`check0065.sh` 输出「结构校验通过」，workflow 0064+0065 断言单独执行通过，双份 workflow YAML 三个 job 解析正常；签名包 SHA256：leanback `bd4e1cdc…`（31,201,881 B）、leanbackPy `4235b2b7…`（43,028,498 B）、mobile `b6f33a47…`（43,073,124 B） |
| 0066 三端完整打包与产物核验 | 编译 50s 通过；三端 assemble BUILD SUCCESSFUL（13m23s，529 tasks：31 executed / 498 up-to-date）；zipalign + apksigner v1+v2 签名通过，证书 SHA-256 `6dd0c411…751fc06d` 不变；手机端 mapping 确认 `LiveDialog` 含 `initialMaxHeight`/`availableHeight` 映射、`TypeFragment` 含 `observeHomeResult` 映射，签名手机 APK `classes.dex` 检出请求去重日志字面量，`aapt2` 确认 `LiveSourceDialog` 样式资源已打包；0066 补丁在 0065 应用基线（`wf0066inc`）上 `git apply --check` 零冲突、应用后 6 个文件与 `patchgen8`/`verify16` 字节一致、无 `.rej`/`.orig`；`check0066.sh` 在完整源码树输出「结构校验通过」，workflow 0064+0065+0066 断言（`wf0066_assert.sh`）通过，旧 0063/0064 冲突断言已同步更新；双份五文档与 workflow cmp 一致、YAML 三 jobs 正常；签名包 SHA256：leanback `fb68d333…`（31201881 B）、leanbackPy `bdd12fbf…`（43028498 B）、mobile `410d785d…`（43073124 B） |
| 0068 三端完整打包与产物核验 | 编译 1m26s 通过；三端 assemble BUILD SUCCESSFUL（22m17s，529 tasks：28 executed / 501 up-to-date）；zipalign + apksigner v1+v2 签名通过，证书 SHA-256 `6dd0c411…751fc06d` 不变；手机/电视两端 APK dex 均检出 0067 重试日志字面量 `home empty attempt=`，0068 电视端 `HomeActivity.onItemClick` 切页改动经编译与基线 apply 确认；0067、0068 补丁在 `wf0066up`（纯上游 2362d684 顺序应用至 0067/0068）上 `git apply --check` 零冲突、应用后文件与 `patchgen8` 字节一致、无 `.rej`/`.orig`；`check0068.sh` 输出「结构校验通过」，`wf0068_assert.sh` 在应用树通过；双份五文档与 workflow cmp 一致、YAML 三 jobs 正常；签名包 SHA256：leanback `ac75bdf2…`（31205977 B）、leanbackPy `b51a30f8…`（43028498 B）、mobile `5f4413b1…`（43073124 B） |
| 0069 三端完整打包与产物核验 | 编译 1m10s 通过；三端 assemble BUILD SUCCESSFUL（任务数与耗时见构建日志）；zipalign + apksigner v1+v2 签名通过，证书 SHA-256 `6dd0c411…751fc06d` 不变；三端 APK dex 均检出 0069 兜底日志字面量 `home list empty key=`；0069 补丁在 `wf0066up`（纯上游 2362d684 顺序应用至 0068）上 `git apply --check` 零冲突、应用后文件与 `patchgen8` 字节一致、无 `.rej`/`.orig`；`check0069.sh` 输出「结构校验通过」，`wf0069_assert.sh` 在应用树通过；双份五文档与 workflow cmp 一致、YAML 三 jobs 正常；签名包 SHA256：leanback `15bd0382…`（31205977 B）、leanbackPy `8f9611ed…`（43028498 B）、mobile `227c74ec…`（43073124 B） |
| 0070 三端完整打包与产物核验 | 编译 1m04s 通过；三端 assemble BUILD SUCCESSFUL（529 tasks：42 executed，10m03s）；zipalign + apksigner v1+v2 签名通过，证书 SHA-256 `6dd0c411…751fc06d` 不变；三端 APK dex 均检出 0070 来源提示字面量 `已从 ` / `自动跳转至`，`resources.arsc` 均检出 `fallbackHint`；补丁 0001–0070 在纯上游 `2362d68` 上顺序 `git apply --check` / `git apply` 全部零 fuzz、零 `.rej`/`.orig`，5 个改动文件与构建树内容一致；`check0070.sh` 输出「结构校验通过」，`wf0070_assert.sh` 应用树通过；双份五文档与 workflow cmp 一致、YAML 三 jobs 正常；签名包 SHA256：leanback `438ad35a…`（31205977 B）、leanbackPy `254ea3ce…`（43032594 B）、mobile `e19bd258…`（43073124 B） |
| 0071 三端完整打包与产物核验 | 编译 1m00s 通过；三端 assemble BUILD SUCCESSFUL（529 tasks：45 executed，10m17s）；zipalign + apksigner v1+v2 签名通过，证书 SHA-256 `6dd0c411…751fc06d` 不变；三端 APK `resources.arsc` 均检出 `portalSite` 与 `专页源`/`短剧站点`/`音乐站点`/`动漫站点`/`将当前站点设为`，dex 检出 `AnimeActivity`，二进制 Manifest 检出 `AnimeActivity` 与 `anime` action；补丁 0001–0071 在纯上游 `2362d68` 上顺序 `git apply --check` / `git apply` 全部零 fuzz、零 `.rej`/`.orig`，16 个改动文件与构建树内容一致；`check0071.sh` 输出「结构校验通过」，`wf0071_assert.sh` 应用树通过；双份五文档与 workflow cmp 一致、YAML 三 jobs 正常；签名包 SHA256：leanback `ebae1af2…`（31205977 B）、leanbackPy `238abf94…`（43032594 B）、mobile `b312b91c…`（43077220 B） |
| 0072 三端完整打包与产物核验 | 编译 1m03s 通过；三端 assemble BUILD SUCCESSFUL（529 tasks：39 executed，9m41s）；zipalign + apksigner v1+v2 签名通过，证书 SHA-256 `6dd0c411…751fc06d` 不变；三端 APK dex 均检出 `saved home key=` 与 `vod_home_`，`resources.arsc` 均检出 `portalSite`；补丁 0001–0072 在纯上游 `2362d68` 上顺序 `git apply --check` / `git apply` 全部零 fuzz、零 `.rej`/`.orig`，5 个改动文件与构建树内容一致；`check0072.sh` 输出「结构校验通过」，`wf0072_assert.sh` 应用树通过；双份五文档与 workflow cmp 一致、YAML 三 jobs 正常；签名包 SHA256：leanback `08e26375…`（31210073 B）、leanbackPy `758a561d…`（43036690 B）、mobile `e8cd4ba7…`（43077220 B） |
| 0042 补丁对 0041 快照 `git apply --check` | `_ok/patchgen8` 提交 `b38d64a` 生成，156 行、2 个 `diff --git`（`VideoActivity.java`/`BaseActivity.java`）；在 0041 全量补丁树（`wfcheck42`）上 `git apply --whitespace=nowarn` 干净应用（0 reject），工作流结构校验 `结构校验通过`、YAML 3 jobs 通过 |
| 0042 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL；产物 `leanback` 31173186 B / `mobile` 43044238 B / `leanbackPy` 42997877 B；`apksigner verify` v1+v2 通过；badging `com.ok`/`com.ok`/`com.okp`、`minSdk 19/21/21`；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`f223a2c8…` / `a9d74fc5…` / `d198873f…`） |
| 0041 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL；产物 `leanback` 31172773 B / `mobile` 43044238 B / `leanbackPy` 42997624 B；`apksigner verify` v1+v2 通过；badging `com.ok`/`com.ok`/`com.okp`、`minSdk 19/21/21`；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`2e4a5503…` / `a9d74fc5…` / `f3f47cb9…`） |
| 0040 三端完整打包与产物核验（`verify16`） | 三端 `assemble*Release -x lint` BUILD SUCCESSFUL；产物 `leanback` 31172227 B / `mobile` 43044239 B / `leanbackPy` 42997492 B；`apksigner verify` v1+v2 通过；badging `com.ok`/`com.ok`/`com.okp`、`minSdk 19/21/21`；`ok_tv_kitkat/deliver/` 三端替换并更新 `SHA256SUMS.txt`（`c2adbc72…` / `d81f0e1b…` / `52f25b63…`） |
| 0036 补丁对 0035 快照 `git apply --check` | `_ok/patchgen8` 提交 `1c718e0` 生成，204 行、2 个 `diff --git`（`app/proguard-rules.pro` + 新增 `catvod/.../SignGate.java` 185 行）；在 0035 工作树正向 `git apply --check` 通过（0 reject），应用后两文件与 patchgen8 一致（忽略 CRLF） |
| 0036 三端完整打包与产物核验（`verify16`） | `:app:assembleLeanbackUniversalArmeabi_v7aRelease`（6m43s）、`:app:assembleMobileUniversalArmeabi_v7aRelease :app:assembleLeanbackPyUniversalArmeabi_v7aRelease`（6m18s，`-PchaquopyBuildPython` 指 `_ok/toolchain/py38/python.exe`）均 BUILD SUCCESSFUL；产物 `leanback` 30,748,898 B / `mobile` 42,635,468 B / `leanbackPy` 42,588,398 B；`apksigner verify` v1+v2 通过（证书 SHA-256 `6dd0c411…6d`）；`aapt2 badging` 包名 `com.ok`/`com.ok`/`com.okp`、`minSdk 19/21/21`；三包 `classes.dex` 均含 `Lcom/github/catvod/spider/SignGate;`，`dexdump` 显示该替代类的静态字段与 25 个方法（含 `boot`/`blocked`/`allow`/`verify`/`certSha256` 等）；`ok_tv_kitkat/deliver/` 三端已替换并更新 `SHA256SUMS.txt`（`99c2a068…` / `b7089ba0…` / `efb958ff…`） |
| 0027 后双端编译 + 清单/BuildConfig 核验（`verify16`） | `compile*JavaWithJavac`、`process*ReleaseManifest` BUILD SUCCESSFUL（49s）；两个 release flavor 合并清单 `package="com.oktv.kitkat"`、全部 authorities 为 `com.oktv.kitkat.*`，`BuildConfig.APPLICATION_ID = "com.oktv.kitkat"`；工作流 badging 校验同步更新 |

> 说明：本机没有 Android 4.4 真机/模拟器，以上为编译期、产物结构与静态 API 检查；未做真机冷启动/播放实测。
>
> 上述 `./gradlew: Permission denied` 已在工作流修复：打补丁前 `chmod +x gradlew`，`ci-gradle.sh` 的 `run_gradle` 开头再兜底 `[ -x ./gradlew ] || chmod +x ./gradlew`。

## 三十九、0037：Android 4.4「分类有、列表全空」修复（5 个文件，新增 1 + 修改 4）

现网 `oktv-debug.log`（KerryBox，`com.ok` 2.5.8，sdk=19）显示：0036 后 `spider ok` 正常、`cy_douban_search` 7 类 + filters、`cy_mino` 8 类、`cy_daishu` 5 类、`cy_gulu` 均能解析出分类，但所有站点的 `list=0`、`{"class":[],"list":[]}`，全日志无 `E/` 异常（爬虫把 `Throwable` catch 后返回空列表）。

根因两项叠加：

1. **父优先类加载冲突（直接原因）**：`JarLoader.load()` 用 `new DexClassLoader(dex, ..., App.get().getClassLoader())`，默认父优先。加固 jar 自带完整 `com.github.catvod.*`（666 个类），与宿主 catvod 模块同名类冲突 8 个（`net.OkHttp`、`utils.Util/Path/Json/Prefers/Shell/UriUtil`、`spider.SignGate`）。jar 内数百个站点类 `<clinit>` 都会读取 `com.github.catvod.utils.Util.short` 字段，而宿主 `Util` 根本没有该字段；宿主 `OkHttp` 也缺 `OkResult` 与 `get(String,Map,Map)` / `string(String,Map,Map)` / `post(...)` 等 jar 反射调用的方法（jar 中 34 个类经 `np.protect` 反射调用 `net.OkHttp`）。因此站点在初始化或发请求时抛 `NoSuchFieldError` / `NoSuchMethodError` / `NoClassDefFoundError`，被站点自身 catch 吞掉后返回空列表。
2. **Android 4.4 默认仅 TLSv1**：宿主 `SSLCompat` 构造函数把 `HttpsURLConnection.setDefaultSSLSocketFactory(factory = context.getSocketFactory())` 设成了**原生 factory**（不经 `upgradeTLS`），只有宿主 okhttp3 经由 `sslSocketFactory(new SSLCompat(), SSLCompat.TM)` 才会启用 TLSv1.1/1.2；jar 内 `java.net.URL.openConnection()` / `HttpsURLConnection` 与 `DoubanSearch`/`MiNO`/`HC` 等站点的自定制 SSL 均不经过宿主 okhttp3，现代 HTTPS 站点在 4.4 上握手失败同样被吞成空列表。

修复（5 文件）：

- 新增 `app/.../api/loader/JarDexClassLoader.java`（继承 `DexClassLoader`）：对 `com.github.catvod.net.`、`utils.`、`bean.`、`api.`、`js.` 前缀先 `findClass` 子优先加载，jar 中不存在再回退 `super.loadClass`；`com.github.catvod.crawler.` 抽象接口与 0036 `com.github.catvod.spider.SignGate` 替代类明确保持父优先。
- `JarLoader.java:85` 改用 `new JarDexClassLoader(...)`；`app/proguard-rules.pro` 保留新加载器。
- `SSLCompat.java`：取默认工厂时先强转 `SSLSocketFactory` 并防重复构造递归，构造末尾改为 `factory = context.getSocketFactory(); HttpsURLConnection.setDefaultSSLSocketFactory(this); HttpsURLConnection.setDefaultHostnameVerifier((h, s) -> true);`，使所有走 `HttpsURLConnection` 的 jar 请求也经 `upgradeTLS` 启用 TLSv1.1/1.2；`getDefaultCipherSuites/getSupportedCipherSuites` 加空值兜底。
- `App.onCreate()` 在 `OkHttp.get()` 前主动 `new SSLCompat()`，保证任何网络请求前默认工厂已就绪。

## 四十、0038：Android 4.4 SNI / cipher 全量与 HTTPS 连通性诊断（3 个文件，修改 3）

0037 真机复测（`oktv-debug.log`，12-27 10:43–10:44）结果：`JarDexClassLoader` 与 `SSLCompat` 已生效，但 `cy_douban_search` 仍是 7 类 + filters、`homeVideoContent` 约 3 秒后返回空、无 `E/` 异常，与 0036 行为几乎一致。反编译 `DoubanSearch.java` 确认：`homeList()` 捕获 `Exception` 后返回空列表，`get()` 对 `request()` 重试 2 次（间隔 1000ms），3 秒正好对应两次快速失败；`request()` 用 `new URL(str).openConnection()` 发起原生 `HttpsURLConnection`，服务端为 `frodo.douban.com`（dae/envoy 网关，TLS1.2 `ECDHE-RSA-AES256-GCM-SHA384`）。

据此定位两项 4.4 原生 `HttpsURLConnection` 与宿主 okhttp3 的差异：

1. **SNI 缺失**：Android 4.4 原生 `HttpsURLConnection` 不发送 SNI；宿主 okhttp3 3.12 的 `AndroidPlatform.configureTlsExtensions` 通过反射 `setHostname(String)` 为 `org.apache.harmony.xnet.provider.jsse.OpenSSLSocketImpl` 补 SNI。0038 在 `SSLCompat.upgradeTLS` 中反射调用 `setHostname` 与 `setUseSessionTickets(true)`。
2. **加密套件白名单过窄**：0037 沿用的 `allowedCiphers` 列表漏了 `TLS_ECDHE_RSA_WITH_AES_256_GCM_SHA384`（且 `TLS_ECHDE_RSA_WITH_AES_128_GCM_SHA256` 拼写错误），4.4 默认 enabled cipher 偏旧，可能与服务端无交集。0038 改为启用设备 `getSupportedCipherSuites()` 中全部 `TLS_*` 套件（排除 `EMPTY_RENEGOTIATION` SCSV）。

诊断同时落地：`SSLCompat` 记录初始化协议/套件数、每个 socket 的 host 与协商协议、`upgradeTLS` 异常堆栈；`JarDexClassLoader` 首次子优先命中类名去重打印；`App.onCreate` 提前 `LogFile.init(this)` 并在后台对比原生 `HttpsURLConnection` 与宿主 `OkHttp.string` 对 `https://frodo.douban.com/api/v2/movie/hot_gaia` 的返回码/异常（`SSLProbe`），把此前被爬虫 catch 吞掉的网络异常暴露到 `/sdcard/oktv/oktv-debug.log`。

## 四十二、0039：BouncyCastle BCTLS 补齐 TLS1.2 GCM 套件（5 个文件，修改 5）

0038 诊断版真机日志（`oktv-debug.log`，12-27 11:38–11:39）首次暴露了被爬虫吞掉的异常：`SSLProbe HttpsURLConnection failed` 与 `E/OkHttp: string failed` **同时**报 `javax.net.ssl.SSLHandshakeException: ... error:14077410:SSL routines:SSL23_GET_SERVER_HELLO:sslv3 alert handshake failure`，且 `SSLCompat: init protocols=[TLSv1, TLSv1.1, TLSv1.2] ciphers=34`、`SSLCompat: socket host=frodo.douban.com` 说明子优先类加载器（0037）、TLS1.1/1.2 启用（0037）、SNI 反射与全量 cipher（0038）均已生效。

逐套件实测 `frodo.douban.com` 发现服务端**只接受** `ECDHE-RSA-AES256-GCM-SHA384` 与 `ECDHE-RSA-AES128-GCM-SHA256`（TLS1.0/1.1 与全部 CBC 套件均被服务端 `alert handshake failure` 拒绝）。而 Android 官方 `SSLSocket` 文档表明确：GCM / SHA256 / SHA384 套件从 **API 20+** 才支持，API 19 系统栈只有 CBC/SHA1 → **与服务端在 TLS 层无 cipher 交集**，任何只调 `setEnabledProtocols`/`setEnabledCipherSuites` 的修复都不可能成功。

0039 通过 Gradle 依赖捆绑 `org.bouncycastle:bcprov-jdk15on:1.68` + `bctls-jdk15on:1.68`（纯 Java JSSE，API 19 兼容），`SSLCompat` 优先用 `new BouncyCastleJsseProvider(new BouncyCastleProvider())` 构造 `BCJSSE` 的 `SSLContext`（直接传 BC 实例，绕开 4.4 系统自带旧版 `"BC"` provider 名称冲突），设为 `HttpsURLConnection` 默认工厂并供宿主 okhttp3 `sslSocketFactory` 使用；失败时回退系统栈。同时在 `app/build.gradle` 排除 `smbj` 传递的 `bcprov-jdk18on`（Java 8 字节码，与 1.68 重复类冲突），proguard 保留 `org.bouncycastle.**` 防止 R8 按算法名反射裁剪，`SSLProbe` 日志补 `provider` 与 `cipher` 输出。

## 四十四、0040：4.4 播放界面全屏白边与 4K 流畅度（4 个文件，修改 4）

0039 真机日志确认列表已恢复（`SSLProbe provider=BCJSSE cipher=TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256`，多个站点返回非空 `list`）。用户反馈的遗留问题为：播放界面**上、右、下三面有白边，只有左边贴齐**，以及 4K 源播放略微卡顿。

- **白边根因**：`app/src/leanback/res/values/styles.xml` 的 `BaseTheme` 同时开启 `windowFullscreen=true`、`windowTranslucentStatus=true`、`windowTranslucentNavigation=true`，再叠加 `Util.hideSystemUI` 的沉浸标志；在 Android 4.4（API 19）上半透明系统栏与沉浸模式冲突，状态栏与横屏导航/底部区域占据屏幕，窗口内容仅左侧贴齐，其他三面露出系统浅色背景。0040 关闭半透明系统栏、设置黑色窗口背景，`VideoActivity` 对 API 19 主动清除 `FLAG_TRANSLUCENT_STATUS/NAVIGATION` 并置 `FLAG_FULLSCREEN`，进入全屏时视频按 `RESIZE_MODE_ZOOM` 铺满，退出全屏恢复用户比例设置。
- **4K 卡顿**：4.4 上所有 HTTPS 视频分片必须经 BCTLS 纯 Java JSSE 解密（系统栈无 GCM 套件，无法回退原生）；ARMv7 无 AES 硬件加速，AES-GCM 开销高。0040 将 ChaCha20-Poly1305 套件前置（实测 `frodo.douban.com` 与 `svip.tyghyj.com` 均支持），并在 API < 21 下把 ExoPlayer `DefaultLoadControl` 调为 25s/60s 缓冲、4s 起播、8s 重缓冲恢复、96 MB 目标并按时间优先，吸收网络与解密抖动。

## 四十五、0041：播放器白色焦点边框与 4.4 全屏视口修复（3 个文件，修改 3）

0040 真机日志确认播放白边仍在。逐项排查播放界面后发现 0040 只处理了系统栏与窗口背景，漏掉了播放视图自身的白色边框与全屏缩放覆盖：

- **白色边框根因（用户猜测正确）**：`app/src/leanback/res/layout/activity_video.xml` 中 `@+id/video` 带 `android:foreground="@drawable/selector_video"`，`selector_video` 在聚焦时绘制 `shape_video_focused`（1.5dp 白色描边）。`FrameLayout#setForeground(Drawable)` 是 API 23 新增方法，`VideoActivity.setVideoForeground(null)` 在 API 19 上直接跳过；但 XML `android:foreground` 在 API 19 仍生效，进入全屏时 `mBinding.video.requestFocus()` 触发白色描边且无法清除。0041 从 XML 移除该属性，改由 `VideoActivity.initView()` 仅在 API 23+ 动态设置，API 19 彻底不绘制这圈白边。
- **视口与缩放覆盖**：`BaseActivity.refreshWall()` 会在 `setContentView` 时把窗口背景覆盖为用户壁纸，`Util.hideSystemUI()` 的 `LAYOUT_STABLE`/`LAYOUT_HIDE_NAVIGATION` 又在 `onWindowFocusChanged` 中反复重设，4.4 上会让内容视口预留系统栏区域；同时 `checkHistory()` 在播放初始化时调用 `setScale(getScale())`（默认 0=FIT），把 0040 的 `RESIZE_MODE_ZOOM` 覆盖回 FIT。0041 在 `applyKitkatFullscreen()` 中把窗口背景置黑、关闭 `fitSystemWindows`、API 19 使用不含布局预留标志的沉浸集合并输出 `KitkatUI` 诊断日志（flags/sysUi/decor/video/resize）；`setScale()` 统一在 API 19 全屏且默认比例时强制 `RESIZE_MODE_ZOOM`，`enterFullscreen()` 在 `setFullscreen(true)` 之后调用 `setScale(getScale())` 防止被覆盖。
- **空列表与 VerifyError 的真实归因（同批日志）**：最新日志 13:40 全站搜索「悲惨世界」中，8 个站点返回非空结果、25 个站点由源站直接返回 `{"list":[]}`（如 `新6V: {"msg":"搜索没有命中：悲惨世界","list":[]}`、`大米星球: {"msg":"short body (0 bytes) from https://dmyy22.com","list":[]}`），另有 10 个网盘/聚合类爬虫（`MiaoKan4K`、`YeZi`、`HuaJuanPan`、`KuaiYingPan`、`WanOuPan`、`OuGePan`、`HuBanPan`、`MuOuPan`、`DuoDuoPan`、`WangPanJuHe`）在 Dalvik 上实例化抛 `VerifyError`。这些是源站接口与加固 jar 自身的 4.4 兼容性问题，并非 TLS 失败：同批日志 `SSLProbe provider=BCJSSE cipher=TLS_ECDHE_RSA_WITH_CHACHA20_POLY1305_SHA256`、`OkHttp len=181 provider=BCJSSE`，且切换 `cy_tiantang` 首页/分类页均正常返回 21 条数据。

## 四十六、0042：0041 详情/剧集页整页变黑修复（2 个文件，修改 2）

0041 真机日志（`oktv-debug-0042.log`，含 5 条 `D/KitkatUI` 证明为 0041 构建）中，首页与搜索正常、进入详情页（14:40:32 罗摩衍那：传奇崛起、14:46:25 功夫）后详情接口均返回数据，但用户看到「整个剧集界面都黑了」。逐行核对 0041 改动并用 AOSP `kitkat-release` 源码验证后定位：

- **根因：`applyKitkatFullscreen()` 在 `initView()` 就把窗口背景置黑**。`BaseActivity.setContentView()` 会调用 `refreshWall()` 把窗口背景设为壁纸，而 `activity_video.xml` 根布局 `ProgressLayout` 及其子视图均无背景色，**详情/剧集页的整页背景一直就是这层窗口壁纸**；0041 在 `initView()` 里 `getWindow().setBackgroundDrawableResource(android.R.color.black)` 直接把壁纸替换成纯黑——而详情页本身是「透明底 + 白色文字 + 选集」，于是整页只剩黑色（首页/搜索页不经 `applyKitkatFullscreen()`，所以首页正常）。
- **`setFitsSystemWindows(false)` 无实际作用**：0041 对 `DecorView` 与 `ProgressLayout` 调用它想「避免预留系统栏区域」，但 AOSP 4.4 `View#setFitsSystemWindows` 仅翻转 `FITS_SYSTEM_WINDOWS` 标志位（`setFlags` 内无任何布局/可见性副作用，只在 `fitSystemWindows` 里读写 padding），既不影响白边，反而在定制 4.4 ROM 上存在未知副作用风险。0042 直接移除这两处调用。
- **`exitFullscreen()` 时序 bug**：0041 的 `setScale()` 在 API 19 全屏且 `scale==0` 时强制 `RESIZE_MODE_ZOOM`，而 `exitFullscreen()` 中 `setScale(getScale())` 排在 `setFullscreen(false)` 之前，退出瞬间 `isFullscreen()` 仍为 `true`，小窗也被设成 ZOOM（会裁切小窗画面）。0042 把 `setFullscreen(false)` 提前到 `setScale(getScale())` 之前。
- **0042 实现**：新增 `applyKitkatWindowBackground(boolean fullscreen)`——仅 4.4 全屏播放时把窗口背景置黑（遮住残余浅色缝隙），退出全屏调用 `BaseActivity.refreshWall()`（改为 `protected`）恢复壁纸；`initView()` 不再改窗口背景，详情/剧集页恢复 0040 之前的壁纸背景。`KitkatUI` 诊断扩展为 `apply/initPost/detail/empty/full/exit` 六个时机，记录 `full/flags/sysUi/decor/pad(DecorView 内边距)/bg(窗口背景类型)/pl(ProgressLayout 尺寸+可见性+透明度)/state(C/E/P)/video/scale/resize/name/scroll/flag/ep/epN`，若后续仍异常可从日志直接区分「背景被置黑」「内容被隐藏/尺寸为 0」「内容被遮挡」。

---

## 四十七、0043：豆瓣等加固 jar 站点列表时有时无 / 重载后全空修复（2 个文件，修改 2）

用户反馈「douban 搜索这个里面其它页面，偶尔刷出前面两个列表，后面的刷不出，重启应用后前两个也刷不出」，随附 `oktv-debug-0043.log`（788,919 B / 4,908 行，27 个 session，`pkg=com.ok sdk=19 release=4.4.2`，含 0042 `KitkatUI` 日志，确认为 0042 构建）。日志显示 0042 修复在真机生效（进入详情/全屏/退出背景切换正常），豆瓣空列表为长期既有问题（历史日志中 `SSLCompat` socket 计数 0038=0 → 0039=20 → 0041=49 → 0042=135 → 0043=8），不是 0040–0042 回归；`frodo.douban.com` 本地直连可达（HTTP 400 = 缺 apiKey，正常），排除 TLS/BCJSSE、DNS、IP 限流。

逐行核对 `JarLoader.java` / `SiteViewModel.java` 后定位两条失效路径：

- **路径一：一个加固 spider 失败连带打掉整个 jar 站点**。`JarLoader.getSpider()` 失败时调用 `resetLoader(jaKey)`，而它 `loaders.remove(jaKey)` 并遍历 `spiders` 把以 `jaKey` 为前缀的**全部** spider 实例 destroy 移除。全网搜索 93 站中约 10 个加固 spider（`MiaoKan4K`/`YeZi`/`HuaJuanPan`/`KuaiYingPan`/`DuoDuoPan`/`OuGePan`/`MuOuPan`/`WangPanJuHe` 等）在 4.4 上 `java.lang.VerifyError` → 每次 `getSpider failed`/`retry failed` 都清空整个 jar 的 loader 与实例，连带打掉原本正常的 `DoubanSearch`；实例被重建后，np.protect 加固壳在旧进程里二次初始化静默失败，后续请求在加固壳内被直接吞掉——没有 `SSLCompat socket provider=` 日志、固定 ~2838 ms 返回 `list=0`，即「偶尔刷出前两个、后面刷不出」。
- **路径二：配置重载重建加固壳**。`VodConfig.clear()` → `BaseLoader.get().clear()` → `jarLoader.clear()` 清掉 `loaders` → `parseJar` 新建 `JarDexClassLoader` → 同进程内 np.protect 解密二次初始化失败 → 首页/分类 `list=0`（重启应用后前两个也刷不出）。
- **0043 实现**：① `getSpider()` 失败只调用新增的 `resetSpider(jaKey, key)`（只 destroy + remove 该 `spKey = jaKey + key` 对应实例，其他站点实例与类加载器保持不动），并记录 `getSpider retry ok key=... api=...`；删除 `resetLoader`。② `JarLoader.clear()` 只销毁 spider 并清空实例缓存，保留已加载的 `DexClassLoader`、proxy 方法与尺寸记录，`parseJar()` 检测到 `loaders` 已有该 key 时直接返回复用。③ `SiteViewModel` 的 `loadHome`/`categoryContent`/`detailContent`/`searchContent` 的 type==3 分支在结果为空时记录原始返回长度与头部（`home empty raw len=`、`category empty`、`detail empty`、`search empty`），便于区分「加固壳静默失败」与「站点本身无内容」。

---

## 四十八、0044：同进程重开列表消失修复——保留并复用已成功创建的加固 spider 实例（2 个文件，修改 2）

用户反馈「第一次打开 app 可以有列表，再次打开就没了」，随附 `oktv-debug-0044.log`（含 0043 `KitkatUI` 与 `JarLoader`/`SiteViewModel` 诊断，确认为 0043 构建）。逐行核对同一日志内两次会话：

- **冷启动成功**：`App: onCreate` 后 `19:56:06.681 spider ok key=cy_douban_search api=csp_DoubanSearch class=com.github.catvod.spider.DoubanSearch`，紧接着 `19:56:06.890 D/SSLCompat: socket provider=BCJSSE class=ProvSSLSocketWrap host=frodo.douban.com protocols=[TLSv1.2, TLSv1.1, TLSv1]`，`19:56:08.119 D/SiteViewModel: done in 1782ms list=20 types=7`——请求发出、TLS 建连、列表正常。
- **同进程重开失败**：播放后 `19:59:22.070 D/KitkatUI: [exit]`（两次返回退出 `HomeActivity`，进程未退出）→ `19:59:28.655 D/Server: started port=9978`（**无 `App: onCreate`**）→ `19:59:28.670 D/VodConfig: loadConfig url=file://tvbox/api.json`（`HomeActivity.onDestroy()` 里 `VodConfig.get().clear()` → `BaseLoader.get().clear()` → `jarLoader.clear()` 已清空全部 spider 实例）→ `19:59:29.054 D/JarLoader: spider ok key=cy_douban_search`（对已加载的 jar 再次 `newInstance()+init()` 成功）→ **整段会话无任何 `SSLCompat: socket` 日志** → `19:59:35.127 D/SiteViewModel: home empty raw len=14908/0 spider=com.github.catvod.spider.DoubanSearch` / `19:59:35.128 done in 6078ms list=0 types=7`；分类 `19:59:43.079 category empty tid=tv_hot page=1 raw len=0` / `done in 2846ms list=0 types=0`（与 `get()` 重试 2 次、每次 `Thread.sleep(1000L)` 的耗时吻合）。
- **根因**：0043 已让 `clear()` 保留 `DexClassLoader`，但仍在每次 `clear()` 时 `destroy()+移除` 全部 spider 实例，重开后又重新 `newInstance()+init()`。对 np.protect 加固 spider（`DoubanSearch`）而言，同进程内同一个类加载器下**二次 `newInstance+init` 得到的加固实例**其网络请求在到达 TLS 层之前就静默失败（`request()` 中 `URL.openConnection()` 返回后连 `SSLCompat.createSocket` 都未进入，`get()` 两次尝试各 `sleep 1s` 后抛异常被外层 catch 吞掉），静态解密仍正常（`homeContent` 返回 14908 字节 class/filters），所以表现为「第一次打开有列表，再次打开就没了」。
- **0044 实现**：① `JarLoader` 新增 `ConcurrentHashMap<String,String> exts` 记录每个 `spKey = md5(jar)+key` 的站点 `ext`；`clear()` 不再销毁/清空 `spiders`（仅 `setLastError(null)`），保留 `DexClassLoader`、proxy 方法与尺寸记录（0043 行为不变）。② `createSpider()` 命中缓存且 `ext` 与类名未变时直接 `spider reuse key=...` 返回原实例；仅在站点 `ext`/`api` 变化（`spider changed key=... rebuild`）时 `destroy()` 旧实例并重建；`resetSpider()` 同步移除 `exts` 记录。③ `SSLCompat.createSocket(Socket/`host,port`)` 加 try/catch，失败时打 `createSocket failed provider=... factory=... host=... port=... autoClose=...` 后再抛出，便于复现日志区分「TLS 工厂建 socket 失败」与「请求在到达 TLS 前静默失败」（后者仍无任何 `SSLCompat` 日志）。
- **验证**：三端 release 打包签名/badging/dex 字符串核验通过；`ok_tv_kitkat/deliver/` 三端 APK 与 `SHA256SUMS.txt` 已替换（`leanback` 31,173,409 B `7b662926…`、`mobile` 43,044,994 B `6f5ff6eb…`、`leanbackPy` 42,997,959 B `42f2c267…`）。真机复测重点看重开后 `JarLoader: spider reuse key=cy_douban_search`、`SSLCompat: socket provider=BCJSSE ... host=frodo.douban.com` 应重新出现；若仍无 `SSLCompat: socket`，说明失败发生在加固壳内部而非 TLS 层，可再考虑「退出即结束进程（保证每次冷启动）」的兜底方案。

---

## 四十九、0045：电视端 EXO 1080p 直播卡顿（IJK 不卡）与 EPG 设置无效修复（11 个文件，新增 1 修改 10）

用户反馈「电视端用 exo 播放器 1080p 的直播卡顿，用 ljk 不卡，并且设置里 epg 配置无效，手机端 egp 可以用」，随附 `oktv-debug-0045.log`（1,030,192 B / 6,071 行，34 个 session，`sdk=19 release=4.4.2 model=KerryBox` `pkg=com.ok`，含 0044 `spider reuse` 日志确认 0044 生效）。

- **EPG 电视端无效 / 手机端可用**：日志中播放期间仅两次 `epg.zsdc.eu.org` TLS socket（`12-28 13:01:06.074`、`13:02:48.091`），中间 `13:02:14.789` 用户已返回点播页（豆瓣 spider reuse）；`EpgParser` 原先只有 `android.util.Log`（TAG `EpgParser`）与静默 catch，**完全不写 `LogFile`**，故 `oktv-debug.log` 无任何 EPG 诊断。定位三条原因：① EPG 下载/解析挂在 `LiveViewModel.executor4`（`newFixedThreadPool(2)`，每次 `getXml` 先 `shutdownNow()` 旧的，`onCleared()` 对 4 个线程池全部 `shutdownNow()`）——退出直播页或重复 `getXml` 即把 8MB 下载/解压/解析打断（`EpgParser.download` 循环检查 `Thread.isInterrupted()` → `call.cancel()` 抛 `InterruptedIOException`；`loadXml` finally 清临时文件不留缓存），4.4 电视上永远拿不到 EPG；② `Live.getEpgFallback()` 原逻辑「直播源自带 `epg` 优先，空才回退 `Setting.getEpg()`」——源 m3u 带 `url-tvg`/`x-tvg-url` 时用户设置被完全忽略，且 `Live.getEpgXml()` 中 `fallback = getEpg().isEmpty()` 会把用户填的不含 `xml`/`gz` 的地址过滤掉；③ `DOWNLOAD_DELAY` 3 秒加上 788 KB gzip→8.2 MB XML 解压（137 频道 + 38,057 条 programme）与 4.4 上的 slow simple-xml 解析，耗时远超用户停留时间。
- **EXO 1080p 直播卡顿**：`ExoUtil.buildTrackSelector()` 原全局 `setForceHighestSupportedBitrate(true)`（javap 确认 `DefaultTrackSelector$VideoTrackInfo.evaluateSelectionEligibility` 在 true 时返回 1 参与「最高码率」、false 返回 2），多码率 HLS 直播被锁在最高档、忽略带宽估计；4.4 上媒体分片经 `OkHttpDataSource` + BCJSSE 纯 Java TLS，吞吐低于 IJK 的 native FFmpeg，易持续缓冲；`buildLoadControl()` 直播沿用 `25000/60000/4000/8000`（起播 4s、重缓冲后要等 8s 才恢复）；`OkHttpDataSource.Factory(OkHttp.client())` 沿用 30s 读超时（4.4 上 1080p 分片解密慢易触发读超时重试）；此外无任何播放诊断日志。
- **0045 实现**：① `ExoUtil`：`buildLoadControl(boolean live)` / `buildTrackSelector(boolean live)` 新增直播分支——直播 `setBufferDurationsMs(25000, 60000, 2000, 4000)` + 96MB + 时间优先，不设 `setForceHighestSupportedBitrate`；`getMediaItem(..., live)` 直播时加 `LiveConfiguration`（min 5000 / max 60000）。② `MediaSourceFactory`：数据源 `OkHttp.client().newBuilder()` 连接 15s / 读 60s / 写 15s。③ 新增 `ExoDiag`（`AnalyticsListener`，15s 限频写 `LogFile`：`video fmt` / `decoder name` / `dropped` / `bandwidth` / `load done` / `player error` / `loading`），`Players.initExo` 挂载并新增 `live` 字段与 `setLive(boolean)`，`setMediaSource` 透传 `live`；两端 `LiveActivity` 在 `Players.create(this)` 后 `mPlayers.setLive(true)`。④ EPG：`EpgParser` 新增进程级单线程 `EXECUTOR`（线程名 `epg-loader`、daemon）+ `PENDING`/`WAITERS` 去重合并回调的 `startAsync(Live, Listener)`；`start(Live)` 增加 `allBound(live, today)` 当天已绑定跳过、`start live=... sourceEpg=... settingEpg=... custom=... urls=N date=...` 诊断与每 url 失败日志；`start`/`loadXml`/`cacheXml`/`download` 全链路补 `LogFile`（`download start/done`、`gzip done`、`parsed channels=... programmes=... elapsed=`、`cache hit/parsed/invalid`、`start done ... bound=`）；`DOWNLOAD_DELAY` 3s→0（保留常量名以兼容工作流 0011 校验）。⑤ `LiveViewModel.getXml` 改为 `EpgParser.startAsync(...)`，不再被自身线程池中断；`getEpg` 补空 url 保护与绑定结果日志。⑥ `Setting.hasCustomEpg()` 区分「未保存」与「清空保存」，`Live.getEpgFallback()` 改为用户显式配置优先；`Setting.putEpg` 记录 `putEpg value=... custom=...`。⑦ `LogFile` 新增 `i(String, String)`（INFO 级别，写 `I/`）。

---

## 五十一、0046：电视端外部文本注入——广播直接把文本写进当前输入框（9 个文件，新增 2 修改 7）

需求：电视端要能被其它应用把一段文本「打进」当前输入框，并且每次都整段替换原有内容（不是追加）。

- **接口**：新增 `com.fongmi.android.tv.receiver.TextInputReceiver`，在 `app/src/leanback/AndroidManifest.xml` 以
  `android:exported="true"` 注册，`intent-filter` 同时声明两个 action——固定 action `com.fongmi.android.tv.text`
  （外部应用可直接硬编码、不受包名变化影响）与 `${applicationId}.text`（按包名定向发送，当前为 `com.ok.text`）。
  文本依次从 extra `text` / `value` / `content` / `Intent.EXTRA_TEXT` 读取，空文本直接忽略并记日志。
- **目标输入框定位**（`utils/TextInput`）：电视端没有软键盘，`InputMethodManager` 无法判断「当前输入框」，
  因此改为按窗口登记 root：`BaseActivity.setContentView()` 登记 Activity 的 decorView，
  `BaseDialog.setOnShowListener` 与 EPG / UA / 代理 / 接口四个 `MaterialAlertDialog` 的 `initDialog()` 登记对话框 decorView，
  每个 root 挂 `ViewTreeObserver.OnGlobalFocusChangeListener` 记住最近获得焦点的 `EditText`。
  收到文本时依次尝试：① 拥有窗口焦点（`hasWindowFocus()`）的窗口里持有焦点的输入框；② 该窗口里唯一可见可用的输入框
  （焦点停在按钮上时也能用）；③ 最近获得过焦点且仍持有焦点的输入框；④ 任一登记窗口里唯一可见的输入框。
- **整段替换**：`editText.setText(value)` 一次替换全部内容（只触发一次 `TextWatcher`，不会像逐字插入那样反复触发搜索建议），
  随后 `setSelection(length())` 把光标放到末尾。单行输入框（`inputType` 不含 `TYPE_TEXT_FLAG_MULTI_LINE`）会把
  `\n` / `\r` 折成空格，避免多行文本被单行控件丢弃；单次注入上限 8 KB，超出截断并记日志。
- **暂存与自动填入**：收到文本时若没有任何可用输入框（例如还在首页、搜索页尚未打开），先暂存 5 分钟；
  `BaseActivity.onResume()` 与任一输入框的焦点变化都会尝试填入，因此「先广播、再进搜索页」也能生效，超时自动丢弃。
- **日志**：`TextInput: attach/watch/focus/replace/apply pending`、`TextInputReceiver: action=... len=... ok=...`
  全部走 `LogFile`，在 `oktv-debug.log` 里可确认文本是否命中、命中哪个输入框（`id=` / `hint=`）以及是否被截断。
- **边界**：只有电视端（`leanback` / `leanbackPy`）注册该接收器，手机端不注册；接收器 `exported` 且无权限保护，
  同机任意应用都可注入文本（这是需求本身要求的能力，介意可自行加 `android:permission` 做签名级限制）。

## 五十二、0047：EPG 解析提速——XMLTV 流式解析 + 解析索引缓存 + 时间格式复用（2 个文件，修改 2）

现象：0045/0046 之后 EPG 能正常加载，但 `oktv-debug.log` 里每次解析 7MB XMLTV 要 79 秒
（`EpgParser: parsed channels=122 programmes=122 elapsed=79202ms`），且当天 app 重启后 `cache hit` 仍要完整重解析一遍。

- **根因**：`parseXmlData` 走 `new Persister().read(Tv.class, root, false)`，simple-xml 靠反射 + 注解把 3.8 万条
  `<programme>` 逐节点映射成对象，在 4.4 电视上要 79 秒；另外每条节目还要 `new` 4 个 `SimpleDateFormat`
  （`parseTime` 开始/结束各 1 个、`formatTime` 开始/结束各 1 个），3.8 万条就是 15 万个格式化器实例。
- **流式解析**：`parseXmlData` 改用 `XmlPullParserFactory.newInstance().newPullParser()`（Android 内置 KXmlParser）
  流式遍历根 `<tv>`，只读 `<channel>` 的 `id` / `<icon src>` / `<display-name>` 与 `<programme>` 的
  `start` / `stop` / `channel` / `<title>`；`<title>` 有多个时逐个记录、取值取第一个非空（与 simple-xml 行为一致），
  `desc` / `category` / 其它未知元素用 `skipElement` 直接跳过、不建对象；`Tv` 只新增
  `addChannel/addProgramme/addDisplayName/addTitle/setId/setSrc/setText/...` 这些流式填充用的 setter，
  原有的 simple-xml 注解保留不删（其它类仍在用 simple-xml）。
- **解析索引**：`cacheXml` 解析完把 `XmlData` 用 `DataOutputStream` 写成紧凑二进制索引 `xxx.xml.idx`
  （通道定义 + 节目定义）；`loadXml` 当天缓存命中先 `readIndex`，命中即返回（日志 `cache parsed ... source=index`），
  索引缺失 / 比 xml 旧 / 损坏都回退解析 XML（`source=xml`）并补写索引；读写失败只记日志不回滚已有结果。
  解析被中断时每 4096 个事件检查一次线程中断（`checkInterrupted`），与 0045 的取消语义一致。
- **时间格式复用**：`SimpleDateFormat` 按「pattern + 时区 + lenient」放进
  `ThreadLocal<Map<String, SimpleDateFormat>>` 在线程内复用，`formatTime` / `parseTime` 都走它；
  仍按线程各存一份（`SimpleDateFormat` 本身不是线程安全的）。
- **等价性与耗时**：离线用 7MB 样本（137 个 channel 定义 / 124 个唯一频道 / 38327 条节目）对比新旧解析器——
  `ids` 顺序、每个 channel 的 id/icon/display-name、每条 programme 的 start/stop/channel/title 全等；
  桌面基准：解析 2439ms → 348ms（约 7 倍），时间解析 + 格式化 994ms → 261ms（约 4 倍）。
  4.4 电视实际耗时以日志 `parsed ... elapsed=` / `cache parsed ... source=index elapsed=` 为准。
- **日志**：`parsed channels=... programmes=... elapsed=`、`cache parsed ... source=index|xml elapsed=`、
  `index written file=... size=`、`index read failed` / `index write failed`。
- **边界**：索引只是解析结果缓存，删掉 `.idx` 会回退解析 XML（慢但结果一致）；`.idx` 的字符串用 `writeUTF`，
  单个字符串超过 65535 字节会让索引写入失败（回退 XML 解析，不影响结果）；索引与 xml 同目录（`cache/epg/`），
  按 `idx.mtime >= xml.mtime` 判新旧，当天 xml 换新后旧索引自动失效。

## 五十三、0048：外部可直接打开的两个固定源点播页——听歌页 / 短剧页（15 个文件，新增 5 修改 10）

需求：像直播页（0045 的 `LiveActivity`，`exported=true`）那样，外部应用可以直接打开两个页面，
这两个页面与点播完全一样（同一个接口、同一套 UI 与播放链路），只是各自固定使用接口 `sites` 里指定的一个源，
例如听歌源、短剧源。

- **复用点播接口**：没有新增任何接口地址或配置类型；两个页面分别继承电视端 `HomeActivity` / 手机端 `MainActivity`，
  接口加载、分类、筛选、推荐、详情、播放全部沿用点播链路。新增 `PortalSite`（`api/config`）统一管理两个槽位
  `SLOT_MUSIC` / `SLOT_DRAMA` 与本地配置键 `portal_music_site` / `portal_drama_site`。
- **设置里分别选源**：电视端「设置 → 自定义」、手机端「设置 → 自定义」各新增「听歌页源」「短剧页源」两项，
  点击弹出接口 `sites` 单选列表（首项「未设置（跟随默认）」），保存站点 key 到 `Prefers`；显示当前源名，
  若源已不在当前接口则标注「源不在当前接口」。
- **固定源生效**：`HomeActivity` / `MainActivity` 在 `VodConfig.load` 成功回调末尾增加 `onConfigLoaded()` 钩子；
  `MusicActivity` / `ShortDramaActivity` 覆写它调用 `PortalSite.apply(slot)`，通过 `VodConfig.get().setHomeTemp(site)`
  内存级临时切换首页站点（不写回接口配置），随后 `RefreshEvent.video()` 触发原点播首页加载逻辑，按该源展示内容。
  页面退出时两端 `onDestroy` 都会 `VodConfig.get().clear()`，自动恢复默认首页配置。
- **外部打开方式**：两端 manifest 均声明 `exported="true"` + `launchMode="singleTop"` + intent-filter：
  - 听歌页：`com.fongmi.android.tv.music` / `${applicationId}.music` → `MusicActivity`
  - 短剧页：`com.fongmi.android.tv.drama` / `${applicationId}.drama` → `ShortDramaActivity`
  命名沿用 0046 的 `com.fongmi.android.tv.text` 风格，外部按 action 发送即可，不依赖具体包名。
- **防止误改默认首页**：两个页面里屏蔽了站点切换（电视端覆写 `HomeActivity.setSite`，手机端 `VodFragment.setSite`
  判断当前 Activity），点按提示「此页面固定使用指定源，不可切换」；音频/短剧源所需权限与普通点播一致。
- **未配置 / 源失效**：槽位未设置或所选 key 不在当前接口 `sites` 中时，`PortalSite.apply` 记录
  `PortalSite: apply miss slot=... key=... sites=...` 并回退默认首页；key 非空时提示
  「固定源 %s 不在当前接口中，已回退默认首页」。

## 五十四、0049：直播接口末尾追加「直播(导入)」源——导入本地 txt / m3u8 作为补充（13 个文件，新增 1 修改 12）

需求：直播接口里原有「直播1」「直播2」等源之外，末尾再固定追加一个「直播(导入)」源，
用来导入其它 txt 或 m3u8 文件，与接口原有源并列，作为补充。

- **接口末尾追加源**：`LiveConfig` 在 `initLive`（JSON `lives`）与 `parseText`（纯文本直播接口）解析完原有源之后，
  调用 `LiveImport.append(this)` 把名为 `直播(导入)` 的 `Live` 追加到 `lives` 列表最后；若已存在同名项则原地更新路径
  （`Live` 新增 `setUrl`），保持 `home` 引用和选中状态稳定，不重复追加。`LiveAdapter` 直接引用 `LiveConfig.getLives()`，
  因此直播源选择弹窗最后一项即为「直播(导入)」，可像普通直播源一样选中、收藏、开机自启。
- **导入文件格式**：导入内容统一保存到 `/sdcard/tvbox/live_import.txt`（UTF-8），
  `LiveImport.append` 给该 Live 设置 `url = file:/sdcard/tvbox/live_import.txt`；`LiveParser.start` 走
  `getText` → `Path.read` → `LiveParser.text`，按内容自动识别 m3u8（`#EXTM3U` / `#EXTINF`）或 txt（`#genre#`）格式，
  复用频道号、分组、tvg-logo、EPG URL、ua、header、drm、catchup 等全部既有解析能力。
- **导入入口**：电视端与手机端 `dialog_live.xml` 在直播源列表下方新增「导入 txt / m3u8」按钮，
  点击调 `FileChooser` 选文件；`LiveActivity` / `SettingActivity` / `SettingFragment` 将 `onActivityResult`
  转发给 `LiveDialog.onActivityResult`，`LiveImport.readUri` 通过 `ContentResolver.openInputStream` 读取文本
  （兼容 file / content / DocumentsContract），再 `LiveImport.importText` 写文件并立即 `LiveParser.text` 解析分组，
  成功后自动 `callback.setLive` 选中「直播(导入)」源。`FileChooser` 同步增加 `from(Activity)` 重载，使直播源弹窗这类非 Fragment 宿主也能发起文件选择并在宿主 `onActivityResult` 收回结果。
- **重启后保留**：文件落在 `/sdcard/tvbox/live_import.txt`，下次启动 `LiveConfig` 解析完接口后
  `LiveImport.reload` 自动重新加载该文件的分组；若上次退出时选中的是「直播(导入)」，`config.getHome()`
  匹配同名 Live 会自动恢复选中。
- **日志**：`LiveImport: append name=直播(导入) url=... total=...`、`import ok file=... len=... groups=...`、
  `reload groups=... len=...`、`readUri failed` / `write failed`。

## 五十五、0050：直播导入支持网络 URL 与本地 m3u 文件（8 个文件，修改 8）

需求：0049 的「直播(导入)」源已支持本地 txt / m3u8，现补充网络 URL 导入，并显式支持本地 `.m3u` 文件。

- **网络导入**：电视端与手机端直播源弹窗在「本地导入 txt / m3u / m3u8」旁新增「网络导入 URL」按钮，点击弹出地址输入框（`http://` 或 `https://` 开头的 txt / m3u / m3u8 链接），确认后由 `LiveImport.importUrl` 在后台线程通过 `OkHttp.string` 下载；下载为空/失败时提示「读取导入源失败」并记日志 `LiveImport: importUrl start/empty/invalid url=...`，成功则复用 `importText` 写入 `/sdcard/tvbox/live_import.txt`、即时解析分组并回调主线程自动选中「直播(导入)」源。URL 输入框同样登记到 0046 的 `TextInput.watch`，外部广播可直接注入链接。
- **本地 m3u 文件**：`FileChooser.showLiveSource()` 显式列出 `text/plain`、`application/vnd.apple.mpegurl`、`audio/x-mpegurl`、`audio/mpegurl`、`application/x-mpegURL` 并保留 `*/*` 兜底，避免部分文件管理器按 MIME 过滤掉 `.m3u`；`LiveImport.readUri` 兼容 file / content / DocumentsContract 并记录 `readUri ok ... len=`，`importText` 去除 UTF-8 BOM。
- **解析器兼容**：`LiveParser.text` 的 m3u 判定从仅 `#EXTM3U` 放宽为 `#EXTM3U` 或 `#EXTINF`，兼容不带头部的 `.m3u`；`m3u()` 的播放行不再要求 `://`，兼容相对路径或本地文件路径的 `.m3u` 节目行。
- **与原有源的关系**：仍是同一个「直播(导入)」源、同一个 `/sdcard/tvbox/live_import.txt`，网络导入与本地导入互相替换（不混拼），不会影响接口原有「直播1 / 直播2」源，也不会写回直播接口配置。

## 五十六、0051：新增「直播(订阅)」源——保存网络地址，每次打开直播后台自动更新列表（8 个文件，新增 1 修改 7）

需求：把 0050 的一次性「网络导入 URL」改为订阅模式——新增一个「直播(订阅)」源，添加网络地址后，每次打开直播时后台自动更新列表。

- **源位置**：`LiveConfig` 在 `parseText`（纯文本直播接口）与 `initLive`（JSON `lives`）解析完原有源后，先 `LiveImport.append` 追加「直播(导入)」，再 `LiveSubscribe.append` 追加「直播(订阅)」，因此直播源列表末尾顺序为「原有直播源… → 直播(导入) → 直播(订阅)」；同名已存在时原地更新路径，不重复追加，`LiveAdapter` 可直接选中、收藏、开机自启。
- **订阅地址**：新增 `LiveSubscribe.java`，网络地址保存在 `Prefers`（`live_subscribe_url`，由 `Setting.getLiveSubscribe` / `putLiveSubscribe` 读写）；直播源弹窗的「订阅网络地址」按钮弹出地址输入框（预填当前地址，留空取消订阅，支持 0046 外部广播注入 URL）。地址须以 `http://` 或 `https://` 开头，保存后立刻后台更新一次并自动选中「直播(订阅)」；提示 `已保存订阅地址，后台更新列表` / `已更新「直播(订阅)」，共 N 个分组`。
- **自动更新**：两端 `LiveActivity` 在 `checkLive()` 与配置加载回调 `success()` 中调用 `LiveSubscribe.syncAsync(false, this::onSubscribeUpdated)`，每次进入直播页均后台重新下载订阅地址（txt / m3u / m3u8）、解析并替换「直播(订阅)」分组；若当前正选中该源且尚未开始播放，则刷新界面列表；若已在播放则不打断当前频道。重复进入或切换源时由 `running` + `runningUrl` 去重，订阅地址在下载中被修改/取消时丢弃旧结果，避免覆盖新订阅。
- **缓存与容错**：订阅内容缓存到 `/sdcard/tvbox/live_subscribe.txt`（UTF-8，去 BOM），进程重启先 `LiveSubscribe.reload` 从缓存恢复分组再后台刷新；先用临时 `Live` 试解析，仅在下载成功且解析出频道时才写缓存与替换内存分组，网络异常/空响应保留上次列表不覆盖；日志 `LiveSubscribe: setUrl/append/reload/sync ok/sync empty response/sync no channel/sync skip stale/sync error`。
- **与 0049/0050 的关系**：本地导入仍使用「直播(导入)」与 `/sdcard/tvbox/live_import.txt`，`LiveImport.importUrl` 保留兼容，界面上的「网络导入 URL」按钮已升级为「订阅网络地址」；两种源与接口原有「直播1 / 直播2」互不干扰，不写回直播接口配置。

## 五十七、0052：直播换源失败跨源补线——其他直播源同名频道线路加入自动换源，当前直播源列表不变（6 个文件，新增 1 修改 5）

需求：直播1 的中央1台自己的线路全部换源失败时，把直播2、直播3 等其他直播源里的中央台线路也加入自动换源队列继续尝试，而当前仍是直播1 的列表、选中的仍是直播1 的中央1台。

- **触发时机**：两端 `LiveActivity.startFlow()` 在「自动换源（换源按钮）开启、当前频道已到最后一条线路」时，若当前线路不是跨源线路且未在补线中，调用 `LiveCross.appendAsync(mChannel, ...)` 后台扫描其他直播源；补到线路后从原线路数下标继续 `fetch()` 自动换源，补不到才回到原有逻辑（频道栏隐藏时 `setLine(0)` + `nextChannel()`，跨类开启会跨分组）。用户手动切台/切源时补线回调发现 `current != mChannel` 直接丢弃，不误切。
- **同名频道匹配**：`LiveCross.normalize()` 做全角转半角、去空白与分隔符、去清晰度/括号后缀，并把「中央/央视/CCTV + 数字」归一为 `cctvN`（支持中文数字 一…十二、`5+`/`五套`），如「中央1台」「CCTV-1综合」「CCTV1高清」都匹配为 `cctv1`；匹配键优先频道名，其次 `tvgName` / `tvgId` / 频道号。扫描时跳过当前直播源本身、跳过「收藏」与隐藏分组；其他直播源若尚未解析过会先 `LiveParser.start(live.recent())` 拉取，结束后恢复当前源的 recent。
- **线路追加与独立请求头**：`Channel` 新增仅内存的 `addCrossUrl()` / `getCrossSource()`（字段 `cross` 为 `transient`，Gson 不序列化）：把其他源同名频道尚未出现过的线路追加到当前频道 `urls` 末尾（按 `$` 前的地址去重），并记录「线路 -> 源频道」；`getHeaders()` / `getFormat()` / `getDrm()` 在该线路被选中时叠加源频道自己的请求头、格式与 DRM，避免借用当前源的 UA/Referer 导致 403。
- **当前直播源不变**：`LiveCross` 只扩展当前频道对象的内存线路列表，不修改直播源列表、分组与频道名称/顺序，也不写回配置或缓存；直播源仍是直播1，界面/列表/EPG 仍对应直播1 的中央1台，重进或刷新接口后附加线路自动清空不残留。
- **开关**：新增设置键 `cross_source`（`Setting.isCrossSource()` / `putCrossSource()`，默认开）；长按直播控制条的「换源」按钮切换跨源换源，并提示「跨源换源：开（换源失败后从其他直播源补入同一频道的线路）」/「跨源换源：关」。
- **日志**：`LiveCross: append ok target=... key=... added=... totalLines=... from=...`、`append none ...`、`load live error name=...`、`append error target=...`（后台补线失败不影响原有换源/自动换台）。

## 五十八、0053：修复订阅源后台刷新后列表与内容不一致——点击列表播错频道（3 个文件，修改 3）

现象：用 `https://guovin.github.io/iptv-api/ipv4.txt` 这类订阅源时，首次进入「直播(订阅)」点击列表里的 CCTV-1 播放的不是 CCTV-1（例如播到广告台/别的台）；切到「直播1」再切回订阅源，点击 CCTV-1 就正常。

- **原因**：0051 的 `LiveSubscribe.syncAsync` 在后台线程下载解析后直接 `live.getGroups().clear()` + `LiveParser.text(live, text)` 替换内存分组；而 `onSubscribeUpdated()` 只在 `mPlayers.isEmpty()` 时刷新界面。进入直播页会自动起播上次频道（`mPlayers` 非空），于是后台替换分组后界面不刷新：屏幕上的列表和点击拿到的仍是刷新前的旧分组（来自磁盘缓存，源更新后旧地址可能已被改作广告台/别的频道），与 `live.groups` 的新内容脱节，点击旧条目就按旧地址播放；切到别的直播源再切回来会重新执行 `getLive → setGroup`，列表换成新分组，所以正常。
- **主线程原子替换**：`syncAsync` 仍在后台下载并写缓存 `/sdcard/tvbox/live_subscribe.txt`，但把「替换分组 + 回调通知」用 `App.post` 投递到主线程；应用前再次检查订阅地址未变（日志 `sync skip stale apply`），并由 `finish()` 统一释放 `running`/`runningUrl`，避免后台 clear/重建 `live.groups` 与界面遍历列表竞态。
- **刷新列表不再跳过播放中**：两端 `LiveActivity.onSubscribeUpdated()` 去掉 `if (mPlayers.isEmpty())` 限制：始终设置 `silentRefresh = !mPlayers.isEmpty()` 并调用 `mViewModel.getLive(getHome())`。`live` 观察者收到结果后：播放中走 `refreshGroup(live)`，未播放仍走原 `setGroup(live)`（保持 `LiveConfig.find` 定位与自动起播）。
- **播放中静默重建**：新增 `refreshGroup(Live live)`：用新分组重建分组/频道适配器；按当前分组名找新分组、按当前频道名找新频道，并用当前正在播放的线路 URL 还原 `line` 下标（保留用户切过的线路），再把 `mChannel`/`mGroup` 绑定到新对象、刷新选中位置/宽度/信息（`setInfo`），**不调用 `fetch()`**，当前播放不中断；之后点击列表拿到的就是与新分组一致的频道对象和线路。
- **保留行为**：订阅缓存、下载失败保留上次列表、每次打开直播页后台刷新、地址留空清除、非播放态刷新仍定位到上次频道等 0051 行为不变。
- **文档修复**：0052 的文档脚本曾把 `GITHUB-BUILD.md` 很长的「改造范围」行重复了一遍，本次一并还原为单行并在末尾追加 `0052 / 0053`。

## 五十九、0054：订阅源刷新出结果后再展示/起播——修复点击列表仍进广告频道（4 个文件，修改 4）

现象：0053 之后用 `https://guovin.github.io/iptv-api/ipv4.txt` 订阅源，进入「直播(订阅)」后马上点击列表里的 CCTV-1 仍可能播到广告台/别的台；切到「直播1」再切回订阅源，点击 CCTV-1 才正常（若等后台刷新完成再点也正常）。

- **原因**：0053 只做到「后台刷新完成后静默重建列表 + 绑定 `mChannel`」，但进入直播页时仍立刻用**磁盘缓存**（`/sdcard/tvbox/live_subscribe.txt`，上次打开时下载的内容）展示列表并自动起播，同时在后台下载新的 `ipv4.txt`。该源由 guovin/iptv-api 定时重新生成，IP:端口经常被回收改播别的台甚至广告流：在后台刷新完成前的几秒里点击列表，播的就是旧缓存里的旧地址（点 CCTV-1 即播到广告台）。0053 的 `refreshGroup()` 刷新完成后按设计**不重新起播**，所以即使列表随后换成新内容，播放器仍在播旧地址；切到别的源再切回会重新 `setLive → getLive → setGroup` 用已更新的分组起播，所以正常。另外新下载成功但 `syncAsync` 在同步进行中被再次调用时，原实现 `if (running && url.equals(runningUrl)) return;` 会直接丢掉新的回调，等待方永远等不到结果。
- **先刷新再加载**：两端 `LiveActivity` 新增 `isSubscribe()` 与 `refreshSubscribeThenLoad()`：`checkLive()`（含配置加载成功回调）和 `setLive()` 只要目标是「直播(订阅)」，先 `showProgress()` 并调用 `LiveSubscribe.syncAsync(false, onUpdated, onFailed)`，等本次网络刷新结束再 `getLive()`：成功用刚下载并已替换的新分组展示列表、自动起播也是新线路；失败（超时/网络错误/内容为空）才回退旧缓存列表并 `Notify.show(R.string.live_subscribe_stale)`（新增字符串「订阅刷新失败，已使用上次缓存的列表」）。非订阅源仍保持原来的后台静默刷新（`checkSubscribe()`）。
- **刚同步过不重复下载**：`LiveSubscribe` 新增 `lastSuccessAt` 与 `isFresh(long withinMs)`；保存订阅地址时 `syncAsync(true, () -> callback.setLive(...))` 成功后立即 `setLive(订阅)`，3 秒内直接 `getLive()`，不会刚成功又下载一遍；`clear()` 会清零 `lastSuccessAt`。
- **等待方排队**：`LiveSubscribe.syncAsync` 改为维护 `successListeners` / `failureListeners` 两个队列（同步进行中重复调用只登记回调不再丢失），新增重载 `syncAsync(notify, onUpdated, onFailed)`；下载、解析、写缓存仍在 `App.execute` 后台线程，替换分组与回调统一在主线程的 `apply()` → `finish(success, notify, groups)` 中执行：成功时记录 `lastSuccessAt` 并依次回调成功队列，失败（空响应/无频道/地址过期/异常）回调失败队列，`running` 在 `finish()` 统一释放。
- **播放中刷新后的兜底**：`refreshGroup()` 保存旧频道当前线路 `currentUrl`，绑定新频道后若 `!currentUrl.equals(bound.getCurrent())`（旧线路已不在新列表里），调用 `fetch()` 用新频道对象/新线路重新起播，避免继续播放旧地址；未变化则保持不打断。
- **日志**：`LiveSubscribe: sync ok / sync skip stale url / sync skip stale apply / sync empty response / sync no channel / sync error`；刷新失败时界面提示「订阅刷新失败，已使用上次缓存的列表」。
- **行为与兼容**：缓存仍在下载成功时写 `/sdcard/tvbox/live_subscribe.txt`，下载失败保留上次缓存；订阅地址留空仍清除；0051/0052/0053 的订阅自动刷新、跨源补线、静默重建列表逻辑保留。进入订阅源时列表出现前会多等一次下载（通常 1 秒左右，慢网取决于 OkHttp 超时）；源站不可达时回退旧缓存并提示。

## 六十、0055：直播源选择弹窗底部「本地导入 / 订阅网址」按钮不可见修复（3 个文件，修改 3）

现象：在部分直播接口下打开直播源选择弹窗，列表里只看到「直播(导入)」「直播(订阅)」等直播源，底部「本地导入」「订阅网络地址」两个按钮看不到，无法导入或改订阅地址。

- **原因**：两个按钮一直在布局 `dialog_live.xml` 底部，问题是上面的直播源列表（`CustomRecyclerView`，带 `app:maxHeight`）没有把高度限制住。原 `CustomRecyclerView.getNewSpec()` 写成 `if (heightMeasureSpec > newHeight) heightMeasureSpec = newHeight;`——`MeasureSpec` 是「模式左移 30 位 + 尺寸」的打包 int，`AT_MOST`（`0x80000000`）打包后是负数，和负的 `newHeight` 直接比大小结果几乎恒为 false，`maxHeight` 形同虚设；直播源一多（或横屏、小屏）列表就按全部条目高度撑开，把底部按钮行挤出弹窗/屏幕。`LiveDialog` 里 `recycler` 位于垂直 `LinearLayout` 顶部、按钮行在其下方，所以被挤掉的恰好是最后两个按钮。
- **修复测量逻辑**：`CustomRecyclerView` 新增 `public void setMaxHeight(int maxHeight)`（赋值后 `requestLayout()`）；`getNewSpec(int heightMeasureSpec)` 改为先取 `mode = MeasureSpec.getMode(...)`、`size = MeasureSpec.getSize(...)`，`mode == UNSPECIFIED || size > maxHeight` 时返回 `MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST)`，否则保持原 spec。这样 `maxHeight` 在 `AlertDialog` / `NestedScrollView` 等任意测量条件下都能生效。
- **按屏幕兜底**：两端 `LiveDialog.setRecyclerView()` 在 `addItemDecoration` 之后调用
  `int max = Math.min(ResUtil.dp2px(296), Math.max(ResUtil.dp2px(96), ResUtil.getScreenHeight() - ResUtil.dp2px(240)));`
  `binding.recycler.setMaxHeight(max);`（手机端上限为 `dp2px(264)`，并补 `import com.fongmi.android.tv.utils.ResUtil;`）。上限不再写死：屏幕越高列表越长，横屏/小屏时至少给列表留 240dp 以外的空间，最小也有 96dp 可滚动，底部按钮行始终在弹窗内可见。
- **兼容**：其它用到 `CustomRecyclerView` 的页面（`app:maxHeight` 写死 296dp / 264dp 的 XML 属性）行为不变；只有 `maxHeight > 0` 时才参与测量，`setMaxHeight()` 允许代码动态覆盖。两个底部按钮原有逻辑不变：「本地导入」走 `onImport` 选 txt/m3u/m3u8 文件，「订阅网络地址」走 `onImportUrl` 弹出 `LiveSubscribe` 地址输入框。

## 六十一、0056：订阅源剔除「更新时间」元数据伪分组（1 个文件，修改 1）

现象：使用 `https://guovin.github.io/iptv-api/ipv4.txt` 作为订阅源，即使 0054 已确保用最新下载的列表，仍觉得「只有这个订阅源有问题」：点击列表里的 CCTV-1 播到广告台；而从直播1等其它源切回订阅源时，「自动播放」的却是 cctv1。分析订阅内容发现：

```
🕘️更新时间,#genre#
2026-10-12 11:25:50,http://74.91.26.218:82/live/cctv1hd.m3u8

📺央视频道,#genre#
CCTV-1,http://74.91.26.218:82/live/cctv1hd.m3u8
...
```

- **原因**：聚合源在文件开头附带一个「🕘️更新时间」分组，里面不是频道，而是一行「生成时间,示例地址」。`LiveParser.txt` 把它当成普通分组/频道解析，`verify()` 又在最前面插入收藏分组，于是非隐藏分组顺序变成「收藏 / 更新时间 / 央视频道 / …」。`LiveConfig.find(items)` 在收藏记录不属于当前源（例如刚从直播1切过来）时返回默认 `{1, 0}`，恰好落到「更新时间」分组的唯一频道——一个名字是时间戳、地址却指向 cctv1 的假频道，所以切回订阅源时「播的是 cctv1」；而用户在列表里点 CCTV-1 时用的是 CCTV-1 自己的线路列表（该聚合源部分 IP 被回收后会返回广告流或别的台，属于源数据本身，播放器无法从画面判断），两者表现不一致，看起来就像订阅源「总有毛病」。
- **修复**：`LiveSubscribe` 新增 `TIME_CHANNEL` 正则（匹配 `YYYY-MM-DD`、`YYYY-MM-DD HH:mm` / `HH:mm:ss`、`YYYY/MM/DD` 等时间戳频道名）与 `isMetaGroup(Group)`：分组名含「更新时间 / 更新時間 / updatetime」或等于 `update`，或者分组内**所有**频道名都是时间戳的，判为元数据伪分组；`parse(String url, String text)` 统一「构造临时 Live → `LiveParser.text` → 逐组剔除伪分组并记录 `skip meta group=...` 日志」，替换原来 `syncAsync` 里直接 `LiveParser.text(temp, text)`；`reload(Live)` 恢复磁盘缓存时也改为 `live.getGroups().addAll(parse(live.getUrl(), text).getGroups())`，保证下载与缓存两条路径一致。
- **效果**：分组列表不再出现「🕘️更新时间」和名为 `2026-10-12 11:25:50` 的假频道；默认选中 `{1, 0}` 落到第一个真实分组（这里是「📺央视频道」）的第一个频道。空分组（如 `🎥咪咕直播`）仍由 `LiveViewModel.verify()` 照旧清理。
- **说明（源数据本身）**：该聚合源是公开直播流聚合，`ipv4.txt` 定时重生成，IP:端口会被回收改播广告/别的台；若某条线路本身能播但内容是广告，应用无法识别（只有连接失败/超时才触发自动换源）。遇到时可按「换源」切到该频道的下一条线路，或临时用其它直播源。

## 六十二、0057：直播连接黑名单（11 个文件，新增 1、修改 10）

需求：直播界面添加一个功能，把当前正在播放的连接加入黑名单，以后播放直播时直接跳过这个连接。

- **界面入口**：两端直播控制栏在「换源」后新增「拉黑」按钮（`play_blacklist`：拉黑 / 封鎖 / Block）。
  - 电视端 `view_control_live.xml` 新增 `blacklist` 按钮，`player.nextFocusLeft` 与 `change.nextFocusRight` 改为指向 `blacklist`，保证遥控器左右焦点闭环；
  - 手机端 `view_control_live_action.xml` 新增 `blacklist` 按钮（`style="@style/Control.Action"`，随横向滚动条展示）；
  - 点击（`onBlacklist()`）：把 `mChannel.getCurrent()` 加入黑名单（`LiveBlacklist.add()`），提示「已拉黑当前线路 / 当前线路已在黑名单中」并刷新信息；随后 `fetch()` 自动跳过黑名单切到下一条可用线路起播；如果当前频道所有线路都已被拉黑，`showError(live_blacklist_all)` 提示「当前频道所有线路都已在黑名单中」并停止播放（不会再去请求被拉黑的地址）；
  - 长按（`onBlacklistLong()`）：打开 `LiveBlacklist.showManage(this)` 管理对话框——显示黑名单条数与当前直播源命中的线路（带序号），「清空」清空全部，「移除」后弹出命中线路列表单选移除，「取消」关闭。
- **持久化**：`Setting.getLiveBlacklist()/putLiveBlacklist()` 读写 `SharedPreferences` 键 `live_blacklist`，每行一条地址；`LiveBlacklist.base(url)` 去掉 `$` 名称后缀与首尾空白后比较（与 `Channel`/`Source` 取 `getCurrent().split("\\$")[0]` 的用法一致）；加/删/清空都写 `LogFile`（`LiveBlacklist: add/remove/clear`）。`Prefers.backup/restore` 会一并导出/恢复该键。
- **播放链路跳过**（核心在 `Channel`，所有路径统一生效）：
  - `Channel.isBlocked()` / `skipBlocked()`：当前线路被拉黑时向后循环切到第一条未被拉黑的线路，全部被拉黑返回 `false`；
  - `Channel.nextLine()/prevLine()` 改为循环跳过黑名单地址，返回 `boolean`（没有其它可用线路时返回 `false` 且不改线路）；
  - `Channel.isOnly()` 在「除黑名单外可切换线路 ≤ 1 条」时视为单线路（隐藏线路按钮、`nextLine/prevLine` 不动作）；
  - `Channel.isLast()` 把「后面只剩黑名单线路」也视为最后一条 → 自动换源 `startFlow()` 不 wasted 重试黑名单地址，直接走跨源补线/换台；
  - 两端 `LiveActivity.fetch()` 在发请求前调用 `mChannel.skipBlocked()`：当前线路被拉黑就自动换到可用线路并 `setInfo()`；全部被拉黑则清空播放器并显示 `live_blacklist_all` 提示后 `return`（不触发 `mViewModel.getUrl`）；`setKeep` 记录的是切换后的可用线路；
  - 两端 `nextLine()/prevLine()` 按返回值决定是否 `fetch()`；`crossSource()` 补线后从旧线路数位置 `skipBlocked()`；`refreshGroup()` 在订阅列表重建时若绑定的当前线路已被拉黑，标记 `changed` 并切到可用线路后重新起播；
  - `LiveCross.append()` 扫描其它直播源同名频道时跳过已拉黑的地址，不再把黑名单连接追加进换源队列（`LiveCross` 只统计并追加未拉黑线路）。
- **新增/修改文件**：新增 `app/src/main/java/com/fongmi/android/tv/api/config/LiveBlacklist.java`；修改 `Setting.java`、`Channel.java`、`LiveCross.java`、三份 `strings.xml`（`play_blacklist` 与 `live_blacklist_*` 共 15 条，`values-zh-rTW` 插在 `string-array` 之前）、`leanback/res/layout/view_control_live.xml`、`mobile/res/layout/view_control_live_action.xml`、两端 `LiveActivity.java`。

## 六十三、0058：直播加载失败续换源、跨源线路标注接口名与按频道记住播放线路（7 个文件，新增 1、修改 6）

需求：① 直播里显示的 -1 错误没有自动换源（换线路）；② 错误不一定是 -1，只要是加载地址错误都可能中断继续换源，而且第一次本接口线路全部不能用之后还会在本接口线路里循环切换几遍才开始跨源；③ 跨源时的线路旁标注来源接口名（比如直播2）；④ 同一个频道播放成功后没有记住这个线路，下次打开直播仍从线路 1 开始。

- **任何加载地址错误立即继续换源（两端 `LiveActivity.onErrorEvent` 重写）**：
  - 旧逻辑对每条线路先走 `addRetry() > event.getRetry()` → `checkError` / `canToggleDecode` → `onDecode` / `onExoCheck` / `fetch()` 同线路重试、来回切播放器，每条线路要消耗多次失败计数（`addErrorCount()` 每次事件都加），20 次上限被几条线路迅速耗尽后 `onErrorEnd` 直接停掉自动换源；且只有 `isLast()`（本接口所有线路失败）才触发 `crossSource()`，之前一直在同接口线路里循环。
  - 新逻辑：`if (event.isUrl()) { resetToggle(); if (addErrorCount() > getMaxError()) onErrorEnd(event); else onError(event); return; }` —— `ErrorEvent.isUrl()`（`Type.URL`）覆盖所有「播放地址加载失败」：`Players.start()` 的 `isIllegal(url)` 空地址（code -1、retry 0）、IJK `onError`（code -1、retry 1）、Exo `onPlayerError`（任意真实错误码）。命中后不做同线路重试、不切播放器，直接 `onError → startFlow()`：`nextLine(true)` 逐条前进 → 本接口线路用尽 `isLast()` → `crossSource()` 跨源补线 → 跨源线路也失败（`getCrossSource()!=null`）才 `nextChannel()` 换台。
  - 新增 `getMaxError()`：`Math.max(20, mChannel.getUrls().size() + 10)`，失败上限随当前频道线路数（含跨源补入）放宽，保证整个频道所有线路都能完整尝试一遍后才 `onErrorEnd`，不会中途停掉自动换源；非 URL 类错误仍保留原有的重试/切解码/切播放器/拉流逻辑。
- **跨源线路标注来源接口名**：
  - `Channel` 新增 `transient Map<String, String> crossName`（Gson 不序列化）与 `putCross(url, source, liveName)`；`addCrossUrl` 新增重载 `addCrossUrl(String url, Channel source, String liveName)`（旧两参重载保留并转调）；`LiveCross.append()` 扫描其它直播源同名频道时传入 `live.getName()`（如「直播2」）。
  - 新增 `getCrossSourceName()`，`getLineText()` 在原有线路名（`$` 后缀名或 `线路 N`）后拼接 ` · 直播2`；`getCrossSourceName()`/`findLine()` 在 R8 中被内联，行为已由 mapping `LiveLines`/`getMaxError`/`onErrorEvent` 及结构校验覆盖。
- **按频道记住播放成功的线路**：
  - 新增 `app/src/main/java/com/fongmi/android/tv/api/config/LiveLines.java`：以 `home名@@@分组名@@@频道名` 为键，值为 `线路序号@@@线路地址（去掉 $ 后缀与首尾空白）` 的 JSON Map 存入 `Setting.getLiveLines()/putLiveLines()`（`SharedPreferences` 键 `live_lines`，`Prefers.backup/restore` 一并导出恢复）；方法 `remember(Live, Group, Channel)`、`restore(Live, Group, Channel)`（先按地址 `Channel.findLine()` 精确匹配，匹配不到再按序号）、`rememberedUrl(Live, Group, Channel)`（返回记住的地址，供跨源补线后定位）、`restoreAll(Live)`（遍历全部频道恢复）。
  - 两端 `onPlayerEvent` 的 `case Player.STATE_READY:` 在 `resetToggle(); resetError();` 之后调用 `LiveLines.remember(getHome(), mChannel.getGroup(), mChannel)`，播放成功即记住当前线路。
  - 两端 `setGroup(Live)` / `refreshGroup(Live)` 开头调用 `LiveLines.restoreAll(live)`：直播列表首次解析、订阅刷新重建列表后自动恢复各频道上次成功的线路。
  - `LiveConfig.find(List<Group>)` 打开直播按 `keep` 定位频道时优先 `LiveLines.restore(getHome(), group, channel)`，没有记录再回退旧 `keep` 地址（`splits[3]`），解决旧机制因频道名/线路变化或跨源补线后地址不在列表而回到线路 1 的问题。
  - 两端 `crossSource()` 补线后 `current.setLine(oldSize)` 改为 `int found = current.findLine(LiveLines.rememberedUrl(getHome(), current.getGroup(), current)); current.setLine(found >= oldSize ? found : oldSize);`，若上次记住的线路落在新补入的跨源线路里则直接定位到它。
- **新增/修改文件**：新增 `LiveLines.java`；修改 `Setting.java`、`Channel.java`、`LiveCross.java`、`LiveConfig.java`、两端 `LiveActivity.java`（7 个文件，上方需求逐条对应 `wfcheck43` 的 `check0058.sh` 结构校验断言）。

## 六十四、0059：记住的跨源线路在下次打开频道时自动恢复（4 个文件，修改 4）

需求：最后正常播放的直播连接在下次打开这个频道时直接从这个线路开始，包括跨源的线路。

- **0058 的缺口**：0058 的线路记忆只存了「序号 + 地址」，而跨源补入的线路只在自动换源失败时（`crossSource()`）才会临时追加到当前频道 `urls` 末尾，下次打开直播时列表里只有本接口线路 → `LiveLines.restore()` 按地址找不到，回退按序号切到本接口线路或回到线路 1，跨源线路丢失。
- **线路记忆记录来源接口名（`LiveLines`）**：
  - `remember()` 的持久化值由 `序号@@@地址` 改为 `序号@@@地址@@@来源接口名`（`channel.getCrossSourceName()`：跨源线路为「直播2」，本接口线路为空串；旧记录缺少第三段按本接口处理，`split(SEP, 3)` 兼容）；
  - 新增 `rememberedSource(Live, Group, Channel)` 与 `needsCross(Live, Group, Channel)`：记住的是跨源线路（来源非空）、该地址不在当前 `urls` 中且未被拉黑时返回 `true`；
  - `restore()` 增加判断：记住的是跨源线路而当前接口列表没有该地址时直接返回 `false`，不再按跨源后的序号误切到本接口其它线路；本接口线路地址变化时仍按序号恢复。
- **打开频道时自动跨源补线恢复（两端 `LiveActivity`）**：
  - `fetch()` 开头检查 `!crossing && !mChannel.isCrossFailed() && LiveLines.needsCross(...)` → 调用新增的 `restoreCross()`：停止当前播放、显示进度，`LiveCross.appendAsync()` 从其它直播源补入同名频道线路，补入后 `current.findLine(LiveLines.rememberedUrl(...))` 定位到记住的那条地址 `setLine(found)`，再 `setInfo(); fetch()` 正常起播（跨源线路的请求头/格式/DRM 与「· 直播2」标注沿用 0052/0058）；
  - 补线失败（`added == 0`，其它源已无该线路）时 `current.setCrossFailed(true)` 并退回本接口第 1 条线路起播，避免每次起播都重新下载解析其它源；
  - `Channel` 新增 transient `crossFailed` 字段与 `isCrossFailed()/setCrossFailed()`；两端重新选频道/换台时（leanback `setChannel()`、mobile `onItemClick(Channel)`）重置 `setCrossFailed(false)`，允许再次尝试恢复；重新进入直播页/重建列表（新频道对象）同样会重新尝试。
- **新增/修改文件**：`LiveLines.java`、`Channel.java`、两端 `LiveActivity.java`（4 个文件，对应 `wfcheck43` 的 `check0059.sh` 结构校验断言）。

## 六十五、0060：文本广播空文本整段写入以清空输入框（2 个文件，修改 2）

需求：空文本跳过，导致文本不能被全部清空。

- **问题**：0046 引入的电视端外部文本注入在 `TextInputReceiver.onReceive()` 与 `TextInput.replace()` 里都把空文本当作无效输入直接跳过，因此外部广播无法把当前输入框里已有的内容全部清空。
- **`TextInputReceiver`**：`getText()` 依次从 `text` / `value` / `content` / `Intent.EXTRA_TEXT`（含 CharSequence）取文本时改为按 `== null` 回退（不再按 `TextUtils.isEmpty` 回退），全都没有时返回 `""`；`onReceive()` 去掉空文本忽略分支，直接 `TextInput.replace(text)`。
- **`TextInput`**：`replace()` 去掉 `TextUtils.isEmpty` 跳过逻辑，`text == null` 规整为空串，调用 `setText("")` 一次清空输入框；新增 `hasPending` 标记与 `pending` 分开保存，使空文本在没有可用输入框时也能暂存（最多 5 分钟，等输入框出现/页面回到前台后自动写入），不再误判为「没有待写入内容」。
- **发送示例**：`adb shell am broadcast -a com.ok.text --es text "" -p com.ok`（兼容旧 action `com.ok.text` 与 `getAction()`）。

## 六十六、0061：文本广播去掉最前面的 a 前缀（1 个文件，修改 1）

需求：在所有文本前面加字母 a，输入时去掉最前面的 a，如果是空字符也替换。

- **协议**：外部发送广播时统一在要注入的文本前加一个小写字母 `a`（避免某些广播工具/系统把空 extra 丢弃），`TextInputReceiver.onReceive()` 取到文本后执行 `if (text.startsWith("a")) text = text.substring(1);`，只剥掉最前面的一个 `a`，再 `TextInput.replace(text)` 整段替换。
- **清空**：发送 `a` 时剥掉前缀得到空串，0060 已允许空串整段写入，因此直接清空当前输入框；发送 `a庆余年` 写入「庆余年」；发送 `aapple` 写入「apple」。
- **兼容**：不带 `a` 前缀的旧调用（例如直接发 `庆余年` 或发空串 `""`）仍按原文本整段替换，不受影响。
- **发送示例**：
  - `adb shell am broadcast -a com.ok.text --es text "a庆余年" -p com.ok` → 输入框变为「庆余年」
  - `adb shell am broadcast -a com.ok.text --es text "a" -p com.ok` → 清空输入框

## 六十七、0062：text 广播 append=true 时在光标前插入（2 个文件，修改 2）

需求：ok 接收 text 广播时，如果接收的扩展有 `append` 为 `true`，则不整段替换，仅在光标前加入文字。

- **`TextInputReceiver`**：新增 `isAppend(Intent)`，先读 boolean extra `append`（`--ez append true`），再兼容字符串 `"true"`（`--es append true`，忽略大小写）；`onReceive()` 仍先剥掉 0061 的统一前缀 `a`，然后按 `append ? TextInput.insert(text) : TextInput.replace(text)` 分流，日志增加 `append=` 字段。
- **`TextInput`**：新增 `insert(String)` 与 `insertWrite(EditText, String)`——取 `editText.getSelectionStart()`（越界或 -1 时退到末尾），用 `Editable.insert(pos, value)` 在光标前插入，保留光标前后原有内容并把光标移到插入内容末尾；单行输入框同样把换行折成空格，单次注入上限仍为 8KB。
- **空文本语义**：append 模式下剥完前缀为空串相当于无操作（不替换、不清空）；要清空继续用不带 `append` 的广播（发 `a` 或空串）。
- **暂存兼容**：新增 `pendingAppend` 记录暂存内容属于插入还是替换，`applyPending()` 按该标记调用 `insertWrite()` 或 `write()`；`replace()` 开始时清零，避免后续整段替换被误当作插入。
- **发送示例**：
  - `adb shell am broadcast -a com.ok.text --es text "a庆余年" --ez append true -p com.ok` → 在光标前插入「庆余年」
  - `adb shell am broadcast -a com.ok.text --es text "a庆余年" -p com.ok` → 整段替换为「庆余年」（原行为不变）

## 六十八、0063：直播源弹窗按钮布局与宽高按屏幕分辨率自适应（2 个文件，修改 2）

需求：直播导入按钮和订阅按钮无法显示，没能适应屏幕分辨率（0055 后仍有设备上底部「本地导入 / 订阅网络地址」按钮被挤出屏幕或文字折行撑出弹窗）。

- **根因**：0055 的列表限高用的是固定预算 `屏幕高 - 240dp`，而弹窗实际占用还包括窗口上下装饰、根布局内边距与按钮区高度（低分辨率/高密度/大字体下按钮文字「本地导入 txt / m3u / m3u8」会折行变高）；电视端弹窗宽度固定为屏宽 40%，竖屏或窄屏时两个按钮各只有几十 dp，文字被压成多行把弹窗撑到屏幕外，底部按钮随之被裁掉。
- **高度自适应（两端 `LiveDialog`）**：列表初始上限仍为电视端 296dp / 手机端 264dp；弹窗 `show()` 后 `post` 调 `prepareButtons()` → `fitRecyclerHeight()`：取 `DisplayMetrics.heightPixels` 与 `decorView.getWindowVisibleDisplayFrame()` 可见高的较小值作为可用高度，减去实测按钮区高度（含 `layout_marginTop`）、根布局上下内边距与窗口装饰（`decor - root` 实测，保底 64dp、上限 160dp），得到列表上限并 `setMaxHeight()`；布局未完成时最多重试 4 次，不再依赖固定 240dp 预算与 `ResUtil.getScreenHeight()`。
- **按钮折行改竖排**：`prepareButtons()` 在按钮宽度可用后检查 `getLineCount() > 1`，任一按钮文字折行时把按钮容器改为 `LinearLayout.VERTICAL`、两个按钮改为 `MATCH_PARENT` 宽度并把第二个按钮由 `marginStart` 改为 `topMargin=8dp`，随后重新校正列表高度，保证文字完整显示。
- **宽度自适应（电视端）**：`setDialog()` 中弹窗宽度由 `屏宽 × 0.4` 改为 `min(max(屏宽 × 0.4, 300dp), 屏宽 - 24dp)`，窄屏/竖屏下不再把按钮压成多行；手机端沿用主题默认宽度。
- **兼容**：手机端 `fragment` 模式下 `activity` 可能为空，高度计算统一使用根视图 `getResources().getDisplayMetrics()`，不依赖 `activity`。

## 六十九、0064：手机版直播导入/订阅按钮显示与点播豆瓣列表加载修复（4 个文件，修改 4）

需求：0063 后手机版直播的导入和订阅按钮仍不能显示；电视版点播「豆瓣搜索」（`cy_douban_search` / `csp_DoubanSearch`）能显示列表，手机版不行。接口包 `TVBox.zip`（`api.json` + `jar/spider.jar`，spider md5 `8e1c83c4…`）实测其 **137 个站点均未配置 `categories` 字段**。

- **直播按钮根因 1（空源拦截弹窗）**：两端 `LiveDialog.setDialog()` 首行原为 `if (adapter.getItemCount() == 0) return;`——只要当前直播源列表为空（新装未导入、源解析失败等），整个弹窗根本不 `show()`，底部「本地导入 txt / m3u / m3u8」「订阅网络地址」两个按钮随之完全看不到。0064 去掉该拦截（两端一致），空列表时弹窗照常弹出。
- **直播按钮根因 2（按钮被挤出可视区且估算偏差）**：0063 的列表限高只做一次预算计算（`avail - chrome - padV - buttonsH`），其中窗口装饰高度靠估算，且 Material3 弹窗自定义内容外层是滚动容器，一旦预算偏大按钮就被折在可视区域之下。0064 在预算后增加**闭环实测微调** `fitRecyclerHeight(depth, adjust)`：用 `importUrlBtn.getLocationOnScreen()` 实测按钮底部屏幕坐标，与 `min(窗口 decor 底部, 屏幕 heightPixels) - 4dp` 比较，若超出则按超出像素缩减 `recyclerMax` 再 `setMaxHeight()` 重测，最多迭代 8 次（列表高度下限 48dp）。
- **手机端弹窗宽度与内边距**：手机端弹窗宽度显式设为 `min(屏宽 - 24dp, 420dp)`（避免默认 minWidth 过窄导致按钮文字折行、竖排按钮区把弹窗撑高），手机端 `dialog_live.xml` 根内边距由 24dp 调整为 16dp。电视端保持 0063 的宽度策略（至少 300dp、不超过屏宽 - 24dp）。
- **豆瓣/点播列表手机端差异根因**：电视端首页第 0 页固定为无参 `HomeFragment`，无条件渲染 `result.getList()`（`homeVideoContent`/`homeContent` 的列表），分类 Tab 只作附加页；手机端第 0 页复用带 `key/typeId` 参数的 `TypeFragment`，`VodFragment.handle()` 又把 `result.types` 过滤为 `site.getCategories()` 的子集——本接口 `categories` 全为空时类型列表被清空，若首页 `list` 为空或 `PageAdapter` 复用了旧 Fragment（原 `destroyItem` 为空实现、`getItemPosition` 默认 `POSITION_UNCHANGED`，旧 `arguments` 中的 `key/typeId` 不更新），第 0 页就会去请求旧站点旧分类或显示空白。
- **手机端分类与 Fragment 修复**：`VodFragment.handle()` 在 `categories` 为空或过滤结果为空时回退保留蜘蛛返回的全部 `result.getTypes()`（有首页列表时 `TypeAdapter` 仍在第 0 位插入「推荐/home」页；首页列表为空但有分类时自动展示全部分类并加载首个分类内容）；`PageAdapter` 重写 `getItemPosition` 返回 `POSITION_NONE`、`destroyItem` 调 `super.destroyItem` 正确移除旧 Fragment，确保切站/刷新后按当前站点与分类重建页面。同时新增 `LogFile.d("VodFragment", "home result list=… types=… tabs=…")` 诊断日志（写入 `/sdcard/oktv/oktv-debug.log`）。

## 七十、0065：直播弹窗按钮超出弹窗背景与手机豆瓣列表切站后才显示修复（4 个文件，修改 4）

需求：0064 装机实测，手机版两个按钮「超出弹窗外」，豆瓣搜索页面初始无列表、「多切换几次接口列表后出来了」。

- **按钮超出弹窗背景根因（Material3 InsetDrawable）**：`MaterialAlertDialogBuilder.create()` 通过 `MaterialDialogs.getDialogBackgroundInsets` 读取主题 `backgroundInsetTop/Bottom/Start/End`，未覆写时默认取 `mtrl_alert_dialog_background_inset_top/bottom`——竖屏为 **80dp**、横屏为 24dp。窗口背景被包进 `InsetDrawable` 向内缩进，而窗口内容（`decorView` / `customPanel`）并不随之缩进；无标题无按钮栏的自定义弹窗底部按钮区恰好落在背景底部内缩的透明条带里，看起来就是「按钮在弹窗外」。此外 `setDialog()` 在 `show()` 前改 `getAttributes()` 只改 width 未保证 height 为 `WRAP_CONTENT`。
- **修复**：
  1. 两端 `LiveDialog.init()` 使用 builder 链式 `setBackgroundInsetStart(0).setBackgroundInsetTop(0).setBackgroundInsetEnd(0).setBackgroundInsetBottom(0)` 后再 `create()`，使背景铺满整个窗口、完整包裹底部按钮。
  2. `dialog.show()` 后显式 `dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)`（电视端宽度沿用原自适应公式）。
  3. `fitRecyclerHeight` 的初始列表上限改为：屏幕可视高度 − 实测非列表高度（按钮区高度含上边距 + 根布局上下 padding + `decorHeight - rootHeight` 正差值）− 56dp 安全留白，上限仍为 264dp（电视）/ 296dp（leanback），下限 64dp；之后继续以按钮底边屏幕坐标与 `min(窗口 decor 底边, 可视区域底边)` 闭环比较压缩复测（最多 8 次）。
- **豆瓣列表「切几次接口才出来」根因**：
  1. **Fragment 按 tag 复用了旧实例**：0064 在旧 `PageAdapter` 上用 `getItemPosition = POSITION_NONE` + `notifyDataSetChanged()`。`FragmentStatePagerAdapter.destroyItem` 只是把 `remove` 加入当前事务延迟提交，`populate()` 阶段 `instantiateItem` 调 `FragmentManager.findFragmentByTag(name)` 仍能按相同位置 tag 找到尚未移除的旧 `TypeFragment` 并重新 attach——它的 `arguments` 里仍是**上一个站点的 `key`/`typeId`**，且 `BaseFragment` 的 `init` 一次性标记已为 `true`，不会再执行 `initData()` 重新请求。只有多切换几次、某些位置上的旧 Fragment 真正被移除后碰巧新建了带正确参数的新实例，列表才出现。
  2. **`VodAdapter.addAll` 起始位置多算 1**：`int position = mItems.size() + 1;` 在空列表首次插入 N 条时发出 `notifyItemRangeInserted(1, N)`，RecyclerView 认为索引 0 的旧项原本就存在，从位置 1 起整体错位，首屏无法正常绑定。
- **修复**：
  1. `VodFragment` 新增 `rebuildPages()`：先从 `getChildFragmentManager().getFragments()` 找出全部 `TypeFragment`，用 `beginTransaction().remove(...).commitNowAllowingStateLoss()` **同步提交移除**（立即从 FragmentManager 移除列表清除，后续 `findFragmentByTag` 必然为空），再 `setAdapter(new PageAdapter(fm))` 并定位第 0 页。`homeContent()` 与 `setAdapter(result)` 统一调用 `rebuildPages()`，移除 `POSITION_NONE` 刷新方式。
  2. `VodAdapter.addAll` 改为 `int position = mItems.size();`。

## 七十一、0066：手机直播弹窗对齐电视端与点播页首次空白根治（6 个文件，修改 6）

需求：0065 装机实测反馈「弹窗超出屏幕」「点播页首次打开还是没列表，在切换到其它源的接口后再切换回豆瓣搜索就有了」，要求手机直播弹窗直接改成和电视端一样。

- **手机直播弹窗越界根因与对齐方案**：
  1. **两端弹窗主题不同**：电视 `BaseTheme` 是 `Theme.MaterialComponents.Light.NoActionBar`，其 `MaterialAlertDialogBuilder` 经 `ThemeOverlay.MaterialComponents.MaterialAlertDialog` 生成 M2 弹窗（`mtrl_alert_dialog`）；手机 `BaseTheme` 是 `Theme.Material3.DayNight.NoActionBar`，弹窗 builder 叠加的是 `ThemeOverlay.Material3.MaterialAlertDialog`（`MaterialAlertDialog.Material3`、M3 布局与背景 ShapeDrawable 宏、M3 窗口动画/内边距），两端并非同一套弹窗窗口样式。
  2. **首帧列表先用固定大上限测量**：0064/0065 首次 measure 前列表上限固定 264dp（或 296dp），在横屏、小屏或字体放大时，「列表 + 按钮区 + padding」首帧高度就超过屏幕可视高度，窗口居中重力导致上下越界，事后再 `post` 压缩也可能留下位置/背景残差。
  3. **修复**：
     - 手机 `res/values/styles.xml` 新增 `LiveSourceDialog`（`parent="Theme.MaterialComponents.Light.Dialog.Alert"`），手机 `LiveDialog` 用 `ContextThemeWrapper(activity, R.style.LiveSourceDialog)` 构建 `MaterialAlertDialogBuilder`，与电视端弹窗样式体系一致；保留四向 `backgroundInset` 置 0。
     - 手机 `LiveDialog` 的字段与构造结构、列表装饰 `SpaceItemDecoration(1,16)`、`dialog_live.xml`（296dp 上限、12dp 按钮边距、16dp 根 padding）及 `setDialog()` 宽度公式（`max(屏宽×0.4, 300dp)` 且不超过 `屏宽-24dp`）与 `show()` 前设置 `params.width` / `WRAP_CONTENT` 顺序全部对齐电视端（仅保留手机 `create(Fragment)`、`FileChooser.from(fragment)` 回调差异）。
     - 新增 `initialMaxHeight()` 在首次 measure 前即按 Activity 窗口可视高度（`getWindowVisibleDisplayFrame`）扣除非列表预留 `140dp` 计算列表上限（64dp~296dp），首帧就不超出屏幕；显示后 `fitRecyclerHeight` 用实测 `nonList = root.getHeight() - recycler.getHeight()` 精确修正并复核按钮屏幕坐标。
- **手机点播页首次空白的真实根因（与切源两次才出列表完全对应）**：
  1. **`VodFragment` 自身从不主动发起首次首页加载**：`homeContent()` 只被 `setSite()`、`onRetry()` 和 `RefreshEvent.VIDEO` 广播调用，`initView()`/`initData()` 均未调用。首次进入点播页只能被动等 `MainActivity` 在接口加载成功回调里发的一次性非粘性 `RefreshEvent.video()`；若在 Fragment 未就绪/未订阅或恢复视图时错过，点播页就只停在进度条。而切到别的源再切回豆瓣会走 `setSite()` → 直接调用 `homeContent()`，所以列表立刻出来。
  2. **`onResume` 早于配置解析完成时 home key 为空**：Fragment 首次恢复时若 `VodConfig.load` 还没写入 `home`，直接请求会拿空站点 key 发无效请求，挤占/取消后续真正首页请求。
  3. **`SiteViewModel.execute` 线程池引用竞态**：字段 `executor` 每次请求重新赋值，内层任务却写 `executor.submit(callable)`（读字段而非本次池子）。连续触发两次请求时，前一个外线程会把 `callable` 投递进后一个新建的池子里执行，与取消/中断交错，导致首次请求结果被取消或被另一请求结果覆盖。
  4. **首页 Tab 只读一次 `getParent().getResult()` 快照**：若子页 `initData` 触发时父页 `mResult` 尚未就绪或结果后来更新，首页 Tab 没有再次订阅刷新机制。
  5. **修复**：
     - `VodFragment` 覆写 `initData()` 调 `homeContent(false)` 首次必主动加载；`homeContent(boolean force)` 对空 `key` 跳过并等待配置完成后的 `RefreshEvent.video()`，对相同 `key` 正在进行的请求做去重（手动重试 `onRetry` 与切站 `setSite` 传 `force=true` 强制刷新）；切源加载期间不再清空 `mAdapter` 把 pager 置 0 页。
     - `TypeFragment` 新增 `observeHomeResult()`：`isHome()` 时通过 `parent.getResultLiveData()` 订阅父页 `mViewModel.result`（生命周期绑定子页 `getViewLifecycleOwner()`），结果晚到或更新都会清空旧列表并自动重填推荐页。
     - `SiteViewModel.execute` 改为 `final ExecutorService pool = Executors.newFixedThreadPool(2); executor = pool; pool.execute(...)`，内部统一 `pool.submit(callable)`，每次请求严格在自己的池子里提交。
     - 保留同步移除全部旧 `TypeFragment` 再挂新 `PageAdapter` 的 `rebuildPages()`（`FragmentStatePagerAdapter` 不支持覆写 `getItemId`，tag 只按 position，显式移除最稳妥）。

## 七十二、0067：点播首页首次空白根治（1 个文件，修改 1）

需求：0066 装机后反馈「首次打开点播页还是没列表」，并补充「电视端也一样（之前测试有误）」。两端都「切几次源后才出列表」。

- **根因（电视/手机两端共享 `SiteViewModel`，问题在共享层而非手机端 Fragment）**：
  1. 两端点播首页都走 `mViewModel.homeContent()` → `loadHome()`；豆瓣搜索 `cy_douban_search` 为 type==3，经 `getSpider` 从 `spider.jar` 加载 `DoubanSearch` 类。
  2. `DoubanSearch` 经 np.protect 加固。反汇编 `DoubanSearch.homeList` 的字节码可见：内部网络请求全部通过 `Lnp/protect/…;.n()` 反射调用，且方法带 `catches: 0x0002-0x0078 -> Ljava/lang/Exception; -> 0x0079`，`0x0079` 处直接 `new ArrayList + return`——**任何网络异常（含加固壳首次 TLS 握手前静默失败）都被吞掉返回空列表，不向上抛**。
  3. 这与 `JarLoader` 0044 记录的历史问题同源：np.protect 加固 spider 首次 `newInstance+init` 后，网络请求在到达 TLS 层前静默失败（约 2×1s 重试后返回空），表现为「第一次调用返回空、缓存实例 warm up 后第二次调用才成功」。首次进点播页是进程内第一次调 `homeContent`，故空；切源 `setSite` → `homeContent` 是第二次及以后，spider 实例已 warm up，故出列表。
- **修复**：`SiteViewModel.loadHome` 的 type==3 分支改为 `for (attempt=1; attempt<=3; attempt++)` 循环，每次 `homeContent(true)` + `homeVideoContent()`，列表非空即返回；否则 `Thread.sleep(500)` 后重试（至多 2 次）。保留 0043 的空结果诊断日志，新增 `home empty attempt=` 重试日志。因两端共享该代码，一次修复同时覆盖电视端与手机端。对「确实无内容的站点」最多多 1s 延迟，不会无限重试。

## 七十三、0068：电视端分类 tab 点击切页（1 个文件，修改 1）

需求：电视端「触摸方式点击所有分类时弹出的是选择主页源的页面」。

- **根因**：`HomeActivity.onItemClick(Class item)`（`TypePresenter` 分类 tab 点击回调）的上游原始实现为 `if (pager.getCurrentItem()==0) SiteDialog.create(this).show(); else updateFilter(item);`——把「点击分类 tab」误当成「首页选源 / 分类页切换筛选」。遥控器交互下切页靠方向键/焦点移动不经过该回调，故未暴露；触摸屏点击分类 tab 必然触发 `onItemClick`，于是首页下点任何分类都弹「选择主页源」（SiteDialog）。
- **修复**：改为 `int position = mAdapter.indexOf(item); if (position >= 0) mBinding.pager.setCurrentItem(position);`，点击分类 tab 直接切到对应分类页，与手机端 `VodFragment` 分类点击行为一致。`updateFilter` 仍保留在 `dispatchKeyEvent` 的菜单键路径，筛选功能不受影响。

## 七十四、0069：首页源返回空列表时兜底切换（1 个文件，修改 1）

需求：首页只要设为「豆瓣搜索」就不显示列表（电视/手机两端一致）。

- **根因（第三方数据源失效，非 App 源码 bug）**：豆瓣搜索源 `cy_douban_search`（`api=csp_DoubanSearch`，type=3）依赖 `frodo.douban.com/api/v2`。豆瓣后端已于 2026 年强制要求 HMAC-SHA1 请求签名——实测 `GET https://frodo.douban.com/api/v2/movie/hot_gaia?apikey=...` 直接返回 `{"code":997,"msg":"invalid_request_997","localized_message":"签名缺失"}`。spider 内只有固定 `apiKey`（无签名逻辑），其 `homeList` 字节码 `catch → 返回空 ArrayList` 把错误静默吞掉，于是首页列表**恒为空且不向上抛异常**。
- **为什么 0067 重试无效**：0067 对「空列表重试」针对的是「首次 TLS 前静默失败、warm up 后可成功」的偶发场景；而这里是「签名校验必失败」的确定性空列表，重试多少次都一样。
- **修复**：`SiteViewModel.homeContent()` 里 `loadHome` 返回 `result.getList()` 为空时，同样调用 `tryFallbackHome` 兜底；`tryFallbackHome` 改为优先选「list 非空」的源（首页推荐依赖 list，退而选 types 非空的源），并把「临时切换 + 提示」逻辑抽为 `pickHome`。兜底仍为内存级 `setHomeTemp`，不写回配置。

## 七十五、0070：首页兜底同源与来源小字提示（5 个文件，修改 5）

需求：0069 后「切到豆瓣荐片再切回豆瓣搜索有列表，但分类与豆瓣荐片不同」，且标题栏仍显示豆瓣搜索；要求在同步标题栏的基础上加小字提示从哪个站点跳转而来，并落地方案 1+2。

- **根因**：分类栏（`TypeAdapter`）取自 `SiteViewModel.homeContent()` 发出的 `Result.getTypes()`，列表取自同一 `Result.getList()`，而分类页请求 key（`PageAdapter.getItem()` → `TypeFragment.getVideo()`）取自 `VodConfig.get().getHome()`；0069 的 `pickHome()` 只 `setHomeTemp` 改了 home 与返回 `Result`，没有同步标题栏，且 `tryFallbackHome` 遇到「list 非空但无分类」的源会直接 `pickHome` 并丢弃已记录的 `typesSite`，再加上 `VodFragment.homeContent()` 在异步结果到达前就用旧站点 key 提前 `rebuildPages()`，造成分类、列表、标题栏、子页 key 三方错位。此外 `csp_DoubanSearch`（`DoubanSearch.CLASSES`）与 `csp_Douban`（`COLLECTIONS/GENRES/SORTS`）本来就是两套独立硬编码分类表。
- **方案 1（同步 + 来源小字）**：`SiteViewModel` 新增 `volatile String fallbackFrom`，`homeContent()` 开头清空、`pickHome()` 记录来源站点名；手机端 `VodFragment.setAdapter()` 与电视端 `HomeActivity.setTypes()` 在兜底结果到达后重新调用标题栏设置，并按 `fallbackFrom` 显示/隐藏两端标题栏下方的小字 `@+id/fallbackHint`：「已从 X 自动跳转至 Y」；手机端去掉 `homeContent()` 中异步结果到达前的提前 `rebuildPages()`，统一由 `setAdapter()` 重建。
- **方案 2（候选同源）**：`tryFallbackHome` 优先选 `list` 与 `types` 同时非空的源立即命中；否则分别保留 `typesSite` 与 `listSite` 候选，遍历结束后优先 `listSite`、次选 `typesSite`，不再因后续站点 `list` 非空而覆盖丢弃已记录的 `typesSite`。兜底仍为内存级 `setHomeTemp`，不写回配置，重启恢复。

## 七十六、0071：首页站点记忆修复与首页一键绑定短剧/音乐/动漫站点（16 个文件，新增 2，修改 14）

需求：修改点播首页站点后「改完立即跳走、重启后也丢失」；同时把短剧站点和音乐站点的添加改到首页（把当前站点设为短剧或音乐），并新增动漫站点。

- **首页站点记忆根因**：`setHome()` 确实把 `config.home(key).save()` 写入数据库（日志 `parseConfig ok home=cy_douban_search` 每次启动都能读回用户选择），但 0069/0070 的 `pickHome()` 调 `setHomeTemp()` 直接覆写内存 `VodConfig.home` 和全部站点的 `activated` 标记；`cy_douban_search` 的 frodo API 已失效，因此每次启动都会触发空列表兜底，选源弹窗高亮、标题栏与首页内容全指向兜底站，看起来像「没记住」。
- **记忆修复**：`VodConfig` 新增 `tempHome`（自动兜底临时源）与 `portalHome`（外部固定页源），`getHome()` 按「portalHome > tempHome > 用户持久化 home」返回当前生效站点；新增 `getSavedHome()`（用户持久化的首页站点）并让 `getHomeIndex()` 与 `SiteDialog` 高亮只认它；`setHome()` 显式修改首页站点时清空两级临时源；`SiteViewModel.homeContent()` 每次主动加载前 `clearTempHome()` 重试用户选的站，兜底改调 `setTempHome()` 且不再改 `home` 与 `activated`。因此首页仍可展示兜底列表与「已从 X 自动跳转至 Y」提示，但用户设置与选源高亮始终记住所选站点。
- **专页源改到首页**：两端首页顶栏新增 `@+id/portalSite`「专页源」按钮，点击调 `PortalSite.bindCurrent()`，把当前首页站点（取 `getSavedHome()`）一键绑定为短剧站点 / 音乐站点 / 动漫站点，弹窗同时显示各槽位当前绑定，再次点击已绑定项取消绑定；新增 `SLOT_ANIME` / `PREF_ANIME` 与两端 `AnimeActivity`（action `com.fongmi.android.tv.anime` / `${applicationId}.anime`）；设置页移除旧的「听歌页源」「短剧页源」挑选入口，旧已保存的 `Prefers` 绑定继续有效。

## 七十八、Android 4.4 上的已知边界

1. **TLS**：`SSLCompat` 在 API 19 上为 okhttp3 与 `HttpsURLConnection` 默认工厂（0037 起）打开 TLS 1.1/1.2、全量 TLS cipher 与 SNI（0038 起），0039 起优先使用捆绑的 BouncyCastle BCTLS 纯 Java JSSE 提供 GCM/SHA256/SHA384 套件并信任全部证书；但仅支持 TLS 1.3 的站点仍无法连接（BCJSSE 1.68 最高 TLS1.2，这是实现限制）。
2. **FFmpeg 扩展**：`nextlib-media3ext` 的原生库声明 `minSdk 21`。本补丁已把其构造失败降级为“跳过 FFmpeg 扩展、使用内置解码器”，不会崩溃；若设备上扩展可加载则功能保持。
3. **QuickJS**：`quickjs/libs/wrapper-android-release.aar` 原生库声明 `minSdk 21`，manifest 用 `overrideLibrary` 放行。若个别 4.4 ROM 加载 `libquickjs-android-wrapper.so` 失败，依赖 JS 引擎的爬虫源会不可用，但不会影响应用启动与其他播放方式。
4. **leanback 全屏遮罩**：0041 起 XML 不再声明 `android:foreground="@drawable/selector_video"`，仅 API 23+ 由 `VideoActivity` 动态添加焦点描边；API 19–22 全屏播放时不再有清不掉的白边。
5. **状态栏**：手机版 `setStatusBarColor` 在 API < 21 跳过。
6. **x86**：工作流默认只构建 `armeabi_v7a` 与 `arm64_v8a`；`x86` flavor 可手动加入 `abis` 输入，但上游 `zlive/forcetech/tvbus` 仅带 `armeabi-v7a` 原生库，x86 设备缺少对应原生能力。
7. **Android 4.4 不存在 64 位系统**：`arm64_v8a` 产物用于现代设备安装 4.4 基线版本；纯 4.4 电视盒子/手机请选择 `armeabi_v7a`。
8. **jar 源首次下载**：`csp_` 站点的 jar 首次使用需从配置里的地址下载（例如本配置指向 `www.gitlink.org.cn` 的 4.78 MB jar）。若设备到该地址不通或下载失败，0015 起会写入日志并弹「加载失败：…」（下载失败重试一次、单次超时 120 秒）；如设备网络始终无法访问该地址，可把 jar 拷到设备后把配置的 `spider` 改成 `file:///sdcard/…/spider.jar;md5;…` 本地路径使用。
9. **解析内核与线路**：4.4 默认启用 leanback APK 内置的 X5（46914/46279 内核，兼容 API 19），请勿升级 TBS SDK 或 `x5.tbs.apk` 到新版（新版官方只支持 Android 6.0+）；解析失败会自动尝试最多 4 条线路，全部失败时弹「解析失败：…」。若解析页依赖现代 JS 仍失败，优先在配置里使用 type=1 JSON 解析接口，不依赖 WebView。
10. **老电视用手机推送剧集包**：Android 5/9 以下电视若无法运行现代 JS 源，可在 Android 9+ 手机端的选集弹窗点「推送到电视」，把当前线路全部已解析直链一次性发到电视；电视端按标准剧集列表连续播放，不依赖 JS/WebView。剧集包上限 500 集 / 2 MB，直链时效以手机解析时刻为准。若配置内同时定义了 `push_agent` 隐藏站点（`api=csp_Push`），0023 起剧集包优先于该站点，不会再只显示 1 条假剧集。
11. **手机版 AI 功能（0018）**：需用户自备 OpenAI 兼容或 Gemini 的 API Key 并联网，调用费用自理；Key 只保存在本机 `Prefers`，不会上传到本项目。AI 字幕/音轨翻译要求 Android 5.0+，OCR 要求 Android 7.0+，低版本点击会提示需要更高系统而不会崩溃；AI 字幕翻译与 AI 音轨翻译仅 EXO 播放器支持，OCR 截取的是片源画面帧，EXO/IJK 均可用；电视版不提供这些入口。AI 字幕翻译为整批 24 条送模型，可能对个别语气词/断句做合并改写，字幕时间轴不变；音轨翻译约 4 秒窗口 + 网络耗时，整体约 6 秒延迟，属于辅助理解而非精确实时字幕；OCR 由多模态模型直接识别并翻译，清晰硬字幕效果较好，花体/竖排/复杂背景/遮挡时可能漏字误识，且显示会滞后画面约 1–3 秒。
12. **未移植的影视功能**：mpv 引擎与 libass 字幕渲染（依赖 `lib-mpvplayer-release.aar` 与新版 media3，本版 media3 1.4.1 无法使用）、新版影视的可安装模块化爬虫运行时（Python/Node/NewPipe/mpv 等整代架构）未移植；0031 已在手机端单独接回老版 `:pyramid` Python 引擎（Chaquopy 3.8），0033 进一步在 Android 5.0+ 电视版 `leanbackPy` 接回同一引擎（4.4 电视版仍不含 Python）；现有 EXO/IJK + AI 字幕翻译/OCR 可作为替代方案。
13. **推送剧集的局域网前提（0019）**：手机与电视必须在同一路由器/热点下且未开启 AP 隔离；电视端本应用需保持运行（服务在进入首页时启动、退出应用时停止，端口默认 9978，被占用时自动顺延）；UDP 广播发现依赖路由器转发局域网广播，若被拦截会自动回落到各网卡 /24 段 TCP 探测（最多 3 个子网、每地址 800ms 超时，约 2–4 秒）；部分 Android 16/17 系统需要授予本地网络权限（弹窗首次打开时会申请）。跨网段/AP 隔离环境请用「+」手动输入电视端 IP，若仍连不上即为网络本身不通。
14. **IJK 降级与加固爬虫（0020）**：设备上 IJK 原生库不可用（常见于旧版 `libplayer.so` 残留）或加载失败时，应用自动降级为 EXO/系统播放器，不再崩溃，但部分仅 IJK 支持的场景不可用；重装应用或清除应用数据可清掉旧原生库残留，一般可恢复 IJK。经 `np.protect` 等工具加固的爬虫 jar 若在 Android 4.4 上初始化失败，应用会先换新类加载器重试一次并在提示/日志中说明，同时首页会自动临时切换到配置中其他已缓存站点（不写回配置，下次启动仍按原首页尝试）。
15. **加固爬虫 dex 自动补丁（0021）**：Android 4.4 加载爬虫 jar 前会自动把 dex 中对 `SigningInfo`/`Base64$Decoder`/`Base64$Encoder`/`Path`/`ThreadLocalRandom` 的 `check-cast` 改为 `Object` 并生成同目录 `*.p21.jar` 副本（原 jar 不改动，Android 5.0+ 不做处理）；首次加载因需重写整个 jar 会多耗时约 1 秒到数秒，日志 `DexPatch` 会记录补丁处数。该方法只修复「类校验因缺失平台类型失败」这一类问题；若加固 jar 在 4.4 上仍有其它不兼容（例如实际执行到依赖 `java.util.function.*` 的方法），应用仍会按 0020 的逻辑重试并临时切换其他站点，并在日志/提示中给出原因。
16. **第三方配置/爬虫的远端解析接口失效（0022）**：配置中的 `csp_App99`「半日 • APP」等 APP 类爬虫，其播放地址由远端 `/app/vodParser` 解析接口生成；若这些第三方接口超时/403/下线（实测 2026-12-24 其 9 个解析接口全部失效），对应 `type=1/4` 的播放线路会返回空地址，0022 只做空地址防御与可读提示（不再只显示「错误代码：-1」）并自动切换其他线路，无法代第三方接口解析出播放地址；请改用配置中仍有直连（`type=0`）线路的站点，或在源站恢复后重试。
17. **安装期「木马/病毒」提示（0025）**：0004 已移除自更新，0025 删除随之无用的 `REQUEST_INSTALL_PACKAGES` 权限并把 CI 兜底自签 DN 从 `CN=CI` 改为可读名称，可降低国产 ROM/安全中心的启发式误报；但动态加载爬虫 jar、明文 HTTP 影视源、全部文件访问、开机自启与非官方签名仍可能被标记为风险，属误报而非恶意代码。若需彻底消除非官方签名告警，请配置自己的固定正式 keystore（见 `GITHUB-BUILD.md` 第四节）并在安装前卸载官方原版。
18. **安装期「木马/病毒」提示（0026）**：0025 移除冗余安装权限后若仍告警，0026 进一步删除内嵌 ELF 代理 `go_proxy_video`（8.5 MB）及 `Go.java`、所有 release 排除 46 MB 嵌套 `x5.tbs.apk`、去掉 `chmod 777` shell 调用、移除 DUMP receiver 与定位权限，已实质消除主要启发式特征；动态加载爬虫 jar、明文 HTTP、全部文件访问、开机自启、官方包名 + 非官方签名仍可能触发部分安全引擎告警，属误报。彻底消警需自有正式 keystore 固定签名（见 `GITHUB-BUILD.md` 第四节），必要时使用独立 applicationId。
19. **包名切换（0027/0028）**：`applicationId` 由官方 `com.fongmi.android.tv` 先改为 `com.oktv.kitkat`（0027），再缩短为 `com.ok`（0028），避开国产 ROM 按 TVBox/OK影视包名黑名单的木马拦截；升级需先卸载任一旧包名版本，且应用内部收藏/历史等本地数据库不迁移（外部配置与调试日志路径不变）。手机端与电视端需各自安装同名新包，局域网发现/推送协议与包名无关，可混用新旧版本互通。
20. **默认配置与 EPG（0029）**：默认点播与直播地址均为本地 `file://tvbox/api.json`（`/sdcard/tvbox/api.json`），文件不存在时启动静默跳过、不弹错；若需恢复空白配置，在设置页点播/直播弹窗中清空地址保存即可（点播清空后回到未配置状态）。EPG 默认 `https://epg.zsdc.eu.org/t.xml.gz` 仅对从未保存过 EPG 的用户生效，用户清空后保持为空。默认本地配置文件由用户自行维护，应用不内置、不下载。
21. **X5 内核（0026 之后）**：release 包已不再内置 46 MB 的 `x5.tbs.apk`，应用内「下载 X5 内核」地址为本机服务 `/x5.tbs.apk`（优先 `/sdcard/TV/x5.tbs.apk`，其次 `/sdcard/Download/x5.tbs.apk`，否则读 assets——release 已排除，会 404）。因此未手动放置内核文件时电视版会回退系统 WebView；Android 4.4 系统 WebView 为 Chromium 33，对现代解析页兼容性有限。
22. **推送剧集渐进式更新（0030）**：手机选中电视后先停止本机播放并保存进度，推送完成后**不会自动恢复**手机播放，需要用户手动重新播放；首包只解析当前集及其后 2 集，其余剧集在后台每 5 集一批解析并增量推送，任一增量包失败（电视端断连/切剧/`IGNORED`）会停止后台任务并提示已更新集数，已推送成功的部分仍可在电视端播放；剧集包上限仍为 500 集 / 2 MB（整包始终携带全部集名占位，集数极多时受 2 MB 限制）；手机端未解析集在电视端不可见，待后续增量包到达后才出现；电视端增量刷新仅在推送剧集播放页生效，若用户已退出该剧或切换到其他剧集则不打断当前页面；推送历史键自 0030 起追加剧名，旧历史靠 `vodName` 匹配恢复，若旧记录剧名与本次不一致则不会恢复进度；电视端建议与手机端同时更新到 0030：旧电视端没有 `episodes_info`（手机端按未播放过从第 0 集开始）也不识别 `mode=update`（增量包会被当作新剧集包保存并重新打开播放页，打断当前播放），因此渐进更新的「不打断播放」体验需电视端为 0030 版本。
23. **手机版与电视完整解析版 Python 源（0031/0033）**：手机版与 0033 新增的 `leanbackPy` 电视版接回 `:pyramid`（Chaquopy Python 3.8），`minSdk` 为 21（Android 5.0+）；Android 4.4 设备无法安装这两版，但 4.4 电视版（`leanback`）继续保持 `minSdk 19` 且不含任何 Python 运行时，可照常在 4.4 电视上使用。含 Python 的 APK 体积增加约 11.8 MB（压缩后），引入 `libpython3.8.so` 等原生库与 `assets/chaquopy/`，可能被部分国产 ROM/杀毒引擎重新触发安装期「木马/病毒」误报（0025–0028 的消警措施仍保留，若出现告警请对照检查）；第三方 `.py` 源的可用性与依赖仍取决于源站和老版 pyramid 运行环境，若解析失败请改用 jar/JS 源。首次加载 `.py` 源需启动 Python 解释器，会有数秒初始化耗时；手机向 4.4 电视推送时仅发送解析出的直链与请求头，且 0032 会在推送前探测直链、依赖本机代理时自动换用可直连源，找不到则取消推送。
24. **加固 jar 的 `SignGate`（0036）**：部分加固爬虫 jar（`np.protect`）内置的 `com.github.catvod.spider.SignGate` 在 Android 4.4（Dalvik）上被校验器拒绝（`VerifyError`），0036 由应用自身（`catvod` 模块）提供同名同包替代类，行为为“放行”——不联网拉取公告/更新、不弹提示、不阻断站点，因此加固 jar 原本自带的启动公告、版本提示、签名校验门在 4.4 版上**不会出现**（属预期取舍）；由于替代类位于应用自身类加载器且类加载父优先，该行为对**所有 Android 版本、三端 flavor 一致生效**（Android 5.0+ 同样不会再加载 jar 内原 `SignGate`，也不会出现其公告/更新提示）；若后续换成其它加固方案或其它门禁类名（不叫 `SignGate`），需另加对应替代类，届时仍会退回 0020 的重试/提示与首页临时回退逻辑。
25. **jar 子优先类加载与 TLS 默认工厂（0037）**：0037 起爬虫 jar 内 `com.github.catvod.net./utils./bean./api./js.` 由 jar 自己的 `JarDexClassLoader` 优先加载，避免命中宿主同名类；`crawler` 接口与 0036 的 `SignGate` 替代类仍来自宿主。若将来宿主 catvod 升级、主动为 jar 提供共享接口，需注意子优先会遮蔽宿主同名实现；另外 0037 后 `HttpsURLConnection.setDefaultSSLSocketFactory` 与 `setDefaultHostnameVerifier` 为全局信任全部（TVBox 爬虫生态的必要条件），不要在同一进程内接入需要严格证书校验的敏感服务。
26. **4.4 HTTPS 站点连通性（0038）**：0038 补齐 SNI 与全量 TLS cipher 后，仍可能遇到第三方站点后端下线、风控 403、只支持 TLS1.3 或需要现代加密套件/HTTP2 的情况；启动日志中的 `SSLCompat init/socket`、`SSLProbe HttpsURLConnection/OkHttp`、`JarDexClassLoader child-first` 可用于区分「4.4 TLS/SNI 失败」与「站点侧拒绝」。若 `SSLProbe` 显示原生与 okhttp3 都失败而站点在手机/PC 正常，通常是服务端只支持 TLS1.3 或出口网络限制，属系统/服务端边界。
27. **4.4 TLS1.2 GCM 套件（0039）**：0039 起 `SSLCompat init provider=BCJSSE` 表示纯 Java BCTLS 已接管，若仍显示 `provider=system` 说明 BCJSSE 初始化失败（检查日志 `BCJSSE unavailable`）；捆绑 BC 1.68 使 APK 增加约 0.4 MB，且全局默认工厂为信任全部证书的 BCJSSE，不要在同一进程内接入需要严格证书校验的敏感服务。
28. **4.4 全屏与 4K 播放（0040/0041/0042）**：0041 已移除 API 19 上无法清除的白色焦点边框并强制全屏 Zoom 铺满；0042 把「窗口背景置黑」限制为仅全屏播放时生效、退出全屏恢复壁纸（详情页不再整页变黑），并修正退出全屏时小窗被强制 ZOOM 的时序问题；若仍有白边，可对照日志 `KitkatUI [full] ... flags=... decor=WxH pad=l,t,r,b bg=... video=WxH@V resize=...` 判断是窗口未铺满、DecorView 被加了内边距还是电视 HDMI 输出分辨率/过扫描（overscan）设置问题；4K H.265 源在 4.4 上仍受纯 Java TLS 与软件解码能力限制，可在播放控制菜单切换「缩放」或较低码率线路。
29. **豆瓣等加固 jar 站点列表时有时无 / 重载后全空（0043）**：0043 起单个加固 spider 失败不再清空同 jar 其他站点与类加载器，配置重载复用已有 `DexClassLoader`；若更新后仍出现空列表且日志出现 `home empty raw len=0` / `category empty` / `detail empty` / `search empty`（带 spider 类名与原始返回长度），说明请求仍未发出或站点返回空，请回传含 `JarLoader`/`SiteViewModel` 行的日志；加固壳 `np.protect` 内部无法插桩，只能依据有无 `SSLCompat socket provider=` 判定请求是否发出。
30. **部分站源搜索无结果 / 网盘爬虫 VerifyError**：4.4 上 25 个站点返回空列表属源站搜索接口未命中或已失效，10 个网盘/聚合类爬虫因加固 jar 的 Dalvik 字节码校验失败无法实例化；两者都不能通过客户端 TLS 修复解决，换用有结果的站点或更新 spider.jar 即可。
31. **同进程重开列表消失（0044）**：0044 起 `JarLoader` 不再因 `HomeActivity` 重建（`VodConfig.clear()` → `jarLoader.clear()`）而销毁已成功创建的加固 spider 实例，重开直接复用原实例（日志 `JarLoader: spider reuse key=...`）；仅在站点 `ext`/`api` 变化或 `getSpider` 失败重试时才重建（`spider changed key=... rebuild` / `resetSpider key=...`）。若重开后仍无列表，先看日志有没有 `SSLCompat: socket provider=`：有 → TLS/网络侧问题；没有 → 请求在加固壳内静默失败（可看是否有新增的 `SSLCompat: createSocket failed ...` 区分工厂建连失败），此时可把应用从最近任务划掉（结束进程）后冷启动，或等待后续「退出即结束进程」兜底版本。
32. **EXO 直播卡顿与 EPG（0045）**：0045 后 EXO 直播不再强制最高码率，多码率 HLS 会按带宽估计选档——若源最高档本身就低于 1080p，画面清晰度可能低于旧版（属预期取舍，可在播放设置切「软解/换线路」验证）；直播缓冲 2s 起播 / 4s 恢复，弱网下比旧版更快进入播放但抗抖动余量更小，若仍卡顿可对照 `ExoDiag` 日志（`dropped=` 丢帧数、`bandwidth=` 带宽估计 kbps、`load done ... elapsed=` 分片耗时）判断是带宽不足还是解码跟不上——`dropped` 持续增长说明 4.4 CPU 硬/软解跟不上 1080p（建议换 IJK 或较低码率线路），`bandwidth` 低且 `load elapsed` 长则是网络/TLS 吞吐问题。EPG：用户在设置里显式保存的 EPG 现在优先于直播源自带 `url-tvg`（想用源自带的请清空设置里的 EPG 地址）；EPG 下载/解析移到进程级后台线程 `epg-loader`，退出直播页不再中断，切回直播后若当天已下载完成直接复用；首次进入直播后 EPG 需要下载 788 KB gzip + 解压 + 解析数万条节目（4.4 上约几十秒），期间节目单显示为空属正常，可看日志 `EpgParser: download done / gzip done / parsed / start done bound=` 进度；`cache hit` 表示命中当天缓存不再下载。
33. **外部文本注入（0046）**：电视端新增 `TextInputReceiver`（`exported`，`com.fongmi.android.tv.text` / `com.ok.text`），任意同机应用都能把文本注入当前输入框并整段替换，这既是需求也是风险点，不需要时可自行在清单里加 `android:permission` 收紧；注入依赖「有输入框正在聚焦」或「窗口内只有唯一输入框」，若目标页面上有多个输入框且焦点停在按钮上，只会命中「唯一输入框」的页面（搜索页、EPG/UA/代理/接口弹窗），字幕搜索这类含两个输入框的弹窗需先点中其中一个再发送。
34. **EPG 解析提速（0047）**：`EpgParser` 改为流式解析并新增 `.idx` 解析索引，首次下载仍需解析 7MB XML（4.4 上比 0045 的 79 秒大幅缩短，具体看日志 `parsed ... elapsed=`），当天 app 重启后 `cache hit` 直接读索引（`cache parsed ... source=index`）；若解析又变慢，先看 `source=` 是 `index` 还是 `xml`（`xml` 表示索引缺失/过期/损坏，本次重新解析后会补写），再对照 `parsed ... elapsed=` 判断是设备性能还是数据源变大。
35. **外部固定源点播页（0048）**：听歌页 / 短剧页固定使用「设置 → 自定义」里从点播接口 `sites` 选的源，复用点播接口与 UI，退出后自动恢复默认首页；若页面打开后显示的是默认首页，先看日志 `PortalSite: apply miss` 确认 `key` 是否仍在当前接口的 `sites` 中（换接口或源 key 变化后需重新在设置里选一次）；两个页面内刻意禁用切站，避免误改默认首页，切源请回设置页操作。
36. **直播(导入) 源（0049）**：`LiveConfig` 解析完直播接口后会在列表末尾固定追加「直播(导入)」源，内容取自 `/sdcard/tvbox/live_import.txt`；在直播源弹窗点「导入 txt / m3u8」选文件即可替换导入内容并自动选中。若导入后列表为空或提示读取失败，先看日志 `LiveImport: readUri failed` / `import ok ... groups=`；重复导入会替换（不追加）现有导入内容，避免 m3u8 与 txt 混拼导致解析错乱；导入源不会改动接口里原有的「直播1 / 直播2」源，也不会写回直播接口配置。
37. **直播导入网络 URL 与本地 m3u（0050）**：直播源弹窗点「网络导入 URL」填入 http/https 链接即可下载并导入，点「本地导入 txt / m3u / m3u8」可选 `.m3u` 文件；两种入口都会替换（不追加）`/sdcard/tvbox/live_import.txt` 的内容并自动选中「直播(导入)」。网络导入失败先看日志 `LiveImport: importUrl start/empty/invalid url=` 与 `OkHttp: string failed`，本地导入失败看 `LiveImport: readUri failed`；网络链接必须是直接返回文本（txt / m3u / m3u8）的地址，不能是网页或需要登录的页面。若 `.m3u` 中节目行是相对路径，播放需依赖该文件所在目录或改用绝对 URL。
38. **直播(订阅) 自动更新（0051）**：直播源弹窗点「订阅网络地址」填入 http/https 的 txt / m3u / m3u8 地址即可保存订阅，列表末尾新增「直播(订阅)」源；每次打开直播页都会在后台重新下载并更新该源列表，当前正在播放频道时不会打断播放。留空地址可取消订阅并清空缓存。订阅地址保存在 `live_subscribe_url`，内容缓存 `/sdcard/tvbox/live_subscribe.txt`；若列表未更新，先看日志 `LiveSubscribe: sync ok / sync empty response / sync no channel / sync error`（以及 `OkHttp: string failed`），订阅链接须直接返回文本、不能是需登录的网页；下载失败时会保留上一次成功缓存而不是清空。
39. **直播换源跨源补线（0052）**：直播1 的某频道（如中央1台）自身线路全部换源失败后，会在后台扫描其他直播源（直播2…）的同名频道，把未尝试过的线路追加到当前频道换源列表末尾继续自动换源；当前直播源仍是直播1、频道列表与选中项不变，也不写回配置或缓存；附加线路使用其源频道自己的请求头/格式/DRM。同名匹配按归一化频道名（如「中央1台」「CCTV-1综合」→ `cctv1`），因此其他源里命名差异较大或没有同频道的不会命中；其他直播源需先下载解析（首次失败时可能多等几秒），若列表未出现跨源线路先看日志 `LiveCross: append ok / append none / load live error / append error`。长按直播控制条的「换源」按钮可开关该功能（`cross_source`，默认开）。
40. **订阅源点击列表播错频道（0053 已修）**：进入「直播(订阅)」后后台会自动重新下载订阅地址并重建列表；正在播放时采用静默刷新，只替换分组/频道数据并把正在播放的频道按「分组名 + 频道名 + 当前线路 URL」绑定到新列表，不重新起播。若刷新完成前就点击旧列表，仍可能点到缓存里的旧线路；判断订阅是否已更新可看日志 `LiveSubscribe: sync ok url=... groups=...` / `sync skip stale apply`，或在直播页重新点一次该频道。订阅源内容变化后旧地址可能被复用为广告流，尽量保持缓存为最新一次成功下载的内容。
41. **订阅源进入先刷新（0054）**：进入/切回「直播(订阅)」现在会先等一次网络刷新出结果（页面显示进度）再展示列表并起播，因此进入订阅源会比之前慢一次下载耗时；刷新失败时会提示「订阅刷新失败，已使用上次缓存的列表」并回退旧缓存，此时旧线路仍可能已失效/被改播别的台，建议检查网络后重新进入订阅源或切换到别的直播源再切回。若仍怀疑列表不是最新，可在直播页点「换源」或重进直播页触发刷新，日志看 `LiveSubscribe: sync ok ... groups=...` / `sync skip stale ...`。
42. **直播源弹窗底部按钮（0055）**：直播源选择弹窗的列表高度现在同时受 `app:maxHeight` 与按屏幕高度计算的上限约束（`屏幕高度 - 240dp`），直播源很多、横屏或小屏时列表内部滚动，底部「本地导入」「订阅网址」按钮始终可见；旧版若仍看不到按钮，可先用遥控器/手指在列表区域上下滑动确认是否能滚到底，或升级到 0055 之后的版本。
43. **订阅源「更新时间」伪分组（0056）**：`guovin/iptv-api` 等聚合源开头的「🕘️更新时间」分组（内含时间戳假频道）在同步与缓存恢复时都会被剔除，不会再出现在列表里，也不会再成为默认选中的频道；如果以后遇到类似的元数据分组（名字含「更新时间/updatetime」或整组频道名都是日期时间），也会被一并过滤。订阅源本身线路质量（部分 IP 被回收后播广告/别的台）仍需在源站侧解决，应用只能在线路连接失败时自动换源，不能识别「能播但内容不对」的流。
44. **直播连接黑名单（0057）**：黑名单只按「线路地址（去掉 `$` 名称后的 URL）」匹配，不区分直播源：同一个地址在直播1、直播2、订阅源里都会被跳过；想恢复某条线路可长按控制栏「拉黑」按钮打开管理对话框逐条移除或清空。当前频道所有线路都被拉黑时不会播放并提示「当前频道所有线路都已在黑名单中」；黑名单记录的地址不会再被自动换源、跨源补线或离线缓存恢复后的重绑选中（离线列表仍会显示，只是起播时跳过）。
45. **直播线路记忆与自动换源（0058）**：线路记忆按「直播源名 + 分组名 + 频道名」分别保存，播放成功（`STATE_READY`）才写入，恢复时先按地址匹配再按序号；同名频道在不同直播源之间互不影响，线路地址变换（源更新/跨源补线）后若地址已不在列表则退回记住的序号。地址加载类错误（`Type.URL`，含 -1 与 -2/-3/-4 等 Exo/IJK 错误码）每条线路只计一次失败并立即换下一条，不再同线路重试；失败上限随线路数放宽（至少 20 条线路+10），极多线路的频道会尝试更久，属于预期行为。
46. **跨源线路记忆（0059）**：线路记忆按「直播源名 + 分组名 + 频道名」保存来源接口名；记住的是跨源线路时，下次打开该频道会先在后台重新跨源补线（读取其它直播源，可能耗时数秒）再定位到那条地址起播，若该地址已被拉黑或其它直播源已没有这条线路，则本次退回本接口线路起播（同一频道不重复尝试，重新选频道或重新进入直播页会再试一次）。
47. **文本广播清空与 a 前缀协议（0060/0061）**：外部向电视端注入文本时可在文本前加字母 `a`（`a内容` 写入「内容」，`a` 清空输入框），接收器剥掉最前面的一个 `a` 后整段替换当前输入框；不带 `a` 前缀的旧广播（含空串）同样可按整段替换/清空处理。接收器仅声明在 leanback 端，手机端没有该广播入口。
48. **文本广播追加模式（0062）**：广播 extra `append=true`（boolean 或字符串 `"true"`）时，剥掉统一前缀 `a` 后在光标前插入文字，不替换输入框原有内容；`append` 缺省或为 false 时维持 0060/0061 的整段替换/清空语义。接收器仅声明在 leanback 端，手机端没有该广播入口。
49. **直播源弹窗分辨率适配（0063）**：列表最大高度在弹窗显示后按窗口实际可用高度与实测按钮区/内边距动态校正；按钮文字折行时自动上下排列；电视端弹窗宽度至少 300dp（不超过屏宽 - 24dp）。低分辨率、竖屏、高密度或系统大字体下，底部「本地导入 / 订阅网络地址」两个按钮都保持可见。
50. **手机版直播弹窗与点播首页兼容（0064）**：两端直播源弹窗在列表为空时也照常显示导入/订阅按钮；按钮位置按屏幕坐标实测闭环校正；手机端点播首页在站点未配置 `categories` 时保留全部分类，首页列表非空显示「推荐」页，为空但有分类时显示分类页并自动加载首个分类。
51. **弹窗背景内边距与手机点播页重建（0065）**：直播源弹窗背景四向 inset 置 0，背景完整包裹列表与底部导入/订阅按钮，按钮底边超出窗口或屏幕可视下沿时自动压缩列表复测；手机端首页结果更新/切站时先同步移除旧 `TypeFragment` 再建新 `PageAdapter`，豆瓣等未配 `categories` 的站点首次切换即按当前站点参数加载首页推荐或首个分类。
52. **手机直播弹窗电视端化与点播首屏加载（0066）**：手机直播源弹窗改用电视同款 MaterialComponents Alert 弹窗主题并复用电视端布局与宽度/窗口参数流程，首帧前列表上限即按屏幕可视高度扣除预留计算，弹窗不再超出屏幕；手机点播页首次进入由 `initData()` 主动加载首页并对同站请求去重，首页推荐 Tab 订阅父页 LiveData 自动刷新，`SiteViewModel` 请求固定使用本次线程池引用。
53. **点播首页首次空白根治（0067）**：电视/手机两端点播首页首次空白、切源两次才出的根因在共享的 `SiteViewModel.loadHome`——np.protect 加固 spider（如 DoubanSearch）首次 `homeContent` 网络调用在 TLS 层前静默失败返回空 list，改为对空结果自动重试至多 2 次（间隔 500ms），缓存实例 warm up 后即可成功，两端一次修复。
54. **电视端分类 tab 点击切页（0068）**：`HomeActivity.onItemClick(Class)` 上游误把「点击分类」当「首页选源/切筛选」，触摸屏点分类弹选源对话框；改为按 `indexOf` 定位后 `setCurrentItem` 切到对应分类页。
55. **首页源空列表兜底（0069）**：豆瓣 `frodo.douban.com` API 已强制 HMAC-SHA1 签名，`DoubanSearch` 首页列表恒空且不抛异常；`homeContent` 里 `loadHome` 返回空 list 也走 `tryFallbackHome`，且兜底优先选 list 非空的源（抽 `pickHome` 复用临时切换+提示）。
56. **首页兜底同源与来源小字提示（0070）**：兜底结果到达后同步手机/电视标题栏，并在标题栏下方用 `@+id/fallbackHint` 小字显示「已从 X 自动跳转至 Y」；去掉异步结果到达前的提前 `rebuildPages()`；`tryFallbackHome` 优先选 list 与 types 同时非空的源、分别保留 typesSite/listSite 候选，使分类栏、列表、标题栏与子页 key 全部同源。
57. **首页站点记忆修复与专页源首页绑定（0071）**：`VodConfig` 分离持久化 `home` 与 `tempHome`/`portalHome`，自动兜底不再覆盖用户保存的首页站点与选源高亮；两端首页新增「专页源」入口一键把当前站点设为短剧/音乐/动漫站点，新增动漫槽位与两端 `AnimeActivity`，设置页旧固定源挑选入口移除。
58. **首页站点重启记忆与专页源返回清除（0072）**：`VodConfig` 用按接口地址隔离的独立 Prefers 持久化首页站点，启动时 Prefers 优先读回、数据库兜底，所选站点暂缺时只内存回退不覆写记忆；返回普通首页时清除专页源固定页源，两端「专页源」入口移到分类导航下方便于遥控器选中。
