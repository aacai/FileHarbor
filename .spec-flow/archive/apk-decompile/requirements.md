# Requirements — Smali 整包批量导出

- **Feature**: apk-decompile
- **Date**: 2026-08-07
- **Status**: Requirements（待确认）
- **对应 Proposal**: `proposal.md`

---

## 功能需求（FR）

### FR-001：smali 整包批量导出
系统应遍历 APK 内全部 `.dex` 的**所有类**，逐一反汇编为 smali，并写出到
`{root}/smali/<包路径>/<类名>.smali`。

**验收**（AC-001）：给定含多个类的 dex，导出后 `{root}/smali/` 下存在与类数一致的 `.smali` 文件。

### FR-002：复用现有反汇编能力
系统应复用 `DexParser.extractSmaliCode(dexFile, className)` 作为每类的反汇编实现，
不新引入第三方反汇编工具链。

**验收**（AC-002）：导出后的某个 `.smali` 文件内容与直接调用
`extractSmaliCode(dex, className)` 的返回一致。

### FR-003：合并平铺按包输出
系统应将所有 dex 的类输出到**同一** `{root}/smali/` 树下按包路径组织；
类完整名 `com/example/MainActivity` 对应 `{root}/smali/com/example/MainActivity.smali`。

**验收**（AC-003）：来自不同 dex 的类最终都在 `{root}/smali/` 同一根下平铺。

### FR-004：重名类去重
当同一类名出现在多个 dex 时，系统应**先到先得**：首个写出，后续相同类名跳过并计数/记日志。

**验收**（AC-004）：对含重复类的 dex 组，`{root}/smali/` 下该类仅有一份文件，
重复统计数与预期一致。

### FR-005：失败隔离
当单个类反汇编或写出失败时，系统应记录该失败的类名并**继续处理后续类**，不中断整包导出。

**验收**（AC-005）：人为让一个类反汇编抛异常时，其余类仍全部导出；结果统计含 `successed`/`failed`。

### FR-006：进度回调
导出过程中，系统应通过回调上报当前操作、已处理数与总数（与现有
`ApkDecompileExporter.ProgressCallback` 一致）。

**验收**（AC-006）：导出期间回调被以递增/推进的方式触发，最终达到总数。

### FR-007：可选资源标注
系统应支持（默认开启或按选项）对 smali 中整数资源常量追加
`# @type/name = value` 行尾注释，复用 `SmaliResourceAnnotator`。

**验收**（AC-007）：导出 smali 中 `const vN, 0x7f…` 后出现对应资源注释。

### FR-008：重名覆盖策略说明
「先到先得、重名覆盖」仅涉及**跳过重写**：已写出的类不做二次覆盖（保持首次内容）。

**验收**（AC-008）：文件已存在时不再向其写入新内容。

## 非功能需求（NFR）

### NFR-001 内存（NFR-010）
当类数量很大时，系统应采用 dexlib2 逐类流式处理，不将全部类反汇编结果常驻内存。

**验收**（AC-010）：导出含万级类的 APK 时，峰值内存可接受且无 OOM。

### NFR-002 性能（NFR-020）
单类反序列化耗时可控，整体导出耗时与 Java 导出量级可比；支持分批/进度推进避免假死。

**验收**（AC-020）：进度回调持续更新，无长时间(>60s)无回调卡顿。

### NFR-003 健壮性（NFR-030）
APK 损坏、dex 缺失、类名非法等情况下应优雅失败，不崩溃。

**验收**（AC-030）：异常输入得到 `success=false` + 明确 message，不抛未捕获异常。

### NFR-004 可维护性（NFR-040）
导出逻辑应放入现有 `ApkDecompileExporter` 或同包的新类，遵循现有命名与错误处理风格。

**验收**（AC-040）：新增代码所在包与 `core/util` 一致，提供单元测试。

## 验收标准（AC）汇总

| AC | 说明 | 对应 FR |
|----|------|---------|
| AC-001 | 全量类导出成 .smali | FR-001 |
| AC-002 | 与单类 extractSmaliCode 一致 | FR-002 |
| AC-003 | 合并平铺按包 | FR-003 |
| AC-004 | 重名去重 | FR-004 |
| AC-005 | 失败隔离 + 计数 | FR-005 |
| AC-006 | 进度回调推进 | FR-006 |
| AC-007 | 资源常量标注 | FR-007 |
| AC-008 | 已存在不覆盖 | FR-008 |
| AC-010 | 无 OOM | NFR-001 |
| AC-020 | 无长期卡顿 | NFR-002 |
| AC-030 | 优雅失败 | NFR-003 |
| AC-040 | 可维护/测试 | NFR-004 |

## Open Questions

1. smali 导出作为 `ApkDecompileExporter.export()` 的**新增步骤**整合进主流程，
   还是提供**独立入口**（供用户单测/单独触发）？默认：独立入口 + 可在主流程按需调用。
2. 是否默认开启 smali 资源标注（FR-007）？默认建议：开启（与 Java/XML 标注一致）。

---

> ⏸️ **确认节点** — 请审阅本 Requirements 后回复 `continue` 或指出需要调整之处。