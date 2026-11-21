# Tasks — Smali 整包批量导出

- **Feature**: apk-decompile
- **Date**: 2026-08-07
- **Status**: Tasks（待确认）
- **对应 Design**: `design.md`

---

## 分组与任务

### Phase 1: Setup

- [x] **T-001**: 新增 `SmaliBatchExporter.kt`（`shared/.../core/util/`）骨架
  - Complexity: Low
  - Files: `shared/src/commonMain/kotlin/zhiqiu/app/fileobservers/core/util/SmaliBatchExporter.kt` (create)
  - Dependencies: 无
  - AC: 文件存在，含 object `SmaliBatchExporter` + `ExportOptions(annotateResources=true)` +
    `ExportResult(success/successed/failed/skippedDuplicate/message)` 编译通过。

### Phase 2: Core Implementation

- [x] **T-002**: 实现核心导出循环（单次加载 dex 遍历类）
  - Complexity: Medium
  - Files: `SmaliBatchExporter.kt`
  - Dependencies: T-001
  - AC: 对 dex 列表每个文件 `DexFileFactory.loadDexFile` 一次，遍历 `dex.classes`，
    用 `ClassDefinition`+`BaksmaliWriter` 生成 smali，按包路径（`type` 去 `L...;` 后
    `/`→`.`）写出 `{root}/smali/<包路径>/<类>.smali`，`successed++`。
  - Notes: 复用 `DexParser.kt:313-319` 的适配写法，不重复 loadDexFile。

- [x] **T-003**: 实现重名去重（先到先得，不覆盖）
  - Complexity: Low
  - Files: `SmaliBatchExporter.kt`
  - Dependencies: T-002
  - AC: 目标文件已存在时 `skippedDuplicate++` 且不写（FR-4/FR-8）。

- [x] **T-004**: 实现失败隔离与统计
  - Complexity: Low
  - Files: `SmaliBatchExporter.kt`
  - Dependencies: T-002
  - AC: 单个类反汇编/写出异常被 `runCatching` 捕获，`failed++` 记类名，继续后续类
    （FR-5）。dex 加载失败亦计入并继续其他 dex。

- [x] **T-005**: 实现进度回调
  - Complexity: Low
  - Files: `SmaliBatchExporter.kt`
  - Dependencies: T-002
  - AC: 每处理约 50 类或最后一个时调用 `progressCallback.onProgress(操作名, 已处理, 总数)`
    递增推进（FR-6，NFR-2）。

- [x] **T-006**: 实现 smali 资源标注
  - Complexity: Low
  - Files: `SmaliBatchExporter.kt`
  - Dependencies: T-002
  - AC: `annotateResources && resourceMap.isNotEmpty()` 时用
    `SmaliResourceAnnotator.annotate` 对生成文本标注 `# @type/name`（FR-7）。

### Phase 3: Integration

- [x] **T-007**: 在 `ApkDecompileExporter` 增加独立桥接入口
  - Complexity: Low
  - Files: `shared/.../core/util/ApkDecompileExporter.kt`
  - Dependencies: T-002
  - AC: 新增 `fun exportSmali(...)` 委托 `SmaliBatchExporter`；不改动现有 `export()` 主流程。

### Phase 4: Testing

- [x] **T-008**: 新增 `SmaliBatchExporterTest.kt`
  - Complexity: Medium
  - Files: `shared/src/commonTest/kotlin/zhiqiu/app/fileobservers/core/util/SmaliBatchExporterTest.kt` (create)
  - Dependencies: T-002~T-006
  - AC: kotlin.test 覆盖 AC-1~AC-8（全量导出/路径、与 extractSmaliCode 内容一致、
    去重、失败隔离、进度推进、资源标注、不覆盖已存在）。
  - Notes: 无现成 dex 夹具时，参考 `DexSmaliEditorSaveChainTest` 或构建最小 dex 供测试。

- [x] **T-009**: 编译与运行测试验证
  - Complexity: Low
  - Dependencies: T-008
  - AC: `./gradlew :shared:testDebugUnitTest`（或项目既有测试任务）通过；lint 无新增告警。

### Phase 5: Documentation

- [x] **T-010**: 更新 `.spec-flow/active/apk-decompile/tasks.md` 勾选状态并归档
  - Complexity: Low
  - Dependencies: T-009
  - AC: 全部任务 `[x]`；按 spec-flow 规则归档到 `.spec-flow/archive/`。

---

## 依赖图

```mermaid
graph TD
    T001[T-001 骨架] --> T002[T-002 核心循环]
    T002 --> T003[T-003 去重]
    T002 --> T004[T-004 失败隔离]
    T002 --> T005[T-005 进度回调]
    T002 --> T006[T-006 资源标注]
    T002 --> T007[T-007 桥接入口]
    T003 --> T008[T-008 测试]
    T004 --> T008
    T005 --> T008
    T006 --> T008
    T008 --> T009[T-009 编译验证]
    T009 --> T010[T-010 归档]
```

---

> ⏸️ **确认节点** — 请审阅本 Tasks 后回复 `continue` 或指出需要调整之处。