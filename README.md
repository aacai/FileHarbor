### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and options:

- Android app: `./gradlew :androidApp:assembleDebug`
- Desktop app:
  - Hot reload: `./gradlew :desktopApp:hotRun --auto`
  - Standard run: `./gradlew :desktopApp:run`

### 各平台打包方法（Building / Packaging）

本工程是 Kotlin Multiplatform 项目，实际只配置了 **Android** 与 **Desktop (JVM)** 两个目标
（`shared` 模块的 `build.gradle.kts` 中只有 `jvm()` 与 `android()`，README 里提到的 iOS 并未启用）。

环境要求：
- **JDK 17+**（AGP 9.1.1 / Kotlin 2.4.0 需要 JDK 17）
- Gradle 使用仓库根目录自带的 `./gradlew`（无需单独安装 Gradle）

> 注意：`androidApp` 模块在 `preBuild` 时会自动执行 `copyEditorAssets` 任务，
> 把 `shared/src/commonMain/resources/editor` 复制到 `androidApp/src/main/assets/editor`，
> 打包前请确保该资源目录存在（构建失败时可手动检查）。

#### 1. Android

| 目标产物 | 命令 | 输出位置 |
| --- | --- | --- |
| Debug APK | `./gradlew :androidApp:assembleDebug` | `androidApp/build/outputs/apk/debug/androidApp-debug.apk` |
| Release APK（未签名） | `./gradlew :androidApp:assembleRelease` | `androidApp/build/outputs/apk/release/` |
| Release AAB（上架 Google Play） | `./gradlew :androidApp:bundleRelease` | `androidApp/build/outputs/bundle/release/` |

说明：
- 当前 `androidApp/build.gradle.kts` 的 `release` 仅设置了 `isMinifyEnabled = false`，**没有配置签名**。
  因此 `assembleRelease` 产出的是**未签名 APK**，安装前需自行用 `apksigner`/`jarsigner` 签名，
  或在 `build.gradle.kts` 的 `buildTypes.release` 里增加 `signingConfigs` 后才能直接产出可安装包。
- `compileSdk = 37`、`minSdk = 24`，请使用较新的 Android SDK 与构建工具。

#### 2. Desktop（Compose for Desktop，JVM）

`desktopApp/build.gradle.kts` 中 `nativeDistributions` 已配置
`targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)`，对应 macOS / Windows / Linux。

| 目标产物 | 命令 | 说明 |
| --- | --- | --- |
| 为当前系统打包安装包 | `./gradlew :desktopApp:packageDistributionForCurrentOS` | 自动按当前 OS 生成 dmg / msi / deb |
| macOS 安装包 (`.dmg`) | `./gradlew :desktopApp:packageDmg` | 建议在 macOS 上执行 |
| Windows 安装包 (`.msi`) | `./gradlew :desktopApp:packageMsi` | 建议在 Windows 上执行 |
| Linux 安装包 (`.deb`) | `./gradlew :desktopApp:packageDeb` | 建议在 Linux 上执行 |
| 免安装版（解压即用目录） | `./gradlew :desktopApp:createDistributable` | 输出可运行的程序目录，不含安装器 |

说明：
- 跨平台安装包通常需要**在对应操作系统上构建**（例如 dmg 在 macOS、msi 在 Windows、deb 在 Linux）。
- 打包产物位于 `desktopApp/build/compose/binaries/main/<格式>/` 下。
- 桌面端依赖 KCEF（WebView），启动已配置必要的 `--add-opens` JVM 参数（见 `desktopApp/build.gradle.kts`），
  若运行时报 `InaccessibleObjectException`，请确认这些参数未被移除。

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…

---

## 在 VSCode 中开发（替代 Android Studio）

本项目无需 Android Studio 即可完整开发、构建、调试并安装到设备。VSCode 相关的扩展安装、任务运行、
多设备安装、WiFi 扫码配对、断点调试等完整说明，见 **[`.vscode/README.md`](.vscode/README.md)**。
