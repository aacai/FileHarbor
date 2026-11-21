# Design — Smali 整包批量导出

- **Feature**: apk-decompile
- **Date**: 2026-08-07
- **Status**: Design（待确认）
- **对应 Requirements**: `requirements.md`

---

## 架构总览

在 `core/util` 包内新增 `SmaliBatchExporter`（object），提供「整包 dex → smali 文件」
的独立导出入口；`ApkDecompileExporter` 可按需调度它。

```
┌─────────────────────────────────────────────────────────────┐
│ SmaliBatchExporter                                           │
│  exportDexToSmali(dexFiles, smaliRoot, annotations, cb)      │
│                                                              │
│  for each dex: DexFileFactory.loadDexFile                    │
│     for each classDef:  ClassDefinition + BaksmaliWriter     │
│        → smali 文本 → annotate(可选) → 安全路径写出           │
│  return SmaliExportStats(successed, failed, skippedDuplicate) │
└─────────────────────────────────────────────────────────────┘
```

### 关键决策：避免重复 loadDexFile

现有 `DexParser.extractSmaliCode(dexFile, className)` 对**每个类**都重新
`loadDexFile`（`DexParser.kt:307`），整包逐类调用会对同一 dex 全量读取 N 次，性能差。
因此复用 baksmali 的**适配层**（`ClassDefinition` + `BaksmaliWriter`，见
`DexParser.kt:313-319`），改为 **dex 只加载一次，内部遍历所有 classDef**，逐类写出。
这满足 FR-002「复用现有反汇编能力」（同库、同适配器），同时优化性能（NFR-002）。

### 类名 → 路径
- 类型描述符 `Lcom/example/MainActivity;` → `com.example.MainActivity` → 路径
  `{smaliRootDir}/com/example/MainActivity.smali`。
- 从 `classDef.type` 提取（`removePrefix("L").removeSuffix(";")`，替换 `/`→`.`），
  语义与 `extractSmaliCode` 的 `toDexType` 逆操作一致。

---

## 组件

### 1. `SmaliBatchExporter`（新增） — `core/util/SmaliBatchExporter.kt`

复用 `ApkDecompileExporter.ProgressCallback` 接口（同包可达）。

```kotlin
object SmaliBatchExporter {

    data class ExportOptions(
        val annotateResources: Boolean = true,
    )

    data class ExportResult(
        val success: Boolean,
        val successed: Int = 0,
        val failed: Int = 0,
        val skippedDuplicate: Int = 0,
        val message: String = "",
    )

    fun exportDexFilesToSmali(
        dexFiles: List<File>,
        root: File,                       // {root}
        resourceMap: Map<Int, ResourceInfo> = emptyMap(),
        options: ExportOptions = ExportOptions(),
        progressCallback: ApkDecompileExporter.ProgressCallback? = null,
    ): SmaliExportResult
}
```

行为：
- 输出目录 `smaliRoot = root.resolve("smali")`，`mkdirs()`。
- 对每个 `dexFiles`：
  - `DexFileFactory.loadDexFile(dex, null)`（**一次**）。
  - 遍历 `dex.classes`：
    - 计算类型路径；若目标文件已存在 → `skippedDuplicate++`（FR-4 先到先得，FR-8 不覆盖）。
    - `ClassDefinition(options, classDef)` → `BaksmaliWriter` 生成 smali 文本（可整类或
      `writeTo(writer)`，与现有一致）。
    - `annotateResources && resourceMap.isNotEmpty()` → `SmaliResourceAnnotator.annotate(text, resourceMap)`（FR-7）。
    - `annotation count` 累加到 `annotated`。
    - `writeText` 到目录树。
    - `successed++`。
  - 任一 dex 内单个类抛异常：`runCatching` 捕获，`failed++` 记录类名，继续（FR-5）。
- 进度回调：每写若干类（如 50）或最后一个推进（FR-6）。
- launchTime 返回 `SmaliExportResult(success = successed>0, ...)`，失败 message 含
  首错信息（NFR-3）。

