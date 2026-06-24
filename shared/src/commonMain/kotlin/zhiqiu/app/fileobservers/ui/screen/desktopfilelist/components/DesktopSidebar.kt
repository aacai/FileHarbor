package zhiqiu.app.fileobservers.ui.screen.desktopfilelist.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import zhiqiu.app.fileobservers.ui.screen.filelist.FileManagerViewModel

data class DirNode(
    val name: String,
    val path: String,
    val children: List<DirNode> = emptyList(),
    val isExpanded: Boolean = false
)

data class QuickAccessItem(
    val name: String,
    val path: String
)

@Composable
fun DesktopSidebar(
    viewModel: FileManagerViewModel,
    activePanel: Int,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()

    val rootNodes = remember { mutableStateListOf<DirNode>() }
    val quickAccess = remember { mutableStateListOf<QuickAccessItem>() }
    var loaded by remember { mutableStateOf(false) }

    if (!loaded) {
        loaded = true
        scope.launch {
            withContext(Dispatchers.IO) {
                val home = System.getProperty("user.home") ?: "/"
                quickAccess.addAll(
                    listOf(
                        QuickAccessItem("Home", home),
                        QuickAccessItem("Downloads", "$home/Downloads"),
                        QuickAccessItem("Desktop", "$home/Desktop"),
                        QuickAccessItem("Documents", "$home/Documents")
                    )
                )
                rootNodes.add(buildRootNode())
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(220.dp)
            .padding(vertical = 4.dp)
    ) {
        SectionHeader("Quick Access")
        quickAccess.forEach { item ->
            QuickAccessRow(
                name = item.name,
                path = item.path,
                isActive = viewModel.panels.value[activePanel].path == item.path,
                onClick = { onNavigate(item.path) }
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        SectionHeader("Directory Tree")
        LazyColumn {
            items(rootNodes.toList()) { node ->
                DirNodeRow(
                    node = node,
                    depth = 0,
                    isActive = viewModel.panels.value[activePanel].path == node.path,
                    onToggle = { path ->
                        val index = rootNodes.indexOfFirst { it.path == path }
                        if (index >= 0) {
                            rootNodes[index] = rootNodes[index].copy(isExpanded = !rootNodes[index].isExpanded)
                            if (rootNodes[index].isExpanded && rootNodes[index].children.isEmpty()) {
                                scope.launch {
                                    val children = withContext(Dispatchers.IO) {
                                        loadChildren(path)
                                    }
                                    rootNodes[index] = rootNodes[index].copy(children = children)
                                }
                            }
                        }
                    },
                    onNavigate = { onNavigate(it) }
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
    )
}

@Composable
private fun QuickAccessRow(
    name: String,
    path: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Star,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DirNodeRow(
    node: DirNode,
    depth: Int,
    isActive: Boolean,
    onToggle: (String) -> Unit,
    onNavigate: (String) -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onNavigate(node.path) }
                .padding(start = (8 + depth * 16).dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (node.isExpanded) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                contentDescription = null,
                modifier = Modifier
                    .size(16.dp)
                    .clickable { onToggle(node.path) },
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = if (node.isExpanded) Icons.Default.FolderOpen else Icons.Default.Folder,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = node.name,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }

        AnimatedVisibility(
            visible = node.isExpanded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Column {
                node.children.forEach { child ->
                    DirNodeRow(
                        node = child,
                        depth = depth + 1,
                        isActive = false,
                        onToggle = onToggle,
                        onNavigate = onNavigate
                    )
                }
            }
        }
    }
}

private fun buildRootNode(): DirNode {
    val root = File("/")
    val children = root.listFiles()
        ?.filter { it.isDirectory && !it.name.startsWith(".") }
        ?.sortedBy { it.name.lowercase() }
        ?.map { DirNode(name = it.name, path = it.absolutePath) }
        ?: emptyList()
    return DirNode(
        name = "/",
        path = "/",
        children = children.take(20),
        isExpanded = false
    )
}

private fun loadChildren(path: String): List<DirNode> {
    return try {
        File(path).listFiles()
            ?.filter { it.isDirectory && !it.name.startsWith(".") }
            ?.sortedBy { it.name.lowercase() }
            ?.map { DirNode(name = it.name, path = it.absolutePath) }
            ?: emptyList()
    } catch (_: Exception) {
        emptyList()
    }
}