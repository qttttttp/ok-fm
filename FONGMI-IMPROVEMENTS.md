# 影视（FongMi/TV 5.9.x）相对本版 OK影视 2.5.8（Android 4.4 兼容版）的改进盘点

> 盘点日期：2026-12-23
> 本版基线：`okcaptain/TV` 2.5.8（2024-10-01，versionCode 258，`2362d684`）+ 补丁 0001–0072（Android 4.4 兼容、去更新/选文件、单击、触摸不回弹、单一 `universal`；**0008 已实施 A1+A2**：多日 EPG/XMLTV 与直播源解析增强；**0009 已实施 A3+A5**：四源在线字幕搜索与播放器细节；**0010**：直播 EPG 默认地址设置，源无 EPG 时使用设置里的地址；**0011**：EPG 改为当日首次加载后台静默下载（按天缓存、延时 3 秒、超时 3 分钟）并新增 EPG 设置历史记录；**0012**：手机版投屏发送当前原始播放地址与请求头（本地代理地址还原为原始直链，本应用接收端直接播放），点播新增广告插播倒退检测（非手动后退 ≥3 秒自动跳到后退前进度 + 1 秒跳过广告）；**0013**：Android 4.4 播放页 MediaSession 崩溃修复（显式媒体键接收器）与 X5 内核安装回调切回主线程；**0014**：文件调试日志 `/sdcard/oktv/oktv-debug.log`（配置加载、jar 加载、首页请求异常与崩溃栈）；**0015**：jar/爬虫加载失败不再静默（记录失败原因 + 首页 Toast「加载失败：…」，jar 下载最多 2 次尝试、120 秒超时与 zip 校验）；**0016**：Android 4.4 默认启用已内置 X5 内核、补 API19 嗅探回调、解析失败记录/Toast 并自动回退其他线路）；**0017**：手机端批量解析整部剧集直链并局域网推送到老电视端，电视端复用标准剧集列表连续播放；**0018**：手机版 AI 增强（AI 字幕翻译：外挂字幕→大模型翻译→译文 SRT 挂载；AI 音轨翻译：EXO 音频管线旁路采样→16k 单声道 WAV→识别+翻译→浮层；字幕 OCR：截当前帧交多模态模型识别硬字幕并翻译→浮层；AI 设置弹窗与手机设置页入口；保持 minSdk 19，新功能运行时按系统版本门控：AI 字幕/音轨翻译需 API 21+、OCR 需 API 24+，电视版不提供入口）；**0019**：推送剧集局域网发现可靠性（服务端 UDP 9979 发现应答、扫描 UDP 广播+多网卡并行探测、推送弹窗自动扫描与状态提示、手动输入电视端 IP、推送超时 15 秒、Android 16/17 本地网络权限）；**0020**：播放器崩溃兜底与爬虫加载回退（IJK 原生库不可用/旧 so 残留导致 `_stop` 等 native 方法抛 `UnsatisfiedLinkError` 时不再崩溃，自动降级 EXO 播放器；加固爬虫 jar 如 `np.protect` 初始化失败时换新类加载器重试一次并提示兼容性；首页站点爬虫加载失败时自动尝试其他已缓存站点并临时切换首页，不写回配置；**0021**：Android 4.4 加载加固爬虫 jar 前自动做 dex 兼容补丁——把 dex 中对 4.4 缺失平台类（`SigningInfo`、`Base64$Decoder/$Encoder`、`Path`、`ThreadLocalRandom`）的 `check-cast` 改写为 `Object` 并重算 dex SHA-1/Adler32，生成 `*.p21.jar` 副本加载（原 jar 不改动，API 21+ 不处理），修复 `np.protect`/`SignGate` 加固的 `csp_Yidong4K` 等站点在 4.4 上因类校验失败返回 null 后反射调用抛 NPE 的初始化失败）；**0022**：空播放地址防御与可读错误提示（`Url.replace` 兼容空列表避免 `IndexOutOfBoundsException`；爬虫/解析接口返回空地址时给出可读提示替代「错误代码：-1」，保留自动切换线路）；**0023**：推送剧集包优先于配置内隐藏站点 `push_agent(api=csp_Push)`，修复电视端只显示 1 条以本地 `push-episodes.json` 路径为地址的假剧集且无法播放的问题，完整展示包内全部剧集并直接取包内直链；**0024**：手机端空配置不再抛 NPE、空地址日志补 site key、局域网扫描取消旧任务并在 UDP 命中时跳过全量扫描、推送剧集全量解析加并发锁；**0025**：移除不再使用的 `REQUEST_INSTALL_PACKAGES` 权限并优化兜底自签 DN，降低安装期木马误报；**0026**：删除内嵌 ELF 代理 `go_proxy_video` 与 `Go.java`（Nano 不再释放并执行二进制）、所有 release 排除嵌套 `x5.tbs.apk`、去掉 shell `chmod 777`、清单移除 DUMP receiver 与定位权限，消除安装期木马启发式主要特征；**0027**：`applicationId` 改为独立包名 `com.oktv.kitkat` 并随动 QuickJS Provider authority，避开 TVBox/OK影视官方包名 + 非官方签名黑名单；**0028**：包名缩短为 `com.ok`（用户实测安装不再提示木马）；**0029**：设置页默认地址——本地点播/直播默认 `file://tvbox/api.json`（`/sdcard/tvbox/api.json`）、EPG 默认 `https://epg.zsdc.eu.org/t.xml.gz`，默认本地配置缺失时静默跳过；**0030**：推送剧集渐进式更新——手机选中电视后先停止本机播放并保存进度，先查询电视端该剧最后播放集数/进度并续播，首包只解析「当前集 + 后 2 集」立即推送，其余后段/前段后台每 5 集一批解析并以 `mode=update` 增量推送（带 `sid` 防旧任务覆盖），电视端静默刷新剧集列表且不打断当前播放；推送历史键追加剧名区分不同剧集，同名集更新直链保留进度；**0031**：手机版接回仓库内保留的 `:pyramid`（Chaquopy Python 3.8）支持 `.py` 源，仅 `mobileImplementation` 接入且 mobile `minSdk` 提到 21，leanback 维持 19 与 4.4 兼容；pin `pyquery==1.4.3`、proguard 保留反射类；**0032**：推送剧集前直链探测与自动换源（若代表集依赖 `proxy://`/本机 `/proxy?` 或无法出直链，按配置顺序试探其他已配置源，命中后改用该源剧集列表推送，全部失败则取消推送，绝不发本机代理地址）；**0033**：新增电视端完整解析版 `leanbackPy`（复用 leanback 界面 + `:pyramid`，`minSdk 21`、独立包名 `com.okp`，与手机端同样支持 Java/JS/Python，可与 4.4 电视版并存）；手机端解析的直链/请求头直接经 0030 剧集包推送电视端；**0034（仅 CI）**：`build` job 固定 `ubuntu-24.04` 以保留构建机 Python 3.8（Ubuntu 26.04 无 `actions/setup-python` 3.8 包），构建显式传 `-PchaquopyBuildPython`，push 默认构建 `leanback,leanbackPy,mobile` 三端；**0035**：本地 jar 直接加载与容错（相对路径/`file://`/`/sdcard` 直接读取，远程失效回退已校验缓存 jar，全局 spider 预载失败不拖垮配置解析，dex 兼容补丁副本写到内部缓存），**0036**：Android 4.4 加固 jar `SignGate` 兼容（应用类加载器提供同名替代类并 proguard 保留，加固站点反射查找命中替代类后正常 `init`，行为放行，不弹加固壳自带公告/更新提示），**0037**：修复 Android 4.4「分类有、列表全空」——新增 jar 子优先 `JarDexClassLoader` 防止 jar 站点命中宿主同名类抛 `NoSuchFieldError`/`NoSuchMethodError`，并把带 `upgradeTLS` 的 `SSLCompat` 设为 `HttpsURLConnection` 默认工厂以启用 TLS1.1/1.2；**0038**：4.4 HTTPS 兼容与诊断——`SSLCompat` 反射补 SNI（`setHostname`/`setUseSessionTickets`）、启用设备全量 `TLS_*` cipher、`App.onCreate` 后台对比原生 `HttpsURLConnection` 与宿主 okhttp3 连通性并把被爬虫吞掉的网络异常写入日志；**0039**：诊断证实 4.4 系统栈无 GCM 套件（API 20+ 才有）与 `frodo.douban.com` 只接受 GCM 无交集，捆绑 `bcprov-jdk15on:1.68` + `bctls-jdk15on:1.68` 纯 Java JSSE，`SSLCompat` 优先用 `BCJSSE` 补齐 TLS1.2 GCM/ChaCha20，排除 `smbj` 传递的 `bcprov-jdk18on` 避免重复类；**0040**：修复 4.4 播放界面上/右/下白边（关闭半透明系统栏并强制全屏，全屏按 Zoom 铺满），4K 流畅度优化（4.4 下 ExoPlayer 缓冲 25s/60s 并按时间优先，BCTLS 前置 ChaCha20-Poly1305 降低纯 Java TLS 解密开销）；**0041**：根治 4.4 播放白边——移除 API 19 无法清除的 `selector_video` 白色焦点描边、关闭 `fitSystemWindows` 与易偏移沉浸标志、全屏强制 Zoom 并输出 `KitkatUI` 诊断日志；**0042**：修复 0041 在 4.4 详情页把窗口背景置黑导致整个剧集页变黑——窗口背景仅全屏时置黑、退出全屏 `refreshWall()` 恢复壁纸，移除无效的 `setFitsSystemWindows(false)`，修正 `exitFullscreen()` 缩放时序并扩展 `KitkatUI` 诊断（`[apply]/[initPost]/[detail]/[empty]/[full]/[exit]`）；**0043**：豆瓣等加固 jar 站点「列表时有时无、配置重载后全空」修复——全网搜索中约 10 个加固 spider 在 4.4 上 `VerifyError`，旧逻辑每次失败 `resetLoader` 连带清空同 jar 的类加载器与全部站点实例，重建实例后 np.protect 加固壳二次初始化解密静默失败；改为只 `resetSpider` 重置失败站点自身，`JarLoader.clear()` 保留 `DexClassLoader`/proxy 方法并由 `parseJar` 复用（同进程加固壳只需成功初始化一次），空结果时记录 `home empty raw len=` 等诊断；**0044**：同进程重开列表消失修复——`HomeActivity` 退出重建时 `VodConfig.clear()`→`jarLoader.clear()` 仍销毁并重建全部 spider，np.protect 加固 spider（如 `DoubanSearch`）同进程二次 `newInstance+init` 后请求在到达 TLS 前静默失败（首次打开有列表、再次打开列表为空）；改为 `clear()` 保留已成功创建的实例、`createSpider()` 按 `ext`+类名复用（`spider reuse key=`），仅站点 `ext`/`api` 变化或失败重试时重建，并新增 `SSLCompat.createSocket failed` 诊断；**0045**：电视端 EXO 1080p 直播卡顿（IJK 不卡）与 EPG 设置无效修复——直播不再强制最高码率、直播缓冲 25000/60000/2000/4000 + 96MB + `LiveConfiguration` 兜底、媒体数据源 15s/60s/15s 超时、新增 `ExoDiag` 限频播放诊断（格式/解码器/丢帧/带宽/加载）、两端 `LiveActivity` 标记直播模式；用户显式保存的 EPG 设置优先于直播源自带 `url-tvg`（`Setting.hasCustomEpg()`），XMLTV 下载/解析移出会被 `onCleared()` `shutdownNow` 中断的线程池改为进程级单线程 `epg-loader`（去重合并回调、当天已绑定跳过、`DOWNLOAD_DELAY` 3s→0），全链路写 `LogFile`（`EpgParser: start/download done/parsed/start done bound=`、`Setting: putEpg`）
- 0046：电视端新增 `TextInputReceiver`，外部应用通过广播把文本直接写进当前输入框并整段替换（光标置尾，不弹窗/不切页/不模拟按键）；搜索框与 EPG/UA/代理/接口/直播密码/字幕服务等弹窗输入框均可注入，无输入框时暂存 5 分钟等焦点出现后填入。
- 0047：EPG 解析提速——`EpgParser` 的 XMLTV 解析从 simple-xml 反射映射改为 `XmlPullParser`（KXmlParser）流式遍历（只读 channel/programme 的 title、start、stop 等），解析后写紧凑二进制索引 `.idx`，当天缓存命中直接读索引不再重解析 7MB XML；`formatTime`/`parseTime` 的 `SimpleDateFormat` 改线程内复用。
- 0048：外部固定源点播页——新增 `MusicActivity`（听歌页）与 `ShortDramaActivity`（短剧页），电视端与手机端均 `exported=true`，外部按 `com.fongmi.android.tv.music` / `.drama` 直接打开；两页复用点播同一个接口与完整 UI，只在「设置 → 自定义」里分别选择接口 `sites` 中的固定源，打开时用 `setHomeTemp` 内存级临时切源、不写回接口配置，退出自动恢复默认首页。
- 0049：直播接口末尾追加「直播(导入)」源——`LiveConfig` 在 JSON `lives` / 纯文本直播接口解析完后追加同名 Live（路径 `/sdcard/tvbox/live_import.txt`），直播源弹窗底部新增「导入 txt / m3u8」按钮，导入后由 `LiveParser` 按内容自动识别 m3u8 / txt 格式解析并自动选中，重启后保留，原有直播源与接口配置不变。
- 0050：直播导入支持网络 URL 与本地 m3u——直播源弹窗新增「网络导入 URL」按钮，输入 http/https 的 txt / m3u / m3u8 链接后由 `LiveImport.importUrl` 后台经 OkHttp 下载并替换导入内容；本地导入通过 `FileChooser.showLiveSource()` 显式支持 `.m3u` MIME，`LiveParser` 兼容无 `#EXTM3U` 头与相对路径行；导入后自动选中「直播(导入)」源，不影响接口原有直播源。
- 0051：新增「直播(订阅)」源——直播源弹窗的「订阅网络地址」保存 http/https 订阅地址（留空取消订阅），每次打开直播页后台自动重新下载并更新「直播(订阅)」列表；内容缓存 `/sdcard/tvbox/live_subscribe.txt`，下载失败保留上次缓存，正在播放时不打断播放，与接口原有源及本地「直播(导入)」互不影响。
- 0052：直播换源跨源补线——当前源（如直播1）某频道（如中央1台）自身线路全部换源失败后，从其他直播源（直播2…）同名频道补入未尝试过的线路继续自动换源（中央/央视/CCTV + 数字归一匹配，支持中文数字与 5+；附加线路使用其源频道自己的请求头/格式/DRM）；当前直播源与频道列表仍是直播1、选中项不变，不写回配置或缓存；长按「换源」可开关（`cross_source`，默认开）。
- 0053：修复订阅源后台刷新后列表与内容不一致——`LiveSubscribe` 改为后台下载写缓存、主线程替换「直播(订阅)」分组；两端 `LiveActivity.onSubscribeUpdated` 在播放中也刷新列表（`refreshGroup` 静默重建适配器并按分组名+频道名+当前线路 URL 绑定当前频道，不重新起播），解决首次进入订阅源点击 CCTV-1 等频道播放旧缓存地址（如广告台）、切换到其他源再切回才正常的问题。
- 0054：订阅源刷新出结果后再展示/起播——进入/切回「直播(订阅)」先等本次网络刷新结果再展示列表并起播（成功用新分组，失败才回退旧缓存并提示 `live_subscribe_stale`），`LiveSubscribe.syncAsync` 增加成功/失败回调队列与 `isFresh()`，`refreshGroup` 在线路变化时用新线路重新起播；修复 0053 后首次进入订阅源快速点击列表仍播旧缓存线路（如广告台）的问题。
- 0055：修复直播源选择弹窗底部「本地导入 / 订阅网址」按钮在部分直播源下不可见——`CustomRecyclerView.getNewSpec()` 改为按 `MeasureSpec.getMode/getSize` 判断并新增 `setMaxHeight()`，两端 `LiveDialog` 按屏幕高度限制列表最大高度（`屏幕高度 - 240dp` 兜底）。
- 0056：订阅源剔除「🕘️更新时间」元数据伪分组（组内是时间戳假频道，地址指向 cctv1），`LiveSubscribe.parse()` 统一在网络同步与缓存恢复时过滤，避免它排在第一位被默认选中/从别的源切回订阅源时自动播放假频道。
- 0057：直播连接黑名单——控制栏新增「拉黑」按钮（点击拉黑当前播放线路并跳到下一条未拉黑线路；长按打开黑名单管理，可清空/逐条移除）；`Channel` 新增 `isBlocked()/skipBlocked()`，`nextLine()/prevLine()` 循环跳过黑名单，`isOnly()/isLast()` 按可用线路计算；两端 `LiveActivity.fetch()` 播放前跳过黑名单（全部被拉黑时提示且不播放），自动换源 `startFlow()`、跨源补线 `crossSource()`、订阅刷新 `refreshGroup()` 同步生效；`LiveCross.append()` 不再追加黑名单地址；黑名单持久化在 `live_blacklist` 并在三端控制栏加按钮。
- 0058：直播加载失败续换源、跨源线路标注来源接口名与按频道记住播放线路——两端 `LiveActivity.onErrorEvent` 对 `event.isUrl()`（-1 或任意 Exo/IJK 地址加载错误码）直接按当前线路不可用处理：每条线路只计一次失败并立即 `onError → startFlow()` 换下一条线路，不再同线路 `fetch()` 重试/来回切播放器；新增 `getMaxError() = Math.max(20, 线路数+10)` 让整个频道线路（含跨源补入）完整尝试一遍后才 `onErrorEnd`；本接口线路用尽后 `crossSource()` 跨源补线、跨源也失败才换台；`Channel` 新增 `crossName` 与 `addCrossUrl(url, source, liveName)`、`getCrossSourceName()`、`findLine(url)`，`LiveCross` 传入 `live.getName()`，`getLineText()` 在线路标注后拼 ` · 直播2`；新增 `LiveLines` 按 `源@@@分组@@@频道` 记住 `STATE_READY` 的线路（`live_lines`），`LiveConfig.find()`/两端 `setGroup()/refreshGroup()` 恢复（先按地址后按序号），`crossSource()` 补线后若记住的线路在新线路中则直接定位。
- 0059：记住的跨源线路下次打开频道自动恢复——`LiveLines.remember()` 追加来源直播接口名（`序号@@@地址@@@来源`，跨源为「直播2」、本接口为空，`split(SEP,3)` 兼容 0058 旧记录）；新增 `rememberedSource()` 与 `needsCross()`（记住的是跨源线路、地址不在当前 `urls` 中且未被拉黑时为真）；`restore()` 遇到跨源记忆地址找不到时不按序号误切本接口线路；两端 `fetch()` 开头检测 `needsCross` → `restoreCross()` 用 `LiveCross.appendAsync()` 跨源补线、`findLine(rememberedUrl)` 定位到该地址再起播；补不到时 `Channel.crossFailed=true` 退回本接口第 1 条避免重复解析其它源，重新选频道/换台（`setChannel`/`onItemClick`）重置失败标记。
- 0060：文本广播空文本清空——`TextInput.replace()` 不再跳过空串（null 规整为空串）、新增 `hasPending` 使空文本也能暂存 5 分钟；`TextInputReceiver.getText()` 按 `== null` 回退取 text/value/content/EXTRA_TEXT，全空返回空串，`onReceive()` 直接调用 `TextInput.replace()`。
- 0061：文本广播 a 前缀协议——外部在要注入的文本前统一加字母 a，`TextInputReceiver.onReceive()` 剥掉最前面的一个 `a` 后整段写入；发送 `a` 剥完为空串同样清空输入框，不带 a 前缀的旧调用（含空串）仍兼容。
- 0062：文本广播 append 追加模式——`TextInputReceiver.isAppend()` 识别 boolean/字符串 `append=true`，剥掉前缀 `a` 后调用 `TextInput.insert()`，用 `Editable.insert(selectionStart, value)` 在光标前插入而不整段替换；`pendingAppend` 让无输入框时的暂存也按追加模式延迟写入。
- 0063：直播源弹窗分辨率适配——两端 `LiveDialog` 在显示后按窗口可见区域实测可用高、按钮区与根内边距动态校正列表最大高度（`fitRecyclerHeight`），按钮文字折行时自动改为上下排列（`prepareButtons`）；电视端弹窗宽度改为屏宽 40% 且至少 300dp、不超过屏宽 - 24dp。
- 0064：手机版直播弹窗导入/订阅按钮与点播首页修复——两端 `LiveDialog` 去掉空直播源列表不弹窗的拦截，列表高度按按钮实测屏幕坐标闭环校正（`fitRecyclerHeight`），手机端弹窗宽度 `min(屏宽-24dp, 420dp)`；手机端 `VodFragment` 在 `categories` 为空时保留全部首页分类，`PageAdapter` 改为 `POSITION_NONE` 并用 `super.destroyItem` 移除旧页。
- 0065：直播弹窗背景 inset 与手机豆瓣列表二次修复——两端 `LiveDialog` builder 四向 `backgroundInset` 置 0，`show()` 后 `setLayout(width, WRAP_CONTENT)`，按实测非列表高度计算列表上限；手机端 `VodAdapter.addAll` 插入位置改为 `mItems.size()`，`VodFragment.rebuildPages()` 先同步 `remove` 旧 `TypeFragment`（`commitNowAllowingStateLoss`）再挂全新 `PageAdapter`。
- 0066：手机直播弹窗电视端化与点播首屏加载修复——手机 `LiveDialog` 指定与电视端一致的 `LiveSourceDialog`（MaterialComponents Light Alert 父主题）并复用电视端布局/宽度公式/`show()` 前参数设置，首帧前 `initialMaxHeight()` 按可视高扣 140dp 预留算列表上限；手机 `VodFragment` 新增 `initData()` 首次 `homeContent()` 并按 `mLoadingSiteKey` 去重，首页 `TypeFragment.observeHomeResult()` 订阅父页 `getResultLiveData()`，`SiteViewModel.execute` 用局部 `pool` 引用提交任务。
- 0067：点播首页首次空白根治——电视/手机两端点播首页首次没列表、切源两次才出的根因在共享 `SiteViewModel.loadHome`：np.protect 加固 spider（DoubanSearch）首次 `homeContent` 网络调用在 TLS 层前静默失败返回空 list（其 `homeList` 内部 catch 异常返回空 ArrayList、不向上抛），改为对空结果自动重试至多 2 次（间隔 500ms），缓存实例 warm up 后即可成功。
- 0068：电视端分类 tab 点击切页——`HomeActivity.onItemClick(Class)` 上游误把「点击分类」当「首页选源/切筛选」，触摸屏点分类弹选源对话框；改为 `mAdapter.indexOf(item)` 定位后 `setCurrentItem` 切到对应分类页。
- 0069：首页源空列表兜底——豆瓣 `frodo.douban.com` API 已强制 HMAC-SHA1 签名（`apiKey` 不再够，返回 `code=997 签名缺失`），`DoubanSearch` 首页列表恒空但不抛异常；改为首页源返回空 list 也走 `tryFallbackHome`，且兜底优先选 list 非空的源（抽 `pickHome` 复用临时切换+提示）。
- 0070：首页兜底同源与来源小字提示——兜底结果到达后同步手机/电视标题栏并用 `@+id/fallbackHint` 显示「已从 X 自动跳转至 Y」；去掉异步结果到达前的提前 `rebuildPages()`；`tryFallbackHome` 优先选 list 与 types 同时非空的源、分别保留 typesSite/listSite 候选，使分类栏、列表、标题栏与子页 key 全部同源。
- 0071：首页站点记忆修复与专页源首页绑定——`VodConfig` 分离持久化 `home` 与 `tempHome`/`portalHome`，兜底不再覆盖用户主页选择与高亮；首页「专页源」一键把当前站点设为短剧/音乐/动漫站点，新增 `SLOT_ANIME` 与两端 `AnimeActivity`，设置页旧添加入口移除。
- 0072：首页站点重启记忆与专页源返回清除——`VodConfig` 用按接口地址隔离的独立 Prefers 持久化首页站点，启动 Prefers 优先读回且所选站暂缺时不覆写记忆；返回普通首页时 `clearPortalHome()` 清除专页源固定页源；两端「专页源」入口移到分类导航下方。
> 影视基线：`FongMi/TV` 默认分支 `fongmi`，5.9.5 源码快照（`_up/TV-0d3bfd6537`）+ 5.9.8（versionCode 598，2026-12-22）提交记录

