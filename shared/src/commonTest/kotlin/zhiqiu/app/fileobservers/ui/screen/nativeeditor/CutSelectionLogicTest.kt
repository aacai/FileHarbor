package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 剪切分支判定：全选后选区须被识别为非空，才能走 CutSelection 而非 CutCurrentLine。
 */
class CutSelectionLogicTest {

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
}
