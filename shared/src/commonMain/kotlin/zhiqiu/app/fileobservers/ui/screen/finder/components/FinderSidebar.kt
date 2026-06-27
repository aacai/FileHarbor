package zhiqiu.app.fileobservers.ui.screen.finder.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.DesktopMac
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.io.File
import zhiqiu.app.fileobservers.getHomeDir

/**
 * 访达风格侧边栏
 */
@Composable
internal fun FinderSidebar(
    currentPath: String,
    recentPaths: List<String>,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val favorites = rememberFavorites()
    val locations = rememberLocations()

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(vertical = 8.dp)) {
            item { SectionHeader("收藏夹") }
            items(favorites) { item ->
                SidebarItem(
                    icon = item.icon,
                    label = item.label,
                    selected = currentPath == item.path,
                    onClick = { onNavigate(item.path) }
                )
            }
            item { SectionHeader("位置") }
            items(locations) { item ->
                SidebarItem(
                    icon = item.icon,
                    label = item.label,
                    selected = currentPath == item.path,
                    onClick = { onNavigate(item.path) }
                )
            }
            if (recentPaths.isNotEmpty()) {
                item { SectionHeader("最近使用") }
                items(recentPaths) { path ->
                    SidebarItem(
                        icon = Icons.Default.History,
                        label = File(path).name.ifEmpty { path },
                        selected = currentPath == path,
                        onClick = { onNavigate(path) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
    )
}

@Composable
private fun SidebarItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
    } else {
        Color.Transparent
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 1.dp)
            .pointerHoverIcon(PointerIcon.Hand)
            .clip(RoundedCornerShape(6.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private data class SidebarEntry(val path: String, val label: String, val icon: ImageVector)

@Composable
private fun rememberFavorites(): List<SidebarEntry> {
    val home = getHomeDir()
    return listOf(
        SidebarEntry("$home/Desktop", "桌面", Icons.Default.DesktopMac),
        SidebarEntry("$home/Downloads", "下载", Icons.Default.Download),
        SidebarEntry("$home/Documents", "文稿", Icons.Default.Description),
        SidebarEntry("$home", "主目录", Icons.Default.Home),
        SidebarEntry("/", "根目录", Icons.Default.FolderSpecial)
    ).filter { File(it.path).exists() }
}

@Composable
private fun rememberLocations(): List<SidebarEntry> {
    return File.listRoots().mapIndexed { index, root ->
        val path = root.absolutePath
        val label = if (File.listRoots().size == 1) "本机磁盘" else "磁盘 ${index + 1}"
        SidebarEntry(path, label, Icons.Default.Storage)
    }
}
