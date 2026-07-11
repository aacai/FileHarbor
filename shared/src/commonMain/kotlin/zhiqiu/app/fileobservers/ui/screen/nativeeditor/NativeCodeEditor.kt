package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.collectLatest
import zhiqiu.app.fileobservers.ui.component.LazyColumnScrollbar

/**
 * 虚拟化原生代码编辑器组件。 使用 LazyColumn 只渲染可见行，支持大文件（10000+行）流畅滚动。
 *
 * - 行号栏和编辑区都用 LazyColumn 虚拟化，通过 snapshotFlow 同步滚动
 * - 当前编辑行（cursorLine）用 BasicTextField 单行编辑，其他行用 Text 显示语法高亮
 * - 点击非编辑行自动切换为编辑行，光标定位到点击位置
 * - HighlightCache 缓存每行高亮状态，编辑时只增量更新受影响行
 *
 * @param state 编辑器状态
 * @param onLineContentChange 单行内容变更回调（行索引, 新文本）
 * @param onCursorChange 光标位置变更回调（行, 列）
 * @param highlightCache 行级高亮缓存（由 ViewModel 提供）
 * @param theme 编辑器主题
 * @param modifier 外部修饰
 */
@Composable
fun NativeCodeEditor(
        state: NativeEditorState,
        onLineContentChange: (lineIndex: Int, newLineText: String) -> Unit,
        onCursorChange: (line: Int, column: Int) -> Unit,
        onSelectionStarted: (line: Int, col: Int) -> Unit,
        onSelectionUpdated: (line: Int, col: Int) -> Unit,
        onSelectionCleared: () -> Unit,
        highlightCache: HighlightCache,
        theme: EditorTheme =
                if (MaterialTheme.colorScheme.background.red < 0.5f) EditorTheme.dark()
                else EditorTheme.light(),
        modifier: Modifier = Modifier
) {
        val density = LocalDensity.current
        val lineHeightPx = with(density) { state.fontSize.sp.toPx() } * 1.5f
        val lineHeightDp = with(density) { lineHeightPx.toDp() }

        val lineNumberListState = rememberLazyListState()
        val contentListState = rememberLazyListState()
        val horizontalScrollState = rememberScrollState()
        val focusRequester = remember { FocusRequester() }

        val lines = remember(state.content, state.highlightVersion) { state.content.getLines() }
        val lineCount = lines.size
        val digitCount = lineCount.toString().length
        val lineNumberWidth = (digitCount * 10).dp + 16.dp

        // 光标行变化时只在光标行不在视口内时才滚动，避免点击视口内的行导致视口跳动
        LaunchedEffect(state.cursorLine) {
                if (state.cursorLine in 0 until lineCount) {
                        val visible = contentListState.layoutInfo.visibleItemsInfo
                        val first = visible.firstOrNull()?.index ?: 0
                        val last = visible.lastOrNull()?.index ?: 0
                        if (state.cursorLine < first || state.cursorLine > last) {
                                contentListState.scrollToItem(state.cursorLine)
                                lineNumberListState.scrollToItem(state.cursorLine)
                        }
                }
        }

        // 编辑区 → 行号栏单向滚动同步（避免双向同步导致循环跳动）
        LaunchedEffect(contentListState) {
                snapshotFlow {
                        contentListState.firstVisibleItemIndex to
                                contentListState.firstVisibleItemScrollOffset
                }
                        .collectLatest { (index, offset) ->
                                lineNumberListState.scrollToItem(index, offset)
                        }
        }

        Box(modifier = modifier.background(theme.background)) {
                Row(modifier = Modifier.fillMaxHeight()) {
                        // ---- 行号栏（虚拟化）----
                        LazyColumn(
                                state = lineNumberListState,
                                modifier =
                                        Modifier.width(lineNumberWidth)
                                                .fillMaxHeight()
                                                .background(theme.background)
                        ) {
                                itemsIndexed(items = lines, key = { index, _ -> "ln_$index" }) {
                                        index,
                                        _ ->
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

                        // ---- 编辑区（虚拟化 + 滚动条）----
                        LazyColumnScrollbar(
                                listState = contentListState,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                        ) {
                                LazyColumn(
                                        state = contentListState,
                                        modifier =
                                                Modifier.fillMaxHeight()
                                                        .then(
                                                                if (!state.isWordWrap)
                                                                        Modifier.horizontalScroll(
                                                                                horizontalScrollState
                                                                        )
                                                                else Modifier
                                                        )
                                ) {
                                itemsIndexed(
                                        items = lines,
                                        key = { index, _ -> "content_$index" }
                                ) { index, line ->
                                        val isEditing = index == state.cursorLine
                                        Box(
                                                modifier =
                                                        Modifier.fillMaxWidth()
                                                                .height(lineHeightDp)
                                                                .then(
                                                                        if (isEditing)
                                                                                Modifier.background(
                                                                                        theme.currentLineBackground
                                                                                )
                                                                        else Modifier
                                                                )
                                        ) {
                                                if (isEditing) {
                                                        EditorLine(
                                                                line = line,
                                                                cursorColumn = state.cursorColumn,
                                                                tabSize = state.tabSize,
                                                                fontSize = state.fontSize,
                                                                lineHeightSp =
                                                                        lineHeightDp.value.sp,
                                                                theme = theme,
                                                                highlightCache = highlightCache,
                                                                highlightVersion =
                                                                        state.highlightVersion,
                                                                lineIndex = index,
                                                                focusRequester = focusRequester,
                                                                onLineContentChange =
                                                                        onLineContentChange,
                                                                onCursorChange = onCursorChange,
                                                                selection = state.selection
                                                        )
                                                } else {
                                                        ReadOnlyLine(
                                                                line = line,
                                                                lineIndex = index,
                                                                fontSize = state.fontSize,
                                                                lineHeightSp =
                                                                        lineHeightDp.value.sp,
                                                                theme = theme,
                                                                highlightCache = highlightCache,
                                                                highlightVersion =
                                                                        state.highlightVersion,
                                                                isWordWrap = state.isWordWrap,
                                                                onCursorChange = onCursorChange,
                                                                selection = state.selection,
                                                                onSelectionStarted =
                                                                        onSelectionStarted,
                                                                onSelectionUpdated =
                                                                        onSelectionUpdated,
                                                                onSelectionCleared =
                                                                        onSelectionCleared
                                                        )
                                                }
                                        }
                                }
                        }
                        }
                }
        }
}

/** 只读行：显示语法高亮，点击时定位光标，长按开始选择。 */
@Composable
private fun ReadOnlyLine(
        line: String,
        lineIndex: Int,
        fontSize: Int,
        lineHeightSp: TextUnit,
        theme: EditorTheme,
        highlightCache: HighlightCache,
        highlightVersion: Int,
        isWordWrap: Boolean,
        onCursorChange: (line: Int, column: Int) -> Unit,
        selection: SelectionRange?,
        onSelectionStarted: (line: Int, col: Int) -> Unit,
        onSelectionUpdated: (line: Int, col: Int) -> Unit,
        onSelectionCleared: () -> Unit
) {
        val annotatedLine =
                remember(highlightVersion, lineIndex, line, theme, selection) {
                        val base = highlightCache.getAnnotatedLine(lineIndex, line, theme)
                        if (selection != null) {
                                val range = selection.getSelectedRangeInLine(lineIndex)
                                if (range != null) {
                                        // 在 base 上叠加选择背景色
                                        // 注意：getSelectedRangeInLine 返回闭区间，
                                        // 而 addStyle 的 end 为开区间，因此需要 +1
                                        buildAnnotatedString {
                                                append(base)
                                                val start = range.first.coerceIn(0, line.length)
                                                val end =
                                                        if (range.last >= line.length)
                                                                line.length
                                                        else range.last + 1
                                                if (end > start) {
                                                        addStyle(
                                                                SpanStyle(background =
                                                                        theme.selectionBackground
                                                                ),
                                                                start,
                                                                end
                                                        )
                                                }
                                        }
                                } else base
                        } else base
                }
        var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

        Text(
                text = annotatedLine,
                fontSize = fontSize.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = lineHeightSp,
                color = theme.foreground,
                softWrap = isWordWrap,
                onTextLayout = { layoutResult = it },
                modifier =
                        Modifier.fillMaxWidth().pointerInput(lineIndex) {
                                detectTapGestures(
                                        onTap = { offset ->
                                                val column =
                                                        layoutResult?.getOffsetForPosition(offset)
                                                                ?: 0
                                                if (selection != null) {
                                                        // 选择模式下点击其他行扩展选择范围
                                                        onSelectionUpdated(lineIndex, column)
                                                } else {
                                                        onCursorChange(lineIndex, column)
                                                }
                                        },
                                        onLongPress = { offset ->
                                                val column =
                                                        layoutResult?.getOffsetForPosition(offset)
                                                                ?: 0
                                                onSelectionStarted(lineIndex, column)
                                        }
                                )
                        }
        )
}

/** 编辑行：BasicTextField 单行编辑，叠加高亮层，Tab 键插入空格。 */
@Composable
private fun EditorLine(
        line: String,
        cursorColumn: Int,
        tabSize: Int,
        fontSize: Int,
        lineHeightSp: TextUnit,
        theme: EditorTheme,
        highlightCache: HighlightCache,
        highlightVersion: Int,
        lineIndex: Int,
        focusRequester: FocusRequester,
        onLineContentChange: (lineIndex: Int, newLineText: String) -> Unit,
        onCursorChange: (line: Int, column: Int) -> Unit,
        selection: SelectionRange?
) {
        val annotatedLine =
                remember(highlightVersion, lineIndex, line, theme, selection) {
                        val base = highlightCache.getAnnotatedLine(lineIndex, line, theme)
                        if (selection != null) {
                                val range = selection.getSelectedRangeInLine(lineIndex)
                                if (range != null) {
                                        // 在 base 上叠加选择背景色（逻辑同 ReadOnlyLine）
                                        buildAnnotatedString {
                                                append(base)
                                                val start = range.first.coerceIn(0, line.length)
                                                val end =
                                                        if (range.last >= line.length)
                                                                line.length
                                                        else range.last + 1
                                                if (end > start) {
                                                        addStyle(
                                                                SpanStyle(background =
                                                                        theme.selectionBackground
                                                                ),
                                                                start,
                                                                end
                                                        )
                                                }
                                        }
                                } else base
                        } else base
                }

        val textFieldValue =
                remember(line, cursorColumn) {
                        TextFieldValue(
                                text = line,
                                selection = TextRange(cursorColumn.coerceIn(0, line.length))
                        )
                }

        // EditorLine 进入组合时自动获取焦点（此时 BasicTextField 已绑定 focusRequester）
        LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

        BasicTextField(
                value = textFieldValue,
                onValueChange = { newValue ->
                        onLineContentChange(lineIndex, newValue.text)
                        onCursorChange(lineIndex, newValue.selection.start)
                },
                textStyle =
                        TextStyle(
                                color = Color.Transparent,
                                fontSize = fontSize.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = lineHeightSp
                        ),
                cursorBrush = SolidColor(theme.foreground),
                singleLine = true,
                decorationBox = { innerTextField ->
                        Box {
                                Text(
                                        text = annotatedLine,
                                        fontSize = fontSize.sp,
                                        fontFamily = FontFamily.Monospace,
                                        lineHeight = lineHeightSp,
                                        color = theme.foreground,
                                        softWrap = false
                                )
                                innerTextField()
                        }
                },
                modifier =
                        Modifier.fillMaxWidth().focusRequester(focusRequester).onPreviewKeyEvent {
                                keyEvent ->
                                if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.Tab
                                ) {
                                        val spaces = " ".repeat(tabSize)
                                        val cursorPos = cursorColumn.coerceIn(0, line.length)
                                        val newLine =
                                                line.substring(0, cursorPos) +
                                                        spaces +
                                                        line.substring(cursorPos)
                                        val newColumn = cursorPos + spaces.length
                                        onLineContentChange(lineIndex, newLine)
                                        onCursorChange(lineIndex, newColumn)
                                        true
                                } else {
                                        false
                                }
                        }
        )
}
