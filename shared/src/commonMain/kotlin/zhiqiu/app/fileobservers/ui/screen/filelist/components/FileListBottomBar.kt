package zhiqiu.app.fileobservers.ui.screen.filelist.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.copy
import fileobserverskm.shared.generated.resources.delete
import fileobserverskm.shared.generated.resources.move
import fileobserverskm.shared.generated.resources.rename
import fileobserverskm.shared.generated.resources.selected_count
import fileobserverskm.shared.generated.resources.sync_directory
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.ui.component.liquidglass.GlassSurface

private data class ActionItem(
    val key: String,
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val filled: Boolean = false
)

/**
 * 选中时浮起操作坞；无选中时不占位（同步入口收进坞旁小按钮，仅在有选中时一并出现）。
 */
@Composable
fun FileListBottomBar(
    selectedCount: Int = 0,
    onSync: () -> Unit = {},
    onCopy: () -> Unit = {},
    onMove: () -> Unit = {},
    onRename: () -> Unit = {},
    onDelete: () -> Unit = {},
    onBatchProcess: () -> Unit = {},
    /** 本地↔FTP 时可由调用方换成「上传/下载」等语义文案 */
    copyLabel: String = stringResource(Res.string.copy),
    moveLabel: String = stringResource(Res.string.move),
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = selectedCount > 0,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(0.92f),
                shape = RoundedCornerShape(18.dp),
                surface = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.selected_count, selectedCount),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    TextButton(onClick = onSync) {
                        Icon(Icons.Default.Sync, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(Res.string.sync_directory))
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    val actions = listOf(
                        ActionItem("copy", Icons.Default.ContentCopy, copyLabel, onCopy),
                        ActionItem("move", Icons.Default.DriveFileMove, moveLabel, onMove),
                        ActionItem("rename", Icons.Default.Edit, stringResource(Res.string.rename), onRename),
                        ActionItem("batch", Icons.Default.Transform, "批量处理", onBatchProcess),
                        ActionItem("delete", Icons.Default.Delete, stringResource(Res.string.delete), onDelete, filled = true),
                    )
                    LazyRow(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(actions, key = { it.key }) { action ->
                            ActionButton(action)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionButton(item: ActionItem) {
    val content: @Composable RowScope.() -> Unit = {
        Icon(item.icon, contentDescription = null)
        Spacer(modifier = Modifier.width(4.dp))
        Text(item.label)
    }
    if (item.filled) {
        FilledTonalButton(onClick = item.onClick, content = content)
    } else {
        OutlinedButton(onClick = item.onClick, content = content)
    }
}
