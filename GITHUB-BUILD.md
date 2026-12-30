# 在 GitHub Actions 构建 OK影视 2.5.8 Android 4.4（KitKat）兼容版

本仓库是一个**补丁仓库**：`patches/kitkat/` 存放对 OK影视（`okcaptain/TV`）的 Android 4.4 兼容改动与使用修复（0004：去掉应用自更新、电视版增加本地接口选文件并适配 Android 17 分区存储；0005：电视版鼠标/飞鼠/触摸屏点按钮一次生效；0006：电视版触摸滑动列表松手不再回弹；0007：合并 java/python 两个 api flavor 为单一通用包 `universal`；0008：移植影视 5.9.x 的多日 EPG/XMLTV 解析与直播源解析增强；0009：在线字幕搜索与下载 + 播放器细节；0010：直播 EPG 默认地址设置；0011：EPG 当日首次后台静默下载与历史记录；0012：投屏发送原始播放地址与点播广告倒退跳过；0013：修复 Android 4.4 播放页 MediaSession 崩溃与 X5 安装回调线程崩溃；0014：文件调试日志 `/sdcard/oktv/oktv-debug.log`；0015：jar/爬虫加载失败原因记录与首页弹窗提示、jar 下载重试/校验；0016：Android 4.4 解析内核/嗅探回调兼容与解析失败回退；0017：手机端批量解析直链并推送老电视端生成标准剧集列表；0018：手机版 AI 字幕翻译、AI 音轨翻译、字幕 OCR 与 AI 设置入口，低版本按系统版本运行时门控，电视版不受影响；0019：修复推送剧集找不到设备——UDP 广播发现 + 多网卡子网并行扫描 + 手动输入电视 IP + 弹窗状态提示，声明/申请 Android 16/17 本地网络权限；0020：播放器 IJK 原生方法缺失崩溃兜底与爬虫加载失败重试/首页回退；0021：Android 4.4 加载加固爬虫 jar 前自动做 dex 兼容补丁——把 dex 中对高版本平台类的 `check-cast` 改写为 `Object` 并重算校验值，原 jar 不改动；0022：空播放地址防御与可读错误提示，避免只显示「错误代码：-1」；0023：修复推送剧集包被配置内隐藏站点 `push_agent(api=csp_Push)` 劫持导致电视端只显示 1 个假视频且无法播放的问题；0024：手机端空配置 NPE、空地址日志补 site key、扫描取消与 UDP 快路径、推送并发防护；0025：移除不再使用的 `REQUEST_INSTALL_PACKAGES` 权限并优化兜底签名 DN，降低安装期木马误报；0026：移除内嵌 ELF 代理 `go_proxy_video` 与 `Go.java`、所有 release 变体排除嵌套 `x5.tbs.apk`、去掉 shell `chmod 777`、清单移除 DUMP receiver 与定位权限，从源头消除安装期木马启发式特征；0027：改用独立 `applicationId` `com.oktv.kitkat`，避开 TVBox/OK影视官方包名 + 非官方签名黑名单；0028：包名缩短为 `com.ok`；0029：默认本地点播/直播 `file://tvbox/api.json` 与默认 EPG `https://epg.zsdc.eu.org/t.xml.gz`；0030：推送剧集停播、电视端状态查询续播与后台分批增量推送；0031：手机版接回 `:pyramid`（Chaquopy Python 3.8）支持 `.py` 源，手机端 `minSdk` 提到 21、电视端保持 19；0032：推送剧集前直链探测与自动换源，依赖本机代理或拿不到直链时自动试探其他已配置源，全部失败则取消推送；0033：新增电视端完整解析版 `leanbackPy`（复用 leanback UI + `:pyramid`，`minSdk 21`、独立包名 `com.okp`，与 4.4 电视版并存）；0035：本地 jar 直接加载与容错；0036：Android 4.4 加固 jar `SignGate` 兼容；0037：修复「分类有、列表全空」——jar 子优先类加载器 + `HttpsURLConnection` TLS1.1/1.2 默认工厂；0038：Android 4.4 SNI/全量 TLS cipher 与 HTTPS 连通性诊断；0039：捆绑 BouncyCastle BCTLS 1.68 纯 Java JSSE 补齐 API 19 缺失的 TLS1.2 GCM 套件），`.github/workflows/build-both.yml` 每次构建时自动拉取固定上游提交、应用补丁、编译、校验，并在构建成功后自动发布 APK。

