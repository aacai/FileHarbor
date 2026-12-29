# FileHarbor 鸿蒙端（Kuikly Compose）接入指南

给需要引入 / 接手鸿蒙端的同学。一句话概括架构：**UI 用 Kuikly Compose DSL，平台能力用 NativeModule + ArkTS Adapter 桥接，纯 JVM 库不迁到鸿蒙**。

---

## 1. 必须安装的官方技能

接入 Kuikly 开发**必须先引入腾讯官方的 `Tencent-TDS/KuiklyUI-AI` 技能/规则仓库**（面向 Cursor、CodeBuddy、Claude Code、Windsurf 等 AI 编程助手），否则 AI 容易按 AndroidX Compose 的写法生成在鸿蒙编不过的代码。

- 仓库：`https://github.com/Tencent-TDS/KuiklyUI-AI`
- 内容：Rules（`.mdc` 项目级规则）+ Skills（具体开发任务技能），覆盖 Kuikly DSL、Kuikly Compose DSL、UI 组件、动画、网络、协程、原生扩展、资源管理、多模块配置、性能分析等。

### 1.1 安装 Skills

**本项目已把官方仓库的 skills 与 rules 直接复制到 `.codebuddy/skills/` 与 `.codebuddy/rules/`**，开箱即用，无需再执行安装命令。目录结构：

```text
FileHarbor/
└── .codebuddy/
    ├── skills/                  # 13 个官方 skill（每个含 SKILL.md）
    │   ├── kuikly-ui-framework/
    │   ├── kuikly-compose-interop-dsl/
    │   └── ...
    └── rules/
        ├── pr.mdc
        ├── kuiklyComposeDSL.mdc
        └── kuiklyDSL.mdc
```

更新时二选一：

```bash
# 方式一：skills CLI
npx skills add Tencent-TDS/KuiklyUI-AI/skills
npx skills update Tencent-TDS/KuiklyUI-AI/skills

# 方式二：直接 clone + cp 覆盖（不依赖 npx）
git clone --depth 1 https://github.com/Tencent-TDS/KuiklyUI-AI.git /tmp/KuiklyUI-AI
cp -r /tmp/KuiklyUI-AI/skills/. .codebuddy/skills/
cp /tmp/KuiklyUI-AI/rules/*.mdc .codebuddy/rules/
```

本项目主要用 **Kuikly Compose DSL**，重点相关技能：

| Skill | 用途 |
|---|---|
| `kuikly-ui-framework` | View/Text/Button/List/Image 组件、Router/Network/SP 模块、布局与事件 |
| `kuikly-compose-interop-dsl` | 在 Compose DSL 页面集成 Kuikly DSL 组件 / 调用 Kuikly Modules |
| `kuikly-expand-api` | 自定义 Module 扩展原生 API（本项目 NativeModule 桥接直接对应） |
| `kuikly-expand-view` | 自定义原生 View 暴露给 Kuikly |
| `kuikly-network-and-json` | `NetworkModule` HTTP 与 JSON |
| `kuikly-coroutines-threading` | 协程与线程切换 |
| `kuikly-assets-resource` | 资源加载 |
| `kuikly-multi-module-config` | 多模块配置、`KuiklyCoreEntry` 冲突处理 |
| `kuikly-recomposition-analyzer` | Compose DSL 重组性能分析 |

### 1.2 安装 Rules（CodeBuddy）

把 `rules/kuiklyComposeDSL.mdc` 复制到项目 `.codebuddy/rules/`（本项目用 Compose DSL，只需这一条；若写 Kuikly DSL 才加 `kuiklyDSL.mdc`）：

```text
FileHarbor/
└── .codebuddy/
    └── rules/
        ├── pr.mdc                  # 已有
        └── kuiklyComposeDSL.mdc    # 从 KuiklyUI-AI 复制
```

其他工具：Cursor 放 `.cursor/rules/kuiklyComposeDSL.mdc`；Claude Code 合并进 `CLAUDE.md` 或用 `@rules/kuiklyComposeDSL.mdc` 引用。