## 结论先行

1. 两版同源但已分叉两年：本版停在 2024-10-01，影视到 2026-12-22 共 **2153 条提交**；`app/src` Java 文件 355 → **630**，`catvod` 20 → **56**。影视的大块新能力（Media3 重构、模块化爬虫运行时、mpv、libass、AI 字幕/音轨翻译、DLNA 重写、Android Auto）大多依赖 **minSdk 24 / targetSdk 37 / AGP 9.5 / OkHttp 5 / media3 新版**，与本版「Android 4.4（minSdk 19）」目标冲突，**不能直接搬**。
2. 真正适合加进本版、且与本版现有代码低耦合的改进有 **6 类**：
   - **在线字幕搜索与下载**（影视 2026-11/12 新增，9 个字幕源）
   - **多日 EPG + 直播源解析增强**（EPG 多日/相对日期/时区别名；M3U 新增属性与回看格式）
   - **弹幕搜索 / 弹幕 API / 多平台抓取**（B 站/爱奇艺/腾讯/优酷/芒果）
   - **播放器细节**（音频与字幕偏移、字幕缩放 50–400%、重复按钮、跳过片段扩展、两列剧集）
   - **网页端小工具**（断点续传上传、日志导出、截图；后续可加爬虫测试）
   - **网络/配置小项**（Hosts 带 IP、请求头配置、配置数组、代理鉴权/超时、WebDAV/SMB 浏览）