- 上游：`okcaptain/TV`（应用名 **OK影视**，不是 FongMi/TV）
- 固定提交：`2362d6845f4b91b7846b5cd77f947cd5884e0894`（`versionName 2.5.8` / `versionCode 258`）
- 改造范围：**Android 4.4（API 19）兼容** + 0004 去掉应用自更新 / 电视版本地接口选文件（适配 Android 17 存储） + 0005 电视版按钮单击即生效 + 0006 电视版触摸滑动列表不回弹 + 0007 单一通用包 `universal`（不再区分 java/python） + 0008 多日 EPG/XMLTV 与直播源解析增强（多天节目、多时间格式/时区、`tvg-id`/`tvg-chno`/`url-tvg`/`catchup-replace`/DRM 头等） + 0009 在线字幕搜索（SubtitleDB/射手/迅雷/ASSRT）与播放器细节（字幕缩放 50–400%、字幕偏移 ±10s、单集重复、两列剧集、跳过片段） + 0010 直播 EPG 默认地址设置（直播源没有 EPG 时使用设置里的 EPG 地址） + 0011 EPG 当日首次加载后台静默下载（按天缓存、后台超时 3 分钟）与 EPG 设置历史记录 + 0012 手机版投屏发送原始播放地址（DLNA/本应用设备均直接播放手机当前地址，含请求头与本地代理还原）与点播广告倒退跳过（非手动后退 ≥3 秒自动跳到后退前进度 + 1 秒） + 0013 API 19 播放页 MediaSession 崩溃修复（显式媒体键接收器）与 X5 安装回调切回主线程 + 0014 文件调试日志（记录配置/jar/首页请求异常，便于无法取 logcat 的设备排查） + 0015 jar/爬虫加载失败不再静默（记录原因 + 首页 Toast「加载失败：…」；jar 下载最多 2 次尝试、单次 120s 超时、校验 zip 头并记录 md5 比对） + 0016 Android 4.4 默认 X5、API19 嗅探回调、解析失败回退与诊断 + 0017 手机端批量解析直链并推送老电视端生成标准剧集列表（局域网剧集包） + 0018 手机版 AI 增强（AI 字幕翻译 / AI 音轨翻译 / 字幕 OCR / AI 设置弹窗与手机设置页入口；低版本运行时门控，电视版仅保持编译兼容） + 0019 推送剧集局域网发现可靠性（服务端 UDP 发现应答、扫描 UDP 广播+多网卡并行探测、推送弹窗自动扫描/状态提示/手动输入电视 IP、推送超时 15 秒、本地网络权限） + 0020 播放器崩溃与爬虫加载兜底（IJK 原生方法缺失时不再崩溃并自动降级 EXO；加固爬虫 init 失败换新 ClassLoader 重试一次并提示兼容性；首页站点加载失败自动尝试其他已缓存站点并临时切换首页，不写回配置） + 0021 加固爬虫 dex 兼容自动补丁（Android 4.4 加载爬虫 jar 前扫描 `classes*.dex`，把指向 `SigningInfo`/`Base64$Decoder/$Encoder`/`Path`/`ThreadLocalRandom` 的 `check-cast` 改写为 `Object` 并重算 SHA-1/Adler32，生成 `*.p21.jar` 副本加载；原 jar 不改，Android 5.0+ 跳过；修复 `np.protect`/`SignGate` 加固站点 `init` NPE） + 0022 空播放地址防御与可读错误提示（`Url.replace` 空列表保护 + 空地址可读提示替代 -1） + 0023 推送剧集包优先于配置内 `csp_Push` 站点（完整显示包内全部剧集并直接按包内直链取链） + 0024 手机端诊断与扫描/推送并发防护 + 0025 移除冗余安装权限降低木马误报 + 0026 移除内嵌 ELF 代理/嵌套 APK/shell chmod/DUMP 与定位权限 + 0027 独立 applicationId 避开官方包名黑名单 + 0028 包名缩短为 com.ok + 0029 默认本地点播/直播配置（file://tvbox/api.json）与默认 EPG（https://epg.zsdc.eu.org/t.xml.gz） + 0030 推送剧集停播、电视端状态查询续播与后台分批增量推送（首包当前集+后 2 集，其余每 5 集一批 `mode=update`，电视端静默刷新不打断播放） + 0031 手机版接回 `:pyramid`（Chaquopy Python 3.8）运行 `.py` 源，手机端 `minSdk` 21 / 电视端保持 19 + 0032 推送剧集前直链探测与自动换源（依赖本机代理时自动换用可直连源，全部失败则取消推送） + 0033 电视端完整解析版 `leanbackPy`（复用 leanback 界面 + `:pyramid`，`minSdk 21`、独立包名 `com.okp`，与 4.4 电视版并存） + 0034 CI 固定 `ubuntu-24.04` 保留 Python 3.8 + 0035 本地 jar 直接加载与容错 + 0036 Android 4.4 加固 jar `SignGate` 兼容 + 0037 jar 子优先类加载与 TLS1.1/1.2 默认工厂（修复「分类有、列表全空」）+ 0038 SNI/全量 TLS cipher 与连通性诊断 + 0039 BCTLS 补齐 TLS1.2 GCM 套件 + 0040 4.4 全屏白边与 4K 缓冲/ChaCha20 调优 + 0041 播放器白色焦点边框与全屏视口修复 + 0042 4.4 详情页壁纸背景恢复与退出全屏缩放时序修复 + 0043 豆瓣等加固 jar 站点列表时有时无/重载全空修复（spider 失败只重置自身、配置重载复用类加载器） + 0044 同进程重开列表消失修复（保留并复用已创建的加固 spider 实例、新增 SSLCompat socket 失败日志） + 0045 4.4 电视端 EXO 直播卡顿调优（直播不强制最高码率、直播缓冲 2s/4s 恢复、媒体超时 15s/60s、ExoDiag 诊断）与 EPG 设置优先/后台加载修复（用户设置优先于源自带 EPG、进程级 epg-loader 不中断、全链路日志） + 0046 电视端广播文本注入当前输入框（整段替换） + 0047 EPG 解析提速（XMLTV 流式解析 + 解析索引缓存 + 时间格式复用） + 0048 外部可直接打开的两个固定源点播页（听歌 / 短剧） + 0049 直播接口末尾「直播(导入)」本地 txt/m3u8 源 + 0050 直播导入支持网络 URL 与本地 m3u 文件- 改造范围：**Android 4.4（API 19）兼容** + 0004 去掉应用自更新 / 电视版本地接口选文件（适配 Android 17 存储） + 0005 电视版按钮单击即生效 + 0006 电视版触摸滑动列表不回弹 + 0007 单一通用包 `universal`（不再区分 java/python） + 0008 多日 EPG/XMLTV 与直播源解析增强（多天节目、多时间格式/时区、`tvg-id`/`tvg-chno`/`url-tvg`/`catchup-replace`/DRM 头等） + 0009 在线字幕搜索（SubtitleDB/射手/迅雷/ASSRT）与播放器细节（字幕缩放 50–400%、字幕偏移 ±10s、单集重复、两列剧集、跳过片段） + 0010 直播 EPG 默认地址设置（直播源没有 EPG 时使用设置里的 EPG 地址） + 0011 EPG 当日首次加载后台静默下载（按天缓存、后台超时 3 分钟）与 EPG 设置历史记录 + 0012 手机版投屏发送原始播放地址（DLNA/本应用设备均直接播放手机当前地址，含请求头与本地代理还原）与点播广告倒退跳过（非手动后退 ≥3 秒自动跳到后退前进度 + 1 秒） + 0013 API 19 播放页 MediaSession 崩溃修复（显式媒体键接收器）与 X5 安装回调切回主线程 + 0014 文件调试日志（记录配置/jar/首页请求异常，便于无法取 logcat 的设备排查） + 0015 jar/爬虫加载失败不再静默（记录原因 + 首页 Toast「加载失败：…」；jar 下载最多 2 次尝试、单次 120s 超时、校验 zip 头并记录 md5 比对） + 0016 Android 4.4 默认 X5、API19 嗅探回调、解析失败回退与诊断 + 0017 手机端批量解析直链并推送老电视端生成标准剧集列表（局域网剧集包） + 0018 手机版 AI 增强（AI 字幕翻译 / AI 音轨翻译 / 字幕 OCR / AI 设置弹窗与手机设置页入口；低版本运行时门控，电视版仅保持编译兼容） + 0019 推送剧集局域网发现可靠性（服务端 UDP 发现应答、扫描 UDP 广播+多网卡并行探测、推送弹窗自动扫描/状态提示/手动输入电视 IP、推送超时 15 秒、本地网络权限） + 0020 播放器崩溃与爬虫加载兜底（IJK 原生方法缺失时不再崩溃并自动降级 EXO；加固爬虫 init 失败换新 ClassLoader 重试一次并提示兼容性；首页站点加载失败自动尝试其他已缓存站点并临时切换首页，不写回配置） + 0021 加固爬虫 dex 兼容自动补丁（Android 4.4 加载爬虫 jar 前扫描 `classes*.dex`，把指向 `SigningInfo`/`Base64$Decoder/$Encoder`/`Path`/`ThreadLocalRandom` 的 `check-cast` 改写为 `Object` 并重算 SHA-1/Adler32，生成 `*.p21.jar` 副本加载；原 jar 不改，Android 5.0+ 跳过；修复 `np.protect`/`SignGate` 加固站点 `init` NPE） + 0022 空播放地址防御与可读错误提示（`Url.replace` 空列表保护 + 空地址可读提示替代 -1） + 0023 推送剧集包优先于配置内 `csp_Push` 站点（完整显示包内全部剧集并直接按包内直链取链） + 0024 手机端诊断与扫描/推送并发防护 + 0025 移除冗余安装权限降低木马误报 + 0026 移除内嵌 ELF 代理/嵌套 APK/shell chmod/DUMP 与定位权限 + 0027 独立 applicationId 避开官方包名黑名单 + 0028 包名缩短为 com.ok + 0029 默认本地点播/直播配置（file://tvbox/api.json）与默认 EPG（https://epg.zsdc.eu.org/t.xml.gz） + 0030 推送剧集停播、电视端状态查询续播与后台分批增量推送（首包当前集+后 2 集，其余每 5 集一批 `mode=update`，电视端静默刷新不打断播放） + 0031 手机版接回 `:pyramid`（Chaquopy Python 3.8）运行 `.py` 源，手机端 `minSdk` 21 / 电视端保持 19 + 0032 推送剧集前直链探测与自动换源（依赖本机代理时自动换用可直连源，全部失败则取消推送） + 0033 电视端完整解析版 `leanbackPy`（复用 leanback 界面 + `:pyramid`，`minSdk 21`、独立包名 `com.okp`，与 4.4 电视版并存） + 0034 CI 固定 `ubuntu-24.04` 保留 Python 3.8 + 0035 本地 jar 直接加载与容错 + 0036 Android 4.4 加固 jar `SignGate` 兼容 + 0037 jar 子优先类加载与 TLS1.1/1.2 默认工厂（修复「分类有、列表全空」）+ 0038 SNI/全量 TLS cipher 与连通性诊断 + 0039 BCTLS 补齐 TLS1.2 GCM 套件 + 0040 4.4 全屏白边与 4K 缓冲/ChaCha20 调优 + 0041 播放器白色焦点边框与全屏视口修复 + 0042 4.4 详情页壁纸背景恢复与退出全屏缩放时序修复 + 0043 豆瓣等加固 jar 站点列表时有时无/重载全空修复（spider 失败只重置自身、配置重载复用类加载器） + 0044 同进程重开列表消失修复（保留并复用已创建的加固 spider 实例、新增 SSLCompat socket 失败日志） + 0045 4.4 电视端 EXO 直播卡顿调优（直播不强制最高码率、直播缓冲 2s/4s 恢复、媒体超时 15s/60s、ExoDiag 诊断）与 EPG 设置优先/后台加载修复（用户设置优先于源自带 EPG、进程级 epg-loader 不中断、全链路日志） + 0046 电视端广播文本注入当前输入框（整段替换） + 0047 EPG 解析提速（XMLTV 流式解析 + 解析索引缓存 + 时间格式复用） + 0048 外部可直接打开的两个固定源点播页（听歌 / 短剧） + 0049 直播接口末尾「直播(导入)」本地 txt/m3u8 源 + 0050 直播导入支持网络 URL 与本地 m3u 文件 + 0052 直播跨源补线 + 0051 直播(订阅)自动更新
- 构建：AGP 8.5.0 + Gradle 8.8 + JDK 17 + Android SDK 35

