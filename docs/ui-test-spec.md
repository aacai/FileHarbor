# Compose Multiplatform UI 测试规范

## 概述

本项目使用 JetBrains Compose Multiplatform 内置的 `compose.ui:ui-test`（v1.11.1），API 与 Jetpack Compose 测试兼容。核心入口为 `runComposeUiTest`（Experimental），支持 JVM 桌面目标。

依赖已在 `commonTest` 中声明（`libs.compose.ui.test`），**无需额外配置**。新增 `commonTest` 下的 UI 测试即可在桌面端运行。

## 目录结构

```
shared/src/
  commonTest/                        ← 共享逻辑 + 共享 UI 测试（桌面可运行）
    kotlin/zhiqiu/app/fileobservers/
      ui/screen/
        nativeeditor/                 ← 已有 Compose UI 测试 (jvmTest)
        smalinativeeditor/            ← 已有 Unit 测试
        filelist/                     ← 已有 Unit 测试
  jvmTest/                           ← 桌面专属测试（含 Skiko 运行时）
    kotlin/zhiqiu/app/fileobservers/
      ui/screen/
        nativeeditor/                 ← NativeCodeEditorTest (runComposeUiTest)
        filelist/uitest/              ← FileOperationManagerDropTest (纯单元测试)
  uiTest/                            ← 预留 Android 插桩 UI 测试源集（当前为空）
```

**推荐**：新 UI 测试写在 `commonTest` 中，以便跨平台复用（当前可运行在 JVM 桌面端）。

## 编写 UI 测试

```kotlin
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class MyComponentTest {

    @Test
    fun myTest() = runComposeUiTest {
        setContent {
            // 只写被测组件的 UI，不依赖完整导航栈
            YourComponent(
                modifier = Modifier.testTag("target")
            )
        }

        onNodeWithTag("target").assertExists()
        onNodeWithTag("target").performClick()
        // ...
    }
}
```

## 核心 API

| API | 用途 |
|-----|------|
| `runComposeUiTest { ... }` | 启动测试环境，`setContent` 设 UI |
| `setContent { ... }` | 设置 Composable 内容 |
| `onNodeWithTag(tag)` | 按 `Modifier.testTag` 找节点 |
| `onNodeWithText(text)` | 按文本内容找节点 |
| `performClick()` | 执行点击 |
| `performTextInput(input)` | 输入文本（BasicTextField） |
| `performKeyInput { pressKey(Key.Enter) }` | 模拟按键 |
| `performTouchInput { longClick() }` | 模拟触摸 |
| `assertExists()` / `assertDoesNotExist()` | 存在性断言 |
| `assertTextEquals(text)` | 文本内容断言 |
| `assertIsFocused()` / `assertIsNotFocused()` | 焦点断言 |
| `assertCountEquals(n)` | 节点数量断言 |

所有 API 均需 `@OptIn(ExperimentalTestApi::class)`。

## 项目中已存在的 TestTag

| Tag | 所在组件 | 位置 |
|-----|----------|------|
| `"editor-content"` | `NativeCodeEditor` 内容区 | `NativeCodeEditor.kt:703` |
| `"editor-basictextfield"` | 底层 BasicTextField | `NativeCodeEditor.kt:1846` |
| `"editor-cursor"` | 自定义光标 | `NativeCodeEditor.kt:2057` |
| `"editor-drag-handle"` | 选取手柄 | `NativeCodeEditor.kt:2196` |
| `"editor-linenum-\$index"` | 行号区域（动态索引） | `NativeCodeEditor.kt:633` |

新组件需添加 `testTag` 以便 UI 测试定位。推荐使用常量而非硬编码字符串：

```kotlin
object TestTags {
    const val MY_BUTTON = "my-button"
    const val MY_TEXT = "my-text-field"
}
```

## 测试模式

### 模式 A：纯 Compose UI 测试

交互 + 渲染验证，适用导航栏、对话框、表单等有 UI 的组件。

```kotlin
@OptIn(ExperimentalTestApi::class)
@Test
fun dialog_saveButton_emitsOnClick() = runComposeUiTest {
    var clicked = false
    setContent {
        UnsavedChangesDialog(
            modifiedItems = listOf("classes.dex"),
            onSaveAndExit = { clicked = true },
            onDiscardAndExit = { },
            onDismiss = { },
        )
    }

    onNodeWithText("保存并退出").performClick()
    assertTrue(clicked)
}
```

### 模式 B：ViewModel + runTest（同步逻辑）

适用于不依赖 `setContent` 的纯逻辑层（ViewModel 状态、快捷键映射等）。

