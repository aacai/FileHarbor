package zhiqiu.app.fileobservers.ui.screen.dexviewer.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.dex_delete
import fileobserverskm.shared.generated.resources.dex_select_mode
import fileobserverskm.shared.generated.resources.dex_tree_load_more
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Remove
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.core.util.DexClassInfo
import zhiqiu.app.fileobservers.core.util.DexPackageNode
import zhiqiu.app.fileobservers.core.util.classes
import zhiqiu.app.fileobservers.core.util.name
import zhiqiu.app.fileobservers.ui.screen.dexviewer.PackageSelectionState

/** 大包展开时每页追加的类数量，避免一次插入上万 item 卡死主线程。 */
private const val CLASS_PAGE_SIZE = 200

private fun collectClassNamesFromNode(node: DexPackageNode): Set<String> =
    node.value?.subtreeClassNames ?: emptySet()

private fun selectionStateForNode(
    node: DexPackageNode,
    selectedClassNames: Set<String>
): PackageSelectionState {
    val total = node.value?.subtreeClassCount ?: 0
    if (total == 0) return PackageSelectionState.NONE
    val subtreeNames = node.value?.subtreeClassNames ?: emptySet()
    val selected = subtreeNames.count { it in selectedClassNames }
    return when {
        selected == 0 -> PackageSelectionState.NONE
        selected == total -> PackageSelectionState.ALL
        else -> PackageSelectionState.PARTIAL
    }
}

@Composable
fun PackageTreeView(
    node: DexPackageNode,
    isSelectionMode: Boolean = false,
    selectedClassNames: Set<String> = emptySet(),
    onClassSelected: (DexClassInfo) -> Unit,
    onClassLongClicked: (DexClassInfo) -> Unit = {},
    onClassSelectionToggled: (DexClassInfo) -> Unit = {},
    onPackageSelectionToggled: (classNames: Set<String>) -> Unit = {},
    onRequestDeleteClass: (DexClassInfo) -> Unit = {},
    expandedPaths: Set<String> = emptySet(),
    onTogglePath: (String) -> Unit = {}
) {
    // path -> 已展示的类数量上限；折叠时由外部 expandedPaths 变化清掉
    var classRevealLimits by remember { mutableStateOf(emptyMap<String, Int>()) }

    // 折叠的 path 释放 limit，避免状态泄漏
    val activeLimits = remember(expandedPaths, classRevealLimits) {
        if (classRevealLimits.isEmpty()) classRevealLimits
        else classRevealLimits.filterKeys { it in expandedPaths }
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        // 默认包下的类
        if (node.classes.isNotEmpty()) {
            emitClassPage(
                path = "",
                classes = node.classes,
                depth = 0,
                revealLimit = activeLimits[""] ?: CLASS_PAGE_SIZE,
                isSelectionMode = isSelectionMode,
                selectedClassNames = selectedClassNames,
                onClassSelected = onClassSelected,
                onClassLongClicked = onClassLongClicked,
                onClassSelectionToggled = onClassSelectionToggled,
                onRequestDeleteClass = onRequestDeleteClass,
                onLoadMore = {
                    classRevealLimits = activeLimits + ("" to ((activeLimits[""] ?: CLASS_PAGE_SIZE) + CLASS_PAGE_SIZE))
                }
            )
        }
        for (child in node.children) {
            emitPackageBranch(
                rawNode = child,
                depth = 0,
                parentPath = "",
                displayName = child.name,
                isSelectionMode = isSelectionMode,
                selectedClassNames = selectedClassNames,
                expandedPaths = expandedPaths,
                classRevealLimits = activeLimits,
                onTogglePath = onTogglePath,
                onClassSelected = onClassSelected,
                onClassLongClicked = onClassLongClicked,
                onClassSelectionToggled = onClassSelectionToggled,
                onPackageSelectionToggled = onPackageSelectionToggled,
                onRequestDeleteClass = onRequestDeleteClass,
                onLoadMore = { path ->
                    val current = activeLimits[path] ?: CLASS_PAGE_SIZE
                    classRevealLimits = activeLimits + (path to current + CLASS_PAGE_SIZE)
                }
            )
        }
    }
}

