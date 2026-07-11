package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.TimeSource

/** 性能测试。 验证大文件加载、语法高亮渲染的性能指标。 */
class PerformanceTest {

    /** 生成指定行数的测试代码 */
    private fun generateLargeFile(lineCount: Int): String {
        val sb = StringBuilder()
        for (i in 1..lineCount) {
            sb.appendLine("fun function$i() {")
            sb.appendLine("    val x = $i")
            sb.appendLine("    val s = \"string$i\"")
            sb.appendLine("    // comment $i")
            sb.appendLine("    return x + $i")
            sb.appendLine("}")
            sb.appendLine()
        }
        return sb.toString()
    }

    @Test
    fun testSmallFileLoadPerformance() {
        val timeSource = TimeSource.Monotonic
        val startTime = timeSource.markNow()

        val content = generateLargeFile(100)
        val buffer = LineBuffer(content)

        val elapsed = startTime.elapsedNow()
        println("Small file (100 lines) load time: ${elapsed.inWholeMilliseconds}ms")

        assertTrue(elapsed.inWholeMilliseconds < 100, "Load time should be < 100ms")
        assertTrue(buffer.lineCount >= 700, "Line count should be >= 700")
    }

    @Test
    fun testMediumFileLoadPerformance() {
        val timeSource = TimeSource.Monotonic
        val startTime = timeSource.markNow()

        val content = generateLargeFile(1000)
        val buffer = LineBuffer(content)

        val elapsed = startTime.elapsedNow()
        println("Medium file (1000 lines) load time: ${elapsed.inWholeMilliseconds}ms")

        assertTrue(elapsed.inWholeMilliseconds < 500, "Load time should be < 500ms")
        assertTrue(buffer.lineCount >= 7000, "Line count should be >= 7000")
    }

    @Test
    fun testLargeFileLoadPerformance() {
        val timeSource = TimeSource.Monotonic
        val startTime = timeSource.markNow()

        val content = generateLargeFile(10000)
        val buffer = LineBuffer(content)

        val elapsed = startTime.elapsedNow()
        println("Large file (10000 lines) load time: ${elapsed.inWholeMilliseconds}ms")

        assertTrue(elapsed.inWholeMilliseconds < 2000, "Load time should be < 2000ms")
        assertTrue(buffer.lineCount >= 70000, "Line count should be >= 70000")
    }

