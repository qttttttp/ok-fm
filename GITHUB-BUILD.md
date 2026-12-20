# 在 GitHub 上编译 OK影视（含 Android 4 补丁）完整步骤

本文两条路线：

- **路线 A（推荐）**：建一个自己的补丁仓库，只放补丁和任务流，CI 自动检出**上游 release 分支**源码 → 打补丁 → 出 APK
- **路线 B**：不想用 Actions，在本地/自己的机器上编译

> **最重要的一件事，先说清楚**
>
> 补丁的基线是 `FongMi/TV` 的 **`release` 分支**（版本 5.9.4 / `versionCode 594`）。
> **不是** `fongmi` 分支。`fongmi` 分支是 5.9.5 / `versionCode 595`，文件结构和依赖表都不一样。
>
> 用错分支的表现是：`0001` 在第一个文件 `app/build.gradle:20` 处就 `patch does not apply`，
> 后面跟着 8 条 `No such file or directory`（`TimeshiftSession.java` / `TimeshiftTimeline.java` 找不到）。
>
> 本文的工作流已经**显式写死** `repository: FongMi/TV` + `ref: release`，不会再踩这个坑。

---

## 前置：交付物里有什么

```
ok-tv-android4-kitkat-fixed.zip
├── .github/workflows/android.yml                    # 工作流（直接放仓库即可）
├── patches/
│   ├── 0001-android4-kitkat-full-support.patch      # 41 文件 +819 −151
│   └── 0002-landscape-row-clipping.patch            #  6 文件 +177  −17
└── GITHUB-BUILD.md
```

41 + 6 = **47 个文件**，与 `git diff --name-only` 的结果完全吻合。

**关键约束（踩了就失败）**：

| 项 | 要求 | 原因 |
|---|---|---|
| 源码分支 | `FongMi/TV` 的 **`release`** | 补丁基线的 `versionCode 594`，`fongmi` 是 595 |
| JDK | **17** | `sourceCompatibility VERSION_17`，脱糖依赖 JDK 17 的 javac |
| compileSdk / targetSdk | **37** | `gradle/libs.versions.toml` 里写死 |
| buildTools | **37.0.0** | 同上 |
| `local.properties` | **必须存在** | `app/build.gradle` 用 `withInputStream` 强制读取，缺文件配置阶段就抛异常 |
| 签名 | 必须有 keystore | `debug` 和 `release` 两个 buildType 都指向 `signingConfigs.release` |
| 补丁顺序 | 0001 → 0002 | 0002 修改的是 0001 之后的文件内容 |
| 补丁工具 | `git apply`（**不是** `patch`） | 需要零 fuzz、零 `.rej` |

---

## 路线 A：GitHub Actions 自动编译

### 步骤 1：建一个**空仓库**，不要去 Fork 上游

补丁仓库和源码仓库是分开的 —— CI 会自己下载上游源码。

1. 打开 `https://github.com/new`
2. 仓库名随意，例如 `ok-fm-kitkat`
3. **不要**勾选 "Add a README"、不要选模板，保持全空
4. 创建

> 为什么不用 Fork：上游 `fongmi` 分支本身是**不自洽**的（136 个 Java 文件 `import androidx.media3`，
> 但整个分支没有任何 media3 依赖声明），而 `release` 分支只存在于上游、你 Fork 过来也不会自动带过来。
> 与其纠结 Fork 哪个分支，不如建个干净仓库、只放补丁。

### 步骤 2：把补丁和工作流推进去

把 `ok-tv-android4-kitkat-fixed.zip` 解压到本地任意目录，然后：

```bash
# 换成你自己的仓库地址
cd /path/to/解压出来的目录

git init
git add .github patches GITHUB-BUILD.md
git commit -m "Add Android 4.4 support patches and CI build"

git branch -M main
git remote add origin https://github.com/<你的用户名>/ok-fm-kitkat.git
git push -u origin main
```

推上去之后目录结构必须是：

```
你的仓库/
├── .github/workflows/android.yml
├── patches/0001-android4-kitkat-full-support.patch
├── patches/0002-landscape-row-clipping.patch
└── GITHUB-BUILD.md
```