---

## 一、交付包内容

```
ok-tv-build-both.zip
├── .github/workflows/build-both.yml
├── README.md                                        # 用户向功能与改进说明、安装与许可
├── LICENSE.md                                       # GPL-3.0（沿用上游许可证）
├── .gitignore                                       # 忽略构建产物、本地签名与编辑器文件
├── .gitattributes                                   # 统一换行使补丁不被 CRLF 转换
├── patches/kitkat/
│   ├── 0001-oktv-kitkat-build-config.patch          # 15 文件  minSdk/依赖/multidex/签名读取/AndroidManifest 放行
│   ├── 0002-oktv-kitkat-api19-source-compat.patch   # 20 文件  API 21+/Java 9 运行期兼容修复（含新增 1 类）
│   ├── 0003-oktv-kitkat-vector-literal-colors.patch # 79 文件  vector drawable 颜色引用改字面量
│   ├── 0004-oktv-remove-updater-and-local-file-picker.patch # 18 文件 去掉自更新 + 电视版选文件 + 安卓17存储适配
│   ├── 0005-oktv-kitkat-tv-single-click.patch        # 54 文件 电视版布局去掉 focusableInTouchMode，鼠标/触屏单击即生效
│   ├── 0006-oktv-kitkat-tv-touch-scroll.patch        # 22 文件（新增 21） 内置修改版 leanback-grid，触摸滑动松手不回弹
│   ├── 0007-oktv-kitkat-single-universal-flavor.patch # 1 文件 合并 java/python 为单一通用包 universal
│   ├── 0008-oktv-kitkat-epg-live-parser.patch        # 10 文件 多日 EPG/XMLTV 解析增强 + 直播源解析增强（移植影视 5.9.x）
│   ├── 0009-oktv-kitkat-subtitle-search-player.patch # 52 文件（新增 32） 在线字幕搜索/下载（四源）+ 字幕缩放/偏移/单集重复/两列剧集/跳过片段
│   ├── 0010-oktv-kitkat-live-epg-setting.patch       # 16 文件（新增 5） 直播 EPG 默认地址设置（源无 EPG 时回退设置地址，电视/手机设置页入口）
│   ├── 0011-oktv-kitkat-epg-daily-silent-history.patch # 14 文件（新增 4） EPG 当日首次后台静默下载（按天缓存/超时 3 分钟）+ EPG 设置历史记录（双端历史弹窗）
│   ├── 0012-oktv-kitkat-cast-original-url-ad-rewind-skip.patch # 9 文件（均为修改） 投屏发送原始播放地址与本应用接收端直接播放；点播广告倒退自动跳过
│   ├── 0013-oktv-kitkat-api19-media-button-tbs-ui-thread.patch # 4 文件（新增 1） API 19 播放页 MediaSession 崩溃修复（媒体键接收器）+ X5 安装回调切主线程
│   ├── 0014-oktv-kitkat-file-debug-log.patch # 7 文件（新增 1） 文件调试日志 /sdcard/oktv/oktv-debug.log
│   ├── 0015-oktv-kitkat-jar-load-error-diagnostics.patch # 2 文件（均为修改） jar/爬虫加载失败可见化 + jar 下载重试/校验
│   ├── 0016-oktv-kitkat-parse-webview-fallback.patch # 3 文件（均为修改） 4.4 默认 X5、API19 嗅探回调、解析失败回退与诊断
│   ├── 0017-oktv-kitkat-episode-pack-push.patch # 12 文件（新增 2） 手机批量解析直链 + 局域网剧集包推送老电视端
│   ├── 0018-oktv-kitkat-mobile-ai-subtitle-audio-ocr.patch # 21 文件（新增 9） 手机版 AI 字幕翻译 / AI 音轨翻译 / 字幕 OCR / AI 设置（低版本运行时门控）
│   ├── 0019-oktv-kitkat-lan-discovery-reliability.patch # 9 文件（新增 3） 推送剧集局域网发现：UDP 广播 + 多网卡扫描 + 手动输入电视 IP + 状态提示
│   ├── 0020-oktv-kitkat-ijk-crash-crawler-fallback.patch # 7 文件（均为修改） IJK 原生方法缺失崩溃兜底自动降级 EXO + 加固爬虫加载重试/提示 + 首页站点加载失败临时回退
│   ├── 0021-oktv-kitkat-dex-compat-patch.patch # 2 文件（新增 1） 加固爬虫 dex 兼容自动补丁：check-cast 高版本平台类改写为 Object + 重算 SHA-1/Adler32，生成 *.p21.jar 加载
│   ├── 0022-oktv-kitkat-empty-play-url-guard.patch # 2 文件（均为修改） 空播放地址防御与可读错误提示（替代 -1）+ Url.replace 空列表保护
│   ├── 0023-oktv-kitkat-episode-pack-priority.patch # 1 文件（修改） 推送剧集包优先于配置内 csp_Push 站点（修复只显示 1 个视频且无法播放）
│   ├── 0024-oktv-kitkat-mobile-diagnostics-and-scan-guard.patch # 5 文件（修改） 空配置 NPE、site key 日志、扫描取消/UDP 快路径、推送并发锁
│   ├── 0025-oktv-kitkat-drop-install-permission.patch # 1 文件（修改） 移除未使用的 REQUEST_INSTALL_PACKAGES 降低木马误报
│   ├── 0026-oktv-kitkat-remove-trojan-signals.patch # 5 文件（修改/删除） 移除内嵌 ELF 代理、嵌套 x5 APK、shell chmod 777、DUMP receiver 与定位权限
│   ├── 0027-oktv-kitkat-independent-appid.patch # 2 文件（修改） 独立 applicationId 改为 com.oktv.kitkat 并随动 QuickJS Provider authority
│   ├── 0028-oktv-kitkat-shorten-appid.patch # 1 文件（修改） applicationId 缩短为 com.ok
│   ├── 0029-oktv-kitkat-default-config-and-epg.patch # 4 文件（修改） 默认本地点播/直播 file://tvbox/api.json 与 EPG https://epg.zsdc.eu.org/t.xml.gz
│   ├── 0030-oktv-kitkat-push-progressive.patch # 10 文件（新增 1） 推送剧集停播 + 电视状态查询续播 + 首包当前集+后 2 集 + 后台每 5 集增量推送 + 电视端静默刷新
│   ├── 0031-oktv-kitkat-mobile-python-pyramid.patch # 4 文件 手机版接回 :pyramid（Chaquopy Python 3.8，mobile minSdk 21）
│   ├── 0032-oktv-kitkat-push-direct-source-switch.patch # 4 文件 推送前直链探测与自动换源
│   ├── 0033-oktv-kitkat-leanback-python-full-parser.patch # 1 文件 电视端完整解析版 leanbackPy（minSdk 21，包名 com.okp）
│   ├── 0035-oktv-kitkat-local-jar-direct-load.patch # 3 文件 本地 jar 直接加载与容错（相对路径/file:// 直接读 /sdcard，失败回退缓存，配置解析容错）
│   ├── 0036-oktv-kitkat-signgate-compat.patch # 2 文件 Android 4.4 加固 jar SignGate 兼容（应用类加载器提供同名替代类 + proguard 保留）
│   ├── 0037-oktv-kitkat-jar-classloader-tls.patch # 5 文件 jar 子优先类加载器 + SSLCompat TLS1.1/1.2 默认工厂（修复列表全空）
│   ├── 0038-oktv-kitkat-sni-cipher-diag.patch # 3 文件 SNI 反射、全量 TLS cipher 与 HTTPS 连通性诊断
│   ├── 0039-oktv-kitkat-bctls-gcm.patch # 5 文件 BouncyCastle BCTLS 1.68 补齐 TLS1.2 GCM 套件
│   ├── 0040-oktv-kitkat-fullscreen-4k-tuning.patch # 4 文件 4.4 全屏白边修复与 4K 缓冲/ChaCha20 调优
│   ├── 0041-oktv-kitkat-player-border-white.patch # 3 文件 4.4 播放器白色焦点边框与全屏视口修复
│   ├── 0042-oktv-kitkat-detail-black-fix.patch # 2 文件 4.4 详情页壁纸背景恢复与退出全屏缩放时序修复
│   ├── 0043-oktv-kitkat-spider-reset-loader-reuse.patch # 2 文件 4.4 加固 jar 站点失败只重置自身、配置重载复用类加载器
│   ├── 0044-oktv-kitkat-keep-spider-reopen.patch # 2 文件 4.4 同进程重开保留并复用已创建的加固 spider 实例
│   ├── 0045-oktv-kitkat-exo-live-epg.patch # 11 文件 4.4 EXO 直播卡顿调优与 EPG 设置/后台加载修复
│   ├── 0046-oktv-kitkat-text-inject-receiver.patch # 9 文件 4.4 电视端广播文本注入当前输入框（整段替换）
│   ├── 0047-oktv-kitkat-epg-fast-parse.patch # 2 文件 4.4 EPG 解析提速（XMLTV 流式解析 + 解析索引缓存）
│   ├── 0048-oktv-kitkat-portal-vod-pages.patch # 15 文件 外部固定源点播页（听歌 / 短剧）
│   ├── 0049-oktv-kitkat-live-import-source.patch # 12 文件 直播(导入) 本地 txt/m3u8 源
├── 0050-oktv-kitkat-live-import-url-m3u.patch # 8 文件 网络导入 URL 与本地 m3u
├── 0051-oktv-kitkat-live-subscribe.patch # 8 文件 直播(订阅)与后台自动更新
└── 0052-oktv-kitkat-live-cross-source.patch # 6 文件 换源失败跨源补线
├── FONGMI-IMPROVEMENTS.md                           # 与原版/影视 5.9.x 的改进对比与实施状态
├── GITHUB-BUILD.md                                  # 本文件
└── ANDROID4-SUPPORT.md                              # 改造内容、逐项依据、验证记录与已知边界
```