    @Test
    fun testSmallFileHighlightPerformance() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Kotlin))
        val content = generateLargeFile(100)
        val lines = content.split("\n")

        val timeSource = TimeSource.Monotonic
        val startTime = timeSource.markNow()

        var prevState: HighlightState? = null
        for (line in lines) {
            val (_, newState) = highlighter.tokenize(line, prevState)
            prevState = newState
        }

        val elapsed = startTime.elapsedNow()
        println("Small file (100 lines) highlight time: ${elapsed.inWholeMilliseconds}ms")

        assertTrue(elapsed.inWholeMilliseconds < 200, "Highlight time should be < 200ms")
    }

    @Test
    fun testMediumFileHighlightPerformance() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Kotlin))
        val content = generateLargeFile(1000)
        val lines = content.split("\n")

        val timeSource = TimeSource.Monotonic
        val startTime = timeSource.markNow()

        var prevState: HighlightState? = null
        for (line in lines) {
            val (_, newState) = highlighter.tokenize(line, prevState)
            prevState = newState
        }

        val elapsed = startTime.elapsedNow()
        println("Medium file (1000 lines) highlight time: ${elapsed.inWholeMilliseconds}ms")

        assertTrue(elapsed.inWholeMilliseconds < 1000, "Highlight time should be < 1000ms")
    }

    @Test
    fun testLargeFileHighlightPerformance() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Kotlin))
        val content = generateLargeFile(10000)
        val lines = content.split("\n")

        val timeSource = TimeSource.Monotonic
        val startTime = timeSource.markNow()

        var prevState: HighlightState? = null
        for (line in lines) {
            val (_, newState) = highlighter.tokenize(line, prevState)
            prevState = newState
        }

        val elapsed = startTime.elapsedNow()
        println("Large file (10000 lines) highlight time: ${elapsed.inWholeMilliseconds}ms")

        assertTrue(elapsed.inWholeMilliseconds < 5000, "Highlight time should be < 5000ms")
    }

    @Test
    fun testLineAccessPerformance() {
        val content = generateLargeFile(10000)
        val buffer = LineBuffer(content)

        val timeSource = TimeSource.Monotonic
        val startTime = timeSource.markNow()

        // 随机访问 1000 行
        for (i in 0 until 1000) {
            val lineIndex = (i * 7) % buffer.lineCount
            buffer.getLine(lineIndex)
        }

        val elapsed = startTime.elapsedNow()
        println("Line access (1000 random accesses) time: ${elapsed.inWholeMilliseconds}ms")

        assertTrue(elapsed.inWholeMilliseconds < 100, "Line access should be < 100ms")
    }

    @Test
    fun testMultiLanguageHighlightPerformance() {
        val languages =
                listOf(
                        EditorLanguage.Kotlin,
                        EditorLanguage.Java,
                        EditorLanguage.Python,
                        EditorLanguage.JavaScript,
                        EditorLanguage.Go
                )

        val content = generateLargeFile(1000)
        val lines = content.split("\n")

        val timeSource = TimeSource.Monotonic
        val startTime = timeSource.markNow()

        for (lang in languages) {
            val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(lang))
            var prevState: HighlightState? = null
            for (line in lines) {
                val (_, newState) = highlighter.tokenize(line, prevState)
                prevState = newState
            }
        }

        val elapsed = startTime.elapsedNow()
        println(
                "Multi-language highlight (5 languages, 1000 lines) time: ${elapsed.inWholeMilliseconds}ms"
        )

        assertTrue(
                elapsed.inWholeMilliseconds < 3000,
                "Multi-language highlight should be < 3000ms"
        )
    }

    @Test
    fun testBlockCommentStateTrackingPerformance() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Kotlin))

        val sb = StringBuilder()
        for (i in 1..1000) {
            sb.appendLine("/* block comment $i */")
            sb.appendLine("fun func$i() {}")
        }
        val lines = sb.toString().split("\n")

        val timeSource = TimeSource.Monotonic
        val startTime = timeSource.markNow()

        var prevState: HighlightState? = null
        for (line in lines) {
            val (_, newState) = highlighter.tokenize(line, prevState)
            prevState = newState
        }

        val elapsed = startTime.elapsedNow()
        println("Block comment tracking (2000 lines) time: ${elapsed.inWholeMilliseconds}ms")

        assertTrue(elapsed.inWholeMilliseconds < 1000, "Block comment tracking should be < 1000ms")
    }

    @Test
    fun testUndoManagerPerformance() {
        val manager = UndoManager()

        val timeSource = TimeSource.Monotonic
        val startTime = timeSource.markNow()

        // 推入 1000 个状态（同行连续输入会被合并，这里用不同行确保不合并）
        for (i in 1..1000) {
            manager.push(EditOp.Single(i, "old$i", "new$i"))
        }

        val pushElapsed = startTime.elapsedNow()
        println("UndoManager push (1000 states) time: ${pushElapsed.inWholeMilliseconds}ms")

        assertTrue(pushElapsed.inWholeMilliseconds < 100, "Push time should be < 100ms")

        // 执行 100 次 undo/redo
        val startTime2 = timeSource.markNow()
        for (i in 1..100) {
            manager.undo()
            manager.redo()
        }

        val undoRedoElapsed = startTime2.elapsedNow()
        println("UndoManager undo/redo (100 cycles) time: ${undoRedoElapsed.inWholeMilliseconds}ms")

        assertTrue(undoRedoElapsed.inWholeMilliseconds < 100, "Undo/redo time should be < 100ms")
    }

    private fun assertEquals(expected: Int, actual: Int) {
        assertTrue(expected == actual, "Expected $expected but got $actual")
    }
}
