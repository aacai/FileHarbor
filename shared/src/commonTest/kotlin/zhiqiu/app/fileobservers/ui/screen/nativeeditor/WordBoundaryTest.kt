package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * 单词边界工具自测（AC-001 / AC-002）：
 * 覆盖词内定位、词边界、下划线标识符、空白/标点返回 null、行首行尾等边界。
 */
class WordBoundaryTest {

    @Test
    fun wordInsideReturnsWholeWord() {
        // "hello world"，col=2 落在 hello 内 -> (0,5)
        assertEquals(0 to 5, WordBoundary.wordRangeAt("hello world", 2))
    }

    @Test
    fun secondWordSelected() {
        // col=8 落在 world 内 -> (6,11)
        assertEquals(6 to 11, WordBoundary.wordRangeAt("hello world", 8))
    }

    @Test
    fun boundaryAfterWordPicksLeftWord() {
        // "hello world" col=5 恰在 hello 与空格之间：右侧空格、左侧 'o' -> 命中 hello（Android 直觉）
        assertEquals(0 to 5, WordBoundary.wordRangeAt("hello world", 5))
    }

    @Test
    fun pureWhitespaceReturnsNull() {
        // "ab   cd" col=3 落在连续空格中间：左右都不是词字符 -> null
        assertNull(WordBoundary.wordRangeAt("ab   cd", 3))
    }

    @Test
    fun underscoreIdentifierIsOneWord() {
        // 下划线视为词字符：整个 foo_bar1 为一个词
        assertEquals(0 to 8, WordBoundary.wordRangeAt("foo_bar1", 3))
    }

    @Test
    fun punctuationReturnsNull() {
        // "a.b" 的点号处（col=1）：右侧是 '.'，左侧是 'a' -> 命中左侧 'a'
        assertEquals(0 to 1, WordBoundary.wordRangeAt("a.b", 1))
        // 纯标点串中间无词字符
        assertNull(WordBoundary.wordRangeAt("...", 1))
    }

    @Test
    fun endOfWordPicksLeftChar() {
        // col=5 恰在 hello 之后（=长度处或词尾），应命中左侧的 hello
        assertEquals(0 to 5, WordBoundary.wordRangeAt("hello", 5))
    }

    @Test
    fun emptyLineReturnsNull() {
        assertNull(WordBoundary.wordRangeAt("", 0))
    }

    @Test
    fun colOutOfRangeIsClamped() {
        // 越界 col 被 clamp 到行长，命中词尾左侧
        assertEquals(0 to 5, WordBoundary.wordRangeAt("hello", 99))
    }
}