> 上游源码快照（约 150 MB）**不随 zip 提供，也不进 git，不需要手动上传**：首次 CI 构建会自动把未打补丁的原始源码打包并发布到 Release 标签 `upstream-2.5.8`，详见 6.1。
补丁仓库本身很小（< 800 KB），上游 180 MB 的源码/大资源（`x5.tbs.apk`、`go_proxy_video`）**不进 git**；正常构建由工作流每次从上游固定提交拉取，结果可完全复现。为防上游删库，首次成功构建时 CI 会自动把原始源码打包备份到本仓库 Release 标签 `upstream-2.5.8`，之后即使 `okcaptain/TV` 消失也能自动兜底构建（见 6.1）。

> 如果你希望手动构建：clone `okcaptain/TV` 并检出 `2362d6845f4b91b7846b5cd77f947cd5884e0894`，依次
> `git apply patches/kitkat/0001-*.patch 0002-*.patch 0003-*.patch 0004-*.patch 0005-*.patch 0006-*.patch 0007-*.patch 0008-*.patch 0009-*.patch 0010-*.patch 0011-*.patch 0012-*.patch 0013-*.patch 0014-*.patch 0015-*.patch 0016-*.patch 0017-*.patch 0018-*.patch 0019-*.patch 0020-*.patch 0021-*.patch 0022-*.patch 0023-*.patch 0024-*.patch 0025-*.patch 0026-*.patch 0027-*.patch 0028-*.patch 0029-*.patch 0030-*.patch 0031-*.patch 0032-*.patch 0033-*.patch 0035-*.patch 0036-*.patch 0037-*.patch 0038-*.patch 0039-*.patch 0040-*.patch 0041-*.patch 0042-*.patch 0043-*.patch 0044-*.patch 0045-*.patch 0046-*.patch 0047-*.patch 0048-*.patch 0049-*.patch 0050-*.patch 0051-*.patch 0052-*.patch`，然后按下方“本地构建”一节执行（Chaquopy 需构建机 Python 3.8，且需联网下载 wheel 与 pip 纯 Python 包）。

---

## 二、工作流做了什么

`build-both.yml` 的 `build` job 共 9 步：