3. 建议顺序：**A1+A2（EPG/直播解析，最低风险）→ A3（字幕搜索，收益最高）→ A4（弹幕搜索）→ A5（播放器细节）→ A6/A7（按需）**。以下所有候选都要注意：影视代码已使用 `java.time`、`record`、`List.of`、`java.nio.file` 等 API 19 不可用/不可编译的写法，搬运时需改写为 `Calendar/SimpleDateFormat`、普通类、`Arrays.asList`、`FileInputStream/ZipInputStream`（或评估 core library desugaring，但 `java.nio.file` 仍需改写）。

---

## 一、对比基准

| 项 | 本版 | 影视 5.9.x |
|---|---|---|
| 基线提交 | okcaptain/TV 2.5.8（2024-10-01） | FongMi/TV 5.9.8（2026-12-22，versionCode 598） |
| minSdk / targetSdk / compileSdk | 19 / 28 / 35 | 24 / 37 / 37 |
| AGP / Gradle | 8.5.0 / 8.8 | 9.5.3 |
| OkHttp / media3 | 3.12.13 / 1.4.1 | 5.5.1 / 新版（含 `media3-ui-danmaku`） |
| app/src Java 文件 | 355 | 630（仅影视有 369 个类，仅本版有 106 个类） |
| catvod Java 文件 | 20 | 56（新增 `runtime/`、`net/` 一整套） |
| 模块结构 | app + hook/tvbus/zlive/catvod/quickjs/thunder/youtube/jianpian/forcetech/ijkplayer | app + catvod（Python/QuickJS/Node/NewPipe/OCR/Thunder/mpv 等改为可安装运行时模块） |

