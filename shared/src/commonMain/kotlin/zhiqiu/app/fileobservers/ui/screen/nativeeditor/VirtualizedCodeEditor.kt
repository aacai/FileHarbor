package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce

/**
 * 虚拟化代码编辑器组件，适用于大文件（>10000行）。 使用 LazyColumn 只渲染可见行 + 缓冲区，显著提升大文件滚动性能。
 *
 * @param state 编辑器状态
 * @param theme 编辑器主题
 * @param modifier 外部修饰
 */
@OptIn(FlowPreview::class)
@Composable
fun VirtualizedCodeEditor(
        state: NativeEditorState,
        theme: EditorTheme =
                if (MaterialTheme.colorScheme.background.red < 0.5f) EditorTheme.dark()
                else EditorTheme.light(),
        modifier: Modifier = Modifier
) {
    val lines = state.content.getLines()
    val highlighter =
            remember(state.language) {
                RegexSyntaxHighlighter(HighlightRules.forLanguage(state.language))
            }

    // 预计算所有行的高亮结果
    val highlightedLines =
            remember(lines, highlighter, theme) { buildHighlightedLines(lines, highlighter, theme) }

    val lineNumberListState = rememberLazyListState()
    val contentListState = rememberLazyListState()
    val horizontalScrollState = rememberScrollState()

    // 行号栏宽度
    val digitCount = lines.size.toString().length
    val lineNumberWidth = (digitCount * 10).dp + 16.dp

    // 行高 - 使用 LocalDensity 转换
    val density = androidx.compose.ui.platform.LocalDensity.current
    val lineHeightPx = with(density) { state.fontSize.sp.toPx() } * 1.5f
    val lineHeightDp = with(density) { lineHeightPx.toDp() }

    Box(modifier = modifier.background(theme.background)) {
        Row(modifier = Modifier.fillMaxHeight()) {
            // 行号栏 - 使用 LazyColumn 虚拟化
            LazyColumn(
                    state = lineNumberListState,
                    modifier =
                            Modifier.width(lineNumberWidth)
                                    .fillMaxHeight()
                                    .background(theme.background)
            ) {
                itemsIndexed(items = lines, key = { index, _ -> "line_$index" }) { index, _ ->
                    Box(
                            modifier =
                                    Modifier.width(lineNumberWidth)
                                            .height(lineHeightDp)
                                            .padding(end = 8.dp),
                            contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                                text = (index + 1).toString(),
                                color = theme.lineNumber,
                                fontSize = state.fontSize.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = lineHeightDp.value.sp,
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 编辑区 - 使用 LazyColumn 虚拟化
            LazyColumn(
                    state = contentListState,
                    modifier =
                            Modifier.weight(1f)
                                    .fillMaxHeight()
                                    .then(
                                            if (!state.isWordWrap)
                                                    Modifier.horizontalScroll(horizontalScrollState)
                                            else Modifier
                                    )
            ) {
                itemsIndexed(items = highlightedLines, key = { index, _ -> "content_$index" }) {
                        index,
                        annotatedLine ->
                    Box(
                            modifier =
                                    Modifier.fillMaxWidth()
                                            .height(lineHeightDp)
                                            .then(
                                                    if (index == state.cursorLine) {
                                                        Modifier.background(
                                                                theme.currentLineBackground
                                                        )
                                                    } else Modifier
                                            )
                    ) {
                        Text(
                                text = annotatedLine,
                                fontSize = state.fontSize.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = lineHeightDp.value.sp,
                                color = theme.foreground,
                                modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    // 同步编辑区和行号栏的滚动
    LaunchedEffect(contentListState) {
        snapshotFlow {
            contentListState.firstVisibleItemIndex to contentListState.firstVisibleItemScrollOffset
        }
                .debounce(16)
                .collectLatest { (index, offset) ->
                    lineNumberListState.scrollToItem(index, offset)
                }
    }

    // 同步行号栏和编辑区的滚动（当行号栏被滚动时）
    LaunchedEffect(lineNumberListState) {
        snapshotFlow {
            lineNumberListState.firstVisibleItemIndex to
                    lineNumberListState.firstVisibleItemScrollOffset
        }
                .debounce(16)
                .collectLatest { (index, offset) -> contentListState.scrollToItem(index, offset) }
    }
}

/** 预计算所有行的高亮结果，返回 AnnotatedString 列表。 */
private fun buildHighlightedLines(
        lines: List<String>,
        highlighter: SyntaxHighlighter,
        theme: EditorTheme
): List<AnnotatedString> {
    val result = mutableListOf<AnnotatedString>()
    var prevState: HighlightState? = highlighter.initial()

    for (line in lines) {
        val (tokens, newState) = highlighter.tokenize(line, prevState)
        prevState = newState

        val annotatedLine = buildAnnotatedString {
            val sorted = tokens.sortedBy { it.start }
            var pos = 0

            for (token in sorted) {
                if (token.start > pos) {
                    withStyle(SpanStyle(color = theme.foreground)) {
                        append(line.substring(pos, token.start))
                    }
                }
                val color = tokenToColor(token, theme)
                withStyle(SpanStyle(color = color)) {
                    append(line.substring(token.start, token.end))
                }
                pos = token.end
            }

            if (pos < line.length) {
                withStyle(SpanStyle(color = theme.foreground)) { append(line.substring(pos)) }
            }
        }

        result.add(annotatedLine)
    }

    return result
}