1. 检出本补丁仓库。
2. 拉取上游 `okcaptain/TV@2362d684`（依次尝试 `git fetch --depth 1` → codeload tarball → 本仓库 Release `upstream-2.5.8` 的源码快照（校验 `SHA256SUMS.txt`，也可用 Actions 变量 `UPSTREAM_SNAPSHOT_URL`/`UPSTREAM_SNAPSHOT_SHA256` 覆盖下载地址））；若仓库还没发布过快照，则把刚拉取的原始源码打包为 `snapshot/oktv-upstream-2.5.8.tar.gz` + `SHA256SUMS.txt`，输出 `snapshot_needed=true`（第 3 步上传 artifact）；随后 `chmod +x gradlew`（上游 `gradlew` 的 git 权限位是 `100644`，直接 `./gradlew` 会报 Permission denied；`ci-gradle.sh` 内也有兜底），依次 `git apply` 三十三个补丁（构建机需 Python 3.8，见 `actions/setup-python@v5`，0034 起 `build` job 固定 `ubuntu-24.04` 以保证 3.8 可装）；随后做结构校验（11 个模块 `minSdk 19` + `pyramid` `minSdk 21`、依赖版本、无颜色引用 vector、`NetworkCallbackCompat.java` 存在、Updater 已移除、`MANAGE_EXTERNAL_STORAGE` 与「选择文件」按钮已加入、电视版布局 `focusableInTouchMode="true"` 仅剩搜索输入框 1 处、`app/build.gradle` 已排除 `leanback-grid` 且内置的 `GridLayoutManager.java` 含 `PF_IN_DRAGGING_AND_SETTLING`、`attrs_leanback_grid.xml` 存在、`app/build.gradle` 的 api flavor 只有 `universal` 一个且无旧 `java`/`python` flavor、`Live.getEpgXml`/`Channel.dataList`/`EpgParser.XML_TIME`/`LiveParser.TVG_ID` 与 `CATCHUP_REPLACE`/`Drm.forceKey`/`Catchup.replace` 存在、`SubtitleApi`/`SubtitleServiceSetting`/`SubtitleServiceSource`/`AssrtSource`/`SubtitleSearchDialog` 存在、电视/手机版均有 `skipSegment` 与 `repeat` 按钮、`Setting.MAX_SUBTITLE_SCALE`/`MediaSourceFactory.OffsetSubtitleParserFactory` 已挂载、`Live.getEpgFallback`/`Setting.live_epg`/双端 `EpgDialog`/双端设置页 `id/epg`/`setting_epg` 存在、`EpgParser.DOWNLOAD_DELAY`/`TIMEOUT_XML=180`/`Setting.live_epg_history`/双端 `EpgHistoryDialog`/双端设置页 `id/epgHistory`/`epg_history_empty` 存在、`Players.checkAdRewind`/`CastVideo.proxy://` 还原/手机版 `CastDialog` body `url` 与 `header`/双端 `VideoActivity` `cast_url` 与 `checkAdRewind`/电视版接收端 `event.getUrl()` 存在、`MediaButtonReceiver` 存在且清单已注册/`Players.createSession` 在 `SDK_INT<21` 走四参 `MediaSessionCompat` 构造/`Tbs` 安装回调经 `App.post` 切主线程、`LogFile` 存在且 `App` 已 `LogFile.init(this)`、`JarLoader` 含 `getSpider failed` 日志、`JarLoader` 含 `lastError()`/`jar 下载失败`/`jar md5 got=` 且 `SiteViewModel` 含「加载失败：」提示、`Setting` 含 4.4 默认 X5、`CustomWebView` 含 API19 `shouldInterceptRequest(WebView, String)`、`ParseJob` 含「解析失败：」与 `fallback to `、`EpisodePack.java` 存在、`Action` 含 `"episodes".equals(param)`、`ServerEvent` 含 `EPISODES`、`PushEpisodesDialog.java` 存在、手机 `VideoActivity` 含 `push_episodes_parsing` 存在、`FeatureGate.java`/`AiClient.java`/`PcmTapAudioProcessor.java`/`AiSettingDialog.java` 存在、手机 `VideoActivity` 含 `onSubtitleAiClick`、`NextRenderersFactory` 挂载 `PcmTapAudioProcessor.get()`、`LanDiscover.java` 存在、`Server` 含 `OKTV_DISCOVER_V1`、`ScanTask` 含 `discoverUdp`、手机 `PushEpisodesDialog` 含 `push_episodes_manual_title`、清单含 `ACCESS_LOCAL_NETWORK`、`IjkLibLoader` 含 `getFailure`、`IjkMediaPlayer` 含 `isNativeAvailable`/`markNativeBroken`、`IjkVideoView` 含 `logIjkFallback`、`Players` 含 `checkPlayer`、`SiteViewModel` 含 `tryFallbackHome`、`JarLoader` 含 `resetLoader`/`hint`/`createSpider`、`VodConfig` 含 `setHomeTemp`、0030 的 `stopPlaybackForPush`/`PUSH_BATCH_SIZE = 5`/`action?do=episodes&mode=update`/`episodes_info`/`findLatestPushByName`/`sameSeries`/`episodesUpdate`/`EPISODE_UPDATE`/`onEpisodesUpdated`/`push_episodes_background`、0031 的 `include ':pyramid'`/`mobileImplementation project(':pyramid')`/`minSdk 21`/`pyquery==1.4.3`/`com.undcover.freedom.pyramid.**`、0032 的 `resolvePushSource`/`isDirectPushUrl`/`push_episodes_proxy_fail`、0033 的 `leanbackPy {`/`manifest.srcFile 'src/leanback/AndroidManifest.xml'`/`leanbackPyImplementation project(':pyramid')`/`applicationId "com.okp"`；产物 badging 校验 mobile 与 leanbackPy `minSdkVersion:'21'`、leanback `minSdkVersion:'19'`，包名 mobile/leanback 为 `com.ok`、leanbackPy 为 `com.okp`）。
3. 首次生成快照时上传 artifact `oktv-upstream-snapshot`（保留 7 天；已存在快照则跳过）。
4. 安装 JDK 17（temurin，Gradle 缓存）。
5. 安装 Android SDK：`platforms;android-35`、`build-tools;34.0.0`、`build-tools;35.0.0`、`platform-tools`。
6. 生成 `build/local.properties`（`sdk.dir` + 签名配置）。
7. 写入 `ci-gradle.sh` 的 `run_gradle` 重试包装（HTTP 429/5xx/超时等依赖下载瞬时错误最多重试 3 次，退避 30s/60s；编译错误不重试）。
8. 按输入参数循环构建全部变体（`mode × abi`，默认 `leanback,leanbackPy,mobile`；api flavor 固定为 `universal`；每个变体单独调用 `./gradlew :app:assemble<Variant> -PchaquopyBuildPython=<python3.8>`，构建前断言该解释器确为 3.8）。
9. 逐个校验产物（`aapt2 dump badging`：`minSdkVersion:'19'`、包名 `com.ok`（0028 起）、`versionName='2.5.8'`；release 再跑 `apksigner verify`），复制到 `dist/` 并生成 `SHA256SUMS.txt`，上传 artifact `oktv-2.5.8-kitkat-apks`。

`backup` job 在 `build` 之后运行（`if: always() && (push || workflow_dispatch)`，PR 不发布；即使后续编译失败，只要拉取+打包成功也会执行）：下载 `oktv-upstream-snapshot` artifact，校验 `SHA256SUMS.txt`，若 Release 标签 `upstream-2.5.8` 不存在则创建并上传 `oktv-upstream-2.5.8.tar.gz` 与 `SHA256SUMS.txt`，已存在则跳过；不会影响 APK 发布标签。

`release` job 在构建成功后自动运行（`push` 到 `main`、`push v*` 标签、`workflow_dispatch`；`pull_request` 不发布），把 `dist/*.apk` 与 `SHA256SUMS.txt` 挂到 GitHub Release：`push main` / 手动触发未填 `release_tag` 时自动发布/覆盖更新滚动版本 `v2.5.8-kitkat-latest`；`push v*` 标签或手动填了 `release_tag` 时发布到该标签；`workflow_dispatch` 选 `debug` 时只上传 artifact 不发布。

---

## 三、触发方式与输入参数

### 3.1 自动触发

- `push` 到 `main`：构建 + **自动发布/更新滚动 Release** `v2.5.8-kitkat-latest`（标题带 `最新构建 #<run_number>`，说明含提交 SHA 与 Actions 运行链接，附件每次覆盖为最新构建；首次推送 workflow 后即自动生成该 Release）。
- `pull_request`：只构建校验，不发布（fork PR 不会写仓库 Release）。
- `push` `v*` 标签：构建 + 以该标签发布正式 Release：
  ```bash
  git tag v1.0.0
  git push origin v1.0.0
  ```

> 自动发布使用 `secrets.GITHUB_TOKEN`（`release` job 已声明 `permissions: contents: write`）。仓库 Settings → Actions → General 的 Workflow permissions 若限制为只读，需要允许 actions 创建 release，或把 job 级权限保留为 `contents: write`（本工作流已写死）。

### 3.2 手动触发（Actions → Build OK影视 Android 4.4 (KitKat) → Run workflow）

| 输入 | 默认 | 说明 |
|---|---|---|
| `modes` | `leanback,leanbackPy,mobile` | 4.4 电视版 / 电视完整解析版（Android 5.0+，`com.okp`）/ 手机版，逗号分隔 |
| `abis` | `armeabi_v7a,arm64_v8a` | 默认只构建 4.4 设备最常用的 `armeabi_v7a` 与现代设备的 `arm64_v8a`；可加 `x86` |
| `build_type` | `release` | `release`（R8 + 签名，构建后自动发布）/ `debug`（体积大、含 multidex，只上传 artifact 不发布） |
| `release_tag` | 空 | 如 `v1.0.0`（必须 `v` 开头）；留空则自动发布/更新滚动 Release `v2.5.8-kitkat-latest` |

> 0007 起不再有 `apis` 输入：上游 `java` / `python` 两个 api flavor 已合并为单一 `universal` 通用包（见第七节 FAQ）。

### 3.3 产物命名