> 仓库仍在开发中，需定期同步 Rules 与 Skills 更新；按实际 DSL 选择规则，不要混用 Kuikly DSL 与 Compose DSL 规则。

---

## 2. 需要的工具链

| 项 | 版本 / 要求 | 说明 |
|---|---|---|
| DevEco Studio | 含 HarmonyOS SDK | 打开目录必须是 `ohos/ohosApp`（不是 workspace 根或 `ohos/`） |
| JDK | 17（如 `C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot`） | Kotlin/Native `2.0.21-KBA` 无法解析 DevEco JBR 25 |
| Kotlin / Kuikly | `2.0.21-KBA-010` / `2.34.0-2.0.21-ohos` | KMP 侧 `core/core-annotations/compose` 与 ArkTS 侧 `@kuikly-open/render:2.34.0` 必须同版本 |
| PowerShell | `pwsh` | 构建脚本入口，VSCode tasks 用 `type: "process"` + `pwsh -File` |
| 知识栈 | Kotlin Multiplatform、Compose DSL、Kuikly `@Page`/`Module`、ArkTS `@kit.*` | — |

---

## 3. 接入原则

1. **Compose 布局能复用，但不是零改造直接跑。** 主应用 `androidx.compose.*` + Material 3 + okui 的渲染后端是 AndroidX/Skia，鸿蒙跑不了；鸿蒙用 `com.tencent.kuikly.compose.*`（上层 Compose 语义，下层 Kuikly Core 经 ArkUI C-API 渲染）。
2. **页面基类 `ComposeContainer` + `@Page("xxx", supportInLocal = true)`**，在 `willInit()` 里 `setContent { ... }`，由 KSP（`core-ksp`）生成 `KuiklyCoreEntry.kt` 注册路由。
3. **平台能力靠 NativeModule 桥接**：Kotlin `Module.moduleName()` 与 ArkTS `MODULE_NAME` 严格一致，在 `KuiklyViewDelegate.ets` 注册。同步用 `syncToNativeMethod`（`syncMode()=true`），异步用 `asyncToNativeMethod`。
4. **纯 JVM 库不迁到鸿蒙**（zip4j、Room、Ktor、dexlib2、apk-parser、BouncyCastle 等在 `ohosArm64` 无实现；DEX/APK 逆向改用 Rust `apkscope` 经 NAPI 接入，见 `KRApkAnalyzerModule`）。**平台能力优先用 ohpm 现成库 / 系统能力，不手写协议栈**：HTTP 客户端用 `@ohos.net.http`，HTTP 服务端用 `@ohos/polka`，FTP 服务端用 `@ohos/ftp-srv`，FTP 客户端用 `@ohos/basic-ftp`，WebDAV 客户端用 `@ya520/webdav`，压缩用 `@ohos.zlib` + `@ohos/commons-compress`，局域网发现用 `@kit.NetworkKit` MulticastSocket，数据库用 `@ohos.data.relationalStore`，扫码用 `@kit.ScanKit`，图片/音频用 `@kit.ImageKit` + `@kit.MediaKit`。
5. **宿主容器 `Index.ets` 必须传 `executeMode: KRRenderNativeMode.Native`**，并配合 `@State showKuikly` 门控；否则 `initKuikly()` 不执行、`@Page` 路由全不注册、显示默认 Kuikly 页。
6. **单模块不能同时有 `expect` 和 `actual`**：独立 ohos 构建只有 `commonMain` 一个源集，平台抽象在 `compat-migration` 合并为单一实现（见 `compat-migration/zhiqiu/app/fileharbor/Platform.kt`）。
7. **Kotlin/Native 无 Java 反射、无 `System.*`**：不用 `T::class.java` / `String.format` / `System.currentTimeMillis()`。

---

## 4. 目录结构

