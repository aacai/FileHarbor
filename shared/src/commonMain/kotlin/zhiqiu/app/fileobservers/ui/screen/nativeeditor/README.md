# 原生代码编辑器模块（nativeeditor）

Kotlin Multiplatform（KMP）实现的轻量原生代码编辑器 Composable，支持桌面（JVM）与 Android，
既可作为独立编辑器屏幕，也可作为可嵌入的编辑组件复用。

## 特性

- **语法高亮**：基于正则的多语言高亮（Kotlin、Java、Smali、INI、Log 等，见 `EditorLanguage`），
  通过 `HighlightCache` 做增量更新，几千行文件下仍保持流畅。
- **文本模型**：`GapBuffer` / `LineBuffer` 提供高效的随机读写与按行管理。
- **选区与拖拽**：Android 风格选区手柄、拖拽选取、点击行号栏选中整行。
- **撤销 / 重做**：基于 `EditOp` 的 `UndoManager`。
- **主题**：浅色 / 深色 `EditorTheme`，token 配色可定制。
- **性能面板**：加载耗时指标（行数 / IO / 解析 / 高亮 / 总耗时，`PerformancePanel`）。
- **健壮性**：崩溃边界（`RootCrashBoundary` / `EditorErrorPage`）。

## 模块位置

```
shared/src/commonMain/kotlin/zhiqiu/app/fileobservers/ui/screen/nativeeditor/
├── NativeEditorScreen.kt        # 编辑器屏幕（Voyager Screen）
├── NativeCodeEditor.kt          # 核心编辑器 Composable
├── NativeEditorState.kt         # 编辑器状态（data class）
├── NativeEditorViewModel.kt     # 编辑器逻辑
├── EditorTheme.kt               # 主题与 token 配色
├── EditorLanguage.kt            # 支持的语言枚举
├── SyntaxHighlighter.kt         # 语法高亮扩展接口
├── GapBuffer.kt / LineBuffer.kt # 文本模型
├── Highlight*.kt / Token.kt     # 高亮与令牌
└── components/                  # 顶部栏、预览、性能面板、崩溃页等
```

## 构建与运行

本模块随 `shared` 一起编译，详见仓库根 `CONTRIBUTING.md`：

- 桌面预览：`./gradlew :desktopApp:run`
- Android：通过 `:androidApp` 构建安装
- 仅编译共享模块：`./gradlew :shared:compileKotlin`

## 主要公开 API

| 类型 | 说明 |
|------|------|
| `NativeEditorScreen` / `NativeEditorScreenContent` | 编辑器屏幕入口 |
| `NativeCodeEditor` | 核心编辑器 Composable |
| `NativeEditorState` / `NativeEditorViewModel` | 编辑器状态与逻辑 |
| `EditorTheme` / `EditorLanguage` | 主题与语言配置 |
| `SyntaxHighlighter` | 语法高亮扩展接口（自定义语言可实现） |
