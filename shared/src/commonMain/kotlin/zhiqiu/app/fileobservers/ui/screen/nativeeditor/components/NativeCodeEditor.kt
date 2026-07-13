package zhiqiu.app.fileobservers.ui.screen.nativeeditor.components

import zhiqiu.app.fileobservers.ui.screen.nativeeditor.*

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

import androidx.compose.foundation.lazy.LazyListState
import fileobserverskm.shared.generated.resources.Res
import zhiqiu.app.fileobservers.ui.component.LazyColumnScrollbar
import fileobserverskm.shared.generated.resources.editor_translate
import org.jetbrains.compose.resources.stringResource

private val SELECTION_HANDLE_COLOR = Color(0xFF2196F3)

/** 正在拖拽的选区手柄：起点或终点。 */
private enum class DraggingHandle { None, Start, End }

/**
 * 虚拟化原生代码编辑器组件。 使用 LazyColumn 只渲染可见行，支持大文件流畅滚动。
 *
 * 能力：
 * - 行号栏与编辑区虚拟化，通过 snapshotFlow 单向同步滚动
 * - 当前编辑行用 BasicTextField 单行编辑，其它行用 Text 显示语法高亮
 * - 点击行右侧空白区定位到行末（FR-1）
 * - 编辑行叠加层与输入层 typography 一致，消除文本挤压（FR-2）
 * - 非换行模式下右侧留白可滚动（FR-4）
 * - 长按起选 + 跨行拖拽扩展 + 选择手柄（FR-5）
 * - 双指捏合缩放字号（FR-6）
 * - 只读模式：全部按只读渲染，可查看/选中/复制（FR-8）
 *
 * @param state 编辑器状态
 * @param onLineContentChange 单行内容变更回调（行索引, 新文本）
 * @param onCursorChange 光标位置变更回调（行, 列）
 * @param onSelectionStarted/onSelectionUpdated/onSelectionCleared 选区回调
 * @param onFontSizeChanged 字号变更回调（捏合缩放时触发）
 * @param highlightCache 行级高亮缓存
 * @param theme 编辑器主题
 * @param modifier 外部修饰
 */
