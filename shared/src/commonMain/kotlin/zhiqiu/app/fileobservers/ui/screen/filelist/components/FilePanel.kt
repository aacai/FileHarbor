package zhiqiu.app.fileobservers.ui.screen.filelist.components

import zhiqiu.app.fileobservers.core.saf.getSafParentPath
import zhiqiu.app.fileobservers.core.saf.isSafPath
import zhiqiu.app.fileobservers.ui.screen.filelist.lastOpenedFileByPanel
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.empty_dir
import fileobserverskm.shared.generated.resources.loading
import org.jetbrains.compose.resources.stringResource

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.core.util.FileTypeUtils
import zhiqiu.app.fileobservers.core.util.FtpPathUtils
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.domain.model.FileListState
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.ui.util.WindowSizeClass
import zhiqiu.app.fileobservers.ui.util.rememberWindowSizeClass
import zhiqiu.app.fileobservers.ui.component.LazyColumnScrollbar
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileobservers.ui.screen.filelist.ApkIconRepository
import zhiqiu.app.fileobservers.ui.screen.filelist.FileActionDispatcher
import zhiqiu.app.fileobservers.ui.screen.filelist.PanelState
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.FileDragSession
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.filePanelDropTarget
import java.io.File

/** 用于文件夹切换动画的稳定渲染快照（Loading 时保留上一页，避免闪两下） */
private data class FolderRenderTarget(
    val path: String,
    val listState: FileListState,
)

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
    onActivate: () -> Unit,
    onBreadcrumbClick: (String) -> Unit = {},
    onBreadcrumbLongPress: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isSelectionMode = isMultiSelectMode
    val strLoading = stringResource(Res.string.loading)
    val strEmptyDir = stringResource(Res.string.empty_dir)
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
    val settingsRepository = LocalSettingsRepository.current
    val listMotionStyle by settingsRepository.listMotionStyle.collectAsState(
        initial = SettingsRepository.VALUE_LIST_MOTION_M3
    )
    // 不透明页底，切换时旧列表文字不会透到新页上
    val pageBackground = MaterialTheme.colorScheme.surfaceContainerLow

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

    val paneColor = when {
        isDragOver -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.28f)
        isActive -> MaterialTheme.colorScheme.surface
        else -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f)
    }
    val railColor = when {
        isDragOver -> MaterialTheme.colorScheme.tertiary
        isActive -> MaterialTheme.colorScheme.primary
        else -> Color.Transparent
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(onActivate, isDesktop) {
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
                    .width(3.dp)
                    .background(railColor, RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp)),
            )
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            if (panelState.path.isNotBlank()) {
                PathBreadcrumb(
                    path = panelState.path,
                    onSegmentClick = onBreadcrumbClick,
                    onSegmentLongPress = onBreadcrumbLongPress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                )
            }
            val parentFileInfo = remember(panelState.path, panelState.archivePreview) {
                FileInfo(
                    name = "..",
                    path = panelState.archivePreview?.archivePath
                        ?: computeParentPath(panelState.path),
                    size = 0L,
                    lastModified = 0L,
                    isDirectory = true,
                    mimeType = ""
                )
            }
            FileItem(
                fileInfo = parentFileInfo,
                isSelected = false,
                onClick = { onActivate(); dispatcher.onNavigateUp() },
                onLongClick = {},
                onSwipeSelect = null
            )

            AnimatedContent(
                targetState = renderTarget,
                transitionSpec = {
                    folderNavTransition(
                        initialPath = initialState.path,
                        targetPath = targetState.path,
                        style = listMotionStyle,
                    ).using(SizeTransform(clip = true))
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
                    }.collect { scrollByPath[target.path] = it }
                }
                DisposableEffect(target.path) {
                    onDispose {
                        scrollByPath[target.path] = SavedListScroll(
                            pageListState.firstVisibleItemIndex,
                            pageListState.firstVisibleItemScrollOffset,
                        )
                    }
                }
                // 从子页面（文本编辑器/图片预览等）返回时，恢复选中 + 滚动到刚才打开的文件
                LaunchedEffect(target.path) {
                    val pendingPath = lastOpenedFileByPanel.remove(panelIndex) ?: return@LaunchedEffect
                    var located = false
                    snapshotFlow {
                        (panelState.fileListState as? FileListState.Success)
                            ?.files?.indexOfFirst { it.path == pendingPath } ?: -1
                    }.collect { index ->
                        if (!located && index >= 0) {
                            located = true
                            pageListState.scrollToItem(index)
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
                                Text(strLoading, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        is FileListState.Empty -> {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .clickable(onClick = onActivate),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(strEmptyDir, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        is FileListState.Error -> {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .clickable(onClick = onActivate),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(state.message, color = MaterialTheme.colorScheme.error)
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
                                            .pointerInput(isWideLayout, pageListState, dispatcher) {
                                                if (!isWideLayout) return@pointerInput
                                                val files =
                                                    (panelState.fileListState as? FileListState.Success)?.files
                                                        ?: return@pointerInput
                                                val gutterPx =
                                                    with(density) { (SelectionGutterWidth + 8.dp).toPx() }
                                                val indexAtY: (Float) -> Int? = { y ->
                                                    pageListState.layoutInfo.visibleItemsInfo
                                                        .firstOrNull { y >= it.offset && y < it.offset + it.size }
                                                        ?.index?.takeIf { it in files.indices }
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
                                        items(
                                            items = state.files,
                                            key = { file -> file.path }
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
                                                modifier = Modifier.animateItem(
                                                    fadeInSpec = null,
                                                    fadeOutSpec = null,
                                                    placementSpec = tween(120, easing = FastOutSlowInEasing),
                                                ),
                                                dragEnabled = dragDropEnabled && !isSelectionMode && file.name != "..",
                                                dragPaths = dragPaths,
                                                sourcePanelIndex = panelIndex,
                                                onExternalMoveCompleted = onExternalMoveCompleted,
                                                archiveDropEnabled = isArchiveDropTarget,
                                                onDropOntoArchive = onDropOntoArchive,
                                                folderDropEnabled = isFolderDropTarget,
                                                onDropIntoFolder = onDropIntoFolder,
                                                thumbnail = ApkIconRepository.get(file.path),
                                            )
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

private fun computeParentPath(path: String): String {
    if (FtpPathUtils.isFtpPath(path)) {
        return FtpPathUtils.getParentPath(path) ?: path
    }
    if (isSafPath(path)) {
        return getSafParentPath(path) ?: path
    }
    return File(path).parent ?: path
}
