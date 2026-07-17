package zhiqiu.app.fileobservers.ui.screen.filelist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cfg_obfuscate_kept
import zhiqiu.app.fileobservers.core.archive.ArchiveManager
import zhiqiu.app.fileobservers.core.util.DexClassInfo
import zhiqiu.app.fileobservers.core.util.DexPackageNode
import zhiqiu.app.fileobservers.core.util.classes
import zhiqiu.app.fileobservers.core.util.name
import zhiqiu.app.fileobservers.core.util.DexParser
import zhiqiu.app.fileobservers.core.util.ObfuscateConfig
import zhiqiu.app.fileobservers.core.util.ObfuscateDepth
import zhiqiu.app.fileobservers.core.util.ObfuscateResult
import zhiqiu.app.fileobservers.core.util.ObfuscationDebugInfo
import zhiqiu.app.fileobservers.core.util.ProGuardRule
import zhiqiu.app.fileobservers.core.util.ProGuardRulesParser
import zhiqiu.app.fileobservers.core.util.RuleType
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.DialogPrimaryButton
import zhiqiu.app.fileobservers.ui.component.DialogTextButton
import zhiqiu.app.fileobservers.ui.component.DialogTitle
import java.io.File

@Stable
internal sealed interface FlatTreeItem {
    val depth: Int

    data class PackageNode(
        val node: DexPackageNode,
        override val depth: Int,
        val childCount: Int,
        val path: String,
        val displayName: String
    ) : FlatTreeItem

    data class ClassNode(
        val info: DexClassInfo,
        override val depth: Int
    ) : FlatTreeItem
}

internal fun DexPackageNode.isSingleChildBridge(): Boolean =
    children.size == 1 && classes.isEmpty()