@Composable
fun NativeCodeEditor(
        state: NativeEditorState,
        onLineContentChange: (lineIndex: Int, newLineText: String) -> Unit,
        onCursorChange: (line: Int, column: Int) -> Unit,
        onEnterKey: (line: Int, column: Int) -> Unit = { _, _ -> },
        onSelectionStarted: (line: Int, col: Int) -> Unit,
        onSelectionUpdated: (line: Int, col: Int) -> Unit,
        onSelectWord: (line: Int, col: Int) -> Unit = { _, _ -> },
        onSelectionHandleDragged:
                (anchorLine: Int, anchorCol: Int, dragLine: Int, dragCol: Int) -> Unit =
                { _, _, _, _ -> },
        onSelectionCleared: () -> Unit,
                        onFontSizeChanged: (size: Int) -> Unit,
                        onCopy: () -> Unit = {},
                        onCut: () -> Unit = {},
                        onPaste: () -> Unit = {},
                        onPasteText: (String) -> Unit = {},
                        onSelectAll: () -> Unit = {},
                        onTranslate: () -> Unit = {},
                        highlightCache: HighlightCache,
        theme: EditorTheme = if (isDarkTheme()) EditorTheme.dark() else EditorTheme.light(),
        modifier: Modifier = Modifier
) {
        val density = LocalDensity.current
        val lineHeightPx = with(density) { state.fontSize.sp.toPx() } * 1.5f
        val lineHeightDp = with(density) { lineHeightPx.toDp() }

        val lineNumberListState = rememberLazyListState()
        val contentListState = rememberLazyListState()
        val horizontalScrollState = rememberScrollState()
        val focusRequester = remember { FocusRequester() }
        val scope = rememberCoroutineScope()
        // 焦点请求计数器：仅在用户点击编辑器时 +1，由下方 LaunchedEffect 在组合完成后请求焦点。
        // 这样进入页面不会自动弹起软键盘，而点击时焦点节点（InputLayer）已挂载，能可靠唤起输入法。
        var focusRequestTick by remember { mutableStateOf(0) }

        // 有选区时冻结 InputLayer 所在行/列：拖动手柄或扩选会频繁改 cursorLine，
        // 若 InputLayer 跟随跳行会导致整页布局抖动（选区高亮闪烁）。
        var inputLayerLine by remember { mutableStateOf(state.cursorLine) }
        var inputLayerColumn by remember { mutableStateOf(state.cursorColumn) }
        if (state.selection == null) {
                inputLayerLine = state.cursorLine
                inputLayerColumn = state.cursorColumn
        }

        // 单一持久输入层：始终渲染同一个 BasicTextField 实例（不随当前行切换卸载），
        // 因此换行/滚动/重组都不会丢失软键盘焦点。其垂直位置跟随当前行、水平位置跟随横向滚动。
        val currentLineTopY =
                remember {
                        derivedStateOf {
                                val anchorLine =
                                        if (state.selection == null) state.cursorLine
                                        else inputLayerLine
                                val firstIndex = contentListState.firstVisibleItemIndex
                                val firstOffset = contentListState.firstVisibleItemScrollOffset
                                val top0 = -firstOffset.toFloat()
                                top0 + (anchorLine - firstIndex) * lineHeightPx
                        }
                }
        val inputLayerOffsetX =
                remember { derivedStateOf { -horizontalScrollState.value.toFloat() } }

        val lines = remember(state.content, state.highlightVersion) { state.content.getLines() }
        val lineCount = lines.size
        val digitCount = lineCount.toString().length
        val lineNumberWidth = (digitCount * 10).dp + 16.dp

        // 可见行的文字布局结果，供选区定位与手柄绘制使用（普通 map，避免每次布局触发重组）
        val lineLayouts = remember { mutableMapOf<Int, TextLayoutResult>() }
        // 选区进行中（用于临时禁用滚动，避免与拖拽选择冲突）
        var isSelecting by remember { mutableStateOf(false) }
        // 拖拽手柄进行中：期间挂起「光标跟随滚屏」，避免滚屏↔坐标映射的正反馈导致手柄上下闪动
        var isHandleDragging by remember { mutableStateOf(false) }
        // 拖动手柄/手指扩选时的本地选区预览，避免等 ViewModel 回写后再画高亮导致双帧对跳
        var dragPreviewSelection by remember { mutableStateOf<SelectionRange?>(null) }
        val displaySelection = dragPreviewSelection ?: state.selection
        // pointerInput 块生命周期内读取最新选区，避免闭包陈旧导致「有菜单却拖不动」
        val latestHasSelection by rememberUpdatedState(state.selection != null)
        val latestSelection by rememberUpdatedState(state.selection)
        val latestOnCursorChange by rememberUpdatedState(onCursorChange)
        val latestOnSelectionUpdated by rememberUpdatedState(onSelectionUpdated)
        val currentFontSize by rememberUpdatedState(state.fontSize)
        val latestHScroll by
                rememberUpdatedState(
                        if (state.isWordWrap) 0f else horizontalScrollState.value.toFloat()
                )
        val rightGutter = state.rightGutterDp.dp

        // 光标行变化时只在光标行不在视口内时才滚动，避免点击视口内的行导致视口跳动；
        // 手指拖选 / 拖手柄期间完全跳过，避免「扩选改 cursor → 滚屏 → 坐标跳动」闪烁
        LaunchedEffect(state.cursorLine, isHandleDragging, isSelecting) {
                if (isHandleDragging || isSelecting) return@LaunchedEffect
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

        val keyboardController = LocalSoftwareKeyboardController.current

        // 点击编辑器时才唤起软键盘：requestFocus() 覆盖「焦点丢失」（重新获焦），
        // keyboardController?.show() 覆盖「焦点还在、IME 被收起」（重新唤起）；均空安全。
        LaunchedEffect(focusRequestTick) {
                if (focusRequestTick > 0) {
                        runCatching { focusRequester.requestFocus() }
                        runCatching { keyboardController?.show() }
                }
        }

        Box(modifier = modifier.background(theme.background)) {
                Row(modifier = Modifier.fillMaxHeight()) {
                        // ---- 行号栏（虚拟化）：禁止独立滚动，只跟随编辑区 ----
                        LazyColumn(
                                state = lineNumberListState,
                                userScrollEnabled = false,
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
                                                        fontFamily = editorFont,
                                                        lineHeight = lineHeightDp.value.sp,
                                                        textAlign = TextAlign.End,
                                                        modifier = Modifier.fillMaxWidth()
                                                )
                                        }
                                }
                        }

                        // ---- 编辑区（缩放外层 + 虚拟化 + 滚动条 + 选区覆盖层）----
                        Box(
                                modifier =
                                        Modifier.weight(1f)
                                                .fillMaxHeight()
                                                .testTag("editor-content")
                                                .pointerInput(Unit) {
                                                        // 双指捏合缩放：两指时按距离比例调整字号，添加 20px 阈值避免误触
                                                        awaitPointerEventScope {
                                                                var prevDist = 0f
                                                                var initialPinchDistance = 0f
                                                                var thresholdPassed = false
                                                                while (true) {
                                                                        val event = awaitPointerEvent()
                                                                        val pressed =
                                                                                event.changes.filter {
                                                                                        it.pressed
                                                                                }
                                                                        if (pressed.size >= 2) {
                                                                                val d =
                                                                                        hypot(
                                                                                                pressed[0]
                                                                                                        .position
                                                                                                        .x -
                                                                                                        pressed[1]
                                                                                                                .position
                                                                                                                .x,
                                                                                                pressed[0]
                                                                                                        .position
                                                                                                        .y -
                                                                                                        pressed[1]
                                                                                                                .position
                                                                                                                .y
                                                                                        )
                                                                                // 记录初始双指距离
                                                                                if (initialPinchDistance == 0f) {
                                                                                        initialPinchDistance = d
                                                                                }
                                                                                // 计算距离变化量
                                                                                val delta = kotlin.math.abs(d - initialPinchDistance)
                                                                                // 只有超过 20px 阈值才触发缩放
                                                                                if (delta > 20f) {
                                                                                        thresholdPassed = true
                                                                                }
                                                                                // 只有超过阈值后才应用缩放
                                                                                if (thresholdPassed && prevDist > 0f && d > 0f) {
                                                                                        val ratio =
                                                                                                d / prevDist
                                                                                        val newSize =
                                                                                                (currentFontSize *
                                                                                                        ratio)
                                                                                                        .toInt()
                                                                                                        .coerceIn(
                                                                                                                8,
                                                                                                                48
                                                                                                        )
                                                                                        if (newSize !=
                                                                                                currentFontSize
                                                                                        ) {
                                                                                                onFontSizeChanged(
                                                                                                        newSize
                                                                                                )
                                                                                        }
                                                                                }
                                                                                prevDist = d
                                                                                pressed.forEach {
                                                                                        it.consume()
                                                                                }
                                                                        } else {
                                                                                prevDist = 0f
                                                                                initialPinchDistance = 0f
                                                                                thresholdPassed = false
                                                                        }
                                                                }
                                                        }
                                                }
                        ) {
                                BoxWithConstraints(modifier = Modifier.fillMaxHeight()) {
                                        val viewportWidth = maxWidth
                                        // 非换行模式下加入右侧留白，使视图可向右滚动超过代码宽度
                                        val contentWidth =
                                                if (state.isWordWrap) {
                                                        viewportWidth
                                                } else {
                                                        viewportWidth + rightGutter
                                                }

                                        LazyColumnScrollbar(
                                                listState = contentListState,
                                                autoHide = true,
                                        ) {
                                                LazyColumn(
                                                        state = contentListState,
                                                        userScrollEnabled = !isSelecting,
                                                        modifier =
                                                                Modifier.fillMaxHeight()
                                                                        .then(
                                                                                if (!state.isWordWrap)
                                                                                        Modifier.horizontalScroll(
                                                                                                horizontalScrollState,
                                                                                                enabled =
                                                                                                        !isSelecting
                                                                                        )
                                                                                else Modifier
                                                                        )
                                                                        .pointerInput(
                                                                                state.isReadOnly
                                                                        ) {
                                                                                // 长按起选 + 拖拽扩展（用计时协程处理静止长按）
                                                                                awaitPointerEventScope {
                                                                                        var downPos: Offset? =
                                                                                                null
                                                                                        var movedDuringPress =
                                                                                                false
                                                                                        var downRegistered =
                                                                                                false
                        var selectionStarted =
                                false
                        // 起选所在行：横滑时在该行上下留一点容差，避免轻微抖 Y 就扩到邻行
                        var selectionHomeLine = -1
                        var lastSelectUpdate = 0L
                        while (true) {
                                                                                                val event =
                                                                                                        awaitPointerEvent()
                                                                                                val pressedChanges =
                                                                                                        event.changes.filter {
                                                                                                                it.pressed
                                                                                                        }
                                                                                                if (pressedChanges.isEmpty()) {
                                                                                                        if (isSelecting) {
                                                                                                                dragPreviewSelection
                                                                                                                        ?.normalize()
                                                                                                                        ?.let { n ->
                                                                                                                                if (n.isNotEmpty()) {
                                                                                                                                        latestOnSelectionUpdated(
                                                                                                                                                n.endLine,
                                                                                                                                                n.endCol
                                                                                                                                        )
                                                                                                                                        latestOnCursorChange(
                                                                                                                                                n.endLine,
                                                                                                                                                n.endCol
                                                                                                                                        )
                                                                                                                                }
                                                                                                                        }
                                                                                                                dragPreviewSelection = null
                                                                                                        }
                                                                                                        isSelecting =
                                                                                                                false
                                                                                                        selectionStarted =
                                                                                                                false
                                                                                                        downRegistered =
                                                                                                                false
                                                                                                        downPos =
                                                                                                                null
                                                                                                        movedDuringPress =
                                                                                                                false
                                                                                                        selectionHomeLine = -1
                                                                                                        continue
                                                                                                }
                                // 多指意图为捏合缩放：取消任何进行中的选择/长按计时与拖拽选区，
                                // 避免被误判为改动光标或选区
                                if (pressedChanges.size >= 2) {
                                        downRegistered = false
                                        selectionStarted = false
                                        isSelecting = false
                                        selectionHomeLine = -1
                                        continue
                                }
                                                                                                val pos =
                                                                                                        pressedChanges
                                                                                                                .first()
                                                                                                                .position
                                                                                                if (!downRegistered) {
                                                                                                        downRegistered =
                                                                                                                true
                                                                                                        downPos = pos
                                                                                                        movedDuringPress =
                                                                                                                false
                                                                                                        selectionStarted =
                                                                                                                false
                                                                                                        scope.launch {
                                                                                                                delay(350)
                                                                                                                if (downRegistered &&
                                                                                                                        !movedDuringPress &&
                                                                                                                        !selectionStarted
                                                                                                                ) {
                                                                                                                        val origin = downPos ?: return@launch
                                                                                                                        val (
                                                                                                                                line,
                                                                                                                                col) =
                                                                                                                                mapToLineCol(
                                                                                                                                        Offset(
                                                                                                                                                origin.x +
                                                                                                                                                        latestHScroll,
                                                                                                                                                origin.y
                                                                                                                                        ),
                                                                                                                                        lines,
                                                                                                                                        lineLayouts,
                                                                                                                                        contentListState,
                                                                                                                                        lineHeightPx
                                                                                                                                )
                                                                                                        isSelecting = true
                                                                                                        selectionStarted = true
                                                                                                        selectionHomeLine = line
                                                                                                        onSelectWord(
                                                                                                                line,
                                                                                                                col
                                                                                                        )
                                                                                                                }
                                                                                                        }
                                                                                                } else {
                                                                                                        val dist =
                                                                                                                downPos
                                                                                                                        ?.let {
                                                                                                                                hypot(
                                                                                                                                        pos.x -
                                                                                                                                                it.x,
                                                                                                                                        pos.y -
                                                                                                                                                it.y
                                                                                                                                )
                                                                                                                        } ?: 0f
                                                                                                        if (dist > 10f) {
                                                                                                                movedDuringPress =
                                                                                                                        true
                                                                                                        }
                                        if (!selectionStarted &&
                                                        movedDuringPress &&
                                                        latestHasSelection
                                        ) {
                                                isSelecting = true
                                                selectionStarted = true
                                                selectionHomeLine =
                                                        mapToLineCol(
                                                                        Offset(
                                                                                pos.x + latestHScroll,
                                                                                pos.y
                                                                        ),
                                                                        lines,
                                                                        lineLayouts,
                                                                        contentListState,
                                                                        lineHeightPx
                                                                )
                                                                .first
                                        }
                                        if (isSelecting) {
                                                val now = pressedChanges.first().uptimeMillis
                                                if (now - lastSelectUpdate >= 16L) {
                                                        lastSelectUpdate = now
                                                        val contentPos =
                                                                Offset(
                                                                        pos.x + latestHScroll,
                                                                        pos.y
                                                                )
                                                        val (rawLine, _) =
                                                                mapToLineCol(
                                                                        contentPos,
                                                                        lines,
                                                                        lineLayouts,
                                                                        contentListState,
                                                                        lineHeightPx
                                                                )
                                                        val firstIndex =
                                                                contentListState.firstVisibleItemIndex
                                                        val firstOffset =
                                                                contentListState
                                                                        .firstVisibleItemScrollOffset
                                                        val homeTop =
                                                                if (selectionHomeLine >= 0) {
                                                                        -firstOffset.toFloat() +
                                                                                (selectionHomeLine -
                                                                                        firstIndex) *
                                                                                        lineHeightPx
                                                                } else 0f
                                                        val line =
                                                                preferHomeLineIfNear(
                                                                        rawLine = rawLine,
                                                                        homeLine = selectionHomeLine,
                                                                        pointerYInViewport = pos.y,
                                                                        homeLineTopY = homeTop,
                                                                        lineHeightPx = lineHeightPx,
                                                                        lastIndex = lines.lastIndex
                                                                )
                                                        val col =
                                                                mapColOnLine(
                                                                        contentPos.x,
                                                                        line,
                                                                        lines,
                                                                        lineLayouts,
                                                                        lineHeightPx
                                                                )
                                                        latestSelection?.normalize()?.let { anchor ->
                                                                dragPreviewSelection =
                                                                        SelectionRange(
                                                                                        anchor.startLine,
                                                                                        anchor.startCol,
                                                                                        line,
                                                                                        col
                                                                                )
                                                                                .normalize()
                                                        }
                                                }
                                                event.changes.forEach {
                                                        it.consume()
                                                }
                                        }
                                                                                                }
                                                                                        }
                                                                                }
                                                                        }
                                                ) {
                                                        itemsIndexed(
                                                                items = lines,
                                                                key = { index, _ -> "content_$index" }
                                                        ) { index, line ->
                                                                val isCurrentLine =
                                                                        state.selection == null &&
                                                                                index == state.cursorLine
                                                                Box(
                                                                        modifier =
                                                                                Modifier.width(contentWidth)
                                                                                        .height(lineHeightDp)
                                                                                        .then(
                                                                                                if (isCurrentLine)
                                                                                                        Modifier.background(
                                                                                                                theme.currentLineBackground
                                                                                                        )
                                                                                                else Modifier
                                                                                        )
                                                                ) {
                                                                        // 所有行统一用 ReadOnlyLine 渲染高亮文本（含当前行）。
                                                                        // 当前行上方的可编辑输入由常驻 InputLayer 叠加提供，避免逐行挂载 BasicTextField 导致的焦点丢失。
                                                                        ReadOnlyLine(
                                                                                line = line,
                                                                                lineIndex = index,
                                                                                fontSize = state.fontSize,
                                                                                lineHeightSp =
                                                                                        lineHeightDp.value.sp,
                                                                                theme = theme,
                                                                                highlightCache =
                                                                                        highlightCache,
                                                                                highlightVersion =
                                                                                        state.highlightVersion,
                                                                                isWordWrap = state.isWordWrap,
                                                                                isReadOnly = state.isReadOnly,
                                                                                onCursorChange = onCursorChange,
                onRequestEditFocus = {
                        // 仅标记需要请求焦点，由父级 LaunchedEffect(focusRequestTick) 在组合完成后执行，
                        // 保证 InputLayer 已挂载，既能可靠唤起软键盘，又不会在首次进入页面时自动弹起。
                        focusRequestTick++
                },
                                                                                selection = displaySelection,
                                                                                onSelectionStarted =
                                                                                        onSelectionStarted,
                                                                                onSelectionUpdated =
                                                                                        onSelectionUpdated,
                                                                                onSelectionCleared =
                                                                                        onSelectionCleared,
                                                                                onSelectWord = onSelectWord,
                                                                                onLayout = { lr ->
                                                                                        lineLayouts[index] = lr
                                                                                },
                                                                                lineLayouts = lineLayouts
                                                                        )
                                                                }
                                                        }
                                                }
                                        }

                                                // 单一持久输入层：常驻叠加在当前行之上。实例不随当前行切换而卸载，
                                // 换行/滚动/重组只移动其位置，因此软键盘焦点零丢失。
                                // 有选区时仅隐藏输入层（保持挂载以保留键盘焦点），避免拖选时 InputLayer 跟着光标跳行造成闪烁。
                                if (!state.isReadOnly) {
                                        InputLayer(
                                                line =
                                                        lines.getOrNull(
                                                                if (state.selection == null) state.cursorLine
                                                                else inputLayerLine
                                                        ) ?: "",
                                                cursorColumn =
                                                        if (state.selection == null) state.cursorColumn
                                                        else inputLayerColumn,
                                                lineIndex =
                                                        if (state.selection == null) state.cursorLine
                                                        else inputLayerLine,
                                                tabSize = state.tabSize,
                                                fontSize = state.fontSize,
                                                lineHeightSp = lineHeightDp.value.sp,
                                                theme = theme,
                                                focusRequester = focusRequester,
                                                acceptInput = state.selection == null,
                                                onLineContentChange = onLineContentChange,
                                                onCursorChange = onCursorChange,
                                                onEnterKey = onEnterKey,
                                                onPasteText = onPasteText,
                                                modifier =
                                                        Modifier                                                                .offset {
                                                                        IntOffset(
                                                                                inputLayerOffsetX.value
                                                                                        .roundToInt(),
                                                                                currentLineTopY.value
                                                                                        .roundToInt()
                                                                        )
                                                                }
                                                                .width(contentWidth)
                                                                .height(lineHeightDp)
                                                                .alpha(
                                                                        if (state.selection == null) 1f
                                                                        else 0f
                                                                )
                                        )
                                }

                                // 可拖拽水滴手柄图层（最上层）：Android 风格插入游标 + 选区双手柄
                                // 手指拖选过程中隐藏手柄，避免错误坐标下手柄乱跳；松手后再显示
                                HandleLayer(
                                        selection = displaySelection,
                                        cursorLine = state.cursorLine,
                                        cursorColumn = state.cursorColumn,
                                        isReadOnly = state.isReadOnly,
                                        handlesVisible = !isSelecting,
                                        lines = lines,
                                        lineLayouts = lineLayouts,
                                        contentListState = contentListState,
                                        lineHeightPx = lineHeightPx,
                                        fontSize = state.fontSize,
                                        theme = theme,
                                        horizontalScrollOffset =
                                                if (state.isWordWrap) 0f
                                                else horizontalScrollState.value.toFloat(),
                                        onCursorChange = onCursorChange,
                                        onSelectionHandleDragged = onSelectionHandleDragged,
                                        onHandleDragActiveChange = { active ->
                                                isHandleDragging = active
                                        },
                                        onDragSelectionPreview = { dragPreviewSelection = it },
                                        modifier = Modifier.fillMaxSize()
                                )

                        // 松手后用系统 TextToolbar（Android 浮动选中菜单）；拖选/拖手柄期间隐藏
                        SystemSelectionToolbar(
                                selection = state.selection,
                                visible = state.selection != null && !isSelecting && !isHandleDragging,
                                lines = lines,
                                lineLayouts = lineLayouts,
                                contentListState = contentListState,
                                lineHeightPx = lineHeightPx,
                                horizontalScrollOffset =
                                        if (state.isWordWrap) 0f
                                        else horizontalScrollState.value.toFloat(),
                                isReadOnly = state.isReadOnly,
                                onCopy = onCopy,
                                onCut = onCut,
                                onPaste = onPaste,
                                onSelectAll = onSelectAll,
                                onTranslate = onTranslate,
                                modifier = Modifier.fillMaxSize()
                        )
                        }
                        }
                }
        }
}