```
ohos/
├── build-hap.ps1                 # 一键构建 + 公共测试签名（VSCode tasks 入口）
├── build-ohos.ps1                # 编译 Kuikly Kotlin/Native libshared.so（强制 JDK 17）
├── sign-hap.ps1                  # 用 SDK 内置 OpenHarmony.p12 签名并验签
├── sync-from-main.ps1            # 同步主应用（-FullUI 生成全量迁移镜像）
├── migrate-ui.ps1                # 机械迁移主应用 UI 源码到 build/migrated-src/kotlin
├── gen-compat.ps1                # 从主应用生成资源/图标 compat
├── gradle.properties             # kuikly.artifact / coreDirs（纯 KMP core 源码目录）
├── compat-migration/             # 稳定构建只启用字符串资源与解析器，其余用于全量迁移
├── kuikly-shared/                # KMP 模块，产出 libshared.so
│   ├── build.gradle.kts          # 依赖 core/core-annotations/compose + serialization KBA
│   └── src/commonMain/kotlin/
│       ├── compat/java/io/File.kt          # 稳定构建保留的 java.io.File 兼容
│       ├── compat/java/security/MessageDigest.kt # 委托 crypto-core 的 SHA-256 兼容
│       └── zhiqiu/app/fileharbor/ohos/     # 手写 Kuikly 页面与 NativeModule
│           ├── OhosBridge.kt    # NativeModule 统一注入入口
│           ├── icons/        # 真矢量图标引擎（SvgPathOps 共享解析 + Compose/DSL 双渲染 + 开源图标表）
│           ├── filemanager/  # 文件管理器 + FileManagerNativeModule（原生 ZIP 压缩/解压/列条目、RDB 书签、矢量图标）
│           ├── download/     # 下载中心 + DownloadNativeModule（@ohos.net.http 多线程/m3u8、矢量图标）
│           ├── texteditor/   # 文本查看/编辑（原生 AES-256-GCM 加密/解密笔记、矢量图标）
│           └── signature/    # 签名管理/选择（Kuikly DSL 矢量图标）
│           ├── archive/      # KRArchiveModule（@ohos.zlib zip + @ohos/commons-compress 流格式/tar）
│           ├── database/     # KRDatabaseModule（数据库）
│           ├── http/         # KRHttpModule（HTTP 客户端，@ohos.net.http）
│           ├── httpserver/   # KRHttpServerModule（HTTP 文件服务端，@ohos/polka）
│           ├── ftpserver/    # KRFtpServerModule（FTP 文件服务端，@ohos/ftp-srv）
│           ├── ftpclient/    # KRFtpClientModule（FTP/FTPS 客户端，@ohos/basic-ftp）
│           ├── lan/          # KRLanDiscoveryModule（局域网发现层，MulticastSocket 组播心跳）
│           ├── scan/         # KRScanModule（@kit.ScanKit 默认 UI 扫码 + 生成二维码 PNG）
│           ├── media/        # KRMediaModule（@kit.ImageKit 图片信息/缩略图 + @kit.MediaKit AVPlayer/AVRecorder）
│           ├── apkanalyzer/  # KRApkAnalyzerModule（Rust apkscope 经 NAPI：DEX/APK/AXML 只读分析）
│           ├── webdav/       # KRWebDavModule（WebDAV 客户端，@ya520/webdav）
│           └── crypto/       # KRCryptoModule（加密）
└── ohosApp/                      # DevEco 工程（正确打开目录）
    └── entry/src/main/
        ├── ets/pages/Index.ets              # Kuikly 宿主容器
        ├── ets/kuikly/KuiklyViewDelegate.ets # 注册自定义 NativeModule
        ├── ets/kuikly/adapters/*.ets        # ArkTS 原生能力实现
        └── cpp/                             # NAPI 桥接 libshared.so
```

---

## 5. 新增一个鸿蒙页面的步骤

1. 在 `ohos/kuikly-shared/src/commonMain/kotlin/zhiqiu/app/fileharbor/ohos/<feature>/` 建 `XxxComposePager.kt`，继承 `ComposeContainer`，加 `@Page("fileharbor_xxx", supportInLocal = true)`。
2. `willInit()` 里 `setContent { ... }`；UI 用 `com.tencent.kuikly.compose.*`，处理安全区（`pagerData.safeAreaInsets`）。
3. 需要平台能力：定义或复用 `XxxNativeModule.kt`（`MODULE_NAME`），在 `KuiklyViewDelegate.ets` 注册对应 `XxxModuleAdapter.ets`。
4. 在 `Index.ets` 的 `VALID_PAGES` 白名单加入页面名；跳转用 `acquireModule<RouterModule>(RouterModule.MODULE_NAME).openPage("fileharbor_xxx", JSONObject().apply { put("path", ...) })`，返回用 `closePage()`。
5. 构建验收：`pwsh -NoProfile -ExecutionPolicy Bypass -File ohos\build-hap.ps1 -BuildMode debug -Full`。

