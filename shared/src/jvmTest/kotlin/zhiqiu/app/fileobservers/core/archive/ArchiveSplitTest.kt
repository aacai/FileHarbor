package zhiqiu.app.fileobservers.core.archive

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

/**
 * 分卷压缩（先压后切，产物 name.zip.001 / name.7z.001）的行为验证。
 * 仅 jvmTest 运行（依赖真实文件 IO 与 zip4j）。
 */
class ArchiveSplitTest {

    private fun makeSource(dir: File, name: String, size: Long): File {
        val f = File(dir, name)
        val rnd = java.util.Random(42)
        f.outputStream().use { out ->
            var remaining = size
            val buf = ByteArray(8192)
            while (remaining > 0) {
                val n = if (buf.size.toLong() < remaining) buf.size else remaining.toInt()
                rnd.nextBytes(buf)
                out.write(buf, 0, n)
                remaining -= n
            }
        }
        return f
    }

    private fun volumes(out: File): List<File> =
        (out.listFiles { _, n -> n.matches(Regex(""".*\.zip\.\d{3}$""")) } ?: emptyArray())
            .sortedBy { it.name }
            .toList()

    @Test
    fun splitZipBySizeProducesVolumes() = runBlocking {
        val dir = File(System.getProperty("java.io.tmpdir"), "fo_split_${System.currentTimeMillis()}")
        dir.mkdirs()
        try {
            val src = makeSource(dir, "data.bin", 200L * 1024)
            val out = File(dir, "out_zip").also { it.mkdirs() }
            val opts = ArchiveCreateOptions(
                outputName = "arch.zip",
                format = ArchiveFormat.ZIP,
                splitArchive = true,
                splitMode = SplitMode.BY_SIZE,
                splitSizeBytes = ArchiveManager.MIN_SPLIT_SIZE_BYTES
            )
            ArchiveManager.createArchive(listOf(src), out, opts, onProgress = {}, shouldCancel = { false })
            val vols = volumes(out)
            assertEquals(4, vols.size, "200KB / 64KB 应得 4 卷，实际 ${vols.size}")
            assertTrue(vols.all { it.length() > 0 })

            // 合并后应能作为 zip 打开且含 1 个条目（FR-052）
            val merged = ArchiveManager.resolvePreviewArchiveFile(vols.first())
            val zipFile = net.lingala.zip4j.ZipFile(merged)
            assertEquals(1, zipFile.fileHeaders.size, "合并后应能打开且条目数=1")
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun splitZipByCountProducesExactlyN() = runBlocking {
        val dir = File(System.getProperty("java.io.tmpdir"), "fo_split2_${System.currentTimeMillis()}")
        dir.mkdirs()
        try {
            val src = makeSource(dir, "data.bin", 200L * 1024)
            val out = File(dir, "out_zip2").also { it.mkdirs() }
            val opts = ArchiveCreateOptions(
                outputName = "arch.zip",
                format = ArchiveFormat.ZIP,
                splitArchive = true,
                splitMode = SplitMode.BY_COUNT,
                splitCount = 3
            )
            ArchiveManager.createArchive(listOf(src), out, opts, onProgress = {}, shouldCancel = { false })
            assertEquals(3, volumes(out).size, "按卷数应精确为 3")
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun splitSmallerThanVolumeProducesSingleFile() = runBlocking {
        val dir = File(System.getProperty("java.io.tmpdir"), "fo_split3_${System.currentTimeMillis()}")
        dir.mkdirs()
        try {
            val src = makeSource(dir, "data.bin", 10L * 1024)
            val out = File(dir, "out_zip3").also { it.mkdirs() }
            val opts = ArchiveCreateOptions(
                outputName = "arch.zip",
                format = ArchiveFormat.ZIP,
                splitArchive = true,
                splitMode = SplitMode.BY_SIZE,
                splitSizeBytes = ArchiveManager.MIN_SPLIT_SIZE_BYTES
            )
            ArchiveManager.createArchive(listOf(src), out, opts, onProgress = {}, shouldCancel = { false })
            assertTrue(File(out, "arch.zip").exists(), "不足一卷应输出单个 arch.zip")
            assertEquals(0, volumes(out).size, "不应有分卷片")
        } finally {
            dir.deleteRecursively()
        }
    }
}
