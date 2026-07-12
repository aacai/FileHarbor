# 在 VSCode 中开发（替代 Android Studio）

本项目只用 Android 与 Desktop 两个目标，无需 Android Studio 也可完整开发、构建、调试与安装到设备。
VSCode 通过 **Kotlin 语言服务器** 提供智能提示，通过 **Gradle 任务** 来构建/运行（构建仍走 `./gradlew`，与 AS 一致）。

> **给 AI / 终端：实时看 Gradle 日志**用 `./gradlew <task> --console=plain`，不要 `sleep` 空等、不要再包一层 `.sh`。完整约定见 [`shared/docs/gradle-realtime-output-for-agents.md`](../shared/docs/gradle-realtime-output-for-agents.md)。

## 1. 安装扩展

首次打开工程时，VSCode 会按 `.vscode/extensions.json` 提示安装推荐扩展：

- **fwcd.kotlin** —— Kotlin 语言服务器（补全、跳转、诊断、格式化）
- **vscjava.vscode-gradle** —— Gradle 任务浏览器（侧边栏直接点 `:desktopApp:run` 等）
- **redhat.java** / **vscjava.vscode-java-debug** —— 提供 JVM 调试能力（仅用于调试，不会把工程当成 Java 工程导入）

> 若已屏蔽插件推荐，直接在扩展商店按上面 ID 搜索安装即可。

## 2. 环境要求

- **JDK 17+**（已在 `settings.json` 把 `gradle.java.home` 指向 `/opt/homebrew/opt/openjdk@17`，如路径不同请自行修改）
- 已配置好 **Android SDK**（构建 Android 时才需要），并设置 `ANDROID_HOME` / `ANDROID_SDK_ROOT`
- 首次构建建议联网（依赖走阿里云 + Google + Maven Central 镜像）

## 3. 如何运行任务（重要）

本工程的构建/安装/调试都定义为 **VSCode 任务（Task）**，放在 `.vscode/tasks.json` 中。

> 安装、安装并启动等任务是 **Task**，不是「运行和调试」面板里的配置，别去 ▶/🐞 面板找。

打开任务列表的两种方式：

1. **命令面板（推荐）**：`⌘⇧P` → 输入 `任务: 运行任务`（Tasks: Run Task）→ 列表里选对应任务。
2. **Gradle 侧边栏**：左侧大象图标 → 展开 `androidApp` / `desktopApp` → `Tasks` → 双击（和 AS 的 Gradle 面板一样）。

如果列表是空的，执行 `⌘⇧P` → `Developer: Reload Window` 重新加载窗口。

`⇧⌘B` 默认运行「Desktop: Run」，要跑 Android 相关请用上面的方式。

## 4. 日常操作

- **编写代码**：打开 `.kt` 文件即可，Kotlin 语言服务器会自动索引（首次略慢，属于正常）
- **运行 Desktop**：`⌘⇧B`（即 Desktop: Run），或侧边栏 Gradle 双击 `:desktopApp:run`
- **热重载 Desktop**：任务 `Desktop: Hot Run (auto reload)`（`./gradlew :desktopApp:hotRun --auto`）
- **构建 Android APK**：任务 `Android: Assemble Debug APK`
- **安装到设备（支持多设备，自动去重）**：任务 `Android: Install Debug to Device` 会先 `assembleDebug` 打包，再**逐台 `adb install` 到所有已连接设备**；`Android: Install & Launch Debug (all devices)` 装完还会逐台自动打开 App。运行前用 `adb devices` 确认设备/模拟器已连接且已授权。
  - **按实体手机去重**：同一台手机若被 `adb` 列了多条（无线调试反复配对会留下重复/TCP 失效连接），任务用 `android_id` 去重，**每台物理手机只装一次**，其余重复连接打印 `.. 跳过 (重复连接)`。
  - **跳过失效连接并报错**：设备若处于 `unauthorized` / `offline` / 连接已失效，会被跳过并打印 `!! 跳过 (状态=…)`，不会静默吞掉，方便你发现哪台没装上。
  - 实现上不再依赖 Gradle 的 `installDebug`（它在多设备 + 无线调试下容易因某个失效连接卡住/失败），改用 `assembleDebug` 产物 + 逐台 `adb install`，更可控。
