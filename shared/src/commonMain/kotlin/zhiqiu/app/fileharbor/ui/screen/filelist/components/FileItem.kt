package zhiqiu.app.fileharbor.ui.screen.filelist.components
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.app.fileharbor.ui.util.ResponsiveLayout
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.collection.MutableScatterMap
import androidx.compose.animation.core.Spring
import zhiqiu.app.fileharbor.ui.screen.filelist.dnd.FileDragSession
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SwapHoriz
import zhiqiu.app.fileharbor.ui.m3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.drive_usage
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import zhiqiu.app.fileharbor.core.util.formatDateTime
import zhiqiu.app.fileharbor.core.util.formatFileSize
import zhiqiu.app.fileharbor.core.util.FileTypeUtils
import zhiqiu.app.fileharbor.core.util.isImageFile
import zhiqiu.app.fileharbor.core.util.isVideoFile
import zhiqiu.app.fileharbor.core.util.needsPlatformImageDecoder
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.app.fileharbor.extractImageThumbnail
import zhiqiu.app.fileharbor.extractVideoThumbnail
import zhiqiu.app.fileharbor.getPlatform
import zhiqiu.app.fileharbor.isSecondaryClick
import zhiqiu.app.fileharbor.ui.screen.filelist.dnd.fileArchiveDropTarget
import zhiqiu.app.fileharbor.ui.screen.filelist.dnd.fileFolderDropTarget
import zhiqiu.app.fileharbor.ui.screen.filelist.dnd.fileItemDragSource
import zhiqiu.codeeditor.render.isDarkTheme

private const val SWIPE_DIRECTION_THRESHOLD_DP = 20f
private const val SWIPE_TRIGGER_THRESHOLD_DP = 80f
private const val SWIPE_DIRECTION_RATIO = 1.5f

private fun isApkFile(fileInfo: FileInfo): Boolean =
    FileTypeUtils.isApkFile(fileInfo.name) ||
        fileInfo.mimeType == "application/vnd.android.package-archive"

private const val THUMBNAIL_MAX_SIZE = 128

internal fun getFileIcon(fileInfo: FileInfo): ImageVector {
    if (fileInfo.isDirectory) return Icons.Default.Folder
    return when {
        isApkFile(fileInfo) -> Icons.Default.Android
        isImageFile(fileInfo.mimeType, fileInfo.name) -> Icons.Default.Image
        isVideoFile(fileInfo.mimeType, fileInfo.name) -> Icons.Default.Movie
        fileInfo.mimeType.startsWith("audio/") -> Icons.Default.MusicNote
        fileInfo.mimeType.startsWith("text/") -> Icons.Default.Description
        FileTypeUtils.isArchiveFile(fileInfo.name) -> Icons.Default.FolderZip
        else -> Icons.Default.Description
    }
}

internal val SelectionGutterWidth = 18.dp