/** 将内容区局部坐标映射到 (行, 列)。优先使用可见行的 TextLayoutResult 精确映射，否则用等宽字符宽度估算。 */
private fun mapToLineCol(
        pos: Offset,
        lines: List<String>,
        lineLayouts: Map<Int, TextLayoutResult>,
        contentListState: androidx.compose.foundation.lazy.LazyListState,
        lineHeightPx: Float
): Pair<Int, Int> {
        val firstIndex = contentListState.firstVisibleItemIndex
        val firstOffset = contentListState.firstVisibleItemScrollOffset
        val lineIndex =
                (firstIndex + ((pos.y + firstOffset) / lineHeightPx).toInt())
                        .coerceIn(0, lines.lastIndex.coerceAtLeast(0))
        return lineIndex to mapColOnLine(pos.x, lineIndex, lines, lineLayouts, lineHeightPx)
}

/** 在指定行上仅按 X 映射列（横滑锁行时用，忽略手指 Y 落在邻行）。 */
private fun mapColOnLine(
        contentX: Float,
        lineIndex: Int,
        lines: List<String>,
        lineLayouts: Map<Int, TextLayoutResult>,
        lineHeightPx: Float
): Int {
        val line = lines.getOrNull(lineIndex) ?: return 0
        val lr = lineLayouts[lineIndex]
        return if (lr != null) {
                val local =
                        Offset(
                                x = contentX.coerceAtLeast(0f),
                                y = (lr.size.height / 2f).coerceAtLeast(0f)
                        )
                lr.getOffsetForPosition(local).coerceIn(0, line.length)
        } else {
                val cw = computeCharWidth(lineLayouts) ?: (lineHeightPx * 0.6f)
                ((contentX / cw).toInt()).coerceIn(0, line.length)
        }
}

