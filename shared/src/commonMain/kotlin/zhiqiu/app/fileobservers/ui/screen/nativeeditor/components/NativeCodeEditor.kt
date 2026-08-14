package zhiqiu.app.fileobservers.ui.screen.nativeeditor.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.collection.MutableIntObjectMap
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.editor_translate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import kotlinx.coroutines.FlowPreview
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.ui.component.HorizontalScrollbar
import zhiqiu.app.fileobservers.ui.component.LazyColumnScrollbar
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.*
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.SearchMatch
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * 行文本布局结果的稳定容器。用 [Stable] 包装可变 Map，使依赖它的组件（ReadOnlyLine、HandleLayer 等）
 * 在仅光标移动时能被 Compose 跳过重组，避免所有可见行重新测量/布局导致掉帧。
 * 它不是 Compose 状态容器，写入不会触发重组（区别于 mutableStateMapOf），避免滚动时反复失效。
 *
 * 内部用 [MutableIntObjectMap]（androidx.collection，KMP 通用）替代 HashMap：行号 key 为 Int，
 * 用 IntObjectMap 可避免 HashMap 对 Int key 的装箱，更省内存、查找更快（对应 Android SparseArray）。
 */
@Stable
private class LineLayoutStore {
    private val store = MutableIntObjectMap<TextLayoutResult>()

    operator fun get(key: Int): TextLayoutResult? = store.get(key)

    fun put(
        key: Int,
        value: TextLayoutResult,
    ) {
        store.put(key, value)
    }

    // 注意：MutableIntObjectMap 有 internal 的 values 后备数组，会遮蔽接口 values 属性，
    // 故用 forEachValue 暴露遍历，避免误触 internal 字段。
    inline fun forEachValue(action: (TextLayoutResult) -> Unit) = store.forEachValue(action)

    fun isNotEmpty(): Boolean = !store.isEmpty()

    fun isEmpty(): Boolean = store.isEmpty()
}

private val SELECTION_HANDLE_COLOR = Color(0xFF2196F3)

/** 触发全文件最宽行测量的最大行数；超过则回退按最长行×字符宽估算，避免测量开销。 */
private const val MAX_LINES_FOR_MEASURE_WIDTH = 20_000

/** 最宽行之外再预留的字符数（光标/手柄/末尾可读性）。 */
private const val CONTENT_END_PADDING_CHARS = 4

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
 * @param cursor 光标位置热路径状态（snapshot state；引用稳定，移动光标不触发本函数重组）
 * @param onLineContentChange 单行内容变更回调（行索引, 新文本）
 * @param onCursorChange 光标位置变更回调（行, 列）
 * @param onSelectionStarted/onSelectionUpdated/onSelectionCleared 选区回调
 * @param onFontSizeChanged 字号变更回调（捏合缩放时触发）
 * @param highlightCache 行级高亮缓存
 * @param theme 编辑器主题
 * @param modifier 外部修饰
 */
