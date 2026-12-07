package zhiqiu.app.fileobservers.ui.screen.filelist.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.app.fileobservers.core.saf.getSafParentPath
import zhiqiu.app.fileobservers.core.saf.isSafPath
import zhiqiu.app.fileobservers.ui.screen.filelist.lastOpenedFileByPanel
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.empty_dir
import fileobserverskm.shared.generated.resources.empty_dir_hint
import fileobserverskm.shared.generated.resources.error_permission_title
import fileobserverskm.shared.generated.resources.hidden_folders_collapse
import fileobserverskm.shared.generated.resources.hidden_folders_expand
import fileobserverskm.shared.generated.resources.hidden_folders_title
import fileobserverskm.shared.generated.resources.loading
import org.jetbrains.compose.resources.stringResource

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.FolderOpen
import zhiqiu.app.fileobservers.ui.m3.Card
import zhiqiu.app.fileobservers.ui.m3.CardDefaults
import zhiqiu.app.fileobservers.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileobservers.ui.m3.HorizontalDivider
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.m3.TextField
import zhiqiu.app.fileobservers.ui.m3.TextFieldDefaults
import zhiqiu.app.fileobservers.ui.m3.TooltipBox
import zhiqiu.app.fileobservers.ui.m3.TooltipDefaults
import zhiqiu.app.fileobservers.ui.m3.rememberTooltipState
import zhiqiu.app.fileobservers.ui.basic.Surface
import zhiqiu.app.fileobservers.ui.m3.PullToRefreshBox
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import java.io.File
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.core.util.FileTypeUtils
import zhiqiu.app.fileobservers.core.util.FtpPathUtils
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.domain.model.FileListState
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.ui.theme.SelectionBackgroundDark
import zhiqiu.app.fileobservers.ui.theme.SelectionBackgroundLight
import zhiqiu.app.fileobservers.ui.util.WindowSizeClass
import zhiqiu.app.fileobservers.ui.util.rememberWindowSizeClass
import zhiqiu.app.fileobservers.ui.component.LazyColumnScrollbar
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileobservers.ui.screen.filelist.ApkIconRepository
import zhiqiu.app.fileobservers.ui.screen.filelist.FileActionDispatcher
import zhiqiu.app.fileobservers.ui.screen.filelist.PanelState
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.FileDragSession
import zhiqiu.app.fileobservers.ui.screen.filelist.AppIconRepository
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.filePanelDropTarget

/** 用于文件夹切换动画的稳定渲染快照（Loading 时保留上一页，避免闪两下） */
private data class FolderRenderTarget(
    val path: String,
    val listState: FileListState,
)

/** 把隐藏文件夹从主列表分出，返回 (普通项, 隐藏文件夹)。隐藏文件仍留在主列表。 */
internal fun partitionHiddenFolders(files: List<FileInfo>): Pair<List<FileInfo>, List<FileInfo>> {
    val hidden = files.filter { it.isDirectory && it.name.startsWith(".") }
    val normal = files.filterNot { it.isDirectory && it.name.startsWith(".") }
    return normal to hidden
}

/** 按路径记住的列表滚动位置（进入压缩包/子目录再返回时恢复） */
private data class SavedListScroll(
    val index: Int,
    val offset: Int,
)

/**
 * 按面板索引保存滚动位置（顶级静态 Map，不受 Compose 重组/离场影响）。
 * 导航 push 新页面时 FileList 整棵组合树离开 composition，
 * remember 状态会丢失；用顶层 map 保证返回后仍能恢复滚动位置。
 */
private val scrollByPanel = mutableMapOf<Int, MutableMap<String, SavedListScroll>>()

