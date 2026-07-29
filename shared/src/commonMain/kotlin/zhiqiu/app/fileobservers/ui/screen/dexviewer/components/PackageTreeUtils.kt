package zhiqiu.app.fileobservers.ui.screen.dexviewer.components

import zhiqiu.app.fileobservers.core.util.DexClassInfo
import zhiqiu.app.fileobservers.core.util.DexPackageNode
import zhiqiu.app.fileobservers.core.util.classes
import zhiqiu.app.fileobservers.core.util.name

internal sealed interface FlatTreeItem {
    val depth: Int
    val childCount: Int
    val path: String
    val displayName: String

    data class PackageNode(
        val node: DexPackageNode,
        override val depth: Int,
        override val childCount: Int,
        override val path: String,
        override val displayName: String
    ) : FlatTreeItem

    data class ClassNode(val info: DexClassInfo, override val depth: Int) : FlatTreeItem {
        override val childCount: Int get() = 0
        override val path: String get() = info.fullName
        override val displayName: String get() = info.name
    }
}

internal fun DexPackageNode.isSingleChildBridge(): Boolean =
    children.size == 1 && classes.isEmpty()

internal fun DexPackageNode.skipBridge(displayName: String = this.name): Pair<DexPackageNode, String> {
    var current = this
    var name = displayName
    while (current.isSingleChildBridge()) {
        current = current.children.first()
        name = if (name.isEmpty()) current.name else "$name.${current.name}"
    }
    return current to name
}

internal fun buildFlatList(
    root: DexPackageNode,
    expandedPaths: Set<String>,
    searchQuery: String
): List<FlatTreeItem> {
    val result = mutableListOf<FlatTreeItem>()

    fun visit(node: DexPackageNode, depth: Int, path: String, displayName: String) {
        val (resolved, resolvedName) = node.skipBridge(displayName)
        val resolvedPath = buildString {
            val base = path.substringBeforeLast('.', "")
            if (base.isNotEmpty()) append(base).append('.')
            append(resolvedName)
        }
        val childCount = resolved.children.size + resolved.classes.size
        result.add(FlatTreeItem.PackageNode(resolved, depth, childCount, resolvedPath, resolvedName))
        if (resolvedPath in expandedPaths) {
            for (child in resolved.children) {
                val childPath = if (resolvedPath.isNotEmpty()) "$resolvedPath.${child.name}" else child.name
                visit(child, depth + 1, childPath, child.name)
            }
            for (cls in resolved.classes) {
                result.add(FlatTreeItem.ClassNode(cls, depth + 1))
            }
        }
    }

    if (searchQuery.isBlank()) {
        for (child in root.children) {
            visit(child, 0, child.name, child.name)
        }
        for (cls in root.classes) {
            result.add(FlatTreeItem.ClassNode(cls, 0))
        }
    } else {
        val query = searchQuery.lowercase()
        searchClasses(root, "", query, result)
    }

    return result
}

internal fun searchClasses(
    node: DexPackageNode,
    currentPath: String,
    query: String,
    result: MutableList<FlatTreeItem>
) {
    for (cls in node.classes) {
        val fullName = cls.fullName.removePrefix("L").removeSuffix(";").replace('/', '.')
        if (fullName.lowercase().contains(query) || cls.name.lowercase().contains(query)) {
            val depth = if (currentPath.isEmpty()) 0 else currentPath.split('.').size
            result.add(FlatTreeItem.ClassNode(cls, depth))
        }
    }
    for (child in node.children) {
        val childPath = if (currentPath.isEmpty()) child.name else "$currentPath.${child.name}"
        searchClasses(child, childPath, query, result)
    }
}

internal fun collectAllPackagePaths(node: DexPackageNode, currentPath: String, result: MutableList<String>) {
    for (child in node.children) {
        val childPath = if (currentPath.isEmpty()) child.name else "$currentPath.${child.name}"
        result.add(childPath)
        collectAllPackagePaths(child, childPath, result)
    }
}
