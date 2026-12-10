package zhiqiu.app.fileharbor.ui.screen.textdiff

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.SpaceBar
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material.icons.outlined.ViewStream
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import fileharbor.shared.generated.resources.action_more
import fileharbor.shared.generated.resources.action_redo
import fileharbor.shared.generated.resources.action_undo
import fileharbor.shared.generated.resources.diff_apply_to_left
import fileharbor.shared.generated.resources.diff_apply_to_right
import fileharbor.shared.generated.resources.diff_layout_auto
import fileharbor.shared.generated.resources.diff_save_failed
import fileharbor.shared.generated.resources.diff_side_by_side
import zhiqiu.app.fileharbor.ui.component.AppToast
import zhiqiu.app.fileharbor.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileharbor.ui.m3.AppIcon
import zhiqiu.app.fileharbor.ui.m3.HorizontalDivider
import zhiqiu.app.fileharbor.ui.screen.texteditor.components.EditorMenuItem
import zhiqiu.app.fileharbor.ui.screen.texteditor.components.EditorToolbar
import zhiqiu.app.fileharbor.ui.screen.texteditor.components.EditorToolbarAction
import zhiqiu.app.fileharbor.ui.screen.texteditor.components.EditorToolbarDivider
import zhiqiu.app.fileharbor.ui.screen.texteditor.components.EditorToolbarTitle
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import androidx.compose.foundation.text.BasicText
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import zhiqiu.app.fileharbor.ui.m3.CircularProgressIndicator
import zhiqiu.app.fileharbor.ui.m3.Scaffold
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.cancel
import fileharbor.shared.generated.resources.loading
import fileharbor.shared.generated.resources.diff_load_large
import fileharbor.shared.generated.resources.diff_left_file
import fileharbor.shared.generated.resources.diff_right_file
import fileharbor.shared.generated.resources.diff_open_large
import zhiqiu.app.fileharbor.ui.component.MessageDialog
import fileharbor.shared.generated.resources.diff_ignore_whitespace
import fileharbor.shared.generated.resources.diff_nav_next
import fileharbor.shared.generated.resources.diff_nav_prev
import fileharbor.shared.generated.resources.diff_title
import fileharbor.shared.generated.resources.diff_unified_view
import fileharbor.shared.generated.resources.editor_save
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.core.diff.BlockSyncAction
import zhiqiu.app.fileharbor.core.diff.DiffOp
import zhiqiu.app.fileharbor.core.diff.DiffResult
import zhiqiu.app.fileharbor.core.diff.DiffType
import zhiqiu.app.fileharbor.core.diff.SideProjection
import zhiqiu.app.fileharbor.core.diff.SyncSide
import zhiqiu.app.fileharbor.core.diff.SyncTarget
import zhiqiu.app.fileharbor.core.diff.buildSideProjections
import zhiqiu.app.fileharbor.ui.platform.PlatformBackHandler
import zhiqiu.codeeditor.render.EditorTheme
import zhiqiu.codeeditor.render.isDarkTheme
import zhiqiu.codeeditor.highlight.HighlightCache

import zhiqiu.codeeditor.components.editorFont
import zhiqiu.app.fileharbor.ui.screen.smalieditor.components.UnsavedChangesDialog
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.codeeditor.NativeEditorState
import zhiqiu.app.fileharbor.core.util.AppEditorFileBridge
import zhiqiu.codeeditor.NativeEditorViewModel

private val DELETE_COLOR = Color(0xFFD45555).copy(alpha = 0.14f)
private val INSERT_COLOR = Color(0xFF48A168).copy(alpha = 0.14f)
private val DIFF_INLINE_BG_LEFT = Color(0xFFEF7373).copy(alpha = 0.28f)
private val DIFF_INLINE_BG_RIGHT = Color(0xFF69BA75).copy(alpha = 0.28f)

// 在窄窗口保留一整栏代码的阅读宽度。
private val SideBySideMinWidth = 720.dp
private enum class DiffLayout { Automatic, SideBySide, Unified }

@Composable
fun TextDiffScreenContent(
        leftPath: String,
        rightPath: String,
        onBack: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        TextDiffWorkspace(leftPath, rightPath, preferUnified = maxWidth < SideBySideMinWidth, onBack = onBack)
    }
}