### 2. `ApkDecompileExporter` 集成（可选，独立入口优先）

不修改现有 `export()` 主流程；而是：
- 新增公开桥接 `fun exportSmali(dexFiles, root, resources, ...): SmaliExportResult`
  → 委托 `SmaliBatchExporter`。
- 是否并入 `export()` 由调用方决定（Open Q1：本次先提供**独立入口**，不动主流程，
  风险最小、可单独验证）。

### 3. 依赖 / 复用
- dexlib2：`DexFileFactory`、`ClassDef`、`Opcodes`（现有依赖）。
- baksmali 适配：`ClassDefinition`、`BaksmaliOptions`、`BaksmaliWriter`（现有依赖）。
- 标注：`SmaliResourceAnnotator`（现有）。
- 资源映射：`ResourceIdResolver.resolveFromApk(apkPath)`（现有）。

## 数据模型

`SmaliExportResult`（见上）：`success/successed/failed/skippedDuplicate/message`，
用于结果统计与日志（FR-5/FR-7）。`smaliDir` 由调用方以 `root.resolve("smali")` 推导，
不冗余存储；`annotated` 计数并入日志，不做结果字段。

## 错误处理

| 场景 | 行为 |
|------|------|
| dex 文件不存在/损坏 | 该 dex catch，记 failed，继续其他 dex（FR-5） |
| 单个类反汇编失败 | 该类 `failed++`，跳过（FR-5） |
| 目标文件已存在 | `skippedDuplicate++`，不写（FR-4/FR-8） |
| 目录创建失败 | 该文件 `failed++`，继续 |
| 全部空 | `success=false`, message 说明（NFR-3） |

## 测试

新增 `shared/src/commonTest/.../core/util/SmaliBatchExporterTest.kt`（kotlin.test）：

| 用例 | 验证 |
|------|------|
| 多 dex 全部类导出 | 文件数 == 类数；路径按包（AC-1/AC-3） |
| 内容与单类 extract 一致 | 抽样类文件 == `extractSmaliCode`（AC-2） |
| 重复类去重 | 相同类名 desdex 后仅一份；`skippedDuplicate` 正确（AC-4） |
| 失败隔离 | 注入坏 dex/类，其余类仍在、`failed` 计数（AC-5） |
| 进度回调推进 | 记录回调序列递增至 total（AC-6） |
| 资源标注 | 含 `const vN, 0x7f…` 的行出现 `# @type/name`（AC-7） |
| 不覆盖已存在 | 预置文件后再次导出不变（AC-8） |

> 注：单类一致性用例依赖真实 dex 夹具；若测试环境无现成 dex，可先用
> `DexSmaliEditorSaveChainTest` 同款方式构建/定位最小 dex 供测试用。

## Mermaid

```mermaid
flowchart TD
    A[exportDexFilesToSmali dex list] --> B{dex 遍历}
    B --> C[loadDexFile 一次]
    C --> D{类遍历}
    D --> E{目标文件已存在?}
    E -- 是 --> F[skippedDuplicate++]
    E -- 否 --> G[ClassDefinition+BaksmaliWriter 生成]
    G --> H{annotate?}
    H -- 是 --> I[SmaliResourceAnnotator]
    I --> J[写出 .smali + success++]
    H -- 否 --> J
    D -->|失败| K[failed++ continue]
    D -->|next 类| D
    B -->|next dex| B
    B --> L[返回 SmaliExportResult]
```

## 备选方案（否决）

| 方案 | 否决原因 |
|------|---------|
| 对每类调用 `extractSmaliCode` | 每个类都重复 loadDexFile，性能差（NFR-2） |
| 直接调 jadx 导出 smali | 引入额外工具链，违背 FR-2（复用现有反汇编） |
| 修改 `export()` 强制并入 smali | 增大验证面，先独立入口风险更低（Open Q1） |

---

> ⏸️ **确认节点** — 请审阅本 Design 后回复 `continue` 或指出需要调整之处。