影视仅新增的包（部分）：`player/subtitle`（31 类）、`playback/{vod,live}`（18）、`player/audio`（11）、`player/danmaku`（6）、`player/mpv`（8）、`dlna`（9+）、`setting/*`（21）、`browse`（5）、`api/node`（3）、`ui/dialog` 新 43 个、`ui/activity` 新 7 个。

本版已有（无需当新功能看待）：聚合搜索、画中画、后台播放、无痕、片头/片尾跳过、DoH/代理/Hosts/Rules、exo/ijk 双引擎与解码/渲染/隧道/UA/RTSP/HTTP/Flag/Buffer 设置、投屏（cling + fongmi dlna aar）、弹幕基础显示设置、备份/恢复（整库 zip）。

---

## 二、影视新增能力逐项对照

| 模块 | 影视 5.9.x 的改进 | 本版 2.5.8 现状 | 结论 |
|---|---|---|---|
| 字幕 | 在线搜索 9 个源（ASSRT/射手/迅雷字幕/SubDL/SubtitleDB/Gestdown/Subtis/OpenSubtitles/SubSource），分页、语言偏好、压缩包解压、编码/格式处理、字幕偏移、外挂字体、libass 渲染、字幕/音轨翻译、OCR 字幕、字幕导出 | `SubtitleDialog` 只调样式（大/小/上/下/重置）；字幕仅来自爬虫结果、本地文件或推送；无搜索 | **搜索/下载/编码/偏移可加；翻译/OCR/libass 不建议** |
| 弹幕 | `DanmakuApi` 可配置 URL（`{name}`/`{episode}` 或 POST）；5 个平台 Fetcher（B 站/爱奇艺/腾讯/优酷/芒果）；弹幕自动搜索、弹幕 API 设置、弹幕设置面板、本地弹幕、直播弹幕 | `Result.danmaku` → `player/danmu/Parser` → fongmi danmaku aar（`DanmakuView`）；设置仅开关/速度/大小/行数/透明度 | **弹幕搜索/API 可加（要适配解析层）；直播弹幕后置** |
| 直播 / EPG | 多日 EPG、相对日期、时区/多种时间格式、`tvg-id`/`display-name`/`icon` 别名、单/多 XML、多日 XMLTV；`tvg-id`/`tvg-chno`/`url-tvg`/`http-user-agent`/`catchup-replace`/`referrer`/`cookie`/DRM key 解析；时移回看、暂停直播、隐藏频道、切换直播配置 | `EpgParser` 90 行，只处理「当天」单个 `.xml/.gz`；`LiveParser` 317 行，支持 `catchup`/`catchup-source`/`x-tvg-url`/`tvg-name`/`tvg-logo`/`group-title` | **EPG 与解析增强可加（低风险）；时移不建议** |
| 播放器 | Media3 全面委托重构（`playback/`、`player/media`）、mpv 引擎、下一集预热/预载、音/字幕偏移、重复按钮、画面比例指令、字幕缩放 50–400%、跳过片段（opening/middle/ending）、版本/画质选择（Edition）、两列剧集、Apple/Blu-ray 版本保留、播放按钮自定义 | exo/ijk 双引擎 + `Players` 自行管理；已有倍速/比例/解码/渲染/隧道/旗标/片头片尾/重复等部分能力 | **仅独立细节可加；Media3 重构/mpv/预载不建议** |
| 爬虫 | 模块化运行时（Python/QuickJS/Node.js/NewPipe/OCR/Thunder/Silero/mpv 可安装/更新/移除，`ModuleActivity`/`ModuleUtil`/`RuntimeInstaller`）；`catvod/net` 重写（NetCache/NetExchange/OkDns/AuthInterceptor/ProxyAuthenticator/ProxyRedirect/CallTimeout/NetTrace 等）；JS 宿主增强（getPort、WASM、gbk.js、dialog、crypto）；WebDAV/SMB 请求；`SpiderTest` 网页爬虫编辑测试 | `PyLoader` 反射 `pyramid` 必失败；`JarLoader`/`JsLoader` + 旧 OkHttp 3.12 + 旧 QuickJS wrapper；无 Node 运行时、无模块管理 | **整体运行时/模块化不建议（Python 需 minSdk 21+，等于换架构）；个别 JS/下载增强可看** |
| 网络 / 配置 | Hosts 带 IP、请求头配置、`fetchArray` 配置、代理排序/鉴权/重定向/超时/错误缓存、下载断点续传、WebDAV/SMB 浏览 | 已有 DoH/Proxy/Hosts/Rules；`sardine-android`/`smbj` 有依赖声明但**无代码** | **挑小项可加（A7）** |
| 网页服务 / 远程 | `server/process` 新增 `Fetch`/`Image`/`Log`/`Ocr`/`Remote`/`Screenshot`/`SpiderTest`/`Upload`；HTTP 截图接口（5.9.8）；网页播放/遥控/文件传输/记录同步 | `server/process` 仅 `Action`/`Cache`/`Local`/`Media`/`Parse`/`Proxy`（+ Go/Nano/Server），有网页推送/配置/缓存 | **Upload/Log/Screenshot 可加；SpiderTest/Remote 依赖新运行时，后置** |
| 备份 / 恢复 | JSON 备份（site/live/keep/config/history/prefers）+ `BackupManager` 滚动保留 7 份 + `RestoreDialog`/`RestoreAdapter` + 旧格式迁移 | 整库 zip（`AppDatabase.backup/restore`）+ `BackupDialog`/`BackupAdapter` | 可选（A8），收益一般且有格式迁移成本 |
| DLNA / 投屏 | 重写为 jUPnP 4.0.0 + HttpCore（`DLNARendererService`、`CastAction`、`DLNACast`/`DLNACastManager`） | cling 2.1.2 + fongmi `dlna-core/dmc/dmr` aar，工作正常 | **不建议**（整块替换、4.4 风险） |
| 系统/界面 | Android Auto（`browse/` 5 类 + service）、Material You、视频壁纸、过渡动画、主题、通知权限/后台新 API、模块管理页面 | 无 Android Auto；原生 Material 主题 | **不建议/不能加** |

