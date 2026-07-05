package zhiqiu.app.fileobservers.ui.screen.filelist.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import coil3.compose.SubcomposeAsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs
import zhiqiu.app.fileobservers.core.util.formatDateTime
import zhiqiu.app.fileobservers.core.util.formatFileSize
import zhiqiu.app.fileobservers.core.util.FileTypeUtils
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.extractApkIcon
import zhiqiu.app.fileobservers.extractVideoThumbnail
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.fileArchiveDropTarget
import zhiqiu.app.fileobservers.ui.screen.filelist.dnd.fileItemDragSource

private const val SWIPE_DIRECTION_THRESHOLD_DP = 20f
private const val SWIPE_TRIGGER_THRESHOLD_DP = 80f
private const val SWIPE_DIRECTION_RATIO = 1.5f
private val SelectedRowBackground = Color(0xFF1976D2)
private val SelectedRowText = Color.White
private val SelectedRowMeta = Color(0xFFBBDEFB)

internal fun getFileIcon(fileInfo: FileInfo): ImageVector {
    if (fileInfo.isDirectory) return Icons.Default.Folder
    return when {
        fileInfo.mimeType.startsWith("image/") -> Icons.Default.Image
        fileInfo.mimeType.startsWith("video/") -> Icons.Default.Movie
        fileInfo.mimeType.startsWith("audio/") -> Icons.Default.MusicNote
        fileInfo.mimeType.startsWith("text/") -> Icons.Default.Description
        FileTypeUtils.isArchiveFile(fileInfo.name) -> Icons.Default.FolderZip
        fileInfo.mimeType == "application/vnd.android.package-archive" -> Icons.Default.FolderZip
        else -> Icons.Default.Description
    }
}

@Composable
internal fun FileItem(
    fileInfo: FileInfo,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSwipeSelect: (() -> Unit)?,
    dragEnabled: Boolean = false,
    dragPaths: List<String> = emptyList(),
    sourcePanelIndex: Int = 0,
    onExternalMoveCompleted: (List<String>) -> Unit = {},
    archiveDropEnabled: Boolean = false,
    onDropOntoArchive: (paths: List<String>, sourcePanelIndex: Int?) -> Unit = { _, _ -> },
    loadThumbnails: Boolean = true,
) {
    val isAndroid = remember { getPlatform().name.startsWith("Android") }
    val itemDragEnabled = dragEnabled

    var swipeOffset by remember { mutableStateOf(0f) }
    var isArchiveDragOver by remember { mutableStateOf(false) }
    val currentOnSwipeSelect by rememberUpdatedState(onSwipeSelect)
    val rowBackground = when {
        isArchiveDragOver -> MaterialTheme.colorScheme.tertiaryContainer
        isSelected -> SelectedRowBackground
        swipeOffset != 0f -> SelectedRowBackground.copy(alpha = 0.35f)
        else -> Color.Transparent
    }
    val contentColor = if (isSelected) SelectedRowText else MaterialTheme.colorScheme.onSurface
    val metaColor = if (isSelected) SelectedRowMeta else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (archiveDropEnabled) {
                        Modifier.fileArchiveDropTarget(
                            enabled = true,
                            archivePath = fileInfo.path,
                            panelIndex = sourcePanelIndex,
                            onDrop = onDropOntoArchive,
                            onDragHighlightChange = { isArchiveDragOver = it },
                        )
                    } else {
                        Modifier
                    }
                )
                .pointerInput(onSwipeSelect, isAndroid) {
                    val swipeCallback = currentOnSwipeSelect ?: return@pointerInput
                    val directionThreshold = SWIPE_DIRECTION_THRESHOLD_DP.dp.toPx()
                    val triggerThreshold = SWIPE_TRIGGER_THRESHOLD_DP.dp.toPx()
                    val eventPass = if (isAndroid) PointerEventPass.Main else PointerEventPass.Initial

                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = eventPass)
                        var totalDragX = 0f
                        var totalDragY = 0f
                        var isHorizontal = false
                        var isVertical = false
                        swipeOffset = 0f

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
                                    !isAndroid && totalDragY > directionThreshold && totalDragY > totalDragX * SWIPE_DIRECTION_RATIO -> {
                                        isVertical = true
                                    }
                                }
                            }

                            when {
                                isHorizontal -> {
                                    change.consume()
                                    swipeOffset += dx
                                }
                                isVertical -> {
                                    swipeOffset = 0f
                                    break
                                }
                            }
                        } while (true)

                        if (isHorizontal && abs(swipeOffset) > triggerThreshold) {
                            swipeCallback()
                        }
                        swipeOffset = 0f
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
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FileThumbnail(
                fileInfo = fileInfo,
                modifier = Modifier.size(18.dp),
                loadThumbnails = loadThumbnails
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = fileInfo.name,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (fileInfo.name != "..") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = fileInfo.lastModified.formatDateTime(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = metaColor
                        )
                        if (!fileInfo.isDirectory) {
                            Text(
                                text = fileInfo.size.formatFileSize(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = metaColor
                            )
                        }
                    }
                }
            }
        }
    }
}

private val videoThumbnailCache = mutableMapOf<String, ImageBitmap>()

@Composable
internal fun FileThumbnail(
    fileInfo: FileInfo,
    modifier: Modifier = Modifier,
    loadThumbnails: Boolean = true,
) {
    val fallbackIcon: @Composable () -> Unit = {
        Icon(
            imageVector = if (fileInfo.name == "..") Icons.Default.KeyboardArrowUp else getFileIcon(fileInfo),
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
        fileInfo.mimeType.startsWith("image/") -> {
            SubcomposeAsyncImage(
                model = fileInfo.path,
                contentDescription = null,
                modifier = modifier.clip(RoundedCornerShape(4.dp)),
                loading = { fallbackIcon() },
                error = { fallbackIcon() }
            )
        }
        fileInfo.mimeType.startsWith("video/") -> {
            var videoThumbnail by remember(fileInfo.path, loadThumbnails) {
                mutableStateOf(if (loadThumbnails) videoThumbnailCache[fileInfo.path] else null)
            }
            LaunchedEffect(fileInfo.path, loadThumbnails) {
                if (!loadThumbnails) return@LaunchedEffect
                videoThumbnailCache[fileInfo.path]?.let {
                    videoThumbnail = it
                    return@LaunchedEffect
                }
                delay(150)
                val bitmap = withContext(Dispatchers.IO) {
                    extractVideoThumbnail(fileInfo.path)
                }
                if (bitmap != null) {
                    videoThumbnailCache[fileInfo.path] = bitmap
                }
                videoThumbnail = bitmap
            }
            val thumbnail = videoThumbnail
            if (thumbnail != null) {
                Image(
                    bitmap = thumbnail,
                    contentDescription = null,
                    modifier = modifier.clip(RoundedCornerShape(4.dp))
                )
            } else {
                fallbackIcon()
            }
        }
        fileInfo.mimeType == "application/vnd.android.package-archive" -> {
            var apkIcon by remember(fileInfo.path) { mutableStateOf<ImageBitmap?>(null) }
            LaunchedEffect(fileInfo.path) {
                withContext(Dispatchers.IO) {
                    apkIcon = extractApkIcon(fileInfo.path)
                }
            }
            val icon = apkIcon
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = null,
                    modifier = modifier.clip(RoundedCornerShape(4.dp))
                )
            } else {
                fallbackIcon()
            }
        }
        else -> {
            fallbackIcon()
        }
    }
}
