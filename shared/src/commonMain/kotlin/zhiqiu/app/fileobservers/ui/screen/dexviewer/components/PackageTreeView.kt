package zhiqiu.app.fileobservers.ui.screen.dexviewer.components

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.dex_delete
import fileobserverskm.shared.generated.resources.dex_select_mode
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.core.util.DexClassInfo
import zhiqiu.app.fileobservers.core.util.DexPackageNode

@Stable
private sealed interface TreeNode {
    val depth: Int

    data class Package(
        val node: DexPackageNode,
        override val depth: Int,
        val childCount: Int,
        val path: String,
        val displayName: String
    ) : TreeNode

    data class Class(
        val info: DexClassInfo,
        override val depth: Int
    ) : TreeNode
}

private fun DexPackageNode.isSingleChildBridge(): Boolean =
    children.size == 1 && classes.isEmpty()

private fun DexPackageNode.skipBridge(displayName: String = this.name): Pair<DexPackageNode, String> {
    var current = this
    var name = displayName
    while (current.isSingleChildBridge()) {
        val child = current.children.first()
        name = "$name.${child.name}"
        current = child
    }
    return current to name
}

@Composable
fun PackageTreeView(
    node: DexPackageNode,
    isSelectionMode: Boolean = false,
    selectedClassNames: Set<String> = emptySet(),
    onClassSelected: (DexClassInfo) -> Unit,
    onClassLongClicked: (DexClassInfo) -> Unit = {},
    onClassSelectionToggled: (DexClassInfo) -> Unit = {}
) {
    val expandedPaths = remember { mutableStateOf(setOf<String>()) }

    val flatItems = remember(node, expandedPaths.value) {
        buildFlatList(node, expandedPaths.value)
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(flatItems, key = { item ->
            when (item) {
                is TreeNode.Package -> "pkg_${item.path}"
                is TreeNode.Class -> "cls_${item.info.fullName}"
            }
        }) { item ->
            when (item) {
                is TreeNode.Package -> PackageRow(
                    node = item.node,
                    depth = item.depth,
                    childCount = item.childCount,
                    expanded = item.path in expandedPaths.value,
                    displayName = item.displayName,
                    onToggle = {
                        val current = expandedPaths.value
                        expandedPaths.value = if (item.path in current) {
                            current - item.path
                        } else {
                            current + item.path
                        }
                    }
                )
                is TreeNode.Class -> ClassRow(
                    cls = item.info,
                    depth = item.depth,
                    isSelectionMode = isSelectionMode,
                    isSelected = item.info.fullName in selectedClassNames,
                    onClick = {
                        if (isSelectionMode) {
                            onClassSelectionToggled(item.info)
                        } else {
                            onClassSelected(item.info)
                        }
                    },
                    onLongClick = { onClassLongClicked(item.info) },
                    onSelectionToggled = { onClassSelectionToggled(item.info) }
                )
            }
        }
    }
}

private fun buildFlatList(root: DexPackageNode, expandedPaths: Set<String>): List<TreeNode> {
    val result = mutableListOf<TreeNode>()
    fun visit(node: DexPackageNode, depth: Int, path: String, displayName: String) {
        val (resolved, resolvedName) = node.skipBridge(displayName)
        val resolvedPath = buildString {
            val base = path.substringBeforeLast('.', "")
            if (base.isNotEmpty()) append(base).append('.')
            append(resolvedName)
        }
        val childCount = resolved.children.size + resolved.classes.size
        result.add(TreeNode.Package(resolved, depth, childCount, resolvedPath, resolvedName))
        if (resolvedPath in expandedPaths) {
            for (child in resolved.children) {
                val childPath = if (resolvedPath.isNotEmpty()) "$resolvedPath.${child.name}" else child.name
                visit(child, depth + 1, childPath, child.name)
            }
            for (cls in resolved.classes) {
                result.add(TreeNode.Class(cls, depth + 1))
            }
        }
    }
    for (child in root.children) {
        val (resolved, resolvedName) = child.skipBridge()
        visit(resolved, 0, resolvedName, resolvedName)
    }
    for (cls in root.classes) {
        result.add(TreeNode.Class(cls, 0))
    }
    return result
}

@Composable
private fun PackageRow(
    node: DexPackageNode,
    depth: Int,
    childCount: Int,
    expanded: Boolean,
    displayName: String,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(start = (depth * 16 + 12).dp, top = 10.dp, bottom = 10.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (expanded) Icons.Default.FolderOpen else Icons.Default.Folder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = displayName,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "$childCount",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer { rotationZ = if (expanded) 90f else 0f },
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClassRow(
    cls: DexClassInfo,
    depth: Int,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSelectionToggled: () -> Unit
) {
    var showDropdown by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        if (!isSelectionMode) {
                            showDropdown = true
                        }
                    }
                )
                .padding(start = (depth * 16 + 12).dp, top = 8.dp, bottom = 8.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onSelectionToggled() }
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Icon(
                imageVector = Icons.Default.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${cls.name}.class",
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace
            )
        }

        DropdownMenu(
            expanded = showDropdown,
            onDismissRequest = { showDropdown = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.dex_select_mode)) },
                onClick = {
                    showDropdown = false
                    onLongClick()
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Description,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.dex_delete)) },
                onClick = {
                    showDropdown = false
                    onLongClick()
                    onSelectionToggled()
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
        }
    }
}