/** 从任一可见行布局估算等宽字符宽度。 */
private fun computeCharWidth(lineLayouts: Map<Int, TextLayoutResult>): Float? {
        for (lr in lineLayouts.values) {
                val len = lr.layoutInput.text.length
                if (len > 0) {
                        val w = lr.getLineRight(0) - lr.getLineLeft(0)
                        if (w > 0f) return w / len
                }
        }
        return null
}

/** 只读行：显示语法高亮，点击定位光标（超右边界定位行末），长按起选逻辑在内容区统一处理。 */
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
        isReadOnly: Boolean,
        onCursorChange: (line: Int, column: Int) -> Unit,
        onRequestEditFocus: () -> Unit,
        selection: SelectionRange?,
        onSelectionStarted: (line: Int, col: Int) -> Unit,
        onSelectionUpdated: (line: Int, col: Int) -> Unit,
        onSelectionCleared: () -> Unit,
        onSelectWord: (line: Int, col: Int) -> Unit,
        lineLayouts: Map<Int, TextLayoutResult>,
        onLayout: (TextLayoutResult) -> Unit
) {
        // base 高亮不依赖 selection：拖动选区时未选中行不会重建整行高亮
        val baseAnnotated =
                remember(highlightVersion, lineIndex, line, theme) {
                        highlightCache.getAnnotatedLine(lineIndex, line, theme)
                }
        // 仅当选区覆盖本行时叠加轻量背景，否则直接复用 base（引用相等，不重建）
        val lineSelectionRange = selection?.getSelectedRangeInLine(lineIndex)
        val annotatedLine =
                remember(baseAnnotated, lineSelectionRange, theme.selectionBackground) {
                        val range = lineSelectionRange
                        if (range != null) {
                                // getSelectedRangeInLine 返回闭区间，addStyle 的 end 为开区间，需 +1
                                val start = range.first.coerceIn(0, line.length)
                                val end =
                                        if (range.last >= line.length) {
                                                line.length
                                        } else {
                                                range.last + 1
                                        }
                                if (end > start) {
                                        buildAnnotatedString {
                                                append(baseAnnotated)
                                                addStyle(
                                                        androidx.compose.ui.text.SpanStyle(
                                                                background = theme.selectionBackground
                                                        ),
                                                        start,
                                                        end
                                                )
                                        }
                                } else {
                                        baseAnnotated
                                }
                        } else {
                                baseAnnotated
                        }
                }

        Text(
                text = annotatedLine,
                fontSize = fontSize.sp,
                fontFamily = editorFont,
                lineHeight = lineHeightSp,
                color = theme.foreground,
                softWrap = isWordWrap,
                overflow = TextOverflow.Clip,
                onTextLayout = onLayout,
                modifier =
                        Modifier.fillMaxWidth().pointerInput(lineIndex, selection != null) {
                                detectTapGestures(
                                        onDoubleTap = { offset ->
                                                // VS Code 风格双击选词：以点击位置为锚点选中同类连续字符段
                                                val lr = lineLayouts[lineIndex]
                                                val lineRight = lr?.getLineRight(0) ?: 0f
                                                val column =
                                                        if (offset.x > lineRight + 4f) {
                                                                line.length
                                                        } else {
                                                                lr?.getOffsetForPosition(offset) ?: 0
                                                        }
                                                onSelectWord(lineIndex, column)
                                                if (!isReadOnly) onRequestEditFocus()
                                        },
                                        onTap = { offset ->
                                                val lr = lineLayouts[lineIndex]
                                                val lineRight = lr?.getLineRight(0) ?: 0f
                                                // 点击文本右侧空白区：定位到行末（FR-1）
                                                val column =
                                                        if (offset.x > lineRight + 4f) {
                                                                line.length
                                                        } else {
                                                                lr?.getOffsetForPosition(offset) ?: 0
                                                        }
                                                if (selection != null) {
                                                        // 点按收起选区并定位光标（Android 习惯）
                                                        onSelectionCleared()
                                                        onCursorChange(lineIndex, column)
                                                } else {
                                                        onCursorChange(lineIndex, column)
                                                }
                                                // 编辑模式下点击行：请求焦点弹出输入法；只读模式仅移动光标
                                                if (!isReadOnly) onRequestEditFocus()
                                        }
                                )
                        }
        )
}

