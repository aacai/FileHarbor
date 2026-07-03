package zhiqiu.app.fileobservers.ui.screen.filelist.dnd

import android.content.ClipData
import android.net.Uri
import android.os.Build
import android.view.View
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import zhiqiu.app.fileobservers.getApplicationContext
import java.io.File

@Composable
actual fun Modifier.fileItemDragSource(
    enabled: Boolean,
    dragPaths: List<String>,
    sourcePanelIndex: Int,
    onExternalMoveCompleted: (List<String>) -> Unit,
): Modifier {
    if (!enabled || dragPaths.isEmpty()) return this

    val uris = remember(dragPaths) {
        dragPaths.mapNotNull(::pathToDragUri)
    }
    if (uris.isEmpty()) return this

    return dragAndDropSource(
        transferData = {
            FileDragSession.start(sourcePanelIndex, dragPaths)
            DragAndDropTransferData(
                clipData = ClipData.newUri(null, uris.first().lastPathSegment, uris.first()).apply {
                    uris.drop(1).forEach { uri ->
                        addItem(ClipData.Item(uri))
                    }
                },
                flags = View.DRAG_FLAG_GLOBAL,
            )
        },
    )
}

@Composable
actual fun Modifier.filePanelDropTarget(
    enabled: Boolean,
    panelIndex: Int,
    onDrop: (paths: List<String>, isCopy: Boolean, sourcePanelIndex: Int?) -> Unit,
    onDragHighlightChange: (Boolean) -> Unit,
): Modifier {
    if (!enabled) return this

    val target = remember(panelIndex, onDrop, onDragHighlightChange) {
        object : DragAndDropTarget {
            override fun onStarted(event: DragAndDropEvent) {
                onDragHighlightChange(true)
            }

            override fun onEnded(event: DragAndDropEvent) {
                onDragHighlightChange(false)
                FileDragSession.clear()
            }

            override fun onExited(event: DragAndDropEvent) {
                onDragHighlightChange(false)
            }

            override fun onEntered(event: DragAndDropEvent) {
                onDragHighlightChange(true)
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                onDragHighlightChange(false)
                if (FileDragSession.dropHandled) return false

                val paths = FileDragSession.paths.takeIf { it.isNotEmpty() }
                    ?: event.toAndroidDragEvent().clipData?.let(::pathsFromClipData)
                    .orEmpty()
                if (paths.isEmpty()) return false

                val sourcePanel = FileDragSession.sourcePanelIndex?.takeIf { it != panelIndex }
                onDrop(paths, true, sourcePanel)
                FileDragSession.clear()
                return true
            }
        }
    }

    return dragAndDropTarget(
        shouldStartDragAndDrop = { event ->
            FileDragSession.paths.isNotEmpty() ||
                event.toAndroidDragEvent().clipData != null
        },
        target = target,
    )
}

@Composable
actual fun Modifier.fileArchiveDropTarget(
    enabled: Boolean,
    archivePath: String,
    panelIndex: Int,
    onDrop: (paths: List<String>, sourcePanelIndex: Int?) -> Unit,
    onDragHighlightChange: (Boolean) -> Unit,
): Modifier {
    if (!enabled) return this

    val target = remember(archivePath, panelIndex, onDrop, onDragHighlightChange) {
        object : DragAndDropTarget {
            override fun onStarted(event: DragAndDropEvent) {
                onDragHighlightChange(true)
            }

            override fun onEnded(event: DragAndDropEvent) {
                onDragHighlightChange(false)
                if (!FileDragSession.dropHandled) {
                    FileDragSession.clear()
                }
            }

            override fun onExited(event: DragAndDropEvent) {
                onDragHighlightChange(false)
            }

            override fun onEntered(event: DragAndDropEvent) {
                onDragHighlightChange(true)
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                onDragHighlightChange(false)
                val paths = FileDragSession.paths.takeIf { it.isNotEmpty() }
                    ?: event.toAndroidDragEvent().clipData?.let(::pathsFromClipData)
                    .orEmpty()
                if (paths.isEmpty()) return false

                FileDragSession.markDropHandled()
                val sourcePanel = FileDragSession.sourcePanelIndex?.takeIf { it != panelIndex }
                onDrop(paths, sourcePanel)
                FileDragSession.clear()
                return true
            }
        }
    }

    return dragAndDropTarget(
        shouldStartDragAndDrop = { event ->
            FileDragSession.paths.isNotEmpty() ||
                event.toAndroidDragEvent().clipData != null
        },
        target = target,
    )
}

private fun pathToDragUri(path: String): Uri? {
    val file = File(path).takeIf { it.exists() } ?: return null
    val context = getApplicationContext() ?: return file.toUri()
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrElse { file.toUri() }
    } else {
        file.toUri()
    }
}

private fun pathsFromClipData(clipData: ClipData): List<String> {
    return buildList {
        for (i in 0 until clipData.itemCount) {
            val item = clipData.getItemAt(i)
            val uri = item.uri
            if (uri != null) {
                uriToPath(uri)?.let(::add)
                continue
            }
            item.text?.toString()
                ?.lineSequence()
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.forEach { add(it) }
        }
    }.distinct()
}

private fun uriToPath(uri: Uri): String? {
    if (uri.scheme == "file") return uri.path
    val context = getApplicationContext() ?: return null
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { }
        when (uri.scheme) {
            "content" -> {
                val projection = arrayOf(android.provider.MediaStore.MediaColumns.DATA)
                context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val columnIndex = cursor.getColumnIndexOrThrow(android.provider.MediaStore.MediaColumns.DATA)
                        cursor.getString(columnIndex)
                    } else {
                        null
                    }
                }
            }
            else -> null
        }
    }.getOrNull()
}