```kotlin
@Test
fun viewModel_markDexModified_setsHasModifications() = runTest {
    val vm = DexViewerViewModel()
    vm.markDexModified("/data/app/classes.dex")
    assertTrue(vm.hasModifications())
}
```

### 模式 C：ViewModel + Compose UI 联合测试

使用 `runComposeUiTest` 内置 `MainTestDispatcher`（无需额外处理协程调度）。

```kotlin
@OptIn(ExperimentalTestApi::class)
@Test
fun editor_typingContent_showsInState() = runComposeUiTest {
    val vm = remember { NativeEditorViewModel() }
    setContent {
        NativeEditorContent(
            state = vm.state.collectAsState().value,
            onEvent = vm::onEvent
        )
    }
    // 交互后验证 ViewModel 状态
}
```

## 运行测试

| 目标 | 命令 |
|------|------|
| 全部测试 | `./gradlew :shared:allTests` |
| JVM 测试（含 UI） | `./gradlew :shared:jvmTest` |
| commonTest（共享测试） | `./gradlew :shared:allMetadataTests` |
| 单个测试 | `./gradlew :shared:jvmTest --tests "*MyTest.myCase*"` |

JVM 测试运行时需 Skiko 原生库（macOS arm64/x64、Linux、Windows），`build.gradle.kts` 已自动按平台添加，无需手动处理。

## 测试分类（现有）

### commonTest（24 个文件）— 共享单元测试

| 包 | 说明 |
|----|------|
| `core/util/` | `FileSearchEngineIntegrationTest`, `SubstringMatcherTest`, `TranslateProvidersTest`, `XmlResourceAnnotatorTest` |
| `core/lan/discovery/` | `LanDiscoveryTest`（45KB，网络发现测试） |
| `ui/screen/lan/` | `TransferProgressLogicTest`（传输进度逻辑） |
| `ui/screen/nativeeditor/` | 编辑器核心模型测试：BracketGuides, CaretGeometry, CodeFolding, CutSelection, EditorInputRegression, EditorLanguage, EditorTheme, GapBuffer, HighlightCache, LineBuffer, NativeEditorViewModel, Performance, SelectionDrag, SelectionRange, SyntaxHighlighter, UndoManager, WordBoundary（共 17 个） |
| `ui/screen/smalinativeeditor/` | `DexSmaliEditorSaveChainTest`（保存链回归测试） |

### jvmTest（7 个文件）— 桌面专属测试

| 文件 | 类型 | 说明 |
|------|------|------|
| `NativeCodeEditorTest` | **Compose UI 测试** | 编辑器交互回归（键盘/点击/焦点） |
| `NativeEditorStressTest` | 纯单元测试 | 编辑器健壮性压力测试 |
| `FileOperationManagerDropTest` | 纯单元测试 | 拖拽决策逻辑 |
| `ArchiveSplitTest` | 纯单元测试 | 归档拆分 |
| `ApkDecompileExporterTest` | 纯单元测试 | APK 反编译导出 |
| `BinaryXmlEncoderTest` | 纯单元测试 | Binary XML 编码 |
| `TranslateProvidersLiveTest` | 纯单元测试 | 翻译提供方实时测试 |

### 状态：全部通过 ✓

```
./gradlew :shared:allTests   →  silent success  ✓
./gradlew :shared:jvmTest    →  silent success  ✓
```

## UI 测试最佳实践

1. **隔离组件，不依赖完整导航栈** — `setContent` 内只写被测组件，用假数据注入
2. **用 `testTag` 定位，避免依赖文本内容** — 文本可能因 i18n 变更，`testTag` 稳定
3. **异步操作用 `waitUntil`** — 等待 Compose 重绘完成再断言
4. **View Model 的异步状态检查** — 使用 `kotlinx.coroutines.test.runTest` + `Turbine` 验证 Flow
5. **测试完清理单例** — `DexEditSession.onDexModified = null` (见 `DexSmaliEditorSaveChainTest`)
6. **禁用动画** — 动画在测试中可能干扰断言，用 `isAnimationInProgress = false`

## 关于 uiTest 源集

`shared/src/uiTest/` 目录已创建但未在 `build.gradle.kts` 中激活。该目录预留用于未来 Android 插桩测试（`androidDeviceTest`），需要：

1. 在 shared/build.gradle.kts 的 `android {}` 块中配置 `withDeviceTestBuilder`
2. 在 androidApp/build.gradle.kts 中添加 `ui-test-junit4-android` 依赖
3. 在 uiTest 下放置 `AndroidManifest.xml`

当前阶段优先在 `commonTest` 和 `jvmTest` 中写 UI 测试。
