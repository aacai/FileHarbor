package zhiqiu.app.fileobservers.core.archive

import java.io.File
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.apache.commons.compress.archivers.sevenz.SevenZFile

/**
 * 加密压缩包回归测试：
 * - ZIP（zip4j WinZip AES）与 7z（Commons Compress AES）均做「创建 → 带密码解压」往返
 * - 验证错误密码被拒绝
 * - 验证 7z 写入侧确实设置了密码（修复前用单参构造，写出的是明文 7z）
 */
class EncryptedArchiveTest {

    private fun tempDir(tag: String): File =
        File(System.getProperty("java.io.tmpdir"), "fo_enc_${tag}_${System.currentTimeMillis()}").also { it.mkdirs() }

    private fun makeSource(dir: File): File {
        val src = File(dir, "src").also { it.mkdirs() }
        File(src, "data.txt").writeBytes("加密往返测试 secret data 你好世界".repeat(400).toByteArray(Charsets.UTF_8))
        return src
    }

    private fun options(name: String, format: ArchiveFormat, password: String) = ArchiveCreateOptions(
        outputName = name,
        format = format,
        zipMethod = ZipCompressionMethod.DEFLATE,
        sevenZMethod = SevenZCompressionMethod.LZMA2,
        password = password,
    )

    private fun findRecursively(dir: File, name: String): File =
        dir.walkTopDown().first { it.isFile && it.name == name }

    @Test
    fun encryptedZip_roundtripAndWrongPassword() = runBlocking {
        val dir = tempDir("zip")
        try {
            val src = makeSource(dir)
            val out = File(dir, "out").also { it.mkdirs() }
            val original = File(src, "data.txt").readBytes()

            val archive = ArchiveManager.createArchive(
                listOf(src), out, options("enc.zip", ArchiveFormat.ZIP, "correct-horse"),
                onProgress = {}, shouldCancel = { false },
            )
            assertTrue(archive.exists())

            val extracted = File(dir, "zip-extracted").also { it.mkdirs() }
            ArchiveManager.extractZip(archive, extracted, password = "correct-horse", onProgress = {}, shouldCancel = { false })
            assertContentEquals(original, findRecursively(extracted, "data.txt").readBytes(), "带正确密码解压内容应一致")

            val wrongDir = File(dir, "zip-wrong").also { it.mkdirs() }
            assertFailsWith<Throwable> {
                ArchiveManager.extractZip(archive, wrongDir, password = "wrong-password", onProgress = {}, shouldCancel = { false })
            }
        } finally {
            dir.deleteRecursively()
        }
        Unit
    }

    @Test
    fun encrypted7z_roundtripWrongPasswordAndActuallyEncrypted() = runBlocking {
        val dir = tempDir("7z")
        try {
            val src = makeSource(dir)
            val out = File(dir, "out").also { it.mkdirs() }
            val original = File(File(src, "data.txt").absolutePath).readBytes()

            val archive = ArchiveManager.createArchive(
                listOf(src), out, options("enc.7z", ArchiveFormat.SEVEN_Z, "correct-horse"),
                onProgress = {}, shouldCancel = { false },
            )
            assertTrue(archive.exists())

            // 关键断言：Commons Compress 不加密 7z 头（头保持明文以便列目录），
            // AES256SHA256 只作用于条目内容流。无密码可以 open 并列出 entry，
            // 但读取条目内容必须抛「needs a password」（修复前单参构造这里会直接成功）。
            assertFailsWith<Throwable> {
                SevenZFile.Builder().setFile(archive).get().use { zf ->
                    var entry = zf.nextEntry
                    while (entry != null && entry.isDirectory) entry = zf.nextEntry
                    val dataEntry = checkNotNull(entry) { "归档中应有非目录条目" }
                    zf.getInputStream(dataEntry).use { input -> input.read() }
                }
            }

            // 正确密码可解压且内容一致
            val extracted = File(dir, "7z-extracted").also { it.mkdirs() }
            ArchiveManager.extractZip(archive, extracted, password = "correct-horse", onProgress = {}, shouldCancel = { false })
            assertContentEquals(original, findRecursively(extracted, "data.txt").readBytes(), "7z 带正确密码解压内容应一致")

            // 错误密码被拒绝
            val wrongDir = File(dir, "7z-wrong").also { it.mkdirs() }
            assertFailsWith<Throwable> {
                ArchiveManager.extractZip(archive, wrongDir, password = "wrong-password", onProgress = {}, shouldCancel = { false })
            }
        } finally {
            dir.deleteRecursively()
        }
        Unit
    }
}
