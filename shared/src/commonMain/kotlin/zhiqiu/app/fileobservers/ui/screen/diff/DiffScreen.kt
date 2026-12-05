package zhiqiu.app.fileobservers.ui.screen.diff
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.ViewColumn
import zhiqiu.app.fileobservers.ui.m3.CircularProgressIndicator
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.Scaffold
import zhiqiu.app.fileobservers.ui.m3.TopAppBar
import zhiqiu.app.fileobservers.ui.m3.TooltipBox
import zhiqiu.app.fileobservers.ui.m3.TooltipDefaults
import zhiqiu.app.fileobservers.ui.m3.VerticalDivider
import zhiqiu.app.fileobservers.ui.m3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.core.diff.DiffResult
import zhiqiu.app.fileobservers.core.diff.DiffType
import zhiqiu.app.fileobservers.core.diff.SideProjection
import zhiqiu.app.fileobservers.core.diff.buildSideProjections
import zhiqiu.app.fileobservers.core.diff.SyncSide
import zhiqiu.app.fileobservers.core.diff.SyncTarget
import zhiqiu.app.fileobservers.core.diff.BlockSyncAction
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.diff_ignore_whitespace
import fileobserverskm.shared.generated.resources.diff_nav_next
import fileobserverskm.shared.generated.resources.diff_nav_prev
import fileobserverskm.shared.generated.resources.diff_title
import fileobserverskm.shared.generated.resources.diff_unified_view
import fileobserverskm.shared.generated.resources.editor_back
import fileobserverskm.shared.generated.resources.editor_save
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.UnsavedChangesDialog
import zhiqiu.app.fileobservers.ui.platform.PlatformBackHandler
import zhiqiu.codeeditor.render.EditorTheme

import zhiqiu.codeeditor.highlight.HighlightCache
import zhiqiu.codeeditor.components.editorFont
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.codeeditor.NativeEditorState
import zhiqiu.app.fileobservers.core.util.AppEditorFileBridge
import zhiqiu.codeeditor.NativeEditorViewModel
private val DELETE_COLOR = Color(0xFFE57373).copy(alpha = 0.32f)
private val INSERT_COLOR = Color(0xFF81C784).copy(alpha = 0.32f)
private val MODIFY_COLOR = Color(0xFFFFD54F).copy(alpha = 0.32f)

// 文本对比：内容不同的行使用整行红色背景，行内不同字符用红字
private val DIFF_LINE_BG = Color(0xFFF44336).copy(alpha = 0.18f)
private val DIFF_INLINE_COLOR = Color(0xFFE53935)

// 行首同步箭头尺寸（gutter 槽位宽度与之一致）
private val DIFF_SYNC_ARROW_SIZE = 20.dp

