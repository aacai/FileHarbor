# Design — 文本对比页双侧可编辑

- **Feature**: textdiff-editable
- **Date**: 2026-08-08
- **Status**: Design（待确认）
- **对应 Requirements**: `requirements.md`

---

## 1. 架构概览

核心变化（最小嵌入）：**保持**共享 LazyColumn 的 `TextAlignedDiffPane` 对齐布局与 `SideProjection`
占位逻辑不变，仅把每格只读 `Text` 换成**绑定 `NativeEditorViewModel` 的单行输入单元** `EditableDiffLine`。
数据层与 diff 链路完全不改：

```mermaid
graph TD
    LVM[NativeEditorViewModel(left)]
    RVM[NativeEditorViewModel(right)]
    DVM[TextDiffViewModel]
    LVM -- contentRevision --> DVM
    RVM -- contentRevision --> DVM
    DVM -- uiState(result) --> PANE
    subgraph TextAlignedDiffPane（共用缓存）
        LVM -- content/highlight --> PANE
        RVM -- content/highlight --> PANE
        PANE -- display row d --> LCELL[左: EditableDiffLine 或 gap]
        PANE -- display row d --> RCELL[右: EditableDiffLine 或 gap]
    end
```

`display row d` 与两侧真实行的映射仍由 `SideProjection(leftProj/rightProj)` 提供
（`displayToReal` / `realToDisplay`），故 gap 对齐语义零变化。

## 2. 组件设计

### 2.1 新增 `EditableDiffLine`

位置：`ui/screen/textdiff/` 同目录或内联私有组件。

```kotlin
@Composable
private fun EditableDiffLine(
    text: String,
    realLine: Int,            // 真实行号（-1 => gap，不带此组件）
    bg: Color?,
    inline: List<IntRange>?,
    fontSize: Int,
    focusable: Boolean,
    onLineChange: (realLine: Int, newText: String) -> Unit,
    onEnter: (realLine: Int, col: Int) -> Unit,
    onCursor: (realLine: Int, col: Int) -> Unit,
    onEdited: () -> Unit,      // noteEdited 当前侧
    modifier: Modifier,
)
```

要点：

- **受控输入**：用 `BasicTextField`（单行）值为 `text`，`onValueChange = { onLineChange(real, it) }`。
  通过 `onPreviewKeyEvent` 拦截 Enter → `onEnter(real, 光标列)`（不加入换行 `ImeAction`）。
- **文本回读一致性**（风险中已列）：外部更新（undo / block 同步 / diff 重算）会带来新的
  `text`；当 `text != fieldState.text` 且焦点不在本格时，用 `LaunchedEffect` 覆盖输入框。
  编辑聚焦期间以本地状态为准，避免回跳。
- **光标同步**：`onValueChange` / tap 时 `onCursor(realLine, 光标列)`（顶部 VM 热路径），
  供顶层“最近编辑侧”与后续拆行的光标列使用。
- **diff 行内红字**：对单行文本用相同逻辑构造 `VisualTransformation`，把 `inline` 范围标红
  （保持与只读态一致的观看效果）。
- gap 格仍走原 `Text("")`（只读灰格）——valid 不接受输入焦点。

### 2.2 `TextAlignedDiffPane` 改动（最小侵入）

`TextDiffCell` 改为按「是否真实行」分派：

```
TextDiffCell(text=…, real=…, …)
    if (real < 0) → 只读灰格（不变）
    else         → EditableDiffLine(bound 到对应侧 vm)
```

左右两列各接**自己的** `NativeEditorViewModel`：

- `onLineChange → vm.onEvent(LineContentChanged(line, new))` + `noteEdited(side)`
- `onEnter → vm.onEvent(EnterPressed(line, col))` + `noteEdited(side)`
- `onCursor → vm.onEvent(CursorMoved(line, col))` —— 光标列以编辑前状态为准，复用既有时序
  （VM 注释：`LineContentChanged` 先于 `CursorMoved` 到达，取缓存列）。

### 2.3 同步箭头 / 导航

- 行 44：箭头按 `displaySyn c`（原有 `leftSync[d]` / `rightSync[d]`）不变，点击回调仍调
  `buildElementSync(vm, action)` + `noteEdited(对侧)`（FR-009）。
- Prev/Next：`scrollTarget` 映射到 `realToDisplay` 再 `scrollToItem(target)`（逻辑与现状一致，不回退）。

### 2.4 diff 视觉

沿用现状纯函数（不做改动）：

- `diffLineBackground(ui.result, isLeft)` → `TextDiffCell` 的 `bg`（FR-007）
- `diffInlineHighlights(ui.result, isLeft)` → inline 范围，喂给 `EditableDiffLine` 的 `VisualTransformation`（FR-008）

### 2.5 保留 / 移除

- **保留**：`TextAlignedDiffPane` 骨架、`TextDiffTopBar`、`DiffUiState/Event`、`Unified 视图只读`、
  `UnsavedChangesDialog`、`textDiffSyncActions` 合并逻辑、`buildSideProjections` 调用。
- **移除**：仅 `TextDiffCell` 中的只读 `Text(text=annotated)` 渲染分支、`DIFF_INLINE_*` 常量视复用情况。
- **不改**：`NativeEditorViewModel` / `NativeEditorEvent`（无需新事件；除非后续加“行首 Backspace 合并”才需新事件）。

## 3. 数据模型

不新增。复用 `TextDiffUiState`、`NativeEditorState`、`NativeEditorEvent.LineContentChanged/EnterPressed/CursorMoved/SyncBlock`。`contentRevision` 驱动 diff 重算（FR-006）与格子文本回读阈值（NFR-003）。

## 4. 错误处理

| 场景 | 处理 |
|------|------|
| diff 计算 >3s | `withTimeoutOrNull` + `fastDiff` 回退（现有） |
| 超大文件 | `LargeFileStrategy` 性能模式（编辑器已有逻辑；本页现仍走 LoadFile 同链路） |
| Undo/Redo 空栈 | 顶栏按钮 `enabled canUndo/canRedo`（已有） |
| 行数变化（回车/回车线） | SideProjection 以新 lineCount 重算；光标定位使用 VM 返回的真实行/列 |
| 焦点/输入法切换 | 格内 `FocusRequester`；点击自动聚焦；每格独立（JVM 测试覆盖） |

## 5. 决策记录

- 采纳用户反馈：**对齐保留**（`SideProjection` 与 gap 占位行全部保留），只把只读 `Text` 换成单行输入单元 —— 与 Beyond Compare 的“对齐驱动的行网格编辑”一致（见提案修订）。
- 否决在共享格上直接用 `NativeCodeEditor` 子替换（它是整文件编辑器，无法分片塞入共享行）。
- 跨行选区（Non-Goal）以“单行选区 + 行同步箭头”替代；视觉信息用行背景+行内红字表达（FR-007/008）。
- 语法着色为可选增强（T-006），v1 输入格用单色 + 行内红字。

## 6. 测试计划

- 新增 `TextDiffEditableTest.kt`：AC-001（点左输入右侧不变）、AC-002（输入后 <1.5s diff 重算高亮、
  行背景变化）、AC-003（回车拆行 + Undo）、AC-005（保存/未保存）。
- 更新 `TextDiffScreenTest` / `TextDiffUIAlignTest` / `TextDiffScreenSwapTest`：保持行为断言，
  对“格内 input”的节点按新 tag 操作。
- 编译：`./gradlew :shared:jvmTest`。