package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

/**
 * 行级高亮缓存。缓存每行的 token 和结束时的 HighlightState，避免每次重组都全文重新 tokenize。
 *
 * - [rebuild] 全量构建（文件加载或语言切换时调用）
 * - [updateLine] 单行更新后，从该行开始增量重算，直到 HighlightState 不再变化
 */
class HighlightCache(private var highlighter: SyntaxHighlighter) {

    // 缓存已按 start 排序的 token，避免 getAnnotatedLine 每行每帧再排序一次
    private val sortedLineTokens = mutableListOf<List<Token>>()
    private val lineStates = mutableListOf<HighlightState?>()

    // 构建代际：每次全量重建或占位初始化时自增，进行中的增量 tokenize 据此及时停止，
    // 避免「新一次加载/重建」与「上一次仍在后台跑的增量 tokenize」互相覆盖缓存
    private var gen = 0
    val generation: Int
        get() = gen

    /** 全量构建所有行的高亮缓存。 */
    fun rebuild(lines: List<String>) {
        gen++
        sortedLineTokens.clear()
        lineStates.clear()
        var prevState: HighlightState? = highlighter.initial()
        for (line in lines) {
            val (tokens, newState) = highlighter.tokenize(line, prevState)
            sortedLineTokens.add(tokens.sortedBy { it.start })
            lineStates.add(newState)
            prevState = newState
        }
    }

    /** 替换高亮器并全量重建（语言切换时调用）。 */
    fun resetHighlighter(newHighlighter: SyntaxHighlighter, lines: List<String>) {
        highlighter = newHighlighter
        rebuild(lines)
    }

    /** 仅替换高亮器（不重建），用于渐进上色前的占位初始化之前。 */
    fun setHighlighter(newHighlighter: SyntaxHighlighter) {
        highlighter = newHighlighter
    }

    /** 单行更新后，从 [index] 开始重新 tokenize，直到 HighlightState 不再变化或到达末尾。 返回受影响的行数范围（用于 UI 刷新）。 */
    fun updateLine(index: Int, lines: List<String>) {
        if (index !in lines.indices) return
        var prevState: HighlightState? =
                if (index > 0) lineStates.getOrNull(index - 1) else highlighter.initial()
        var i = index
        while (i < lines.size) {
            val oldState = lineStates.getOrNull(i)
            val (tokens, newState) = highlighter.tokenize(lines[i], prevState)
            sortedLineTokens[i] = tokens.sortedBy { it.start }
            lineStates[i] = newState
            // 如果新状态和旧状态相同，且不是被直接编辑的行，后续行不受影响，可以停止
            if (i != index && oldState == newState) break
            prevState = newState
            i++
        }
    }

    /**
     * 占位初始化：不 tokenize，所有行先用初始状态填充（空 token），使 UI 能立即显示纯文本，
     * 随后由 [tokenizeRange] 在后台渐进上色。调用本身会自增代际，使进行中的增量任务停止。
     */
    fun prefill(lines: List<String>) {
        gen++
        sortedLineTokens.clear()
        lineStates.clear()
        val init = highlighter.initial()
        repeat(lines.size) {
            sortedLineTokens.add(emptyList())
            lineStates.add(init)
        }
    }

    /**
     * 增量 tokenize 区间 [fromIndex, toIndex)，从上一个已构建行的结束状态续算（链式依赖）。
     * [expectedGen] 用于防止被新一次构建（prefill/全量重建）取代后继续写入旧数据：
     * 任一行开始前若代际已变化则停止。返回实际写入到的下一行索引，被取代时返回 null。
     */
    fun tokenizeRange(
            fromIndex: Int,
            toIndex: Int,
            lines: List<String>,
            expectedGen: Int
    ): Int? {
        if (fromIndex !in lines.indices) return null
        val end = toIndex.coerceAtMost(lines.size)
        var prevState: HighlightState? =
                if (fromIndex > 0) lineStates.getOrNull(fromIndex - 1) else highlighter.initial()
        var i = fromIndex
        while (i < end) {
            if (gen != expectedGen) return null
            if (i >= sortedLineTokens.size) break
            val (tokens, newState) = highlighter.tokenize(lines[i], prevState)
            sortedLineTokens[i] = tokens.sortedBy { it.start }
            lineStates[i] = newState
            prevState = newState
            i++
        }
        return i
    }

    fun getTokens(index: Int): List<Token> =
            if (index in sortedLineTokens.indices) sortedLineTokens[index] else emptyList()

    /** 构建指定行的带高亮 AnnotatedString。token 已预排序，直接复用。 */
    fun getAnnotatedLine(index: Int, line: String, theme: EditorTheme): AnnotatedString {
        val tokens = getTokens(index)
        return buildAnnotatedString {
            var pos = 0
            for (token in tokens) {
                if (token.start > pos) {
                    withStyle(SpanStyle(color = theme.foreground)) {
                        append(line.substring(pos, token.start))
                    }
                }
                withStyle(SpanStyle(color = tokenToColor(token, theme))) {
                    append(line.substring(token.start, token.end))
                }
                pos = token.end
            }
            if (pos < line.length) {
                withStyle(SpanStyle(color = theme.foreground)) { append(line.substring(pos)) }
            }
        }
    }

    val size: Int
        get() = sortedLineTokens.size
}