0007 起 `api` 维度只有 `universal`，文件名固定为 `<mode>-universal-<abi>.apk`：

```
leanback-universal-armeabi_v7a.apk   ← Android 4.4 电视盒子首选（32 位 ARM，com.ok）
leanback-universal-arm64_v8a.apk
leanbackPy-universal-armeabi_v7a.apk ← Android 5.0+ 电视完整解析版（内置 Python，com.okp）
leanbackPy-universal-arm64_v8a.apk
mobile-universal-armeabi_v7a.apk     ← 手机首选（内置 Python，com.ok）
mobile-universal-arm64_v8a.apk
...（默认 3 modes × 1 api × 2 abis = 6 个）
```

> CI 环境（0034）：`build` job 固定 `runs-on: ubuntu-24.04`，因为 `ubuntu-latest` 已切到 Ubuntu 26.04，而 `actions/setup-python` 的 Python 3.8 预编译包只提供到 20.04/22.04/24.04，在 26.04 上会在「设置构建机 Python 3.8」步骤直接报 `version 3.8 was not found for Ubuntu 26.04` 失败；同时 Gradle 调用显式带 `-PchaquopyBuildPython=<python3.8 路径>`，并在构建前断言版本确为 3.8。`backup`/`release` 两个 job 不需要 Python 3.8，仍用 `ubuntu-latest`。

`universal` 是单一通用 `api` 包：手机版自 0031 起支持 Java jar、JS 与 Python（`.py`）爬虫（内置 QuickJS 与 Chaquopy Python 3.8，`minSdk 21`）；电视端提供两个 `mode` 包——`leanback`（`minSdk 19`，支持 Java jar / JS，不含 Python，保证 Android 4.4 兼容）与 0033 新增的 `leanbackPy`（`minSdk 21`，复用 leanback UI 并内置 `:pyramid`，与手机端解析能力完全一致，独立包名 `com.okp` 可与 4.4 版并存）。在 Android 5.0+ 电视上装 `leanbackPy` 即可本机执行 `.py` 源的 `localProxy`，无需手机常驻代播。上游 2.5.8 原本已移除 Chaquopy/pyramid（原 `java`/`python` 两个 flavor 功能相同，都不能跑 `.py`），本补丁用仓库内保留的 `pyramid` 模块源码在手机端和 `leanbackPy` 接回。

`debug` 构建产物前缀为 `debug-`；`SHA256SUMS.txt` 为每个 APK 的 SHA-256。

---

## 四、签名配置（推荐配置仓库 Secrets）

工作流第 5 步按以下规则生成签名：

| Secret | 必需 | 说明 |
|---|---|---|
| `KEYSTORE_BASE64` | 否 | `keystore` 文件（JKS/PKCS12）的 Base64；不填则每次构建生成临时自签证书（签名变化，覆盖安装会失败） |
| `KEYSTORE_PASSWORD` | 配了 KEYSTORE_BASE64 时必需 | keystore 密码 |
| `KEYSTORE_ALIAS` | 否 | 默认 `ci` |
| `KEYSTORE_KEY_PASSWORD` | 否 | 默认与 `KEYSTORE_PASSWORD` 相同 |

生成 Base64（Windows Git Bash / Linux 均可）：

```bash
base64 -w 0 your-release.jks > keystore.b64
```

把 `keystore.b64` 内容贴到 `KEYSTORE_BASE64`，并填 `KEYSTORE_PASSWORD` / `KEYSTORE_ALIAS`。签名信息会写入 `build/local.properties`（不会被提交）。

---

## 五、本地构建（与 CI 等价的命令）

前置：JDK 17、Android SDK 35、Build-Tools 34/35、Gradle 8.8（或使用上游 `./gradlew`）。

```bash
# 1) 取上游并应用补丁
git clone https://github.com/okcaptain/TV.git src
cd src
git checkout 2362d6845f4b91b7846b5cd77f947cd5884e0894
for p in ../patches/kitkat/*.patch; do git apply --whitespace=nowarn "$p"; done

# 2) 写 local.properties（可选签名；不写 storeFile 则 release 为 unsigned）
cat > local.properties <<EOF
sdk.dir=C:/Android/Sdk
storeFile=C:/keys/release.jks
keyAlias=ci
storePassword=你的密码
EOF

# 3) 构建（示例）
export JAVA_HOME=/path/to/jdk-17
./gradlew :app:assembleLeanbackUniversalArmeabi_v7aRelease
# 产物: app/build/outputs/apk/leanbackUniversalArmeabi_v7a/release/leanback-universal-armeabi_v7a.apk
```

> `settings.gradle` 包含 `jcenter()` 与 `http://4thline.org/m2`（clng 依赖），如本地网络访问慢可自行加镜像 init 脚本；GitHub Actions 公共 runner 可正常解析（工作流已带网络重试）。

---

## 六、常见问题

