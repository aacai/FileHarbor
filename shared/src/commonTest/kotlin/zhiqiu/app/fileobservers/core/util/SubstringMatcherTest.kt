package zhiqiu.app.fileobservers.core.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import java.io.ByteArrayInputStream

class SubstringMatcherTest {

    // ---- 文件名匹配（CharSequence / BMH） ----

    @Test
    fun nameMatcher_findsSubstring() {
        val m = SubstringMatcher("report")
        assertTrue(m.matches("monthly_report_2024.txt"))
        assertFalse(m.matches("monthly-repo-rt.txt"))
    }

    @Test
    fun nameMatcher_caseSensitive() {
        val m = SubstringMatcher("Report", ignoreCase = false)
        assertFalse(m.matches("report.txt"))
        assertTrue(m.matches("Report.txt"))
    }

    @Test
    fun nameMatcher_caseInsensitive() {
        val m = SubstringMatcher("report", ignoreCase = true)
        assertTrue(m.matches("Report.TXT"))
        assertTrue(m.matches("REPORT_file"))
    }

    @Test
    fun nameMatcher_repeatedCharsAndEmpty() {
        val m = SubstringMatcher("aaa")
        assertTrue(m.matches("baaab"))
        assertFalse(m.matches("aab"))
        assertEquals(0, SubstringMatcher("").indexIn("abc"))
        assertFalse(SubstringMatcher("xyz").matches("ab"))
    }

    // ---- 内容匹配（ByteArray / BMH） ----

    @Test
    fun byteMatcher_findsInBuffer() {
        val needle = "onCreate".toByteArray(Charsets.UTF_8)
        val matcher = ByteSubstringMatcher(needle)
        val buf = "fun onCreate() {}".toByteArray(Charsets.UTF_8)
        assertTrue(matcher.findIn(buf) >= 0)
        assertFalse(matcher.findIn("fun onCreatX() {}".toByteArray(Charsets.UTF_8)) >= 0)
    }

    @Test
    fun byteMatcher_utf8MultibyteNoFalseNegative() {
        // 中文（3 字节）夹在 needle 中间，验证 UTF-8 自同步下不会因字节错位误判
        val needle = "错误日志".toByteArray(Charsets.UTF_8)
        val matcher = ByteSubstringMatcher(needle)
        val buf = "这是一段错误日志内容".toByteArray(Charsets.UTF_8)
        assertTrue(matcher.findIn(buf) >= 0)
    }

    // ---- 跨缓冲边界流式匹配（核心） ----

    @Test
    fun streamContains_findsAcrossBufferBoundary() {
        // needle(11字节) 大于 bufferSize(8)，必须靠 overlap 才能命中
        val needle = "BOUNDARY_OK".toByteArray(Charsets.UTF_8)
        val matcher = ByteSubstringMatcher(needle)
        val data = buildString {
            repeat(10) { append('x') }      // 前 10 字节
            append("BOUNDARY_OK")            // 命中段（跨 8 字节边界）
            repeat(10) { append('y') }
        }.toByteArray(Charsets.UTF_8)
        val stream = ByteArrayInputStream(data)
        assertTrue(stream.streamContains(matcher, bufferSize = 8))
    }

    @Test
    fun streamContains_notFound() {
        val needle = "NOT_PRESENT".toByteArray(Charsets.UTF_8)
        val matcher = ByteSubstringMatcher(needle)
        val stream = ByteArrayInputStream("some totally different text".toByteArray(Charsets.UTF_8))
        assertFalse(stream.streamContains(matcher, bufferSize = 8))
    }

    @Test
    fun streamContains_respectsMaxBytes() {
        val needle = "ZZZZ".toByteArray(Charsets.UTF_8)
        val matcher = ByteSubstringMatcher(needle)
        // 数据很长但 needle 在远超 maxBytes 之后，流应在上限处停止且不命中
        val data = ByteArray(1_000_000) { 'a'.code.toByte() }.apply {
            // 把 needle 放到第 900000 字节处
            "ZZZZ".toByteArray(Charsets.UTF_8).copyInto(this, 900_000)
        }
        val stream = ByteArrayInputStream(data)
        assertFalse(stream.streamContains(matcher, bufferSize = 1024, maxBytes = 4096))
    }

    // ---- 文本判定（二进制启发式） ----

    @Test
    fun isLikelyTextFile_textExtensions() {
        assertTrue(isLikelyTextFile("Main.java", "class Main {}".toByteArray(), 12))
        assertTrue(isLikelyTextFile("lib.rs", "fn main() {}".toByteArray(), 11))
        assertTrue(isLikelyTextFile(".gitignore", "*.log\nbuild/".toByteArray(), 11))
        assertTrue(isLikelyTextFile("Makefile", "all:\n\techo hi".toByteArray(), 11))
    }

    @Test
    fun isLikelyTextFile_binaryRejected() {
        // PNG 头含 NUL
        val png = byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 0x0D, 0x0A, 0x1A, 0x0A)
        assertFalse(isLikelyTextFile("img.png", png, png.size))
        // .so 含 NUL
        val so = ByteArray(32) { if (it == 5) 0 else 'A'.code.toByte() }
        assertFalse(isLikelyTextFile("libc.so", so, so.size))
    }

    @Test
    fun isLikelyTextFile_plainUnknownExtension() {
        // 无扩展名但纯文本
        assertTrue(isLikelyTextFile("CHANGELOG", "release notes here".toByteArray(), 18))
        // 无扩展名且含大量控制字符
        val bin = ByteArray(64) { (it % 7).toByte() } // 含 0,1,2.. 控制字符
        assertFalse(isLikelyTextFile("unknown", bin, bin.size))
    }
}
