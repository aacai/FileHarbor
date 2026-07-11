package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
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
import androidx.compose.animation.core.Animatable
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

private val SELECTION_HANDLE_COLOR = Color(0xFF2196F3)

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
        val scope = rememberCoroutineScope()
        // 焦点请求计数器：仅在用户点击编辑器时 +1，由下方 LaunchedEffect 在组合完成后请求焦点。
        // 这样进入页面不会自动弹起软键盘，而点击时焦点节点（InputLayer）已挂载，能可靠唤起输入法。
        var focusRequestTick by remember { mutableStateOf(0) }

        // 单一持久输入层：始终渲染同一个 BasicTextField 实例（不随当前行切换卸载），
        // 因此换行/滚动/重组都不会丢失软键盘焦点。其垂直位置跟随当前行、水平位置跟随横向滚动。
        val currentLineTopY =
                remember {
                        derivedStateOf {
                                val firstIndex = contentListState.firstVisibleItemIndex
                                val firstOffset = contentListState.firstVisibleItemScrollOffset
                                val top0 = -firstOffset.toFloat()
                                top0 + (state.cursorLine - firstIndex) * lineHeightPx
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
        val currentFontSize by rememberUpdatedState(state.fontSize)
        val rightGutter = state.rightGutterDp.dp

        // 光标行变化时只在光标行不在视口内时才滚动，避免点击视口内的行导致视口跳动；
        // 拖拽手柄期间（isHandleDragging）完全跳过，由手柄自身的边缘滚屏接管，消除闪动
        LaunchedEffect(state.cursorLine, isHandleDragging) {
                if (isHandleDragging) return@LaunchedEffect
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
                        // 拖拽扩展选区时的最小更新间隔（ms），避免每次 pointer move 都做坐标测量
                        var lastSelectUpdate = 0L
                        while (true) {
                                                                                                val event =
                                                                                                        awaitPointerEvent()
                                                                                                val pressedChanges =
                                                                                                        event.changes.filter {
                                                                                                                it.pressed
                                                                                                        }
                                                                                                if (pressedChanges.isEmpty()) {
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
                                                                                                        continue
                                                                                                }
                                // 多指意图为捏合缩放：取消任何进行中的选择/长按计时与拖拽选区，
                                // 避免被误判为改动光标或选区
                                if (pressedChanges.size >= 2) {
                                        downRegistered = false
                                        selectionStarted = false
                                        isSelecting = false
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
                                                                                                                        val (
                                                                                                                                line,
                                                                                                                                col) =
                                                                                                                                mapToLineCol(
                                                                                                                                        downPos!!,
                                                                                                                                        lines,
                                                                                                                                        lineLayouts,
                                                                                                                                        contentListState,
                                                                                                                                        lineHeightPx
                                                                                                                                )
                                                                                                        // 长按选词（Android 风格）：至少选中一个词，
                                                                                                        // 随后同一手势继续滑动仍可 onSelectionUpdated 扩展
                                                                                                        onSelectWord(
                                                                                                                line,
                                                                                                                col
                                                                                                        )
                                                                                                        isSelecting =
                                                                                                                true
                                                                                                                        selectionStarted =
                                                                                                                                true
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
                                        if (isSelecting) {
                                                // 节流：约每 16ms（一帧）最多更新一次选区终点，
                                                // 避免高频率 pointer move 反复做 getOffsetForPosition 测量
                                                val now = pressedChanges.first().uptimeMillis
                                                if (now - lastSelectUpdate >= 16L) {
                                                        lastSelectUpdate = now
                                                        val (
                                                                line,
                                                                col) =
                                                                mapToLineCol(
                                                                        pos,
                                                                        lines,
                                                                        lineLayouts,
                                                                        contentListState,
                                                                        lineHeightPx
                                                                )
                                                        onSelectionUpdated(
                                                                line,
                                                                col
                                                        )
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
                                                                                selection = state.selection,
                                                                                onSelectionStarted =
                                                                                        onSelectionStarted,
                                                                                onSelectionUpdated =
                                                                                        onSelectionUpdated,
                                                                                onSelectionCleared =
                                                                                        onSelectionCleared,
                                                                                onLayout = { lr ->
                                                                                        lineLayouts[index] = lr
                                                                                },
                                                                                lineLayouts = lineLayouts
                                                                        )
                                                                }
                                                        }
                                                }

                                // 单一持久输入层：常驻叠加在当前行之上。实例不随当前行切换而卸载，
                                // 换行/滚动/重组只移动其位置，因此软键盘焦点零丢失。
                                if (!state.isReadOnly) {
                                        InputLayer(
                                                line = lines.getOrNull(state.cursorLine) ?: "",
                                                cursorColumn = state.cursorColumn,
                                                lineIndex = state.cursorLine,
                                                tabSize = state.tabSize,
                                                fontSize = state.fontSize,
                                                lineHeightSp = lineHeightDp.value.sp,
                                                theme = theme,
                                                focusRequester = focusRequester,
                                                onLineContentChange = onLineContentChange,
                                                onCursorChange = onCursorChange,
                                                onEnterKey = onEnterKey,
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
                                        )
                                }

                                // 可拖拽水滴手柄图层（最上层）：Android 风格插入游标 + 选区双手柄
                                HandleLayer(
                                        selection = state.selection,
                                        cursorLine = state.cursorLine,
                                        cursorColumn = state.cursorColumn,
                                        isReadOnly = state.isReadOnly,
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
                                        onHandleDragActiveChange = { isHandleDragging = it },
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
        val line = lines.getOrNull(lineIndex) ?: ""
        val lr = lineLayouts[lineIndex]
        val col =
                if (lr != null) {
                        lr.getOffsetForPosition(pos).coerceIn(0, line.length)
                } else {
                        val cw = computeCharWidth(lineLayouts) ?: (lineHeightPx * 0.6f)
                        ((pos.x / cw).toInt()).coerceIn(0, line.length)
                }
        return lineIndex to col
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
        lineLayouts: Map<Int, TextLayoutResult>,
        onLayout: (TextLayoutResult) -> Unit
) {
        // base 高亮不依赖 selection：拖动选区时未选中行不会重建整行高亮
        val baseAnnotated =
                remember(highlightVersion, lineIndex, line, theme) {
                        highlightCache.getAnnotatedLine(lineIndex, line, theme)
                }
        // 仅当选区覆盖本行时叠加轻量背景，否则直接复用 base（引用相等，不重建）
        val annotatedLine =
                remember(baseAnnotated, selection) {
                        if (selection != null) {
                                val range = selection.getSelectedRangeInLine(lineIndex)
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
                                                                        background =
                                                                                theme.selectionBackground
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
        onLineContentChange: (lineIndex: Int, newLineText: String) -> Unit,
        onCursorChange: (line: Int, column: Int) -> Unit,
        onEnterKey: (line: Int, column: Int) -> Unit,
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
        val latestOnLineContentChange by rememberUpdatedState(onLineContentChange)
        val latestOnCursorChange by rememberUpdatedState(onCursorChange)
        val latestOnEnterKey by rememberUpdatedState(onEnterKey)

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
                                val nlIndex = newText.indexOf('\n')
                                if (nlIndex >= 0) {
                                        latestOnEnterKey(currentLineIndex, nlIndex)
                                        // 清掉换行符；随后 VM 换行后由上方 LaunchedEffect 同步新行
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
                                if (selection.start != currentCol || !selection.collapsed) {
                                        latestOnCursorChange(currentLineIndex, selection.start)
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
        modifier: Modifier = Modifier
) {
        // 拖拽开始时一次性捕获的锚点（未被拖拽的一端）
        var anchor by remember { mutableStateOf(0 to 0) }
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
        fun colX(line: Int, col: Int): Float? {
                val lr = effectiveLayouts()[line] ?: return null
                // 输入后内容/光标已更新，但该行 TextLayoutResult 可能仍是上一帧的旧布局。
                // 必须同时按「当前文本长度」和「layout 文本长度」钳制；否则 getCursorRect
                // 抛 IllegalArgumentException: offset(N) is out of bounds [0, N-1] → 进程直接被系统杀掉，
                // RootCrashBoundary 来不及展示（TextView.java 预览输入闪退的真因）。
                val textLen = lines.getOrNull(line)?.length ?: 0
                val layoutLen = lr.layoutInput.text.length
                val safeCol = col.coerceIn(0, minOf(textLen, layoutLen))
                return runCatching { lr.getCursorRect(safeCol).left - horizontalScrollOffset }
                        .getOrNull()
        }
        fun mapDrag(pos: Offset): Pair<Int, Int> =
                mapToLineCol(
                        Offset(pos.x + horizontalScrollOffset, pos.y),
                        lines,
                        effectiveLayouts(),
                        contentListState,
                        lineHeightPx
                )

        fun beginDrag(anchorLine: Int, anchorCol: Int) {
                anchor = anchorLine to anchorCol
                dragging = true
                dragPointerY = null
                // 冻结当前布局快照，拖拽期间使用此快照计算手柄位置
                dragStartLayouts = lineLayouts.toMap()
                onHandleDragActiveChange(true)
        }
        fun endDrag() {
                dragging = false
                dragPointerY = null
                dragStartLayouts = emptyMap()
                onHandleDragActiveChange(false)
        }
        fun dispatchSelection(pos: Offset) {
                dragPointerY = pos.y
                val lc = mapDrag(pos)
                onSelectionHandleDragged(anchor.first, anchor.second, lc.first, lc.second)
        }
        fun dispatchCursor(pos: Offset) {
                dragPointerY = pos.y
                val lc = mapDrag(pos)
                onCursorChange(lc.first, lc.second)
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

        Box(modifier = modifier) {
                val sel = selection?.normalize()
                val collapsed =
                        sel == null ||
                                (sel.startLine == sel.endLine && sel.startCol == sel.endCol)

                // 插入符（单一来源）：与水滴同列（colX）同坐标系（lineTopY），保证永不偏移。
                // 只读模式恒显；编辑模式在无选区时显（与插入手柄同列）。
                // X/Y 均在 Canvas 绘制作用域内读取（布局快照 / 滚动偏移），滚动时仅重绘不重组。
                if (isReadOnly || collapsed) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                                val x = colX(cursorLine, cursorColumn) ?: return@Canvas
                                val top = lineTopY(cursorLine)
                                drawLine(
                                        color = SELECTION_HANDLE_COLOR,
                                        start = Offset(x, top),
                                        end = Offset(x, top + lineHeightPx),
                                        strokeWidth = 2.dp.toPx(),
                                        cap = StrokeCap.Round
                                )
                        }
                }

                if (sel != null && !collapsed) {
                        val sx = colX(sel.startLine, sel.startCol)
                        if (sx != null) {
                                DraggableHandle(
                                        hotspotXProvider = { sx },
                                        lineTopProvider = { lineTopY(sel.startLine) },
                                        lineHeightPx = lineHeightPx,
                                        onDragStart = { beginDrag(sel.endLine, sel.endCol) },
                                        onDragEnd = { endDrag() },
                                        onDragTo = { dispatchSelection(it) }
                                )
                        }
                        val ex = colX(sel.endLine, sel.endCol)
                        if (ex != null) {
                                DraggableHandle(
                                        hotspotXProvider = { ex },
                                        lineTopProvider = { lineTopY(sel.endLine) },
                                        lineHeightPx = lineHeightPx,
                                        onDragStart = { beginDrag(sel.startLine, sel.startCol) },
                                        onDragEnd = { endDrag() },
                                        onDragTo = { dispatchSelection(it) }
                                )
                        }
                } else if (!isReadOnly) {
                        val cx = colX(cursorLine, cursorColumn)
                        if (cx != null) {
                                DraggableHandle(
                                        hotspotXProvider = { cx },
                                        lineTopProvider = { lineTopY(cursorLine) },
                                        lineHeightPx = lineHeightPx,
                                        onDragStart = { beginDrag(0, 0) },
                                        onDragEnd = { endDrag() },
                                        onDragTo = { dispatchCursor(it) }
                                )
                        }
                }

        }
}

/**
 * 单个可拖拽选取手柄（Android / Material 风格的「棒棒糖」造型）。
 *
 * 借鉴大厂（Android 原生、VS Code 移动端）选取手柄的核心经验：
 * 1) 可视手柄小巧，但**命中区远大于可视尺寸且覆盖整行高度**，手指从行的任意位置都能轻松抓到；
 * 2) 拖拽期间冻结布局快照，避免选区更新导致手柄位置闪烁；
 * 3) 手柄出现有入场缩放动画，视觉反馈清晰。
 *
 * 拖拽时按下瞬间**冻结**命中框在图层坐标系的原点，之后每帧用「原点 + 指针在命中框内的局部坐标」
 * 得到指针在图层中的绝对位置，再经 [onDragTo] 由父级映射到 (行, 列)。手柄严格跟随手指、
 * 且不会因选区移动导致坐标漂移；手柄自身 `consume` 事件，避免触发列表滚动或长按选词。
 */
@Composable
private fun DraggableHandle(
        hotspotXProvider: () -> Float,
        lineTopProvider: () -> Float,
        lineHeightPx: Float,
        color: Color = SELECTION_HANDLE_COLOR,
        onDragStart: () -> Unit = {},
        onDragEnd: () -> Unit = {},
        onDragTo: (viewportPos: Offset) -> Unit
) {
        val density = LocalDensity.current
        // 命中区：覆盖整行高度 + 上方留白 + 下方手柄圆头，便于从行的任意位置抓取（大厂核心经验）
        val touchWidth = 48.dp
        val grabAbove = 14.dp
        val grabBelow = 46.dp
        val touchWidthPx = with(density) { touchWidth.toPx() }
        val grabAbovePx = with(density) { grabAbove.toPx() }
        val grabBelowPx = with(density) { grabBelow.toPx() }
        val touchHeightPx = lineHeightPx + grabAbovePx + grabBelowPx
        val cx = touchWidthPx / 2f

        // 入场缩放动画：手柄出现时从 0.6 放大到 1，反馈清晰
        val appearScale = remember { Animatable(0.6f) }
        LaunchedEffect(Unit) { appearScale.animateTo(1f) }

        // 按下瞬间冻结的「命中框原点（图层坐标系）」，整段拖拽保持不变，避免随选区漂移
        var dragOrigin by remember { mutableStateOf(Offset.Zero) }

        // 位置由 provider 实时提供（在布局/绘制作用域读取滚动偏移），避免因滚动触发本组件重组
        val curHotspotXProvider by rememberUpdatedState(hotspotXProvider)
        val curBoxTopProvider by rememberUpdatedState(lineTopProvider)
        val curStart by rememberUpdatedState(onDragStart)
        val curEnd by rememberUpdatedState(onDragEnd)
        val curDragTo by rememberUpdatedState(onDragTo)

        Box(
                modifier =
                        Modifier.offset {
                                val boxLeft = curHotspotXProvider() - cx
                                val boxTop = curBoxTopProvider() - grabAbovePx
                                IntOffset(boxLeft.roundToInt(), boxTop.roundToInt())
                        }
                                .size(touchWidth, (touchHeightPx / density.density).dp)
                                .testTag("editor-drag-handle")
                                .pointerInput(Unit) {
                                        // 标准 Compose 手写拖拽：awaitFirstDown 收到按下即 consume，
                                        // 阻止事件穿透到下方文本层改光标；随后用「冻结原点 + 指针局部坐标」
                                        // 映射到图层坐标，手柄严格跟随手指且不随选区漂移。
                                        awaitPointerEventScope {
                                                while (true) {
                                                        val down = awaitFirstDown()
                                                        // 消费按下：避免点按手柄被下层 detectTapGestures 解读为移动光标
                                                        down.consume()
                                                        val pointerId = down.id
                                                        // 冻结原点（按下时刻的 hotspot/boxTop）
                                                        dragOrigin =
                                                                Offset(
                                                                        curHotspotXProvider() - cx,
                                                                        curBoxTopProvider() - grabAbovePx
                                                                )
                                                        curStart()
                                                        try {
                                                                while (true) {
                                                                        val event = awaitPointerEvent()
                                                                        val change =
                                                                                event.changes.firstOrNull {
                                                                                        it.id == pointerId
                                                                                } ?: break
                                                                        if (!change.pressed) break
                                                                        change.consume()
                                                                        curDragTo(
                                                                                Offset(
                                                                                        dragOrigin.x +
                                                                                                change.position.x,
                                                                                        dragOrigin.y +
                                                                                                change.position.y
                                                                                )
                                                                        )
                                                                }
                                                        } finally {
                                                                curEnd()
                                                        }
                                                }
                                        }
                                }
        ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                        // 可视手柄（棒棒糖）：竖直细杆 + 底部圆球，位于命中框底部
                        val lineTopLocal = grabAbovePx
                        val lineBottomLocal = grabAbovePx + lineHeightPx
                        val ballR = 9.dp.toPx()
                        val ballCenterY = lineBottomLocal + ballR + 4.dp.toPx()
                        withTransform({
                                scale(
                                        appearScale.value,
                                        appearScale.value,
                                        pivot = Offset(cx, ballCenterY)
                                )
                        }) {
                                val outline = Color.Black.copy(alpha = 0.35f)
                                // 竖直杆（从行顶延伸到圆球）
                                drawLine(
                                        color = color,
                                        start = Offset(cx, lineTopLocal),
                                        end = Offset(cx, ballCenterY),
                                        strokeWidth = 2.5.dp.toPx(),
                                        cap = StrokeCap.Round
                                )
                                // 圆球描边 + 实心
                                drawCircle(
                                        color = outline,
                                        radius = ballR + 1.5.dp.toPx(),
                                        center = Offset(cx, ballCenterY)
                                )
                                drawCircle(
                                        color = color,
                                        radius = ballR,
                                        center = Offset(cx, ballCenterY)
                                )
                        }
                }
        }
}