/**
 * 单一持久输入层：常驻的 BasicTextField，叠加在当前行之上（由父组件用 offset 定位）。
 *
 * 关键设计：本组件实例在编辑会话期间「永不卸载」，只是随当前行/滚动移动位置，
 * 因此换行、移动光标、滚动、重组都不会让它失去软键盘焦点（彻底消除逐行挂载导致的键盘丢失/抖动）。
 *
 * 崩溃修复（V3）：使用 [rememberTextFieldState] / `BasicTextField(state=)`，
 * 不再走 Android 上已知会在 IME 输入时崩的 `BasicTextField(TextFieldValue)` + PartialGapBuffer 路径。
 *
 * - 文本以透明色渲染，实际高亮文本由背后的 ReadOnlyLine 显示，本层只负责光标与输入。
 * - 回车：snapshotFlow 检测到 `\n` 后转交 onEnterKey（由 ViewModel 负责拆行与光标下移）。
 * - IME：配置文本键盘 + 回车不收键盘（回车=换行），代码输入体验更自然。
 */
@Composable
private fun InputLayer(
        line: String,
        cursorColumn: Int,
        lineIndex: Int,
        tabSize: Int,
        fontSize: Int,
        lineHeightSp: TextUnit,
        theme: EditorTheme,
        focusRequester: FocusRequester,
        acceptInput: Boolean = true,
        onLineContentChange: (lineIndex: Int, newLineText: String) -> Unit,
        onCursorChange: (line: Int, column: Int) -> Unit,
        onEnterKey: (line: Int, column: Int) -> Unit,
        onPasteText: (String) -> Unit = {},
        modifier: Modifier = Modifier
) {
        val initialCol = cursorColumn.coerceIn(0, line.length)
        val textFieldState =
                rememberTextFieldState(
                        initialText = line,
                        initialSelection = TextRange(initialCol)
                )

        val currentLine by rememberUpdatedState(line)
        val currentCol by rememberUpdatedState(cursorColumn)
        val currentLineIndex by rememberUpdatedState(lineIndex)
        val acceptInputState by rememberUpdatedState(acceptInput)
        val latestOnLineContentChange by rememberUpdatedState(onLineContentChange)
        val latestOnCursorChange by rememberUpdatedState(onCursorChange)
        val latestOnEnterKey by rememberUpdatedState(onEnterKey)
        val latestOnPasteText by rememberUpdatedState(onPasteText)

        // 外部状态（行切换 / 撤销 / Enter 后换行）同步进 TextFieldState；仅文本不一致时覆盖，
        // 避免与 IME 组合态抢 selection。
        LaunchedEffect(line, cursorColumn) {
                if (textFieldState.text.toString() != line) {
                        val col = cursorColumn.coerceIn(0, line.length)
                        textFieldState.edit {
                                replace(0, length, line)
                                placeCursorBeforeCharAt(col)
                        }
                }
        }

        // 观察用户输入；与外部 line/cursor 一致时跳过，避免 sync→notify 回环。
        LaunchedEffect(textFieldState) {
                snapshotFlow { textFieldState.text.toString() to textFieldState.selection }
                        .distinctUntilChanged()
                        .collect { (newText, selection) ->
                                if (!acceptInputState) return@collect
                                val nlIndex = newText.indexOf('\n')
                                if (nlIndex >= 0) {
                                        val col = currentCol.coerceIn(0, currentLine.length)
                                        val before = currentLine.substring(0, col)
                                        val after = currentLine.substring(col)
                                        val isSingleEnter =
                                                newText.count { it == '\n' } == 1 &&
                                                        newText == before + "\n" + after
                                        if (isSingleEnter) {
                                                latestOnEnterKey(currentLineIndex, nlIndex)
                                                val left = newText.substring(0, nlIndex)
                                                if (textFieldState.text.toString() != left) {
                                                        textFieldState.edit {
                                                                replace(0, length, left)
                                                                placeCursorBeforeCharAt(
                                                                        nlIndex.coerceIn(0, left.length)
                                                                )
                                                        }
                                                }
                                                return@collect
                                        }
                                        if (newText.startsWith(before) &&
                                                        newText.endsWith(after) &&
                                                        newText.length > before.length + after.length
                                        ) {
                                                val pasted =
                                                        newText.removePrefix(before).removeSuffix(after)
                                                if (pasted.contains('\n')) {
                                                        latestOnPasteText(pasted)
                                                        textFieldState.edit {
                                                                replace(0, length, currentLine)
                                                                placeCursorBeforeCharAt(col)
                                                        }
                                                        return@collect
                                                }
                                        }
                                        latestOnEnterKey(currentLineIndex, nlIndex)
                                        val left = newText.substring(0, nlIndex)
                                        if (textFieldState.text.toString() != left) {
                                                textFieldState.edit {
                                                        replace(0, length, left)
                                                        placeCursorBeforeCharAt(
                                                                nlIndex.coerceIn(0, left.length)
                                                        )
                                                }
                                        }
                                        return@collect
                                }
                                if (newText == currentLine &&
                                                selection.start == currentCol &&
                                                selection.collapsed
                                ) {
                                        return@collect
                                }
                                if (newText != currentLine) {
                                        latestOnLineContentChange(currentLineIndex, newText)
                                }
                                // 插入符取 selection 末端（折叠时 start==end），避免部分 IME
                                // 上报区间时用 start 导致光标落在刚输入字符前面
                                val caretCol =
                                        if (selection.collapsed) selection.start else selection.max
                                if (caretCol != currentCol || !selection.collapsed) {
                                        latestOnCursorChange(currentLineIndex, caretCol)
                                }
                        }
        }

        BasicTextField(
                state = textFieldState,
                textStyle =
                        TextStyle(
                                color = Color.Transparent,
                                fontSize = fontSize.sp,
                                fontFamily = editorFont,
                                lineHeight = lineHeightSp
                        ),
                cursorBrush = SolidColor(Color.Transparent),
                // MultiLine(1,1)：允许 IME 短暂写入 `\n` 以便检测回车；视觉仍限制单行高度
                lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 1, maxHeightInLines = 1),
                keyboardOptions =
                        KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.None
                        ),
                modifier =
                        modifier
                                .testTag("editor-basictextfield")
                                .focusRequester(focusRequester)
                                .onPreviewKeyEvent { keyEvent ->
                                        if (keyEvent.type !=
                                                        androidx.compose.ui.input.key.KeyEventType
                                                                .KeyDown
                                        ) {
                                                return@onPreviewKeyEvent false
                                        }
                                        if (keyEvent.key == Key.Tab) {
                                                val spaces = " ".repeat(tabSize)
                                                textFieldState.edit {
                                                        val start = selection.min
                                                        val end = selection.max
                                                        replace(start, end, spaces)
                                                        placeCursorBeforeCharAt(
                                                                start + spaces.length
                                                        )
                                                }
                                                true
                                        } else {
                                                false
                                        }
                                }
        )
}

