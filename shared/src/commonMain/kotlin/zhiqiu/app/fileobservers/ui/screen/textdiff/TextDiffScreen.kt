package zhiqiu.app.fileobservers.ui.screen.textdiff

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.ScreenKey
import cafe.adriel.voyager.core.screen.uniqueScreenKey
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.diff_ignore_whitespace
import fileobserverskm.shared.generated.resources.diff_nav_next
import fileobserverskm.shared.generated.resources.diff_nav_prev
import fileobserverskm.shared.generated.resources.diff_title
import fileobserverskm.shared.generated.resources.diff_unified_view
import fileobserverskm.shared.generated.resources.editor_back
import fileobserverskm.shared.generated.resources.editor_save
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.core.diff.BlockSyncAction
import zhiqiu.app.fileobservers.core.diff.DiffResult
import zhiqiu.app.fileobservers.core.diff.DiffType
import zhiqiu.app.fileobservers.core.diff.SideProjection
import zhiqiu.app.fileobservers.core.diff.SyncSide
import zhiqiu.app.fileobservers.core.diff.SyncTarget
import zhiqiu.app.fileobservers.core.diff.buildSideProjections
import zhiqiu.app.fileobservers.ui.platform.PlatformBackHandler
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.render.EditorTheme
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.highlight.HighlightCache



import zhiqiu.app.fileobservers.ui.screen.nativeeditor.components.editorFont
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.UnsavedChangesDialog
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.text.EditOp
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorEvent
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorState
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorViewModel

private val DELETE_COLOR = Color(0xFFE57373).copy(alpha = 0.32f)
private val INSERT_COLOR = Color(0xFF81C784).copy(alpha = 0.32f)
private val MODIFY_COLOR = Color(0xFFFFD54F).copy(alpha = 0.32f)

// 文本对比：内容不同的行使用整行背景色
private val DIFF_LINE_BG = Color(0xFFF44336).copy(alpha = 0.18f)

// 行内差异字符高亮（DELETE/INSERT 使用）
private val DIFF_INLINE_BG_LEFT = Color(0xFFFFCDD2) // 红色背景（删除部分）
private val DIFF_INLINE_TEXT_LEFT = Color(0xFFD32F2F) // 深红色文字
private val DIFF_INLINE_BG_RIGHT = Color(0xFFC8E6C9) // 绿色背景（新增部分）
private val DIFF_INLINE_TEXT_RIGHT = Color(0xFF388E3C) // 深绿色文字

// 行首同步箭头尺寸（gutter 槽位宽度与之一致）
private val DIFF_SYNC_ARROW_SIZE = 20.dp

class TextDiffScreen(
        private val leftPath: String,
        private val rightPath: String,
) : Screen {
    override val key: ScreenKey = uniqueScreenKey

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        TextDiffScreenContent(
                leftPath = leftPath,
                rightPath = rightPath,
                onBack = { navigator.pop() },
        )
    }
}

