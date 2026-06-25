package zhiqiu.app.fileobservers.ui.screen.filelist.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import zhiqiu.app.fileobservers.core.util.formatFileSize
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.extractApkIcon
import zhiqiu.app.fileobservers.extractVideoThumbnail

internal val ARCHIVE_EXTENSIONS = setOf(
    "zip", "7z", "rar", "tar", "gz", "bz2", "xz", "lzma", "lz4", "zst",
    "tgz", "tbz2", "txz", "jar", "dmg", "iso", "cab", "arj", "deb", "rpm",
    "cpio", "wim", "pkg", "war", "ear"
)

internal val SPLIT_ARCHIVE_EXTENSIONS = setOf(
    "001", "002", "003", "004", "005", "006", "007", "008", "009"
)

internal fun isArchiveFile(name: String): Boolean {
    val lower = name.lowercase()
    val lastDot = lower.lastIndexOf('.')
    if (lastDot > 0) {
        val lastExt = lower.substring(lastDot + 1)
        if (lastExt in SPLIT_ARCHIVE_EXTENSIONS) {
            val prevDot = lower.lastIndexOf('.', lastDot - 1)
            if (prevDot > 0) {
                val mainExt = lower.substring(prevDot + 1, lastDot)
                if (mainExt in ARCHIVE_EXTENSIONS) return true
            }
        }
    }
    val ext = lower.substringAfterLast('.', "")
    return ext in ARCHIVE_EXTENSIONS
}

internal fun getFileIcon(fileInfo: FileInfo): ImageVector {
    if (fileInfo.isDirectory) return Icons.Default.Folder
    return when {
        fileInfo.mimeType.startsWith("image/") -> Icons.Default.Image
        fileInfo.mimeType.startsWith("video/") -> Icons.Default.Movie
        fileInfo.mimeType.startsWith("audio/") -> Icons.Default.MusicNote
        fileInfo.mimeType.startsWith("text/") -> Icons.Default.Description
        isArchiveFile(fileInfo.name) -> Icons.Default.FolderZip
        fileInfo.mimeType == "application/vnd.android.package-archive" -> Icons.Default.Description
        else -> Icons.Default.Description
    }
}

@Composable
internal fun FileItem(
    fileInfo: FileInfo,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSwipeSelect: (() -> Unit)?
) {
    val dateFormatter = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()) }
    var swipeOffset by remember { mutableStateOf(0f) }
    val backgroundColor by animateColorAsState(
        targetValue = when {
            isSelected && swipeOffset != 0f -> MaterialTheme.colorScheme.secondaryContainer
            isSelected -> MaterialTheme.colorScheme.primaryContainer
            swipeOffset != 0f -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            else -> Color.Transparent
        },
        label = "fileItemSwipeColor"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                if (onSwipeSelect != null) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        var totalDragX = 0f
                        var totalDragY = 0f
                        var isHorizontal = false
                        swipeOffset = 0f

                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) break

                            val dx = change.positionChange().x
                            val dy = change.positionChange().y
                            totalDragX += abs(dx)
                            totalDragY += abs(dy)

                            if (!isHorizontal && totalDragX > 20 && totalDragX > totalDragY * 1.5f) {
                                isHorizontal = true
                            }

                            if (isHorizontal) {
                                change.consume()
                                swipeOffset += dx
                            }
                        } while (true)

                        if (isHorizontal && abs(swipeOffset) > 80) {
                            onSwipeSelect()
                        }
                        swipeOffset = 0f
                    }
                }
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        color = backgroundColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FileThumbnail(
                fileInfo = fileInfo,
                modifier = Modifier.size(18.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = fileInfo.name,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (fileInfo.name != "..") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = dateFormatter.format(Date(fileInfo.lastModified)),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!fileInfo.isDirectory) {
                            Text(
                                text = fileInfo.size.formatFileSize(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun FileThumbnail(
    fileInfo: FileInfo,
    modifier: Modifier = Modifier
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
            var videoThumbnail by remember(fileInfo.path) { mutableStateOf<ImageBitmap?>(null) }
            LaunchedEffect(fileInfo.path) {
                withContext(Dispatchers.IO) {
                    videoThumbnail = extractVideoThumbnail(fileInfo.path)
                }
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