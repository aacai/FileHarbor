# Proposal — APK 反编译增强：Smali 整包批量导出

- **Feature**: apk-decompile
- **Date**: 2026-08-07
- **Status**: Proposal（待确认）

---

## Background

整包反编译导出（`shared/.../core/util/ApkDecompileExporter.kt`）目前已覆盖：

1. **Java 导出** ✅ — 抽取全部 .dex 用 JADX 反编译到 `{root}/src/java/`。
2. **XML 解码导出** ✅ — `AndroidResourceDecoder.decodeBinaryXml` 解码二进制 XML，
   并在解码时用 `resolveResourceReferences` 把 `0x7f...` 资源 ID 还原为
   `@type/name` 引用（`AndroidResourceDecoder.kt:76`），随后 `XmlResourceAnnotator`
   追加值注释（`@string/ok = "确定"`）。
3. **Smali** ❌ — 目前仅支持单类提取（`DexParser.extractSmaliCode(dexFile, className)`，
   `DexParser.kt:306`），**缺少「把整包 APK 的所有类批量导出为 smali 文件」的能力**。

本次规划聚焦**缺口**：在既有整包导出流程中补上「smali 整包批量导出」。

## Goals

- 反编译 APK 时，除 Java/XML 外，把整包所有 dex 的**所有类**批量反汇编为 smali，
  按包结构写出到 `{root}/smali/`。
- smali 复用现有 `DexParser.extractSmaliCode()`（baksmali/dexlib2），不新引工具链。
- 导出失败按类隔离（单个类失败不影响整体，结果统计含成功/失败数）。
- 产物目录结构清晰：`{root}/smali/<包路径>/<类名>.smali`（**合并平铺按包**，多 dex 合一）。

## Non-Goals

- 不作为通用 APK 重打包/签名工具（不重新组装回可安装 APK）。
- 不保证对所有混淆/加固/暗黑编码资源都能还原。
- 不在本次改动 Java / XML 导出逻辑（已有能力仅作复用）。
- 不对反编译产物进行语义级解密。

## Scope

**In scope**
- 输入：单个 `.apk`（或 `.xapk` 内 `base.apk`）。
- 输出：`{root}/smali/` 目录下整包 smali 文件。
- 与现有 `ApkDecompileExporter.export()` 集成：新增 smali 导出步骤或独立入口。
- 进度回调、失败隔离、结果统计。

**Out of scope**
- 跨 APK 的签名/打包。
- smali 语法/字节码层面的修改（保存回写已有 `saveSmaliToDex`，不在本次范围）。
- Windows 之外平台的打包安装（产物仅文本文件，可跨平台）。

## Risks

| 风险 | 影响 | 缓解 |
|------|------|------|
| 大 APK 类数量多，逐类反汇编慢 | 导出耗时长 | 进度回调 + 并行/分批策略，支持仅导出指定 dex |
| 单个类反汇编抛异常 | 整体中断 | 按类 catch，失败计数，跳过继续 |
| 类名含特殊字符/非法文件名字段 | 写出路径错误 | 用 dex 内类型描述符安全转义文件路径 |
| 内存占用（大量类常驻） | OOM | 复用 dexlib2 游标逐类处理，不缓存全部类对象 |
| 同一类出现在多个 dex | 重复写出 | **合并平铺按包**（已确认）：先到先写，重名后续类跳过并计数（与 Java 导出一致） |

## Existing Code（复用点）

- `DexParser.extractSmaliCode(dexFile, className)` — 单类 baksmali 反汇编（DexParser.kt:306）。
- `ApkDecompileExporter` — 整包导出主流程、`extractDex`（zip 抽 dex）、进度回调、输出目录组织。
- `ResourceIdResolver` — 资源 ID 反查（smali 常量资源标注可复用 `SmaliResourceAnnotator`，可选）。
- `SmaliResourceAnnotator` — 在 smali 的 const 指令行尾追加 `# @type/name = value` 资源注释。

## Open Questions（已定案）

1. **smali 反汇编用什么？** ✅ 用现有 `DexParser.extractSmaliCode()`（baksmali），不另引工具。
2. **XML 里 ID→引用还原？** ✅ 已有 `AndroidResourceDecoder.resolveResourceReferences` 完成，
   本次不重复实现。
3. **产物形态？** ✅ 按 spec-flow 规范实现的**项目功能**（在 `ApkDecompileExporter` 内新增 smali
   导出），spec-flow 本身仅作开发规范。

---

> ⏸️ **确认节点** — 请审阅本 Proposal 后回复 `continue` 或指出需要调整之处。