---

## 6. 常用命令

```powershell
# 稳定构建（手写 Kuikly 页面 + core/compat，产出签名 HAP）
pwsh -NoProfile -ExecutionPolicy Bypass -File ohos\build-hap.ps1 -BuildMode debug -Full

# 全量迁移验证（打开 kuikly-shared/build.gradle.kts 两行 srcDirs 后）
pwsh -NoProfile -ExecutionPolicy Bypass -File ohos\sync-from-main.ps1 -FullUI
```

稳定构建只引入 `compat-migration` 的字符串资源及解析器。其余兼容层与 `build/migrated-src/kotlin` 仅用于全量迁移验证。

---

## 7. 依赖库桥接选型

四块核心平台能力已落地为 `NativeModule + ArkTS Adapter`，统一在 `KuiklyViewDelegate.ets` 注册，并由 `OhosBridge.install` 注入供 compat 层与业务代码获取：

| Module | Kotlin 定义 | ArkTS Adapter | 原生能力 |
|---|---|---|---|
| `KRArchiveModule` | `ohos/archive/ArchiveNativeModule.kt` | `ArchiveModuleAdapter.ets` | `@ohos.zlib`（zip 打包/解包/列条目）+ `@ohos/commons-compress`（gzip/deflate/zstd/lz4/snappy/bzip2/xz/brotli/z 单文件流，tar 打包/解包） |
| `KRHttpModule` | `ohos/http/HttpNativeModule.kt` | `HttpModuleAdapter.ets` | `@ohos.net.http` 客户端（GET/POST/PUT/DELETE/HEAD/PATCH/OPTIONS） |
| `KRHttpServerModule` | `ohos/httpserver/HttpServerNativeModule.kt` | `HttpServerModuleAdapter.ets` | `@ohos/polka`（HTTP/1.1 路由与请求解析），GET 列目录/下载、HEAD、PUT 上传、OPTIONS/CORS |
| `KRFtpServerModule` | `ohos/ftpserver/FtpServerNativeModule.kt` | `FtpServerModuleAdapter.ets` | `@ohos/ftp-srv`（匿名登录、被动模式，标准 FTP 上传/下载/目录操作） |
| `KRFtpClientModule` | `ohos/ftpclient/FtpClientNativeModule.kt` | `FtpClientModuleAdapter.ets` | `@ohos/basic-ftp`（FTP/FTPS 客户端：连接登录、列目录、上传下载、删除/建目录/重命名） |
| `KRLanDiscoveryModule` | `ohos/lan/LanDiscoveryNativeModule.kt` | `LanDiscoveryModuleAdapter.ets` | `@kit.NetworkKit` MulticastSocket（224.0.0.167:53417、`fileharbor-lan-1` 组播心跳，与主应用发现协议一致） |
| `KRScanModule` | `ohos/scan/ScanNativeModule.kt` | `ScanModuleAdapter.ets` | `@kit.ScanKit`（`scanBarcode.startScanForResult` 默认 UI 扫码，系统预授相机权限；`generateBarcode.createBarcode` 生成二维码经 `@kit.ImageKit` 存 PNG） |
| `KRMediaModule` | `ohos/media/MediaNativeModule.kt` | `MediaModuleAdapter.ets` | `@kit.ImageKit`（ImageSource 宽高/格式、PixelMap 缩放 + ImagePacker 缩略图）+ `@kit.MediaKit`（AVPlayer 播放控制、AVRecorder 录音，需 `ohos.permission.MICROPHONE`） |
| `KRApkAnalyzerModule` | `ohos/apkanalyzer/ApkAnalyzerNativeModule.kt` | `ApkAnalyzerModuleAdapter.ets` | Rust `fh_apk_rs`（C ABI + NAPI）：`apkscope`（Apache-2.0）提供 DEX 类/字段/方法、Dalvik dexdump 反汇编、APK 概览、AXML 清单解码；`dexlib-oxide`（Apache-2.0）`assemble_smali` 提供 smali 文本→DEX 回编译 |
| `KRDatabaseModule` | `ohos/database/DatabaseNativeModule.kt` | `DatabaseModuleAdapter.ets` | `@ohos.data.relationalStore`（open/execute/query/executeBatch/close + importFile/exportFile/listTables，支撑文件管理器 SQLite 编辑对话框） |
| `KRWebDavModule` | `ohos/webdav/WebDavClientNativeModule.kt` | `WebDavClientModuleAdapter.ets` | `@ya520/webdav`（WebDAV 客户端：Basic/Digest/Bearer 认证，PROPFIND/MKCOL/GET/PUT/DELETE/COPY/MOVE） |
| `KRCryptoModule` | `ohos/crypto/CryptoNativeModule.kt` | `CryptoModuleAdapter.ets` | `@kit.CryptoArchitectureKit`（安全随机数/SHA-256/AES-256-GCM） |