> **注意**：`.github` 是点开头的目录，Windows 资源管理器默认隐藏。
> 用 `git add .github` 显式添加，别用 `git add .` 之后以为加上了。

### 步骤 3：配置签名（可选但强烈建议）

不配也能出包：工作流会现场生成一个 `ci123456` 密码的自签 keystore。
但这样每次编译签名都变，**覆盖安装旧版本会失败**（`INSTALL_FAILED_UPDATE_INCOMPATIBLE`）。

配置真实签名：

**1）本地准备 keystore**（已有就跳过）。注意 `-alias` **必须是 `ci`**，工作流里写死的是这个：

```bash
keytool -genkeypair -v \
  -keystore my.jks -storepass 你的密码 -keypass 你的密码 \
  -alias ci -keyalg RSA -keysize 2048 -validity 36500 \
  -dname "CN=YourName, OU=Dev, O=YourOrg, L=City, S=Province, C=CN"
```

**2）转 base64**：

```bash
# macOS / Linux
base64 -i my.jks | tr -d '\n' > my.jks.b64

# Windows PowerShell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("my.jks")) | Set-Content my.jks.b64
```

**3）加 Secrets**：仓库页 → **Settings** → **Secrets and variables** → **Actions** → **New repository secret**

| Secret 名 | 值 |
|---|---|
| `KEYSTORE_BASE64` | `my.jks.b64` 的全部内容（一长串，**不要换行**） |
| `KEYSTORE_PASSWORD` | keystore 的 storePassword |

### 步骤 4：触发编译

三种方式任选：

- **手动（推荐首次用这个）**：仓库页 → **Actions** → 左侧 **Build Android APK** → 右侧 **Run workflow**
  - `flavors` 填 `leanback,mobile`（电视版 + 手机版），或只填一个
  - `build_type` 填 `release` 或 `debug`
- **自动**：往 `main` 分支 push，或开 Pull Request
- **定时**：本文未加 `schedule`，需要的话在工作流 `on:` 下自行补

手动触发的第一次运行最能看清日志，出问题也最好定位。

### 步骤 5：看日志确认补丁真的打上了

进 **Actions** → 点这次运行 → 展开 **应用补丁** 这一步，正常输出长这样：

```
补丁目录 patches，共 2 个
===============================================
>>> git apply patches/0001-android4-kitkat-full-support.patch
===============================================
>>> git apply patches/0002-landscape-row-clipping.patch
=== 检查残留 ===
全部补丁应用完成，无残留
```

同时 **补齐工作目录** 那一步会打印基线版本，用来二次确认分支没搞错：

```
versionCode 594
versionName 5.9.4
```

如果这里打出的是 `595` / `5.9.5`，说明检出的是 `fongmi` 分支，补丁必挂。

### 步骤 6：下载 APK

编译完成后：**Actions** → 点这次运行 → 页面底部 **Artifacts** → 下载 `apk-<运行号>.zip`，解压得到：

| 文件名 | 对应 |
|---|---|
| `leanback-arm64_v8a.apk` | 电视版 / ARM 64 位 |
| `leanback-armeabi_v7a.apk` | 电视版 / ARM 32 位 |
| `mobile-arm64_v8a.apk` | 手机版 / ARM 64 位 |
| `mobile-armeabi_v7a.apk` | 手机版 / ARM 32 位 |

命名规则来自 `buildSrc/.../AbiApkPackaging.groovy` 的 `hostFileName()`：
release 是 `<device>-<abi>.apk`（下划线形式），debug 是 `app-<device>-<abi>-debug.apk`。

---

## 路线 B：本地编译

### 步骤 1：准备环境

```bash
# JDK 17（必须，不是 11 也不是 21）
java -version    # 应显示 17.x

# Android SDK：需要 platform 37 + build-tools 37.0.0
sdkmanager --install "platforms;android-37" "build-tools;37.0.0" "platform-tools"
```

### 步骤 2：拿**正确的**源码分支

```bash
# 关键：-b release，不是默认分支
git clone -b release https://github.com/FongMi/TV.git
cd TV

# 确认版本是 594 / 5.9.4
grep -n 'versionCode\|versionName' app/build.gradle | head -3
```

