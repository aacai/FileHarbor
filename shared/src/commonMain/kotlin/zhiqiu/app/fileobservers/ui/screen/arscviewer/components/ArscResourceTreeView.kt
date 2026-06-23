package zhiqiu.app.fileobservers.ui.screen.arscviewer.components

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.ui.screen.arscviewer.ArscDetailSubTab
import zhiqiu.app.fileobservers.ui.screen.arscviewer.ArscPackage
import zhiqiu.app.fileobservers.ui.screen.arscviewer.ArscType

@Stable
private sealed interface ArscTreeNode {
    val depth: Int

    data class PackageNode(
        val pkg: ArscPackage,
        override val depth: Int,
        val childCount: Int,
        val path: String,
        val displayName: String
    ) : ArscTreeNode

    data class TypeNode(
        val type: ArscType,
        val pkgId: Int,
        override val depth: Int,
        val path: String
    ) : ArscTreeNode

    data class TypeSubItemNode(
        val type: ArscType,
        val pkgId: Int,
        val subTab: ArscDetailSubTab,
        override val depth: Int,
        val path: String
    ) : ArscTreeNode
}

@Composable
fun ArscResourceTreeView(
    packages: List<ArscPackage>,
    expandedPackages: Set<Int>,
    expandedTypes: Set<String>,
    onTogglePackage: (Int) -> Unit,
    onToggleType: (String) -> Unit,
    onTypeSubItemClicked: (ArscType, Int, ArscDetailSubTab) -> Unit = { _, _, _ -> }
) {
    val flatItems = remember(packages, expandedPackages, expandedTypes) {
        buildFlatList(packages, expandedPackages, expandedTypes)
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(flatItems, key = { item ->
            when (item) {
                is ArscTreeNode.PackageNode -> "pkg_${item.path}"
                is ArscTreeNode.TypeNode -> "type_${item.path}"
                is ArscTreeNode.TypeSubItemNode -> "sub_${item.path}"
            }
        }) { item ->
            when (item) {
                is ArscTreeNode.PackageNode -> ArscPackageRow(
                    pkg = item.pkg,
                    depth = item.depth,
                    childCount = item.childCount,
                    expanded = item.pkg.id in expandedPackages,
                    displayName = item.displayName,
                    onToggle = { onTogglePackage(item.pkg.id) }
                )
                is ArscTreeNode.TypeNode -> ArscTypeRow(
                    type = item.type,
                    depth = item.depth,
                    expanded = item.path in expandedTypes,
                    onToggle = { onToggleType(item.path) }
                )
                is ArscTreeNode.TypeSubItemNode -> ArscTypeSubItemRow(
                    type = item.type,
                    pkgId = item.pkgId,
                    subTab = item.subTab,
                    depth = item.depth,
                    onClick = { onTypeSubItemClicked(item.type, item.pkgId, item.subTab) }
                )
            }
        }
    }
}

private fun buildFlatList(
    packages: List<ArscPackage>,
    expandedPackages: Set<Int>,
    expandedTypes: Set<String>
): List<ArscTreeNode> {
    val result = mutableListOf<ArscTreeNode>()
    for (pkg in packages) {
        val childCount = pkg.types.size
        result.add(
            ArscTreeNode.PackageNode(
                pkg = pkg,
                depth = 0,
                childCount = childCount,
                path = "pkg_${pkg.id}",
                displayName = if (pkg.name.isNotEmpty()) pkg.name else "0x${Integer.toHexString(pkg.id)}"
            )
        )
        if (pkg.id in expandedPackages) {
            for (type in pkg.types) {
                val typePath = "pkg_${pkg.id}_type_${type.id}_${type.name}"
                result.add(
                    ArscTreeNode.TypeNode(
                        type = type,
                        pkgId = pkg.id,
                        depth = 1,
                        path = typePath
                    )
                )
                if (typePath in expandedTypes) {
                    result.add(
                        ArscTreeNode.TypeSubItemNode(
                            type = type,
                            pkgId = pkg.id,
                            subTab = ArscDetailSubTab.TYPE_INFO,
                            depth = 2,
                            path = "${typePath}_sub_typeinfo"
                        )
                    )
                    result.add(
                        ArscTreeNode.TypeSubItemNode(
                            type = type,
                            pkgId = pkg.id,
                            subTab = ArscDetailSubTab.TYPE_CONTENT,
                            depth = 2,
                            path = "${typePath}_sub_content"
                        )
                    )
                }
            }
        }
    }
    return result
}

@Composable
private fun ArscPackageRow(
    pkg: ArscPackage,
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

@Composable
private fun ArscTypeRow(
    type: ArscType,
    depth: Int,
    expanded: Boolean,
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
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = type.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${type.entries.size}",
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

@Composable
private fun ArscTypeSubItemRow(
    type: ArscType,
    pkgId: Int,
    subTab: ArscDetailSubTab,
    depth: Int,
    onClick: () -> Unit
) {
    val label = when (subTab) {
        ArscDetailSubTab.TYPE_INFO -> "type-info"
        ArscDetailSubTab.TYPE_CONTENT -> type.name
    }
    val iconVector = when (subTab) {
        ArscDetailSubTab.TYPE_INFO -> Icons.Default.Description
        ArscDetailSubTab.TYPE_CONTENT -> Icons.Default.Code
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = (depth * 16 + 12).dp, top = 8.dp, bottom = 8.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = iconVector,
            contentDescription = null,
            tint = when (subTab) {
                ArscDetailSubTab.TYPE_INFO -> MaterialTheme.colorScheme.onSurfaceVariant
                ArscDetailSubTab.TYPE_CONTENT -> MaterialTheme.colorScheme.primary
            },
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            color = when (subTab) {
                ArscDetailSubTab.TYPE_INFO -> MaterialTheme.colorScheme.onSurfaceVariant
                ArscDetailSubTab.TYPE_CONTENT -> MaterialTheme.colorScheme.primary
            },
            modifier = Modifier.weight(1f)
        )
    }
}