@Composable
fun TextDiffScreenContent(
        leftPath: String,
        rightPath: String,
        onBack: () -> Unit,
) {
    val leftVm = remember { NativeEditorViewModel() }
    val rightVm = remember { NativeEditorViewModel() }
    val diffVm = remember(leftVm, rightVm) { TextDiffViewModel(leftVm.state, rightVm.state) }
    val diffListState = rememberLazyListState()
    val ui by diffVm.uiState.collectAsState()
    val stateLeft by leftVm.state.collectAsState()
    val stateRight by rightVm.state.collectAsState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(leftPath) { leftVm.onEvent(NativeEditorEvent.LoadFile(leftPath)) }
    LaunchedEffect(rightPath) { rightVm.onEvent(NativeEditorEvent.LoadFile(rightPath)) }

    var swapped by remember { mutableStateOf(false) }
    fun flip(side: SyncSide): SyncSide =
            if (swapped)
                    when (side) {
                        SyncSide.LEFT -> SyncSide.RIGHT
                        SyncSide.RIGHT -> SyncSide.LEFT
                    }
            else side

    var showUnsaved by remember { mutableStateOf(false) }
    val saveAndExit: () -> Unit = {
        scope.launch {
            if (stateLeft.isModified) leftVm.save()
            if (stateRight.isModified) rightVm.save()
            onBack()
        }
    }
    PlatformBackHandler(enabled = true) {
        if (stateLeft.isModified || stateRight.isModified) showUnsaved = true else onBack()
    }

    val projections =
            remember(ui.result, stateLeft.contentRevision, stateRight.contentRevision) {
                ui.result?.ops?.let {
                    buildSideProjections(
                            it,
                            stateLeft.content.getLines(),
                            stateRight.content.getLines()
                    )
                }
            }
    val effProjections =
            projections?.let { if (swapped) it.second to it.first else it.first to it.second }
    LaunchedEffect(ui.scrollTarget) {
        ui.scrollTarget?.let { (l, r) ->
            val target =
                    projections?.let { p ->
                        (if (l >= 0) p.first.realToDisplay.getOrNull(l) else null)
                                ?: (if (r >= 0) p.second.realToDisplay.getOrNull(r) else null) ?: 0
                    }
                            ?: l.coerceAtLeast(0)
            diffListState.scrollToItem(target)
            diffVm.consumeScrollTarget()
        }
    }

    val theme = if (isSystemInDarkTheme()) EditorTheme.dark() else EditorTheme.light()

    val effLeftVm = if (swapped) rightVm else leftVm
    val effRightVm = if (swapped) leftVm else rightVm
    val effStateLeft = if (swapped) stateRight else stateLeft
    val effStateRight = if (swapped) stateLeft else stateRight
    val effLeftPath = if (swapped) rightPath else leftPath
    val effRightPath = if (swapped) leftPath else rightPath

    Scaffold(
            topBar = {
                TextDiffTopBar(
                        ui = ui,
                        stateLeft = effStateLeft,
                        stateRight = effStateRight,
                        leftVm = effLeftVm,
                        rightVm = effRightVm,
                        onBack = {
                            if (stateLeft.isModified || stateRight.isModified) showUnsaved = true
                            else onBack()
                        },
                        onSave = saveAndExit,
                        onEvent = diffVm::onEvent,
                )
            },
            modifier = Modifier.fillMaxSize(),
    ) { inner ->
        Column(
                Modifier.fillMaxSize()
                        .padding(inner)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .imePadding(),
        ) {
            val rawLeftBg =
                    remember(ui.result, stateLeft.contentRevision) {
                        diffLineBackground(ui.result, true)
                    }
            val rawRightBg =
                    remember(ui.result, stateRight.contentRevision) {
                        diffLineBackground(ui.result, false)
                    }
            val rawLeftInline = remember(ui.result) { diffInlineHighlights(ui.result, true) }
            val rawRightInline = remember(ui.result) { diffInlineHighlights(ui.result, false) }
            val leftBg = if (swapped) rawRightBg else rawLeftBg
            val rightBg = if (swapped) rawLeftBg else rawRightBg
            val leftInline = if (swapped) rawRightInline else rawLeftInline
            val rightInline = if (swapped) rawLeftInline else rawRightInline

            // 整块同步动作：每个 diff 块一个动作，箭头落在块首显示行
            val blockActions = remember(ui.result) { textDiffSyncActions(ui.result) }
            // 把块动作映射到块首显示行（含 gap 对齐），每个 block 仅一个箭头
            val rawLeftSync =
                    remember(ui.result, projections) {
                        buildMap {
                            val p = projections?.first ?: return@buildMap
                            for (a in blockActions) if (a.arrowSide == SyncSide.LEFT) {
                                val d = p.realToDisplay.getOrNull(a.srcLines.first) ?: continue
                                if (d >= 0) put(d, a)
                            }
                        }
                    }
            val rawRightSync =
                    remember(ui.result, projections) {
                        buildMap {
                            val p = projections?.second ?: return@buildMap
                            for (a in blockActions) if (a.arrowSide == SyncSide.RIGHT) {
                                val d = p.realToDisplay.getOrNull(a.srcLines.first) ?: continue
                                if (d >= 0) put(d, a)
                            }
                        }
                    }
            val leftSync = if (swapped) rawRightSync else rawLeftSync
            val rightSync = if (swapped) rawLeftSync else rawRightSync

            val leftHighlight = if (swapped) rightVm.highlightCache else leftVm.highlightCache
            val rightHighlight = if (swapped) leftVm.highlightCache else rightVm.highlightCache

            if (ui.unifiedView) {
                TextUnifiedDiffView(
                        result = ui.result,
                        leftLines = stateLeft.content.getLines(),
                        rightLines = stateRight.content.getLines(),
                        modifier = Modifier.fillMaxSize().weight(1f),
                )
            } else if (effProjections != null) {
                TextAlignedDiffPane(
                        leftProj = effProjections.first,
                        rightProj = effProjections.second,
                        leftBg = leftBg,
                        rightBg = rightBg,
                        leftInline = leftInline,
                        rightInline = rightInline,
                        leftSync = leftSync,
                        rightSync = rightSync,
                        leftVm = effLeftVm,
                        rightVm = effRightVm,
                        onEdited = { side -> diffVm.noteEdited(flip(side)) },
                        theme = theme,
                        fontSize = effStateLeft.fontSize,
                        leftHighlight = leftHighlight,
                        rightHighlight = rightHighlight,
                        onSyncLeft = { action ->
                            effRightVm.onEvent(buildSyncBlock(effLeftVm, action))
                            diffVm.noteEdited(flip(SyncSide.RIGHT))
                        },
                        onSyncRight = { action ->
                            effLeftVm.onEvent(buildSyncBlock(effRightVm, action))
                            diffVm.noteEdited(flip(SyncSide.LEFT))
                        },
                        listState = diffListState,
                        modifier =
                                Modifier.fillMaxSize()
                                        .weight(1f)
                                        .testTag(TextDiffTestTags.PANE_LEFT),
                )
            } else {
                Box(Modifier.fillMaxSize().weight(1f))
            }
        }
    }

    if (showUnsaved) {
        UnsavedChangesDialog(
                onDismiss = { showUnsaved = false },
                onSaveAndExit = saveAndExit,
                onDiscardAndExit = onBack,
                modifiedItems =
                        buildList {
                            if (stateLeft.isModified) add(stateLeft.fileName)
                            if (stateRight.isModified) add(stateRight.fileName)
                        },
        )
    }
}