---

## 三、适合加入本版的改进（按推荐顺序）

### A1 多日 EPG 与 XMLTV 解析增强（优先，低风险）

> **状态：✅ 已完成（补丁 0008，2026-12-23）**。落点为本版 `api/EpgParser.java`、`bean/{Tv,Epg,EpgData,Channel,Live}.java`、`model/LiveViewModel.java`；按 API 19 可用 Java 7 写法改写（未用 `java.time`/`stream`/`List.of`/`record`）。详见 `ANDROID4-SUPPORT.md` 第九节 9.1。另 0010 补充了直播 EPG 全局设置：设置页可填默认 EPG 地址，直播源未配置 EPG 时自动使用（见 `ANDROID4-SUPPORT.md` 第十一节）。

- **影视来源**：`app/src/main/java/com/fongmi/android/tv/api/parser/EpgParser.java`（320 行；5.9.8 又补「多日 XMLTV + 相对日期」）
- **本版落点**：`app/src/main/java/com/fongmi/android/tv/api/EpgParser.java`（90 行）、`bean/Epg.java`、`bean/EpgData.java`、`bean/Channel.java`
- **改进点**：
  - 一次解析多天节目（本版只保留「start 或 end 是今天」的条目）；
  - 支持 XMLTV 多种时间写法（`yyyyMMddHHmmss Z`、`yyyyMMddHHmm`、`Z`/`UTC`/`+08:00`、相对日期）；
  - 频道匹配支持 `tvg-id`、`display-name`、`icon` 别名（本版只按 `tvgName` 精确匹配）；
  - 单 XML / 多 XML、缓存刷新与解析失败容错。
