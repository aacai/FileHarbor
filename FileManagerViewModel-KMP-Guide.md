# FileManagerViewModel 在 KMP 项目中的使用指南

本文档说明 `FileManagerViewModel` 在当前 Kotlin Multiplatform（KMP）项目中的工作原理、跨平台支持方式以及正确使用方法。

---

## 1. 项目结构概览

本项目是 KMP 项目，`shared` 模块包含两个编译目标：

| Target | 说明 | 入口 |
|--------|------|------|
| `androidLibrary` | Android 应用 | `androidApp/.../MainActivity.kt` |
| `jvm` | Desktop 桌面应用 | `desktopApp/.../main.kt` |

`shared` 模块的 source set 层级：

```
commonMain                ← 跨平台共享代码（ViewModel 放这里）
  └── jvmShared           ← JVM 共享代码（android + jvm 共用）
        ├── androidMain   ← Android 专属实现（expect/actual）
        └── jvmMain       ← Desktop 专属实现（expect/actual）
```

由于 `android` 和 `jvm` 本质上都是 JVM target，`commonMain` 中可以直接使用 `java.io.File`、`java.security.MessageDigest` 等 JVM API，无需 `expect/actual` 包装。

---

## 2. ViewModel 的位置与依赖

### 2.1 文件位置

```
shared/src/commonMain/kotlin/zhiqiu/app/fileobservers/ui/screen/filelist/
  ├── FileManagerViewModel.kt   ← ViewModel
  ├── FileListScreen.kt         ← 屏幕（与 ViewModel 同级）
  └── PanelStateManager.kt
```

ViewModel 与 Screen 同级放置，符合项目规范。

### 2.2 依赖配置

`shared/build.gradle.kts` 的 `commonMain` 已包含生命周期依赖：

```kotlin
commonMain.dependencies {
    implementation(libs.androidx.lifecycle.viewmodelCompose)  // 提供 ViewModel / viewModelScope
    implementation(libs.androidx.lifecycle.runtimeCompose)
    // ...
}
```

因此 `FileManagerViewModel` 可以直接继承 `androidx.lifecycle.ViewModel` 并使用 `viewModelScope`。

---

## 3. ViewModel 的核心结构

```kotlin
class FileManagerViewModel : ViewModel() {
    // 状态：使用 StateFlow 暴露给 UI
    private val _panels = MutableStateFlow(List(2) { PanelState() })
    val panels: StateFlow<List<PanelState>> = _panels.asStateFlow()

    // 事件：使用 SharedFlow 暴露一次性事件
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // 协程：通过 viewModelScope.launch 启动
    fun navigateUp(panelIndex: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            // ...
        }
    }
}
```

### 3.1 关键状态类

- `PanelState`：单个面板的状态（路径、文件列表、选中文件、压缩包预览等）
- `ArchivePreviewState`：压缩包预览状态（包含临时解压目录、已修改条目等）
- `ExtractedEntry`：已解压条目（entryPath、tempPath、原始 hash、原始大小）

### 3.2 状态更新方式

通过 `updatePanel` 统一更新面板状态：

```kotlin
private fun updatePanel(index: Int, transform: (PanelState) -> PanelState) {
    _panels.update { list ->
        if (index !in list.indices) return@update list
        list.toMutableList().apply { this[index] = transform(this[index]) }
    }
}
```

---

## 4. 跨平台使用方式

### 4.1 在 Compose UI 中创建 ViewModel

在 `FileListScreen.kt` 中通过 `remember` 创建：

```kotlin
@Composable
fun FileListScreenContent(
    // ...其他参数
    viewModel: FileManagerViewModel = remember { FileManagerViewModel() }
) {
    val panels by viewModel.panels.collectAsState()
    val activePanel by viewModel.activePanel.collectAsState()
    // ...
}
```

> **注意**：这里使用 `remember { FileManagerViewModel() }` 而不是 `viewModel()`。
> 原因：当前使用 Voyager 导航，每个 Screen 实例独立管理 ViewModel 生命周期。
> `viewModel()` 需要绑定到 ViewModelStoreOwner，而 Voyager 的 Screen 不是 ViewModelStoreOwner。
> 使用 `remember` 可确保 ViewModel 与 Screen 生命周期一致。

### 4.2 两端入口调用方式

两端都通过 `App()` Composable 进入，最终走到 `FileListScreen`：

**Android 端**（`MainActivity.kt`）：
```kotlin
setContent {
    App()  // → Navigator → FileListScreen → FileManagerViewModel
}
```

**Desktop 端**（`main.kt`）：
```kotlin
Window(...) {
    App()  // → Navigator → FileListScreen → FileManagerViewModel
}
```

两端代码完全一致，无需平台分支。

---

## 5. 平台特定功能处理

部分功能（如安装 APK、提取 APK 图标）在 Android 和 Desktop 上实现不同，通过 `expect/actual` 机制解决。

### 5.1 声明（commonMain）

`shared/src/commonMain/.../Platform.kt`：

```kotlin
expect fun getPlatform(): Platform
expect fun installApk(filePath: String): Boolean
expect fun getDefaultStoragePath(): String
// ...
```

### 5.2 实现

- Android：`shared/src/androidMain/.../Platform.android.kt`
- Desktop：`shared/src/jvmMain/.../Platform.jvm.kt`

### 5.3 ViewModel 中调用

ViewModel 中直接调用 `expect` 函数即可，编译器会自动选择对应平台的 `actual` 实现：

