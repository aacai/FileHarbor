package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BracketGuidesAndMatchTest {

    private fun noTokens(line: Int): List<Token> = emptyList()

    @Test
    fun computeMultiLineBraceGuides() {
        val lines = listOf(
            "fun foo() {",
            "    bar()",
            "}",
        )
        val guides = BracketPairGuides.compute(lines, ::noTokens)
        assertEquals(1, guides.size)
        val g = guides.first()
        assertEquals(0, g.openLine)
        assertEquals(10, g.openCol) // '{'
        assertEquals(2, g.closeLine)
        assertEquals(0, g.closeCol)
        assertEquals(0, g.guideColumn)
        assertTrue(g.coversLine(1))
        assertTrue(g.coversLine(2))
        assertTrue(!g.coversLine(0))
    }

    @Test
    fun nestedGuidesAndActiveInnermost() {
        val lines = listOf(
            "{",
            "  [",
            "    x",
            "  ]",
            "}",
        )
        val guides = BracketPairGuides.compute(lines, ::noTokens)
        assertEquals(2, guides.size)

        val activeInner = BracketPairGuides.findActive(guides, cursorLine = 2, cursorCol = 4)
        assertNotNull(activeInner)
        assertEquals('[', lines[activeInner.openLine][activeInner.openCol])

        val activeOuter = BracketPairGuides.findActive(guides, cursorLine = 4, cursorCol = 0)
        assertNotNull(activeOuter)
        assertEquals('{', lines[activeOuter.openLine][activeOuter.openCol])

        val cols = BracketPairGuides.columnsOnLine(guides, 2, activeInner)
        assertTrue(cols.any { it.first == activeInner.guideColumn && it.second })
    }

    @Test
    fun skipSameLinePairs() {
        val lines = listOf("val x = listOf(1, 2)")
        val guides = BracketPairGuides.compute(lines, ::noTokens)
        assertTrue(guides.isEmpty())
    }

    @Test
    fun skipBracketsInStringTokens() {
        val lines = listOf(
            "val s = \"{\"",
            "  real",
            "}",
        )
        val tokensByLine: (Int) -> List<Token> = { line ->
            if (line == 0) listOf(Token(8, 11, TokenType.String)) else emptyList()
        }
        // 行0 的 { 在字符串内，行2 的 } 不成对 → 无指南
        val guides = BracketPairGuides.compute(lines, tokensByLine)
        assertTrue(guides.isEmpty())
    }

    @Test
    fun matchNearClosingBrace() {
        val lines = listOf(
            "fun foo() {",
            "    bar()",
            "}",
        )
        // 光标在 '}' 之后（col=1）
        val match = BracketMatcher.findMatchingBracketNear(lines, 2, 1, ::noTokens)
        assertNotNull(match)
        assertEquals(0, match.startLine)
        assertEquals(10, match.startCol)
        assertEquals(2, match.endLine)
        assertEquals(0, match.endCol)
    }

    @Test
    fun matchOnOpeningBrace() {
        val lines = listOf(
            "{",
            "  a",
            "}",
        )
        val match = BracketMatcher.findMatchingBracketNear(lines, 0, 0, ::noTokens)
        assertNotNull(match)
        assertEquals(0, match.startLine)
        assertEquals(2, match.endLine)
    }

    @Test
    fun noMatchAwayFromBrackets() {
        val lines = listOf(
            "{",
            "  abc",
            "}",
        )
        // 光标在 "abc" 中间，near 模式下不匹配（不是 always enclosing）
        val match = BracketMatcher.findMatchingBracketNear(lines, 1, 3, ::noTokens)
        assertNull(match)
    }

    @Test
    fun matchSquareBrackets() {
        val lines = listOf(
            "arr[",
            "  1",
            "]",
        )
        val match = BracketMatcher.findMatchingBracketNear(lines, 2, 0, ::noTokens)
        assertNotNull(match)
        assertEquals(0, match.startLine)
        assertEquals(3, match.startCol)
    }
}