- **移植注意**：影视版使用 `java.time`、`record`、`List.of`，需改写为 `Calendar/SimpleDateFormat` 或普通类；本版 `Epg` 已带 `date` 字段，多日可以直接存多条 `Epg`。
- **成本/风险**：低（1 个解析类 + 少量字段）；只影响直播节目表。

### A2 直播源解析增强（M3U/TXT 属性与回看格式）

> **状态：✅ 已完成（补丁 0008，2026-12-23）**。落点为本版 `api/LiveParser.java`、`bean/{Catchup,Drm,Channel}.java`；保留本版 `playerType`/ClearKey 等既有逻辑，`Channel.tvgId`/`Catchup.replace`/`Drm.forceKey+header` 仅新增 JSON 字段，旧配置兼容。详见 `ANDROID4-SUPPORT.md` 第九节 9.2。

- **影视来源**：`api/parser/LiveParser.java`（404 行）
- **本版落点**：`api/LiveParser.java`（317 行）、`bean/Channel.java`、`bean/Catchup.java`、`bean/Drm.java`
- **新增解析**：`tvg-id`、`tvg-chno`、`url-tvg`（多 EPG 地址）、`http-user-agent`、`catchup-replace`、`referrer`、`cookie`、`drmLegacy`/`drmHeaders`/`forceKey` 等。
- **移植注意**：`Channel` 是数据库实体（Room），加字段要处理 schema 迁移，或在 `header`/`drm` 里复用，避免破坏已有直播配置。
- **成本/风险**：低-中。

### A3 在线字幕搜索与下载（收益最高）