**如果这行打出 595 / 5.9.5，立刻停下** —— 分支错了，后面全白做。

### 步骤 3：应用补丁

```bash
# 先预检，两个都必须输出 exit 0
git apply --check /path/to/patches/0001-android4-kitkat-full-support.patch
git apply --check /path/to/patches/0002-landscape-row-clipping.patch

# 预检都过了再真打
git apply -v /path/to/patches/0001-android4-kitkat-full-support.patch
git apply -v /path/to/patches/0002-landscape-row-clipping.patch

# 必须无残留
find . -name '*.rej' -o -name '*.orig'
```

`git apply -v` 的正常输出每个文件一行 `Applied patch ... cleanly`。
出现任何 `Hunk #N FAILED` 就停下看 `.rej`。

### 步骤 4：创建 `local.properties`

这一步不能省：

```properties
# 路径换成你自己的 SDK 位置
sdk.dir=/Users/you/Library/Android/sdk
# Windows: sdk.dir=C\:\\Users\\you\\AppData\\Local\\Android\\Sdk

# 签名（三行都必须有，缺一不可）
storeFile=/absolute/path/to/my.jks
keyAlias=ci
storePassword=你的密码
```

> `app/build.gradle` 用的是 `rootProject.file('local.properties').withInputStream { ... }`，
> 文件不存在会直接抛 `FileNotFoundException`，Gradle 连配置阶段都过不去。

### 步骤 5：编译

```bash
chmod +x gradlew

# 电视版 + 手机版（release）
./gradlew assembleLeanbackRelease assembleMobileRelease

# 只要手机版
./gradlew assembleMobileRelease
```

首次编译会下载 Gradle 与全部依赖，比较久。`splits.abi` 里 `universalApk=false`，
所以一次 `assemble<Flavor><Type>` 会同时产出 `arm64-v8a` 和 `armeabi-v7a` 两个 APK。

### 步骤 6：取产物

```
app/build/outputs/apk/mobile/release/mobile-arm64_v8a.apk
app/build/outputs/apk/mobile/release/mobile-armeabi_v7a.apk
app/build/outputs/apk/leanback/release/leanback-arm64_v8a.apk
app/build/outputs/apk/leanback/release/leanback-armeabi_v7a.apk
```

仓库还注册了 `export<Variant>ReleaseApks` 任务，会把 APK 额外复制到 `Release/apk/`。

---

## 常见失败与处理

| 报错 | 原因 | 处理 |
|---|---|---|
| `patch does not apply` @ `app/build.gradle:20` | **检出的是 `fongmi` 分支（595）** | 换 `release` 分支（594） |
| `No such file or directory` @ `TimeshiftSession.java` | 同上，`fongmi` 分支没这个文件 | 同上 |
| `FileNotFoundException: local.properties` | 没建这个文件 | 按路线 B 步骤 4 创建 |
| `Key store file ... not found` | `storeFile` 路径不对 | 用**绝对**路径 |
| `Failed to find target with hash string 'android-37'` | SDK 平台没装 | `sdkmanager --install "platforms;android-37"` |
| `Unsupported class file major version` | JDK 版本不对 | 换 JDK 17 |
| `SDK location not found` | `sdk.dir` 缺失 | `local.properties` 里补 `sdk.dir` |
| 补丁产生 `.rej` | 有冲突（通常是分支错） | 先改分支；真冲突就看 `.rej` 手工合并 |
| `cannot find symbol: setDropDownBackgroundTint` | material 版本低 | 补丁已升到 **1.11.0**，确认 `libs.versions.toml` 生效 |

---

## 两个补丁分别做什么

### 0001-android4-kitkat-full-support.patch（41 文件，+819 −151）

让 5.9.4 完整支持 Android 4.4（API 19）：

- `minSdk 24 → 19`，`multiDexEnabled true` + `MultiDex.install()`（API 19 必须手工装副 dex）
- 依赖全线降到支持 API 19 的版本：
  media3 `1.11.1 → 1.4.1`、okhttp `5.5.1 → 3.12.13`、room `2.8.5 → 2.6.1`、
  glide `5.0.10 → 4.16.0`、material `1.14.0 → 1.11.0`
