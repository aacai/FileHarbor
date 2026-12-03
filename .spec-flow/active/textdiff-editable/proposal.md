# Proposal — 文本对比页双侧可编辑

- **Feature**: textdiff-editable
- **Date**: 2026-08-08
- **Status**: Proposal（待确认）

---

## Background

「文本对比」页（`TextDiffScreen`，文件列表「对比」入口，`FileListScreen.kt:223`）目前**左右两栏都只能看、不能改**：UI 用一个自定义的共享 `LazyColumn`（`TextAlignedDiffPane` + `TextDiffCell`）把每一行渲染成只读 `Text`，没有光标、没有输入层。

而项目已有的 `NativeCodeEditor`（`components/NativeCodeEditor.kt:174`）具备完整编辑能力（光标/输入层/选区/复制粘贴/回车换行/虚拟化滚动），并且**专门预留了 diff 参数**：

- `lineBackground: ((Int) -> Color?)?` — 整行 diff 背景（398/line 使用）
- `diffInlineText: Map<Int, List<IntRange>>` + `diffInlineTextColor` — 行内差异字符红字
- `gutterAdornment` + `gutterAdornmentWidth` — 行号栏附加内容（可放同步箭头）
- `externalListState: LazyListState?` — 外部注入滚动状态（供导航/滚动联动）

这些参数在 diff 页里**全部没有使用**，属于明显的「该用没用」缺口 → 双侧只读的直接根因。

## Goals

- 对比页左右两栏均**可编辑**：点击定位光标、键入/删除/回车拆行、单行内选区复制粘贴。
- **保留现有「gap 占位行 1:1 对齐」视图**（`SideProjection` 语义不变），与 Beyond Compare 一致的
  「对齐驱动的行网格编辑」：共享一行、较短侧灰格占位，真实文本行各自可编辑。
- 编辑后 diff **实时重算**：整行背景 + 行内差异字符高亮随内容变化刷新（复用现有
  `DiffViewModel` + `contentRevision` 300ms 去抖链路，无需重写）。
- 保留现有外围能力：行同步箭头（块级单次推送）、栏数导航（Prev/Next + 滚动定位）、
  Undo/Redo 定向到最近编辑侧、脏状态保存/未保存提示、统一/分栏切换。
- 编辑期不阻塞：diff 计算后台线程 + 3s 超时 + fastDiff 回退（现有逻辑复用）。

## Non-Goals

- **不改统一视图（Unified）**：统一视图保持只读参考（不接入输入层）。
- **不做跨行拖拽选区**：对齐网格下选区为「当前格内单选」，跨行多选不在 v1 范围（行同步箭头替代块操作）。
- **不在可编辑格内做全语法着色**：可编辑格用纯色 + 行内差异红字；语法着色属于整文件编辑器能力，
  若需要可后续在编辑格上方叠加（列为可选增强）。
- **不改 diff 算法**：`MyersDiff` / `SideProjection` / `BlockSyncAction` 语义保持不变，仅调整 UI 层接线。
- **不做自动合并/双向同步**：编辑仍是单向——手改一侧，不联动对侧（Save/同步箭头除外）。
- **不重构 `DiffScreen`（`ui/screen/diff`）**：未接入导航、属重复实现，本次不强制一并改。

## Scope

**In scope**

- `TextDiffScreen`：把 `TextAlignedDiffPane` 中只读 `Text` 单元替换为**可编辑单行输入单元**，
  `gap` 占位格保持只读灰格，对齐布局与滚动导航不变。
- 编辑事件 → `NativeEditorViewModel`（`LineContentChanged` / `EnterPressed` / `CursorMoved` /
  单行选区）并定向 `lastEditedSide`。
- 行内差异红字、行背景在可编辑格内生效；同步箭头、Prev/Next、scrollTarget 逻辑保留。
- 测试更新：`TextDiffScreenTest` / `TextDiffUIAlignTest` / `TextDiffScreenSwapTest` + 新增可编辑用例。

**Out of scope**：Unified 视图可编辑、跨行选区、格内语法着色（可选增强 T-006）、`DiffScreen` 迁移。

## Risks

| 风险 | 影响 | 缓解 |
|------|------|------|
| 每键触发 `LineContentChanged` → state 更新 → 该格重组 | 快速输入卡顿 | 只有可见格渲染（LazyColumn 虚拟化）；去抖 300ms 只作用于 diff 重算；必要时将该行输入改为本地缓冲再批量提交 |
| 外部更新（undo/block 同步）与格子本地文本冲突 | 输入回跳 | 格内 `TextFieldState` 单向受控：聚焦编辑时以本地为准，失焦/外部版本更新时同步覆盖 |
| 回车拆行 / 删除导致行数变化 | 对齐投影重算，光标跳格 | 拆行后把该侧真实行+1 的光标写入；滚动位置由 SideProjection 重算 |
| 键盘焦点在网格格间切换 | 点击侧不聚焦 | 每个可编辑格自带 FocusRequester + 点击聚焦；方向键跨格导航可选增强 |
| jvmTest 依赖旧渲染结构与 tag | 测试失败 | 同步更新测试断言并新增「可输入」用例 |

## Existing Code（复用点）

- `NativeEditorViewModel` + `NativeEditorEvent`（`LineContentChanged`/`EnterPressed`/`CursorMoved`/
  `Selection*`/`SyncBlock`…）— 已含**逐行编辑**、undo/redo、save，正是对齐网格每格输入所需的输入层。
- `DiffViewModel`（`combine(contentRevision).debounce(300).recompute`）— 编辑后自动重算。
- `TextAlignedDiffPane` / `SideProjection` — **保留**现有共享行对齐布局与 gap 占位逻辑。
- `diffLineBackground` / `diffInlineHighlights` — 纯函数按**真实行号**产出背景与行内范围。
- `buildSyncBlock`（块同步事件构造）、`textDiffSyncActions`（块→动作合并）。
- 单行输入实现参考：编辑器 `BasicTextField` 输入层（`NativeCodeEditor` 的 `EditorInputLayer`）。

## Open Questions（已定案）

1. **可编辑实现方式？** ✅ 共享对齐 LazyColumn 保留，把只读 `Text` 单元替换为**绑定
   `NativeEditorViewModel` 的单行输入单元**（Beyond Compare 同款对齐行网格编辑）；不引入第二个整文件编辑器。
2. **差异视觉** ✅ 行背景 + 行内红字 + 箭头；**保留** gap 对齐。
3. **Unified 视图可编辑吗？** ✅ 保持只读，属 Non-Goal。
4. **两栏滚动联动？** ✅ 无需独立联动——共享网格天然 1:1 对齐，仅 prev/next 定位精确滚动。

---

> ⏸️ **确认节点** — 请审阅本 Proposal 后回复 `continue` 或指出需要调整之处。