@Composable
fun DiffScreenContent(
    leftPath: String,
    rightPath: String,
    onBack: () -> Unit,
) {
    val leftVm = remember { NativeEditorViewModel(fileBridge = AppEditorFileBridge) }
    val rightVm = remember { NativeEditorViewModel(fileBridge = AppEditorFileBridge) }
    val diffVm = remember(leftVm, rightVm) { DiffViewModel(leftVm.state, rightVm.state) }
    val diffListState = rememberLazyListState()
    val ui by diffVm.uiState.collectAsState()
    val stateLeft by leftVm.state.collectAsState()
    val stateRight by rightVm.state.collectAsState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(leftPath) { leftVm.onEvent(NativeEditorEvent.LoadFile(leftPath)) }
    LaunchedEffect(rightPath) { rightVm.onEvent(NativeEditorEvent.LoadFile(rightPath)) }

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

    val projections = remember(ui.result, stateLeft.contentRevision, stateRight.contentRevision) {
        ui.result?.ops?.let { buildSideProjections(it, stateLeft.content.getLines(), stateRight.content.getLines()) }
    }
    LaunchedEffect(ui.scrollTarget) {
        ui.scrollTarget?.let { (l, r) ->
            val target = projections?.let { p ->
                (if (l >= 0) p.first.realToDisplay.getOrNull(l) else null)
                    ?: (if (r >= 0) p.second.realToDisplay.getOrNull(r) else null)
                    ?: 0
            } ?: l.coerceAtLeast(0)
            diffListState.scrollToItem(target)
            diffVm.consumeScrollTarget()
        }
    }

    val theme = if (isSystemInDarkTheme()) EditorTheme.dark() else EditorTheme.light()

    Scaffold(
        topBar = {
            DiffTopBar(
                ui = ui,
                stateLeft = stateLeft,
                stateRight = stateRight,
                leftVm = leftVm,
                rightVm = rightVm,
                onBack = {
                    if (stateLeft.isModified || stateRight.isModified) showUnsaved = true else onBack()
                },
                onSave = saveAndExit,
                onEvent = diffVm::onEvent,
            )
        },
        modifier = Modifier.fillMaxSize(),
    ) { inner ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            val leftBg = remember(ui.result, stateLeft.contentRevision) { diffLineBackground(ui.result, true) }
            val rightBg = remember(ui.result, stateRight.contentRevision) { diffLineBackground(ui.result, false) }
            val leftInline = remember(ui.result) { diffInlineHighlights(ui.result, true) }
            val rightInline = remember(ui.result) { diffInlineHighlights(ui.result, false) }

            // 整块同步动作：每个 diff 块一个动作，箭头落在块首显示行
            val blockActions = remember(ui.result) { diffSyncActions(ui.result) }
            // 把块动作映射到块首显示行（含 gap 对齐），每个 block 仅一个箭头
            val leftSync = remember(ui.result, projections) {
                buildMap {
                    val p = projections?.first ?: return@buildMap
                    for (a in blockActions) if (a.arrowSide == SyncSide.LEFT) {
                        val d = p.realToDisplay.getOrNull(a.srcLines.first) ?: continue
                        if (d >= 0) put(d, a)
                    }
                }
            }
            val rightSync = remember(ui.result, projections) {
                buildMap {
                    val p = projections?.second ?: return@buildMap
                    for (a in blockActions) if (a.arrowSide == SyncSide.RIGHT) {
                        val d = p.realToDisplay.getOrNull(a.srcLines.first) ?: continue
                        if (d >= 0) put(d, a)
                    }
                }
            }

            if (ui.unifiedView) {
                UnifiedDiffView(
                    result = ui.result,
                    leftLines = stateLeft.content.getLines(),
                    rightLines = stateRight.content.getLines(),
                    modifier = Modifier.fillMaxSize().weight(1f),
                )
            } else if (projections != null) {
                AlignedDiffPane(
                    leftProj = projections.first,
                    rightProj = projections.second,
                    leftBg = leftBg,
                    rightBg = rightBg,
                    leftInline = leftInline,
                    rightInline = rightInline,
                    leftSync = leftSync,
                    rightSync = rightSync,
                    theme = theme,
                    fontSize = stateLeft.fontSize,
                    leftHighlight = leftVm.highlightCache,
                    rightHighlight = rightVm.highlightCache,
                    onSyncLeft = { action ->
                        rightVm.onEvent(buildSyncBlock(leftVm, action))
                        diffVm.noteEdited(SyncSide.RIGHT)
                    },
                    onSyncRight = { action ->
                        leftVm.onEvent(buildSyncBlock(rightVm, action))
                        diffVm.noteEdited(SyncSide.LEFT)
                    },
                    listState = diffListState,
                    modifier = Modifier.fillMaxSize().weight(1f).testTag(DiffTestTags.PANE_LEFT),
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
            modifiedItems = buildList {
                if (stateLeft.isModified) add(stateLeft.fileName)
                if (stateRight.isModified) add(stateRight.fileName)
            },
        )
    }
}

@Composable
private fun DiffTopBar(
    ui: DiffUiState,
    stateLeft: NativeEditorState,
    stateRight: NativeEditorState,
    leftVm: NativeEditorViewModel,
    rightVm: NativeEditorViewModel,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onEvent: (DiffEvent) -> Unit,
) {
    val undoVm = when (ui.lastEditedSide) {
        SyncSide.LEFT -> leftVm
        SyncSide.RIGHT -> rightVm
        null -> null
    }
    TopAppBar(
        title = {
            Column {
                BasicText(
                    text = stringResource(Res.string.diff_title),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
                BasicText(
                    text = "${stateLeft.fileName} ↔ ${stateRight.fileName}",
                    style = OinkTheme.textStyles.micro.copy(color = LocalContentColor.current)
                )
            }
        },
        navigationIcon = {
            IconButton(onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.editor_back))
            }
        },
        actions = {
            BasicText(
                text = "${ui.currentBlock}/${ui.diffBlockCount}",
                modifier = Modifier.testTag(DiffTestTags.COUNT_BADGE).padding(horizontal = 8.dp),
                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
            )
            if (ui.computing) {
                CircularProgressIndicator(Modifier.width(18.dp).padding(4.dp), strokeWidth = 2.dp)
            }
            TooltipAction(
                tooltip = stringResource(Res.string.diff_nav_prev),
                onClick = { onEvent(DiffEvent.PrevDiff) },
                enabled = true,
                modifier = Modifier.testTag(DiffTestTags.NAV_PREV),
            ) { Icon(Icons.Filled.ArrowUpward, stringResource(Res.string.diff_nav_prev)) }
            TooltipAction(
                tooltip = stringResource(Res.string.diff_nav_next),
                onClick = { onEvent(DiffEvent.NextDiff) },
                enabled = true,
                modifier = Modifier.testTag(DiffTestTags.NAV_NEXT),
            ) { Icon(Icons.Filled.ArrowDownward, stringResource(Res.string.diff_nav_next)) }
            TooltipAction(
                tooltip = stringResource(Res.string.editor_save),
                onClick = onSave,
                enabled = true,
                modifier = Modifier.testTag(DiffTestTags.SAVE),
            ) { Icon(Icons.Filled.Save, stringResource(Res.string.editor_save)) }
            TooltipAction(
                tooltip = "Undo",
                onClick = { undoVm?.onEvent(NativeEditorEvent.Undo) },
                enabled = undoVm?.state?.value?.canUndo ?: false,
                modifier = Modifier.testTag(DiffTestTags.UNDO),
            ) { Icon(Icons.Filled.Undo, "Undo") }
            TooltipAction(
                tooltip = "Redo",
                onClick = { undoVm?.onEvent(NativeEditorEvent.Redo) },
                enabled = undoVm?.state?.value?.canRedo ?: false,
                modifier = Modifier.testTag(DiffTestTags.REDO),
            ) { Icon(Icons.Filled.Redo, "Redo") }
            TooltipAction(
                tooltip = stringResource(Res.string.diff_unified_view),
                onClick = { onEvent(DiffEvent.ToggleView) },
                enabled = true,
                modifier = Modifier.testTag(DiffTestTags.TOGGLE_VIEW),
            ) { Icon(Icons.Filled.ViewColumn, stringResource(Res.string.diff_unified_view)) }
            TooltipAction(
                tooltip = stringResource(Res.string.diff_ignore_whitespace),
                onClick = { onEvent(DiffEvent.ToggleIgnoreWhitespace) },
                enabled = true,
                modifier = Modifier.testTag(DiffTestTags.TOGGLE_IGNORE_WS),
            ) { Icon(Icons.Filled.SwapHoriz, stringResource(Res.string.diff_ignore_whitespace)) }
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
        tooltip = { BasicText(
            text = tooltip,
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        ) },
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
        ) { content() }
    }
}