@Composable
private fun TextDiffTopBar(
        ui: TextDiffUiState,
        stateLeft: NativeEditorState,
        stateRight: NativeEditorState,
        leftVm: NativeEditorViewModel,
        rightVm: NativeEditorViewModel,
        onBack: () -> Unit,
        onSave: () -> Unit,
        onEvent: (TextDiffEvent) -> Unit,
) {
    val undoVm =
            when (ui.lastEditedSide) {
                SyncSide.LEFT -> leftVm
                SyncSide.RIGHT -> rightVm
                null -> null
            }
    TopAppBar(
            title = {
                Column {
                    Text(stringResource(Res.string.diff_title))
                    Text(
                            "${stateLeft.fileName} ↔ ${stateRight.fileName}",
                            style = MaterialTheme.typography.labelSmall,
                    )
                }
            },
            navigationIcon = {
                IconButton(onBack) {
                    Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            stringResource(Res.string.editor_back)
                    )
                }
            },
            actions = {
                Text(
                        "${ui.currentBlock}/${ui.diffBlockCount}",
                        Modifier.testTag(TextDiffTestTags.COUNT_BADGE).padding(horizontal = 8.dp),
                )
                if (ui.computing) {
                    CircularProgressIndicator(
                            Modifier.width(18.dp).padding(4.dp),
                            strokeWidth = 2.dp
                    )
                }
                TooltipAction(
                        tooltip = stringResource(Res.string.diff_nav_prev),
                        onClick = { onEvent(TextDiffEvent.PrevDiff) },
                        enabled = true,
                        modifier = Modifier.testTag(TextDiffTestTags.NAV_PREV),
                ) { Icon(Icons.Filled.ArrowUpward, stringResource(Res.string.diff_nav_prev)) }
                TooltipAction(
                        tooltip = stringResource(Res.string.diff_nav_next),
                        onClick = { onEvent(TextDiffEvent.NextDiff) },
                        enabled = true,
                        modifier = Modifier.testTag(TextDiffTestTags.NAV_NEXT),
                ) { Icon(Icons.Filled.ArrowDownward, stringResource(Res.string.diff_nav_next)) }
                TooltipAction(
                        tooltip = stringResource(Res.string.editor_save),
                        onClick = onSave,
                        enabled = true,
                        modifier = Modifier.testTag(TextDiffTestTags.SAVE),
                ) { Icon(Icons.Filled.Save, stringResource(Res.string.editor_save)) }
                TooltipAction(
                        tooltip = "Undo",
                        onClick = { undoVm?.onEvent(NativeEditorEvent.Undo) },
                        enabled = undoVm?.state?.value?.canUndo ?: false,
                        modifier = Modifier.testTag(TextDiffTestTags.UNDO),
                ) { Icon(Icons.Filled.Undo, "Undo") }
                TooltipAction(
                        tooltip = "Redo",
                        onClick = { undoVm?.onEvent(NativeEditorEvent.Redo) },
                        enabled = undoVm?.state?.value?.canRedo ?: false,
                        modifier = Modifier.testTag(TextDiffTestTags.REDO),
                ) { Icon(Icons.Filled.Redo, "Redo") }
                TooltipAction(
                        tooltip = stringResource(Res.string.diff_unified_view),
                        onClick = { onEvent(TextDiffEvent.ToggleView) },
                        enabled = true,
                        modifier = Modifier.testTag(TextDiffTestTags.TOGGLE_VIEW),
                ) { Icon(Icons.Filled.ViewColumn, stringResource(Res.string.diff_unified_view)) }
                TooltipAction(
                        tooltip = stringResource(Res.string.diff_ignore_whitespace),
                        onClick = { onEvent(TextDiffEvent.ToggleIgnoreWhitespace) },
                        enabled = true,
                        modifier = Modifier.testTag(TextDiffTestTags.TOGGLE_IGNORE_WS),
                ) {
                    Icon(Icons.Filled.SwapHoriz, stringResource(Res.string.diff_ignore_whitespace))
                }
            },
    )
}