- **⚠️ 签名冲突**：若报 `INSTALL_FAILED_UPDATE_INCOMPATIBLE: signatures do not match`，说明设备上已装有**同包名但签名不同**的旧版（如之前用 Android Studio / release 包装的）。`install -r` 不会自动卸载，需先卸载：任务 `Android: Uninstall from all devices`，或一步到位用 `Android: Reinstall & Launch (all devices)`（先卸载全部 → 装 debug → 逐台打开）。
- **仅重新打开 App（多设备）**：任务 `Android: Launch App on all devices (adb)`（不重新构建，对每台设备 `am start` 拉起 `zhiqiu.app.fileobservers/.MainActivity`）
- **打包桌面安装包**：任务 `Desktop` 或命令 `./gradlew :desktopApp:packageDistributionForCurrentOS`

### 无线调试 / WiFi 配对设备

设备可用 AS 的「Pair devices using WiFi」连好，VSCode 完全兼容——因为 WiFi 配对本质就是 `adb`，
只要 `adb devices` 能看到设备，上面的安装/启动任务照常工作（逐台循环处理）。

> 提示：反复配对/重连会让**同一台手机在 `adb devices` 里出现多条**（如 `adb-xxxx (2)._adb-tls-connect._tcp`）。任务已按 `android_id` 自动去重，无需手动处理；若想画面干净，可在手机上关闭再打开「无线调试」刷新，或 `adb disconnect <序列号>` 断开失效的那条。

仓库自带两个专门的配对脚本（脱离 AS 也能配对新设备）：

- **图形界面（推荐）**：`python3 scripts/pair_adb_gui.py`，浏览器打开 `http://127.0.0.1:8765`。支持：
  - **扫码配对（同 Android Studio）**：点「生成二维码并开始配对」，手机在「无线调试 → 配对设备用二维码」扫描，脚本自动 `adb pair` + `adb connect`。
  - 手动配对 / 连接 / 一键重连所有设备 / 查看 `adb devices`。
  - 仅用 Python 标准库；二维码图片需系统已装 `qrencode`（`brew install qrencode`）。
- **命令行版**：`bash scripts/pair-adb.sh`（交互式）；也支持 `./scripts/pair-adb.sh --connect-all` 一键重连。
- 已配对设备的连接地址记录在 `~/.config/fileobserverskm/adb-devices.txt`，重连时免输配对码。

## 5. 调试 Desktop（断点）

1. 用任务 `Desktop: Run (Debug @5005)` 启动（等价于 `./gradlew :desktopApp:run -PdebugJvm=true`，会开 5005 JDWP 端口）
2. 打开「运行和调试」面板，选择 `Attach to Desktop (5005)` 附加
3. 在 `shared` / `desktopApp` 源码中下断点即可

> 说明：Kotlin 语言服务器（FWCD）对 Compose / expect-actual 的支持已可用，但复杂重构仍建议偶尔回到 AS 校验。
> 若提示内存不足，可在 `settings.json` 调整 `kotlin.languageServer` 相关内存或关闭 `editor.formatOnSave`。

### 关于 androidx 等 Android 依赖「假红」
FWCD 语言服务器对 Android 依赖（`androidx.*`）解析不全，会误报「找不到引用」的红波浪线，但 `./gradlew` 实际能编过。
- 已在 `settings.json` 设 `"kotlin.diagnostics.enabled": false` 关闭诊断，消除这些假红；同时保留 `"kotlin.indexing.enabled": true`，**跳转到定义 / 补全 / 悬停** 仍可用。
- 代价：真实报错也不再标红，请以 Gradle 构建（`./gradlew`）为错误来源。需要红色错误提示时把该行改回 `true` 即可。
- 跳转到**你自己的代码**始终正常；跳进 **androidx 库源码** 受限于 VSCode 的 Kotlin LSP，可能仍无法解析（需看源码请回 AS）。