@Composable
private fun TextDiffWorkspace(
    leftPath: String,
    rightPath: String,
    preferUnified: Boolean,
    onBack: () -> Unit,
) {
    val leftVm = remember { NativeEditorViewModel(fileBridge = AppEditorFileBridge) }
    val rightVm = remember { NativeEditorViewModel(fileBridge = AppEditorFileBridge) }
    val diffVm = remember(leftVm, rightVm) { TextDiffViewModel(leftVm.state, rightVm.state) }
    val diffListState = rememberLazyListState()
    val ui by diffVm.uiState.collectAsState()
    val stateLeft by leftVm.state.collectAsState()
    val stateRight by rightVm.state.collectAsState()
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    LaunchedEffect(leftPath) { leftVm.onEvent(NativeEditorEvent.LoadFile(leftPath)) }
    LaunchedEffect(rightPath) { rightVm.onEvent(NativeEditorEvent.LoadFile(rightPath)) }

    val unifiedListState = rememberLazyListState()
    var layout by rememberSaveable { mutableStateOf(DiffLayout.Automatic) }
    val useUnified = layout == DiffLayout.Unified || (layout == DiffLayout.Automatic && preferUnified)

    var showUnsaved by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    val saveFailed = stringResource(Res.string.diff_save_failed)
    fun saveChanges(exitAfterSave: Boolean) {
        if (saving) return
        saving = true
        scope.launch {
            try {
                val leftSaved = !leftVm.state.value.isModified || leftVm.save()
                val rightSaved = !rightVm.state.value.isModified || rightVm.save()
                if (!leftSaved || !rightSaved) {
                    AppToast.state.show(saveFailed)
                } else if (exitAfterSave) {
                    onBack()
                }
            } finally {
                saving = false
            }
        }
    }

    fun requestBack() {
        if (saving) return
        if (stateLeft.isModified || stateRight.isModified) showUnsaved = true else onBack()
    }
    PlatformBackHandler(enabled = true, onBack = ::requestBack)

    val projections = remember(ui.result, stateLeft.contentRevision, stateRight.contentRevision) {
        ui.result?.ops?.let { buildSideProjections(it, stateLeft.content.getLines(), stateRight.content.getLines()) }
    }
    val unifiedRows = remember(useUnified, ui.result, stateLeft.content.lineCount) {
        if (useUnified) buildUnifiedRows(ui.result, stateLeft.content.lineCount) else emptyList()
    }

    LaunchedEffect(ui.scrollTarget, useUnified, projections, unifiedRows) {
        val (left, right) = ui.scrollTarget ?: return@LaunchedEffect
        if (useUnified) {
            val index = unifiedRows.indexOfFirst { row ->
                row.realLine == if (row.side == SyncSide.LEFT) left else right
            }
            if (index >= 0) unifiedListState.scrollToItem(index)
        } else {
            val index = projections?.let { (l, r) ->
                l.realToDisplay.getOrNull(left)?.takeIf { it >= 0 }
                    ?: r.realToDisplay.getOrNull(right)?.takeIf { it >= 0 }
            }
            if (index != null) diffListState.scrollToItem(index)
        }
        diffVm.consumeScrollTarget()
    }

    val theme = if (isDarkTheme()) EditorTheme.dark() else EditorTheme.light()
    val undoVm = when (ui.lastEditedSide) {
        SyncSide.LEFT -> leftVm
        SyncSide.RIGHT -> rightVm
        null -> null
    }
    val undoState = when (ui.lastEditedSide) {
        SyncSide.LEFT -> stateLeft
        SyncSide.RIGHT -> stateRight
        null -> null
    }

    val pendingLargeFile = stateLeft.showLargeFileWarning ?: stateRight.showLargeFileWarning
    if (pendingLargeFile != null) {
        val pendingVm = if (stateLeft.showLargeFileWarning != null) leftVm else rightVm
        MessageDialog(
            message = stringResource(Res.string.diff_load_large, pendingLargeFile.filePath.substringAfterLast('/')),
            confirmLabel = stringResource(Res.string.diff_open_large),
            dismissLabel = stringResource(Res.string.cancel),
            onConfirm = { pendingVm.onEvent(NativeEditorEvent.ConfirmLoadLargeFile) },
            onDismiss = onBack,
        )
    }

    Scaffold(
            topBar = {
                TextDiffTopBar(
                    ui = ui,
                    useUnified = useUnified,
                    layout = layout,
                    leftState = stateLeft,
                    rightState = stateRight,
                    undoState = undoState,
                    onBack = ::requestBack,
                    onSave = { saveChanges(exitAfterSave = false) },
                    onUndo = { undoVm?.onEvent(NativeEditorEvent.Undo) },
                    onRedo = { undoVm?.onEvent(NativeEditorEvent.Redo) },
                    onLayoutChange = { layout = it },
                    onEvent = diffVm::onEvent,
                    saving = saving,
                )
            },
            modifier = Modifier.fillMaxSize()
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when {
                        event.key == Key.S && (event.isMetaPressed || event.isCtrlPressed) -> {
                            saveChanges(exitAfterSave = false)
                            true
                        }
                        event.key == Key.F7 -> {
                            val action = if (event.isShiftPressed) TextDiffEvent.PrevDiff else TextDiffEvent.NextDiff
                            diffVm.onEvent(action)
                            true
                        }
                        else -> false
                    }
                }
                .focusable(),
    ) { inner ->
        Column(
                Modifier.fillMaxSize()
                        .padding(inner)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .imePadding(),
        ) {
            val error = stateLeft.error ?: stateRight.error
            val loading = stateLeft.isLoading || stateRight.isLoading
            TextDiffFileHeaders(leftPath, rightPath, useUnified)
            if (error != null || loading) {
                Box(Modifier.fillMaxWidth().weight(1f).padding(24.dp), contentAlignment = Alignment.Center) {
                    BasicText(
                        text = error ?: stringResource(Res.string.loading),
                        style = OinkTheme.textStyles.body.copy(
                            color = if (error != null) OinkTheme.colors.dangerText else OinkTheme.colors.text2,
                        ),
                    )
                }
                return@Column
            }
            val leftInline = remember(ui.result) { diffInlineHighlights(ui.result, true) }
            val rightInline = remember(ui.result) { diffInlineHighlights(ui.result, false) }
            if (useUnified) {
                TextUnifiedDiffView(
                    rows = unifiedRows,
                    listState = unifiedListState,
                    leftVm = leftVm,
                    rightVm = rightVm,
                    leftState = stateLeft,
                    rightState = stateRight,
                    leftInline = leftInline,
                    rightInline = rightInline,
                    theme = theme,
                    modifier = Modifier.fillMaxSize().weight(1f),
                )
            } else if (projections != null) {
                val (leftProj, rightProj) = projections
                val leftBg = remember(ui.result) { diffLineBackground(ui.result, true) }
                val rightBg = remember(ui.result) { diffLineBackground(ui.result, false) }
                val blockActions = remember(ui.result) { textDiffSyncActions(ui.result) }
                val leftSync = remember(blockActions, leftProj) {
                    mapSyncActions(blockActions, SyncSide.LEFT, leftProj)
                }
                val rightSync = remember(blockActions, rightProj) {
                    mapSyncActions(blockActions, SyncSide.RIGHT, rightProj)
                }
                TextAlignedDiffPane(
                    leftProj = leftProj,
                    rightProj = rightProj,
                    leftBg = leftBg,
                    rightBg = rightBg,
                    leftInline = leftInline,
                    rightInline = rightInline,
                    leftSync = leftSync,
                    rightSync = rightSync,
                    leftVm = leftVm,
                    rightVm = rightVm,
                    onEdited = diffVm::noteEdited,
                    theme = theme,
                    fontSize = stateLeft.fontSize,
                    leftState = stateLeft,
                    rightState = stateRight,
                    canEdit = !saving,
                    onSyncLeft = { action ->
                        rightVm.onEvent(buildSyncBlock(leftVm, action))
                        diffVm.noteEdited(SyncSide.RIGHT)
                    },
                    onSyncRight = { action ->
                        leftVm.onEvent(buildSyncBlock(rightVm, action))
                        diffVm.noteEdited(SyncSide.LEFT)
                    },
                    listState = diffListState,
                    modifier = Modifier.fillMaxSize().weight(1f).testTag(TextDiffTestTags.PANE_LEFT),
                )
            } else {
                Box(Modifier.fillMaxSize().weight(1f))
            }
        }
    }

    if (showUnsaved) {
        UnsavedChangesDialog(
                onDismiss = { showUnsaved = false },
                onSaveAndExit = {
                    showUnsaved = false
                    saveChanges(exitAfterSave = true)
                },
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
private fun TextDiffFileHeaders(leftPath: String, rightPath: String, useUnified: Boolean) {
    val colors = OinkTheme.colors
    Column(Modifier.fillMaxWidth().background(colors.card)) {
        Row(Modifier.fillMaxWidth()) {
            TextDiffFileHeader(leftPath, true, useUnified, Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(if (useUnified) 30.dp else 43.dp).background(colors.line))
            TextDiffFileHeader(rightPath, false, useUnified, Modifier.weight(1f))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
    }
}

@Composable
private fun TextDiffFileHeader(path: String, isLeft: Boolean, compact: Boolean, modifier: Modifier) {
    val slashPath = path.replace('\\', '/')
    val colors = OinkTheme.colors
    Column(modifier.padding(horizontal = 12.dp, vertical = 5.dp)) {
        BasicText(
            stringResource(
                if (isLeft) Res.string.diff_left_file else Res.string.diff_right_file,
                slashPath.substringAfterLast('/'),
            ),
            style = OinkTheme.textStyles.label.copy(color = colors.text),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!compact) {
            BasicText(
                slashPath.substringBeforeLast('/', ""),
                style = OinkTheme.textStyles.caption.copy(color = colors.text2),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TextDiffTopBar(
    ui: TextDiffUiState,
    useUnified: Boolean,
    layout: DiffLayout,
    leftState: NativeEditorState,
    rightState: NativeEditorState,
    undoState: NativeEditorState?,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onLayoutChange: (DiffLayout) -> Unit,
    onEvent: (TextDiffEvent) -> Unit,
    saving: Boolean,
) {
    var showMore by remember { mutableStateOf(false) }
    val colors = OinkTheme.colors
    val modified = leftState.isModified || rightState.isModified
    val alternateLayout = if (useUnified) DiffLayout.SideBySide else DiffLayout.Unified
    val layoutTitle = stringResource(if (useUnified) Res.string.diff_side_by_side else Res.string.diff_unified_view)
    val canNavigate = ui.diffBlockCount > 0 && !ui.computing
    EditorToolbar(
        onBack = onBack,
        title = {
            EditorToolbarTitle(
                text = stringResource(Res.string.diff_title),
                modified = modified,
                icon = Icons.Outlined.CompareArrows,
            )
        },
    ) { width ->
        if (ui.computing && width >= 440.dp) {
            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
        }
        BasicText(
            text = "${ui.currentBlock}/${ui.diffBlockCount}",
            modifier = Modifier.testTag(TextDiffTestTags.COUNT_BADGE).padding(horizontal = 3.dp),
            style = OinkTheme.textStyles.caption.copy(color = colors.text2),
            maxLines = 1,
        )
        EditorToolbarAction(
            Icons.Outlined.KeyboardArrowUp,
            stringResource(Res.string.diff_nav_prev),
            onClick = { onEvent(TextDiffEvent.PrevDiff) },
            enabled = canNavigate,
            modifier = Modifier.testTag(TextDiffTestTags.NAV_PREV),
        )
        EditorToolbarAction(
            Icons.Outlined.KeyboardArrowDown,
            stringResource(Res.string.diff_nav_next),
            onClick = { onEvent(TextDiffEvent.NextDiff) },
            enabled = canNavigate,
            modifier = Modifier.testTag(TextDiffTestTags.NAV_NEXT),
        )
        if (width >= 560.dp) {
            EditorToolbarDivider()
            EditorToolbarAction(
                if (useUnified) Icons.Outlined.ViewColumn else Icons.Outlined.ViewStream,
                layoutTitle,
                onClick = { onLayoutChange(alternateLayout) },
                modifier = Modifier.testTag(TextDiffTestTags.TOGGLE_VIEW),
            )
        }
        Box {
            EditorToolbarAction(
                Icons.Outlined.MoreHoriz,
                stringResource(Res.string.action_more),
                onClick = { showMore = true },
                active = showMore,
            )
            LiquidGlassDropdownMenu(expanded = showMore, onDismissRequest = { showMore = false }) {
                EditorMenuItem(Icons.Outlined.AspectRatio, stringResource(Res.string.diff_layout_auto),
                    checked = layout == DiffLayout.Automatic) {
                    showMore = false
                    onLayoutChange(DiffLayout.Automatic)
                }
                EditorMenuItem(Icons.Outlined.ViewColumn, stringResource(Res.string.diff_side_by_side),
                    checked = layout == DiffLayout.SideBySide) {
                    showMore = false
                    onLayoutChange(DiffLayout.SideBySide)
                }
                EditorMenuItem(Icons.Outlined.ViewStream, stringResource(Res.string.diff_unified_view),
                    checked = layout == DiffLayout.Unified) {
                    showMore = false
                    onLayoutChange(DiffLayout.Unified)
                }
                HorizontalDivider(color = colors.line)
                EditorMenuItem(
                    Icons.Outlined.SpaceBar,
                    stringResource(Res.string.diff_ignore_whitespace),
                    checked = ui.ignoreWhitespace,
                ) {
                    showMore = false
                    onEvent(TextDiffEvent.ToggleIgnoreWhitespace)
                }
                EditorMenuItem(Icons.AutoMirrored.Outlined.Undo, stringResource(Res.string.action_undo),
                    enabled = undoState?.canUndo == true && !saving) {
                    showMore = false
                    onUndo()
                }
                EditorMenuItem(Icons.AutoMirrored.Outlined.Redo, stringResource(Res.string.action_redo),
                    enabled = undoState?.canRedo == true && !saving) {
                    showMore = false
                    onRedo()
                }
            }
        }
        EditorToolbarAction(
            icon = Icons.Outlined.Save,
            label = stringResource(Res.string.editor_save),
            onClick = onSave,
            enabled = modified && !saving,
            primary = modified,
            showLabel = width >= 560.dp,
            modifier = Modifier.testTag(TextDiffTestTags.SAVE),
        )
    }
}

private fun mapSyncActions(
    actions: List<BlockSyncAction>,
    side: SyncSide,
    projection: SideProjection,
): Map<Int, BlockSyncAction> = buildMap {
    for (action in actions) {
        if (action.arrowSide != side) continue
        val display = projection.realToDisplay.getOrNull(action.srcLines.first) ?: continue
        if (display >= 0) put(display, action)
    }
}

/**
 * 由块同步动作构造对侧单次合并事件：整块一行到位，仅触发一次高亮重建（NFR-001）， 且只压入一个块级 undo 记录（`EditOp.Block`），避免 K 行逐行推送导致的 O(K·n)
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

private val DIFF_GUTTER_WIDTH = 42.dp
private val DIFF_SYNC_ARROW_SIZE = 22.dp
private val DIFF_GAP_BG = Color(0xFF818995).copy(alpha = 0.08f)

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
        leftState: NativeEditorState,
        rightState: NativeEditorState,
        canEdit: Boolean,
        onSyncLeft: (BlockSyncAction) -> Unit,
        onSyncRight: (BlockSyncAction) -> Unit,
        listState: LazyListState,
        modifier: Modifier = Modifier,
) {
    HighlightDiffViewport(listState, leftVm, leftState) { leftProj.displayToReal.getOrElse(it) { -1 } }
    HighlightDiffViewport(listState, rightVm, rightState) { rightProj.displayToReal.getOrElse(it) { -1 } }
    val dividerColor = OinkTheme.colors.line
    LazyColumn(
            state = listState,
            modifier = modifier,
            contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        items(leftProj.displayLines.size) { d ->
            Row(
                    Modifier.fillMaxWidth().drawWithContent {
                        drawContent()
                        val center = size.width / 2
                        drawLine(dividerColor, Offset(center, 0f), Offset(center, size.height), strokeWidth = 1f)
                    },
                    verticalAlignment = Alignment.CenterVertically,
            ) {
                val leftAction = leftSync[d]
                if (leftAction != null && canEdit && !rightState.isReadOnly) {
                    DiffSyncButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowForward,
                        label = stringResource(Res.string.diff_apply_to_right),
                        tag = "diff_sync_right_$d",
                        onClick = { onSyncLeft(leftAction) },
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
                        editorState = leftState,
                        theme = theme,
                        fontSize = fontSize,
                        canEdit = canEdit,
                        modifier = Modifier.weight(1f),
                )
                val rightAction = rightSync[d]
                if (rightAction != null && canEdit && !leftState.isReadOnly) {
                    DiffSyncButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        label = stringResource(Res.string.diff_apply_to_left),
                        tag = "diff_sync_left_$d",
                        onClick = { onSyncRight(rightAction) },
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
                        editorState = rightState,
                        theme = theme,
                        fontSize = fontSize,
                        canEdit = canEdit,
                        modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DiffSyncButton(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit,
) {
    val colors = OinkTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    Box(
        Modifier.size(DIFF_SYNC_ARROW_SIZE)
            .testTag(tag)
            .hoverable(interaction)
            .background(if (hovered || focused) colors.fillHover else Color.Transparent)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(icon, null, tint = if (hovered || focused) colors.accentText else colors.text2, size = 15.dp)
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
        editorState: NativeEditorState,
        theme: EditorTheme,
        fontSize: Int,
        canEdit: Boolean,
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
        BasicText(
            text = "",
            modifier = modifier.fillMaxWidth()
                                .background(DIFF_GAP_BG)
                                .padding(start = DIFF_GUTTER_WIDTH + 4.dp),
            style = cellStyle.copy(color = LocalContentColor.current)
        )
        return
    }
    Row(
            modifier = modifier.fillMaxWidth().background(bg ?: Color.Transparent),
            verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
                Modifier.width(DIFF_GUTTER_WIDTH).padding(end = 7.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = "${real + 1}",
                style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2)
            )
        }
        val annotated = rememberDiffLine(text, real, inline, side, vm.highlightCache, editorState, theme)
        // 真实行格可编辑：底层为语法/差异高亮文本，上层为透明 BasicTextField（仅光标与输入）。
        // 两者共用同一 typography，保证光标与字符严格重叠；外部文本变更经 DiffLineEdit 回读同步。
        key(real) {
            Box(
                    modifier = Modifier.padding(start = 8.dp).weight(1f, fill = false),
            ) {
                BasicText(
                    text = annotated,
                    modifier = Modifier.fillMaxSize()
                                        .testTag("diff_annot_${side.name}_$real"),
                    style = cellStyle.copy(color = theme.foreground),
                    overflow = TextOverflow.Clip,
                    softWrap = false
                )
                DiffLineEdit(
                        line = text,
                        readOnly = !canEdit || editorState.isReadOnly,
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
        readOnly: Boolean = false,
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
        readOnly = readOnly,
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

/** Map lazy display rows, including gaps, back to the lines that need tokens in each file. */
@Composable
private fun HighlightDiffViewport(
    listState: LazyListState,
    vm: NativeEditorViewModel,
    state: NativeEditorState,
    realLineAt: (Int) -> Int,
) {
    val cache = vm.highlightCache
    val latestRealLineAt by rememberUpdatedState(realLineAt)
    LaunchedEffect(listState, vm, cache, state.contentRevision, state.language, state.performanceMode) {
        if (!state.performanceMode.enableSyntaxHighlight) return@LaunchedEffect
        snapshotFlow {
            var first = Int.MAX_VALUE
            var last = -1
            for (item in listState.layoutInfo.visibleItemsInfo) {
                val line = latestRealLineAt(item.index)
                if (line < 0) continue
                first = minOf(first, line)
                last = maxOf(last, line)
            }
            if (last >= 0) maxOf(0, first - 4)..(last + 4) else null
        }.collect { range ->
            if (range != null) vm.highlightViewportNow(range.first, range.last + 1)
        }
    }
}

@Composable
private fun rememberDiffLine(
    text: String,
    line: Int,
    inline: List<IntRange>?,
    side: SyncSide,
    cache: HighlightCache,
    state: NativeEditorState,
    theme: EditorTheme,
): AnnotatedString {
    val enabled = state.performanceMode.enableSyntaxHighlight
    val epoch = if (enabled) cache.displayEpoch else 0
    return remember(text, line, inline, side, cache, state.highlightVersion, enabled, epoch, theme) {
        val syntax = if (enabled) cache.getAnnotatedLine(line, text, theme) else AnnotatedString(text)
        if (inline.isNullOrEmpty()) syntax else buildAnnotatedString {
            append(syntax)
            val color = if (side == SyncSide.LEFT) DIFF_INLINE_BG_LEFT else DIFF_INLINE_BG_RIGHT
            for (range in inline) {
                val start = range.first.coerceIn(0, text.length)
                val end = range.last.coerceAtMost(text.lastIndex) + 1
                if (end > start) addStyle(SpanStyle(background = color), start, end)
            }
        }
    }
}

private data class UnifiedRow(val type: DiffType, val realLine: Int, val side: SyncSide)

private fun buildUnifiedRows(result: DiffResult?, leftLineCount: Int): List<UnifiedRow> {
    if (result == null) return List(leftLineCount) { UnifiedRow(DiffType.EQUAL, it, SyncSide.LEFT) }
    val rows = ArrayList<UnifiedRow>(result.ops.size)
    var left = 0
    var right = 0
    var index = 0
    while (index < result.ops.size) {
        if (result.ops[index] == DiffOp.EQUAL) {
            rows.add(UnifiedRow(DiffType.EQUAL, left++, SyncSide.LEFT))
            right++
            index++
        } else {
            val firstLeft = left
            val firstRight = right
            while (index < result.ops.size && result.ops[index] != DiffOp.EQUAL) {
                if (result.ops[index++] == DiffOp.DELETE) left++ else right++
            }
            for (line in firstLeft until left) rows.add(UnifiedRow(DiffType.DELETE, line, SyncSide.LEFT))
            for (line in firstRight until right) rows.add(UnifiedRow(DiffType.INSERT, line, SyncSide.RIGHT))
        }
    }
    return rows
}

@Composable
private fun TextUnifiedDiffView(
    rows: List<UnifiedRow>,
    listState: LazyListState,
    leftVm: NativeEditorViewModel,
    rightVm: NativeEditorViewModel,
    leftState: NativeEditorState,
    rightState: NativeEditorState,
    leftInline: Map<Int, List<IntRange>>,
    rightInline: Map<Int, List<IntRange>>,
    theme: EditorTheme,
    modifier: Modifier = Modifier,
) {
    val leftLines = remember(leftState.content, leftState.contentRevision) { leftState.content.getLines() }
    val rightLines = remember(rightState.content, rightState.contentRevision) { rightState.content.getLines() }
    HighlightDiffViewport(listState, leftVm, leftState) { index ->
        rows.getOrNull(index)?.takeIf { it.side == SyncSide.LEFT }?.realLine ?: -1
    }
    HighlightDiffViewport(listState, rightVm, rightState) { index ->
        rows.getOrNull(index)?.takeIf { it.side == SyncSide.RIGHT }?.realLine ?: -1
    }
    LazyColumn(
        state = listState,
        modifier = modifier.testTag(TextDiffTestTags.PANE_UNIFIED),
        contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        items(rows.size) { index ->
            val row = rows[index]
            val isLeft = row.side == SyncSide.LEFT
            val state = if (isLeft) leftState else rightState
            val vm = if (isLeft) leftVm else rightVm
            val lines = if (isLeft) leftLines else rightLines
            val inline = if (isLeft) leftInline else rightInline
            // Diff calculation is asynchronous and can briefly supply indices from the preceding revision.
            val text = lines.getOrNull(row.realLine) ?: return@items
            val annotated = rememberDiffLine(text, row.realLine, inline[row.realLine], row.side, vm.highlightCache, state, theme)
            val background = when (row.type) {
                DiffType.DELETE -> DELETE_COLOR
                DiffType.INSERT -> INSERT_COLOR
                else -> Color.Transparent
            }
            Row(
                Modifier.fillMaxWidth().background(background).padding(horizontal = 8.dp, vertical = 1.dp),
                verticalAlignment = Alignment.Top,
            ) {
                BasicText(
                    text = "${row.realLine + 1}",
                    modifier = Modifier.width(48.dp),
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2),
                )
                val sign = when (row.type) {
                    DiffType.DELETE -> "−"
                    DiffType.INSERT -> "+"
                    else -> " "
                }
                BasicText(
                    text = sign,
                    modifier = Modifier.width(16.dp),
                    style = OinkTheme.textStyles.body.copy(color = theme.foreground),
                )
                BasicText(
                    text = annotated,
                    modifier = Modifier.weight(1f).testTag("diff_unified_${row.side.name}_${row.realLine}"),
                    style = TextStyle(fontFamily = editorFont, fontSize = state.fontSize.sp, color = theme.foreground),
                )
            }
        }
    }
}

private fun diffLineBackground(result: DiffResult?, isLeft: Boolean): (Int) -> Color? {
    if (result == null) return { null }
    val map = HashMap<Int, Color>()
    val color = if (isLeft) DELETE_COLOR else INSERT_COLOR
    for (block in result.blocks) {
        val range = if (isLeft) block.leftRange else block.rightRange
        for (line in range) map[line] = color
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