@Composable
private fun TooltipAction(
    tooltip: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = rememberTooltipState()
    TooltipBox(
        state = state,
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(),
        tooltip = { Text(tooltip) },
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
        ) { content() }
    }
}

/**
 * 由块同步动作构造对侧单次合并事件：整块一行到位，仅触发一次高亮重建（NFR-001）， 且只压入一个块级 undo 记录（[EditOp.Block]），避免 K 行逐行推送导致的 O(K·n)
 * 卡顿。
 */
private fun buildSyncBlock(
        vm: NativeEditorViewModel,
        action: BlockSyncAction,
): NativeEditorEvent.SyncBlock {
    val srcLines = vm.state.value.content.getLines()
    val texts =
            srcLines.subList(
                            action.srcLines.first,
                            (action.srcLines.last + 1).coerceAtMost(srcLines.size)
                    )
                    .toList()
    val (start, replaceCount) =
            when (val t = action.target) {
                is SyncTarget.Replace -> t.range.first to t.range.count()
                is SyncTarget.Insert -> t.atLine to 0
            }
    return NativeEditorEvent.SyncBlock(start, replaceCount, texts)
}

/** 纯函数：在 [at] 位置插入一行（越界自动夹到首/尾）。 */
internal fun insertLineAt(lines: List<String>, at: Int, text: String): List<String> {
    val out = ArrayList<String>(lines.size + 1)
    out.addAll(lines)
    out.add(at.coerceIn(0, lines.size), text)
    return out
}

private val DIFF_GUTTER_WIDTH = 56.dp
private val DIFF_GAP_BG = Color(0xFF9E9E9E).copy(alpha = 0.10f)

/**
 * 双栏对齐 diff：单一共享 LazyColumn，每行包含左/右两个单元。 通过 [SideProjection] 在缺行一侧插入 gap 占位行，使两栏按显示行 1:1 对齐，
 * 解决「中间插入/删除行后下方整体错位」的问题。
 */
