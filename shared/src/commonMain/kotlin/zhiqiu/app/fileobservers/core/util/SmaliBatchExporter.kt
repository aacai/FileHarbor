package zhiqiu.app.fileobservers.core.util

import org.jf.baksmali.Adaptors.ClassDefinition
import org.jf.baksmali.BaksmaliOptions
import org.jf.baksmali.formatter.BaksmaliWriter
import org.jf.dexlib2.DexFileFactory
import org.jf.dexlib2.iface.ClassDef
import java.io.File
import java.io.StringWriter

/**
 * 整包 smali 批量导出：把 APK 内所有 dex 的所有类反汇编为 smali 文件，
 * 按包路径写出到 `{root}/smali/<包路径>/<类名>.smali`（合并平铺按包，多 dex 合一）。
 *
 * 复用 baksmali 适配层（ClassDefinition + BaksmaliWriter，见 DexParser.extractSmaliCode）。
 *
 * 内存/并发约定：
 * - 本函数为【同步 Executor 函数】，应在后台线程（如 Dispatchers.IO 或 worker）运行，
 *   切勿在主线程调用以免阻塞 UI。
 * - 每个 dex 仅加载一次，处理完即让引用脱离作用域以便 GC；逐类经 StringWriter 产出后丢弃，
 *   不缓存全量反汇编产物。
 * - 支持通过 [isCancelled] 中断长循环（配合协程取消使用）。
 */
object SmaliBatchExporter {

    data class ExportOptions(
        /** 是否对 smali 中整数资源常量追加 `# @type/name` 行尾注释 */
        val annotateResources: Boolean = true,
    )

    data class ExportResult(
        val success: Boolean,
        val successed: Int = 0,
        val failed: Int = 0,
        val skippedDuplicate: Int = 0,
        val message: String = "",
    )

    /**
     * 同步导出全部 dex 的 smali。**请在后台线程调用。**
     *
     * @param isCancelled 每次类处理前检查；返回 true 时提前停止（结果仍可读，仅可能未完）。
     */
    fun exportDexFilesToSmali(
        dexFiles: List<File>,
        root: File,
        resourceMap: Map<Int, ResourceInfo> = emptyMap(),
        options: ExportOptions = ExportOptions(),
        progressCallback: ApkDecompileExporter.ProgressCallback? = null,
        isCancelled: () -> Boolean = { false },
    ): ExportResult {
        val smaliRoot = File(root, "smali").also { it.mkdirs() }
        var successed = 0
        var failed = 0
        var skippedDuplicate = 0
        var firstError: String? = null

        var processed = 0
        for (dexFile in dexFiles) {
            if (isCancelled()) break
            val dex = try {
                DexFileFactory.loadDexFile(dexFile, null)
            } catch (e: Throwable) {
                failed++
                if (firstError == null) firstError = "${dexFile.name}: ${e.message}"
                continue
            }
            val dexTotal = dex.classes.size
            // 逐类反汇编并写出后立即丢弃临时对象；
            // 每处理完一个 dex 就让它脱离作用域，随即被 GC 回收以控制峰值内存。
            for (classDef in dex.classes) {
                if (isCancelled()) break
                exportOneClass(
                    classDef = classDef,
                    smaliRoot = smaliRoot,
                    resourceMap = resourceMap,
                    options = options,
                ).let { outcome ->
                    when (outcome) {
                        is Outcome.Written -> successed++
                        is Outcome.Failed -> {
                            failed++
                            if (firstError == null) firstError = "${classDef.type}: ${outcome.error}"
                        }
                        Outcome.Skipped -> skippedDuplicate++
                    }
                }
                processed++
                if (progressCallback != null && (processed % 50 == 0 || processed == dexTotal)) {
                    progressCallback.onProgress("正在导出 smali 代码...", processed, dexTotal)
                }
            }
        }
        if (progressCallback != null) {
            progressCallback.onProgress("正在导出 smali 代码...", processed, processed)
        }

        return ExportResult(
            success = successed > 0,
            successed = successed,
            failed = failed,
            skippedDuplicate = skippedDuplicate,
            message = when {
                successed > 0 && failed > 0 ->
                    "部分类导出失败（$failed 个）${firstError?.let { ": $it" } ?: ""}"
                successed == 0 && (failed > 0 || isCancelled()) ->
                    "未导出任何 smali${firstError?.let { ": $it" } ?: ""}"
                successed == 0 -> "未导出任何 smali"
                else -> "ok"
            },
        )
    }

    private sealed interface Outcome {
        object Written : Outcome
        object Skipped : Outcome
        data class Failed(val error: String) : Outcome
    }

    /** 反汇编单个类并写出；失败隔离在此处完成。 */
    private fun exportOneClass(
        classDef: ClassDef,
        smaliRoot: File,
        resourceMap: Map<Int, ResourceInfo>,
        options: ExportOptions,
    ): Outcome {
        val outFile = File(smaliRoot, relativeSmaliPath(classDef))
        if (outFile.exists()) return Outcome.Skipped
        return try {
            val smali = createSmaliText(classDef)
            val finalText =
                if (options.annotateResources && resourceMap.isNotEmpty()) {
                    SmaliResourceAnnotator.annotate(smali, resourceMap)
                } else smali
            outFile.parentFile?.mkdirs()
            outFile.writeText(finalText)
            Outcome.Written
        } catch (e: Throwable) {
            Outcome.Failed(e.message ?: e::class.java.name)
        }
    }

    /** 类型描述符 `Lcom/example/MainActivity;` → 相对路径 `com/example/MainActivity.smali` */
    private fun relativeSmaliPath(classDef: ClassDef): String {
        return "${classDef.type.removePrefix("L").removeSuffix(";")}.smali"
    }

    /** 复用 baksmali 适配层反汇编单个类（与 DexParser.extractSmaliCode 一致）。 */
    private fun createSmaliText(classDef: ClassDef): String {
        val options = BaksmaliOptions()
        val classDefinition = ClassDefinition(options, classDef)
        val stringWriter = StringWriter()
        val writer = BaksmaliWriter(stringWriter)
        classDefinition.writeTo(writer)
        writer.flush()
        return stringWriter.toString()
    }
}
