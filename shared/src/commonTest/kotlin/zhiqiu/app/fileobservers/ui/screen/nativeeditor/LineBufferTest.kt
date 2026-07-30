package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlin.test.Test
import kotlin.test.assertEquals

class LineBufferTest {
    @Test
    fun testEmptyInitialization() {
        val buffer = LineBuffer("")
        assertEquals(1, buffer.lineCount)
        assertEquals("", buffer.getLine(0))
    }

    @Test
    fun testSingleLineInitialization() {
        val buffer = LineBuffer("hello")
        assertEquals(1, buffer.lineCount)
        assertEquals("hello", buffer.getLine(0))
    }

    @Test
    fun testMultiLineInitialization() {
        val buffer = LineBuffer("line1\nline2\nline3")
        assertEquals(3, buffer.lineCount)
        assertEquals("line1", buffer.getLine(0))
        assertEquals("line2", buffer.getLine(1))
        assertEquals("line3", buffer.getLine(2))
    }

    @Test
    fun testInsertLine() {
        val buffer = LineBuffer("line1\nline3")
        buffer.insertLine(1, "line2")
        assertEquals(3, buffer.lineCount)
        assertEquals("line1", buffer.getLine(0))
        assertEquals("line2", buffer.getLine(1))
        assertEquals("line3", buffer.getLine(2))
    }

    @Test
    fun testDeleteLine() {
        val buffer = LineBuffer("line1\nline2\nline3")
        buffer.deleteLine(1)
        assertEquals(2, buffer.lineCount)
        assertEquals("line1", buffer.getLine(0))
        assertEquals("line3", buffer.getLine(1))
    }

    @Test
    fun testDeleteLastLine() {
        val buffer = LineBuffer("only")
        buffer.deleteLine(0)
        assertEquals(1, buffer.lineCount)
        assertEquals("", buffer.getLine(0))
    }

    @Test
    fun testReplaceAll() {
        val buffer = LineBuffer("old content")
        buffer.replaceAll("new\ncontent")
        assertEquals(2, buffer.lineCount)
        assertEquals("new", buffer.getLine(0))
        assertEquals("content", buffer.getLine(1))
    }

    @Test
    fun testGetText() {
        val buffer = LineBuffer("line1\nline2\nline3")
        assertEquals("line1\nline2\nline3", buffer.getText())
    }

    @Test
    fun testGetLines() {
        val buffer = LineBuffer("line1\nline2\nline3")
        val lines = buffer.getLines()
        assertEquals(3, lines.size)
        assertEquals(listOf("line1", "line2", "line3"), lines)
    }

    @Test
    fun testSetLine() {
        val buffer = LineBuffer("line1\nline2\nline3")
        buffer.setLine(1, "modified")
        assertEquals(3, buffer.lineCount)
        assertEquals("line1", buffer.getLine(0))
        assertEquals("modified", buffer.getLine(1))
        assertEquals("line3", buffer.getLine(2))
    }

    @Test
    fun testSetLineFirst() {
        val buffer = LineBuffer("line1\nline2")
        buffer.setLine(0, "new first")
        assertEquals("new first", buffer.getLine(0))
        assertEquals("line2", buffer.getLine(1))
    }

    @Test
    fun testSetLineLast() {
        val buffer = LineBuffer("line1\nline2")
        buffer.setLine(1, "new last")
        assertEquals("line1", buffer.getLine(0))
        assertEquals("new last", buffer.getLine(1))
    }

    @Test
    fun testSetLineSingle() {
        val buffer = LineBuffer("only")
        buffer.setLine(0, "replaced")
        assertEquals(1, buffer.lineCount)
        assertEquals("replaced", buffer.getLine(0))
    }

    @Test
    fun testSetLineOutOfRange() {
        val buffer = LineBuffer("line1\nline2")
        buffer.setLine(100, "invalid")
        // 不应该崩溃，内容不变
        assertEquals(2, buffer.lineCount)
        assertEquals("line1", buffer.getLine(0))
        assertEquals("line2", buffer.getLine(1))
    }

    @Test
    fun testSetLinePreservesOtherLines() {
        val buffer = LineBuffer("a\nb\nc\nd\ne")
        buffer.setLine(2, "C")
        assertEquals("a", buffer.getLine(0))
        assertEquals("b", buffer.getLine(1))
        assertEquals("C", buffer.getLine(2))
        assertEquals("d", buffer.getLine(3))
        assertEquals("e", buffer.getLine(4))
    }

    @Test
    fun testSetLineEmptyString() {
        val buffer = LineBuffer("line1\nline2")
        buffer.setLine(0, "")
        assertEquals("", buffer.getLine(0))
        assertEquals("line2", buffer.getLine(1))
    }

    @Test
    fun testGetTextAfterSetLine() {
        val buffer = LineBuffer("line1\nline2\nline3")
        buffer.setLine(1, "modified")
        assertEquals("line1\nmodified\nline3", buffer.getText())
    }

    @Test
    fun setLineClearsCacheSoGetLinesSeesEdit() {
        val buffer = LineBuffer("hello\nworld")
        val before = buffer.getLines()
        assertEquals("hello", before[0])
        buffer.setLine(0, "hello!")
        val after = buffer.getLines()
        assertEquals("hello!", after[0])
        assertEquals("world", after[1])
    }
}
