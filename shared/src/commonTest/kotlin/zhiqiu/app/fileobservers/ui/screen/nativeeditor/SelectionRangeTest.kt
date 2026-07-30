package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SelectionRangeTest {
    @Test
    fun testNormalizeAlreadyNormalized() {
        val range = SelectionRange(0, 5, 2, 10)
        val normalized = range.normalize()
        assertEquals(0, normalized.startLine)
        assertEquals(5, normalized.startCol)
        assertEquals(2, normalized.endLine)
        assertEquals(10, normalized.endCol)
    }

    @Test
    fun testNormalizeReversed() {
        val range = SelectionRange(2, 10, 0, 5)
        val normalized = range.normalize()
        assertEquals(0, normalized.startLine)
        assertEquals(5, normalized.startCol)
        assertEquals(2, normalized.endLine)
        assertEquals(10, normalized.endCol)
    }

    @Test
    fun testNormalizeSameLineReversed() {
        val range = SelectionRange(0, 10, 0, 5)
        val normalized = range.normalize()
        assertEquals(0, normalized.startLine)
        assertEquals(5, normalized.startCol)
        assertEquals(0, normalized.endLine)
        assertEquals(10, normalized.endCol)
    }

    @Test
    fun testContainsSingleLine() {
        val range = SelectionRange(0, 5, 0, 10)
        assertTrue(range.contains(0, 5))
        assertTrue(range.contains(0, 7))
        assertTrue(range.contains(0, 10))
        assertFalse(range.contains(0, 4))
        assertFalse(range.contains(0, 11))
        assertFalse(range.contains(1, 0))
    }

    @Test
    fun testContainsMultiLine() {
        val range = SelectionRange(1, 5, 3, 10)
        assertTrue(range.contains(1, 5))
        assertTrue(range.contains(1, 100))
        assertTrue(range.contains(2, 0))
        assertTrue(range.contains(2, 50))
        assertTrue(range.contains(3, 0))
        assertTrue(range.contains(3, 10))
        assertFalse(range.contains(0, 100))
        assertFalse(range.contains(4, 0))
    }

    @Test
    fun testContainsReversedRange() {
        val range = SelectionRange(3, 10, 1, 5)
        assertTrue(range.contains(1, 5))
        assertTrue(range.contains(2, 0))
        assertTrue(range.contains(3, 10))
        assertFalse(range.contains(0, 0))
        assertFalse(range.contains(4, 0))
    }

    @Test
    fun testIsLineSelected() {
        val range = SelectionRange(1, 5, 3, 10)
        assertFalse(range.isLineSelected(0))
        assertTrue(range.isLineSelected(1))
        assertTrue(range.isLineSelected(2))
        assertTrue(range.isLineSelected(3))
        assertFalse(range.isLineSelected(4))
    }

    @Test
    fun testIsLineSelectedReversed() {
        val range = SelectionRange(3, 10, 1, 5)
        assertTrue(range.isLineSelected(1))
        assertTrue(range.isLineSelected(2))
        assertTrue(range.isLineSelected(3))
        assertFalse(range.isLineSelected(0))
        assertFalse(range.isLineSelected(4))
    }

    @Test
    fun testGetSelectedTextSingleLine() {
        val lines = listOf("hello world", "foo bar")
        val range = SelectionRange(0, 0, 0, 5)
        assertEquals("hello", range.getSelectedText(lines))
    }

    @Test
    fun testGetSelectedTextSingleLineMiddle() {
        val lines = listOf("hello world", "foo bar")
        val range = SelectionRange(0, 6, 0, 11)
        assertEquals("world", range.getSelectedText(lines))
    }

    @Test
    fun testGetSelectedTextMultiLine() {
        val lines = listOf("hello", "world", "foo", "bar")
        val range = SelectionRange(0, 2, 2, 3)
        assertEquals("llo\nworld\nfoo", range.getSelectedText(lines))
    }

    @Test
    fun testGetSelectedTextFullLines() {
        val lines = listOf("hello", "world", "foo", "bar")
        val range = SelectionRange(1, 0, 2, 3)
        assertEquals("world\nfoo", range.getSelectedText(lines))
    }

    @Test
    fun testGetSelectedTextReversed() {
        val lines = listOf("hello", "world", "foo", "bar")
        val range = SelectionRange(2, 3, 0, 2)
        assertEquals("llo\nworld\nfoo", range.getSelectedText(lines))
    }

    @Test
    fun testGetSelectedTextColExceedsLineLength() {
        val lines = listOf("ab", "world")
        val range = SelectionRange(0, 10, 1, 3)
        // startCol=10 超过第 0 行长度 2，第 0 行选中为空（substring(2)=""），第 1 行选中 "wor"
        assertEquals("\nwor", range.getSelectedText(lines))
    }

    @Test
    fun testGetSelectedTextEmptySelection() {
        val lines = listOf("hello", "world")
        val range = SelectionRange(0, 3, 0, 3)
        assertEquals("", range.getSelectedText(lines))
    }

    @Test
    fun testIsNotEmpty() {
        assertFalse(SelectionRange(0, 3, 0, 3).isNotEmpty())
        assertFalse(SelectionRange(1, 0, 1, 0).isNotEmpty())
        assertTrue(SelectionRange(0, 0, 0, 5).isNotEmpty())
        assertTrue(SelectionRange(0, 0, 2, 3).isNotEmpty())
    }

    // 以下源自原 CutSelectionLogicTest：剪切分支判定（全选走 CutSelection，折叠走 CutCurrentLine）
    @Test
    fun selectAllRangeIsNonEmpty_forMultiLineDocument() {
        val lines = listOf("line1", "line2", "line3")
        val last = lines.lastIndex
        val range = SelectionRange(0, 0, last, lines[last].length)

        assertTrue(range.isNotEmpty(), "全选选区应被识别为非空")
        assertEquals("line1\nline2\nline3", range.getSelectedText(lines))
    }

    @Test
    fun selectAllRangeIsNonEmpty_forSingleLineDocument() {
        val lines = listOf("hello")
        val range = SelectionRange(0, 0, 0, lines[0].length)

        assertTrue(range.isNotEmpty())
        assertEquals("hello", range.getSelectedText(lines))
    }

    @Test
    fun collapsedRangeUsesCutCurrentLineBranch() {
        val range = SelectionRange(2, 5, 2, 5)
        assertFalse(range.isNotEmpty(), "折叠选区应走「剪切当前行」分支")
    }

    @Test
    fun testGetSelectedTextOutOfRange() {
        val lines = listOf("hello")
        val range = SelectionRange(5, 0, 10, 5)
        assertEquals("", range.getSelectedText(lines))
    }

    @Test
    fun testGetSelectedRangeInLineSingleLine() {
        val range = SelectionRange(0, 5, 0, 10)
        val r = range.getSelectedRangeInLine(0)
        assertEquals(5..9, r)
    }

    @Test
    fun testGetSelectedRangeInLineSingleLineEmpty() {
        val range = SelectionRange(0, 5, 0, 5)
        assertNull(range.getSelectedRangeInLine(0))
    }

    @Test
    fun testGetSelectedRangeInLineMultiLineStart() {
        val range = SelectionRange(1, 5, 3, 10)
        val r = range.getSelectedRangeInLine(1)
        assertEquals(5..Int.MAX_VALUE, r)
    }

    @Test
    fun testGetSelectedRangeInLineMultiLineMiddle() {
        val range = SelectionRange(1, 5, 3, 10)
        val r = range.getSelectedRangeInLine(2)
        assertEquals(0..Int.MAX_VALUE, r)
    }

    @Test
    fun testGetSelectedRangeInLineMultiLineEnd() {
        val range = SelectionRange(1, 5, 3, 10)
        val r = range.getSelectedRangeInLine(3)
        assertEquals(0..9, r)
    }

    @Test
    fun testGetSelectedRangeInLineMultiLineEndColZero() {
        val range = SelectionRange(1, 5, 3, 0)
        assertNull(range.getSelectedRangeInLine(3))
    }

    @Test
    fun testGetSelectedRangeInLineNotSelected() {
        val range = SelectionRange(1, 5, 3, 10)
        assertNull(range.getSelectedRangeInLine(0))
        assertNull(range.getSelectedRangeInLine(4))
    }

    @Test
    fun testGetSelectedRangeInLineReversed() {
        val range = SelectionRange(3, 10, 1, 5)
        assertEquals(5..Int.MAX_VALUE, range.getSelectedRangeInLine(1))
        assertEquals(0..Int.MAX_VALUE, range.getSelectedRangeInLine(2))
        assertEquals(0..9, range.getSelectedRangeInLine(3))
    }
}
