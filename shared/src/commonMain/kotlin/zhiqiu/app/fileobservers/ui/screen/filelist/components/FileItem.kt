package zhiqiu.app.fileobservers.ui.screen.filelist.components

import androidx.collection.MutableScatterMap
import androidx.compose.animation.core.Spring
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.FileDragSession
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import zhiqiu.app.fileobservers.ui.theme.SelectionBackgroundLight
import zhiqiu.app.fileobservers.ui.theme.SelectionBackgroundDark
import coil3.compose.SubcomposeAsyncImage
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.back_to_parent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.core.util.formatDateTime
import zhiqiu.app.fileobservers.core.util.formatFileSize
import zhiqiu.app.fileobservers.core.util.FileTypeUtils
import zhiqiu.app.fileobservers.core.util.isImageFile
import zhiqiu.app.fileobservers.core.util.isVideoFile
import zhiqiu.app.fileobservers.core.util.needsPlatformImageDecoder
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.extractImageThumbnail
import zhiqiu.app.fileobservers.extractVideoThumbnail
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.ui.util.WindowSizeClass
import zhiqiu.app.fileobservers.ui.util.rememberWindowSizeClass
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.fileArchiveDropTarget
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.fileFolderDropTarget
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.fileItemDragSource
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
    onClick: () -> Unit,
    isLastOpened: Boolean = false,
    onLongClick: () -> Unit,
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
) {
    val isAndroid = remember { getPlatform().name.startsWith("Android") }
    val itemDragEnabled = dragEnabled
    val isDarkTheme = isSystemInDarkTheme()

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
    val selectionBackground = if (isDarkTheme) SelectionBackgroundDark else SelectionBackgroundLight
    val targetBackground = when {
        isArchiveDragOver -> MaterialTheme.colorScheme.tertiaryContainer
        isFolderDragOver -> MaterialTheme.colorScheme.tertiaryContainer
        isPendingCompare -> MaterialTheme.colorScheme.tertiaryContainer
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
    val contentColor = MaterialTheme.colorScheme.onSurface
    // 副信息（时间/大小）用更淡的 outline，与文件名拉开层次，减轻紧凑感
    val metaColor = MaterialTheme.colorScheme.outline

    FileItemContent(
        fileInfo = fileInfo,
        thumbnail = thumbnail,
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
        onExternalMoveCompleted = onExternalMoveCompleted,
        onDropOntoArchive = onDropOntoArchive,
        folderDropEnabled = folderDropEnabled,
        onDropIntoFolder = onDropIntoFolder,
        isPendingCompare = isPendingCompare,
        isLastOpened = isLastOpened,
    )
}

@Composable
private fun FileItemContent(
    fileInfo: FileInfo,
    thumbnail: ImageBitmap?,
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
    onExternalMoveCompleted: (List<String>) -> Unit,
    onDropOntoArchive: (paths: List<String>, sourcePanelIndex: Int?) -> Unit,
    folderDropEnabled: Boolean = false,
    onDropIntoFolder: (paths: List<String>, isCopy: Boolean, sourcePanelIndex: Int?) -> Unit,
    isPendingCompare: Boolean = false,
    isLastOpened: Boolean = false,
) {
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
            if (rememberWindowSizeClass() == WindowSizeClass.EXPANDED) {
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
                    .pointerInput(currentOnSwipeSelect, isAndroid) {
                    // Android：横向滑动手势会触发 HWUI prepareTree 栈溢出，整段禁用
                    if (isAndroid) return@pointerInput
                    val swipeCallback = currentOnSwipeSelect ?: return@pointerInput
                    val directionThreshold = SWIPE_DIRECTION_THRESHOLD_DP.dp.toPx()
                    val triggerThreshold = SWIPE_TRIGGER_THRESHOLD_DP.dp.toPx()
                    val eventPass = PointerEventPass.Initial

                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = eventPass)
                        var totalDragX = 0f
                        var totalDragY = 0f
                        var isHorizontal = false
                        var isVertical = false
                        var currentOffset = 0f
                        onSwipeOffsetChange(0f)

                        do {
                            val event = awaitPointerEvent(eventPass)
                            val change = event.changes.firstOrNull() ?: break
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
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (fileInfo.name == "..") {
                ParentDirectoryRow(contentColor = contentColor)
            } else {
                FileThumbnail(
                    fileInfo = fileInfo,
                    thumbnail = thumbnail,
                    modifier = Modifier.size(24.dp),
                )

                Spacer(modifier = Modifier.width(12.dp))

                if (isPendingCompare) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = fileInfo.name,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp),
                        color = if (isLastOpened) MaterialTheme.colorScheme.primary else contentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(fileInfo.lastModified.formatDateTime())
                            if (!fileInfo.isDirectory) {
                                append("  ")
                                append(fileInfo.size.formatFileSize())
                            }
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = metaColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun RowScope.ParentDirectoryRow(
    contentColor: Color,
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
        )
    }
    Spacer(modifier = Modifier.width(14.dp))
    Text(
        text = stringResource(Res.string.back_to_parent),
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
        color = contentColor.copy(alpha = 0.78f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
    )
}

// 图片/视频缩略图内存缓存（APK 走 ApkIconRepository）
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
) {
    val fallbackIcon: @Composable () -> Unit = {
        Icon(
            imageVector = if (fileInfo.name == "..") Icons.AutoMirrored.Filled.ArrowBack else getFileIcon(fileInfo),
            contentDescription = null,
            tint = if (fileInfo.isDirectory) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
    }

    when {
        fileInfo.name == ".." || fileInfo.isDirectory -> {
            fallbackIcon()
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
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