- 新增 `androidx/media3/common/ForwardingSimpleBasePlayer.java` 兼容层
  （media3 1.4.1 没有 1.5+ 的 `State.Builder#setPlaylist(Timeline, Tracks, MediaMetadata)`）
- 把 `TimeshiftPlayback.java` / `TimeshiftSession.java` / `TimeshiftTimeline.java`
  从 `com.fongmi.android.tv.player` 移入 `androidx.media3.common` 包（rename，内容不变）
- 开 `coreLibraryDesugaring`（`desugar_jdk_libs_nio:2.1.5`），
  把 `List.of` / `Stream.toList` / `java.time` / `java.nio.file` 等降到 API 19 可用
- `splashscreen` 库（底线 API 21）换成平台原生 `windowSplashScreen*`
- 预编译 AAR（声明 minSdk 24）换成仓库自带源码模块：
  `implementation files('libs/hook-release.aar','libs/tvbus-release.aar')` → `project(':hook')` / `project(':tvbus')`，
  `settings.gradle` 相应补 `include ':hook'` / `include ':tvbus'`
- `media3-datasource-okhttp:1.4.1`（minSdk 21）用
  `<uses-sdk tools:overrideLibrary="androidx.media3.datasource.okhttp" />` 精确覆盖

**关于 material 为什么是 1.11.0 而不是 1.9.0**：
`SpiderDialog.java:337` 调用了 `setDropDownBackgroundTint`，这个方法 **1.9.0 没有、1.10.0 才加入**。
1.11.0 是「仍声明 minSdk 14」且具备该方法的版本，17 个传递依赖 minSdk 全部 ≤19。

### 0002-landscape-row-clipping.patch（6 文件，+177 −17）

修横屏列表"一行后一条横杠 / 像屏幕分界线"：

- **根因**：横屏可用高度 564px，单行高 527px，剩下 37px 成了第二行的残条；
  `getScreenWidth()` 在 API 30+ 用 `getBounds()`（含导航栏），API 28/29 用 `getMetrics()`（已扣导航栏），
  横屏差 126px，导致安卓 9/10 露出 37px（明显横条），安卓 11+ 只露 4px（看不见）
- **修复**：`TypeFragment.clipToFullRows()` 把列表高度裁到整行倍数；`Product.getContentWidth()` 统一宽度口径；
  顺手修 `getCutout()` 的 `left | right` 位或 bug（应为相加）
- 同时打通分辨率变化后的重算链路（`onConfigurationChanged` 同时比较 `orientation` 与 `smallestScreenWidthDp`）

涉及文件：`mobile/Product.java`、`mobile/ui/activity/HomeActivity.java`、
`mobile/ui/adapter/VodAdapter.java`、`mobile/ui/fragment/{FolderFragment,TypeFragment,VodFragment}.java`

---

## 验证记录

两个补丁在**纯净上游 `FongMi/TV` release 分支（5.9.4 / versionCode 594）**上实测：

```
git apply --check 0001  → exit 0
git apply --check 0002  → exit 0
git apply -v 0001       → Applied patch ... cleanly（逐文件）
git apply -v 0002       → Applied patch ... cleanly（逐文件）
.rej / .orig 残留        → 0
变更文件数               → 47
```

两棵独立验证树（`_relbranch/verify`、`_e2e`，后者从 zip 解压并执行工作流抽出的脚本）
与工作树逐文件哈希比对：`identical 1409 / differ 0`、`identical 1404 / differ 0`。

基线正确性核验：`_relbranch/relrepo`（上游 release `9d41f2e`）与原基线 `_src/TV-release`
逐文件比对 `1407 files / identical 1407 / differ 0`。

---

## 一句话总结

**路线 A**：建空仓库 → 推 `.github/workflows/android.yml` + `patches/` → Actions 里 Run workflow → 下 APK。
（工作流自己检出 `FongMi/TV@release`，不用 Fork、不用管上游分支。）

**路线 B**：`git clone -b release FongMi/TV` → 确认 `versionCode 594` → `git apply` 两个补丁 →
建 `local.properties`（含 `sdk.dir` 和签名三行）→ `./gradlew assembleLeanbackRelease assembleMobileRelease`。