@OptIn(FlowPreview::class)
@Composable
fun NativeCodeEditor(
    state: NativeEditorState,
    cursor: EditorCursorState,
    onLineContentChange: (lineIndex: Int, newLineText: String) -> Unit,
    onCursorChange: (line: Int, column: Int) -> Unit,
    onEnterKey: (line: Int, column: Int) -> Unit = { _, _ -> },
    onSelectionStarted: (line: Int, col: Int) -> Unit,
    onSelectionUpdated: (line: Int, col: Int) -> Unit,
    onSelectWord: (line: Int, col: Int) -> Unit = { _, _ -> },
    onSelectionHandleDragged: (anchorLine: Int, anchorCol: Int, dragLine: Int, dragCol: Int) -> Unit =
        { _, _, _, _ -> },
    onSelectionCleared: () -> Unit,
    onFontSizeChanged: (size: Int) -> Unit,
    onCopy: () -> Unit = {},
    onCut: () -> Unit = {},
    onPaste: () -> Unit = {},
    onPasteText: (String) -> Unit = {},
    onSelectAll: () -> Unit = {},
    onSelectLine: (line: Int) -> Unit = {},
    onToggleFold: (startLine: Int) -> Unit = {},
    onTranslate: () -> Unit = {},
    highlightCache: HighlightCache,
    searchMatches: List<SearchMatch> = emptyList(),
    searchCurrentIndex: Int = 0,
    lineBackground: ((Int) -> Color?)? = null,
    inlineHighlights: Map<Int, List<IntRange>> = emptyMap(),
    diffInlineText: Map<Int, List<IntRange>> = emptyMap(),
    diffInlineTextColor: Color = Color(0xFFE53935),
    gutterAdornment: (@Composable (lineIndex: Int) -> Unit)? = null,
    gutterAdornmentWidth: Dp = 0.dp,
    showLineNumbers: Boolean = true,
    externalListState: LazyListState? = null,
    theme: EditorTheme = if (isDarkTheme()) EditorTheme.dark() else EditorTheme.light(),
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val lineHeightPx = with(density) { state.fontSize.sp.toPx() } * 1.5f
    val lineHeightDp = with(density) { lineHeightPx.toDp() }
    val foldingEnabled = state.performanceMode.enableCodeFolding

    val lineNumberListState = rememberLazyListState()
    val contentListState = externalListState ?: rememberLazyListState()
    val horizontalScrollState = rememberScrollState()
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    // 焦点请求计数器：仅在用户点击编辑器时 +1，由下方 LaunchedEffect 在组合完成后请求焦点。
    // 这样进入页面不会自动弹起软键盘，而点击时焦点节点（InputLayer）已挂载，能可靠唤起输入法。
    var focusRequestTick by remember { mutableStateOf(0) }
    // 稳定的「请求编辑焦点」回调：捕获 behind-MutableState 的 setter，引用跨重组恒定，
    // 避免 itemsIndexed 闭包内每次重建 lambda 击破 ReadOnlyLine 可跳过性。
    val requestEditFocus: () -> Unit = remember { { focusRequestTick++ } }

    // 有选区时冻结 InputLayer 所在行/列：拖动手柄或扩选会频繁改 cursor，
    // 若 InputLayer 跟随跳行会导致整页布局抖动（选区高亮闪烁）。
    // 用 snapshotFlow 更新而非组合期赋值：避免在本函数大作用域里组合读 cursor，
    // 否则每次点击都会使整棵编辑器树失效（热路径性能关键）。
    val inputLayerLineState = remember { mutableStateOf(cursor.line) }
    val inputLayerColumnState = remember { mutableStateOf(cursor.column) }

    // 仅依赖文本内容修订号拆分行列表：渐进高亮只升 highlightVersion，不升 contentRevision，
    // 避免大文件每次 tokenize 块都全量 getLines + 重测最宽行。
    val lines = remember(state.content, state.contentRevision) { state.content.getLines() }
    val lineCount = lines.size
    val foldViewport = remember(lineCount, state.foldRegions, state.collapsedFolds, foldingEnabled) {
        if (!foldingEnabled) FoldViewport.identity(lineCount)
        else CodeFolding.viewport(lineCount, state.foldRegions, state.collapsedFolds)
    }
    val foldableStarts = remember(state.foldRegions, foldingEnabled) {
        if (!foldingEnabled) emptySet()
        else state.foldRegions.mapTo(mutableSetOf()) { it.startLine }
    }
    val latestFoldViewport by rememberUpdatedState(foldViewport)
    val latestHasSelection by rememberUpdatedState(state.selection != null)
    // 无选区时把光标位置写入 InputLayer 冻结状态（有选区期间保持冻结值）
    LaunchedEffect(Unit) {
        snapshotFlow { if (latestHasSelection) null else cursor.line to cursor.column }
            .collect { pos ->
                if (pos != null) {
                    inputLayerLineState.value = pos.first
                    inputLayerColumnState.value = pos.second
                }
            }
    }
    // 折叠前后用于把「当前视口锚点逻辑行」映射到新的可见下标，避免 LazyList 仍按旧 index 导致跳顶/滑不到底
    var previousFoldViewport by remember { mutableStateOf(foldViewport) }
    var foldScrollReady by remember { mutableStateOf(false) }

    // 单一持久输入层：始终渲染同一个 BasicTextField 实例（不随当前行切换卸载），
    // 因此换行/滚动/重组都不会丢失软键盘焦点。其垂直位置跟随当前行、水平位置跟随横向滚动。
    // 注意：cursor 是引用稳定的 snapshot state holder，在 derivedStateOf 里直读即可；
    // 选区相关仍用 rememberUpdatedState，避免捕获首帧 state 参数快照。
    val currentLineTopY =
        remember {
            derivedStateOf {
                val anchorLine =
                    if (!latestHasSelection) {
                        cursor.line
                    } else {
                        inputLayerLineState.value
                    }
                val vis = latestFoldViewport.nearestVisibleAtOrBefore(anchorLine)
                val firstIndex = contentListState.firstVisibleItemIndex
                val firstOffset = contentListState.firstVisibleItemScrollOffset
                val top0 = -firstOffset.toFloat()
                top0 + (vis - firstIndex) * lineHeightPx
            }
        }
    // 当前行高亮背景：单一常驻覆盖层，靠 offset + alpha 跟随光标，
    // 不随光标重组/重绘文本行（避免换行的瞬间「旧行+新行」各重绘一次背景）。
    val currentLineHighlightAlpha =
        remember {
            derivedStateOf {
                if (latestHasSelection) return@derivedStateOf 0f
                val hasMatch = state.searchMatches.any { it.line == cursor.line }
                if (hasMatch) 0f else 1f
            }
        }
    val inputLayerOffsetX =
        remember { derivedStateOf { -horizontalScrollState.value.toFloat() } }

    val digitCount = maxOf(1, lineCount.toString().length)
    val textMeasurer = rememberTextMeasurer()
    val foldGutterWidth = if (foldingEnabled) 16.dp else 0.dp
    // 行号栏宽度按当前字号下实际等宽数字字形测量，避免放大字号后行号被裁切（FR-1）；
    // 额外预留 24.dp 留白，避免默认字号下视觉过窄（FR-2）。随 fontSize / digitCount 缓存，滚动不重测。
    val lineNumberWidth by remember(state.fontSize, digitCount, density, foldGutterWidth, gutterAdornmentWidth, showLineNumbers) {
        val style = TextStyle(fontSize = state.fontSize.sp, fontFamily = editorFont)
        val digitWidth = if (showLineNumbers) {
            textMeasurer
                .measure(text = AnnotatedString("0".repeat(digitCount)), style = style)
                .size
                .width
        } else {
            0
        }
        val dp = with(density) { digitWidth.toDp() + if (showLineNumbers) 24.dp else 0.dp } + foldGutterWidth + gutterAdornmentWidth
        mutableStateOf(dp)
    }

    // 全文件最宽行像素宽（非换行模式撑开横向滚动范围，FR-001/FR-002）。
    // 与 ReadOnlyLine 渲染同参（editorFont + fontSize + softWrap=false + Clip），保证测量≈实际宽度。
    // 另用可见行 TextLayoutResult 校正低估；超大文件改为「最长行×宽字符」估算。
    val measureMaxWidth = lineCount <= MAX_LINES_FOR_MEASURE_WIDTH
    // 用偏宽字符估字宽：Android 上 editorFont 非等宽，单用 "M" 会低估含 CJK 的行。
    val wideCharWidthDp =
        remember(state.fontSize, density) {
            val style = TextStyle(fontSize = state.fontSize.sp, fontFamily = editorFont)
            val px =
                textMeasurer
                    .measure(text = AnnotatedString("国"), style = style)
                    .size
                    .width
                    .coerceAtLeast(
                        textMeasurer
                            .measure(text = AnnotatedString("W"), style = style)
                            .size
                            .width,
                    )
            with(density) { px.toDp() }
        }
    val maxLineWidthDp by
        remember(lines, state.fontSize, density, measureMaxWidth, wideCharWidthDp) {
            val style = TextStyle(fontSize = state.fontSize.sp, fontFamily = editorFont)
            val maxPx =
                if (measureMaxWidth) {
                    lines.maxOfOrNull { line ->
                        textMeasurer
                            .measure(
                                text = AnnotatedString(line),
                                style = style,
                                softWrap = false,
                                overflow = TextOverflow.Clip,
                            ).size.width
                    } ?: 0
                } else {
                    val maxLen = lines.maxOfOrNull { it.length } ?: 0
                    with(density) { (wideCharWidthDp * maxLen).roundToPx() }
                }
            mutableStateOf(with(density) { maxPx.toDp() })
        }
    // 可见行真实布局宽度（预测量可能略窄）；随内容/字号重置
    var observedMaxLineWidthDp by remember(state.content, state.fontSize) { mutableStateOf(0.dp) }

    val lineLayouts = remember { LineLayoutStore() }

    // 选区进行中（用于临时禁用滚动，避免与拖拽选择冲突）
    var isSelecting by remember { mutableStateOf(false) }
    // 拖拽手柄进行中：期间挂起「光标跟随滚屏」，避免滚屏↔坐标映射的正反馈导致手柄上下闪动
    var isHandleDragging by remember { mutableStateOf(false) }
    // 拖动手柄/手指扩选时的本地选区预览，避免等 ViewModel 回写后再画高亮导致双帧对跳
    var dragPreviewSelection by remember { mutableStateOf<SelectionRange?>(null) }
    // 空白处长按/双击：在光标处弹出仅含粘贴的菜单（无选区）
    var pasteMenuCaret by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val displaySelection = dragPreviewSelection ?: state.selection
    // pointerInput 块生命周期内读取最新选区，避免闭包陈旧导致「有菜单却拖不动」
    val latestSelection by rememberUpdatedState(state.selection)
    val latestOnCursorChange by rememberUpdatedState(onCursorChange)
    val latestOnSelectionUpdated by rememberUpdatedState(onSelectionUpdated)
    val latestOnSelectionCleared by rememberUpdatedState(onSelectionCleared)
    val latestOnSelectWord by rememberUpdatedState(onSelectWord)
    val latestLines by rememberUpdatedState(lines)
    val latestIsReadOnly by rememberUpdatedState(state.isReadOnly)
    val currentFontSize by rememberUpdatedState(state.fontSize)
    val latestHScroll by
        rememberUpdatedState(
            if (state.isWordWrap) 0f else horizontalScrollState.value.toFloat(),
        )
    val rightGutter = state.rightGutterDp.dp

    // 括号对竖条 + 配对括号高亮（MINIMAL 模式关闭以保性能）
    val guidesEnabled = state.performanceMode != PerformanceMode.MINIMAL
    // 首帧同步算一次保证首屏；其后仅在内容变化去抖(120ms)后台重算，
    // 避免每次按键同步 O(N) 全文件扫描 + tokenize 拖累输入主帧。
    val bracketGuidesState =
        remember(guidesEnabled) {
            mutableStateOf(
                if (!guidesEnabled) {
                    emptyList()
                } else {
                    BracketPairGuides.compute(lines) { highlightCache.getTokens(it) }
                },
            )
        }
    val bracketGuides = bracketGuidesState.value
    LaunchedEffect(guidesEnabled) {
        if (!guidesEnabled) {
            bracketGuidesState.value = emptyList()
            return@LaunchedEffect
        }
        snapshotFlow { state.content }
            .debounce(120)
            .collectLatest {
                bracketGuidesState.value =
                    BracketPairGuides.compute(latestLines) { highlightCache.getTokens(it) }
            }
    }
    // 光标移动联动的括号计算走去抖（80ms < 100ms 上限）：快速连点只算最终位置；
    // 结果相同（data class 相等）时不写状态，保持下游每行 remember 的引用稳定。
    // 短路：光标处与前一列均非括号字符时跳过 tokenize 与匹配计算（点选文本不再空算）。
    var activeBracketGuide by remember { mutableStateOf<BracketPairGuide?>(null) }
    var bracketMatch by remember { mutableStateOf<BracketMatchResult?>(null) }
    LaunchedEffect(lines, guidesEnabled) {
        if (!guidesEnabled) {
            activeBracketGuide = null
            bracketMatch = null
            return@LaunchedEffect
        }
        snapshotFlow { cursor.line to cursor.column }
            .debounce(80)
            .collectLatest { (line, col) ->
                val lineText = lines.getOrNull(line)
                val chHere = lineText?.getOrNull(col)
                val chPrev = if (col > 0) lineText?.getOrNull(col - 1) else null
                val nearBracket =
                    (chHere != null && chHere in "()[]{}") ||
                        (chPrev != null && chPrev in "()[]{}")
                if (!nearBracket) {
                    if (activeBracketGuide != null) activeBracketGuide = null
                    if (bracketMatch != null) bracketMatch = null
                    return@collectLatest
                }
                val newActive =
                    if (bracketGuidesState.value.isEmpty()) {
                        null
                    } else {
                        BracketPairGuides.findActive(bracketGuidesState.value, line, col)
                    }
                if (newActive != activeBracketGuide) activeBracketGuide = newActive
                val newMatch =
                    BracketMatcher.findMatchingBracketNear(
                        lines = lines,
                        line = line,
                        col = col,
                        tokensByLine = { highlightCache.getTokens(it) },
                    )
                if (newMatch != bracketMatch) bracketMatch = newMatch
            }
    }

    // 有真实选区时收起空白粘贴菜单
    LaunchedEffect(state.selection) {
        if (state.selection?.isNotEmpty() == true) pasteMenuCaret = null
    }
    // 滚动时收起空白粘贴菜单
    LaunchedEffect(pasteMenuCaret) {
        if (pasteMenuCaret == null) return@LaunchedEffect
        var last =
            contentListState.firstVisibleItemIndex to contentListState.firstVisibleItemScrollOffset
        snapshotFlow {
            contentListState.firstVisibleItemIndex to contentListState.firstVisibleItemScrollOffset
        }.collect { cur ->
            if (cur != last) pasteMenuCaret = null
            last = cur
        }
    }

    // 光标行变化时只在光标行不在视口内时才滚动，避免点击视口内的行导致视口跳动；
    // 手指拖选 / 拖手柄期间完全跳过，避免「扩选改 cursor → 滚屏 → 坐标跳动」闪烁。
    // 注意：不要依赖 foldViewport——折叠时由下方专用 Effect 保视口，避免错误 scrollOffset 跳顶。
    LaunchedEffect(isHandleDragging, isSelecting) {
        if (isHandleDragging || isSelecting) return@LaunchedEffect
        snapshotFlow { cursor.line }.collect { cursorLine ->
            val visIndex = latestFoldViewport.visibleAt(cursorLine)
            if (visIndex < 0) return@collect
            val visible = contentListState.layoutInfo.visibleItemsInfo
            val first = visible.firstOrNull()?.index ?: 0
            val last = visible.lastOrNull()?.index ?: 0
            if (visIndex < first || visIndex > last) {
                val vpHeight = contentListState.layoutInfo.viewportSize.height
                // scrollOffset 为「item 顶部相对视口顶部」；负值把目标行拉到视口中部
                val centerPad = ((vpHeight - lineHeightPx) / 2f).toInt().coerceAtLeast(0)
                runCatching { contentListState.scrollToItem(visIndex, -centerPad) }
                runCatching { lineNumberListState.scrollToItem(visIndex, -centerPad) }
            }
        }
    }

    // 仅在「折叠集合」变化时重映射滚动；foldRegions 防抖刷新也会换新 List，
    // 若监听整个 foldViewport 会在输入时反复 scrollToItem，导致无法编辑。
    LaunchedEffect(state.collapsedFolds) {
        if (!foldScrollReady) {
            previousFoldViewport = foldViewport
            foldScrollReady = true
            return@LaunchedEffect
        }
        val prev = previousFoldViewport
        val oldFirst = contentListState.firstVisibleItemIndex
        val oldOffset = contentListState.firstVisibleItemScrollOffset
        val anchorLogical = if (prev.visibleCount > 0) {
            prev.logicalAt(oldFirst.coerceIn(0, prev.visibleCount - 1))
        } else {
            0
        }
        val targetVis = foldViewport.nearestVisibleAtOrBefore(anchorLogical)
            .coerceIn(0, (foldViewport.visibleCount - 1).coerceAtLeast(0))
        previousFoldViewport = foldViewport
        if (foldViewport.visibleCount <= 0) return@LaunchedEffect
        // 可见行数未变（例如仅刷新了 foldRegions）时不必滚动
        if (prev.visibleCount == foldViewport.visibleCount &&
            prev.logicalAt(oldFirst.coerceIn(0, (prev.visibleCount - 1).coerceAtLeast(0))) ==
            foldViewport.logicalAt(targetVis)
        ) {
            return@LaunchedEffect
        }
        runCatching { contentListState.scrollToItem(targetVis, oldOffset) }
        runCatching { lineNumberListState.scrollToItem(targetVis, oldOffset) }
    }

    // 编辑区 → 行号栏单向滚动同步（避免双向同步导致循环跳动）
    LaunchedEffect(contentListState) {
        snapshotFlow {
            contentListState.firstVisibleItemIndex to
                contentListState.firstVisibleItemScrollOffset
        }.sample(50).collectLatest { (index, offset) ->
            lineNumberListState.scrollToItem(index, offset)
        }
    }

    // 滚动时动态更新可见行范围，触发按需高亮
    LaunchedEffect(contentListState, foldViewport, highlightCache.generation) {
        snapshotFlow {
            val visibleItems = contentListState.layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) {
                null
            } else {
                val firstVis = visibleItems.first().index
                val lastVis = visibleItems.last().index
                val firstLogical = foldViewport.logicalAt(firstVis)
                val lastLogical = foldViewport.logicalAt(lastVis)
                val expandedFirst = maxOf(0, firstLogical - 5)
                val expandedLast = minOf(lines.lastIndex, lastLogical + 5)
                expandedFirst to expandedLast
            }
        }.sample(50).distinctUntilChanged().collectLatest { range ->
            if (range != null) {
                val (startLine, endLine) = range
                highlightCache.updateVisibleRange(startLine, endLine + 1)
                val currentGen = highlightCache.generation
                scope.launch {
                    highlightCache.tokenizeVisibleRange(
                        startLine = startLine,
                        endLine = endLine + 1,
                        lines = lines,
                        expectedGen = currentGen
                    )
                    highlightCache.trimInvisibleCache(threshold = 0.8f)
                }
            }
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
            // 行号覆盖层 Y：基于「行号列自身滚动 + 光标行」每帧重算。
            // 优化：在 offset lambda 中计算（读 cursor.line 快照），组合阶段不读光标 → 整列不重组。
            // ---- 行号栏（虚拟化）：禁止独立滚动，只跟随编辑区 ----
            // 当前行高亮用「单个移动覆盖层」实现，行号项本身不读光标行，
            // 否则点击行时整列 itemsIndexed 会对全部可见项重跑 lambda/重绘 → 掉帧。
            // 覆盖层由 currentLineTopY（仅光标/滚动变化时变）驱动，点击时只移动它。
            Box(
                modifier =
                    Modifier
                        .width(lineNumberWidth)
                        .fillMaxHeight()
                        .background(theme.background),
            ) {
                // 仅在无选区时显示当前行高亮（常驻覆盖层，靠 offset+alpha 跟随光标，不随文本行重绘）
                if (state.selection == null) {
                    Box(
                        modifier =
                            Modifier
                                .offset {
                                    val lnFirstIndex = lineNumberListState.firstVisibleItemIndex
                                    val lnFirstOffset = lineNumberListState.firstVisibleItemScrollOffset
                                    val vis = latestFoldViewport.visibleAt(cursor.line)
                                    IntOffset(
                                        0,
                                        if (vis < 0) -10_000
                                        else ((-lnFirstOffset).toFloat() + (vis - lnFirstIndex) * lineHeightPx).roundToInt()
                                    )
                                }.width(lineNumberWidth)
                                .height(lineHeightDp)
                                .background(theme.currentLineBackground),
                    )
                }
                val isReadOnly = state.isReadOnly
                LazyColumn(
                    state = lineNumberListState,
                    userScrollEnabled = false,
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    items(
                        count = foldViewport.visibleCount,
                        key = { vis -> "ln_${foldViewport.logicalAt(vis)}" },
                    ) { visIndex ->
                        val logicalIndex = foldViewport.logicalAt(visIndex)
                        val canFold = logicalIndex in foldableStarts
                        val isCollapsed = logicalIndex in state.collapsedFolds
                        Row(
                            modifier =
                                Modifier
                                    .width(lineNumberWidth)
                                    .height(lineHeightDp)
                                    .padding(end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (gutterAdornment != null) {
                                Box(
                                    modifier = Modifier.width(gutterAdornmentWidth),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    gutterAdornment.invoke(logicalIndex)
                                }
                            }
                            if (showLineNumbers) {
                                Text(
                                    text = (logicalIndex + 1).toString(),
                                    color = theme.lineNumber,
                                    fontSize = state.fontSize.sp,
                                    fontFamily = editorFont,
                                    lineHeight = lineHeightDp.value.sp,
                                    textAlign = TextAlign.End,
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .clickable {
                                                onSelectLine(logicalIndex)
                                                if (!isReadOnly) focusRequestTick++
                                            }
                                            .testTag("editor-linenum-$logicalIndex")
                                            .padding(end = 2.dp),
                                )
                            }
                            if (foldingEnabled) {
                                Box(
                                    modifier =
                                        Modifier
                                            .width(foldGutterWidth)
                                            .fillMaxHeight()
                                            .then(
                                                if (canFold) {
                                                    Modifier.clickable {
                                                        onToggleFold(logicalIndex)
                                                    }
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (canFold) {
                                        Icon(
                                            imageVector = if (isCollapsed) {
                                                Icons.Default.KeyboardArrowDown
                                            } else {
                                                Icons.Default.KeyboardArrowUp
                                            },
                                            contentDescription = if (isCollapsed) "Expand" else "Collapse",
                                            tint = theme.lineNumber,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                // 顶部覆盖层：仅在此绘制「活动行号」
                if (showLineNumbers) {
                    Box(
                        modifier =
                            Modifier
                                .offset {
                                    val lnFirstIndex = lineNumberListState.firstVisibleItemIndex
                                    val lnFirstOffset = lineNumberListState.firstVisibleItemScrollOffset
                                    val vis = latestFoldViewport.visibleAt(cursor.line)
                                    IntOffset(
                                        0,
                                        if (vis < 0) -10_000
                                        else ((-lnFirstOffset).toFloat() + (vis - lnFirstIndex) * lineHeightPx).roundToInt()
                                    )
                                }.width(lineNumberWidth - foldGutterWidth)
                                .height(lineHeightDp),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        // 独立小组件读 cursor.line：把重组范围收敛到这一个 Text
                        ActiveLineNumberText(
                            cursor = cursor,
                            color = theme.lineNumberActive,
                            fontSize = state.fontSize.sp,
                            lineHeight = lineHeightDp.value.sp,
                        )
                    }
                }
            }

            // ---- 编辑区（缩放外层 + 虚拟化 + 滚动条 + 选区覆盖层）----
            Box(
                modifier =
                    Modifier
                        .weight(1f)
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
                                                        .y,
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
                                                (
                                                    currentFontSize *
                                                        ratio
                                                ).toInt()
                                                    .coerceIn(
                                                        8,
                                                        48,
                                                    )
                                            if (newSize !=
                                                currentFontSize
                                            ) {
                                                onFontSizeChanged(
                                                    newSize,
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
                        },
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxHeight()) {
                    val viewportWidth = maxWidth
                    // 非换行：以「最宽行 / 实测布局」为底，再加 rightGutter + 数个字符宽，避免看不到行末
                    val contentWidth =
                        if (state.isWordWrap) {
                            viewportWidth
                        } else {
                            val endPad = rightGutter + wideCharWidthDp * CONTENT_END_PADDING_CHARS
                            val textWidth = maxOf(maxLineWidthDp, observedMaxLineWidthDp)
                            maxOf(viewportWidth + rightGutter, textWidth + endPad)
                        }

                    // 当前行高亮：单一常驻覆盖层，靠 offset + alpha 跟随光标，不重绘文本行
                    Box(
                        modifier =
                            Modifier
                                .offset { IntOffset(0, currentLineTopY.value.roundToInt()) }
                                .width(viewportWidth)
                                .height(lineHeightDp)
                                .alpha(currentLineHighlightAlpha.value)
                                .background(theme.currentLineBackground),
                    )
                    LazyColumnScrollbar(
                        listState = contentListState,
                        autoHide = true,
                    ) {
                        LazyColumn(
                            state = contentListState,
                            userScrollEnabled = !isSelecting,
                            modifier =
                                Modifier
                                    .fillMaxHeight()
                                    .then(
                                        if (!state.isWordWrap) {
                                            Modifier.horizontalScroll(
                                                horizontalScrollState,
                                                enabled =
                                                    !isSelecting,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    ).pointerInput(
                                        state.isReadOnly,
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
                                                                        n.endCol,
                                                                    )
                                                                    latestOnCursorChange(
                                                                        n.endLine,
                                                                        n.endCol,
                                                                    )
                                                                }
                                                            }
                                                        dragPreviewSelection = null
                                                        // 松手后仍是空选区：清掉，避免「选中 0 字符」仍弹菜单
                                                        val left =
                                                            latestSelection?.normalize()
                                                        if (left == null || !left.isNotEmpty()) {
                                                            onSelectionCleared()
                                                        }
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
                                                    val scrollIndex0 =
                                                        contentListState.firstVisibleItemIndex
                                                    val scrollOffset0 =
                                                        contentListState.firstVisibleItemScrollOffset
                                                    scope.launch {
                                                        delay(350)
                                                        if (downRegistered &&
                                                            !movedDuringPress &&
                                                            !selectionStarted
                                                        ) {
                                                            // 滑动列表中：取消长按，避免「想滑却选中」
                                                            if (contentListState.firstVisibleItemIndex != scrollIndex0 ||
                                                                kotlin.math.abs(
                                                                    contentListState.firstVisibleItemScrollOffset -
                                                                        scrollOffset0,
                                                                ) > 3
                                                            ) {
                                                                return@launch
                                                            }
                                                            val origin = downPos ?: return@launch
                                                            val contentPos =
                                                                Offset(
                                                                    origin.x + latestHScroll,
                                                                    origin.y,
                                                                )
                                                            val (
                                                                line,
                                                                col,
                                                            ) =
                                                                mapToLineCol(
                                                                    contentPos,
                                                                    latestLines,
                                                                    latestFoldViewport,
                                                                    lineLayouts,
                                                                    contentListState,
                                                                    lineHeightPx,
                                                                )
                                                            val pastEnd =
                                                                isPastEndOfLineText(
                                                                    contentPos.x,
                                                                    line,
                                                                    latestLines,
                                                                    lineLayouts,
                                                                )
                                                            val text =
                                                                latestLines.getOrNull(line).orEmpty()
                                                            val codeWord =
                                                                !pastEnd &&
                                                                    WordBoundary.wordRangeAt(text, col) != null
                                                            if (codeWord) {
                                                                pasteMenuCaret = null
                                                                isSelecting = true
                                                                selectionStarted = true
                                                                selectionHomeLine = line
                                                                latestOnSelectWord(line, col)
                                                            } else if (!latestIsReadOnly) {
                                                                // 空白/标点/行尾空白：定位光标并弹出粘贴菜单
                                                                selectionStarted = true
                                                                isSelecting = false
                                                                pasteMenuCaret = line to col
                                                                latestOnSelectionCleared()
                                                                latestOnCursorChange(line, col)
                                                            }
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
                                                                        it.y,
                                                                )
                                                            } ?: 0f
                                                    // 提高阈值，轻微滑动不算长按起选
                                                    if (dist > 28f) {
                                                        movedDuringPress =
                                                            true
                                                    }
                                                    // 选区存在时，正文普通拖拽不再触发扩选：交给 LazyColumn 自由滚动看代码，
                                                    // 多选仅保留「拖拽选区手柄」与「长按起选后拖拽」两种方式。
                                                    if (isSelecting) {
                                                        val now = pressedChanges.first().uptimeMillis
                                                        if (now - lastSelectUpdate >= 16L) {
                                                            lastSelectUpdate = now
                                                            val contentPos =
                                                                Offset(
                                                                    pos.x + latestHScroll,
                                                                    pos.y,
                                                                )
                                                            val (rawLine, _) =
                                                                mapToLineCol(
                                                                    contentPos,
                                                                    lines,
                                                                    latestFoldViewport,
                                                                    lineLayouts,
                                                                    contentListState,
                                                                    lineHeightPx,
                                                                )
                                                            val firstIndex =
                                                                contentListState.firstVisibleItemIndex
                                                            val firstOffset =
                                                                contentListState
                                                                    .firstVisibleItemScrollOffset
                                                            val homeVis =
                                                                latestFoldViewport.visibleAt(selectionHomeLine)
                                                            val homeTop =
                                                                if (homeVis >= 0) {
                                                                    -firstOffset.toFloat() +
                                                                        (homeVis - firstIndex) *
                                                                        lineHeightPx
                                                                } else {
                                                                    0f
                                                                }
                                                            val line =
                                                                preferHomeLineIfNear(
                                                                    rawLine = rawLine,
                                                                    homeLine = selectionHomeLine,
                                                                    pointerYInViewport = pos.y,
                                                                    homeLineTopY = homeTop,
                                                                    lineHeightPx = lineHeightPx,
                                                                    lastIndex = lines.lastIndex,
                                                                )
                                                            val col =
                                                                mapColOnLine(
                                                                    contentPos.x,
                                                                    line,
                                                                    lines,
                                                                    lineLayouts,
                                                                    lineHeightPx,
                                                                )
                                                            latestSelection?.normalize()?.let { anchor ->
                                                                dragPreviewSelection =
                                                                    SelectionRange(
                                                                        anchor.startLine,
                                                                        anchor.startCol,
                                                                        line,
                                                                        col,
                                                                    ).normalize()
                                                            }
                                                        }
                                                        event.changes.forEach {
                                                            it.consume()
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                        ) {
                            items(
                                count = foldViewport.visibleCount,
                                key = { vis -> "content_${foldViewport.logicalAt(vis)}" },
                            ) { visIndex ->
                                val logicalIndex = foldViewport.logicalAt(visIndex)
                                val line = lines.getOrNull(logicalIndex) ?: ""
                                val isCollapsedFold = logicalIndex in state.collapsedFolds
                                val guideColumns =
                                    remember(bracketGuides, activeBracketGuide, logicalIndex) {
                                        BracketPairGuides.columnsOnLine(
                                            bracketGuides,
                                            logicalIndex,
                                            activeBracketGuide,
                                        )
                                    }
                                val bracketHighlightCols =
                                    remember(bracketMatch, logicalIndex) {
                                        buildList {
                                            val m = bracketMatch ?: return@buildList
                                            if (m.startLine == logicalIndex) add(m.startCol)
                                            if (m.endLine == logicalIndex) add(m.endCol)
                                        }
                                    }
                                val stableOnLayout =
                                    remember(logicalIndex, lineLayouts, density) {
                                        { lr: TextLayoutResult ->
                                            lineLayouts.put(logicalIndex, lr)
                                            val intrinsicPx =
                                                runCatching {
                                                    lr.multiParagraph.maxIntrinsicWidth
                                                }.getOrElse {
                                                    runCatching { lr.getLineRight(0) }
                                                        .getOrDefault(lr.size.width.toFloat())
                                                }
                                            val lineRightDp =
                                                with(density) { intrinsicPx.toDp() }
                                            if (lineRightDp > observedMaxLineWidthDp) {
                                                observedMaxLineWidthDp = lineRightDp
                                            }
                                            Unit
                                        }
                                    }
                                Box(
                                    modifier =
                                        Modifier
                                            .background(
                                                lineBackground?.invoke(logicalIndex)
                                                    ?: Color.Transparent,
                                            )
                                            .width(contentWidth)
                                            .height(lineHeightDp),
                                ) {
                                    ReadOnlyLine(
                                        line = line,
                                        lineIndex = logicalIndex,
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
                                        enableSyntaxHighlight = state.performanceMode.enableSyntaxHighlight,
                                        onCursorChange = { line, col ->
                                            pasteMenuCaret = null
                                            onCursorChange(line, col)
                                        },
                                        onRequestEditFocus = requestEditFocus,
                                        selection = displaySelection,
                                        onSelectionStarted =
                                        onSelectionStarted,
                                        onSelectionUpdated =
                                        onSelectionUpdated,
                                        onSelectionCleared =
                                        onSelectionCleared,
                                        onSelectWord = { line, col ->
                                            pasteMenuCaret = null
                                            onSelectWord(line, col)
                                        },
                                        onBlankContextMenu = { line, col ->
                                            if (!state.isReadOnly) {
                                                pasteMenuCaret = line to col
                                                onSelectionCleared()
                                                onCursorChange(line, col)
                                            }
                                        },
                                        onLayout = stableOnLayout,
                                        lineLayouts = lineLayouts,
                                        searchMatches = state.searchMatches,
                                        searchCurrentIndex = state.searchCurrentIndex,
                                        inlineHighlights = inlineHighlights,
                                        diffInlineText = diffInlineText,
                                        diffInlineTextColor = diffInlineTextColor,
                                        guideColumns = guideColumns,
                                        bracketHighlightCols = bracketHighlightCols,
                                    )
                                    if (isCollapsedFold) {
                                        FoldEllipsisBadge(
                                            fontSize = state.fontSize,
                                            lineHeightDp = lineHeightDp,
                                            color = theme.comment,
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .padding(end = 10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 底部横向滚动条：非换行模式下可视化横向滚动位置并支持拖拽（FR-008/FR-009）
                    if (!state.isWordWrap) {
                        HorizontalScrollbar(
                            scrollState = horizontalScrollState,
                            modifier =
                                Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .height(8.dp),
                        )
                    }

                    // 单一持久输入层：常驻叠加在当前行之上（在手柄层之下，避免挡住长按选词与拖动手柄）。
                    // 有选区时仅隐藏输入层（保持挂载以保留键盘焦点），避免拖选时 InputLayer 跟着光标跳行造成闪烁。
                    if (!state.isReadOnly) {
                        // 包一层小组件读 cursor：组合读收敛到 Host 自身，点击不失效本大作用域
                        EditorInputLayerHost(
                            cursor = cursor,
                            hasSelection = state.selection != null,
                            isReadOnly = state.isReadOnly,
                            frozenLine = inputLayerLineState,
                            frozenColumn = inputLayerColumnState,
                            lines = lines,
                            tabSize = state.tabSize,
                            fontSize = state.fontSize,
                            lineHeightSp = lineHeightDp.value.sp,
                            theme = theme,
                            focusRequester = focusRequester,
                            onLineContentChange = onLineContentChange,
                            onCursorChange = onCursorChange,
                            onEnterKey = onEnterKey,
                            onPasteText = onPasteText,
                            horizontalScrollState = horizontalScrollState,
                            modifier =
                                Modifier
                                    .offset {
                                        IntOffset(
                                            inputLayerOffsetX.value
                                                .roundToInt(),
                                            currentLineTopY.value
                                                .roundToInt(),
                                        )
                                    }.width(contentWidth)
                                    .height(lineHeightDp)
                                    .alpha(
                                        if (state.selection == null) {
                                            1f
                                        } else {
                                            0f
                                        },
                                    ),
                        )
                    }

                    // 可拖拽水滴手柄图层：Android 风格插入游标 + 选区双手柄
                    // 手指拖选过程中隐藏手柄，避免错误坐标下手柄乱跳；松手后再显示
                    HandleLayer(
                        selection = displaySelection,
                        cursor = cursor,
                        isReadOnly = state.isReadOnly,
                        handlesVisible = !isSelecting,
                        lines = lines,
                        foldViewport = foldViewport,
                        lineLayouts = lineLayouts,
                        contentListState = contentListState,
                        lineHeightPx = lineHeightPx,
                        fontSize = state.fontSize,
                        theme = theme,
                        horizontalScrollOffset =
                            if (state.isWordWrap) {
                                0f
                            } else {
                                horizontalScrollState.value.toFloat()
                            },
                        onCursorChange = onCursorChange,
                        onSelectionHandleDragged = onSelectionHandleDragged,
                        onSelectionCleared = onSelectionCleared,
                        onHandleDragActiveChange = { active ->
                            isHandleDragging = active
                        },
                        onDragSelectionPreview = { dragPreviewSelection = it },
                        // clipToBounds：手柄触摸区 48dp 宽、以插入点为中心，选区起点在 col0 时
                        // 左缘会溢出内容区左缘（行号列右缘）吞掉行号点击。裁剪掉溢出部分，
                        // 竖线仍在真实插入点（≥0）可见可拖，保留操控性且不影响行号区域。
                        modifier = Modifier.fillMaxSize().clipToBounds(),
                    )

                    // 松手后用系统 TextToolbar；非空选区显示完整菜单，空白处显示粘贴菜单
                    SystemSelectionToolbar(
                        selection = state.selection,
                        caretPaste = pasteMenuCaret,
                        visible =
                            !isSelecting &&
                                !isHandleDragging &&
                                (
                                    state.selection?.isNotEmpty() == true ||
                                        (pasteMenuCaret != null && !state.isReadOnly)
                                    ),
                        lines = lines,
                        foldViewport = foldViewport,
                        lineLayouts = lineLayouts,
                        contentListState = contentListState,
                        lineHeightPx = lineHeightPx,
                        horizontalScrollOffset =
                            if (state.isWordWrap) {
                                0f
                            } else {
                                horizontalScrollState.value.toFloat()
                            },
                        isReadOnly = state.isReadOnly,
                        onCopy = onCopy,
                        onCut = onCut,
                        onPaste = {
                            onPaste()
                            pasteMenuCaret = null
                        },
                        onSelectAll = onSelectAll,
                        onTranslate = onTranslate,
                        // 勿用 fillMaxSize：空 Box 在部分平台会挡住下层 LazyColumn 的长按/点击。
                        // 仅需定位锚点，用 0 尺寸占位即可。
                        modifier = Modifier,
                    )

                }
            }
        }
    }
}

/** 手指是否点在该行文本右侧空白（含空行）。 */
private fun isPastEndOfLineText(
    contentX: Float,
    lineIndex: Int,
    lines: List<String>,
    lineLayouts: LineLayoutStore,
): Boolean {
    val line = lines.getOrNull(lineIndex) ?: return true
    if (line.isEmpty()) return true
    val lr = lineLayouts[lineIndex] ?: return false
    return contentX > lr.getLineRight(0) + 4f
}

/** 将内容区局部坐标映射到 (逻辑行, 列)。优先使用可见行的 TextLayoutResult 精确映射，否则用等宽字符宽度估算。 */
private fun mapToLineCol(
    pos: Offset,
    lines: List<String>,
    foldViewport: FoldViewport,
    lineLayouts: LineLayoutStore,
    contentListState: androidx.compose.foundation.lazy.LazyListState,
    lineHeightPx: Float,
): Pair<Int, Int> {
    val firstIndex = contentListState.firstVisibleItemIndex
    val firstOffset = contentListState.firstVisibleItemScrollOffset
    val visibleIndex =
        (firstIndex + ((pos.y + firstOffset) / lineHeightPx).toInt())
            .coerceIn(0, (foldViewport.visibleCount - 1).coerceAtLeast(0))
    val lineIndex = foldViewport.logicalAt(visibleIndex)
        .coerceIn(0, lines.lastIndex.coerceAtLeast(0))
    return lineIndex to mapColOnLine(pos.x, lineIndex, lines, lineLayouts, lineHeightPx)
}

/** 在指定行上仅按 X 映射列（横滑锁行时用，忽略手指 Y 落在邻行）。 */
private fun mapColOnLine(
    contentX: Float,
    lineIndex: Int,
    lines: List<String>,
    lineLayouts: LineLayoutStore,
    lineHeightPx: Float,
): Int {
    val line = lines.getOrNull(lineIndex) ?: return 0
    val lr = lineLayouts[lineIndex]
    return if (lr != null) {
        val local =
            Offset(
                x = contentX.coerceAtLeast(0f),
                y = (lr.size.height / 2f).coerceAtLeast(0f),
            )
        lr.getOffsetForPosition(local).coerceIn(0, line.length)
    } else {
        val cw = computeCharWidth(lineLayouts) ?: (lineHeightPx * 0.6f)
        ((contentX / cw).toInt()).coerceIn(0, line.length)
    }
}

/** 从任一可见行布局估算等宽字符宽度。 */
private fun computeCharWidth(lineLayouts: LineLayoutStore): Float? {
    lineLayouts.forEachValue { lr ->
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
    enableSyntaxHighlight: Boolean,
    onCursorChange: (line: Int, column: Int) -> Unit,
    onRequestEditFocus: () -> Unit,
    selection: SelectionRange?,
    onSelectionStarted: (line: Int, col: Int) -> Unit,
    onSelectionUpdated: (line: Int, col: Int) -> Unit,
    onSelectionCleared: () -> Unit,
    onSelectWord: (line: Int, col: Int) -> Unit,
    onBlankContextMenu: (line: Int, col: Int) -> Unit = { _, _ -> },
    lineLayouts: LineLayoutStore,
    onLayout: (TextLayoutResult) -> Unit,
    searchMatches: List<SearchMatch> = emptyList(),
    searchCurrentIndex: Int = 0,
    inlineHighlights: Map<Int, List<IntRange>> = emptyMap(),
    diffInlineText: Map<Int, List<IntRange>> = emptyMap(),
    diffInlineTextColor: Color = Color(0xFFE53935),
    guideColumns: List<Pair<Int, Boolean>> = emptyList(),
    bracketHighlightCols: List<Int> = emptyList(),
) {
    // base 高亮不依赖 selection：拖动选区时未选中行不会重建整行高亮
    // MINIMAL 模式禁用高亮，改用纯文本显示
    val baseAnnotated =
        remember(highlightVersion, lineIndex, line, theme, enableSyntaxHighlight) {
            if (enableSyntaxHighlight) {
                highlightCache.getAnnotatedLine(lineIndex, line, theme)
            } else {
                buildAnnotatedString { append(line) }
            }
        }
    // 仅当选区覆盖本行时叠加轻量背景，否则直接复用 base（引用相等，不重建）
    val lineSelectionRange = selection?.getSelectedRangeInLine(lineIndex)
    // 本行内命中的搜索范围：直接用 [SearchMatch.line] 命中当前行，[startCol,endCol) 高亮，
    // 不再依赖全局偏移减行起始偏移的换算（该换算在单行编辑后因行快照陈旧而错位）。
    val matchSpans =
        remember(
            searchMatches,
            searchCurrentIndex,
            inlineHighlights,
            lineIndex,
            line.length,
            theme.findBackground,
            theme.findCurrentBackground,
        ) {
            val spans = mutableListOf<Pair<IntRange, Color>>()
            searchMatches.forEachIndexed { idx, m ->
                if (m.line == lineIndex) {
                    val start = m.startCol.coerceIn(0, line.length)
                    val end = m.endCol.coerceIn(0, line.length)
                    if (end > start) {
                        val color =
                            if (idx == searchCurrentIndex) {
                                theme.findCurrentBackground
                            } else {
                                theme.findBackground
                            }
                        spans.add((start until end) to color)
                    }
                }
            }
            inlineHighlights[lineIndex]?.forEach { r ->
                val s = r.first.coerceIn(0, line.length)
                val e = (r.last + 1).coerceIn(0, line.length)
                if (e > s) spans.add((s until e) to theme.findCurrentBackground)
            }
            spans
        }
    val annotatedLine =
        remember(
            baseAnnotated,
            lineSelectionRange,
            theme.selectionBackground,
            matchSpans,
            diffInlineText,
            diffInlineTextColor,
        ) {
            buildAnnotatedString {
                append(baseAnnotated)
                // 选区背景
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
                        addStyle(
                            androidx.compose.ui.text.SpanStyle(
                                background = theme.selectionBackground,
                            ),
                            start,
                            end,
                        )
                    }
                }
                // 搜索命中背景（当前命中覆盖其上）
                for ((r, color) in matchSpans) {
                    addStyle(
                        androidx.compose.ui.text.SpanStyle(background = color),
                        r.first,
                        r.last,
                    )
                }
                // 文本对比：行内不相同的字符用红色字体，相同字符保持原色
                diffInlineText[lineIndex]?.forEach { r ->
                    val s = r.first.coerceIn(0, line.length)
                    val e = (r.last + 1).coerceIn(0, line.length)
                    if (e > s) {
                        addStyle(
                            androidx.compose.ui.text.SpanStyle(color = diffInlineTextColor),
                            s,
                            e,
                        )
                    }
                }
            }
        }

    // 全选剪切后本行变为空串：LazyColumn 会复用 key=content_0 的同一项，
    // Compose Text 从非空变为空时底层字形图层常不失效，留下第一行视觉残留；
    // 再输入后文本非空才会重绘。用 key 在空/非空切换时拆掉旧 Text 节点。
    key(line.isEmpty()) {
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
                Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        val layoutResult = lineLayouts[lineIndex]
                        // 配对括号高亮（editorBracketMatch）
                        if (bracketHighlightCols.isNotEmpty() && layoutResult != null) {
                            for (col in bracketHighlightCols) {
                                if (col !in line.indices) continue
                                val box = layoutResult.getBoundingBox(col)
                                val rect =
                                    androidx.compose.ui.geometry.Rect(
                                        left = box.left,
                                        top = 0f,
                                        right = box.right,
                                        bottom = size.height,
                                    )
                                drawRect(
                                    color = theme.bracketMatchBackground,
                                    topLeft = rect.topLeft,
                                    size = rect.size,
                                )
                                drawRect(
                                    color = theme.bracketMatchBorder,
                                    topLeft = rect.topLeft,
                                    size = rect.size,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f),
                                )
                            }
                        }
                        // 括号对竖条（editor.guides.bracketPairs）；活动竖条跨整块行刷新
                        if (guideColumns.isNotEmpty()) {
                            val fallbackCharWidth =
                                if (layoutResult != null && layoutResult.layoutInput.text.isNotEmpty()) {
                                    val lr = layoutResult
                                    (lr.getLineRight(0) - lr.getLineLeft(0)) /
                                        lr.layoutInput.text.length.coerceAtLeast(1)
                                } else {
                                    size.height * 0.45f
                                }
                            for ((col, isActive) in guideColumns) {
                                val x =
                                    if (layoutResult != null && col <= layoutResult.layoutInput.text.length) {
                                        layoutResult.getCursorRect(col).left
                                    } else {
                                        col * fallbackCharWidth
                                    }
                                drawLine(
                                    color = if (isActive) theme.bracketGuideActive else theme.bracketGuide,
                                    start = Offset(x, 0f),
                                    end = Offset(x, size.height),
                                    strokeWidth = if (isActive) 2f else 1f,
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                    .pointerInput(lineIndex, selection != null) {
                    detectTapGestures(
                        onLongPress = { offset ->
                            val lr = lineLayouts[lineIndex]
                            val lineRight = lr?.getLineRight(0) ?: 0f
                            val pastEnd = offset.x > lineRight + 4f
                            val column =
                                if (pastEnd) {
                                    line.length
                                } else {
                                    lr?.getOffsetForPosition(offset) ?: 0
                                }
                            if (!pastEnd && WordBoundary.wordRangeAt(line, column) != null) {
                                onSelectWord(lineIndex, column)
                            } else {
                                onBlankContextMenu(lineIndex, column)
                            }
                            if (!isReadOnly) onRequestEditFocus()
                        },
                        onDoubleTap = { offset ->
                            val lr = lineLayouts[lineIndex]
                            val lineRight = lr?.getLineRight(0) ?: 0f
                            val pastEnd = offset.x > lineRight + 4f
                            val column =
                                if (pastEnd) {
                                    line.length
                                } else {
                                    lr?.getOffsetForPosition(offset) ?: 0
                                }
                            // 仅代码标识符起选；空白/行尾空白弹出粘贴菜单
                            if (!pastEnd && WordBoundary.wordRangeAt(line, column) != null) {
                                onSelectWord(lineIndex, column)
                            } else {
                                onBlankContextMenu(lineIndex, column)
                            }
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
                        },
                    )
                },
        )
    }
}

/** 折叠行尾提示：淡色圆角胶囊 + 中点省略，不改动行文本以免干扰布局/输入。 */
@Composable
private fun FoldEllipsisBadge(
    fontSize: Int,
    lineHeightDp: androidx.compose.ui.unit.Dp,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .height((lineHeightDp.value * 0.72f).dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(color.copy(alpha = 0.14f))
                .padding(horizontal = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "···",
            color = color.copy(alpha = 0.85f),
            fontSize = (fontSize * 0.85f).sp,
            fontFamily = editorFont,
            letterSpacing = 1.5.sp,
            maxLines = 1,
        )
    }
}

/**
 * 行号列活动行号：独立小组件读 [EditorCursorState.line]，
 * 把光标换行时的重组范围收敛到这一个 Text（而非整个编辑器作用域）。
 */
@Composable
private fun ActiveLineNumberText(
    cursor: EditorCursorState,
    color: Color,
    fontSize: TextUnit,
    lineHeight: TextUnit,
) {
    Text(
        text = (cursor.line + 1).toString(),
        color = color,
        fontSize = fontSize,
        fontFamily = editorFont,
        lineHeight = lineHeight,
        textAlign = TextAlign.End,
        modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
    )
}

/**
 * [InputLayer] 宿主：把「无选区跟随光标 / 有选区冻结」的组合读收敛到本小作用域，
 * 避免在 NativeCodeEditor 大作用域里组合读 cursor（否则每次点击整树失效）。
 */
@Composable
private fun EditorInputLayerHost(
    cursor: EditorCursorState,
    hasSelection: Boolean,
    isReadOnly: Boolean,
    frozenLine: State<Int>,
    frozenColumn: State<Int>,
    lines: List<String>,
    tabSize: Int,
    fontSize: Int,
    lineHeightSp: TextUnit,
    theme: EditorTheme,
    focusRequester: FocusRequester,
    onLineContentChange: (lineIndex: Int, newLineText: String) -> Unit,
    onCursorChange: (line: Int, column: Int) -> Unit,
    onEnterKey: (line: Int, column: Int) -> Unit,
    onPasteText: (String) -> Unit,
    horizontalScrollState: ScrollState,
    modifier: Modifier = Modifier,
) {
    val lineIndex = if (!hasSelection) cursor.line else frozenLine.value
    val column = if (!hasSelection) cursor.column else frozenColumn.value
    InputLayer(
        line = lines.getOrNull(lineIndex) ?: "",
        cursorColumn = column,
        lineIndex = lineIndex,
        tabSize = tabSize,
        fontSize = fontSize,
        lineHeightSp = lineHeightSp,
        theme = theme,
        focusRequester = focusRequester,
        acceptInput = !hasSelection && !isReadOnly,
        onLineContentChange = onLineContentChange,
        onCursorChange = onCursorChange,
        onEnterKey = onEnterKey,
        onPasteText = onPasteText,
        horizontalScrollState = horizontalScrollState,
        modifier = modifier,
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
    horizontalScrollState: ScrollState,
    modifier: Modifier = Modifier,
) {
    val initialCol = cursorColumn.coerceIn(0, line.length)
    val textFieldState =
        rememberTextFieldState(
            initialText = line,
            initialSelection = TextRange(initialCol),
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
    // 只读或选区中时跳过：该层透明不可见，移动光标再重排 BasicTextField 纯属浪费（卡顿来源）。
    LaunchedEffect(line, cursorColumn, acceptInput) {
        if (!acceptInput) return@LaunchedEffect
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
                                    nlIndex.coerceIn(0, left.length),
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
                                nlIndex.coerceIn(0, left.length),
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
                lineHeight = lineHeightSp,
            ),
        cursorBrush = SolidColor(Color.Transparent),
        // MultiLine(1,1)：允许 IME 短暂写入 `\n` 以便检测回车；视觉仍限制单行高度
        lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 1, maxHeightInLines = 1),
        keyboardOptions =
            KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.None,
            ),
        modifier =
            Modifier
                // 横向拖拽放行给横向滚动：当前行被 InputLayer 整行覆盖，否则横向手势会被
                // BasicTextField 吞掉导致「当前行区域滑不动」。纵向拖拽/点击不消费，下传处理光标。
                .pointerInput(horizontalScrollState) {
                    detectHorizontalDragGestures(
                        onDragStart = {},
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            horizontalScrollState.dispatchRawDelta(-dragAmount)
                        },
                    )
                }.then(modifier)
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
                                start + spaces.length,
                            )
                        }
                        true
                    } else {
                        false
                    }
                },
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
    cursor: EditorCursorState,
    isReadOnly: Boolean,
    handlesVisible: Boolean = true,
    lines: List<String>,
    foldViewport: FoldViewport,
    lineLayouts: LineLayoutStore,
    contentListState: androidx.compose.foundation.lazy.LazyListState,
    lineHeightPx: Float,
    fontSize: Int,
    theme: EditorTheme,
    horizontalScrollOffset: Float,
    onCursorChange: (line: Int, column: Int) -> Unit,
    onSelectionHandleDragged: (anchorLine: Int, anchorCol: Int, dragLine: Int, dragCol: Int) -> Unit,
    onSelectionCleared: () -> Unit = {},
    onHandleDragActiveChange: (Boolean) -> Unit = {},
    onDragSelectionPreview: (SelectionRange?) -> Unit = {},
    modifier: Modifier = Modifier,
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
    var dragStartLayouts by remember { mutableStateOf<LineLayoutStore>(LineLayoutStore()) }

    // 行顶 Y：依赖滚动位置，仅在 Canvas 绘制 / offset 布局作用域内读取，
    // 因此滚动时只触发重绘/重布局，不触发本组件重组（避免每帧重组导致卡顿）
    fun lineTopY(line: Int): Float {
        val vis = foldViewport.visibleAt(line)
        if (vis < 0) return -10_000f
        return -contentListState.firstVisibleItemScrollOffset.toFloat() +
            (vis - contentListState.firstVisibleItemIndex) * lineHeightPx
    }

    // 拖拽期间使用冻结的布局快照，避免选区更新导致手柄位置闪烁
    fun effectiveLayouts(): LineLayoutStore = if (dragging && dragStartLayouts.isNotEmpty()) dragStartLayouts else lineLayouts

    fun colX(
        line: Int,
        col: Int,
    ): Float {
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
                charWidth = charW,
            ) - horizontalScrollOffset
        }.getOrDefault(col.coerceIn(0, textLen) * charW - horizontalScrollOffset)
    }

    fun mapDrag(pos: Offset): Pair<Int, Int> =
        mapToLineCol(
            Offset(pos.x + horizontalScrollOffset, pos.y),
            lines,
            foldViewport,
            effectiveLayouts(),
            contentListState,
            lineHeightPx,
        )

    fun beginDrag(
        anchorLine: Int,
        anchorCol: Int,
        which: DraggingHandle,
    ) {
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
        dragStartLayouts = lineLayouts
        onHandleDragActiveChange(true)
    }

    fun endDrag() {
        val (aL, aC) = anchor
        val (dL, dC) = dragActiveEnd
        val wasSelectionDrag = draggingWhich != DraggingHandle.None
        val collapsedSel =
            wasSelectionDrag &&
                !SelectionRange(aL, aC, dL, dC).normalize().isNotEmpty()
        if (wasSelectionDrag && !collapsedSel) {
            onSelectionHandleDragged(aL, aC, dL, dC)
        }
        dragging = false
        draggingWhich = DraggingHandle.None
        dragPointerY = null
        dragStartLayouts = LineLayoutStore()
        onDragSelectionPreview(null)
        onHandleDragActiveChange(false)
        if (wasSelectionDrag) {
            if (collapsedSel) {
                // 手柄拖到重合：视为取消选区，不保留空选区、不弹菜单
                onSelectionCleared()
                onCursorChange(dL, dC)
            } else {
                SelectionRange(aL, aC, dL, dC).normalize().let { n ->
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
                    // 语义求值期读 snapshot state：光标移动只触发语义失效，不触发重组
                    contentDescription = "editor-cursor-${cursor.line}:${cursor.column}"
                },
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
                    DraggingHandle.Start -> {
                        if (isStartHandle) dragActiveEnd else anchor
                    }

                    DraggingHandle.End -> {
                        if (isStartHandle) anchor else dragActiveEnd
                    }

                    DraggingHandle.None -> {
                        if (isStartHandle) {
                            sel.startLine to sel.startCol
                        } else {
                            sel.endLine to sel.endCol
                        }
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
                onDragTo = { dispatchSelection(it) },
            )
            DraggableHandle(
                hotspotXProvider = { colX(endLine, endCol) },
                lineTopProvider = { lineTopY(endLine) },
                lineHeightPx = lineHeightPx,
                onDragStart = {
                    beginDrag(sel.startLine, sel.startCol, DraggingHandle.End)
                },
                onDragEnd = { endDrag() },
                onDragTo = { dispatchSelection(it) },
            )
        } else {
            // 只读与编辑均显示插入符+水珠（只读不可拖）
            // 光标坐标经 provider 在布局阶段读取：点击移动光标只触发重定位，不重组
            DraggableHandle(
                hotspotXProvider = { colX(cursor.line, cursor.column) },
                lineTopProvider = { lineTopY(cursor.line) },
                lineHeightPx = lineHeightPx,
                draggable = !isReadOnly,
                onDragStart = {
                    beginDrag(cursor.line, cursor.column, DraggingHandle.None)
                },
                onDragEnd = { endDrag() },
                onDragTo = { dispatchCursor(it) },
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
    onDragTo: (viewportPos: Offset) -> Unit,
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
            (curBoxTopProvider() - grabAbovePx).roundToInt(),
        )

    Box(
        modifier =
            Modifier
                .offset {
                    val base = if (isDragging) frozenTopLeft ?: liveTopLeft() else liveTopLeft()
                    val delta =
                        if (isDragging) {
                            IntOffset(dragDelta.x.roundToInt(), dragDelta.y.roundToInt())
                        } else {
                            IntOffset.Zero
                        }
                    base + delta
                }.size(touchWidth, (touchHeightPx / density.density).dp)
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
                                            base.y + dragDelta.y + grabAbovePx,
                                        ),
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
                                },
                            )
                        }
                    } else {
                        Modifier
                    },
                ),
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
                cap = StrokeCap.Round,
            )
            // 水珠接在行底，与竖线同 X
            drawCircle(color = color, radius = ballR, center = Offset(cx, ballCenterY))
        }
    }
}

/**
 * 调用平台选区菜单：有选区时为复制/剪切/粘贴/全选；空白处为粘贴/全选。
 * 拖选过程中 [visible]=false 时隐藏。
 */
@Composable
private fun SystemSelectionToolbar(
    selection: SelectionRange?,
    caretPaste: Pair<Int, Int>? = null,
    visible: Boolean,
    lines: List<String>,
    foldViewport: FoldViewport,
    lineLayouts: LineLayoutStore,
    contentListState: LazyListState,
    lineHeightPx: Float,
    horizontalScrollOffset: Float,
    isReadOnly: Boolean,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onPaste: () -> Unit,
    onSelectAll: () -> Unit,
    onTranslate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val translateLabel = stringResource(Res.string.editor_translate)
    val sel = selection?.normalize()?.takeIf { it.isNotEmpty() }
    val pasteOnly = sel == null && caretPaste != null
    val textToolbar =
        rememberSelectionTextToolbar(
            translateLabel = translateLabel,
            onTranslate = onTranslate,
            showTranslate = !pasteOnly,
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

    LaunchedEffect(
        visible,
        selection,
        caretPaste,
        layoutCoords,
        contentListState.firstVisibleItemIndex,
        contentListState.firstVisibleItemScrollOffset,
        horizontalScrollOffset,
        lines.size,
        foldViewport,
    ) {
        val coords = layoutCoords
        if (!visible || coords == null || !coords.isAttached) {
            textToolbar.hide()
            return@LaunchedEffect
        }
        val anchorSel = sel
        val caret = caretPaste
        if (anchorSel == null && caret == null) {
            textToolbar.hide()
            return@LaunchedEffect
        }
        val firstIndex = contentListState.firstVisibleItemIndex
        val firstOffset = contentListState.firstVisibleItemScrollOffset

        fun lineTop(line: Int): Float {
            val vis = foldViewport.visibleAt(line)
            if (vis < 0) return -10_000f
            return -firstOffset.toFloat() + (vis - firstIndex) * lineHeightPx
        }

        fun colX(
            line: Int,
            col: Int,
        ): Float {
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
                } else {
                    fallbackCw
                }
            return runCatching {
                caretXBeforeScroll(
                    column = col,
                    textLength = textLen,
                    layoutLength = layoutLen,
                    cursorRectLeft = { safe -> lr.getCursorRect(safe).left },
                    charWidth = charW,
                ) - horizontalScrollOffset
            }.getOrDefault(col.coerceIn(0, textLen) * charW - horizontalScrollOffset)
        }
        val top: Float
        val bottom: Float
        val left: Float
        val right: Float
        if (anchorSel != null) {
            top = lineTop(anchorSel.startLine)
            bottom = lineTop(anchorSel.endLine) + lineHeightPx
            left = minOf(colX(anchorSel.startLine, anchorSel.startCol), colX(anchorSel.endLine, anchorSel.endCol))
            right =
                maxOf(colX(anchorSel.startLine, anchorSel.startCol), colX(anchorSel.endLine, anchorSel.endCol))
                    .coerceAtLeast(left + 1f)
        } else {
            val (cl, cc) = caret!!
            top = lineTop(cl)
            bottom = top + lineHeightPx
            left = colX(cl, cc)
            right = left + 1f
        }
        val topLeft = coords.localToWindow(Offset(left, top))
        val bottomRight = coords.localToWindow(Offset(right, bottom))
        val rect =
            androidx.compose.ui.geometry.Rect(
                left = topLeft.x,
                top = topLeft.y,
                right = bottomRight.x,
                bottom = bottomRight.y,
            )
        val hasSelection = anchorSel != null
        textToolbar.showMenu(
            rect = rect,
            onCopyRequested =
                if (hasSelection) {
                    {
                        latestOnCopy()
                        textToolbar.hide()
                    }
                } else {
                    null
                },
            onPasteRequested =
                if (!isReadOnly) {
                    {
                        latestOnPaste()
                        textToolbar.hide()
                    }
                } else {
                    null
                },
            onCutRequested =
                if (hasSelection && !isReadOnly) {
                    {
                        latestOnCut()
                        textToolbar.hide()
                    }
                } else {
                    null
                },
            onSelectAllRequested = {
                latestOnSelectAll()
            },
        )
    }
}