> **状态：✅ 已完成（补丁 0009，2026-12-23）**。落点为本版 `api/{SubtitleApi,SubtitleServiceSource,AssrtSource,SubtitleQuery,SubtitleRequest}.java`、`bean/{SubtitleSearchItem,SubtitleSearchPage,AssrtResponse,Sub}.java`、`gson/AssrtListAdapter.java`、`utils/{SubtitleArchive,SubtitleFile}.java`、`setting/SubtitleServiceSetting.java`、`ui/dialog/{SubtitleSearchDialog,SubtitleServicesDialog,TrackDialog}.java`、`ui/adapter/SubtitleAdapter.java` 及 leanback/mobile 布局；接入 SubtitleDB/射手 Shooter/迅雷 Xunlei/ASSRT 四源（ASSRT 需 token，带备用 host 重试），支持关键词 + 集数（`S01E02`/`第1季第2集`）、来源轮换、服务开关与 token 设置、分页加载更多、zip 解压、ASSRT 详情选文件；结果构造 `Sub` 经 `Players.setSub` 挂载。全部按 API 19 可用的 Java 7 匿名类与 OkHttp 3.12 写法重写。详见 `ANDROID4-SUPPORT.md` 第十节 10.1。

- **影视来源**：
  - `api/SubtitleApi.java`（407 行）、`api/SubtitleServiceSource.java`（404 行）、`api/AssrtSource.java`/`AssrtMirrorSource.java`/`AssrtDownloadSource.java`
  - `utils/SubtitleArchive.java`、`SubtitleFile.java`、`SubtitleFileContent.java`、`SubtitleOffsetUtil.java`
  - `setting/SubtitleServiceSetting.java`、`ui/dialog/SubtitleSearchDialog.java`、`SubtitleServicesDialog.java`、`SubtitleSourcesDialog.java`、`SubtitleOffsetPanel.java`、`ui/activity/SubtitleServicesActivity.java`
- **支持源（9 类）**：ASSRT（需 token）、射手 Shooter、迅雷字幕 Xunlei、SubDL、SubtitleDB、Gestdown、Subtis、OpenSubtitles、SubSource。
- **本版现状**：`bean/Sub` 仅 url/name/lang/format/flag；`SubtitleDialog` 只能调样式；字幕只能由爬虫在 `Result` 里给出，或本地文件/推送——**没有按片名搜索字幕的能力**。
- **接入方式**：搜索结果构造 `Sub`（http 直链或下载到缓存后的本地文件）→ `mPlayers.setSub(...)` / 字幕列表里选择；搜索时把当前 `History` 的剧名 + 集数带入。
- **移植注意**：
  - `SubtitleArchive` 使用了 `java.nio.file.Files` → 改为 `FileInputStream/ZipInputStream/FileOutputStream`；
  - OkHttp 仍按本版 3.12 用法（`RequestBody.create(MediaType, ...)` 参数顺序不同）；
  - 建议先接 SubtitleDB/射手/迅雷/ASSRT 四个不需要复杂授权的源，其余按需。
- **成本/风险**：中（约 10 个新类 + 设置项 + 搜索对话框 + 播放器接入）。

### A4 弹幕搜索 / 弹幕 API / 多平台抓取

- **影视来源**：`api/DanmakuApi.java`（86 行；可配置 URL，支持 `{name}`/`{episode}` 占位或 POST `name`/`episode`）、`player/danmaku/{BiliFetcher,IQIYIFetcher,MGTVFetcher,QQFetcher,YoukuFetcher,FetcherUtil}.java`、`bean/Danmaku.java`、`setting/DanmakuSetting.java`、`ui/dialog/DanmakuSearchDialog.java`、`DanmakuApiDialog.java`
- **本版现状**：弹幕仅来自站点 `Result.danmaku`（`player/danmu/Parser` → `master.flame.danmaku` 的 `DanmakuView`）；设置只有开关/速度/大小/行数/透明度，无搜索、无自动匹配。
- **关键障碍**：影视的 Fetcher 返回 `androidx.media3.ui.danmaku` 类型（新版 media3 才有），本版锁 media3 1.4.1 → 需要把抓取结果（B 站 XML/爱奇艺/腾讯/优酷/芒果 JSON）转成 fongmi danmaku aar 的 `BaseDanmaku` 列表或在 `Parser` 层转为 Danmu。`DanmakuApi` 配置与搜索对话框本身可直接搬（依赖 OkHttp/Gson）。
- **价值**：很高（大量站点不给弹幕接口，用户可手动/自动搜索 B 站弹幕）。
- **成本/风险**：中；建议先做「弹幕 API 搜索（用户自填 API URL）+ B 站按片名/集数抓取」。

### A5 播放器细节（低风险小改，可逐项做）

> **状态：✅ 已完成（补丁 0009，2026-12-23）**。落点为本版 `Setting.java`（`subtitle_scale` 0.5–4.0、`subtitle_text_offset_ms` ±10000、`play_repeat_one`）、`player/exo/{OffsetSubtitleParserFactory,MediaSourceFactory,ExoUtil}.java`、`player/{Players,IjkUtil}.java`、`ui/dialog/{SubtitleDialog,OffsetDialog,TrackDialog}.java`、`bean/{SkipSegment,Result}.java`、`gson/SkipAdapter.java`、leanback/mobile `VideoActivity` 与布局。逐项：① 字幕缩放 50–400%（`SubtitleDialog` 百分比显示、0.1 步进、重置回 100%，exo/ijk 均生效）；② 字幕偏移 ±10s / 0.1s 步进（media3 1.4.1 无 `Player.setTextOffsetMs`，改为包装 `SubtitleParser.Factory` 在解析出 `CuesWithTiming` 时平移 `startTimeUs`，确认后 `Players.refreshSubtitle()` 重挂字幕；**音频偏移本版 media3 1.4.1 的 `DefaultAudioSink` 未实现，UI 已明确提示不支持**）；③ 控制栏「单集」重复按钮（与循环按钮独立，播完重播当前集）；④ 剧集列表长标题最多两列（去掉 >40 字退化为 1 列）；⑤ 跳过片段 `Result.skips`（opening/middle/ending，`end=null` 到片尾）：middle 总是跳过，opening/ending 仅在用户未手动设置 `History.opening/ending`（为 0）时自动跳过，片尾跳转等价于切下一集。详见 `ANDROID4-SUPPORT.md` 第十节 10.2。

