package zhiqiu.app.fileharbor.ui.screen.filelist.components
import zhiqiu.app.fileharbor.ui.screen.filelist.FileTap
import zhiqiu.app.fileharbor.ui.screen.filelist.fileTap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import zhiqiu.app.fileharbor.ui.util.ResponsiveLayout
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.app.fileharbor.core.saf.getSafParentPath
import zhiqiu.app.fileharbor.core.saf.isSafPath
import zhiqiu.app.fileharbor.ui.screen.filelist.lastOpenedFileByPanel
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.empty_dir
import fileharbor.shared.generated.resources.empty_dir_hint
import fileharbor.shared.generated.resources.error_permission_title
import fileharbor.shared.generated.resources.hidden_entries_collapse
import fileharbor.shared.generated.resources.hidden_entries_expand
import fileharbor.shared.generated.resources.hidden_entries_expand_more
import fileharbor.shared.generated.resources.loading
import org.jetbrains.compose.resources.stringResource
import zhiqiu.applewidgets.kmp.oink.basic.OinkDots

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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.FolderOpen
import zhiqiu.app.fileharbor.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.IconButton
import zhiqiu.app.fileharbor.ui.basic.Surface
import zhiqiu.app.fileharbor.ui.m3.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import java.io.File
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileharbor.core.util.FileTypeUtils
import zhiqiu.app.fileharbor.core.util.FtpPathUtils
import zhiqiu.app.fileharbor.core.util.VirtualRootPaths
import zhiqiu.app.fileharbor.data.SettingsRepository
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.app.fileharbor.domain.model.FileListState
import zhiqiu.app.fileharbor.getPlatform
import zhiqiu.app.fileharbor.ui.theme.SelectionBackgroundDark
import zhiqiu.app.fileharbor.ui.theme.SelectionBackgroundLight
import zhiqiu.app.fileharbor.ui.util.WindowSizeClass
import zhiqiu.app.fileharbor.ui.util.rememberWindowSizeClass
import zhiqiu.app.fileharbor.ui.component.LazyColumnScrollbar
import zhiqiu.app.fileharbor.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileharbor.ui.screen.filelist.FileActionDispatcher
import zhiqiu.app.fileharbor.ui.screen.filelist.PanelState
import zhiqiu.app.fileharbor.ui.screen.filelist.dnd.FileDragSession
import zhiqiu.app.fileharbor.ui.screen.filelist.AppIconRepository
import zhiqiu.app.fileharbor.ui.screen.filelist.dnd.filePanelDropTarget

/** 用于文件夹切换动画的稳定渲染快照（Loading 时保留上一页，避免闪两下） */
private data class FolderRenderTarget(
    val path: String,
    val listState: FileListState,
)

/** 隐藏项与普通项混排，仅通过浅色文字/图标与内联展开区分；「..」是返回上级行，不算隐藏项。 */
internal fun isHiddenEntry(file: FileInfo): Boolean = file.isHidden

internal const val HIDDEN_ENTRY_PAGE_SIZE = 3

/** 文件行或隐藏项的内联展开/收回 item；fileIndex 对应原始排序列表。 */
internal sealed interface FileListDisplayItem {
    data class Entry(val file: FileInfo, val fileIndex: Int) : FileListDisplayItem
    object ExpandHiddenEntries : FileListDisplayItem
    object CollapseHiddenEntries : FileListDisplayItem
}

/** 展开：3 → 6 → 12 → 24 …，每次翻倍。 */
internal fun nextHiddenEntriesVisibleCount(current: Int): Int {
    val base = current.coerceAtLeast(HIDDEN_ENTRY_PAGE_SIZE).toLong()
    return (base * 2).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
}

/** 收回：24 → 12 → 6 → 3，与展开对称，最低保留一页。 */
internal fun previousHiddenEntriesVisibleCount(current: Int): Int =
    maxOf(HIDDEN_ENTRY_PAGE_SIZE, current / 2)

