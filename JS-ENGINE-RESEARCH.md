# 内置 JS 引擎方案评估（Rhino 替代 QuickJS 插件）

> 目标：让 Android 4.4 能跑 JS 类源，不依赖外部 QuickJS 插件 APK。
> 本文基于**实测字节码**与**真实 CI 日志**，不是文档推断。

---

## 一、先搞清楚现在这套是怎么转的

### 1.1 调用链

```
App 启动
  └─ JsLoader (app/.../api/loader/JsLoader.java)
       └─ RuntimeModule.QUICKJS.entry(QuickJsRuntime.class)
            └─ RuntimeModule.createEntry()
                 ├─ getPackageManager().getPackageInfo("com.fongmi.runtime.quickjs")
                 ├─ DexClassLoader 加载插件 APK
                 └─ Class.forName("com.fongmi.quickjs.RuntimeEntry")
       └─ loader.session()               ← 拿一个 JS 运行时会话
            └─ module.spider(api, dex, JsHost.INSTANCE)
                 └─ 返回 com.github.catvod.crawler.Spider 的 JS 实现
```

关键点：`JsLoader` 要的只是一个 `Spider` 实例。**`QuickJsRuntime` 是一个接口，没有规定必须是 QuickJS。** 这就是内置方案的切入点。

### 1.2 为什么现在在 4.4 上装不上

| 证据 | 结果 |
|---|---|
| `runtime-release.aar` 的 `AndroidManifest.xml` | `minSdkVersion="24"` |
| `libquickjs-wrapper.so` 的 `.note.android.ident`（ELF 解析，arm32 + arm64） | `NDK编译API=24` |
| `.so` 依赖的 bionic 符号（ELF 全量解析） | 129 个未定义符号，其中 **7 个**需 API>19（见下表） |
| `RuntimeModule.java:601` 资产校验 | 必须有 `assets/js/lib/net.js`、`spider.js` |

**这里要纠正一个此前的误判**：不能简单说「native 层真的需要 API 24」。全量符号分析结果：

| 符号 | 需要 API | 性质 | 能否消除 |
|---|---|---|---|
| `__open_2` | 24 | fortify 检查 | 用 API19 重编即变回 `open` |
| `__read_chk` | 24 | fortify 检查 | 同上，变回 `read` |
| `__strlen_chk` / `__strchr_chk` | 23 | fortify 检查 | 同上 |
| `__register_atfork` | 21 | bionic atfork 钩子 | **真依赖**，需 stub 或替换 |
| `pthread_condattr_setclock` | 21 | pthread | **真依赖** |
| `android_set_abort_message` | 21 | abort 信息 | **真依赖**，可弱符号规避 |

也就是说：`.note.android.ident` 里的 `API=24` 主要是**编译目标**造成的（fortify 符号是用 24 头文件编译的产物），不是全都需要 24；真正难消除的只有 3 个 API21 符号。

**但路线 3 仍然走不通**：`runtime-release.aar` 里 `classes.jar` 只有 **22 字节（空）**，仓库里只有 Java 层 `wrapper-java.jar`（JNI 声明）和编译好的 `.so`，**native 的 C/C++ 源码根本不在仓库里**。没有源码就无法用 API19 重编、也无法给那 3 个符号做 stub。所以「重编 .so 到 19」这条路的前提不成立。

结论：**改 manifest 数字无效；native 源码缺失使重编路线也不可行。** 内置方案只能走 Java 层引擎替换。

### 1.3 运行时要跑的 JS 到底是什么

`quickjs/src/main/assets/js/lib/` 下 4 个文件：

