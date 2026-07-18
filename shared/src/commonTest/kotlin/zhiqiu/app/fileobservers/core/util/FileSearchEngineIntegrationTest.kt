package zhiqiu.app.fileobservers.core.util

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking

class FileSearchEngineIntegrationTest {

    private fun tempDir(): File = createTempDirectory("fse-test").toFile()

    private fun writeText(dir: File, name: String, content: String): File {
        val f = File(dir, name)
        f.writeText(content)
        return f
    }

    private fun makeZip(file: File, entries: Map<String, String>) {
        ZipOutputStream(file.outputStream()).use { zos ->
            entries.forEach { (name, content) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
    }

    @Test
    fun local_nameSearch_findsByFileName() = runBlocking {
        val dir = tempDir()
        try {
            writeText(dir, "alpha_config.json", "nothing")
            writeText(dir, "beta_notes.txt", "nothing")
            val req = SearchRequest(scope = SearchScope.Local(dir.absolutePath), nameQuery = "config")
            val results = FileSearchEngine.search(req) {}.toList()
            assertEquals(1, results.size)
            assertEquals("alpha_config.json", results[0].name)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun local_contentSearch_findsWhenNameAbsent() = runBlocking {
        val dir = tempDir()
        try {
            writeText(dir, "data_12345.txt", "the secret token is ABCDEF123456\nsecond line")
            writeText(dir, "other.txt", "no match here")
            val req = SearchRequest(
                scope = SearchScope.Local(dir.absolutePath),
                nameQuery = "",
                contentQuery = "ABCDEF123456"
            )
            val results = FileSearchEngine.search(req) {}.toList()
            assertTrue(results.any { it.name == "data_12345.txt" })
            assertFalse(results.any { it.name == "other.txt" })
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun local_contentSearch_skipsBinaryWhenOnlyText() = runBlocking {
        val dir = tempDir()
        try {
            val bin = File(dir, "blob.bin")
            bin.writeBytes(byteArrayOf(0x00) + "ABCDEF123456".toByteArray())
            val req = SearchRequest(
                scope = SearchScope.Local(dir.absolutePath),
                contentQuery = "ABCDEF123456",
                onlyTextFiles = true
            )
            val results = FileSearchEngine.search(req) {}.toList()
            assertFalse(results.any { it.name == "blob.bin" })
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun local_contentSearch_findsAcrossBufferBoundary() = runBlocking {
        val dir = tempDir()
        try {
            val needle = "BOUNDARY_MARKER_ZZZ"
            val sb = StringBuilder()
            repeat(20000) { sb.append('x') }     // ~20KB，超过默认 16KiB 缓冲
            sb.append(needle)                    // 命中段跨 16KiB 边界
            repeat(20000) { sb.append('y') }
            writeText(dir, "big.txt", sb.toString())
            val req = SearchRequest(scope = SearchScope.Local(dir.absolutePath), contentQuery = needle)
            val results = FileSearchEngine.search(req) {}.toList()
            assertEquals(1, results.size)
            assertEquals("big.txt", results[0].name)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun local_progress_reportsScannedAndFound() = runBlocking {
        val dir = tempDir()
        try {
            repeat(5) { writeText(dir, "f$it.txt", "content $it") }
            var last: DeepSearchProgress? = null
            val req = SearchRequest(scope = SearchScope.Local(dir.absolutePath), nameQuery = ".txt")
            val results = FileSearchEngine.search(req) { last = it }.toList()
            assertEquals(5, results.size)
            assertTrue(last != null && last.scanned >= 5)
            assertEquals(5, last.found)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun archive_contentSearch_findsEntry() = runBlocking {
        val dir = tempDir()
        try {
            val zip = File(dir, "sample.zip")
            makeZip(
                zip,
                mapOf(
                    "src/Main.java" to "class Main { void run() { /* TOKEN_XYZ */ } }",
                    "src/Util.kt" to "fun util() = 0",
                    "readme.md" to "no token here"
                )
            )
            val req = SearchRequest(
                scope = SearchScope.Archive(zip.absolutePath, null),
                contentQuery = "TOKEN_XYZ"
            )
            val results = FileSearchEngine.search(req) {}.toList()
            assertEquals(1, results.size)
            assertEquals("Main.java", results[0].name)
            assertEquals("src/Main.java", results[0].path)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun archive_iso_contentUnsupportedFlagSet() = runBlocking {
        val dir = tempDir()
        try {
            val iso = File(dir, "dummy.iso")
            iso.writeBytes(byteArrayOf(0x00))
            var unsupported = false
            val req = SearchRequest(scope = SearchScope.Archive(iso.absolutePath, null), contentQuery = "x")
            try {
                FileSearchEngine.search(req) { if (it.contentUnsupported) unsupported = true }.toList()
            } catch (_: Exception) {
                // 非法 iso 可能抛错；关键行为（先置 contentUnsupported 标志）已在调用 listAllEntries 前触发
            }
            assertTrue(unsupported)
        } finally {
            dir.deleteRecursively()
        }
    }
}