@Composable
private fun PathActionTooltip(
    text: String,
    content: @Composable () -> Unit,
) {
    TooltipBox(
        state = rememberTooltipState(),
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(),
        tooltip = {
            BasicText(
                text = text,
                style = OinkTheme.textStyles.caption.copy(color = LocalContentColor.current)
            )
        },
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FilePanel(
    panelIndex: Int,
    panelState: PanelState,
    isActive: Boolean,
    isMultiSelectMode: Boolean,
    dispatcher: FileActionDispatcher,
    onActivate: () -> Unit,
    onBreadcrumbClick: (String) -> Unit = {},
    onBreadcrumbLongPress: (String) -> Unit = {},
    isPathEditing: Boolean = false,
    onPathEditingChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isSelectionMode = isMultiSelectMode
    val strLoading = stringResource(Res.string.loading)
    val strEmptyDir = stringResource(Res.string.empty_dir)
    val strEmptyDirHint = stringResource(Res.string.empty_dir_hint)
    val strHiddenFolders = stringResource(Res.string.hidden_folders_title)
    val strHiddenFoldersExpand = stringResource(Res.string.hidden_folders_expand)
    val strHiddenFoldersCollapse = stringResource(Res.string.hidden_folders_collapse)
    var isRefreshing by remember { mutableStateOf(false) }
    // LazyListState 必须在 AnimatedContent 页内创建：进出目录/APK 时若共用外层 state，
    // 过渡后常出现「一片空白，滑几下才出来」。
    // 同时按 path 缓存滚动，返回上一级时恢复，而不是总回到第一行。
    val scrollByPath = remember { scrollByPanel.getOrPut(panelIndex) { mutableMapOf() } }
    // 仅桌面（JVM）启用拖拽；Android / iOS 关闭，避免与触摸手势冲突
    val isDesktop = remember { getPlatform().name.startsWith("Java") }
    val dragDropEnabled = isDesktop &&
        panelState.archivePreview == null &&
        !FtpPathUtils.isFtpPath(panelState.path)
    // 面板高亮从拖拽会话派生：仅当指针悬停在本面板且没有更具体的行级落点时点亮，
    // 保证同一时刻只有一个高亮落点，且它就是 drop 的实际去向
    val isDragOver = dragDropEnabled &&
        FileDragSession.isPanelDropHighlighted("panel:$panelIndex")
    val windowSizeClass = rememberWindowSizeClass()
    val isWideLayout = windowSizeClass == WindowSizeClass.EXPANDED
    // 每行都要用选区色，配置读取放在面板层，避免滚动时每行都查一次系统主题
    val selectionBackground = if (isSystemInDarkTheme()) SelectionBackgroundDark else SelectionBackgroundLight
    val settingsRepository = LocalSettingsRepository.current
    val panelScope = rememberCoroutineScope()
    val listMotionStyle by settingsRepository.listMotionStyle.collectAsState(
        initial = SettingsRepository.VALUE_LIST_MOTION_M3
    )
    val hiddenFoldersExpandedFlag by settingsRepository.hiddenFoldersExpanded.collectAsState(
        initial = SettingsRepository.VALUE_FALSE
    )
    val hiddenFoldersExpanded = hiddenFoldersExpandedFlag == SettingsRepository.VALUE_TRUE
    // 不透明页底，切换时旧列表文字不会透到新页上
    val pageBackground = OinkTheme.colors.surface

    // Loading 时保留上一页，等 Success/Empty/Error 再切一次，避免「Loading + 结果」闪两下
    var renderTarget by remember {
        mutableStateOf(FolderRenderTarget(panelState.path, panelState.fileListState))
    }
    LaunchedEffect(panelState.path, panelState.fileListState) {
        when (val next = panelState.fileListState) {
            is FileListState.Loading -> {
                // 首次进入仍是 Loading：同步路径；已有内容则继续展示旧页
                if (renderTarget.listState is FileListState.Loading) {
                    renderTarget = FolderRenderTarget(panelState.path, next)
                }
            }
            else -> {
                renderTarget = FolderRenderTarget(panelState.path, next)
            }
        }
    }

    // silent 刷新内容不变时 FileListState 可能 equals，依赖 listEpoch 结束指示器
    LaunchedEffect(panelState.listEpoch) {
        if (isRefreshing) {
            isRefreshing = false
        }
    }

    // 双窗用同一底色，避免「灰掉不活跃窗」太脏；活跃态只留细色条提示。
    // 拖放悬停仍用 tertiary 瞬时反馈，与活跃态独立。
    val paneColor = when {
        isDragOver -> OinkTheme.colors.accentTint.copy(alpha = 0.22f)
        else -> OinkTheme.colors.surface
    }
    val railColor = when {
        isDragOver -> OinkTheme.colors.accent
        isActive -> OinkTheme.colors.accent.copy(alpha = 0.55f)
        else -> Color.Transparent
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            // 已激活时不必再监听 Press（滚动按下会白跑）；桌面 Enter 仍在未激活时切换
            .pointerInput(onActivate, isDesktop, isActive) {
                if (isActive) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (isDesktop && event.type == PointerEventType.Enter) {
                            onActivate()
                        } else if (!isDesktop && event.type == PointerEventType.Press) {
                            onActivate()
                        }
                    }
                }
            }
            .then(
                Modifier.filePanelDropTarget(
                    enabled = dragDropEnabled,
                    panelIndex = panelIndex,
                    onDrop = dispatcher::onDropFiles,
                )
            ),
        color = paneColor,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(2.dp)
                    .background(railColor, RoundedCornerShape(topEnd = 1.dp, bottomEnd = 1.dp)),
            )
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            if (panelState.path.isNotBlank()) {
                // 面包屑 / 路径输入框（Ctrl+L 或编辑图标进入）
                var pathDraft by remember(panelIndex) {
                    mutableStateOf(TextFieldValue(panelState.path, TextRange(panelState.path.length, panelState.path.length)))
                }
                val pathFocusRequester = remember(panelIndex) { FocusRequester() }
                var pathWasFocused by remember(panelIndex) { mutableStateOf(false) }
                LaunchedEffect(isPathEditing) {
                    if (isPathEditing) {
                        // 进入输入态：光标定位到路径最右侧，方便在末尾继续编辑
                        pathDraft = TextFieldValue(
                            panelState.path,
                            TextRange(panelState.path.length, panelState.path.length),
                        )
                        pathWasFocused = false
                        pathFocusRequester.requestFocus()
                    } else {
                        pathWasFocused = false
                    }
                }

                fun submitPath() {
                    val typed = pathDraft.text.trim()
                    if (typed.isNotBlank()) onBreadcrumbClick(typed)
                    onPathEditingChange(false)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isPathEditing) {
                        TextField(
                            value = pathDraft,
                            onValueChange = { pathDraft = it },
                            modifier =
                                    Modifier.weight(1f)
                                            .focusRequester(pathFocusRequester)
                                            .onFocusChanged { focusState ->
                                                if (focusState.isFocused) {
                                                    pathWasFocused = true
                                                } else if (pathWasFocused && isPathEditing) {
                                                    // 曾聚焦后再失焦（点击外部）→ 退出编辑态
                                                    onPathEditingChange(false)
                                                }
                                            }
                                            .onPreviewKeyEvent { keyEvent ->
                                                if (keyEvent.type != KeyEventType.KeyDown) {
                                                    return@onPreviewKeyEvent false
                                                }
                                                when (keyEvent.key) {
                                                    Key.Escape -> {
                                                        onPathEditingChange(false)
                                                        true
                                                    }
                                                    Key.Enter, Key.NumPadEnter -> {
                                                        submitPath()
                                                        true
                                                    }
                                                    else -> false
                                                }
                                            },
                            singleLine = true,
                            textStyle = OinkTheme.textStyles.label,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { submitPath() }),
                            colors =
                                    TextFieldDefaults.colors(
                                            focusedContainerColor = OinkTheme.colors.card,
                                            unfocusedContainerColor = OinkTheme.colors.card,
                                    ),
                        )
                        PathActionTooltip(text = "取消编辑 (Esc)") {
                            IconButton(onClick = { onPathEditingChange(false) }) {
                                Icon(Icons.Default.Edit, contentDescription = "关闭路径输入")
                            }
                        }
                    } else {
                        PathBreadcrumb(
                            path = panelState.path,
                            onSegmentClick = onBreadcrumbClick,
                            onSegmentLongPress = onBreadcrumbLongPress,
                            modifier = Modifier.weight(1f),
                            compact = windowSizeClass == WindowSizeClass.COMPACT,
                        )
                        PathActionTooltip(text = "编辑路径 (Ctrl+L)") {
                            IconButton(onClick = { onPathEditingChange(true) }) {
                                Icon(Icons.Default.Edit, contentDescription = "输入路径")
                            }
                        }
                    }
                }
                HorizontalDivider(
                    color = OinkTheme.colors.line.copy(alpha = 0.35f),
                )
            }
            // 独立的「..」文件夹项（常规文件夹样式），点按返回上级
            val parentFileInfo = remember(panelState.path, panelState.archivePreview) {
                FileInfo(
                    name = "..",
                    path = panelState.archivePreview?.archivePath
                        ?: computeParentPath(panelState.path),
                    size = 0L,
                    lastModified = 0L,
                    isDirectory = true,
                    mimeType = "",
                )
            }
            FileItem(
                fileInfo = parentFileInfo,
                isSelected = false,
                onClick = {
                    onActivate()
                    dispatcher.onNavigateUp()
                },
                onLongClick = {},
                onSwipeSelect = null,
                showSelectionGutter = isWideLayout,
                compact = windowSizeClass == WindowSizeClass.COMPACT,
                selectionBackground = selectionBackground,
            )

            AnimatedContent(
                targetState = renderTarget,
                transitionSpec = {
                    // 去掉 SizeTransform：目录切换时少一次尺寸动画测量，列表更跟手
                    folderNavTransition(
                        initialPath = initialState.path,
                        targetPath = targetState.path,
                        style = listMotionStyle,
                    )
                },
                contentKey = { it.path },
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds(),
                label = "folderNavigate",
            ) { target ->
                // 每页独立滚动状态；用该 path 上次离开时的位置初始化
                val saved = scrollByPath[target.path]
                val pageListState = remember(target.path) {
                    LazyListState(
                        firstVisibleItemIndex = saved?.index ?: 0,
                        firstVisibleItemScrollOffset = saved?.offset ?: 0,
                    )
                }
                // 滚动中持续写入；页销毁时再落一次，保证返回可恢复
                LaunchedEffect(target.path, pageListState) {
                    snapshotFlow {
                        SavedListScroll(
                            pageListState.firstVisibleItemIndex,
                            pageListState.firstVisibleItemScrollOffset,
                        )
                    }.distinctUntilChanged().collect { scrollByPath[target.path] = it }
                }
                DisposableEffect(target.path) {
                    onDispose {
                        scrollByPath[target.path] = SavedListScroll(
                            pageListState.firstVisibleItemIndex,
                            pageListState.firstVisibleItemScrollOffset,
                        )
                    }
                }
                // 隐藏文件夹从主列表抽出来单独成组；displayFiles 供拖拽选区做索引映射。
                val successFiles =
                    (target.listState as? FileListState.Success)?.files.orEmpty()
                val (normalFiles, hiddenFolders) = remember(successFiles) {
                    partitionHiddenFolders(successFiles)
                }
                val displayFiles = remember(normalFiles, hiddenFolders, hiddenFoldersExpanded) {
                    if (hiddenFoldersExpanded && hiddenFolders.isNotEmpty()) {
                        normalFiles + hiddenFolders
                    } else {
                        normalFiles
                    }
                }
                // 从子页面（文本编辑器/图片预览等）返回时，恢复选中 + 滚动到刚才打开的文件
                LaunchedEffect(target.path, displayFiles) {
                    val pendingPath = lastOpenedFileByPanel.remove(panelIndex) ?: return@LaunchedEffect
                    var located = false
                    snapshotFlow {
                        displayFiles.indexOfFirst { it.path == pendingPath }
                    }.collect { displayIndex ->
                        if (!located && displayIndex >= 0) {
                            located = true
                            // 隐藏区块的标题行占一个 item，展开后其条目要跳过标题。
                            val lazyIndex =
                                if (displayIndex < normalFiles.size) displayIndex else displayIndex + 1
                            pageListState.scrollToItem(lazyIndex)
                            dispatcher.onSelectFileForHighlight(pendingPath)
                        }
                    }
                }
                // 每页自带不透明底 + 裁剪，避免切换时旧文字叠在新 item 上
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(pageBackground)
                ) {
                    when (val state = target.listState) {
                        is FileListState.Loading -> {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .clickable(onClick = onActivate),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    text = strLoading,
                                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                                )
                            }
                        }
                        is FileListState.Empty -> {
                            EmptyFolderPlaceholder(
                                title = strEmptyDir,
                                hint = strEmptyDirHint,
                                onActivate = onActivate,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        is FileListState.Error -> {
                            val clipboardManager = LocalClipboardManager.current
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .clickable(onClick = onActivate),
                                contentAlignment = Alignment.Center
                            ) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = OinkTheme.colors.well.copy(alpha = 0.55f),
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        BasicText(
                                            text = stringResource(Res.string.error_permission_title),
                                            style = OinkTheme.textStyles.label.copy(
                                                color = OinkTheme.colors.danger,
                                            ),
                                        )
                                        SelectionContainer {
                                            BasicText(
                                                text = state.message,
                                                style = OinkTheme.textStyles.body.copy(
                                                    color = LocalContentColor.current,
                                                ),
                                            )
                                        }
                                        state.command?.let { command ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(OinkTheme.colors.surface.copy(alpha = 0.8f))
                                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                SelectionContainer {
                                                    BasicText(
                                                        text = command,
                                                        modifier = Modifier.weight(1f),
                                                        style = OinkTheme.textStyles.micro.copy(
                                                            color = OinkTheme.colors.accent,
                                                        ),
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        runCatching {
                                                            clipboardManager.setText(AnnotatedString(command))
                                                        }
                                                    },
                                                ) {
                                                    Icon(
                                                        Icons.Default.ContentCopy,
                                                        contentDescription = "复制命令",
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        is FileListState.Success -> {
                            LazyColumnScrollbar(
                                listState = pageListState,
                                autoHide = true,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                PullToRefreshBox(
                                    isRefreshing = isRefreshing,
                                    onRefresh = {
                                        isRefreshing = true
                                        dispatcher.onRefresh()
                                    },
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    val selectedFiles = panelState.selectedFiles
                                    val selectedFilesList = remember(selectedFiles) { selectedFiles.toList() }
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .pointerInput(
                                                isWideLayout,
                                                pageListState,
                                                dispatcher,
                                                displayFiles,
                                                normalFiles.size,
                                            ) {
                                                if (!isWideLayout) return@pointerInput
                                                val files = displayFiles
                                                if (files.isEmpty()) return@pointerInput
                                                val gutterPx =
                                                    with(density) { (SelectionGutterWidth + 8.dp).toPx() }
                                                // LazyColumn 里隐藏区块标题占一个 item，映射回可见文件序列时要跳过它。
                                                val indexAtY: (Float) -> Int? = { y ->
                                                    pageListState.layoutInfo.visibleItemsInfo
                                                        .firstOrNull { y >= it.offset && y < it.offset + it.size }
                                                        ?.index
                                                        ?.let { lazyIndex ->
                                                            when {
                                                                lazyIndex < normalFiles.size -> lazyIndex
                                                                lazyIndex == normalFiles.size -> null
                                                                else -> lazyIndex - 1
                                                            }
                                                        }
                                                        ?.takeIf { it in files.indices }
                                                }
                                                awaitEachGesture {
                                                    val down =
                                                        awaitFirstDown(pass = PointerEventPass.Initial)
                                                    if (down.position.x >= gutterPx) return@awaitEachGesture
                                                    down.consume()
                                                    val startIndex =
                                                        indexAtY(down.position.y) ?: return@awaitEachGesture
                                                    val selectRange: (Int, Int) -> Unit = { from, to ->
                                                        val a = from.coerceIn(files.indices)
                                                        val b = to.coerceIn(files.indices)
                                                        val (lo, hi) = if (a <= b) a to b else b to a
                                                        dispatcher.onRangeSelect(
                                                            files[lo].path,
                                                            files[hi].path,
                                                        )
                                                    }
                                                    selectRange(startIndex, startIndex)
                                                    var lastIndex = startIndex
                                                    while (true) {
                                                        val event =
                                                            awaitPointerEvent(PointerEventPass.Initial)
                                                        val change =
                                                            event.changes.firstOrNull { it.pressed }
                                                                ?: break
                                                        val edge = with(density) { 48.dp.toPx() }
                                                        val bottom = size.height.toFloat() - edge
                                                        val speed = with(density) { 16.dp.toPx() }
                                                        val delta = when {
                                                            change.position.y < edge ->
                                                                -((edge - change.position.y) / edge) * speed
                                                            change.position.y > bottom ->
                                                                ((change.position.y - bottom) / edge) * speed
                                                            else -> 0f
                                                        }
                                                        if (delta != 0f) pageListState.dispatchRawDelta(delta)
                                                        val idx =
                                                            indexAtY(change.position.y) ?: lastIndex
                                                        if (idx != lastIndex) {
                                                            lastIndex = idx
                                                            selectRange(startIndex, idx)
                                                        }
                                                        if (event.changes.all { !it.pressed }) break
                                                    }
                                                }
                                            },
                                        state = pageListState
                                    ) {
                                        fun LazyListScope.fileItems(
                                            list: List<FileInfo>,
                                            keyPrefix: String,
                                        ) {
                                            items(
                                                items = list,
                                                key = { keyPrefix + it.path }
                                            ) { file ->
                                            val isSelected = file.path in selectedFiles
                                            val isLastOpened = file.path == panelState.lastOpenedPath
                                            val dragPaths = remember(file.path, selectedFilesList) {
                                                if (file.path in selectedFiles) selectedFilesList else listOf(file.path)
                                            }
                                            val isArchiveDropTarget = dragDropEnabled &&
                                                !file.isDirectory &&
                                                FileTypeUtils.isZipWritableArchive(file.path)
                                            val isFolderDropTarget = dragDropEnabled &&
                                                file.isDirectory &&
                                                file.name != ".."
                                            val onDropIntoFolder = remember(file.path) {
                                                { paths: List<String>, isCopy: Boolean, sourcePanel: Int? ->
                                                    dispatcher.onDropFilesToPath(file.path, paths, isCopy, sourcePanel)
                                                }
                                            }
                                            val onFileClick = remember(file.path, isSelectionMode) {
                                                {
                                                    onActivate()
                                                    if (isSelectionMode) {
                                                        dispatcher.onSelectionToggle(file.path)
                                                    } else {
                                                        dispatcher.onFileClick(file)
                                                    }
                                                }
                                            }
                                            val onFileLongClick = remember(file.path) {
                                                {
                                                    onActivate()
                                                    dispatcher.actionFile = file
                                                }
                                            }
                                            val onSwipeSelect = remember(file.path) {
                                                { dispatcher.onSwipeSelect(file.path) }
                                            }
                                            val onDropOntoArchive = remember(file.path) {
                                                { paths: List<String>, sourcePanel: Int? ->
                                                    dispatcher.onDropFilesOntoArchive(file.path, paths, sourcePanel)
                                                }
                                            }
                                            val onExternalMoveCompleted = remember(dispatcher) {
                                                { paths: List<String> -> dispatcher.onExternalMoveCompleted(paths) }
                                            }
                                            FileItem(
                                                fileInfo = file,
                                                isSelected = isSelected,
                                                isLastOpened = isLastOpened,
                                                onClick = onFileClick,
                                                onLongClick = onFileLongClick,
                                                onSwipeSelect = onSwipeSelect,
                                                dragEnabled = dragDropEnabled && !isSelectionMode && file.name != "..",
                                                dragPaths = dragPaths,
                                                sourcePanelIndex = panelIndex,
                                                onExternalMoveCompleted = onExternalMoveCompleted,
                                                archiveDropEnabled = isArchiveDropTarget,
                                                onDropOntoArchive = onDropOntoArchive,
                                                folderDropEnabled = isFolderDropTarget,
                                                onDropIntoFolder = onDropIntoFolder,
                                                thumbnail = ApkIconRepository.get(file.path),
                                                appBadgeIcon = AppIconRepository.get(file.path),
                                                showSelectionGutter = isWideLayout,
                                                compact = windowSizeClass == WindowSizeClass.COMPACT,
                                                selectionBackground = selectionBackground,
                                            )
                                        }
                                        }

                                        fileItems(normalFiles, "")
                                        if (hiddenFolders.isNotEmpty()) {
                                            item(key = "hidden_folders_header") {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            panelScope.launch {
                                                                settingsRepository.setHiddenFoldersExpanded(
                                                                    !hiddenFoldersExpanded
                                                                )
                                                            }
                                                        }
                                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Icon(
                                                        imageVector =
                                                            if (hiddenFoldersExpanded) Icons.Default.KeyboardArrowUp
                                                            else Icons.Default.KeyboardArrowDown,
                                                        contentDescription =
                                                            if (hiddenFoldersExpanded) strHiddenFoldersCollapse
                                                            else strHiddenFoldersExpand,
                                                    )
                                                    BasicText(
                                                        text = "$strHiddenFolders (${hiddenFolders.size})",
                                                        style = OinkTheme.textStyles.label.copy(
                                                            color = LocalContentColor.current,
                                                        ),
                                                    )
                                                }
                                            }
                                            if (hiddenFoldersExpanded) {
                                                fileItems(hiddenFolders, "hidden:")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            } // Column
        } // Row
    } // Surface
}

/**
 * 进/出文件夹过渡：
 * - iOS：整页左右推入（进出都全宽，配合 clip + 不透明底，旧文字不会叠上来）
 * - M3：Shared Axis Z（单次缩放，淡入淡出更短更轻）
 */
private fun folderNavTransition(
    initialPath: String,
    targetPath: String,
    style: String,
): ContentTransform {
    val goingDeeper = targetPath.length > initialPath.length &&
        (targetPath.startsWith(initialPath.trimEnd('/')) || initialPath.isBlank())

    return when (style) {
        SettingsRepository.VALUE_LIST_MOTION_IOS -> {
            val duration = 180
            // 进出都走全宽，旧页完全滑出，不会露出旧 item 文本
            if (goingDeeper) {
                slideInHorizontally(tween(duration, easing = FastOutSlowInEasing)) { it } togetherWith
                    slideOutHorizontally(tween(duration, easing = FastOutSlowInEasing)) { -it }
            } else {
                slideInHorizontally(tween(duration, easing = FastOutSlowInEasing)) { -it } togetherWith
                    slideOutHorizontally(tween(duration, easing = FastOutSlowInEasing)) { it }
            }
        }
        else -> {
            val duration = 120
            if (goingDeeper) {
                (fadeIn(tween(duration)) + scaleIn(
                    initialScale = 0.98f,
                    animationSpec = tween(duration, easing = FastOutSlowInEasing),
                )) togetherWith (fadeOut(tween(duration / 2)) + scaleOut(
                    targetScale = 1.01f,
                    animationSpec = tween(duration / 2),
                ))
            } else {
                (fadeIn(tween(duration)) + scaleIn(
                    initialScale = 1.01f,
                    animationSpec = tween(duration, easing = FastOutSlowInEasing),
                )) togetherWith (fadeOut(tween(duration / 2)) + scaleOut(
                    targetScale = 0.98f,
                    animationSpec = tween(duration / 2),
                ))
            }
        }
    }
}

/** 空目录占位：柔和圆形图标底 + 标题/短说明，替代原先干巴巴的单行文字。 */
@Composable
private fun EmptyFolderPlaceholder(
    title: String,
    hint: String,
    onActivate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier.clickable(onClick = onActivate),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(scheme.surfaceContainerHighest.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.FolderOpen,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant.copy(alpha = 0.72f),
                    modifier = Modifier.size(34.dp),
                )
            }
            BasicText(
                text = title,
                style = OinkTheme.textStyles.h4.copy(color = scheme.onSurface.copy(alpha = 0.88f), textAlign = TextAlign.Center)
            )
            BasicText(
                text = hint,
                style = OinkTheme.textStyles.body.copy(color = scheme.onSurfaceVariant.copy(alpha = 0.78f), textAlign = TextAlign.Center)
            )
        }
    }
}

private fun computeParentPath(path: String): String {
    if (FtpPathUtils.isFtpPath(path)) {
        return FtpPathUtils.getParentPath(path) ?: path
    }
    if (isSafPath(path)) {
        return getSafParentPath(path) ?: path
    }
    return File(path).parent ?: path
}
