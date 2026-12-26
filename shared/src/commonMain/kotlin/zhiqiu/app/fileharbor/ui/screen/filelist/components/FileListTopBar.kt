package zhiqiu.app.fileharbor.ui.screen.filelist.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.close
import fileharbor.shared.generated.resources.copy_absolute_path
import fileharbor.shared.generated.resources.db_manager_title
import fileharbor.shared.generated.resources.file_path_input
import fileharbor.shared.generated.resources.menu
import fileharbor.shared.generated.resources.more
import fileharbor.shared.generated.resources.open_terminal_here
import fileharbor.shared.generated.resources.search
import fileharbor.shared.generated.resources.sort
import fileharbor.shared.generated.resources.sort_by_name
import fileharbor.shared.generated.resources.sort_by_size
import fileharbor.shared.generated.resources.sort_by_time
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.core.util.FtpPathUtils
import zhiqiu.app.fileharbor.core.util.SortConfig
import zhiqiu.app.fileharbor.core.util.SortField
import zhiqiu.app.fileharbor.core.util.SortOrder
import zhiqiu.app.fileharbor.getPlatform
import zhiqiu.app.fileharbor.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileharbor.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import zhiqiu.app.fileharbor.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileharbor.ui.m3.HorizontalDivider
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.LocalContentColor
import zhiqiu.app.fileharbor.ui.m3.TopAppBar
import zhiqiu.app.fileharbor.ui.screen.filelist.PanelState
import zhiqiu.app.fileharbor.ui.util.ResponsiveLayout
import zhiqiu.app.fileharbor.ui.util.WindowSizeClass
import zhiqiu.app.fileharbor.ui.util.rememberWindowSizeClass
import zhiqiu.applewidgets.kmp.basic.ToolbarActionGroup
import zhiqiu.applewidgets.kmp.oink.basic.OinkToolbarAction
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileListTopBar(
    panelState: PanelState,
    onMenuClick: () -> Unit,
    onSearchClick: () -> Unit,
    onSort: (SortConfig) -> Unit,
    sortConfig: SortConfig,
    onNavigatePath: (String) -> Unit,
    onCopyPath: (String) -> Unit,
    isPathEditing: Boolean = false,
    onPathEditingChange: (Boolean) -> Unit = {},
    onOpenTerminal: () -> Unit = {},
    onCopyAbsolutePath: () -> Unit = {},
    onOpenDbManager: () -> Unit = {},
) {
    var isSortExpanded by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    val isDesktop = !getPlatform().name.startsWith("Android")
    val compact = rememberWindowSizeClass() == WindowSizeClass.COMPACT
    val pathFocusRequester = remember { FocusRequester() }
    var pathDraft by remember {
        mutableStateOf(TextFieldValue(panelState.path, TextRange(panelState.path.length)))
    }
    var pathWasFocused by remember { mutableStateOf(false) }
    LaunchedEffect(isPathEditing) {
        if (isPathEditing) {
            pathWasFocused = false
            pathFocusRequester.requestFocus()
            pathDraft = TextFieldValue(panelState.path, TextRange(panelState.path.length))
        } else {
            pathWasFocused = false
        }
    }

    fun submitPath() {
        val typed = pathDraft.text.trim()
        if (typed.isNotBlank()) onNavigatePath(typed)
        onPathEditingChange(false)
    }

    val strMenu = stringResource(Res.string.menu)
    val strSearch = stringResource(Res.string.search)
    val strSort = stringResource(Res.string.sort)
    val strDbManager = stringResource(Res.string.db_manager_title)
    val strMore = stringResource(Res.string.more)
    val strOpenTerminal = stringResource(Res.string.open_terminal_here)
    val strCopyAbsolutePath = stringResource(Res.string.copy_absolute_path)

    Column(modifier = Modifier.fillMaxWidth()) {
        TopAppBar(
            modifier = if (!isDesktop && compact) Modifier.height(ResponsiveLayout.PhoneToolbarHeight) else Modifier,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isPathEditing) {
                        BasicTextField(
                            value = pathDraft,
                            onValueChange = { pathDraft = it },
                            modifier =
                                Modifier.weight(1f)
                                    .height(if (!isDesktop && compact) ResponsiveLayout.PhoneToolbarActionVisualHeight else 44.dp)
                                    .background(OinkTheme.colors.card, RoundedCornerShape(8.dp))
                                    .border(1.dp, OinkTheme.colors.line, RoundedCornerShape(8.dp))
                                    .focusRequester(pathFocusRequester)
                                    .onFocusChanged { focusState ->
                                        if (focusState.isFocused) {
                                            pathWasFocused = true
                                        } else if (pathWasFocused && isPathEditing) {
                                            onPathEditingChange(false)
                                        }
                                    }
                                    .onPreviewKeyEvent { keyEvent ->
                                        if (keyEvent.type != KeyEventType.KeyDown) {
                                            return@onPreviewKeyEvent false
                                        }
                                        when (keyEvent.key) {
                                            Key.Escape -> {
                                                onPathEditingChange(false)
                                                true
                                            }
                                            Key.Enter, Key.NumPadEnter -> {
                                                submitPath()
                                                true
                                            }
                                            else -> false
                                        }
                                    },
                            singleLine = true,
                            textStyle = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.text),
                            cursorBrush = SolidColor(OinkTheme.colors.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { submitPath() }),
                            decorationBox = { innerTextField ->
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    innerTextField()
                                }
                            },
                        )
                        OinkToolbarAction(
                            onClick = { onPathEditingChange(false) },
                            label = stringResource(Res.string.close), icon = Icons.Default.Edit,
                            minSize = OinkMetrics.HeightMd, showTooltip = isDesktop,
                        )
                    } else {
                        PathBreadcrumb(
                            path = panelState.path,
                            onSegmentClick = onNavigatePath,
                            onSegmentLongPress = onCopyPath,
                            modifier = Modifier.weight(1f),
                            compact = compact,
                        )
                        if (!compact) {
                            OinkToolbarAction(
                                onClick = { onPathEditingChange(true) },
                                label = stringResource(Res.string.file_path_input), icon = Icons.Default.Edit,
                                minSize = OinkMetrics.HeightMd, showTooltip = isDesktop,
                            )
                        }
                    }
                }
            },
            navigationIcon = {
                OinkToolbarAction(
                    onClick = onMenuClick, label = strMenu, icon = Icons.Default.Menu,
                    minSize = OinkMetrics.HeightMd, showTooltip = isDesktop,
                )
            },
            actions = {
                ToolbarActionGroup(spacing = 0.dp) {
                    OinkToolbarAction(
                        onClick = onSearchClick, label = strSearch, icon = Icons.Default.Search,
                        minSize = OinkMetrics.HeightMd, showTooltip = isDesktop,
                    )
                    OinkToolbarAction(
                        onClick = onOpenDbManager, label = strDbManager, icon = Icons.Outlined.Storage,
                        minSize = OinkMetrics.HeightMd, showTooltip = isDesktop,
                    )
                    if (!compact) Box {
                        OinkToolbarAction(
                            onClick = { isSortExpanded = !isSortExpanded },
                            label = strSort, icon = Icons.AutoMirrored.Filled.Sort, selected = isSortExpanded,
                            minSize = OinkMetrics.HeightMd, showTooltip = isDesktop,
                        )
                        // 当前排序指示器
                        if (sortConfig.field != SortField.NAME || sortConfig.order != SortOrder.ASCENDING) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .size(6.dp)
                                    .background(
                                        OinkTheme.colors.accent,
                                        RoundedCornerShape(50)
                                    )
                            )
                        }
                        LiquidGlassDropdownMenu(
                            expanded = isSortExpanded,
                            onDismissRequest = { isSortExpanded = false },
                        ) {
                            SortMenuItems(
                                currentConfig = sortConfig,
                                onSortChange = { config ->
                                    onSort(config)
                                    isSortExpanded = false
                                }
                            )
                        }
                    }
                    if (isDesktop || compact) {
                        Box {
                            OinkToolbarAction(
                                onClick = { showMoreMenu = !showMoreMenu },
                                label = strMore, icon = Icons.Default.MoreVert, selected = showMoreMenu,
                                minSize = OinkMetrics.HeightMd, showTooltip = isDesktop,
                            )
                            LiquidGlassDropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                            ) {
                                if (compact) {
                                    LiquidGlassDropdownMenuItem(
                                        text = { BasicText(stringResource(Res.string.file_path_input), style = OinkTheme.textStyles.body) },
                                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                        onClick = {
                                            showMoreMenu = false
                                            onPathEditingChange(true)
                                        },
                                    )
                                    HorizontalDivider()
                                    SortMenuItems(
                                        currentConfig = sortConfig,
                                        onSortChange = {
                                            onSort(it)
                                            showMoreMenu = false
                                        },
                                    )
                                }
                                if (isDesktop) {
                                    LiquidGlassDropdownMenuItem(
                                        text = { BasicText(
                                            text = strCopyAbsolutePath,
                                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                                        ) },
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
                                        text = { BasicText(
                                            text = strOpenTerminal,
                                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                                        ) },
                                        leadingIcon = {
                                            Icon(Icons.Default.Terminal, contentDescription = null)
                                        },
                                        enabled = !FtpPathUtils.isFtpPath(panelState.path),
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
            },
        )
    }
}