/**
 * 可拖拽手柄图层（Android 风格）：绘制在最上层，仅小手柄自身消费触摸，其余区域对触摸透明。
 *
 * - 有非折叠选区：选区起点、终点各一个手柄；拖拽任一端时对端锚点保持不动（拖拽开始时一次性捕获），
 *   越过锚点由 ViewModel 的 normalize 规整。
 * - 否则且非只读：光标处显示单个「插入手柄」+ 同列插入符，拖拽实时移动光标。
 * - 只读模式：光标处显示插入符（无拖拽手柄）。
 * 滚出视口（无对应行布局）的手柄/插入符不绘制。
 */
@OptIn(ExperimentalTextApi::class)
@Composable
private fun HandleLayer(
        selection: SelectionRange?,
        cursorLine: Int,
        cursorColumn: Int,
        isReadOnly: Boolean,
        handlesVisible: Boolean = true,
        lines: List<String>,
        lineLayouts: Map<Int, TextLayoutResult>,
        contentListState: androidx.compose.foundation.lazy.LazyListState,
        lineHeightPx: Float,
        fontSize: Int,
        theme: EditorTheme,
        horizontalScrollOffset: Float,
        onCursorChange: (line: Int, column: Int) -> Unit,
        onSelectionHandleDragged:
                (anchorLine: Int, anchorCol: Int, dragLine: Int, dragCol: Int) -> Unit,
        onHandleDragActiveChange: (Boolean) -> Unit = {},
        onDragSelectionPreview: (SelectionRange?) -> Unit = {},
        modifier: Modifier = Modifier
) {
        // 拖拽开始时一次性捕获的锚点（未被拖拽的一端）
        var anchor by remember { mutableStateOf(0 to 0) }
        // 正在拖拽的一端当前映射到的行列（原始坐标，不经 normalize 交换）
        var dragActiveEnd by remember { mutableStateOf(0 to 0) }
        var draggingWhich by remember { mutableStateOf(DraggingHandle.None) }
        // 拖拽进行中 + 指针在图层坐标系的 y，供边缘自动滚屏使用
        var dragging by remember { mutableStateOf(false) }
        var dragPointerY by remember { mutableStateOf<Float?>(null) }
        // 拖拽开始时冻结的布局快照，避免拖拽期间选区更新导致手柄位置闪烁
        var dragStartLayouts by remember { mutableStateOf<Map<Int, TextLayoutResult>>(emptyMap()) }


        // 行顶 Y：依赖滚动位置，仅在 Canvas 绘制 / offset 布局作用域内读取，
        // 因此滚动时只触发重绘/重布局，不触发本组件重组（避免每帧重组导致卡顿）
        fun lineTopY(line: Int): Float =
                -contentListState.firstVisibleItemScrollOffset.toFloat() +
                        (line - contentListState.firstVisibleItemIndex) * lineHeightPx
        // 拖拽期间使用冻结的布局快照，避免选区更新导致手柄位置闪烁
        fun effectiveLayouts(): Map<Int, TextLayoutResult> =
                if (dragging && dragStartLayouts.isNotEmpty()) dragStartLayouts else lineLayouts
        fun colX(line: Int, col: Int): Float {
                val textLen = lines.getOrNull(line)?.length ?: 0
                val fallbackCw =
                        computeCharWidth(effectiveLayouts()) ?: (lineHeightPx * 0.6f)
                val lr = effectiveLayouts()[line]
                // 无 layout 时也按字宽估算，避免手柄短暂消失造成闪烁
                if (lr == null) {
                        return col.coerceIn(0, textLen) * fallbackCw - horizontalScrollOffset
                }
                val layoutLen = lr.layoutInput.text.length
                val charW =
                        if (layoutLen > 0) {
                                val w = lr.getLineRight(0) - lr.getLineLeft(0)
                                if (w > 0f) w / layoutLen else fallbackCw
                        } else {
                                fallbackCw
                        }
                return runCatching {
                                caretXBeforeScroll(
                                        column = col,
                                        textLength = textLen,
                                        layoutLength = layoutLen,
                                        cursorRectLeft = { safe -> lr.getCursorRect(safe).left },
                                        charWidth = charW
                                ) - horizontalScrollOffset
                        }
                        .getOrDefault(col.coerceIn(0, textLen) * charW - horizontalScrollOffset)
        }
        fun mapDrag(pos: Offset): Pair<Int, Int> =
                mapToLineCol(
                        Offset(pos.x + horizontalScrollOffset, pos.y),
                        lines,
                        effectiveLayouts(),
                        contentListState,
                        lineHeightPx
                )

        fun beginDrag(anchorLine: Int, anchorCol: Int, which: DraggingHandle) {
                anchor = anchorLine to anchorCol
                draggingWhich = which
                dragActiveEnd =
                        selection?.normalize()?.let { s ->
                                when (which) {
                                        DraggingHandle.Start -> s.startLine to s.startCol
                                        DraggingHandle.End -> s.endLine to s.endCol
                                        DraggingHandle.None -> anchor
                                }
                        } ?: anchor
                dragging = true
                dragPointerY = null
                dragStartLayouts = lineLayouts.toMap()
                onHandleDragActiveChange(true)
        }
        fun endDrag() {
                val (aL, aC) = anchor
                val (dL, dC) = dragActiveEnd
                val wasSelectionDrag = draggingWhich != DraggingHandle.None
                if (wasSelectionDrag) {
                        onSelectionHandleDragged(aL, aC, dL, dC)
                }
                dragging = false
                draggingWhich = DraggingHandle.None
                dragPointerY = null
                dragStartLayouts = emptyMap()
                onDragSelectionPreview(null)
                onHandleDragActiveChange(false)
                if (wasSelectionDrag) {
                        SelectionRange(aL, aC, dL, dC).normalize().let { n ->
                                if (n.isNotEmpty()) {
                                        onCursorChange(n.endLine, n.endCol)
                                }
                        }
                } else {
                        onCursorChange(dL, dC)
                }
        }
        fun dispatchSelection(pos: Offset) {
                dragPointerY = pos.y
                val lc = mapDrag(pos)
                if (lc == dragActiveEnd) return
                dragActiveEnd = lc
                val preview =
                        SelectionRange(anchor.first, anchor.second, lc.first, lc.second).normalize()
                onDragSelectionPreview(preview)
        }
        fun dispatchCursor(pos: Offset) {
                dragPointerY = pos.y
                dragActiveEnd = mapDrag(pos)
        }

        // 边缘自动滚屏：拖拽到编辑区上下边缘外时连续滚屏，把选区延伸到屏外。
        // 拖拽期间「光标跟随滚屏」已挂起，这里是其唯一的滚屏来源，故不会与映射互相抖动。
        LaunchedEffect(dragging) {
                if (!dragging) return@LaunchedEffect
                while (true) {
                        delay(16)
                        val y = dragPointerY ?: continue
                        val info = contentListState.layoutInfo
                        val vpTop = info.viewportStartOffset.toFloat()
                        val vpBottom = info.viewportEndOffset.toFloat()
                        val margin = (vpBottom - vpTop) * 0.18f
                        val step = lineHeightPx * 0.5f
                        when {
                                y < vpTop + margin -> contentListState.dispatchRawDelta(-step)
                                y > vpBottom - margin -> contentListState.dispatchRawDelta(step)
                        }
                }
        }

        Box(
                modifier =
                        modifier
                                .testTag("editor-cursor")
                                .semantics {
                                        contentDescription = "editor-cursor-$cursorLine:$cursorColumn"
                                }
        ) {
                // 手指拖选中不画手柄，避免乱跳；松手后再显示
                if (!handlesVisible) return@Box

                val sel = selection?.normalize()
                val collapsed =
                        sel == null ||
                                (sel.startLine == sel.endLine && sel.startCol == sel.endCol)

                // 单一光标/手柄：以 colX 实时坐标为准，水珠与竖线画在同一套 Handle 里，
                // 不再另画 Canvas 插入符（避免「准光标 + 偏水珠」叠两层）。
                if (sel != null && !collapsed) {
                        fun handlePos(isStartHandle: Boolean): Pair<Int, Int> {
                                if (!dragging || draggingWhich == DraggingHandle.None) {
                                        return if (isStartHandle) {
                                                sel.startLine to sel.startCol
                                        } else {
                                                sel.endLine to sel.endCol
                                        }
                                }
                                return when (draggingWhich) {
                                        DraggingHandle.Start ->
                                                if (isStartHandle) dragActiveEnd else anchor
                                        DraggingHandle.End ->
                                                if (isStartHandle) anchor else dragActiveEnd
                                        DraggingHandle.None ->
                                                if (isStartHandle) {
                                                        sel.startLine to sel.startCol
                                                } else {
                                                        sel.endLine to sel.endCol
                                                }
                                }
                        }
                        val (startLine, startCol) = handlePos(isStartHandle = true)
                        val (endLine, endCol) = handlePos(isStartHandle = false)
                        DraggableHandle(
                                hotspotXProvider = { colX(startLine, startCol) },
                                lineTopProvider = { lineTopY(startLine) },
                                lineHeightPx = lineHeightPx,
                                onDragStart = {
                                        beginDrag(sel.endLine, sel.endCol, DraggingHandle.Start)
                                },
                                onDragEnd = { endDrag() },
                                onDragTo = { dispatchSelection(it) }
                        )
                        DraggableHandle(
                                hotspotXProvider = { colX(endLine, endCol) },
                                lineTopProvider = { lineTopY(endLine) },
                                lineHeightPx = lineHeightPx,
                                onDragStart = {
                                        beginDrag(sel.startLine, sel.startCol, DraggingHandle.End)
                                },
                                onDragEnd = { endDrag() },
                                onDragTo = { dispatchSelection(it) }
                        )
                } else {
                        // 只读与编辑均显示插入符+水珠（只读不可拖）
                        DraggableHandle(
                                hotspotXProvider = { colX(cursorLine, cursorColumn) },
                                lineTopProvider = { lineTopY(cursorLine) },
                                lineHeightPx = lineHeightPx,
                                draggable = !isReadOnly,
                                onDragStart = {
                                        beginDrag(cursorLine, cursorColumn, DraggingHandle.None)
                                },
                                onDragEnd = { endDrag() },
                                onDragTo = { dispatchCursor(it) }
                        )
                }
        }
}