@Composable
internal fun FileItem(
    fileInfo: FileInfo,
    isSelected: Boolean,
    isFocused: Boolean = false,
    onClick: () -> Unit,
    isLastOpened: Boolean = false,
    isHidden: Boolean = false,
    onLongClick: () -> Unit,
    onDoubleClick: (() -> Unit)? = null,
    onSwipeSelect: (() -> Unit)?,
    isPendingCompare: Boolean = false,
    modifier: Modifier = Modifier,
    dragEnabled: Boolean = false,
    dragPaths: List<String> = emptyList(),
    sourcePanelIndex: Int = 0,
    onExternalMoveCompleted: (List<String>) -> Unit = {},
    archiveDropEnabled: Boolean = false,
    onDropOntoArchive: (paths: List<String>, sourcePanelIndex: Int?) -> Unit = { _, _ -> },
    folderDropEnabled: Boolean = false,
    onDropIntoFolder: (paths: List<String>, isCopy: Boolean, sourcePanelIndex: Int?) -> Unit = { _, _, _ -> },
    thumbnail: ImageBitmap? = null,
    appBadgeIcon: ImageBitmap? = null,
    /** 由面板传入，避免每行再读 WindowSizeClass */
    showSelectionGutter: Boolean = false,
    /** 小屏（WindowSizeClass.COMPACT）时缩小文件名与元信息字号 */
    compact: Boolean = false,
    /** 由面板按主题计算一次后传入，避免每行读取系统配置 */
    selectionBackground: Color,
) {
    val isAndroid = remember { getPlatform().name.startsWith("Android") }
    val itemDragEnabled = dragEnabled

    var swipeOffset by remember { mutableStateOf(0f) }
    // 行离开组合（懒列表回收）时清掉指向自己的悬停，否则悬停高亮会泄漏
    DisposableEffect(fileInfo.path) {
        onDispose { FileDragSession.onItemDisposed(fileInfo.path) }
    }
    // 压缩包高亮从拖拽会话的单一悬停真相派生，避免未悬停到的压缩包误高亮
    val isArchiveDragOver = archiveDropEnabled &&
        FileDragSession.hoveredArchivePath == fileInfo.path
    // 目录高亮同理；无效落点（拖目录自身/其子孙）不高亮，drop 也不会生效
    val isFolderDragOver = folderDropEnabled && fileInfo.isDirectory &&
        FileDragSession.hoveredFolderPath == fileInfo.path &&
        FileDragSession.hoveredFolderValid
    val currentOnSwipeSelect by rememberUpdatedState(onSwipeSelect)
    val targetBackground = when {
        isArchiveDragOver -> OinkTheme.colors.accentTint
        isFolderDragOver -> OinkTheme.colors.accentTint
        isPendingCompare -> OinkTheme.colors.accentTint
        isFocused -> OinkTheme.colors.accentTint
        isSelected -> selectionBackground
        swipeOffset != 0f -> selectionBackground.copy(alpha = 0.35f)
        else -> Color.Transparent
    }
    val rowBackground by animateColorAsState(
        targetValue = targetBackground,
        animationSpec = tween(durationMillis = 180),
        label = "fileItemBackground"
    )
    val animatedSwipeOffset by animateFloatAsState(
        targetValue = swipeOffset,
        animationSpec = if (swipeOffset == 0f) {
            spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy)
        } else {
            tween(durationMillis = 0)
        },
        label = "fileItemSwipe"
    )
    val contentColor = if (isHidden) OinkTheme.colors.text.copy(alpha = 0.65f) else OinkTheme.colors.text
    // 时间/大小改用 text2（onSurfaceVariant）：暗色下 outline 只有 15% 白，几乎看不清
    val metaColor =
        if (isHidden) OinkTheme.colors.text2.copy(alpha = 0.75f) else OinkTheme.colors.text2

    FileItemContent(
        fileInfo = fileInfo,
        thumbnail = thumbnail,
        appBadgeIcon = appBadgeIcon,
        modifier = modifier,
        rowBackground = rowBackground,
        animatedSwipeOffset = animatedSwipeOffset,
        contentColor = contentColor,
        metaColor = metaColor,
        isAndroid = isAndroid,
        itemDragEnabled = itemDragEnabled,
        archiveDropEnabled = archiveDropEnabled,
        sourcePanelIndex = sourcePanelIndex,
        dragPaths = dragPaths,
        currentOnSwipeSelect = currentOnSwipeSelect,
        onSwipeOffsetChange = { swipeOffset = it },
        onClick = onClick,
        onLongClick = onLongClick,
        onDoubleClick = onDoubleClick,
        onExternalMoveCompleted = onExternalMoveCompleted,
        onDropOntoArchive = onDropOntoArchive,
        folderDropEnabled = folderDropEnabled,
        onDropIntoFolder = onDropIntoFolder,
        isPendingCompare = isPendingCompare,
        isLastOpened = isLastOpened,
        isHidden = isHidden,
        showSelectionGutter = showSelectionGutter,
        compact = compact,
    )
}