/**
 * 由块同步动作构造对侧单次合并事件：整块一行到位，仅触发一次高亮重建（NFR-001），
 * 且只压入一个块级 undo 记录（`EditOp.Block`），避免 K 行逐行推送导致的 O(K·n) 卡顿。
 */
private fun buildSyncBlock(
    vm: NativeEditorViewModel,
    action: BlockSyncAction,
): NativeEditorEvent.SyncBlock {
    val srcLines = vm.state.value.content.getLines()
    val texts =
        srcLines
            .subList(action.srcLines.first, (action.srcLines.last + 1).coerceAtMost(srcLines.size))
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
 * 双栏对齐 diff：单一共享 LazyColumn，每行包含左/右两个单元。
 * 通过 [SideProjection] 在缺行一侧插入 gap 占位行，使两栏按显示行 1:1 对齐，
 * 解决「中间插入/删除行后下方整体错位」的问题。
 */
@Composable
private fun AlignedDiffPane(
    leftProj: SideProjection,
    rightProj: SideProjection,
    leftBg: (Int) -> Color?,
    rightBg: (Int) -> Color?,
    leftInline: Map<Int, List<IntRange>>,
    rightInline: Map<Int, List<IntRange>>,
    leftSync: Map<Int, BlockSyncAction>,
    rightSync: Map<Int, BlockSyncAction>,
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
                        tint = DIFF_INLINE_COLOR,
                        modifier = Modifier
                            .size(DIFF_SYNC_ARROW_SIZE)
                            .clickable { onSyncLeft(leftSync[d]!!) }
                            .testTag("diff_sync_right_$d"),
                    )
                } else {
                    Spacer(Modifier.width(DIFF_SYNC_ARROW_SIZE))
                }
                DiffCell(
                    text = leftProj.displayLines[d],
                    real = leftProj.displayToReal[d],
                    bg = if (leftProj.displayToReal[d] >= 0) leftBg(leftProj.displayToReal[d]) else null,
                    inline = if (leftProj.displayToReal[d] >= 0) leftInline[leftProj.displayToReal[d]] else null,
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
                        tint = DIFF_INLINE_COLOR,
                        modifier = Modifier
                            .size(DIFF_SYNC_ARROW_SIZE)
                            .clickable { onSyncRight(rightSync[d]!!) }
                            .testTag("diff_sync_left_$d"),
                    )
                } else {
                    Spacer(Modifier.width(DIFF_SYNC_ARROW_SIZE))
                }
                DiffCell(
                    text = rightProj.displayLines[d],
                    real = rightProj.displayToReal[d],
                    bg = if (rightProj.displayToReal[d] >= 0) rightBg(rightProj.displayToReal[d]) else null,
                    inline = if (rightProj.displayToReal[d] >= 0) rightInline[rightProj.displayToReal[d]] else null,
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
private fun DiffCell(
    text: String?,
    real: Int,
    bg: Color?,
    inline: List<IntRange>?,
    highlightCache: HighlightCache,
    theme: EditorTheme,
    fontSize: Int,
    modifier: Modifier = Modifier,
) {
    val cellStyle = TextStyle(
        fontFamily = editorFont,
        fontSize = fontSize.sp,
        lineHeight = (fontSize * 1.4f).sp,
    )
    if (text == null) {
        BasicText(
            text = "",
            modifier = modifier
                .fillMaxWidth()
                .background(DIFF_GAP_BG)
                .padding(start = DIFF_GUTTER_WIDTH + 4.dp),
            style = cellStyle.copy(color = LocalContentColor.current)
        )
        return
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(bg ?: Color.Transparent),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.width(DIFF_GUTTER_WIDTH).fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = "${real + 1}",
                modifier = Modifier.padding(start = 4.dp),
                style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2)
            )
        }
        val annotated = remember(real, text, theme) {
            val base = highlightCache.getAnnotatedLine(real, text, theme)
            if (inline.isNullOrEmpty()) {
                base
            } else {
                buildAnnotatedString {
                    append(base)
                    for (r in inline) {
                        val s = r.first.coerceIn(0, text.length)
                        val e = (r.last + 1).coerceIn(0, text.length)
                        if (e > s) addStyle(SpanStyle(color = DIFF_INLINE_COLOR), s, e)
                    }
                }
            }
        }
        BasicText(
            text = annotated,
            modifier = Modifier
                .padding(start = 8.dp)
                .weight(1f, fill = false),
            style = cellStyle.copy(color = LocalContentColor.current),
            overflow = TextOverflow.Clip,
            softWrap = false
        )
    }
}

