package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * HighlightCache 测试。 验证行级高亮缓存的构建、增量更新和跨行块注释状态追踪。
 */
class HighlightCacheTest {

    private fun createCache(language: EditorLanguage): HighlightCache {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(language))
        return HighlightCache(highlighter)
    }

    @Test
    fun testRebuild() {
        val cache = createCache(EditorLanguage.Kotlin)
        val lines = listOf("fun main() {", "    println(\"hello\")", "}")
        cache.rebuild(lines)

        assertEquals(3, cache.size)
        assertTrue(cache.getTokens(0).isNotEmpty())
        assertTrue(cache.getTokens(1).isNotEmpty())
    }

    @Test
    fun testRebuildEmpty() {
        val cache = createCache(EditorLanguage.Kotlin)
        cache.rebuild(emptyList())
        assertEquals(0, cache.size)
    }

    @Test
    fun testUpdateLineNoBlockComment() {
        val cache = createCache(EditorLanguage.Kotlin)
        val lines = mutableListOf("fun a() {}", "fun b() {}", "fun c() {}")
        cache.rebuild(lines)

        val tokensBefore = cache.getTokens(1)
        assertTrue(tokensBefore.isNotEmpty())

        // 修改第 1 行
        lines[1] = "val x = 42"
        cache.updateLine(1, lines)

        // 第 0 行不受影响
        val tokens0 = cache.getTokens(0)
        assertTrue(tokens0.isNotEmpty())

        // 第 1 行已更新
        val tokens1 = cache.getTokens(1)
        assertTrue(tokens1.isNotEmpty())
        // 应该有数字 token
        assertTrue(tokens1.any { it.type == TokenType.Number })
    }

    @Test
    fun testBlockCommentContinuity() {
        val cache = createCache(EditorLanguage.Kotlin)
        val lines = mutableListOf("/* start", "middle", "end */", "fun main() {}")
        cache.rebuild(lines)

        // 前 3 行应该在块注释中
        assertEquals(TokenType.Comment, cache.getTokens(0)[0].type)
        assertEquals(TokenType.Comment, cache.getTokens(1)[0].type)
        assertTrue(cache.getTokens(2).any { it.type == TokenType.Comment })

        // 第 4 行不在块注释中
        val tokens3 = cache.getTokens(3)
        assertTrue(tokens3.any { it.type == TokenType.Keyword })
    }

    @Test
    fun testUpdateLineInBlockComment() {
        val cache = createCache(EditorLanguage.Kotlin)
        val lines = mutableListOf("/* start", "middle", "end */", "fun main() {}")
        cache.rebuild(lines)

        // 修改块注释内的行
        lines[1] = "modified middle"
        cache.updateLine(1, lines)

        // 后续行的状态应该正确传播
        // 第 3 行仍然不在块注释中
        val tokens3 = cache.getTokens(3)
        assertTrue(tokens3.any { it.type == TokenType.Keyword })
    }

    @Test
    fun testGetAnnotatedLine() {
        val cache = createCache(EditorLanguage.Kotlin)
        val lines = listOf("fun main() {}")
        cache.rebuild(lines)

        val annotated = cache.getAnnotatedLine(0, lines[0], EditorTheme.dark())
        assertTrue(annotated.isNotEmpty())
        assertEquals("fun main() {}", annotated.text)
    }

    @Test
    fun testGetAnnotatedLinePreservesText() {
        val cache = createCache(EditorLanguage.Kotlin)
        val lines = listOf("val x = 42 // comment")
        cache.rebuild(lines)

        val annotated = cache.getAnnotatedLine(0, lines[0], EditorTheme.dark())
        assertEquals("val x = 42 // comment", annotated.text)
    }

    @Test
    fun testResetHighlighter() {
        val cache = createCache(EditorLanguage.Kotlin)
        val lines = listOf("fun main() {}")
        cache.rebuild(lines)

        // 切换到 Java
        val newHighlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Java))
        cache.resetHighlighter(newHighlighter, lines)

        assertEquals(1, cache.size)
        assertTrue(cache.getTokens(0).isNotEmpty())
    }

    @Test
    fun testUpdateLastLine() {
        val cache = createCache(EditorLanguage.Kotlin)
        val lines = mutableListOf("fun a() {}", "fun b() {}")
        cache.rebuild(lines)

        lines[1] = "val x = 1"
        cache.updateLine(1, lines)

        assertTrue(cache.getTokens(1).isNotEmpty())
    }

    @Test
    fun testUpdateLineOutOfRange() {
        val cache = createCache(EditorLanguage.Kotlin)
        cache.rebuild(listOf("fun main() {}"))

        // 不应该崩溃
        cache.updateLine(100, listOf("fun main() {}"))
    }

    @Test
    fun testGetTokensOutOfRange() {
        val cache = createCache(EditorLanguage.Kotlin)
        cache.rebuild(listOf("fun main() {}"))

        // 超出范围返回空列表
        assertEquals(0, cache.getTokens(100).size)
    }

    @Test
    fun testMultiLineBlockCommentHighlight() {
        val cache = createCache(EditorLanguage.Kotlin)
        // 用块注释测试跨行状态（正则高亮器支持块注释状态追踪，不支持 """ 多行字符串）
        val lines = listOf("/* start", "middle", "end */", "val x = 1")
        cache.rebuild(lines)

        // 前三行应该有注释 token
        assertTrue(cache.getTokens(0).any { it.type == TokenType.Comment })
        assertTrue(cache.getTokens(1).any { it.type == TokenType.Comment })
        assertTrue(cache.getTokens(2).any { it.type == TokenType.Comment })

        // 第四行应该有数字 token（不在注释中）
        assertTrue(cache.getTokens(3).any { it.type == TokenType.Number })
    }
}
