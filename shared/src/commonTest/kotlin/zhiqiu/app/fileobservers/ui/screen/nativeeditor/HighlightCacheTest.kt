package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.TimeSource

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

    @Test
    fun testPrefillShowsPlaintextUntilHighlighted() {
        val cache = createCache(EditorLanguage.Kotlin)
        val lines = listOf("fun main() {}", "val x = 1")
        // 占位后立即可显示纯文本，不会崩溃，也不会有 token 高亮
        cache.prefill(lines)
        assertEquals(2, cache.size)
        assertEquals(0, cache.getTokens(0).size)
        val annotated = cache.getAnnotatedLine(0, lines[0], EditorTheme.dark())
        assertEquals("fun main() {}", annotated.text)
    }

    @Test
    fun testPrefillThenFullTokenizeRangeEqualsRebuild() {
        val lines = List(500) { "fun f$it() { val x = $it }" }
        // 渐进高亮（prefill + 分块 tokenize）的结果应与全量 rebuild 完全一致
        val baseline = createCache(EditorLanguage.Kotlin)
        baseline.rebuild(lines)

        val cache = createCache(EditorLanguage.Kotlin)
        cache.prefill(lines)
        val gen = cache.generation
        var from = 0
        while (from < lines.size) {
            val to = (from + 100).coerceAtMost(lines.size)
            val result = cache.tokenizeRange(from, to, lines, gen)
            assertTrue(result != null, "未被新代际取代时 tokenizeRange 应返回有效索引")
            from = to
        }

        assertEquals(baseline.size, cache.size)
        for (i in lines.indices) {
            val a = baseline.getTokens(i)
            val b = cache.getTokens(i)
            assertEquals(a.size, b.size, "第 $i 行 token 数量应一致")
            for (j in a.indices) {
                assertEquals(a[j].type, b[j].type, "第 $i 行第 $j 个 token 类型应一致")
            }
        }
    }

    @Test
    fun testTokenizeRangeStopsWhenGenerationChanged() {
        val cache = createCache(EditorLanguage.Kotlin)
        val lines = List(300) { "val x = $it" }
        cache.prefill(lines)
        val gen = cache.generation

        // 先 tokenize 前 100 行
        val r1 = cache.tokenizeRange(0, 100, lines, gen)
        assertTrue(r1 != null && r1 == 100, "前 100 行应成功 tokenize")

        // 新一次全量重建（代际变化，例如再次加载/切换语言）
        cache.rebuild(lines)
        val newGen = cache.generation
        assertTrue(newGen != gen, "重建后应产生新代际")

        // 用旧 gen 继续 tokenize 剩余部分，必须立即停止且不污染已重建结果
        val r2 = cache.tokenizeRange(100, 300, lines, gen)
        assertEquals(null, r2, "代际变化后旧任务应立即停止")

        // 用新 gen 再 tokenize 一遍应正常返回
        val r3 = cache.tokenizeRange(0, 300, lines, newGen)
        assertTrue(r3 != null, "新代际任务应可正常执行")
    }

    @Test
    fun testSetHighlighterBeforePrefillEnablesLanguageHighlighting() {
        // 回归测试：模拟「加载文件」流程——缓存初始用 PlainText 构造，加载时仅替换 highlighter
        // 后 prefill 占位。必须确保缓存内部的 highlighter 已更新，否则 tokenize 只会产出 Plain
        // token（即完全没有语法高亮）。
        val cache =
                HighlightCache(
                        RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.PlainText))
                )
        val newHighlighter =
                RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Kotlin))
        cache.setHighlighter(newHighlighter)
        val lines = listOf("fun main() {", "    val x = 42", "}")
        cache.prefill(lines)
        val gen = cache.generation
        var from = 0
        while (from < lines.size) {
            val to = (from + 100).coerceAtMost(lines.size)
            val r = cache.tokenizeRange(from, to, lines, gen)
            assertTrue(r != null, "tokenizeRange 应成功完成")
            from = to
        }
        // 关键断言：必须出现语言相关 token 类型，而不是全部 Plain
        assertTrue(
                cache.getTokens(0).any { it.type == TokenType.Keyword },
                "加载后关键字应被高亮，而非退化为纯文本"
        )
        assertTrue(
                cache.getTokens(1).any { it.type == TokenType.Number },
                "加载后数字应被高亮"
        )
    }

    @Test
    fun testGetAnnotatedLinePerfLargeFile() {
        val cache = createCache(EditorLanguage.Kotlin)
        val n = 2000
        val lines = List(n) { "fun f$it(a: Int, b: String) { return a + $it }" }
        cache.rebuild(lines)
        val theme = EditorTheme.dark()

        // 排序已在缓存构建阶段完成，getAnnotatedLine 不应每行再排序；
        // 这里对 2000 行连跑 3 遍，断言整体耗时在合理阈值内（防止性能回归）
        val start = TimeSource.Monotonic.markNow()
        repeat(3) {
            for (i in 0 until n) {
                cache.getAnnotatedLine(i, lines[i], theme)
            }
        }
        val elapsedMs = start.elapsedNow().inWholeMilliseconds
        assertTrue(
            elapsedMs < 3000,
            "getAnnotatedLine 性能回归：2000 行 × 3 遍耗时 ${elapsedMs}ms 超过 3000ms 阈值"
        )
    }
}