internal fun DexPackageNode.skipBridge(displayName: String = this.name): Pair<DexPackageNode, String> {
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
internal fun PackageRow(
    node: DexPackageNode,
    depth: Int,
    childCount: Int,
    expanded: Boolean,
    displayName: String,
    isPackageSelected: Boolean,
    keptCount: Int,
    onToggle: () -> Unit,
    onSelectionToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(start = (depth * 16 + 8).dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = isPackageSelected,
            onCheckedChange = onSelectionToggle
        )
        Icon(
            imageVector = if (expanded) Icons.Default.FolderOpen else Icons.Default.Folder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = displayName,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (keptCount > 0) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = "$keptCount",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = "($childCount)",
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
internal fun ClassRow(
    cls: DexClassInfo,
    depth: Int,
    isKept: Boolean,
    isSelected: Boolean,
    onSelectionToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (depth * 16 + 8).dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = isSelected,
            onCheckedChange = onSelectionToggle,
            enabled = !isKept
        )
        Icon(
            imageVector = if (isKept) Icons.Default.Lock else Icons.Default.Description,
            contentDescription = null,
            tint = if (isKept) MaterialTheme.colorScheme.tertiary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "${cls.name}.class",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (isKept) {
            Text(
                text = stringResource(Res.string.cfg_obfuscate_kept),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary
            )
        }
    }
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

internal fun collectKeptClassNames(
    root: DexPackageNode,
    rules: List<ProGuardRule>
): Set<String> {
    val kept = mutableSetOf<String>()
    fun visit(node: DexPackageNode) {
        for (cls in node.classes) {
            val dotName = cls.fullName.removePrefix("L").removeSuffix(";").replace('/', '.')
            if (isClassKept(dotName, cls, rules)) {
                kept.add(cls.fullName)
            }
        }
        for (child in node.children) {
            visit(child)
        }
    }
    visit(root)
    return kept
}

internal fun countKeptInPackage(node: DexPackageNode, keptClassNames: Set<String>): Int {
    var count = 0
    for (cls in node.classes) {
        if (cls.fullName in keptClassNames) count++
    }
    for (child in node.children) {
        count += countKeptInPackage(child, keptClassNames)
    }
    return count
}

internal fun collectClassNamesInPackage(node: DexPackageNode): Set<String> {
    val names = mutableSetOf<String>()
    fun visit(n: DexPackageNode) {
        for (cls in n.classes) {
            names.add(cls.fullName)
        }
        for (child in n.children) {
            visit(child)
        }
    }
    visit(node)
    return names
}

internal fun collectAllPackagePaths(node: DexPackageNode, currentPath: String, result: MutableList<String>) {
    for (child in node.children) {
        val childPath = if (currentPath.isEmpty()) child.name else "$currentPath.${child.name}"
        result.add(childPath)
        collectAllPackagePaths(child, childPath, result)
    }
}

internal fun findPackageNode(root: DexPackageNode, path: String): DexPackageNode? {
    val parts = path.split('.')
    var current = root
    for (part in parts) {
        val child = current.children.find { it.name == part } ?: return null
        current = child
    }
    return current
}

internal fun countAllClassesInPackage(node: DexPackageNode): Int {
    var count = node.classes.size
    for (child in node.children) {
        count += countAllClassesInPackage(child)
    }
    return count
}

internal fun isClassKept(dotName: String, cls: DexClassInfo, rules: List<ProGuardRule>): Boolean {
    return rules.any { rule ->
        when (rule.type) {
            RuleType.KEEP, RuleType.KEEP_NAMES -> {
                val patternMatched = rule.classPattern != null && rule.matchesClass(dotName)
                if (!patternMatched) false
                else if (rule.extendsClass != null) {
                    val superName = cls.superClass?.removePrefix("L")?.removeSuffix(";")?.replace('/', '.')
                    superName != null && ProGuardRulesParser.patternToRegex(rule.extendsClass).matches(superName)
                } else true
            }
            RuleType.DONT_OBFUSCATE -> {
                // -dontobfuscate 不带类模式时，保留所有类
                if (rule.classPattern == null) true
                else rule.matchesClass(dotName)
            }
            // KEEP_CLASS_MEMBERS 只保留成员，不保留整个类，类本身仍可混淆
            else -> false
        }
    }
}

@Composable
internal fun DebugInfoSection(debugInfo: ObfuscationDebugInfo) {
    var showObfuscated by remember { mutableStateOf(false) }
    var showKept by remember { mutableStateOf(false) }
    var showSkipped by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    var showSkippedMethods by remember { mutableStateOf(false) }
    var showObfuscatedMethods by remember { mutableStateOf(false) }
    var showKeptMethods by remember { mutableStateOf(false) }

    Text(
        text = "调试信息",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )

    Spacer(modifier = Modifier.height(8.dp))

    // 统计卡片 - 三列布局
    Row(modifier = Modifier.fillMaxWidth()) {
        DebugStatCard(
            modifier = Modifier.weight(1f),
            label = "混淆",
            count = debugInfo.obfuscatedClasses.size,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(4.dp))
        DebugStatCard(
            modifier = Modifier.weight(1f),
            label = "Keep 保留",
            count = debugInfo.keptClasses.size,
            color = MaterialTheme.colorScheme.tertiary
        )
        Spacer(modifier = Modifier.width(4.dp))
        DebugStatCard(
            modifier = Modifier.weight(1f),
            label = "跳过",
            count = debugInfo.skippedClasses.size,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Spacer(modifier = Modifier.height(8.dp))

    // 混淆的类
    DebugSection(
        title = "混淆的类",
        count = debugInfo.obfuscatedClasses.size,
        expanded = showObfuscated,
        onToggle = { showObfuscated = it },
        color = MaterialTheme.colorScheme.primary
    ) {
        items(debugInfo.obfuscatedClasses.take(500)) { className ->
            Text(
                text = className,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
            )
        }
        if (debugInfo.obfuscatedClasses.size > 500) {
            item {
                Text(
                    text = "... 还有 ${debugInfo.obfuscatedClasses.size - 500} 个",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(4.dp))

    // Keep 保留的类
    DebugSection(
        title = "Keep 保留的类",
        count = debugInfo.keptClasses.size,
        expanded = showKept,
        onToggle = { showKept = it },
        color = MaterialTheme.colorScheme.tertiary
    ) {
        items(debugInfo.keptClasses.take(500)) { className ->
            Text(
                text = className,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
            )
        }
        if (debugInfo.keptClasses.size > 500) {
            item {
                Text(
                    text = "... 还有 ${debugInfo.keptClasses.size - 500} 个",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(4.dp))

    // 跳过的类
    DebugSection(
        title = "跳过的类（不在目标范围）",
        count = debugInfo.skippedClasses.size,
        expanded = showSkipped,
        onToggle = { showSkipped = it },
        color = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        items(debugInfo.skippedClasses.take(500)) { skip ->
            Text(
                text = "${skip.className}  [${skip.reason}]",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
            )
        }
        if (debugInfo.skippedClasses.size > 500) {
            item {
                Text(
                    text = "... 还有 ${debugInfo.skippedClasses.size - 500} 个",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(4.dp))

    // 规则匹配统计
    DebugSection(
        title = "规则匹配统计",
        count = debugInfo.ruleMatches.size,
        expanded = showRules,
        onToggle = { showRules = it },
        color = MaterialTheme.colorScheme.secondary
    ) {
        items(debugInfo.ruleMatches.sortedByDescending { it.matchedClasses.size }) { match ->
            Text(
                text = "${match.rule}  →  ${match.matchedClasses.size} 类",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))
    HorizontalDivider()
    Spacer(modifier = Modifier.height(8.dp))

    Text(
        text = "方法级别统计",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )

    Spacer(modifier = Modifier.height(8.dp))

    // 方法统计卡片
    Row(modifier = Modifier.fillMaxWidth()) {
        DebugStatCard(
            modifier = Modifier.weight(1f),
            label = "混淆方法",
            count = debugInfo.obfuscatedMethods.size,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(4.dp))
        DebugStatCard(
            modifier = Modifier.weight(1f),
            label = "Keep 保留方法",
            count = debugInfo.keptMethods.size,
            color = MaterialTheme.colorScheme.tertiary
        )
        Spacer(modifier = Modifier.width(4.dp))
        DebugStatCard(
            modifier = Modifier.weight(1f),
            label = "跳过方法",
            count = debugInfo.skippedMethods.size,
            color = MaterialTheme.colorScheme.error
        )
    }

    Spacer(modifier = Modifier.height(8.dp))

    // 跳过的方法（按原因分组统计）
    val skipReasons = debugInfo.skippedMethods.groupBy { it.reason }
    DebugSection(
        title = "跳过的方法（按原因统计）",
        count = skipReasons.size,
        expanded = showSkippedMethods,
        onToggle = { showSkippedMethods = it },
        color = MaterialTheme.colorScheme.error
    ) {
        skipReasons.entries.sortedByDescending { it.value.size }.forEach { (reason, methods) ->
            item {
                Text(
                    text = "[$reason]  ${methods.size} 个",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
            items(methods.take(50)) { skip ->
                Text(
                    text = "  ${skip.className}.${skip.javaSignature}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 1.dp)
                )
            }
            if (methods.size > 50) {
                item {
                    Text(
                        text = "  ... 还有 ${methods.size - 50} 个",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(4.dp))

    // 混淆的方法
    DebugSection(
        title = "已混淆的方法",
        count = debugInfo.obfuscatedMethods.size,
        expanded = showObfuscatedMethods,
        onToggle = { showObfuscatedMethods = it },
        color = MaterialTheme.colorScheme.primary
    ) {
        items(debugInfo.obfuscatedMethods.take(500)) { m ->
            Text(
                text = "${m.className}.${m.javaSignature}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
            )
        }
        if (debugInfo.obfuscatedMethods.size > 500) {
            item {
                Text(
                    text = "... 还有 ${debugInfo.obfuscatedMethods.size - 500} 个",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(4.dp))

    // Keep 保留的方法
    DebugSection(
        title = "Keep 保留的方法",
        count = debugInfo.keptMethods.size,
        expanded = showKeptMethods,
        onToggle = { showKeptMethods = it },
        color = MaterialTheme.colorScheme.tertiary
    ) {
        items(debugInfo.keptMethods.take(500)) { m ->
            Text(
                text = "${m.className}.${m.javaSignature}  [${m.reason}]",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
            )
        }
        if (debugInfo.keptMethods.size > 500) {
            item {
                Text(
                    text = "... 还有 ${debugInfo.keptMethods.size - 500} 个",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}

@Composable
internal fun DebugStatCard(
    modifier: Modifier = Modifier,
    label: String,
    count: Int,
    color: androidx.compose.ui.graphics.Color
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.1f)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
    }
}

@Composable
internal fun DebugSection(
    title: String,
    count: Int,
    expanded: Boolean,
    onToggle: (Boolean) -> Unit,
    color: androidx.compose.ui.graphics.Color,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggle(!expanded) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (expanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "$title ($count)",
                style = MaterialTheme.typography.labelMedium,
                color = color
            )
        }
        if (expanded) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp)
            ) {
                content()
            }
        }
    }
}