- **影视来源**：`bean/SkipSegment.java`（opening/middle/ending，`end=null` 表示到片尾）、`ui/dialog/SubtitleOffsetPanel.java`、字幕缩放 50–400%（2026-10-21）、重复按钮（2026-05-15）、两列剧集 grid（2026-12-15）、音频/字幕偏移设置（2026-05-19）。
- **本版落点**：`VideoActivity`（leanback/mobile）、`player/Players.java`、`ui/dialog/SubtitleDialog.java`、`Setting.java`、`SettingPlayerActivity`、布局文件。
- **本版现状**：已有片头/片尾两个毫秒值（`History.opening`/`ending`）与 `SubtitleDialog` 的字号/位置调整；无音字偏移、无重复按钮、字幕缩放只有固定档位。
- **成本/风险**：低-中，逐项独立，风险小。

### A6 网页端小工具（server/process）

- **影视来源**：`server/process/Upload.java`（369 行，断点续传）、`Log.java`（105）、`Screenshot.java`（147）、`Fetch.java`（182）、`Image.java`（31）；`ScreenshotSession`/`ScreenshotActivity`
- **本版落点**：`server/Nano.java`、`server/Server.java`、`server/process/*`
- **建议**：先搬 `Upload`（网页上传配置/字幕/文件）、`Log`（导出日志）、`Screenshot`（HTTP 截图）；`SpiderTest`（596 行）/`Remote`（374 行）依赖影视新爬虫运行时，放后面。
- **成本/风险**：中。

### A7 网络/配置小项

- **影视来源**：`catvod/net/*`、`catvod/utils/{Js,Download,Task,Crypto}.java` 等
- **可选小项**：Hosts 带 IP、请求头配置、`fetchArray` 配置数组、代理鉴权（ProxyAuthenticator）/重定向拦截（ProxyRedirectInterceptor）/超时/错误缓存、下载断点续传；WebDAV/SMB 浏览（影视已支持，本版仅声明了 `sardine-android`/`smbj` 依赖却无代码）。
- **注意**：影视的 `catvod/net` 是重写版，全量搬动会引发 OkHttp 3.12 与大量调用点不兼容，只挑独立类/方法适配。
- **成本/风险**：低-中。

### A8 备份恢复改进（可选）

- 影视 `db/BackupManager.java` + `bean/Backup.java` + `RestoreDialog`/`RestoreAdapter`：JSON 格式备份 site/live/keep/config/history/prefers，滚动保留 7 份，支持旧 `.bk.gz` 迁移与分项恢复。
- 本版 `AppDatabase.backup/restore` 是整库 zip + `BackupDialog`，功能可用但只能整包覆盖。
- **成本/风险**：中（要兼容已有 zip 备份）；收益一般，非优先。

---

## 四、不建议加入本版的改进（以及原因）

| 影视改进 | 不建议原因 |
|---|---|
| 模块化爬虫运行时（`runtime/`、`ModuleActivity`/`ModuleUtil`/`RuntimeInstaller`、`catvod/runtime`、`catvod/net` 重写） | 整代替换爬虫架构；Python/Chaquopy 要求 minSdk 21+，与 4.4 目标直接冲突；9 个模块（Python/QuickJS/Node/NewPipe/OCR/Thunder/Silero/mpv）体积与兼容成本高 |
| Media3 播放层全面重构（`playback/`、`PlayerManager`、`player/media`、`player/exo` 9 类，2026-12 起） | 本版 media3 为 4.4 锁在 1.4.1；此举等于重写播放器，回归风险极大 |
| mpv 引擎（`player/mpv` 8 类 + `mpv.conf` + 下一集预载 + SABR） | 新 native 库/API 与体积；4.4 兼容未验证 |
| libass 字幕渲染 + 外挂字体选择 | native 依赖与 APK 体积，4.4 需额外验证；现有 exo/ijk 字幕足够 |
| 字幕/音轨翻译（`player/subtitle` 31 类、`player/audio` 11 类：OpenAI/Gemini/豆包/实时音频翻译/OCR 字幕） | **已部分实施（0018，仅手机版、云 API）**：AI 字幕翻译、AI 音轨翻译（OpenAI 兼容 / Gemini）、字幕 OCR 识别并翻译，低版本运行时门控，电视版不提供入口。未移植：本地 ONNX Runtime 翻译、豆包等更多服务商、实时流式音轨翻译、libass 字幕渲染与外挂字体。 |
| DLNA 重写（jUPnP 4.0 + HttpCore、`DLNARendererService`） | 本版 cling + dlna aar 已可用；整体替换引入回归风险 |
| Android Auto、Material You、视频壁纸、视频过渡动画、通知/后台新 API | 系统版本/UI 框架限制（Android 12+/车载），4.4 无法或收益低 |
| 升级 minSdk 24 / targetSdk 37 / AGP 9.5 / OkHttp 5 | 直接违背本版 Android 4.4 兼容目标 |

---

## 五、建议的实施顺序

1. **A1 + A2（EPG/直播解析）**：纯数据解析，几乎不动 UI，先做。**✅ 已完成（0008）**
2. **A3（在线字幕搜索）**：用户感知最强；先做 SubtitleDB/射手/迅雷/ASSRT 四个源，其余源后续加。**✅ 已完成（0009，四源）**
3. **A4（弹幕搜索/弹幕 API）**：先做 API 搜索 + B 站抓取。
4. **A5（播放器小改）**：可与上面并行，逐项提交。**✅ 已完成（0009）**
5. **A6/A7** 按需。

---

## 六、核实依据

- 源码树对比：`_ok/clean`（OK 2.5.8 上游原始源码）vs `_up/TV-0d3bfd6537`（FongMi/TV 5.9.5 快照）；按包/类名统计差异（app/src 355 vs 630；仅影视 369 个类，仅本版 106 个类）。
- FongMi/TV 提交记录：GitHub API 拉取 `fongmi` 分支 2024-09-25 至 2026-12-22 共 2153 条（存于 `_ok/tmp/fm_commits.tsv` / `fm_func_commits.tsv`）；5.9.8 版本号取自 raw `app/build.gradle`（598 / 5.9.8）。
- 版本/依赖：`app/build.gradle`、`gradle/libs.versions.toml`、`settings.gradle` 两版对照。
- 本版功能现状：`_ok/work`（含 0001–0007 补丁）grep/阅读 `SettingActivity`、`SettingPlayerActivity`、`SettingDanmuActivity`、`SettingCustomActivity`、`SubtitleDialog`、`VideoActivity`、`Players`、`EpgParser`、`LiveParser` 等。