另有 `compat/java/security/MessageDigest.kt`（委托已复用的纯 KMP `crypto-core`），让 `PinAuthenticator` 等 `MessageDigest.getInstance("SHA-256")` 调用零改动编译并真跑；主应用凭据加密 `CredentialCipher` 的 ChaCha20-Poly1305 本身来自 `crypto-core`，已随 `coreDirs` 直接复用。

| 主应用库 | 鸿蒙对应能力 | 选型 |
|---|---|---|
| `kotlinx.coroutines` | Kuikly 传递依赖 `1.8.0-KBA-001` | 直接用 |
| `kotlinx.serialization` | KBA 版 `1.7.1-KBA-003` | 已在 `build.gradle.kts` 启用 |
| `java.io` / `java.nio` | `@ohos.file.fs`（经 `KRFileManagerModule.syncFileOp`） | compat 真实现（流/ByteBuffer/Files/Path） |
| `java.security.MessageDigest` | `crypto-core` 纯 KMP `sha256` | compat 真实现 |
| `zxing` | 无 | 纯 Kotlin 真 QR 编码 compat |
| `material-icons` / `OinkIcons` | Kuikly `Canvas` + `drawPath` | 开源 SVG path 真矢量渲染（`SvgPathOps` 共享解析 + `VectorIcon` Compose 版 + `dslVectorIcon` DSL 版 + `VectorGlyphs` 图标表），非空壳 |
| `Ktor client/server` + LAN | `@ohos.net.http` / `@ohos/polka` / `@ohos/ftp-srv` / `@ohos/basic-ftp` / `@ya520/webdav` / `@kit.NetworkKit` | **鸿蒙不用 Ktor**，client 走 `KRHttpModule`；HTTP 文件服务端 `KRHttpServerModule`（`@ohos/polka`），FTP 服务端 `KRFtpServerModule`（`@ohos/ftp-srv`），FTP 客户端 `KRFtpClientModule`（`@ohos/basic-ftp`），WebDAV 客户端 `KRWebDavModule`（`@ya520/webdav`），局域网发现 `KRLanDiscoveryModule`（MulticastSocket 组播心跳），均为现成 ohpm/系统库；WebDAV 服务端暂无现成库。`@dove/webdav` 因要求 compatibleSdkVersion≥13/16 与本工程 12 冲突，未采用 |
| `LanDiscovery` / LocalSend | `@kit.NetworkKit` MulticastSocket | 224.0.0.167:53417、`fileharbor-lan-1` 组播心跳 2s、30s 超时，与主应用 `LocalSendDiscovery` 协议一致，经 `KRLanDiscoveryModule` |
| `zxing` 扫码 / `QrScannerScreen` | `@kit.ScanKit` | `scanBarcode.startScanForResult` 默认 UI 扫码（系统预授相机权限）+ `generateBarcode` 生成二维码 PNG，经 `KRScanModule` |
| 图片预览 / 音频播放录音 | `@kit.ImageKit` + `@kit.MediaKit` | ImageSource 宽高/格式、PixelMap 缩略图；AVPlayer 播放、AVRecorder 录音（mic 权限），经 `KRMediaModule` |
| `DbManagerScreen` / SQLite 查看编辑 | `@ohos.data.relationalStore` | `KRDatabaseModule` 的 importFile/exportFile/listTables/query/execute 支撑文件管理器 SQLite 编辑对话框（外部 .db 复制进沙箱 database 目录再打开） |
| `zip4j` / `commons-compress` | `@ohos.zlib` + `@ohos/commons-compress` | zip 容器走系统 `@ohos.zlib`，gzip/deflate/zstd/lz4/snappy/bzip2/xz/brotli/z 单文件流与 tar 打包解包走 `@ohos/commons-compress`，统一经 `KRArchiveModule`；主应用 105 处具体类调用需逐类 compat，7z 流式格式后续按需补 |
| `Room` / `sqlite.bundled` | `@ohos.data.relationalStore` | 原生 SQL 走 `KRDatabaseModule`；Room KSP 生成代码在 ohosArm64 不可用，DAO 需换后端 |
| `jadx` / `dex2jar` / `apk-parser` / `dexlib2` / `baksmali` / `smali` | Rust `fh_apk_rs`（`apkscope` + `dexlib-oxide` + `asc-smali`） | `cpp/fh_apk_rs` 在 WSL 交叉编译为 `libfh_apk_rs.a`，经 C ABI + NAPI 接入 `KRApkAnalyzerModule`：DEX 类/字段/方法浏览、Dalvik dexdump 反汇编、APK 概览、AXML 清单解码（apkscope），smali 文本→DEX 汇编回编译（dexlib-oxide `assemble_smali`，文件管理器「smali」入口），以及 DEX→baksmali 风格 smali 文本反汇编（asc-smali `disassemble_class`，APK/DEX 分析对话框默认模式，可切回 dexdump）、resources.arsc 资源表浏览（apkscope `Arsc` + `write_aapt2`，APK 分析对话框「资源表」按钮或 `.arsc` 文件入口，最多 4000 条）。Java 源码反编译暂缺。方舟字节码 `.abc` 用 `erek-abc` 0.1.0（Apache-2.0，纯 Safe Rust，`decode_lazy` 零拷贝偏移 + `ark_disasm` 兼容 pandasm `.pa`）。三端共用该核心：鸿蒙走 `fh_apk_rs` NAPI（`fhAbcInfo`/`fhAbcDisasm`/`fhAbcMethods`/`fhAbcPatch`/`fhAbcExport`，HAP 内 `ets/modules.abc` 直接解析），Android/Desktop 走 `native/abc` JNI（libfileharbor_abc.so，`RustAbc` 桥）。反汇编按「类清单 + 关键词过滤方法块」按需查看（空过滤返回方法签名清单，命中方法块限 120 个/1.2MB；完整 `.pa` 用 `abcExport` 直接写文件不经 JSON），避免把 19MB 全量文本塞进 JSON。字节级 equal 修改走「方法偏移联动定位 + 十六进制定点补丁」：`abcMethods` 返回 `codeOff`/`codeLen`/`insns`，点选跳转 Hex 起始偏移；`abcPatch`（鸿蒙）/ `SoViewerViewModel.savePatches` + `recalcAdler32`（主应用）只改目标字节并重算 `.abc` 头 Adler-32（`data[8..12]`，覆盖 `data[12..]`），其余字节逐位不变，长度不变；pandasm `abcAssemble` 因 writer 语义重排不等价，仅保留实验入口，不作为 equal 修改路径。WSL 工具链：清华 TUNA 源装 Rust 1.101 + `aarch64-unknown-linux-ohos` target、rsproxy.cn crates 源、OHOS NDK clang.exe 作链接器（见 `cpp/fh_apk_rs/build-ohos.sh`）；只编 release（`opt-level="z"` + `lto="fat"` + `codegen-units=1` + `panic="abort"`），并对 `.a` 成员 `llvm-strip --strip-unneeded` 重打包，产物 13.83MB→8.16MB |
| `vico` | Kuikly Canvas | 换选型自绘 |