| 现象 | 处理 |
|---|---|
| `git apply` 某个补丁失败 | 检查上游是否被切到了其他提交（必须是 `2362d6845f4b91b7846b5cd77f947cd5884e0894`）；工作流已钉死提交，正常不会发生 |
| `Prepare...`/依赖 429 失败 | 工作流 `run_gradle` 会自动重试 3 次；仍失败可查看日志中的具体坐标 |
| 报 `./gradlew: Permission denied`（退出码 126） | 上游 `gradlew` 的 git 权限位是 `100644`（无可执行位），checkout 后没有 `+x`。工作流已在打补丁前执行 `chmod +x gradlew`，`run_gradle` 里也以 `[ -x ./gradlew ] \|\| chmod +x ./gradlew` 兜底；本地手动构建请先 `chmod +x gradlew` |
| APK 安装提示签名冲突 | 未配置正式 keystore，使用了临时自签证书；配置 `KEYSTORE_BASE64` 等 Secrets 后重新构建 |
| 4.4 设备安装后部分源/播放不可用 | 见 `ANDROID4-SUPPORT.md` 第二十六节已知边界（TLS1.3、FFmpeg/QuickJS 原生扩展等） |
| 安装 APK 时安全软件提示「木马病毒」 | 常见于国产 ROM/安全中心对**非官方签名 + 修改版 TVBox/OK影视 + 动态加载 `spider.jar`（DexClassLoader）+ 存储权限**的启发式告警，并非实际恶意代码。已做三轮实质收敛：**0004** 移除应用自更新（不再从 `my.t4tv.hz.cz` 下载/安装 APK）；**0025** 删除随之无用的 `REQUEST_INSTALL_PACKAGES` 权限，兜底自签 DN 改为可读名称；**0026** 删除从 assets 释放并后台执行的内嵌 ARM ELF 代理 `go_proxy_video`（8.5 MB）及启动器 `Go.java`、所有 release 变体排除 46 MB 嵌套 `x5.tbs.apk`、`Path.create` 去掉 `Shell.exec("chmod 777 ...")`、清单移除带 `DUMP` 权限的 `ProfileInstallReceiver` 与 dlna 带入的定位权限（合并清单与合并 assets 已核验）。**仍可能提示的根本原因是签名与包名**：请按第四节配置仓库 Secrets（`KEYSTORE_BASE64` / `KEYSTORE_PASSWORD` / `KEYSTORE_ALIAS`）使用自己的正式 keystore 固定签名，且不要覆盖安装官方原版（先卸载）；**0027** 已将 `applicationId` 改为独立包名 `com.oktv.kitkat`，**0028** 进一步缩短为 `com.ok`（仅改应用 ID，`namespace`/Java 包名不变，广播 action、FileProvider 与 QuickJS Provider 均自动跟随），避开按 `com.fongmi.android.tv` 官方包名 + 非官方签名的黑名单拦截（用户实测 0025–0028 构建已不再提示木马）；安装前请先卸载旧版（包名不同无法覆盖安装），外部 `TVBoxOSC/tvbox` 配置与 `/sdcard/oktv/oktv-debug.log` 不受影响，内部收藏/历史数据库不迁移。若个别安全引擎仍按 TVBox 代码特征误报，可按机型加入信任或向安全引擎申诉 |
| Android 17 电视版选择本地接口 | 配置对话框已新增「选择文件」按钮：优先调起系统文件选择器（SAF，不必先给存储权限），选完后如仍无法读取 `/sdcard` 原始路径会跳转「所有文件访问权限」页；授权返回后自动加载。Android 4.4–16 沿用 `WRITE_EXTERNAL_STORAGE` 授权即可 |
| 电视版鼠标/飞鼠/触屏点按钮要两次 | 已由 0005 修复：删除 leanback 布局中 162 处 `android:focusableInTouchMode="true"`（触摸模式下首次点击只 `requestFocus` 不触发 click），仅保留搜索输入框 1 处；遥控器方向键 + 确定键不受影响 |
| 电视版主页面/列表触摸滑动松手就弹回 | 已由 0006 修复：内置修改版 `leanback-grid`（`GridLayoutManager` 在拖动/fling 期间不按旧焦点重排，并把 `mFocusPosition` 跟随到当前可见项），松手后列表停在当前位置，不再弹回屏幕外；遥控器方向键行为不变 |
| 本地资源包 `spider.jar` 无法加载 | 需保证 `api.json` 与 `spider.jar` 在同一目录且应用可读；Android 11+ 需授予「所有文件访问权限」（Android 17 上旧版存储已失效，必须此权限） |
| 为什么只有一个 `universal` 包，不再分 `java` / `python` | 上游 `api` flavor 原本对应 Java 爬虫与 Python 爬虫（Chaquopy + `pyramid`），但 OK影视 2.5.8 已移除 Python 引擎：`pyramid` 未 `include`、app 未依赖，两个 flavor 无任何源码/依赖差异，`*-java-*.apk` 与 `*-python-*.apk` 功能完全相同，`.py` 站点两者都返回空。0007 先把两个空壳合并为单一 `universal`；0031 再用仓库内保留的 `:pyramid` 源码在**手机端**接回 Chaquopy Python 3.8（仅 `mobileImplementation`），因 Chaquopy 14 要求 `minSdk 21`，故手机版 `minSdk` 提到 21，电视端维持 19 且不含 py 引擎。因此 `universal` 覆盖全部爬虫接口：手机端与 0033 的 `leanbackPy` 均为 Java jar + JS + `.py`，4.4 兼容电视版 `leanback` 为 Java jar + JS |
| 为什么 push 之后自动多了一个 Release | 0007 起工作流构建成功即自动发布：`push main` 会创建/更新滚动 Release `v2.5.8-kitkat-latest`（附件覆盖为最新构建）；如需正式版本请推 `v*` 标签，或 Run workflow 时填 `release_tag`；`debug` 构建与 PR 不发布 |
| 滚动 Release 覆盖更新后无法覆盖安装 | 0027 起包名为 `com.oktv.kitkat`，与旧版 `com.fongmi.android.tv` 不同，升级时须先卸载旧版；同包名覆盖安装则依赖固定签名：未配置 `KEYSTORE_BASE64` 等 Secrets 时每次构建使用随机自签证书（0025 起 DN 为 `CN=OKTV KitKat Self-Build`），签名不同会导致覆盖安装失败。自动发布前请在仓库 Secrets 配好固定 keystore（见第四节），使每次构建签名一致 |
| 想构建更多 ABI | Run workflow 时 `abis` 填 `armeabi_v7a,arm64_v8a,x86` |
| 上游 `okcaptain/TV` 删库/删提交后还能构建吗 | 可以。首次成功拉取上游的 CI 构建会自动把原始源码打包发布到本仓库 Release `upstream-2.5.8`（见 6.1，无需手动上传大文件）；之后工作流按 `git fetch` → codeload → Release 快照 的顺序回退，快照连同 `SHA256SUMS.txt` 下载并校验通过后再解压、打补丁 |
| 发布标签报 `must start with v` | `release_tag` 必须 `v` 开头，如 `v1.0.0`；留空会自动使用滚动标签 `v2.5.8-kitkat-latest` |
| 直播节目表只显示当天、跨午夜节目缺失 / 时间格式不识别 | 已由 0008 增强：多日 XMLTV 一次解析并按日期存入频道；`getData()` 展示当天并自动并入前一天跨午夜的节目；时间支持 `yyyyMMddHHmmss`/`yyyyMMddHHmm` 缺省位及 `Z`/`UTC`/`GMT`/`+08:00` 等偏移；频道按 `tvg-id`/`tvg-name`/频道名/`display-name` 匹配。当 EPG 接口含 `{date}` 模板时自动拉取昨天/今天/明天三天；接口返回 XMLTV 文本（非 JSON）也可解析 |
| 直播源 M3U 里的 `tvg-id`/`tvg-chno`/`http-user-agent`/`catchup-replace`/`url-tvg` 多地址/`cookie`/DRM 设置未生效 | 已由 0008 补齐解析（见 `ANDROID4-SUPPORT.md` 第九节 9.2）；`forceKey` 映射为 media3 的 `setForceDefaultLicenseUri(true)`，DRM 请求头通过 `setLicenseRequestHeaders` 传递 |
| 哪里在线搜索字幕 | 0009 起：播放页打开字幕/音轨/画面（`TrackDialog`）→「字幕」页 → 点击右上放大镜图标 → 在线搜索对话框（默认带当前剧名 + 集号）；可切换来源（SubtitleDB / 射手 / 迅雷 / ASSRT）或在「服务」里开关源、填 ASSRT token；选中结果自动下载/解压并立即生效（仅 exo 播放器，ijk 会提示切换）。详见 `ANDROID4-SUPPORT.md` 第十节 10.1 |
| 字幕大小、字幕延迟怎么调 | 0009 起：字幕对话框「大/小」按 10% 步进调节 50%–400% 并显示百分比；`TrackDialog` 字幕页的偏移图标调整字幕偏移 ±10s（0.1s 步进），确认后重新解析字幕立即生效。本版 media3 1.4.1 不支持音频偏移，对话框内已明确提示。详见 `ANDROID4-SUPPORT.md` 第十节 10.2 |
| 单集重复 / 跳过片头片尾 | 0009 起：控制栏新增「单集」按钮（与循环独立，播完重播当前集）；站点返回 `skips`（opening/middle/ending）时自动跳过，`middle` 总是跳过，`opening`/`ending` 仅在你未在播放页手动设置片头/片尾时生效；`end` 为空表示到片尾并自动切下一集 |
| 直播源没有 EPG / 想统一指定 EPG 地址 | 0010 起：设置页（电视版/手机版）→「EPG 地址」填写默认 EPG 地址；直播源未配置 EPG 时自动使用该地址（源自带 EPG 时仍优先用源）。支持多个地址（英文逗号分隔）、XMLTV（`.xml`/`.gz`）、含 `{date}` 的接口模板；地址后加 `serverTimeZone=Asia/Shanghai` 可指定时区。保存后重新进入直播生效；EPG 按自然日缓存，当日首次加载时后台静默下载（延时 3 秒、超时 3 分钟），当天不再重复下载；EPG 行右侧历史图标可查看/切换/删除历史地址（最多 10 条）。详见 `ANDROID4-SUPPORT.md` 第十一、十二节 |
| 手机版 AI 字幕翻译 / AI 音轨翻译 / 字幕 OCR 在哪里设置和使用 | 0018 起：手机版「设置 → AI 翻译与字幕识别」填 API Key（OpenAI 兼容或 Gemini）、模型与目标语言，可点「测试」检查连通性；播放页字幕/音轨对话框（字幕页）有「AI译」「OCR」按钮，控制栏有「AI音轨」按钮。需 Android 5.0 以上（AI 字幕/音轨翻译）或 Android 7.0 以上（OCR），低版本点击会提示需要更高系统；均要求 EXO 播放器（OCR 截取片源画面帧，EXO/IJK 均可用）。电视版不提供这些入口。详见 `ANDROID4-SUPPORT.md` 第十三节 |
| 推送到电视找不到设备 | 0019 起：打开推送弹窗即自动扫描（UDP 广播 + 各网卡 /24 段并行 TCP 探测），状态栏显示本机 IP 与进度；仍未找到时点标题栏「+」手动输入电视端地址（电视端推送/配置页显示 `http://192.168.x.x:9978`），或点相机图标扫电视二维码。请确认：电视端本应用正在运行、手机与电视在同一 Wi-Fi/热点且路由器未开启 AP 隔离、Android 16/17 已允许本地网络权限。详见 `ANDROID4-SUPPORT.md` 第二十一节与 README「七、推送剧集到老电视」 |
| 直播页切换直播接口 / 点停止时闪退（日志出现 `UnsatisfiedLinkError: Native method not found: IjkMediaPlayer._stop`） | 0020 起：IJK 原生库与当前版本不匹配（常见于旧安装残留的旧版 `libplayer.so`）时不再崩溃，应用自动改用 EXO 播放器继续播放（点播/直播均可用），日志中记录 `IjkMediaPlayer`/`Players`/`IjkVideoView` 相关原因；重装应用或清除应用数据通常可清掉旧原生库残留、恢复 IJK。详见 `ANDROID4-SUPPORT.md` 第二十二节 |
| 推送到电视后只显示 1 个视频且无法播放 | 0023 起：配置中的隐藏站点 `push_agent(api=csp_Push)` 不再劫持剧集包 key，电视端按 `EpisodePack` 展示包内全部集数并直接按直链/请求头/parse 标记取链；非剧集包时仍回退到原有 `csp_Push` 逻辑。详见 `ANDROID4-SUPPORT.md` 第二十五节 |
| 播放提示「错误代码：-1」或「该线路未返回播放地址」 | 0022 起：当爬虫/解析接口返回空 `url` 时不再仅显示晦涩的「错误代码：-1」，而是提示「该线路未返回播放地址（源站或解析服务不可用），请切换其他线路或站点」并自动尝试下一条线路；同时修复空 `url` 导致的 `IndexOutOfBoundsException: Url.replace`。若某站点（如 `TVBoxOSC/tvbox` 配置里的「半日 • APP」`csp_App99`）的远端解析接口整体失效，宿主无法代其解析，请改用仍有直连线路的站点。详见 `ANDROID4-SUPPORT.md` 第二十四节 |
| 加载首页提示爬虫失败（日志 `spider init failed`，异常栈含 `np.protect` 与 `csp_Yidong4K.init`） | 0020 起：加固（`np.protect` 等）爬虫 jar 在 Android 4.4 上初始化失败时，应用会换新 `DexClassLoader` 重试一次，并在日志/提示中说明原因；同时首页会自动尝试配置中其他已缓存站点并临时切换（不写回配置），首页不再直接空白。**0021 起**：加载前自动对 jar 内 `classes*.dex` 做兼容补丁（把指向 Android 4.4 不存在的平台类 `SigningInfo`/`Base64$Decoder/$Encoder`/`Path`/`ThreadLocalRandom` 的 `check-cast` 改写为 `Object` 并重算 dex 校验值，生成同目录 `*.p21.jar` 副本加载，原 jar 不改动），修复 `SignGate` 类校验失败返回 null 后反射调用抛 NPE 的根因；日志 `DexPatch: dex compat patched ... detail=SigningInfo;=3,...` 可确认补丁生效。若仍失败，说明该 jar 还有其它 4.4 不兼容（如实际执行到依赖 `java.util.function.*` 的方法），请更换其它站点。详见 `ANDROID4-SUPPORT.md` 第二十二、二十三节 |
| 字幕 OCR 效果如何，会翻译吗 | 会。OCR 开启后约 1 秒级截取一帧当前画面交给多模态模型，一次调用同时返回「识别到的原文」和「译文」，直接显示在画面下方。字幕清晰、位置稳定（常见硬字幕片源）时识别和翻译都较准；花体字、竖排、背景复杂或字幕被遮挡时可能漏字/误识；因截帧频率与网络耗时，显示会滞后于画面约 1–3 秒。需自备 API Key，费用自理 |