@Composable
private fun SortMenuItems(
    currentConfig: SortConfig,
    onSortChange: (SortConfig) -> Unit
) {
    val strName = stringResource(Res.string.sort_by_name)
    val strSize = stringResource(Res.string.sort_by_size)
    val strTime = stringResource(Res.string.sort_by_time)

    LiquidGlassDropdownMenuItem(
        text = { BasicText(
            text = strName,
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        ) },
        onClick = {
            val newOrder = if (currentConfig.field == SortField.NAME) {
                if (currentConfig.order == SortOrder.ASCENDING) SortOrder.DESCENDING else SortOrder.ASCENDING
            } else SortOrder.ASCENDING
            onSortChange(SortConfig(SortField.NAME, newOrder))
        },
        trailingIcon = { SortIndicator(currentConfig, SortField.NAME) }
    )
    LiquidGlassDropdownMenuItem(
        text = { BasicText(
            text = strSize,
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        ) },
        onClick = {
            val newOrder = if (currentConfig.field == SortField.SIZE) {
                if (currentConfig.order == SortOrder.ASCENDING) SortOrder.DESCENDING else SortOrder.ASCENDING
            } else SortOrder.ASCENDING
            onSortChange(SortConfig(SortField.SIZE, newOrder))
        },
        trailingIcon = { SortIndicator(currentConfig, SortField.SIZE) }
    )
    LiquidGlassDropdownMenuItem(
        text = { BasicText(
            text = strTime,
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        ) },
        onClick = {
            val newOrder = if (currentConfig.field == SortField.LAST_MODIFIED) {
                if (currentConfig.order == SortOrder.ASCENDING) SortOrder.DESCENDING else SortOrder.ASCENDING
            } else SortOrder.ASCENDING
            onSortChange(SortConfig(SortField.LAST_MODIFIED, newOrder))
        },
        trailingIcon = { SortIndicator(currentConfig, SortField.LAST_MODIFIED) }
    )
}

@Composable
private fun SortIndicator(currentConfig: SortConfig, field: SortField) {
    if (currentConfig.field == field) {
        val arrow = if (currentConfig.order == SortOrder.ASCENDING) "↑" else "↓"
        BasicText(
            text = arrow,
            style = OinkTheme.textStyles.caption.copy(color = LocalContentColor.current)
        )
    }
}