@Composable
private fun TextAlignedDiffPane(
        leftProj: SideProjection,
        rightProj: SideProjection,
        leftBg: (Int) -> Color?,
        rightBg: (Int) -> Color?,
        leftInline: Map<Int, List<IntRange>>,
        rightInline: Map<Int, List<IntRange>>,
        leftSync: Map<Int, BlockSyncAction>,
        rightSync: Map<Int, BlockSyncAction>,
        leftVm: NativeEditorViewModel,
        rightVm: NativeEditorViewModel,
        onEdited: (SyncSide) -> Unit,
        theme: EditorTheme,
        fontSize: Int,
        leftHighlight: HighlightCache,
        rightHighlight: HighlightCache,
        onSyncLeft: (BlockSyncAction) -> Unit,
        onSyncRight: (BlockSyncAction) -> Unit,
        listState: androidx.compose.foundation.lazy.LazyListState,
        modifier: Modifier = Modifier,
) {
    LazyColumn(
            state = listState,
            modifier = modifier,
            contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        items(leftProj.displayLines.size) { d ->
            Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leftSync[d] != null) {
                    Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Sync to right",
                            tint = DIFF_INLINE_TEXT_LEFT,
                            modifier = Modifier
                                    .size(DIFF_SYNC_ARROW_SIZE)
                                    .clickable { onSyncLeft(leftSync[d]!!) }
                                    .testTag("diff_sync_right_$d"),
                    )
                } else {
                    Spacer(Modifier.width(DIFF_SYNC_ARROW_SIZE))
                }
                TextDiffCell(
                        text = leftProj.displayLines[d],
                        real = leftProj.displayToReal[d],
                        bg =
                                if (leftProj.displayToReal[d] >= 0)
                                        leftBg(leftProj.displayToReal[d])
                                else null,
                        inline =
                                if (leftProj.displayToReal[d] >= 0)
                                        leftInline[leftProj.displayToReal[d]]
                                else null,
                        vm = leftVm,
                        side = SyncSide.LEFT,
                        onEdited = onEdited,
                        highlightCache = leftHighlight,
                        theme = theme,
                        fontSize = fontSize,
                        modifier = Modifier.weight(1f),
                )
                VerticalDivider()
                if (rightSync[d] != null) {
                    Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Sync to left",
                            tint = DIFF_INLINE_TEXT_RIGHT,
                            modifier = Modifier
                                    .size(DIFF_SYNC_ARROW_SIZE)
                                    .clickable { onSyncRight(rightSync[d]!!) }
                                    .testTag("diff_sync_left_$d"),
                    )
                } else {
                    Spacer(Modifier.width(DIFF_SYNC_ARROW_SIZE))
                }
                TextDiffCell(
                        text = rightProj.displayLines[d],
                        real = rightProj.displayToReal[d],
                        bg =
                                if (rightProj.displayToReal[d] >= 0)
                                        rightBg(rightProj.displayToReal[d])
                                else null,
                        inline =
                                if (rightProj.displayToReal[d] >= 0)
                                        rightInline[rightProj.displayToReal[d]]
                                else null,
                        vm = rightVm,
                        side = SyncSide.RIGHT,
                        onEdited = onEdited,
                        highlightCache = rightHighlight,
                        theme = theme,
                        fontSize = fontSize,
                        modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun TextDiffCell(
        text: String?,
        real: Int,
        bg: Color?,
        inline: List<IntRange>?,
        vm: NativeEditorViewModel,
        side: SyncSide,
        onEdited: (SyncSide) -> Unit,
        highlightCache: HighlightCache,
        theme: EditorTheme,
        fontSize: Int,
        modifier: Modifier = Modifier,
) {
    val cellStyle =
            TextStyle(
                    fontFamily = editorFont,
                    fontSize = fontSize.sp,
                    lineHeight = (fontSize * 1.4f).sp,
            )
    if (text == null) {
        // 该侧无对应行：gap 占位，高度与真实行一致以保持对齐（只读，不接受输入）。
        Text(
                text = "",
                style = cellStyle,
                modifier =
                        modifier.fillMaxWidth()
                                .background(DIFF_GAP_BG)
                                .padding(start = DIFF_GUTTER_WIDTH + 4.dp),
        )
        return
    }
    Row(
            modifier = modifier.fillMaxWidth().background(bg ?: Color.Transparent),
            verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
                Modifier.width(DIFF_GUTTER_WIDTH).fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                    text = "${real + 1}",
                    modifier = Modifier.padding(start = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val annotated =
                remember(real, text, theme, inline) {
                    val base = highlightCache.getAnnotatedLine(real, text, theme)
                    if (inline.isNullOrEmpty()) {
                        base
                    } else {
                        // 所有差异类型统一使用红色标识
                        // 使用红色文字颜色而不是背景色
                        buildAnnotatedString {
                            append(base)
                            for (r in inline) {
                                val s = r.first.coerceIn(0, text.length)
                                val e = (r.last + 1).coerceIn(0, text.length)
                                if (e > s) addStyle(SpanStyle(color = DIFF_INLINE_TEXT_LEFT), s, e)
                            }
                        }
                    }
                }
        // 真实行格可编辑：底层为语法/差异高亮文本，上层为透明 BasicTextField（仅光标与输入）。
        // 两者共用同一 typography，保证光标与字符严格重叠；外部文本变更经 DiffLineEdit 回读同步。
        key(real) {
            Box(
                    modifier = Modifier.padding(start = 8.dp).weight(1f, fill = false),
            ) {
                Text(
                        text = annotated,
                        style = cellStyle,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        modifier =
                                Modifier.fillMaxSize()
                                        .testTag("diff_annot_${side.name}_$real"),
                )
                DiffLineEdit(
                        line = text,
                        lineIndex = real,
                        caretColor = theme.foreground,
                        fontSize = fontSize,
                        onLineChange = { _, newText ->
                            vm.onEvent(NativeEditorEvent.LineContentChanged(real, newText))
                            onEdited(side)
                        },
                        onEnter = { _, col ->
                            vm.onEvent(NativeEditorEvent.EnterPressed(real, col))
                            onEdited(side)
                        },
                        onCursor = { _, col ->
                            vm.onEvent(NativeEditorEvent.CursorMoved(real, col))
                        },
                        modifier =
                                Modifier.fillMaxSize()
                                        .testTag("diff_edit_${side.name}_$real"),
                )
            }
        }
    }
}

/**
 * 单行可编辑输入层（对齐网格单格）。
 *
 * 用透明文字的 [BasicTextField]（`TextFieldState` 新 API，规避 Android 上
 * `BasicTextField(TextFieldValue)` 的 IME 崩溃路径）叠加在高亮文本之上，只负责光标与输入；
 * 输入变化转发给 [NativeEditorViewModel]：普通修改走 [NativeEditorEvent.LineContentChanged]，
 * 回车拆行走 [NativeEditorEvent.EnterPressed]，光标移动走 [NativeEditorEvent.CursorMoved]。
 *
 * 外部队列（撤销 / 块同步 / 行号重排）写入的文本由 `LaunchedEffect(line)` 同步进输入框，
 * 仅在内容不一致时覆盖，避免输入闪烁。
 */
@Composable
internal fun DiffLineEdit(
        line: String,
        lineIndex: Int,
        caretColor: Color,
        fontSize: Int,
        onLineChange: (Int, String) -> Unit,
        onEnter: (Int, Int) -> Unit,
        onCursor: (Int, Int) -> Unit,
        modifier: Modifier = Modifier,
) {
    val textField =
            rememberTextFieldState(
                    initialText = line,
                    initialSelection = TextRange(line.length),
            )

    val currentLine by rememberUpdatedState(line)
    val currentLineIndex by rememberUpdatedState(lineIndex)
    val latestOnLineChange by rememberUpdatedState(onLineChange)
    val latestOnEnter by rememberUpdatedState(onEnter)
    val latestOnCursor by rememberUpdatedState(onCursor)

    // 外部变更（撤销 / 块同步 / 行号重排）同步进输入框；仅文本不一致时覆盖，避免输入闪烁。
    LaunchedEffect(line) {
        if (textField.text.toString() != line) {
            val col = textField.selection?.start?.coerceIn(0, line.length) ?: 0
            textField.edit {
                replace(0, length, line)
                placeCursorBeforeCharAt(col)
            }
        }
    }

    // 观察用户输入：文本变化 → 行内容变更；IME 短暂写入 '\n' → 拆行事件；光标 → CursorMoved。
    LaunchedEffect(textField) {
        snapshotFlow { textField.text.toString() to textField.selection }
            .distinctUntilChanged()
            .collect { (newText, selection) ->
                val sel = selection ?: return@collect
                val nlIndex = newText.indexOf('\n')
                if (nlIndex >= 0) {
                    latestOnEnter(currentLineIndex, nlIndex)
                    val left = newText.substring(0, nlIndex)
                    if (textField.text.toString() != left) {
                        textField.edit {
                            replace(0, length, left)
                            placeCursorBeforeCharAt(nlIndex.coerceIn(0, left.length))
                        }
                    }
                    return@collect
                }
                if (newText != currentLine) {
                    latestOnLineChange(currentLineIndex, newText)
                }
                // 光标取选区末端（折叠时 start==end），与现有编辑 InputLayer 一致
                val caretCol = if (sel.collapsed) sel.start else sel.max
                latestOnCursor(currentLineIndex, caretCol)
            }
    }

    BasicTextField(
        state = textField,
        textStyle =
                TextStyle(
                        color = Color.Transparent,
                        fontSize = fontSize.sp,
                        fontFamily = editorFont,
                        lineHeight = (fontSize * 1.4f).sp,
                ),
        cursorBrush = SolidColor(caretColor),
        // MultiLine(1,1)：允许 IME 短暂写入 '\n' 以便检测回车；视觉仍限制单行高度
        lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 1, maxHeightInLines = 1),
        keyboardOptions =
                KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.None,
                ),
        modifier = modifier,
    )
}