### 6.1 上游删库兜底：CI 自动备份源码快照（`upstream-2.5.8`）

上游源码约 156 MB，超过 GitHub 单文件 100 MB 限制，既不能进 git，也不用手动上传：**首次成功拉取上游的 CI 构建会自动把未打补丁的原始源码打包备份**。流程如下：

1. `build` job 拉取上游并校验关键文件后，检查 Release 标签 `upstream-2.5.8` 是否已有附件 `oktv-upstream-2.5.8.tar.gz`；
2. 没有则把刚拉取的原始源码（不含 `.git`/`build`/`.gradle`）用固定参数打成 `snapshot/oktv-upstream-2.5.8.tar.gz` 并生成 `snapshot/SHA256SUMS.txt`，上传 artifact `oktv-upstream-snapshot`（保留 7 天）；
3. 独立的 `backup` job（`needs: build`、`if: always() && (push || workflow_dispatch)`）下载该 artifact，校验 `SHA256SUMS.txt` 后创建 Release `upstream-2.5.8` 并上传两个附件；已有快照则本次直接跳过，不重复上传；即使后面编译/测试失败，只要拉取+打包成功也会备份；
4. 备份发布后，之后每次构建检测到快照已存在就不再打包，也不增加构建时间。

**回退顺序**（`build` job 第 1 步）：

1. `git fetch https://github.com/okcaptain/TV.git 2362d684…` 成功 → 直接用上游；
2. 失败 → 下载 `https://codeload.github.com/okcaptain/TV/tar.gz/2362d684…`；
3. 仍失败（上游删库/删提交）→ 从 `https://github.com/<owner>/<repo>/releases/download/upstream-2.5.8/` 下载 `oktv-upstream-2.5.8.tar.gz` 与 `SHA256SUMS.txt`（私有仓库自动带 `GITHUB_TOKEN`），执行 `sha256sum -c` 校验通过后解压；
4. 可选覆盖：在 Settings → Secrets and variables → Actions → Variables 建 `UPSTREAM_SNAPSHOT_URL`（快照直链，如网盘/镜像）与 `UPSTREAM_SNAPSHOT_SHA256`（对应 sha256），工作流会优先用该地址并强制校验（未设 sha256 时只提示不校验，不建议）；
5. 解压到 `build/` 后继续原有流程：关键文件检查 → `chmod +x gradlew` → 应用 0001–0052 补丁（本地需 Python 3.8 构建机与联网拉取 pip 依赖） → 结构校验 → 编译 → 发布。

> 本地已用同参数生成的快照实测：解压到干净目录后补丁 0001–0027 全部干净应用、0 reject（与构建工作树 `app/src` 逐字节一致）。快照本身不随 zip 交付、也不在仓库中（`.gitignore` 已忽略 `upstream/*.tar.gz`）；只要首次 CI 构建跑过一次，备份就会自动出现在 Releases 的 `upstream-2.5.8` 标签下。

---

## 七、为什么没有同时构建“原版 clean”

在本地按上游原始状态（未打补丁）编译时，`:app:compileLeanbackJavaArmeabi_v7aDebugJavaWithJavac` 在 `SubtitleDialog.java` 报 8 个“找不到符号”（上游源码使用了比 `project.ext.media3Version = '1.3.1'` 更新的 `SubtitleView` 增量 API）。也就是说上游 2.5.8 这个快照在干净状态下直接编译不通过；补齐到 media3 1.4.1 并适配该对话框属于 Android 4.4 兼容补丁 0001/0002 的一部分。因此本交付只构建 Android 4.4 兼容版，不提供“原版 clean 对照包”。