```kotlin
// FileManagerViewModel.kt
import zhiqiu.app.fileobservers.installApk

fun someAction() {
    val success = installApk(filePath)  // 自动分发到对应平台实现
}
```

Desktop 端的 `installApk` 通常返回 `false` 或提供空实现。

---

## 6. 文件系统 API 使用

由于 `android` 和 `jvm` 都是 JVM target，`commonMain` 中可直接使用 `java.io.File`：

```kotlin
import java.io.File

fun loadFiles(panelIndex: Int, path: String) {
    val dir = File(path)
    val files = dir.listFiles() ?: emptyArray()
    // ...
}
```

无需像 iOS target 那样抽象成 `expect/actual`。如果未来要加入 iOS target，需要把文件操作抽象成 `expect/actual` 或使用 `okio` 等跨平台库。

---

## 7. 协程与线程

ViewModel 使用 `viewModelScope` 启动协程，`viewModelScope` 在 ViewModel 销毁时自动取消。

```kotlin
fun loadFiles(panelIndex: Int, path: String, silent: Boolean = false) {
    viewModelScope.launch(Dispatchers.IO) {
        // IO 密集型操作（文件读取、压缩包解压）使用 Dispatchers.IO
        val files = /* ... */
        withContext(Dispatchers.Main) {
            // UI 更新切回主线程
            updatePanel(panelIndex) { it.copy(...) }
        }
    }
}
```

**注意**：`StateFlow.update` 是线程安全的，但 `MutableStateFlow.value =` 的赋值也建议在 Main 线程完成，确保 UI 一致性。

---

## 8. 状态持久化与恢复

由于使用 `remember { FileManagerViewModel() }`，当 Screen 被销毁重建时（如从编辑器返回），ViewModel 会重新创建，内存状态丢失。

### 8.1 面板路径持久化

通过 `PanelStateManager` 将面板路径写入临时文件：

```kotlin
// FileListScreen.kt
LaunchedEffect(panels.map { it.path }) {
    val state = panels.mapIndexed { index, panel -> /* ... */ }.joinToString("\t")
    PanelStateManager.saveState(state)
}

LaunchedEffect(Unit) {
    val savedState = PanelStateManager.loadState()
    if (savedState.isNotBlank()) {
        // 从文件恢复面板状态
    }
}
```

### 8.2 压缩包编辑状态持久化

压缩包内文件编辑后的修改状态通过 sidecar 文件持久化到临时目录：

```
<tempDir>/.fileobservers_entries
```

格式：每行一条 `entryPath|tempPath|originalHash|originalSize`。

ViewModel 重建时通过 `loadExtractedEntriesMetadata(tempDir)` 恢复 `extractedEntries`，确保用户的修改不会因屏幕重建而丢失。

---

## 9. 使用示例

### 9.1 基本调用

```kotlin
@Composable
fun MyScreen(viewModel: FileManagerViewModel = remember { FileManagerViewModel() }) {
    val panels by viewModel.panels.collectAsState()
    val activePanel by viewModel.activePanel.collectAsState()

    // 读取状态
    val currentPanel = panels[activePanel]

    // 调用方法
    Button(onClick = { viewModel.navigateUp(activePanel) }) {
        Text("返回上级")
    }

    // 监听一次性事件
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            // 显示 Snackbar
            viewModel.clearSnackbar()
        }
    }
}
```

### 9.2 压缩包操作流程

```kotlin
// 1. 预览压缩包
viewModel.previewArchive(panelIndex, archivePath)

// 2. 打开压缩包内文件（自动解压到临时目录）
viewModel.openArchiveFile(panelIndex, file) { resolvedFile ->
    // resolvedFile.path 是临时文件路径，可传给编辑器
    onOpenTextFile(resolvedFile.path)
}

// 3. 用户编辑并保存（编辑器写入临时文件）

// 4. 返回上级目录，触发修改检测
viewModel.navigateUp(panelIndex)
// 若有修改，会通过 archiveExitRequest 请求确认

// 5. 确认保存（回写压缩包）
viewModel.confirmArchiveExitSave(createBackup = false)
```

---

## 10. 常见问题

### Q1: 为什么不用 `viewModel()` 函数？

Voyager 的 `Screen` 不是 `ViewModelStoreOwner`，直接使用 `viewModel()` 会报错。使用 `remember { FileManagerViewModel() }` 可让 ViewModel 与 Screen 生命周期绑定，Screen 销毁时 ViewModel 也被回收。

### Q2: ViewModel 重建后状态丢失怎么办？

通过 `PanelStateManager` 持久化面板路径，通过 sidecar 文件持久化压缩包编辑状态。详见第 8 节。

### Q3: 能否在 commonMain 中直接用 `java.io.File`？

可以。因为本项目只有 `android` 和 `jvm` 两个 JVM target，`commonMain` 代码会被编译为 JVM 字节码。若未来加入 iOS target，需要将文件操作抽象为 `expect/actual`。

### Q4: 如何添加新的平台特定功能？

1. 在 `Platform.kt` 中声明 `expect fun` 或 `expect class`
2. 在 `androidMain` 和 `jvmMain` 中分别实现 `actual`
3. 在 ViewModel 中直接调用 `expect` 函数

### Q5: 如何确保协程不会内存泄漏？

- 使用 `viewModelScope` 启动协程（自动随 ViewModel 销毁取消）
- 长时间运行的任务（如压缩包保存）使用 `Job` 持有引用，支持手动取消
- IO 操作使用 `Dispatchers.IO`，UI 操作切回 `Dispatchers.Main`