/**
 * 单个可拖拽选取手柄：竖线（行内插入符）+ 底部水珠，共用同一 [hotspotXProvider] 坐标，避免双光标错位。
 *
 * 拖动时冻结起点并用 [detectDragGestures] 的增量跟手，避免 pointerInput 绑在会随 offset 移动的
 * Box 上导致重组后坐标系跳变（对齐 Android BTF2 的 rawHandleDragPosition 思路）。
 */
@Composable
private fun DraggableHandle(
        hotspotXProvider: () -> Float,
        lineTopProvider: () -> Float,
        lineHeightPx: Float,
        color: Color = SELECTION_HANDLE_COLOR,
        draggable: Boolean = true,
        onDragStart: () -> Unit = {},
        onDragEnd: () -> Unit = {},
        onDragTo: (viewportPos: Offset) -> Unit
) {
        val density = LocalDensity.current
        val touchWidth = 48.dp
        val grabAbove = 14.dp
        val grabBelow = 46.dp
        val touchWidthPx = with(density) { touchWidth.toPx() }
        val grabAbovePx = with(density) { grabAbove.toPx() }
        val grabBelowPx = with(density) { grabBelow.toPx() }
        val touchHeightPx = lineHeightPx + grabAbovePx + grabBelowPx
        val cx = touchWidthPx / 2f

        var isDragging by remember { mutableStateOf(false) }
        var frozenTopLeft by remember { mutableStateOf<IntOffset?>(null) }
        var dragDelta by remember { mutableStateOf(Offset.Zero) }

        val curHotspotXProvider by rememberUpdatedState(hotspotXProvider)
        val curBoxTopProvider by rememberUpdatedState(lineTopProvider)
        val curStart by rememberUpdatedState(onDragStart)
        val curEnd by rememberUpdatedState(onDragEnd)
        val curDragTo by rememberUpdatedState(onDragTo)

        fun liveTopLeft(): IntOffset =
                IntOffset(
                        (curHotspotXProvider() - cx).roundToInt(),
                        (curBoxTopProvider() - grabAbovePx).roundToInt()
                )

        Box(
                modifier =
                        Modifier.offset {
                                val base = if (isDragging) frozenTopLeft ?: liveTopLeft() else liveTopLeft()
                                val delta =
                                        if (isDragging) {
                                                IntOffset(dragDelta.x.roundToInt(), dragDelta.y.roundToInt())
                                        } else {
                                                IntOffset.Zero
                                        }
                                base + delta
                        }
                                .size(touchWidth, (touchHeightPx / density.density).dp)
                                .testTag("editor-drag-handle")
                                .then(
                                        if (draggable) {
                                                Modifier.pointerInput(Unit) {
                                                        detectDragGestures(
                                                                onDragStart = {
                                                                        isDragging = true
                                                                        dragDelta = Offset.Zero
                                                                        frozenTopLeft = liveTopLeft()
                                                                        curStart()
                                                                },
                                                                onDrag = { change, amount ->
                                                                        change.consume()
                                                                        dragDelta += amount
                                                                        val base = frozenTopLeft ?: return@detectDragGestures
                                                                        curDragTo(
                                                                                Offset(
                                                                                        base.x + dragDelta.x + cx,
                                                                                        base.y + dragDelta.y + grabAbovePx
                                                                                )
                                                                        )
                                                                },
                                                                onDragEnd = {
                                                                        curEnd()
                                                                        isDragging = false
                                                                        dragDelta = Offset.Zero
                                                                        frozenTopLeft = null
                                                                },
                                                                onDragCancel = {
                                                                        curEnd()
                                                                        isDragging = false
                                                                        dragDelta = Offset.Zero
                                                                        frozenTopLeft = null
                                                                }
                                                        )
                                                }
                                        } else Modifier
                                )
        ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                        val lineTopLocal = grabAbovePx
                        val lineBottomLocal = grabAbovePx + lineHeightPx
                        val ballR = 8.dp.toPx()
                        val ballCenterY = lineBottomLocal + ballR + 2.dp.toPx()
                        // 行内竖线（唯一插入符）
                        drawLine(
                                color = color,
                                start = Offset(cx, lineTopLocal),
                                end = Offset(cx, lineBottomLocal),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round
                        )
                        // 水珠接在行底，与竖线同 X
                        drawCircle(color = color, radius = ballR, center = Offset(cx, ballCenterY))
                }
        }
}