private fun LazyListScope.emitPackageBranch(
    rawNode: DexPackageNode,
    depth: Int,
    parentPath: String,
    displayName: String,
    isSelectionMode: Boolean,
    selectedClassNames: Set<String>,
    expandedPaths: Set<String>,
    classRevealLimits: Map<String, Int>,
    onTogglePath: (String) -> Unit,
    onClassSelected: (DexClassInfo) -> Unit,
    onClassLongClicked: (DexClassInfo) -> Unit,
    onClassSelectionToggled: (DexClassInfo) -> Unit,
    onPackageSelectionToggled: (Set<String>) -> Unit,
    onRequestDeleteClass: (DexClassInfo) -> Unit,
    onLoadMore: (path: String) -> Unit
) {
    val (resolved, mergedName) = rawNode.skipBridge(displayName)
    val path = if (parentPath.isEmpty()) mergedName else "$parentPath.$mergedName"
    val childCount = resolved.children.size + resolved.classes.size
    val expanded = path in expandedPaths
    item(key = "pkg_$path") {
        val selectionState = if (isSelectionMode) {
            remember(resolved, selectedClassNames) {
                selectionStateForNode(resolved, selectedClassNames)
            }
        } else {
            PackageSelectionState.NONE
        }
        PackageRow(
            depth = depth,
            childCount = childCount,
            expanded = expanded,
            displayName = mergedName,
            isSelectionMode = isSelectionMode,
            selectionState = selectionState,
            onToggle = { onTogglePath(path) },
            onSelectionToggle = {
                onPackageSelectionToggled(collectClassNamesFromNode(resolved))
            },
            onLongPressSelect = {
                onPackageSelectionToggled(collectClassNamesFromNode(resolved))
            }
        )
    }

    if (!expanded) return

    for (child in resolved.children) {
        emitPackageBranch(
            rawNode = child,
            depth = depth + 1,
            parentPath = path,
            displayName = child.name,
            isSelectionMode = isSelectionMode,
            selectedClassNames = selectedClassNames,
            expandedPaths = expandedPaths,
            classRevealLimits = classRevealLimits,
            onTogglePath = onTogglePath,
            onClassSelected = onClassSelected,
            onClassLongClicked = onClassLongClicked,
            onClassSelectionToggled = onClassSelectionToggled,
            onPackageSelectionToggled = onPackageSelectionToggled,
            onRequestDeleteClass = onRequestDeleteClass,
            onLoadMore = onLoadMore
        )
    }

    emitClassPage(
        path = path,
        classes = resolved.classes,
        depth = depth + 1,
        revealLimit = classRevealLimits[path] ?: CLASS_PAGE_SIZE,
        isSelectionMode = isSelectionMode,
        selectedClassNames = selectedClassNames,
        onClassSelected = onClassSelected,
        onClassLongClicked = onClassLongClicked,
        onClassSelectionToggled = onClassSelectionToggled,
        onRequestDeleteClass = onRequestDeleteClass,
        onLoadMore = { onLoadMore(path) }
    )
}

private fun LazyListScope.emitClassPage(
    path: String,
    classes: List<DexClassInfo>,
    depth: Int,
    revealLimit: Int,
    isSelectionMode: Boolean,
    selectedClassNames: Set<String>,
    onClassSelected: (DexClassInfo) -> Unit,
    onClassLongClicked: (DexClassInfo) -> Unit,
    onClassSelectionToggled: (DexClassInfo) -> Unit,
    onRequestDeleteClass: (DexClassInfo) -> Unit,
    onLoadMore: () -> Unit
) {
    if (classes.isEmpty()) return
    val visibleCount = minOf(revealLimit, classes.size)
    // items(count) 只登记区间，不在展开瞬间分配上万个包装对象
    items(
        count = visibleCount,
        key = { index -> "cls_${classes[index].fullName.ifBlank { classes[index].name }}" }
    ) { index ->
        val cls = classes[index]
        ClassRow(
            cls = cls,
            depth = depth,
            isSelectionMode = isSelectionMode,
            isSelected = cls.fullName in selectedClassNames,
            onClick = {
                if (isSelectionMode) {
                    onClassSelectionToggled(cls)
                } else {
                    onClassSelected(cls)
                }
            },
            onEnterSelection = { onClassLongClicked(cls) },
            onRequestDelete = { onRequestDeleteClass(cls) },
            onSelectionToggled = { onClassSelectionToggled(cls) }
        )
    }
    if (visibleCount < classes.size) {
        item(key = "more_$path") {
            LoadMoreRow(
                depth = depth,
                remaining = classes.size - visibleCount,
                onClick = onLoadMore
            )
        }
    }
}

private fun indentStart(depth: Int) = (depth * 12 + 8).dp