private data class UnifiedRow(val type: DiffType, val text: String, val lineNo: Int)

@Composable
private fun UnifiedDiffView(
    result: DiffResult?,
    leftLines: List<String>,
    rightLines: List<String>,
    modifier: Modifier = Modifier,
) {
    val rows = remember(result) {
        buildList<UnifiedRow> {
            if (result == null) {
                leftLines.forEachIndexed { i, t -> add(UnifiedRow(DiffType.EQUAL, t, i + 1)) }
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
                        add(UnifiedRow(DiffType.DELETE, leftLines[b.leftRange.first], b.leftRange.first + 1))
                        add(UnifiedRow(DiffType.INSERT, rightLines[b.rightRange.first], b.rightRange.first + 1))
                        li = b.leftRange.last + 1
                        ri = b.rightRange.last + 1
                    }
                    DiffType.DELETE -> {
                        add(UnifiedRow(DiffType.DELETE, leftLines[b.leftRange.first], b.leftRange.first + 1))
                        li = b.leftRange.last + 1
                    }
                    DiffType.INSERT -> {
                        add(UnifiedRow(DiffType.INSERT, rightLines[b.rightRange.first], b.rightRange.first + 1))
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
            val bg = when (row.type) {
                DiffType.DELETE -> DELETE_COLOR
                DiffType.INSERT -> INSERT_COLOR
                DiffType.MODIFY -> MODIFY_COLOR
                else -> Color.Transparent
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(bg)
                    .padding(horizontal = 8.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = "${row.lineNo}",
                    modifier = Modifier.width(48.dp),
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text.copy(alpha = 0.5f))
                )
                val sign = when (row.type) {
                    DiffType.DELETE -> "-"
                    DiffType.INSERT -> "+"
                    else -> " "
                }
                BasicText(
                    text = sign,
                    modifier = Modifier.width(16.dp),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
                BasicText(
                    text = row.text,
                    style = OinkTheme.textStyles.caption.copy(color = LocalContentColor.current),
                    softWrap = false
                )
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
 * 整块同步动作映射：每个 diff 块收敛为动作，并进一步把**同侧、同类、源行连续**的相邻动作
 * 合并为一个 [BlockSyncAction]（FR-001/FR-008）。例如多行连续插入/删除会被 diff 引擎拆成
 * 逐行块，这里合并回单个箭头，点击整块一次推送。
 */
internal fun diffSyncActions(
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