/**
 * 调用平台选区菜单：Android 为系统浮动菜单并附带「翻译」；拖选过程中 [visible]=false 时隐藏。
 */
@Composable
private fun SystemSelectionToolbar(
        selection: SelectionRange?,
        visible: Boolean,
        lines: List<String>,
        lineLayouts: Map<Int, TextLayoutResult>,
        contentListState: LazyListState,
        lineHeightPx: Float,
        horizontalScrollOffset: Float,
        isReadOnly: Boolean,
        onCopy: () -> Unit,
        onCut: () -> Unit,
        onPaste: () -> Unit,
        onSelectAll: () -> Unit,
        onTranslate: () -> Unit,
        modifier: Modifier = Modifier
) {
        val translateLabel = stringResource(Res.string.editor_translate)
        val textToolbar =
                rememberSelectionTextToolbar(
                        translateLabel = translateLabel,
                        onTranslate = onTranslate
                )
        var layoutCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
        val latestOnCopy by rememberUpdatedState(onCopy)
        val latestOnCut by rememberUpdatedState(onCut)
        val latestOnPaste by rememberUpdatedState(onPaste)
        val latestOnSelectAll by rememberUpdatedState(onSelectAll)

        Box(modifier = modifier.onGloballyPositioned { layoutCoords = it })

        DisposableEffect(Unit) {
                onDispose { textToolbar.hide() }
        }

        LaunchedEffect(visible, selection, layoutCoords, contentListState.firstVisibleItemIndex,
                contentListState.firstVisibleItemScrollOffset, horizontalScrollOffset, lines.size) {
                val sel = selection?.normalize()
                val coords = layoutCoords
                if (!visible || sel == null || coords == null || !coords.isAttached) {
                        textToolbar.hide()
                        return@LaunchedEffect
                }
                val firstIndex = contentListState.firstVisibleItemIndex
                val firstOffset = contentListState.firstVisibleItemScrollOffset
                fun lineTop(line: Int): Float =
                        -firstOffset.toFloat() + (line - firstIndex) * lineHeightPx
                fun colX(line: Int, col: Int): Float {
                        val textLen = lines.getOrNull(line)?.length ?: 0
                        val fallbackCw = computeCharWidth(lineLayouts) ?: (lineHeightPx * 0.6f)
                        val lr = lineLayouts[line]
                        if (lr == null) {
                                return col.coerceIn(0, textLen) * fallbackCw - horizontalScrollOffset
                        }
                        val layoutLen = lr.layoutInput.text.length
                        val charW =
                                if (layoutLen > 0) {
                                        val w = lr.getLineRight(0) - lr.getLineLeft(0)
                                        if (w > 0f) w / layoutLen else fallbackCw
                                } else fallbackCw
                        return runCatching {
                                        caretXBeforeScroll(
                                                column = col,
                                                textLength = textLen,
                                                layoutLength = layoutLen,
                                                cursorRectLeft = { safe -> lr.getCursorRect(safe).left },
                                                charWidth = charW
                                        ) - horizontalScrollOffset
                                }
                                .getOrDefault(col.coerceIn(0, textLen) * charW - horizontalScrollOffset)
                }
                val top = lineTop(sel.startLine)
                val bottom = lineTop(sel.endLine) + lineHeightPx
                val left = minOf(colX(sel.startLine, sel.startCol), colX(sel.endLine, sel.endCol))
                val right =
                        maxOf(colX(sel.startLine, sel.startCol), colX(sel.endLine, sel.endCol))
                                .coerceAtLeast(left + 1f)
                val topLeft = coords.localToWindow(Offset(left, top))
                val bottomRight = coords.localToWindow(Offset(right, bottom))
                val rect =
                        androidx.compose.ui.geometry.Rect(
                                left = topLeft.x,
                                top = topLeft.y,
                                right = bottomRight.x,
                                bottom = bottomRight.y
                        )
                textToolbar.showMenu(
                        rect = rect,
                        onCopyRequested = {
                                latestOnCopy()
                                textToolbar.hide()
                        },
                        onPasteRequested =
                                if (!isReadOnly) {
                                        {
                                                latestOnPaste()
                                                textToolbar.hide()
                                        }
                                } else null,
                        onCutRequested =
                                if (!isReadOnly) {
                                        {
                                                latestOnCut()
                                                textToolbar.hide()
                                        }
                                } else null,
                        onSelectAllRequested = {
                                latestOnSelectAll()
                        }
                )
        }
}