/** 由类型串（如 Lcom/example/Foo;）派生简单类名（Foo）。 */
private fun simpleClassName(type: String): String {
    if (type.isBlank()) return type
    val inner = type.removePrefix("L").removeSuffix(";").replace('/', '.')
    return inner.substringAfterLast('.', inner)
}

@Composable
private fun CompactCheck(
    checked: Boolean,
    indeterminate: Boolean = false,
    onClick: () -> Unit
) {
    val borderColor = when {
        checked || indeterminate -> OinkTheme.colors.accent
        else -> OinkTheme.colors.line2
    }
    val fillColor = when {
        checked || indeterminate -> OinkTheme.colors.accent
        else -> OinkTheme.colors.surface
    }
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .border(1.5.dp, borderColor, CircleShape)
            .background(fillColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when {
            indeterminate -> Icon(
                imageVector = Icons.Default.Remove,
                contentDescription = null,
                tint = OinkTheme.colors.onAccent,
                modifier = Modifier.size(12.dp)
            )
            checked -> Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = OinkTheme.colors.onAccent,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
private fun LoadMoreRow(
    depth: Int,
    remaining: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = indentStart(depth), end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onClick) {
            BasicText(
                text = stringResource(Res.string.dex_tree_load_more, remaining),
                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PackageRow(
    depth: Int,
    childCount: Int,
    expanded: Boolean,
    displayName: String,
    isSelectionMode: Boolean,
    selectionState: PackageSelectionState,
    onToggle: () -> Unit,
    onSelectionToggle: () -> Unit,
    onLongPressSelect: () -> Unit
) {
    val selectedBg = if (isSelectionMode && selectionState != PackageSelectionState.NONE) {
        OinkTheme.colors.accentSoft.copy(alpha = 0.35f)
    } else {
        OinkTheme.colors.surface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(selectedBg)
            .combinedClickable(
                onClick = {
                    if (isSelectionMode) onSelectionToggle() else onToggle()
                },
                onLongClick = {
                    if (!isSelectionMode) onLongPressSelect()
                }
            )
            .padding(start = indentStart(depth), top = 10.dp, bottom = 10.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isSelectionMode) {
            CompactCheck(
                checked = selectionState == PackageSelectionState.ALL,
                indeterminate = selectionState == PackageSelectionState.PARTIAL,
                onClick = onSelectionToggle
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Icon(
            imageVector = if (expanded) Icons.Default.FolderOpen else Icons.Default.Folder,
            contentDescription = null,
            tint = OinkTheme.colors.accent,
            modifier = Modifier
                .size(20.dp)
                .clickable(onClick = onToggle)
        )
        Spacer(modifier = Modifier.width(8.dp))
        BasicText(
            text = displayName,
            modifier = Modifier.weight(1f),
            style = OinkTheme.textStyles.body.copy(fontWeight = FontWeight.Medium).copy(color = LocalContentColor.current)
        )
        BasicText(
            text = "$childCount",
            style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = OinkTheme.colors.text2,
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer { rotationZ = if (expanded) 90f else 0f }
                .clickable(onClick = onToggle)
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
    onEnterSelection: () -> Unit,
    onRequestDelete: () -> Unit,
    onSelectionToggled: () -> Unit
) {
    var showDropdown by remember { mutableStateOf(false) }
    val selectedBg = if (isSelected) {
        OinkTheme.colors.accentSoft.copy(alpha = 0.45f)
    } else {
        OinkTheme.colors.surface
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(selectedBg)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        if (!isSelectionMode) {
                            showDropdown = true
                        }
                    }
                )
                .padding(start = indentStart(depth), top = 8.dp, bottom = 8.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                CompactCheck(
                    checked = isSelected,
                    onClick = onSelectionToggled
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Icon(
                imageVector = Icons.Default.Description,
                contentDescription = null,
                tint = OinkTheme.colors.accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            BasicText(
                text = "${simpleClassName(cls.name)}.class",
                style = OinkTheme.textStyles.body.copy(fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
            )
        }

        LiquidGlassDropdownMenu(
            expanded = showDropdown,
            onDismissRequest = { showDropdown = false }
        ) {
            LiquidGlassDropdownMenuItem(
                text = { BasicText(
                    text = stringResource(Res.string.dex_select_mode),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) },
                onClick = {
                    showDropdown = false
                    onEnterSelection()
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Description,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
            LiquidGlassDropdownMenuItem(
                text = { BasicText(
                    text = stringResource(Res.string.dex_delete),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) },
                onClick = {
                    showDropdown = false
                    onRequestDelete()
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