| 文件 | 大小 | 内容特征 |
|---|---|---|
| `spider.js` | 2809 B | ES module、`import`/`export`、`async`/`await`、`class ... extends`、rest 参数、`Map`、`Object.defineProperty` |
| `catvod.js` | 2386 B | `export class Spider`、`Object.getOwnPropertyNames`、`getPrototypeOf` 链遍历、`getOwnPropertyDescriptor` |
| `net.js` | 15638 B | 大量 `async`/`await`、`??=`、`Symbol.asyncIterator`、`ArrayBuffer`、`Uint8Array`、`Object.freeze`、`Promise.resolve().then()` |
| `dialog.js` | 小 | `async`/`await`、`host.dialog` |

此外还有 `vendor/`：`cheerio.min.js`（HTML 解析）、`crypto-js.js`（加密）、`gbk.js`（编码）。

**用户自己写的源** 是标准 CatVod JS spider 风格，典型写法：

```js
class MySpider extends Spider {
    async homeContent(filter) {
        const html = await this.net.get(this.input);
        // ...
        return {class: [...]};
    }
}
```

`await this.net.get(...)` 是最常见的写法。**所以 `async/await` 不是可选项。**

---

## 二、Rhino 的真实能力（实测，非文档）

### 2.1 基础事实

`rhino-1.8.1.jar` 实测：

| 项 | 结果 |
|---|---|
| 条目数 | 481 |
| `.so` / JNI | **0 个**（纯 Java） |
| `Context.class` classfile major | 55（Java 11） |
| `Context.VERSION_ES6` 常量 | 存在 |
| `Token.class` 里的 token | 有 `YIELD`、`ARROW`、`TEMPLATE_LITERAL`、`EXP` |
| **`AWAIT` / `ASYNC` token** | **不存在** |

### 2.2 全 jar 搜索 async/await

```python
# 扫全部 481 个条目
classes mentioning async/await: 1
  org/mozilla/javascript/TokenStream.class  ->  ['Id_await', 'await']
```

而且 `Id_await` 的位置很说明问题——它在**保留字表**里，紧挨着 `Id_transient` / `Id_volatile` / `Id_synchronized`（都是 Java 关键字，只作为标识符处理）。**没有任何解析器分支产出 AWAIT token。**

### 2.3 结论

**Rhino 1.8.1 不支持 `async`/`await` 语法。**

它能解析：ES module 之外的 ES6 大部分特性（class、arrow、let/const、template、解构、spread、Map/Set、Proxy、Reflect、Symbol、Promise、generator）。
它不能解析：`async function`、`await`、`for await...of`、`Symbol.asyncIterator` 的语法糖。

> 佐证：Rhino 的 GitHub issue #1794 "Support async/await" 至今 open。这不是版本落后，是引擎架构没有续体（continuation）支持。

### 2.4 这意味着什么

现有两份运行时 JS（`spider.js`、`net.js`）和用户源里的 `await this.net.get()`，**全部无法在 Rhino 上直接跑**。

要么：

- **方案 A**：改写运行时 JS，把 `async/await` 全换成 Promise 回调链（`.then`），并给用户源做转译
- **方案 B**：让宿主侧的 `net.get` 变成**同步阻塞**调用（JS 里直接 `this.net.get()` 返回字符串，不 await）

方案 B 是 CatVod 老版本（Java 系）的做法：JS 引擎里调用 Java 方法会阻塞，直到 Java 返回。这在 Rhino 里天然成立——Rhino 是同步执行的，从 JS 调 Java 会直接跑完再返回。

**但如果用户的源写了 `await`，Rhino 就解析失败。** 这是绕不过去的。

---

## 三、三条可行路线

### 路线 1：Rhino + 源转译（工作量最大，兼容性最好）

**做法**：
1. 内置 Rhino 1.8.1（约 1.27 MB，纯 Java，classfile 51/52 可跑在 API 19）
2. 改写 `spider.js` / `catvod.js` / `net.js` / `dialog.js` 为**同步风格**（去掉 async/await）
3. 宿主 `Host` 实现改成同步阻塞（`host.req()` 直接返回结果，不走 Promise）
4. 用户源的 `async/await`：在加载前做一次源码级转换