@Composable
private fun FileItemContent(
    fileInfo: FileInfo,
    thumbnail: ImageBitmap?,
    appBadgeIcon: ImageBitmap?,
    modifier: Modifier,
    rowBackground: Color,
    animatedSwipeOffset: Float,
    contentColor: Color,
    metaColor: Color,
    isAndroid: Boolean,
    itemDragEnabled: Boolean,
    archiveDropEnabled: Boolean,
    sourcePanelIndex: Int,
    dragPaths: List<String>,
    currentOnSwipeSelect: (() -> Unit)?,
    onSwipeOffsetChange: (Float) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDoubleClick: (() -> Unit)?,
    onExternalMoveCompleted: (List<String>) -> Unit,
    onDropOntoArchive: (paths: List<String>, sourcePanelIndex: Int?) -> Unit,
    folderDropEnabled: Boolean = false,
    onDropIntoFolder: (paths: List<String>, isCopy: Boolean, sourcePanelIndex: Int?) -> Unit,
    isPendingCompare: Boolean = false,
    isLastOpened: Boolean = false,
    isHidden: Boolean = false,
    showSelectionGutter: Boolean = false,
    compact: Boolean = false,
) {
    val dense = isAndroid && compact
    val caption = OinkTheme.textStyles.caption
    val nameStyle = when {
        dense -> caption.copy(fontSize = ResponsiveLayout.PhoneFileNameSize, lineHeight = 15.sp)
        compact -> caption.copy(fontSize = 13.sp)
        else -> caption.copy(fontSize = 15.sp)
    }
    val metadataStyle = when {
        dense -> caption.copy(fontSize = ResponsiveLayout.PhoneFileMetadataSize, lineHeight = 12.sp)
        compact -> caption.copy(fontSize = 10.sp)
        else -> caption.copy(fontSize = 11.sp)
    }
    // Android：左滑时用 graphicsLayer 平移行会触发 HWUI prepareTree 栈溢出闪退，
    // 故移动端不做行位移视觉，仅保留滑动选中；桌面端仍保留拖移反馈。
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isAndroid) Modifier
                else Modifier.graphicsLayer { translationX = animatedSwipeOffset }
            )
            .background(rowBackground)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            if (showSelectionGutter) {
                Spacer(Modifier.width(SelectionGutterWidth))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                        .then(
                            if (folderDropEnabled && fileInfo.isDirectory) {
                                Modifier.fileFolderDropTarget(
                                    enabled = true,
                                    directoryPath = fileInfo.path,
                                    onDrop = onDropIntoFolder,
                                )
                            } else if (archiveDropEnabled) {
                                Modifier.fileArchiveDropTarget(
                                    enabled = true,
                                    archivePath = fileInfo.path,
                                    panelIndex = sourcePanelIndex,
                                    onDrop = onDropOntoArchive,
                                )
                            } else {
                                Modifier
                            }
                        )
                    .pointerInput(currentOnSwipeSelect) {
                    // Android 只禁用行位移动画，手势本身保留：滑动时靠背景高亮反馈，
                    // 不会触发 graphicsLayer 平移导致的 HWUI prepareTree 栈溢出。
                    val swipeCallback = currentOnSwipeSelect ?: return@pointerInput
                    val directionThreshold = SWIPE_DIRECTION_THRESHOLD_DP.dp.toPx()
                    val triggerThreshold = SWIPE_TRIGGER_THRESHOLD_DP.dp.toPx()
                    val eventPass = PointerEventPass.Initial

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = eventPass)
                        // 鼠标和桌面触控板的拖动交给系统拖放；只有触屏手势可以滑选。
                        if (down.type != PointerType.Touch) return@awaitEachGesture
                        var totalDragX = 0f
                        var totalDragY = 0f
                        var isHorizontal = false
                        var isVertical = false
                        var currentOffset = 0f
                        onSwipeOffsetChange(0f)

                        do {
                            val event = awaitPointerEvent(eventPass)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break

                            val dx = change.positionChange().x
                            val dy = change.positionChange().y
                            totalDragX += abs(dx)
                            totalDragY += abs(dy)

                            if (!isHorizontal && !isVertical) {
                                when {
                                    totalDragX > directionThreshold && totalDragX > totalDragY * SWIPE_DIRECTION_RATIO -> {
                                        isHorizontal = true
                                    }
                                    totalDragY > directionThreshold && totalDragY > totalDragX * SWIPE_DIRECTION_RATIO -> {
                                        isVertical = true
                                    }
                                }
                            }

                            when {
                                isHorizontal -> {
                                    change.consume()
                                    currentOffset += dx
                                    onSwipeOffsetChange(currentOffset)
                                }
                                isVertical -> {
                                    onSwipeOffsetChange(0f)
                                    break
                                }
                            }
                        } while (true)

                        if (isHorizontal && abs(currentOffset) > triggerThreshold) {
                            swipeCallback()
                        }
                        onSwipeOffsetChange(0f)
                    }
                }
                .then(
                    Modifier.fileItemDragSource(
                        enabled = itemDragEnabled,
                        dragPaths = dragPaths,
                        sourcePanelIndex = sourcePanelIndex,
                        onExternalMoveCompleted = onExternalMoveCompleted,
                    )
                )
                .then(
                    // macOS 双指点击即次级点击（右键），桌面端统一映射到长按，复用同一文件操作菜单。
                    // 触屏长按仍由 combinedClickable 处理，互不干扰。
                    if (isAndroid) Modifier
                    else Modifier.pointerInput(onLongClick) {
                        awaitEachGesture {
                            var triggered = false
                            var pressed = true
                            while (pressed) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (!triggered && event.isSecondaryClick()) {
                                    triggered = true
                                    onLongClick()
                                }
                                pressed = event.changes.any { it.pressed }
                            }
                        }
                    }
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                    onDoubleClick = onDoubleClick,
                )
                .then(if (dense) Modifier.heightIn(min = ResponsiveLayout.PhoneFileRowHeight) else Modifier)
                .padding(horizontal = OinkMetrics.Space2, vertical = if (dense) OinkMetrics.Space1 else OinkMetrics.Space2),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FileThumbnail(
                fileInfo = fileInfo,
                thumbnail = thumbnail,
                appBadgeIcon = appBadgeIcon,
                modifier = Modifier.size(if (dense) 20.dp else 24.dp).alpha(if (isHidden) 0.65f else 1f),
            )

            Spacer(modifier = Modifier.width(if (dense) OinkMetrics.Space2 else OinkMetrics.Space3))

            if (isPendingCompare) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = null,
                    tint = OinkTheme.colors.accentText,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = fileInfo.name,
                    style = nameStyle.copy(color = if (isLastOpened) OinkTheme.colors.accent else contentColor),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                // 「..」只显示文件夹名，不伪造时间/大小副标题
                if (fileInfo.name != "..") {
                    BasicText(
                        text = buildString {
                            val total = fileInfo.totalSpace
                            val free = fileInfo.freeSpace
                            if (total != null && free != null && total > 0) {
                                // 盘符：显示 已用/总容量 + 空闲，替代无意义的时间戳
                                append(
                                    stringResource(
                                        Res.string.drive_usage,
                                        (total - free).formatFileSize(),
                                        total.formatFileSize(),
                                        free.formatFileSize(),
                                    )
                                )
                            } else {
                                append(fileInfo.lastModified.formatDateTime())
                                if (!fileInfo.isDirectory) {
                                    append("  ")
                                    append(fileInfo.size.formatFileSize())
                                }
                            }
                        },
                        style = metadataStyle.copy(color = metaColor),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        }
    }
}