private data class UnifiedRow(val type: DiffType, val text: String, val lineNo: Int)

@Composable
private fun TextUnifiedDiffView(
        result: DiffResult?,
        leftLines: List<String>,
        rightLines: List<String>,
        modifier: Modifier = Modifier,
) {
    val rows =
            remember(result) {
                buildList<UnifiedRow> {
                    if (result == null) {
                        leftLines.forEachIndexed { i, t ->
                            add(UnifiedRow(DiffType.EQUAL, t, i + 1))
                        }
                        return@buildList
                    }
                    var li = 0
                    var ri = 0
                    for (b in result.blocks) {
                        while (li < b.leftRange.first && ri < b.rightRange.first) {
                            add(UnifiedRow(DiffType.EQUAL, leftLines[li], li + 1))
                            li++
                            ri++
                        }
                        when (b.type) {
                            DiffType.MODIFY -> {
                                add(
                                        UnifiedRow(
                                                DiffType.DELETE,
                                                leftLines[b.leftRange.first],
                                                b.leftRange.first + 1
                                        )
                                )
                                add(
                                        UnifiedRow(
                                                DiffType.INSERT,
                                                rightLines[b.rightRange.first],
                                                b.rightRange.first + 1
                                        )
                                )
                                li = b.leftRange.last + 1
                                ri = b.rightRange.last + 1
                            }
                            DiffType.DELETE -> {
                                add(
                                        UnifiedRow(
                                                DiffType.DELETE,
                                                leftLines[b.leftRange.first],
                                                b.leftRange.first + 1
                                        )
                                )
                                li = b.leftRange.last + 1
                            }
                            DiffType.INSERT -> {
                                add(
                                        UnifiedRow(
                                                DiffType.INSERT,
                                                rightLines[b.rightRange.first],
                                                b.rightRange.first + 1
                                        )
                                )
                                ri = b.rightRange.last + 1
                            }
                            else -> {}
                        }
                    }
                    while (li < leftLines.size && ri < rightLines.size) {
                        add(UnifiedRow(DiffType.EQUAL, leftLines[li], li + 1))
                        li++
                        ri++
                    }
                }
            }
    LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        items(rows.size) { i ->
            val row = rows[i]
            val bg =
                    when (row.type) {
                        DiffType.DELETE -> DELETE_COLOR
                        DiffType.INSERT -> INSERT_COLOR
                        DiffType.MODIFY -> DIFF_LINE_BG // 所有差异类型统一使用红色标识
                        else -> Color.Transparent
                    }
            Row(
                    Modifier.fillMaxWidth()
                            .background(bg)
                            .padding(horizontal = 8.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                        "${row.lineNo}",
                        Modifier.width(48.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                )
                val sign =
                        when (row.type) {
                            DiffType.DELETE -> "-"
                            DiffType.INSERT -> "+"
                            else -> " "
                        }
                Text(sign, Modifier.width(16.dp))
                Text(row.text, softWrap = false, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun diffLineBackground(result: DiffResult?, isLeft: Boolean): (Int) -> Color? {
    if (result == null) return { null }
    val map = HashMap<Int, Color>()
    for (b in result.blocks) {
        when (b.type) {
            DiffType.DELETE -> if (isLeft) b.leftRange.forEach { map[it] = DIFF_LINE_BG }
            DiffType.INSERT -> if (!isLeft) b.rightRange.forEach { map[it] = DIFF_LINE_BG }
            DiffType.MODIFY -> {
                // 所有差异类型统一使用红色标识
                if (isLeft) b.leftRange.forEach { map[it] = DIFF_LINE_BG }
                if (!isLeft) b.rightRange.forEach { map[it] = DIFF_LINE_BG }
            }
            else -> {}
        }
    }
    return { map[it] }
}

private fun diffInlineHighlights(result: DiffResult?, isLeft: Boolean): Map<Int, List<IntRange>> {
    if (result == null) return emptyMap()
    val m = HashMap<Int, List<IntRange>>()
    for (b in result.blocks) {
        if (b.type == DiffType.MODIFY) {
            if (isLeft) b.leftInline.forEach { (k, v) -> m[k] = v }
            else b.rightInline.forEach { (k, v) -> m[k] = v }
        }
    }
    return m
}

/**
 * 整块同步动作映射：每个 diff 块收敛为动作，并进一步把**同侧、同类、源行连续**的相邻动作 合并为一个 [BlockSyncAction]
 * （FR-001/FR-008）。例如多行连续插入/删除会被 diff 引擎拆成 逐行块，这里合并回单个箭头，点击整块一次推送。
 */
internal fun textDiffSyncActions(
        result: DiffResult?,
): List<BlockSyncAction> {
    val out = mutableListOf<BlockSyncAction>()
    val res = result ?: return out
    fun add(a: BlockSyncAction) {
        val last = out.lastOrNull()
        if (last != null && last.arrowSide == a.arrowSide && canMergeSync(last, a)) {
            out[out.lastIndex] = mergeSync(last, a)
        } else {
            out += a
        }
    }
    for (b in res.blocks) {
        when (b.type) {
            DiffType.MODIFY -> {
                // 双向可推：左块覆盖右块、右块覆盖左块（行数不等时由 splice 处理）
                add(BlockSyncAction(SyncSide.LEFT, b.leftRange, SyncTarget.Replace(b.rightRange)))
                add(BlockSyncAction(SyncSide.RIGHT, b.rightRange, SyncTarget.Replace(b.leftRange)))
            }

            // DELETE：左侧独有行，整块插入到右侧 anchor 处
            DiffType.DELETE ->
                    add(BlockSyncAction(SyncSide.LEFT, b.leftRange, SyncTarget.Insert(b.anchor)))

            // INSERT：右侧独有行，整块插入到左侧 anchor 处
            DiffType.INSERT ->
                    add(BlockSyncAction(SyncSide.RIGHT, b.rightRange, SyncTarget.Insert(b.anchor)))
            DiffType.EQUAL -> {}
        }
    }
    return out
}

/** 相邻同步动作是否可合并：同类型且源行连续（Replace 还需目标区间连续）。 */
private fun canMergeSync(x: BlockSyncAction, y: BlockSyncAction): Boolean =
        when {
            x.target is SyncTarget.Replace && y.target is SyncTarget.Replace ->
                    x.target.range.last + 1 == y.target.range.first &&
                            x.srcLines.last + 1 == y.srcLines.first
            x.target is SyncTarget.Insert && y.target is SyncTarget.Insert ->
                    x.srcLines.last + 1 == y.srcLines.first
            else -> false
        }

/** 合并相邻同步动作：源行取并集，Replace 目标区间取并集，Insert 沿用首个 anchor。 */
private fun mergeSync(x: BlockSyncAction, y: BlockSyncAction): BlockSyncAction =
        when {
            x.target is SyncTarget.Replace && y.target is SyncTarget.Replace ->
                    BlockSyncAction(
                            x.arrowSide,
                            x.srcLines.first..y.srcLines.last,
                            SyncTarget.Replace(x.target.range.first..y.target.range.last),
                    )
            else ->
                    BlockSyncAction(
                            x.arrowSide,
                            x.srcLines.first..y.srcLines.last,
                            SyncTarget.Insert((x.target as SyncTarget.Insert).atLine),
                    )
        }