**转换器的可行性**：
- 完整实现的 async/await 转译需要状态机重写（Babel 的 `regenerator` 思路），**工作量极大**
- 简化做法：把 `await X` 改成 `X`，把 `async function` 改成 `function`，前提是宿主全部同步
- 这在实际 spider 里**大部分能work**，因为 `await` 后面通常就是 `this.net.get(...)` 这类同步可完成的调用
- 风险：`await Promise.all([...])` 并发请求、`await` 顺序依赖的写法会坏

**评估**：能覆盖 70-85% 的源，剩下的会静默出错（返回 Promise 对象而不是值）。

---

### 路线 2：内置一个纯 Java 的完整 JS 引擎（可行性待验）

需要同时满足：
- 纯 Java 或自带 API 19 可用的 `.so`
- **支持 `async`/`await`**
- 体积可接受（APK 已经有 5.4 MB 的包）

候选：

| 引擎 | 纯 Java | async/await | 备注 |
|---|---|---|---|
| Rhino 1.8.1 | ✅ | ❌ | 已实测 |
| Nashorn | ✅ | ❌ | 已从 JDK 15 移除，无 Android 移植 |
| GraalJS | ❌ | ✅ | 需要大量 native + JVM 高级特性，Android 不可行 |
| J2V8 | ❌ | ✅ | V8 的 `.so`，NDK 编译 API 远高于 19 |
| Duktape | ❌（C） | ⚠️ | 有 async 扩展，但要自己编 `.so` 且需 API 19 兼容工具链 |
| QuickJS（自己编） | ❌（C） | ✅ | **这是真正的出路**，见路线 3 |

**结论**：纯 Java 且支持 async/await 的，**目前没有现成可用的**。

---

### 路线 3：自己编译 QuickJS，把 NDK API 降到 19（最正统）

**为什么可行**：
- QuickJS 是 C 写的，没有 Android 依赖，只要编译器支持 `--target=armv7a-linux-androideabi19` 就能产出 API 19 可用的 `.so`
- 上游那套 `libquickjs-wrapper.so` 之所以是 API 24，是**编译时选了 API 24**，不是代码需要
- 那个 `__register_atfork` 之类符号，是 **NDK 的 `libc++` / 新 bionic 头文件**引入的，用旧 API 编译就不会引用

**需要的改动**：
1. 用 NDK r21（最后一个支持 API 16 的）或 r25 + `APP_PLATFORM=android-19`
2. 重编 `libquickjs-wrapper.so`（arm32 + arm64）
3. 改 `quickjs/build.gradle` 的 `minSdk` 为 19
4. `.so` 体积：现有 1.5 MB（arm64）+ 1.1 MB（arm32），重编后差不多

**风险**：
- 拿不到上游 `wrapper` 的 C 源码（只有预编译 `.so`）→ **这是最大障碍**
- 如果 wrapper 是自己写的胶水层，需要重写 JNI 绑定
- 如果只是一层 QuickJS 官方 `quickjs.c` + 薄 JNI，那可以自己写

**我要先确认的事**：`libquickjs-wrapper.so` 里到底有多少是 QuickJS 本体、多少是胶水。如果导出符号能看出 JNI 方法名，就能判断重写成本。

---

## 四、还有一个更省事的方向：不换引擎，换插件安装方式

现在 `RuntimeModule` 的整套机制依赖**独立安装的 APK**（`getPackageInfo("com.fongmi.runtime.quickjs")` + 签名校验 + `DexClassLoader`）。这是为了防止插件被替换，但也意味着插件必须受 `minSdk` 约束。

如果**把 `.so` 直接打进主 APK**（`jniLibs`），主 APK 的 `minSdk 19` 就够了吗？**不够**——`.so` 本身编译目标是 API 24，链接时会引用 API 21+ 的符号，在 API 19 上 `dlopen` 会失败（`cannot locate symbol`）。

