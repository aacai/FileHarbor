# Requirements — 文本对比页双侧可编辑

- **Feature**: textdiff-editable
- **Date**: 2026-08-08
- **Status**: Requirements（待确认）
- **对应 Proposal**: `proposal.md`

---

## 功能需求（FR）

一律 EARS 格式，系统主语 = 文本对比页。

### 对齐与编辑

- **FR-001（普适）**: 分栏模式下系统应保留现有「gap 占位行 1:1 对齐」布局（`SideProjection`），
  较短侧缺行以只读灰格占位，真实文本行单元可编辑。
- **FR-002（事件驱动）**: When 用户在左侧或右侧某个真实文本行单元上点击，该系统应把该单元置于
  可编辑焦点态，并在该行内定位光标（`CursorMoved`）。
- **FR-003（事件驱动）**: When 用户在可编辑单元内键入、删除或改字，系统通过
  `LineContentChanged(line, newText)` 更新该侧该行内容，并递增 `contentRevision`。
- **FR-004（事件驱动）**: When 用户在该行内按下回车，系统通过 `EnterPressed(line, col)` 将该行
  一分为二（左半留原行、右半成新行），光标移到新行行首。
- **FR-005（事件驱动）**: When 用户任意编辑某一栏，因此该系统将最近编辑侧写入 `lastEditedSide`
  （`diffVm.noteEdited`），顶栏 Undo/Redo 定向到该侧（对侧不受影响）。
- **FR-006（状态驱动）**: While 任一 `contentRevision` 变化，后续 ≤300ms 系统后台重算 diff
  （`DiffViewModel` 复用），并更新两栏整行背景与行内差异高亮。

### diff 视觉

- **FR-007（普适）**: 系统按真实行号给两栏施加 diff 行背景（DELETE/INSERT/MODIFY 整行红，
  与统一视图视觉一致）。
- **FR-008（普适）**: MODIFY 块的差异字符在可编辑单元内以红色字体标出（`diffInlineText`+红字），
  相同字符保持普通文本色。

### 块同步与导航

- **FR-009（事件驱动）**: When 用户点击行首同步箭头，系统按现有 `BlockSyncAction` 流程将该块单次
  写入对侧，并 `noteEdited(对侧)`。
- **FR-010（状态驱动）**: While 差异块 K > 0，用户点击 Prev/Next 时系统滚动共享列表到当前块所在
  显示行，计数徽章显示 `current/K`。
- **FR-011（事件驱动）**: When 进入本页面，系统加载两侧文件并初始渲染对齐视图与 diff。

### 保存

- **FR-012（事件驱动）**: When 用户保存并退出且任一栏 `isModified`，系统保存两侧文件；否则直接返回。
- **FR-013（事件驱动）**: When 用户点返回且任一栏 modified，系统显示未保存更改提示
  （保留/放弃/保存并退出三态），行为现现状不变。

## 非功能需求（NFR）

- **NFR-001（性能）**: 连续输入时每次按键仅更新该行（`LineContentChanged` 行级增量、逐行 undo），
  diff 计算在 300ms 去抖包裹内后台线程执行，3s 超时回退 `fastDiff`。
- **NFR-002（性能）**: 两个 ≥10MB 文件对比时，可见格单元格编辑器虚拟化渲染（沿用 LazyColumn +
  SideProjection），diff 计算后台超时回退。
- **NFR-003（可靠性）**: 外部更新（undo/undo、块同步、导航）与格子本地文本冲突不造成回跳：
  以更新 `contentRevision` 为同步依据。
- **NFR-004（可维护性）**: 单格编辑逻辑收敛为独立内部可复用组件 `EditableDiffLine`，便于将来
  复用至 `DiffScreen`（NFR-004 备注）。

## 验收标准（AC）

- **AC-001**: Given 进入对比页若两栏有差异；When 点击左侧某可编辑行单元；Then 左单元出现光标并可
  键入，右侧内容不被修改。
- **AC-002**: Given 左行 "abc" 右行 "abd"；When 用户把左侧 "c" 改为 "d"，则 ≤1.5s 内该行整行背景
  差异消失，行内高亮同步刷新。
- **AC-003**: When 用户在右侧某行行中输入回车；Then 该行拆为两行、右栏 diff 统计与对齐投影重算，
  Undo 可恢复拆分前。
- **AC-004**: When 用户点击左侧同步箭头，则对侧对应块被插入/替换，差异反映到 diff 视图。
- **AC-005**: When 用户编辑后保存；Then 同步保存两侧文件，未修改侧不被写入；返回时若还有
  未保存修改则弹未保存提示。
- **AC-006**: Given 差异块数 K>0；When 用户 Next/Prev 导航，Then 共享列表滚动到当前块对齐行，
  计数徽章并列 `current/K`。
- **AC-007**: 回归 `TextDiffScreenTest`/`TextDiffUIAlignTest`/`TextDiffScreenSwapTest` 全通过；
  新增 AC-001~AC-005 对应可编辑用例通过。
- **AC-008**: 统一视图开启后仍为只读列表，未引入输入框。

## 追溯矩阵

| Req | AC | Test（新增/更新） | Code |
|-----|----|-------------------|------|
| FR-003/005 | AC-001 | TextDiffEditableTest: 点击左侧输入 | `EditableDiffCell` + VM 事件线 |
| FR-006/007/008 | AC-002 | TextDiffEditableTest: 输入→recompute 高亮 | DiffViewModel（复用） |
| FR-004 | AC-003 | TextDiffEditableTest: 回车拆行 | `EnterPressed` 接线 |
| FR-009 | AC-004 | TextDiffSyncMapTest 更新 | 箭头交互（复用） |
| FR-010/012/013 | AC-005/006 | TextDiffScreenSwapTest 更新 | 导航 + saveAndExit（复用） |
| NFR-001 | AC-003 | 现有性能基线 | 行级增量/去抖（现有） |