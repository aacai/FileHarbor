package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** EditorTheme 测试。 验证主题配置的正确性。 */
class EditorThemeTest {
    @Test
    fun testLightThemeCreation() {
        val theme = EditorTheme.light()
        assertNotNull(theme)
        assertNotNull(theme.background)
        assertNotNull(theme.foreground)
        assertNotNull(theme.lineNumber)
        assertNotNull(theme.currentLineBackground)
        assertNotNull(theme.selectionBackground)
        assertNotNull(theme.keyword)
        assertNotNull(theme.string)
        assertNotNull(theme.comment)
        assertNotNull(theme.number)
        assertNotNull(theme.type)
        assertNotNull(theme.function)
        assertNotNull(theme.operator)
        assertNotNull(theme.punctuation)
    }

    @Test
    fun testDarkThemeCreation() {
        val theme = EditorTheme.dark()
        assertNotNull(theme)
        assertNotNull(theme.background)
        assertNotNull(theme.foreground)
        assertNotNull(theme.lineNumber)
        assertNotNull(theme.currentLineBackground)
        assertNotNull(theme.selectionBackground)
        assertNotNull(theme.keyword)
        assertNotNull(theme.string)
        assertNotNull(theme.comment)
        assertNotNull(theme.number)
        assertNotNull(theme.type)
        assertNotNull(theme.function)
        assertNotNull(theme.operator)
        assertNotNull(theme.punctuation)
    }

    @Test
    fun testTokenToColorMapping() {
        val theme = EditorTheme.dark()

        val keywordToken = Token(0, 3, TokenType.Keyword)
        val stringToken = Token(0, 5, TokenType.String)
        val commentToken = Token(0, 7, TokenType.Comment)
        val numberToken = Token(0, 2, TokenType.Number)
        val typeToken = Token(0, 6, TokenType.Type)
        val functionToken = Token(0, 4, TokenType.Function)
        val operatorToken = Token(0, 1, TokenType.Operator)
        val punctuationToken = Token(0, 1, TokenType.Punctuation)
        val plainToken = Token(0, 5, TokenType.Plain)

        assertEquals(theme.keyword, tokenToColor(keywordToken, theme))
        assertEquals(theme.string, tokenToColor(stringToken, theme))
        assertEquals(theme.comment, tokenToColor(commentToken, theme))
        assertEquals(theme.number, tokenToColor(numberToken, theme))
        assertEquals(theme.type, tokenToColor(typeToken, theme))
        assertEquals(theme.function, tokenToColor(functionToken, theme))
        assertEquals(theme.operator, tokenToColor(operatorToken, theme))
        assertEquals(theme.punctuation, tokenToColor(punctuationToken, theme))
        assertEquals(theme.foreground, tokenToColor(plainToken, theme))
    }

    @Test
    fun testLightAndDarkThemesAreDifferent() {
        val lightTheme = EditorTheme.light()
        val darkTheme = EditorTheme.dark()

        // 背景和前景应该不同
        assert(lightTheme.background != darkTheme.background)
        assert(lightTheme.foreground != darkTheme.foreground)
    }

    @Test
    fun testLineNumberActiveDistinct() {
        val light = EditorTheme.light()
        val dark = EditorTheme.dark()
        assertNotNull(light.lineNumberActive)
        assertNotNull(dark.lineNumberActive)
        assertTrue(light.lineNumberActive != light.lineNumber, "light: 活动行号色应区别于普通行号色")
        assertTrue(dark.lineNumberActive != dark.lineNumber, "dark: 活动行号色应区别于普通行号色")
    }
}