// 图片/视频缩略图内存缓存（APK 图标走 AppIconRepository）
// ScatterMap 无 per-entry Node 对象，比 HashMap 更省内存；缩略图缓存可能累积大量条目。
private val mediaThumbnailCache = MutableScatterMap<String, ImageBitmap>()

@Composable
private fun CachedBitmapThumbnail(
    path: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    loader: suspend () -> ImageBitmap?,
    fallback: @Composable () -> Unit,
) {
    var bitmap by remember(path) { mutableStateOf(mediaThumbnailCache[path]) }

    LaunchedEffect(path) {
        mediaThumbnailCache[path]?.let {
            bitmap = it
            return@LaunchedEffect
        }
        val loaded = withContext(Dispatchers.IO) {
            runCatching { loader() }.getOrNull()
        }
        if (loaded != null) {
            mediaThumbnailCache[path] = loaded
            bitmap = loaded
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val current = bitmap
        if (current != null) {
            Image(
                bitmap = current,
                contentDescription = null,
                contentScale = contentScale,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(4.dp))
            )
        } else {
            fallback()
        }
    }
}

@Composable
internal fun FileThumbnail(
    fileInfo: FileInfo,
    modifier: Modifier = Modifier,
    thumbnail: ImageBitmap? = null,
    appBadgeIcon: ImageBitmap? = null,
) {
    val fallbackIcon: @Composable () -> Unit = {
        Icon(
            imageVector = getFileIcon(fileInfo),
            contentDescription = null,
            tint = if (fileInfo.isDirectory) OinkTheme.colors.accent
            else OinkTheme.colors.text2,
            modifier = modifier
        )
    }

    when {
        fileInfo.isDirectory -> {
            if (appBadgeIcon != null) {
                // 应用包/包名目录：文件夹图标右下角叠加应用图标角标
                Box(modifier = modifier) {
                    Icon(
                        imageVector = getFileIcon(fileInfo),
                        contentDescription = null,
                        tint = OinkTheme.colors.accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Image(
                        bitmap = appBadgeIcon,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(13.dp)
                            .align(Alignment.BottomEnd)
                            .clip(RoundedCornerShape(3.dp)),
                    )
                }
            } else {
                fallbackIcon()
            }
        }
        isApkFile(fileInfo) -> {
            if (thumbnail != null) {
                Image(
                    bitmap = thumbnail,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = modifier.clip(RoundedCornerShape(4.dp))
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Android,
                    contentDescription = null,
                    tint = OinkTheme.colors.text2,
                    modifier = modifier,
                )
            }
        }
        isImageFile(fileInfo.mimeType, fileInfo.name) -> {
            if (needsPlatformImageDecoder(fileInfo.name)) {
                CachedBitmapThumbnail(
                    path = fileInfo.path,
                    modifier = modifier,
                    loader = { extractImageThumbnail(fileInfo.path, THUMBNAIL_MAX_SIZE) },
                    fallback = fallbackIcon,
                )
            } else {
                SubcomposeAsyncImage(
                    model = fileInfo.path,
                    contentDescription = null,
                    modifier = modifier.clip(RoundedCornerShape(4.dp)),
                    loading = { fallbackIcon() },
                    error = { fallbackIcon() }
                )
            }
        }
        isVideoFile(fileInfo.mimeType, fileInfo.name) -> {
            CachedBitmapThumbnail(
                path = fileInfo.path,
                modifier = modifier,
                loader = { extractVideoThumbnail(fileInfo.path) },
                fallback = fallbackIcon,
            )
        }
        else -> {
            fallbackIcon()
        }
    }
}
