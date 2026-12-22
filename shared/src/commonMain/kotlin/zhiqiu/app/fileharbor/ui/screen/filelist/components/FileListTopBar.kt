package zhiqiu.app.fileharbor.ui.screen.filelist.components
import zhiqiu.applewidgets.kmp.basic.ToolbarActionGroup
import zhiqiu.applewidgets.kmp.oink.basic.OinkToolbarAction
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import fileharbor.shared.generated.resources.file_path_input
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.action_ai
import fileharbor.shared.generated.resources.cancel
import fileharbor.shared.generated.resources.close
import fileharbor.shared.generated.resources.close_search
import fileharbor.shared.generated.resources.confirm
import fileharbor.shared.generated.resources.copy_absolute_path
import fileharbor.shared.generated.resources.dex_search_history
import fileharbor.shared.generated.resources.dex_search_history_empty
import fileharbor.shared.generated.resources.directory_picker_go_up
import fileharbor.shared.generated.resources.editor_match_case
import fileharbor.shared.generated.resources.editor_regex
import fileharbor.shared.generated.resources.editor_regex_invalid
import fileharbor.shared.generated.resources.menu
import fileharbor.shared.generated.resources.more
import fileharbor.shared.generated.resources.open_terminal_here
import zhiqiu.app.fileharbor.core.util.FtpPathUtils
import zhiqiu.app.fileharbor.getPlatform
import fileharbor.shared.generated.resources.search
import fileharbor.shared.generated.resources.search_files
import fileharbor.shared.generated.resources.search_no_results
import fileharbor.shared.generated.resources.search_reached_limit
import fileharbor.shared.generated.resources.search_results_count
import fileharbor.shared.generated.resources.search_advanced
import fileharbor.shared.generated.resources.search_content_contains
import fileharbor.shared.generated.resources.search_content_unsupported
import fileharbor.shared.generated.resources.search_only_text_files
import fileharbor.shared.generated.resources.search_scan_progress
import fileharbor.shared.generated.resources.search_scope
import fileharbor.shared.generated.resources.search_scope_change
import fileharbor.shared.generated.resources.search_scope_empty
import fileharbor.shared.generated.resources.search_scope_picker_title
import fileharbor.shared.generated.resources.search_scope_use_this
import fileharbor.shared.generated.resources.search_searching_progress
import fileharbor.shared.generated.resources.db_manager_title
import fileharbor.shared.generated.resources.search_stop
import fileharbor.shared.generated.resources.sort
import fileharbor.shared.generated.resources.sort_by_name
import fileharbor.shared.generated.resources.sort_by_size
import fileharbor.shared.generated.resources.sort_by_time
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import zhiqiu.app.fileharbor.ui.util.ResponsiveLayout
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Storage
import zhiqiu.app.fileharbor.ui.m3.CircularProgressIndicator
import zhiqiu.app.fileharbor.ui.m3.DropdownMenu
import zhiqiu.app.fileharbor.ui.m3.DropdownMenuItem
import zhiqiu.app.fileharbor.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileharbor.ui.m3.HorizontalDivider
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.IconButton
import zhiqiu.app.fileharbor.ui.m3.IconButtonDefaults
import zhiqiu.app.fileharbor.ui.m3.LocalContentColor
import zhiqiu.app.fileharbor.ui.m3.MaterialTheme
import zhiqiu.app.fileharbor.ui.m3.OutlinedTextField
import zhiqiu.app.fileharbor.ui.basic.Surface
import zhiqiu.app.fileharbor.ui.m3.Checkbox
import zhiqiu.app.fileharbor.ui.m3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import zhiqiu.app.fileharbor.core.util.SortConfig
import zhiqiu.app.fileharbor.core.util.SortField
import zhiqiu.app.fileharbor.core.util.SortOrder
import zhiqiu.app.fileharbor.core.util.FileUtils
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.app.fileharbor.ui.component.AppDialog
import zhiqiu.app.fileharbor.ui.component.DialogPrimaryButton
import zhiqiu.app.fileharbor.ui.component.DialogTextButton
import zhiqiu.app.fileharbor.ui.component.DialogTitle
import zhiqiu.app.fileharbor.ui.screen.filelist.DeepSearchState
import zhiqiu.app.fileharbor.core.util.DeepSearchProgress
import zhiqiu.app.fileharbor.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileharbor.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import zhiqiu.app.fileharbor.ui.screen.filelist.PanelState
import zhiqiu.app.fileharbor.ui.util.WindowSizeClass
import zhiqiu.app.fileharbor.ui.util.rememberWindowSizeClass
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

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
fun FileSearchDialog(
    initialQuery: String,
    searchHistory: List<String>,
    isCaseSensitive: Boolean,
    isUseRegex: Boolean = false,
    searchResults: List<FileInfo> = emptyList(),
    searchState: DeepSearchState = DeepSearchState.IDLE,
    searchProgress: DeepSearchProgress? = null,
    searchScopeLabel: String = "",
    isFtpScope: Boolean = false,
    initialScopePath: String = "",
    initialScopeRoot: String? = null,
    onDismiss: () -> Unit,
    onStartSearch: (query: String, caseSensitive: Boolean, useRegex: Boolean, content: String, onlyTextFiles: Boolean, scopeRoot: String?) -> Unit,
    onCancelSearch: () -> Unit,
    onResultClick: (FileInfo) -> Unit,
    onClear: () -> Unit
) {
    var query by remember { mutableStateOf(initialQuery) }
    var caseSensitive by remember { mutableStateOf(isCaseSensitive) }
    var useRegex by remember { mutableStateOf(isUseRegex) }
    var showHistory by remember { mutableStateOf(false) }
    var regexError by remember { mutableStateOf<String?>(null) }
    var contentQuery by remember { mutableStateOf("") }
    var onlyTextFiles by remember { mutableStateOf(true) }
    var showAdvanced by remember { mutableStateOf(false) }
    var scopeRoot by remember { mutableStateOf(initialScopeRoot) }
    var showScopePicker by remember { mutableStateOf(false) }
    val effectiveIsFtpScope = isFtpScope && scopeRoot == null

    val inputFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(200)
        inputFocusRequester.requestFocus()
    }

    val matchCaseLabel = stringResource(Res.string.editor_match_case)
    val regexLabel = stringResource(Res.string.editor_regex)
    val regexInvalid = stringResource(Res.string.editor_regex_invalid)
    val noHistory = stringResource(Res.string.dex_search_history_empty)
    val strAdvanced = stringResource(Res.string.search_advanced)
    val strContentContains = stringResource(Res.string.search_content_contains)
    val strOnlyTextFiles = stringResource(Res.string.search_only_text_files)
    val strScope = stringResource(Res.string.search_scope)
    val strScanProgress = stringResource(Res.string.search_scan_progress)
    val strContentUnsupported = stringResource(Res.string.search_content_unsupported)
    val foundCount = stringResource(Res.string.search_results_count)
    val noResults = stringResource(Res.string.search_no_results)
    val reachedLimit = stringResource(Res.string.search_reached_limit)
    val strStop = stringResource(Res.string.search_stop)
    val strHistory = stringResource(Res.string.dex_search_history)

    AppDialog(
        onDismiss = {
            onCancelSearch()
            onDismiss()
        },
        widthFraction = 0.92f,
        maxWidth = 560.dp,
        title = { DialogTitle(stringResource(Res.string.search_files)) },
        buttons = {
            if (searchState == DeepSearchState.SEARCHING) {
                DialogTextButton(label = strStop, onClick = onCancelSearch)
            } else {
                if (searchResults.isNotEmpty() || searchState == DeepSearchState.DONE) {
                    DialogTextButton(label = stringResource(Res.string.close_search), onClick = onClear)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
                Spacer(modifier = Modifier.width(8.dp))
                DialogPrimaryButton(
                    label = stringResource(Res.string.confirm),
                    onClick = {
                        if (useRegex && query.isNotBlank()) {
                            try {
                                Regex(query)
                                regexError = null
                                onStartSearch(query, caseSensitive, useRegex, contentQuery, onlyTextFiles, scopeRoot)
                            } catch (_: Exception) {
                                regexError = regexInvalid
                            }
                        } else {
                            regexError = null
                            onStartSearch(query, caseSensitive, useRegex, contentQuery, onlyTextFiles, scopeRoot)
                        }
                    },
                    enabled = query.isNotBlank() || contentQuery.isNotBlank()
                )
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // 搜索输入框
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        regexError = null
                    },
                    placeholder = { BasicText(
                        text = stringResource(Res.string.search_files),
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    ) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(inputFocusRequester),
                    isError = regexError != null,
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            tint = OinkTheme.colors.text2
                        )
                    },
                    trailingIcon = {
                        if (query.isNotBlank()) {
                            IconButton(onClick = { query = ""; regexError = null }) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = stringResource(Res.string.close),
                                    tint = OinkTheme.colors.text2
                                )
                            }
                        }
                    }
                )
                Spacer(modifier = Modifier.width(4.dp))
                Box {
                    IconButton(onClick = { showHistory = true }) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = strHistory,
                            tint = OinkTheme.colors.text2
                        )
                    }
                    DropdownMenu(
                        expanded = showHistory,
                        onDismissRequest = { showHistory = false }
                    ) {
                        if (searchHistory.isEmpty()) {
                            DropdownMenuItem(
                                text = {
                                    BasicText(
                                        text = noHistory,
                                        style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
                                    )
                                },
                                onClick = { showHistory = false }
                            )
                        } else {
                            searchHistory.take(10).forEach { historyItem ->
                                DropdownMenuItem(
                                    text = {
                                        BasicText(
                                            text = historyItem,
                                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    onClick = {
                                        query = historyItem
                                        showHistory = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 选项：区分大小写 / 正则（图标开关，对齐文本编辑器搜索框）
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SearchToggleButton(
                    selected = caseSensitive,
                    contentDescription = matchCaseLabel,
                    onClick = { caseSensitive = !caseSensitive }
                ) {
                    BasicText(
                        text = "Aa",
                        style = OinkTheme.textStyles.body.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, lineHeight = 14.sp).copy(color = LocalContentColor.current)
                    )
                }
                SearchToggleButton(
                    selected = useRegex,
                    contentDescription = regexLabel,
                    onClick = {
                        useRegex = !useRegex
                        regexError = null
                    }
                ) {
                    BasicText(
                        text = ".*",
                        style = OinkTheme.textStyles.body.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, lineHeight = 14.sp).copy(color = LocalContentColor.current)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // 状态文本（与输入同行，节省纵向空间）
                when {
                    searchState ==                     DeepSearchState.SEARCHING -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp
                            )
                            val scanned = searchProgress?.scanned ?: 0
                            BasicText(
                                text = strScanProgress.format(scanned, searchResults.size),
                                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                            )
                        }
                        if (searchProgress?.contentUnsupported == true) {
                            BasicText(
                                text = strContentUnsupported,
                                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                            )
                        }
                    }
                    searchState == DeepSearchState.DONE || searchState == DeepSearchState.CANCELLED -> {
                        BasicText(
                            text = if (searchResults.isEmpty()) noResults
                            else foundCount.format(searchResults.size) +
                                if (searchResults.size >= 500) reachedLimit else "",
                            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                        )
                    }
                }
            }

            // 搜索范围：点击可重新选择搜索文件夹（默认跟随当前活动窗口）
            if (searchScopeLabel.isNotBlank() || scopeRoot != null) {
                val displayedScopeLabel = scopeRoot ?: searchScopeLabel
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { showScopePicker = true }
                        .padding(vertical = 4.dp, horizontal = 4.dp)
                ) {
                    Icon(
                        Icons.Default.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = OinkTheme.colors.accent
                    )
                    BasicText(
                        text = "$strScope：$displayedScopeLabel",
                        modifier = Modifier.weight(1f, fill = false),
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (scopeRoot != null) {
                        IconButton(
                            onClick = { scopeRoot = null },
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = stringResource(Res.string.search_scope_change),
                                modifier = Modifier.size(14.dp),
                                tint = OinkTheme.colors.text2
                            )
                        }
                    } else {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = stringResource(Res.string.search_scope_change),
                            modifier = Modifier.size(14.dp),
                            tint = OinkTheme.colors.text2
                        )
                    }
                }
            }

            // 高级搜索（默认折叠）
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(
                        if (showAdvanced) {
                            OinkTheme.colors.well.copy(alpha = 0.55f)
                        } else {
                            OinkTheme.colors.well.copy(alpha = 0.45f)
                        }
                    )
                    .clickable { showAdvanced = !showAdvanced }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    Icons.Filled.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = OinkTheme.colors.accent
                )
                Spacer(modifier = Modifier.width(8.dp))
                BasicText(
                    text = strAdvanced,
                    modifier = Modifier.weight(1f),
                    style = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.text2)
                )
                Icon(
                    imageVector = if (showAdvanced) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = OinkTheme.colors.text2
                )
            }
            if (showAdvanced) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = contentQuery,
                        onValueChange = { contentQuery = it },
                        placeholder = { BasicText(
                            text = strContentContains,
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        ) },
                        singleLine = true,
                        enabled = !effectiveIsFtpScope,
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = OinkTheme.colors.text2
                            )
                        }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = onlyTextFiles, onCheckedChange = { onlyTextFiles = it }, enabled = !effectiveIsFtpScope)
                        BasicText(
                            text = strOnlyTextFiles,
                            style = OinkTheme.textStyles.caption.copy(color = LocalContentColor.current)
                        )
                    }
                    if (effectiveIsFtpScope) {
                        BasicText(
                            text = strContentUnsupported,
                            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                        )
                    }
                }
            }

            if (regexError != null) {
                BasicText(
                    text = regexError ?: regexInvalid,
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.danger)
                )
            }

            if (searchResults.isNotEmpty()) {
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    items(searchResults, key = { it.path }) { file ->
                        SearchResultItem(
                            file = file,
                            onClick = { onResultClick(file) }
                        )
                    }
                }
            }
        }
    }

    if (showScopePicker) {
        SearchScopePickerDialog(
            initialPath = scopeRoot ?: initialScopePath.ifBlank { FileUtils.getExternalStoragePath() },
            onDismiss = { showScopePicker = false },
            onSelect = { path ->
                scopeRoot = path
                showScopePicker = false
            }
        )
    }
}

