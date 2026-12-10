package zhiqiu.app.fileharbor.core.util

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 详情面板三种摘要的回归：单次读取结果必须与标准向量、旧接口一致。 */
class HashUtilTest {

    private fun tempFile(content: String): File =
        File(System.getProperty("java.io.tmpdir"), "fo_hash_${System.currentTimeMillis()}_${content.length}.txt")
            .also { it.writeBytes(content.toByteArray(Charsets.UTF_8)) }

    @Test
    fun hashFileMatchesKnownVectors() {
        val file = tempFile("abc")
        try {
            val hashes = HashUtil.hashFile(file.absolutePath)
            assertEquals("900150983cd24fb0d6963f7d28e17f72", hashes.md5)
            assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", hashes.sha256)
            assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", hashes.sha1)
        } finally {
            file.delete()
        }
    }

    @Test
    fun hashFileAgreesWithExistingApis() {
        val file = tempFile("详情校验和 test 内容 ".repeat(1000))
        try {
            val hashes = HashUtil.hashFile(file.absolutePath)
            assertEquals(HashUtil.md5File(file.absolutePath), hashes.md5)
            assertEquals(HashUtil.sha256File(file.absolutePath), hashes.sha256)
            assertEquals(HashUtil.sha1File(file.absolutePath), hashes.sha1)
            assertTrue(hashes.sha1.length == 40 && hashes.sha1.all { it in '0'..'9' || it in 'a'..'f' })
        } finally {
            file.delete()
        }
    }

    @Test
    fun sha1FileMatchesKnownVector() {
        val file = tempFile("abc")
        try {
            assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", HashUtil.sha1File(file.absolutePath))
        } finally {
            file.delete()
        }
    }
}
