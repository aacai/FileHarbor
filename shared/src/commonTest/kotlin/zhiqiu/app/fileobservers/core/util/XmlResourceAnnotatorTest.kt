package zhiqiu.app.fileobservers.core.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class XmlResourceAnnotatorTest {

    @Test
    fun annotate_placesCommentOutsideTag() {
        val map = mapOf(
            0x7f010000 to ResourceInfo("string", "ok", "确定", 0x7f010000)
        )
        val xml = """<TextView android:text="@string/ok" />"""
        val out = XmlResourceAnnotator.annotate(xml, map)
        assertTrue(
            out.contains("""<TextView android:text="@string/ok" /> <!-- @string/ok = "确定" -->"""),
            out
        )
        // 注释不得出现在开始标签内部
        assertFalse(
            Regex("""<TextView[^>]*<!--""").containsMatchIn(out),
            "注释不应插在标签内: $out"
        )
    }

    @Test
    fun annotate_placesCommentAfterMultilineTag() {
        val map = mapOf(
            0x7f010000 to ResourceInfo("string", "ok", "确定", 0x7f010000)
        )
        val xml = """
            <TextView
                android:layout_width="match_parent"
                android:text="@string/ok"
                />
        """.trimIndent()
        val out = XmlResourceAnnotator.annotate(xml, map)
        assertTrue(out.contains("""android:text="@string/ok""""), out)
        assertTrue(out.contains("""/> <!-- @string/ok = "确定" -->""") ||
            out.contains("""> <!-- @string/ok = "确定" -->"""), out)
        assertFalse(Regex("""android:text="@string/ok"\s*<!--""").containsMatchIn(out), out)
    }

    @Test
    fun annotate_skipsLayout() {
        val map = mapOf(
            0x7f030000 to ResourceInfo("layout", "activity_main", "res/layout/activity_main.xml", 0x7f030000)
        )
        val xml = """<include layout="@layout/activity_main" />"""
        val out = XmlResourceAnnotator.annotate(xml, map)
        assertEquals(xml, out)
    }

    @Test
    fun truncateLines_omitsMiddle() {
        val text = (1..10).joinToString("\n") { "line$it" }
        val out = XmlResourceAnnotator.truncateLines(text, maxLines = 4)
        assertTrue(out.contains("lines omitted"))
        assertTrue(out.startsWith("line1"))
        assertTrue(out.endsWith("line10"))
        assertFalse(out.contains("line5\n"))
    }

    @Test
    fun stripAnnotations_removesOursOnly() {
        val xml = """
            <!-- keep me -->
            <TextView android:text="@string/ok" /> <!-- @string/ok = "确定" -->
        """.trimIndent()
        val stripped = XmlResourceAnnotator.stripAnnotations(xml)
        assertTrue(stripped.contains("<!-- keep me -->"))
        assertFalse(stripped.contains("@string/ok ="))
        assertTrue(stripped.contains("""android:text="@string/ok" />"""))
    }

    @Test
    fun sanitize_blocksDoubleDashInComment() {
        val map = mapOf(
            0x7f010001 to ResourceInfo("string", "dash", "a--b", 0x7f010001)
        )
        val xml = """<TextView android:text="@string/dash" />"""
        val out = XmlResourceAnnotator.annotate(xml, map)
        assertFalse(out.contains("a--b"))
        assertTrue(out.contains("a- -b"))
    }
}
