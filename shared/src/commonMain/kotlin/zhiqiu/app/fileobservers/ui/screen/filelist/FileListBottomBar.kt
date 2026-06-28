package zhiqiu.app.fileobservers.ui.screen.filelist

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun FileListBottomBar(
    selectedCount: Int = 0,
    onSync: () -> Unit = {},
    onCopy: () -> Unit = {},
    onMove: () -> Unit = {},
    onRename: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    BottomAppBar(
        containerColor = if (selectedCount > 0)
            MaterialTheme.colorScheme.surfaceContainer
        else
            androidx.compose.ui.graphics.Color.Transparent,
        tonalElevation = if (selectedCount > 0) 2.dp else 0.dp
    ) {
        if (selectedCount > 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "已选择 $selectedCount 项",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            FilledTonalButton(onClick = onCopy) {
                Icon(Icons.Default.ContentCopy, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("复制")
            }
            Spacer(modifier = Modifier.width(8.dp))

            FilledTonalButton(onClick = onMove) {
                Icon(Icons.Default.DriveFileMove, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("移动")
            }
            Spacer(modifier = Modifier.width(8.dp))

            FilledTonalButton(onClick = onRename) {
                Icon(Icons.Default.Edit, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("重命名")
            }
            Spacer(modifier = Modifier.width(8.dp))

            FilledTonalButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("删除")
            }
            Spacer(modifier = Modifier.width(8.dp))
        } else {
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onSync) {
                Icon(
                    Icons.Default.Sync,
                    contentDescription = "同步目录",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}