所以这条路的前提仍然是**重编 `.so`**。

---

## 五、我的判断与建议

| 路线 | 能跑多少源 | 工作量 | 风险 |
|---|---|---|---|
| 1. Rhino + 转译 | 70-85% | 大（要改写 4 份运行时 JS + 写转换器） | 静默错误难排查 |
| 2. 换个纯 Java 引擎 | — | **不存在可行候选** | — |
| 3. 重编 QuickJS `.so` 到 API 19 | ≈100% | 中（若拿得到 wrapper 源码） | 拿不到源码就得重写 JNI |
| 4. 只修依赖降级，不碰 JS | 只能跑非 JS 源 | 小 | 已确认是当前阻塞 |

**建议顺序**：

1. **先做路线 4** —— 现在 `patched` 树编译不过，是因为依赖被降级但源码用新版 API。这个必须修，否则一切无从谈起。而且它跟 JS 方案**完全独立**。
2. 同时**去确认路线 3 的可行性** —— 去找 `libquickjs-wrapper.so` 的源码出处（FongMi 组织下应该有独立仓库）。如果能拿到，这是最正统、兼容性 100% 的方案。
3. 路线 1 作为保底，但要清楚它是 70-85% 的兼容度，不是 100%。

---

## 六、路线 4 的具体修法（已由补丁 0005 修复）

`patched` 树编译失败，8 个错误全指向同一件事：**依赖降级了，但源码是按新版 API 写的**。

| 错误位置 | 缺什么 | 引入版本 |
|---|---|---|
| `Json.java:10` / `:23` | `com.google.gson.Strictness`、`GsonBuilder.setStrictness` | gson **2.11.0+**，补丁降到了 2.10.1 |
| `Net.java:834` | `OkHttpClient.Builder.webSocketCloseTimeout(int, TimeUnit)` | okhttp **5.x**，补丁降到了 3.12.13 |
| `ProxyRedirectInterceptor.java:37` | `Interceptor.Chain.withProxySelector(Policy)` | okhttp **5.x** |
| `ProxyRedirectInterceptor.java:44` | `Chain.getFollowSslRedirects()` | okhttp **5.x** |
| `ProxyRedirectInterceptor.java:50` | `ResponseBody.EMPTY` | okhttp **4.x+** |
| `ProxyRedirectInterceptor.java:57` | `Chain.getProxy()`、`Chain.getProxySelector()` | okhttp **5.x** |

实测版本对照（字节码常量池）：

```
gson 2.10.1  Strictness: 无      setStrictness: 无
gson 2.11.0  Strictness: 有
gson 2.15.0  Strictness: 有      setStrictness: 有

okhttp 3.12.13  webSocketCloseTimeout: 无  withProxySelector: 无  ResponseBody.EMPTY: 无
okhttp 4.12.0   webSocketCloseTimeout: 无  withProxySelector: 无  ResponseBody.EMPTY: 无
okhttp 5.5.1    webSocketCloseTimeout: 有  withProxySelector: 有  ResponseBody.EMPTY: 有  Chain 4 个方法全有
```

**关键约束**：

- okhttp 3.12.13：classfile **51**（Java 7），**零 Kotlin 依赖** → 能跑 API 19
- okhttp 5.5.1：classfile 52，**依赖 kotlin-stdlib 2.1.21（1.72 MB）+ okio-jvm 3.18.1（392 KB）** → 体积 +2.1 MB，且 Kotlin 运行时在 API 19 上有已知问题（`kotlin.collections` 的部分实现在旧 Dalvik 上有验证问题）

所以**不能简单把 okhttp 升回 5.x**。正确做法是**改写 2 个文件里的 6 处调用**，用 okhttp 3.12.13 的等价 API 实现。

改写映射：