标准版 `kotlinx.*` 只有 `linux_arm64` 等变体、无 `ohos_arm64`，必须用 `KBA` 后缀版本或 Kuikly 传递依赖。

> 说明：以上为**原生能力桥接层**（真实可用且已编入签名 HAP），不等同于主应用 465 个迁移文件全量编译 0 错误；后者仍需把 zip4j/Room/Ktor 等的具体类调用逐类接到桥接或换选型。

---

## 8. 验收标准（三层齐备才算达标）

参照 Kuikly 官方《鸿蒙工程接入》与 KuiklyToolkit `COMPATIBILITY.md`「Targets versus evidence」模型：

| 层级 | 内容 | 达标线 | 当前状态 |
|---|---|---|---|
| 1. 配置 Configured | 版本一致、@Page 注册、executeMode、签名 | 页面在 `KuiklyCoreEntry.kt` 注册、so 含页面名、`verify: Verify success` | ✅ |
| 2. 编译 Compilation | so 编译、核心单测、全量源码 | 稳定构建 0 错误；全量迁移 0 错误 | ⚠️ 稳定构建 ✅，全量迁移未达标（纯 JVM 库） |
| 3. UI 运行时证据 Runtime | 真机/模拟器加载、交互、无异常弹窗 | 页面加载成功回调 + 截图 + 操作记录 + hilog 无 `Kuikly exception` | 部分通过，实测范围见下方记录 |

