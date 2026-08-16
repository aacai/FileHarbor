package zhiqiu.app.fileobservers.ui.screen.finder.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import zhiqiu.app.fileobservers.core.util.FtpPathUtils
import zhiqiu.app.fileobservers.getPlatform
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.HorizontalDivider
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.copy_absolute_path
import fileobserverskm.shared.generated.resources.more
import fileobserverskm.shared.generated.resources.open_terminal_here
import org.jetbrains.compose.resources.stringResource
import java.io.File
import zhiqiu.app.fileobservers.ui.screen.finder.FinderViewModel

/**
 * 访达风格工具栏：后退/前进 + 路径面包屑 + 视图切换 + 搜索
 */
@Composable
internal fun FinderToolbar(
    currentPath: String,
    searchQuery: String,
    finderViewModel: FinderViewModel,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onBreadcrumbClick: (String) -> Unit,
    onBreadcrumbLongPress: (String) -> Unit = {},
    onOpenTerminal: () -> Unit = {},
    onCopyAbsolutePath: () -> Unit = {},
    onSearchChange: (String) -> Unit,
    onSearchFocusChange: (Boolean) -> Unit,
    onViewModeChange: (FinderViewModel.ViewMode) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMoreMenu by remember { mutableStateOf(false) }
    val isDesktop = !getPlatform().name.startsWith("Android")
    val strMore = stringResource(Res.string.more)
    val strOpenTerminal = stringResource(Res.string.open_terminal_here)
    val strCopyAbsolutePath = stringResource(Res.string.copy_absolute_path)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            IconButton(onClick = onBack, enabled = finderViewModel.canGoBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "后退",
                    tint = if (finderViewModel.canGoBack) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                )
            }
            IconButton(onClick = onForward, enabled = finderViewModel.canGoForward) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "前进",
                    tint = if (finderViewModel.canGoForward) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // 路径面包屑
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Breadcrumb(
                    path = currentPath,
                    onSegmentClick = onBreadcrumbClick,
                    onSegmentLongPress = onBreadcrumbLongPress,
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // 视图切换分段控件
            ViewModeSwitcher(
                currentMode = finderViewModel.viewMode,
                onChange = onViewModeChange
            )

            Spacer(modifier = Modifier.width(8.dp))

            // 搜索框
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("搜索", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                textStyle = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .width(180.dp)
                    .onFocusChanged { onSearchFocusChange(it.isFocused) }
            )

            Spacer(modifier = Modifier.width(4.dp))

            // 设置按钮
            IconButton(onClick = onSettingsClick) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "设置",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            // 更多（桌面端）：在此打开终端
            if (isDesktop) {
                Box {
                    IconButton(onClick = { showMoreMenu = !showMoreMenu }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = strMore,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    LiquidGlassDropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false }
                    ) {
                        LiquidGlassDropdownMenuItem(
                            text = { Text(strCopyAbsolutePath) },
                            leadingIcon = {
                                Icon(Icons.Default.ContentCopy, contentDescription = null)
                            },
                            onClick = {
                                onCopyAbsolutePath()
                                showMoreMenu = false
                            }
                        )
                        HorizontalDivider()
                        LiquidGlassDropdownMenuItem(
                            text = { Text(strOpenTerminal) },
                            leadingIcon = {
                                Icon(Icons.Default.Terminal, contentDescription = null)
                            },
                            enabled = !FtpPathUtils.isFtpPath(currentPath),
                            onClick = {
                                onOpenTerminal()
                                showMoreMenu = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Breadcrumb(
    path: String,
    onSegmentClick: (String) -> Unit,
    onSegmentLongPress: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val segments = buildList {
        val file = File(path)
        val chain = mutableListOf<String>()
        var current: File? = file
        while (current != null) {
            chain.add(0, current.absolutePath)
            current = current.parentFile
        }
        // 去重保持顺序
        val seen = mutableSetOf<String>()
        chain.forEach { p ->
            if (seen.add(p)) add(p)
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        segments.forEachIndexed { index, segmentPath ->
            if (index > 0) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(14.dp)
                )
            }
            val label = File(segmentPath).name.ifEmpty { segmentPath }
            Surface(
                color = Color.Transparent,
                modifier = Modifier
                    .pointerHoverIcon(PointerIcon.Hand)
                    .combinedClickable(
                        onClick = { onSegmentClick(segmentPath) },
                        onLongClick = { onSegmentLongPress(segmentPath) }
                    )
                    .padding(horizontal = 2.dp, vertical = 2.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ViewModeSwitcher(
    currentMode: FinderViewModel.ViewMode,
    onChange: (FinderViewModel.ViewMode) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ViewModeButton(
                icon = Icons.Default.List,
                contentDescription = "列表视图",
                selected = currentMode == FinderViewModel.ViewMode.LIST,
                onClick = { onChange(FinderViewModel.ViewMode.LIST) }
            )
            ViewModeButton(
                icon = Icons.Default.ViewColumn,
                contentDescription = "分栏视图",
                selected = currentMode == FinderViewModel.ViewMode.COLUMN,
                onClick = { onChange(FinderViewModel.ViewMode.COLUMN) }
            )
        }
    }
}

@Composable
private fun ViewModeButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent,
        modifier = Modifier
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.padding(6.dp).size(16.dp)
        )
    }
}