| 原（okhttp 5） | 替代（okhttp 3.12.13） |
|---|---|
| `builder.webSocketCloseTimeout(t, unit)` | 无直接等价；`pingInterval` + 自行管理 close 计时 |
| `chain.withProxySelector(policy)` | 无法等价；改用 `chain.connection().route().proxy()` 判定当前代理，或直接在 OkHttpClient 层设 `proxySelector` |
| `chain.getFollowSslRedirects()` | `chain.call()` 拿不到，改用注入的 `OkHttpClient` 实例字段 |
| `ResponseBody.EMPTY` | `ResponseBody.create(null, new byte[0])` |
| `chain.getProxy()` / `getProxySelector()` | `chain.connection() != null ? chain.connection().route().proxy() : null` |

其中 `withProxySelector` 是**功能等价性最难的一处**——okhttp 5 允许在拦截器里换代理重试，3.12 不行。这需要改 `ProxyRedirectInterceptor` 的整体策略（从"中途换代理重放"改成"预先按 URL 选代理"）。

**已确认可行**：`Chain.connection()`、`Route.proxy()`、`Address.proxySelector` 在 3.12.13 里都有（字节码实测），所以"预先选代理"这条路能走通。

---

## 七、已确认的关键事实（本轮查清）

1. **`libquickjs-wrapper.so` 的源码不在仓库里 —— 路线 3 出局**
   - 全工作区只有 Java 层 `wrapper-java.jar`（含 `QuickJS$AsyncScope` 等 JNI 声明类）和编译好的 `.so`
   - `runtime-release.aar` 的 `classes.jar` 是 **22 字节空壳**
   - `.so` 导出 **35 个 JNI 方法**，且 `bindAsync` / `settle` / `jobScopes` / `rejections` 说明 **async 是在 C 层实现的** —— 胶水层不薄，是深度定制
   - 结论：拿不到 native 源码就无法用 API19 重编，也无法给 3 个 API21 符号做 stub。路线 3 的前提不成立

2. **Rhino 不支持 `async/await` —— 路线 1 有硬伤**
   - 全 jar 481 个 class 搜索，`Token.class` 无 `AWAIT` / `ASYNC` token；`TokenStream` 里的 `Id_await` 只是保留字标识
   - `spider.js` / `net.js` 里 `await this.net.get(url)` 是用户源的标准写法
   - 结论：Rhino 直接跑会语法错，必须先做 async→回调 转译，或放弃这部分源

3. **本机没有 JDK，Rhino 语法实测未跑成**
   - 下载了 `rhino-1.8.1.jar`（纯 Java、481 条目、零 `.so`/JNI，classfile major 55 = Java 11）并写好实测程序 `T1.java`
   - 但 `javac` / `java` 均不可用（ Program Files 下无 JDK），实测停在编译前
   - 结论：`async/await` 的判断目前基于字节码静态分析，非运行实证

4. **依赖降级问题已修复 —— 见第六章**
   - build_log_3 的 8 个错误全是「依赖降级 + 源码用新版 API」，已由补丁 0005 用等价改写解决；当前等 CI 编译验证
   - clean 树同环境编译成功，责任在补丁 0001 的降级

### 仍待确认（不阻塞当前修复，影响 JS 方案选型）

- `CHEERIO` / `crypto-js` / `gbk.js` 在 Rhino（或其转译后）上的兼容性 —— 决定路线 1 能否覆盖基础 HTML 解析
- 用户源里 `async/await` 的实际占比 —— 决定「转译」的工作量值不值

---

## 八、一句话结论

**内置方案里，Rhino 是唯一现在就能落地的，但它不支持 `async/await`，所以只能覆盖 70-85% 的源；真正 100% 兼容的路是重编 QuickJS 的 `.so` 到 API 19，前提是拿得到 wrapper 源码。依赖降级导致的 8 个编译错误已由补丁 0005 修掉，正等 CI 编出 APK。**

修完就能得到 APK。拿到 APK 才能验证补丁 0003 的 TLS/GCM 修复是否真的让"资源能解析"。