**禁止用空 stub 把错误数刷到 0 冒充完成；禁止越过运行时证据层宣布「全部搞定」。**

真机验收步骤：
1. DevEco 打开 `ohos/ohosApp`，`Build → Clean Project`；
2. 使用相同的开发签名覆盖安装并保留数据。签名不同先检查签名配置，避免卸载造成数据丢失；
3. Run，hilog 过滤 `FileHarbor`，确认 `Kuikly load pageName: fileharbor_filemanager`；
4. 逐页点开文件管理器 / 文本编辑 / 下载 / 签名，核对布局、交互、无「未捕获异常」弹窗；
5. 记录版本、工具链、设备/系统、步骤、截图，回传异常堆栈。

## 文件管理共享代码和真机回归记录（2026-12-28）

- `shared/.../ui/screen/filelist/layout` 提供双窗格、文件行和操作网格。鸿蒙 Gradle 任务 `adaptFileLayout` 只转换渲染相关 import，保留 Compose Runtime，同时从 okui 读取 OinkColors。不要直接编辑生成目录。
- `filelist/interaction` 和 `core/util/ordering` 共享返回、路径、范围选择、重命名和排序规则。桌面端与鸿蒙端的 IO 和状态持有者仍然独立。
- Kuikly Compose 需要同版本 Kotlin Compose 编译插件。链接日志出现 `No function found for symbol` 时要检查插件与制品版本，即使 Gradle 显示成功。自定义模块同时需要 Kotlin 页面的 `createExternalModules()` 与 ArkTS 的 `KuiklyViewDelegate` 注册。
- 本次使用 SDK API 26、Kuikly 2.34.0、HAD-W32（系统报告 OpenHarmony-7.0.0.130）。调试包通过 SDK 验签。冷启动记录到 `fileharbor_filemanager` 与 `Kuikly onFirstFramePaint`。
- 沙箱测试中，左右窗格分别进入两个临时目录，批量复制 2 个文本文件与 1 个嵌套目录。同名时选择保留两者，核对原件、副本和子文件内容。随后按模板重命名并移动，核对源目录为空和目标内容，确认删除 7 个测试项。另验证无扩展名目录重命名不会多出尾点。
- 文本编辑器完成打开、编辑、保存及文件回读。下载中心和签名管理验证进入与显示。浅色模式冷启动后保留，验证后恢复跟随系统。
- 同名冲突提供跳过、保留两者和取消，停止操作在当前项结束后生效。尚未覆盖外部文档提供方、跨卷移动、网络下载、实际签名业务或所有窗口尺寸。桌面端 48 项针对性测试包含 320 dp 放大字体的菜单滚动测试。
