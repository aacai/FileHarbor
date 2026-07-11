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

    private val lineTokens = mutableListOf<List<Token>>()
    private val lineStates = mutableListOf<HighlightState?>()

    /** 全量构建所有行的高亮缓存。 */
    fun rebuild(lines: List<String>) {
        lineTokens.clear()
        lineStates.clear()
        var prevState: HighlightState? = highlighter.initial()
        for (line in lines) {
            val (tokens, newState) = highlighter.tokenize(line, prevState)
            lineTokens.add(tokens)
            lineStates.add(newState)
            prevState = newState
        }
    }

    /** 替换高亮器并全量重建（语言切换时调用）。 */
    fun resetHighlighter(newHighlighter: SyntaxHighlighter, lines: List<String>) {
        highlighter = newHighlighter
        rebuild(lines)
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
            lineTokens[i] = tokens
            lineStates[i] = newState
            // 如果新状态和旧状态相同，且不是被直接编辑的行，后续行不受影响，可以停止
            if (i != index && oldState == newState) break
            prevState = newState
            i++
        }
    }

    fun getTokens(index: Int): List<Token> =
            if (index in lineTokens.indices) lineTokens[index] else emptyList()

    /** 构建指定行的带高亮 AnnotatedString。 */
    fun getAnnotatedLine(index: Int, line: String, theme: EditorTheme): AnnotatedString {
        val tokens = getTokens(index)
        return buildAnnotatedString {
            val sorted = tokens.sortedBy { it.start }
            var pos = 0
            for (token in sorted) {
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
        get() = lineTokens.size
}
