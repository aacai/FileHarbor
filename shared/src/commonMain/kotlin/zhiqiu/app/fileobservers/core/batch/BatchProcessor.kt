package zhiqiu.app.fileobservers.core.batch

import java.io.File

/**
 * 通用批量文件处理框架（平台无关，commonMain 可直接使用 java.io.File）。
 *
 * 只负责「逐文件批量编排」：输出目标解析、冲突策略、任务规划、顺序执行、
 * 进度/取消/结果汇总。具体的逐文件变换由 [FileBatchProcessor] 提供。
 *
 * 内置仅两种中性实现：[CopyProcessor]（复制）与 [MoveProcessor]（移动）。
 * 不包含任何音频/DRM/解密相关逻辑；其它变换由调用方自行实现 [FileBatchProcessor]。
 */

/** 输出目标模式。OTHER_PANEL 的「对侧面板目录」由调用方在解析时传入对应路径。 */
enum class OutputMode { OTHER_PANEL, CURRENT_DIR, CUSTOM }

/** 目标已存在时的处理策略。 */
enum class ConflictStrategy { SKIP, OVERWRITE, RENAME }

/** 单文件处理任务。 */
data class BatchItem(
    val source: File,
    val destination: File,
    /** 用于进度/日志展示的简短名称。 */
    val displayName: String,
)

/** 规划结果：可执行的任务列表 + 因源不存在/非文件被跳过的项。 */
data class BatchPlan(
    val items: List<BatchItem>,
    val skipped: List<String>,
)

enum class BatchItemStatus { SUCCESS, FAILED, CANCELLED }

data class BatchItemResult(
    val item: BatchItem,
    val status: BatchItemStatus,
    val message: String? = null,
)

data class BatchSummary(
    val total: Int,
    val succeeded: Int,
    val failed: Int,
    val cancelled: Boolean,
    val results: List<BatchItemResult>,
) {
    val failedItems: List<BatchItemResult> get() = results.filter { it.status == BatchItemStatus.FAILED }
}

/**
 * 单文件处理器。对 (source, destination) 执行变换；失败抛异常，由引擎捕获记为 FAILED。
 * 实现中不得包含任何解密/DRM 相关逻辑。
 */
interface FileBatchProcessor {
    /** 稳定标识，便于 UI 区分。 */
    val id: String
    /** 展示名，用于 UI。 */
    val name: String
    fun process(source: File, destination: File)
}

/** 复制处理器：保持内容不变地复刻到目标。 */
object CopyProcessor : FileBatchProcessor {
    override val id get() = "copy"
    override val name get() = "复制"
    override fun process(source: File, destination: File) {
        destination.parentFile?.mkdirs()
        source.copyTo(destination, overwrite = true)
    }
}

/** 移动处理器：复刻后删除源；跨设备退回复制+删除。 */
object MoveProcessor : FileBatchProcessor {
    override val id get() = "move"
    override val name get() = "移动"
    override fun process(source: File, destination: File) {
        destination.parentFile?.mkdirs()
        if (!source.renameTo(destination)) {
            source.copyTo(destination, overwrite = true)
            source.delete()
        }
    }
}

/**
 * 解析输出目录。
 * @param sourceDir 源文件所在目录（CURRENT_DIR 语义）
 * @param otherPanelDir 对侧面板目录（OTHER_PANEL 语义）；为空时回退到 sourceDir
 * @param customDir 自定义目录（CUSTOM 语义）；为空时回退到 sourceDir
 */
fun resolveOutputDirectory(
    mode: OutputMode,
    sourceDir: String,
    otherPanelDir: String? = null,
    customDir: String? = null,
): File = when (mode) {
    OutputMode.OTHER_PANEL -> File(otherPanelDir ?: sourceDir)
    OutputMode.CUSTOM -> File(customDir ?: sourceDir)
    OutputMode.CURRENT_DIR -> File(sourceDir)
}

private fun renamed(targetDir: File, name: String): File {
    val dot = name.lastIndexOf('.')
    val stem = if (dot > 0) name.substring(0, dot) else name
    val ext = if (dot > 0) name.substring(dot) else ""
    var n = 1
    var candidate: File
    do {
        candidate = File(targetDir, "$stem ($n)$ext")
        n++
    } while (candidate.exists())
    return candidate
}

/**
 * 规划批量任务。
 * @param sources 源文件列表（文件，非目录）
 * @param outputDir 输出目录（扁平放置，全部按文件名落入此目录）
 * @param conflict 冲突策略
 */
fun planBatch(
    sources: List<File>,
    outputDir: File,
    conflict: ConflictStrategy,
): BatchPlan {
    val items = mutableListOf<BatchItem>()
    val skipped = mutableListOf<String>()
    for (src in sources) {
        if (!src.exists() || !src.isFile) {
            skipped += src.path
            continue
        }
        val name = src.name
        val dest = when (conflict) {
            ConflictStrategy.SKIP -> {
                val candidate = File(outputDir, name)
                if (candidate.exists()) {
                    skipped += src.path
                    continue
                }
                candidate
            }
            ConflictStrategy.OVERWRITE -> File(outputDir, name)
            ConflictStrategy.RENAME -> {
                val base = File(outputDir, name)
                if (!base.exists()) base else renamed(outputDir, name)
            }
        }
        items += BatchItem(src, dest, name)
    }
    return BatchPlan(items, skipped)
}

/**
 * 执行批量任务（同步、顺序）。
 * @param onItem 每处理完一项的回调（可用于更新 UI 进度）
 * @param shouldCancel 返回 true 时中止剩余任务
 */
fun runBatch(
    plan: BatchPlan,
    processor: FileBatchProcessor,
    onItem: (BatchItemResult) -> Unit = {},
    shouldCancel: () -> Boolean = { false },
): BatchSummary {
    val results = mutableListOf<BatchItemResult>()
    for (item in plan.items) {
        if (shouldCancel()) {
            results += BatchItemResult(item, BatchItemStatus.CANCELLED)
            break
        }
        val result = try {
            processor.process(item.source, item.destination)
            BatchItemResult(item, BatchItemStatus.SUCCESS)
        } catch (e: Throwable) {
            BatchItemResult(item, BatchItemStatus.FAILED, e.message ?: e.toString())
        }
        results += result
        onItem(result)
    }
    val succeeded = results.count { it.status == BatchItemStatus.SUCCESS }
    val failed = results.count { it.status == BatchItemStatus.FAILED }
    val cancelled = results.any { it.status == BatchItemStatus.CANCELLED }
    return BatchSummary(plan.items.size, succeeded, failed, cancelled, results)
}
