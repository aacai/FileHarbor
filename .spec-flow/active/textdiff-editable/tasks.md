# Tasks — 文本对比页双侧可编辑

- **Feature**: textdiff-editable
- **Date**: 2026-08-08
- **Status**: Tasks（待确认）
- **对应 Design**: `design.md`

---

## 分组与任务

### Phase 1: 核心 UI 改造

- [ ] **T-001**: 新增单行可编辑单元 `EditableDiffLine`
  - Complexity: Medium
  - Files: `shared/src/commonMain/kotlin/zhiqiu/app/fileobservers/ui/screen/textdiff/`（新文件或 TextDiffScreen 内）
  - Dependencies: —
  - AC: `EditableDiffLine(text, realLine, bg, inline, onLineChange, onEnter, onCursor)` 用
    `BasicTextField` 单行渲染，`onValueChange→onLineChange`、Enter→`onEnter(real,col)`、点击/tap→
    `onCursor`；`inline` 通过 `VisualTransformation` 标红；gap（real<0）不进本组件。
  - Notes: 文本来自 `NativeEditorState.content.getLines()[real]`（受控输入）。

- [ ] **T-002**: `TextDiffCell` 改造：只读分支 → 可编辑分支，并接入两侧 VM
  - Complexity: High
  - Files: TextDiffScreen.kt（`TextAlignedDiffPane`/`TextDiffCell`）
  - Dependencies: T-001
  - AC: `real>=0` 的格子用 `EditableDiffLine`，绑定该侧 `NativeEditorViewModel`：`LineContentChanged`
    / `EnterPressed` / `CursorMoved` 三类事件正确路由，且每次编辑后 `diffVm.noteEdited(侧)`（FR-003/005）。
    `real<0` 灰格保持只读（FR-001/AC-008）。
  - Risk: 文本回跳 & 焦点切换 —— 按 design 2.1「外部更新覆盖」规则；JVM 测试覆盖。

- [ ] **T-003**: 外部更新同步（undo/block/导航后的文本回读）
  - Complexity: Low
  - Files: `EditableDiffLine`
  - Dependencies: T-001
  - AC: 当 `contentRevision` 或外部写入改变 text 且当前格不在编辑焦点时，输入框文本覆盖为
    state 内容（NFR-003）；反例：输入中不可回跳。

- [ ] **T-004**: 回车拆行 / 光标列语义验证
  - Complexity: Low
  - Files: TextDiffScreen.kt / EditableDiffLine
  - Dependencies: T-003
  - AC: 行内回车 → `EnterPressed(line,col)` 将行拆为两行并把光标置新行行首（FR-004/AC-003）；
    diff 统计与对齐投影随之重算。
  - Notes: `LineContentChanged` 先于 `CursorMoved`（既有时序），编辑器光标列以编辑前为准。

### Phase 2: 可选增强（v1 默认放开）

- [ ] **T-005**: （可选）格内语法着色叠加
  - Complexity: Medium（可跳过）
  - Dependencies: T-004
  - Notes: 单行 `VisualTransformation` 无法直接复用 `highlightCache.getAnnotatedLine`；需构造
    overlay + 处理 IME 差异。若用户确认需要再开，默认保持单色 v1。

### Phase 3: 测试

- [ ] **T-006**: 新增 `TextDiffEditableTest.kt`
  - Complexity: Medium
  - Files: `shared/src/jvmTest/kotlin/zhiqiu/app/fileobservers/ui/screen/textdiff/TextDiffEditableTest.kt`（新建）
  - Dependencies: T-002~T-004
  - AC: 
    - AC-001：点击左格可输入，右侧内容不变
    - AC-002：输入后 ≤1.5s diff 高亮/行背景变化
    - AC-003：回车拆行 + Undo 恢复
    - AC-005：保存/未保存提示
    - AC-006：Prev/Next 导航滚动仍正常

- [ ] **T-007**: 更新既有 `TextDiffScreenTest` / `TextDiffUIAlignTest` / `TextDiffScreenSwapTest`
  - Complexity: Medium
  - Files: `shared/src/jvmTest/kotlin/zhiqiu/app/fileobservers/ui/screen/textdiff/` 对应三个测试文件
  - Dependencies: T-002
  - AC: 对 tag 差（cell 输入节点）适配；对齐/diff 行为断言不变；`jvmTest` 全绿。

### Phase 4: 验证

- [ ] **T-008**: 编译与测试验证
  - Complexity: Low
  - Dependencies: T-006, T-007
  - AC: `./gradlew :shared:jvmTest`（或项目现有 JVM 测试任务）通过；`desktopApp` 编译无错、无新 lint 告警。

### Phase 5: 文档

- [ ] **T-009**: 归档 spec-flow
  - Dependencies: T-008
  - AC: 任务全 `[x]`；按 spec-flow 规则归档到 `.spec-flow/archive/textdiff-editable/`。

## 依赖图

```mermaid
graph TD
    T1[EditableDiffLine] --> T2[TextDiffCell 改造]
    T2 --> T3[外部同步回读]
    T3 --> T4[回车/光标验证]
    T4 --> T7[更新旧测试]
    T2 --> T7
    T4 -.可选.-> T5[语法着色]
    T5 --> T6[新增可编辑测试]
    T7 --> T8[编译验证]
    T6 --> T8
    T8 --> T9[归档]
```

---

> ⏸️ **确认节点** — 请审阅本 Tasks 后回复 `continue`、`execute all`（批量）或指出需要调整之处。