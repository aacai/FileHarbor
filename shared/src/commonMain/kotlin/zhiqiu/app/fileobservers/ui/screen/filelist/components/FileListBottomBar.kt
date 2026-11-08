package zhiqiu.app.fileobservers.ui.screen.filelist.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Transform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.BottomAppBar
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.copy
import fileobserverskm.shared.generated.resources.delete
import fileobserverskm.shared.generated.resources.move
import fileobserverskm.shared.generated.resources.rename
import fileobserverskm.shared.generated.resources.selected_count
import fileobserverskm.shared.generated.resources.sync_directory
import org.jetbrains.compose.resources.stringResource

private data class ActionItem(
    val key: String,
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val filled: Boolean = false
)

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
) {
    BottomAppBar(
        containerColor = if (selectedCount > 0)
            MaterialTheme.colorScheme.surfaceContainer
        else
            Color.Transparent,
        tonalElevation = if (selectedCount > 0) 2.dp else 0.dp
    ) {
        if (selectedCount > 0) {
            // 选中状态：显示选择信息和操作按钮
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(Res.string.selected_count, selectedCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // 操作按钮组（LazyRow 横向懒加载，窄屏可滚动）
            val actions = listOf(
                ActionItem("copy", Icons.Default.ContentCopy, copyLabel, onCopy),
                ActionItem("move", Icons.Default.DriveFileMove, moveLabel, onMove),
                ActionItem("rename", Icons.Default.Edit, stringResource(Res.string.rename), onRename),
                ActionItem("batch", Icons.Default.Transform, "批量处理", onBatchProcess),
                ActionItem("delete", Icons.Default.Delete, stringResource(Res.string.delete), onDelete, filled = true),
            )
            LazyRow(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(end = 12.dp)
            ) {
                items(actions, key = { it.key }) { action ->
                    ActionButton(action)
                }
            }
        } else {
            // 未选中状态：居中显示同步按钮
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 使用 OutlinedButton 让同步按钮更明显
                OutlinedButton(onClick = onSync) {
                    Icon(Icons.Default.Sync, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(Res.string.sync_directory))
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
        // 删除按钮使用 FilledTonalButton 突出显示
        FilledTonalButton(onClick = item.onClick, content = content)
    } else {
        // 其余按钮使用 OutlinedButton 提供更现代的视觉
        OutlinedButton(onClick = item.onClick, content = content)
    }
}