/** 展开/收回 item 固定插在「已显示的最后一个隐藏项」与「第一个非隐藏项」之间。 */
internal fun buildFileListDisplayItems(
    files: List<FileInfo>,
    visibleHiddenCount: Int,
): List<FileListDisplayItem> {
    // 隐藏文件和隐藏文件夹都参与内联分批展开，两类条目行为一致。
    val hiddenIndexes = files.indices.filter { isHiddenEntry(files[it]) }
    val count = visibleHiddenCount.coerceAtLeast(HIDDEN_ENTRY_PAGE_SIZE)
    val shownList = hiddenIndexes.take(count)
    val shown = shownList.toSet()
    val lastShownIndex = shownList.lastOrNull()
    val hasMore = hiddenIndexes.size > shown.size
    val canCollapse = count > HIDDEN_ENTRY_PAGE_SIZE
    return buildList {
        files.forEachIndexed { index, file ->
            if (isHiddenEntry(file) && index !in shown) {
                return@forEachIndexed
            }
            add(FileListDisplayItem.Entry(file, index))
            if (index == lastShownIndex) {
                if (canCollapse) add(FileListDisplayItem.CollapseHiddenEntries)
                if (hasMore) add(FileListDisplayItem.ExpandHiddenEntries)
            }
        }
    }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FilePanel(
    panelIndex: Int,
    panelState: PanelState,
    isActive: Boolean,
    isMultiSelectMode: Boolean,
    dispatcher: FileActionDispatcher,
    isCtrlOrMetaPressed: Boolean = false,
    isShiftPressed: Boolean = false,
    onActivate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSelectionMode = isMultiSelectMode
    val strLoading = stringResource(Res.string.loading)
    val strEmptyDir = stringResource(Res.string.empty_dir)
    val strEmptyDirHint = stringResource(Res.string.empty_dir_hint)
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
    val density = LocalDensity.current
    var paneWidth by remember { mutableStateOf<Int?>(null) }
    val compactPane = windowSizeClass == WindowSizeClass.COMPACT ||
        paneWidth?.let { ResponsiveLayout.isNarrowPane(with(density) { it.toDp() }) } == true
    val isWideLayout = windowSizeClass == WindowSizeClass.EXPANDED && !compactPane
    // 每行都要用选区色，配置读取放在面板层，避免滚动时每行都查一次系统主题
    val selectionBackground = if (isSystemInDarkTheme()) SelectionBackgroundDark else SelectionBackgroundLight
    val settingsRepository = LocalSettingsRepository.current
    val listMotionStyle by settingsRepository.listMotionStyle.collectAsState(
        initial = SettingsRepository.VALUE_LIST_MOTION_M3
    )
    // 桌面端单击选中（聚焦）模式，默认关闭时单击直接打开
    val desktopClickToSelect by settingsRepository.desktopClickToSelect.collectAsState(
        initial = SettingsRepository.VALUE_FALSE
    )
    // 展开数量只在当前页面内保留，默认 3，不写入偏好设置
    var hiddenEntryVisibleCount by remember(panelIndex) {
        mutableStateOf(HIDDEN_ENTRY_PAGE_SIZE)
    }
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
        shape = RectangleShape,
        color = paneColor,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(2.dp)
                    .background(railColor),
            )
            Column(modifier = Modifier.weight(1f).fillMaxHeight().onSizeChanged { paneWidth = it.width }) {
            // 独立的「..」文件夹项（常规文件夹样式），点按返回上级
            // 此电脑是虚拟根，没有更上一级，不显示该项
            val parentFileInfo = remember(panelState.path, panelState.archivePreview) {
                if (VirtualRootPaths.isComputer(panelState.path)) null else FileInfo(
                    name = "..",
                    path = panelState.archivePreview?.archivePath
                        ?: computeParentPath(panelState.path),
                    size = 0L,
                    lastModified = 0L,
                    isDirectory = true,
                    mimeType = "",
                )
            }
            if (parentFileInfo != null) {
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
                    compact = compactPane,
                    selectionBackground = selectionBackground,
                )
            }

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
                // 隐藏项与普通项同一列表混排，顺序即 ViewModel 的目录优先 + 文件名排序。
                // 隐藏文件与隐藏文件夹默认共只放前 3 个，后面插入内联展开图标，点击后按批追加。
                val allFiles =
                    (target.listState as? FileListState.Success)?.files.orEmpty()
                val displayItems = remember(allFiles, hiddenEntryVisibleCount) {
                    buildFileListDisplayItems(allFiles, hiddenEntryVisibleCount)
                }
                val remainingHiddenEntries = remember(allFiles, hiddenEntryVisibleCount) {
                    val total = allFiles.count(::isHiddenEntry)
                    (total - hiddenEntryVisibleCount).coerceAtLeast(0)
                }
                // 从子页面（文本编辑器/图片预览等）返回时，恢复选中 + 滚动到刚才打开的文件
                LaunchedEffect(target.path, displayItems) {
                    val pendingPath = lastOpenedFileByPanel.remove(panelIndex) ?: return@LaunchedEffect
                    var located = false
                    snapshotFlow {
                        displayItems.indexOfFirst {
                            it is FileListDisplayItem.Entry && it.file.path == pendingPath
                        }
                    }.collect { lazyIndex ->
                        if (!located && lazyIndex >= 0) {
                            located = true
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
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    OinkDots(dotSize = 10.dp)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    BasicText(
                                        text = strLoading,
                                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                                    )
                                }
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
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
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
                                                .padding(vertical = 4.dp),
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
                                        modifier = Modifier.fillMaxSize(),
                                        state = pageListState
                                    ) {
                                        items(
                                            items = displayItems,
                                            key = { item ->
                                                when (item) {
                                                    is FileListDisplayItem.Entry -> item.file.path
                                                    FileListDisplayItem.ExpandHiddenEntries -> "expand_hidden_entries"
                                                    FileListDisplayItem.CollapseHiddenEntries -> "collapse_hidden_entries"
                                                }
                                            }
                                        ) { displayItem ->
                                            when (displayItem) {
                                                FileListDisplayItem.CollapseHiddenEntries -> {
                                                    Row(
                                                        modifier = Modifier
                                                            .animateItem()
                                                            .fillMaxWidth()
                                                            .clickable {
                                                                hiddenEntryVisibleCount =
                                                                    previousHiddenEntriesVisibleCount(
                                                                        hiddenEntryVisibleCount
                                                                    )
                                                            }
                                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.KeyboardArrowUp,
                                                            contentDescription = stringResource(
                                                                Res.string.hidden_entries_collapse
                                                            ),
                                                            tint = OinkTheme.colors.text2,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        BasicText(
                                                            text = stringResource(
                                                                Res.string.hidden_entries_collapse
                                                            ),
                                                            style = OinkTheme.textStyles.label.copy(
                                                                color = OinkTheme.colors.text2,
                                                            ),
                                                        )
                                                    }
                                                }
                                                FileListDisplayItem.ExpandHiddenEntries -> {
                                                    Row(
                                                        modifier = Modifier
                                                            .animateItem()
                                                            .fillMaxWidth()
                                                            .clickable {
                                                                hiddenEntryVisibleCount =
                                                                    nextHiddenEntriesVisibleCount(
                                                                        hiddenEntryVisibleCount
                                                                    )
                                                            }
                                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.KeyboardArrowDown,
                                                            contentDescription = stringResource(
                                                                Res.string.hidden_entries_expand
                                                            ),
                                                            tint = OinkTheme.colors.text2,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        BasicText(
                                                            text = stringResource(
                                                                Res.string.hidden_entries_expand_more,
                                                                remainingHiddenEntries,
                                                            ),
                                                            style = OinkTheme.textStyles.label.copy(
                                                                color = OinkTheme.colors.text2,
                                                            ),
                                                        )
                                                    }
                                                }
                                                is FileListDisplayItem.Entry -> {
                                                    val file = displayItem.file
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
                                            val onFileClick = remember(
                                                file.path,
                                                isSelectionMode,
                                                isDesktop,
                                                desktopClickToSelect,
                                                isCtrlOrMetaPressed,
                                                isShiftPressed,
                                                panelState.swipeAnchorPath,
                                                selectedFiles,
                                            ) {
                                                {
                                                    onActivate()
                                                    when (fileTap(
                                                        selecting = !isDesktop && isSelectionMode,
                                                        clickToSelect = isDesktop && desktopClickToSelect == SettingsRepository.VALUE_TRUE,
                                                        toggleModifier = isDesktop && isCtrlOrMetaPressed,
                                                        rangeModifier = isDesktop && isShiftPressed,
                                                    )) {
                                                        FileTap.Toggle -> dispatcher.onSelectionToggle(file.path)
                                                        FileTap.Range -> {
                                                            val anchor = panelState.swipeAnchorPath
                                                                ?: selectedFiles.firstOrNull()
                                                            if (anchor != null) {
                                                                dispatcher.onRangeSelect(anchor, file.path)
                                                            } else {
                                                                dispatcher.onFocusFile(file.path)
                                                            }
                                                        }
                                                        FileTap.Focus -> dispatcher.onFocusFile(file.path)
                                                        FileTap.Open -> dispatcher.onFileClick(file)
                                                    }
                                                }
                                            }
                                            val onFileDoubleClick = remember(
                                                file.path,
                                                isDesktop,
                                                desktopClickToSelect,
                                                isCtrlOrMetaPressed,
                                                isShiftPressed,
                                            ) {
                                                if (isDesktop &&
                                                    desktopClickToSelect == SettingsRepository.VALUE_TRUE &&
                                                    !isCtrlOrMetaPressed && !isShiftPressed
                                                ) {
                                                    {
                                                        onActivate()
                                                        dispatcher.onFileClick(file)
                                                    }
                                                } else {
                                                    null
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
                                                modifier = Modifier.animateItem(),
                                                fileInfo = file,
                                                isSelected = isSelected,
                                                isFocused = isDesktop && !isSelectionMode && isSelected,
                                                isLastOpened = isLastOpened,
                                                isHidden = isHiddenEntry(file),
                                                onClick = onFileClick,
                                                onLongClick = onFileLongClick,
                                                onDoubleClick = onFileDoubleClick,
                                                onSwipeSelect = onSwipeSelect,
                                                dragEnabled = dragDropEnabled &&
                                                    (!isSelectionMode || isSelected) && file.name != "..",
                                                dragPaths = dragPaths,
                                                sourcePanelIndex = panelIndex,
                                                onExternalMoveCompleted = onExternalMoveCompleted,
                                                archiveDropEnabled = isArchiveDropTarget,
                                                onDropOntoArchive = onDropOntoArchive,
                                                folderDropEnabled = isFolderDropTarget,
                                                onDropIntoFolder = onDropIntoFolder,
                                                thumbnail = AppIconRepository.get(file.path),
                                                appBadgeIcon = AppIconRepository.get(file.path),
                                                showSelectionGutter = isWideLayout,
                                                compact = compactPane,
                                                selectionBackground = selectionBackground,
                                            )
                                                }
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

@Composable
private fun EmptyFolderPlaceholder(
    title: String,
    hint: String,
    onActivate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OinkTheme.colors
    Box(modifier.clickable(onClick = onActivate), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.FolderOpen,
                contentDescription = null,
                tint = colors.text3,
                modifier = Modifier.size(24.dp),
            )
            BasicText(title, style = OinkTheme.textStyles.label.copy(color = colors.text, textAlign = TextAlign.Center))
            BasicText(hint, style = OinkTheme.textStyles.caption.copy(color = colors.text2, textAlign = TextAlign.Center))
        }
    }
}

private fun computeParentPath(path: String): String {
    if (VirtualRootPaths.isWindowsDriveRoot(path)) return VirtualRootPaths.COMPUTER
    if (FtpPathUtils.isFtpPath(path)) {
        return FtpPathUtils.getParentPath(path) ?: path
    }
    if (isSafPath(path)) {
        return getSafParentPath(path) ?: path
    }
    return File(path).parent ?: path
}
