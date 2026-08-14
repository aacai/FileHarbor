package zhiqiu.app.fileobservers.core.archive

import java.io.File
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.apache.commons.compress.archivers.zip.ZipFile as CommonsZipFile

/**
 * 手写 ZSTD-ZIP 封装的回归测试：写入 → commons 读取 → 解压内容逐字节一致。
 * 覆盖中文文件名（UTF-8 标志）与 password 回退 DEFLATE。仅 jvmTest 运行。
 */
class ZstdZipTest {

    private fun tempDir(tag: String): File {
        val dir = File(System.getProperty("java.io.tmpdir"), "fo_zstd_${tag}_${System.currentTimeMillis()}")
        dir.mkdirs()
        return dir
    }

    @Test
    fun zstdZipRoundtripListAndExtract() = runBlocking {
        val dir = tempDir("rt")
        try {
            val text = "hello zstd 压缩测试 ".repeat(2000).toByteArray()
            val bin = ByteArray(64 * 1024).also { java.util.Random(7).nextBytes(it) }
            val src = File(dir, "源目录").also { it.mkdirs() }
            File(src, "文本.txt").writeBytes(text)
            File(File(src, "子目录").also { it.mkdirs() }, "数据.bin").writeBytes(bin)

            val out = File(dir, "out").also { it.mkdirs() }
            ArchiveManager.createArchive(
                listOf(src), out,
                ArchiveCreateOptions(outputName = "arch.zip", format = ArchiveFormat.ZIP, zipMethod = ZipCompressionMethod.ZSTD),
                onProgress = {}, shouldCancel = { false }
            )
            val zip = File(out, "arch.zip")
            assertTrue(zip.exists(), "ZSTD zip 应生成")

            CommonsZipFile(zip).use { zf ->
                val en = zf.entries
                var files = 0
                while (en.hasMoreElements()) {
                    val e = en.nextElement()
                    if (!e.isDirectory) {
                        assertEquals(93, e.method, "文件条目应使用 ZSTD 压缩")
                        assertTrue(e.name.contains("文本.txt") || e.name.contains("数据.bin"), "中文名应正确: ${e.name}")
                        files++
                    }
                }
                assertEquals(2, files)
            }

            val listed = ArchiveManager.listZipEntries(zip)
            assertEquals(1, listed.size, "根目录应折叠为 源目录 文件夹")
            assertEquals(listOf("源目录"), listed.map { it.name })

            val sub = ArchiveManager.listZipEntries(zip, innerPath = "源目录/子目录")
            assertEquals(listOf("数据.bin"), sub.map { it.name })

            val extracted = File(dir, "ext").also { it.mkdirs() }
            ArchiveManager.extractZip(zip, extracted, onProgress = {}, shouldCancel = { false })
            assertContentEquals(text, File(extracted, "源目录/文本.txt").readBytes(), "文本.txt 内容应一致")
            assertContentEquals(bin, File(extracted, "源目录/子目录/数据.bin").readBytes(), "数据.bin 内容应一致")
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun passwordZipFallsBackToDeflate() = runBlocking {
        val dir = tempDir("pwd")
        try {
            val src = File(dir, "d.txt").apply { writeText("password fallback 测试".repeat(500)) }
            val out = File(dir, "out").also { it.mkdirs() }
            ArchiveManager.createArchive(
                listOf(src), out,
                ArchiveCreateOptions(outputName = "enc.zip", format = ArchiveFormat.ZIP, zipMethod = ZipCompressionMethod.ZSTD, password = "secret"),
                onProgress = {}, shouldCancel = { false }
            )
            val encZip = File(out, "enc.zip")
            assertTrue(encZip.exists())
            net.lingala.zip4j.ZipFile(encZip, "secret".toCharArray()).use { zf ->
                assertEquals(1, zf.fileHeaders.size, "zip4j 应能打开密码 zip")
            }
            assertEquals(false, ArchiveManager.zipNeedsCommonsFallback(encZip), "加密 zip 应走 zip4j 路径")
        } finally {
            dir.deleteRecursively()
        }
    }
}