@Composable
private fun SearchScopePickerDialog(
    initialPath: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    var currentPath by remember { mutableStateOf(initialPath) }
    var entries by remember { mutableStateOf<List<File>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(currentPath) {
        isLoading = true
        entries = withContext(Dispatchers.IO) {
            File(currentPath)
                .listFiles()
                ?.filter { !it.name.startsWith(".") }
                ?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
                ?: emptyList()
        }
        isLoading = false
    }

    AppDialog(
        onDismiss = onDismiss,
        widthFraction = 0.92f,
        maxWidth = 560.dp,
        title = { DialogTitle(stringResource(Res.string.search_scope_picker_title)) },
        buttons = {
            DialogTextButton(
                label = stringResource(Res.string.cancel),
                onClick = onDismiss
            )
            DialogTextButton(
                label = stringResource(Res.string.search_scope_use_this),
                onClick = { onSelect(currentPath) }
            )
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = OinkTheme.colors.well,
                modifier = Modifier.fillMaxWidth()
            ) {
                BasicText(
                    text = currentPath,
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(vertical = 24.dp)
                        .align(Alignment.CenterHorizontally)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    val parent = File(currentPath).parentFile
                    if (parent != null) {
                        item(key = "..") {
                            ScopeEntryRow(
                                name = stringResource(Res.string.directory_picker_go_up),
                                isDirectory = true,
                                onClick = { currentPath = parent.absolutePath }
                            )
                        }
                    }
                    if (entries.isEmpty()) {
                        item(key = "empty") {
                            BasicText(
                                text = stringResource(Res.string.search_scope_empty),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2, textAlign = TextAlign.Center)
                            )
                        }
                    } else {
                        items(entries, key = { it.absolutePath }) { f ->
                            ScopeEntryRow(
                                name = f.name,
                                isDirectory = f.isDirectory,
                                onClick = { if (f.isDirectory) currentPath = f.absolutePath }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScopeEntryRow(
    name: String,
    isDirectory: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isDirectory) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 10.dp, horizontal = 12.dp)
    ) {
        Icon(
            imageVector = if (isDirectory) Icons.Default.Folder else Icons.Default.Description,
            contentDescription = null,
            tint = if (isDirectory) OinkTheme.colors.accent
            else OinkTheme.colors.text2,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        BasicText(
            text = name,
            modifier = Modifier.weight(1f),
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SearchToggleButton(
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val containerColor =
        if (selected) OinkTheme.colors.accentSoft
        else OinkTheme.colors.raised
    val contentColor =
        if (selected) OinkTheme.colors.accentText
        else OinkTheme.colors.text2
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(32.dp),
        colors = IconButtonDefaults.iconButtonColors(containerColor = containerColor),
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Box(contentAlignment = Alignment.Center, content = { content() })
        }
    }
}

@Composable
private fun SearchResultItem(
    file: FileInfo,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (file.isDirectory) Icons.Default.Folder else Icons.Default.Description,
            contentDescription = null,
            tint = if (file.isDirectory) OinkTheme.colors.accent
            else OinkTheme.colors.text2,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = file.name,
                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            BasicText(
                text = file.path,
                style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
