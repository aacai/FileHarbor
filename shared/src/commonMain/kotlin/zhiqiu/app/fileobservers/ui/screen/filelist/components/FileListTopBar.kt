package zhiqiu.app.fileobservers.ui.screen.filelist.components

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.action_ai
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.close
import fileobserverskm.shared.generated.resources.close_search
import fileobserverskm.shared.generated.resources.confirm
import fileobserverskm.shared.generated.resources.copy_absolute_path
import fileobserverskm.shared.generated.resources.dex_search_history
import fileobserverskm.shared.generated.resources.dex_search_history_empty
import fileobserverskm.shared.generated.resources.directory_picker_go_up
import fileobserverskm.shared.generated.resources.editor_match_case
import fileobserverskm.shared.generated.resources.editor_regex
import fileobserverskm.shared.generated.resources.editor_regex_invalid
import fileobserverskm.shared.generated.resources.file_manager
import fileobserverskm.shared.generated.resources.menu
import fileobserverskm.shared.generated.resources.more
import fileobserverskm.shared.generated.resources.open_terminal_here
import zhiqiu.app.fileobservers.core.util.FtpPathUtils
import zhiqiu.app.fileobservers.getPlatform
import fileobserverskm.shared.generated.resources.search
import fileobserverskm.shared.generated.resources.search_files
import fileobserverskm.shared.generated.resources.search_no_results
import fileobserverskm.shared.generated.resources.search_reached_limit
import fileobserverskm.shared.generated.resources.search_results_count
import fileobserverskm.shared.generated.resources.search_advanced
import fileobserverskm.shared.generated.resources.search_content_contains
import fileobserverskm.shared.generated.resources.search_content_unsupported
import fileobserverskm.shared.generated.resources.search_only_text_files
import fileobserverskm.shared.generated.resources.search_scan_progress
import fileobserverskm.shared.generated.resources.search_scope
import fileobserverskm.shared.generated.resources.search_scope_change
import fileobserverskm.shared.generated.resources.search_scope_empty
import fileobserverskm.shared.generated.resources.search_scope_picker_title
import fileobserverskm.shared.generated.resources.search_scope_use_this
import fileobserverskm.shared.generated.resources.search_searching_progress
import fileobserverskm.shared.generated.resources.search_stop
import fileobserverskm.shared.generated.resources.sort
import fileobserverskm.shared.generated.resources.sort_by_name
import fileobserverskm.shared.generated.resources.sort_by_size
import fileobserverskm.shared.generated.resources.sort_by_time
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Checkbox
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import zhiqiu.app.fileobservers.core.util.SortConfig
import zhiqiu.app.fileobservers.core.util.SortField
import zhiqiu.app.fileobservers.core.util.SortOrder
import zhiqiu.app.fileobservers.core.util.FileUtils
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.DialogPrimaryButton
import zhiqiu.app.fileobservers.ui.component.DialogTextButton
import zhiqiu.app.fileobservers.ui.component.DialogTitle
import zhiqiu.app.fileobservers.ui.screen.filelist.DeepSearchState
import zhiqiu.app.fileobservers.core.util.DeepSearchProgress
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import zhiqiu.app.fileobservers.ui.screen.filelist.PanelState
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
    onBreadcrumbClick: (String) -> Unit = {},
    onBreadcrumbLongPress: (String) -> Unit = {},
    onOpenTerminal: () -> Unit = {},
    onCopyAbsolutePath: () -> Unit = {},
) {
    var isSortExpanded by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    val isDesktop = !getPlatform().name.startsWith("Android")
    val strFileManager = stringResource(Res.string.file_manager)
    val strMenu = stringResource(Res.string.menu)
    val strSearch = stringResource(Res.string.search)
    val strSort = stringResource(Res.string.sort)
    val strMore = stringResource(Res.string.more)
    val strOpenTerminal = stringResource(Res.string.open_terminal_here)
    val strCopyAbsolutePath = stringResource(Res.string.copy_absolute_path)

    Column(modifier = Modifier.fillMaxWidth()) {
        TopAppBar(
            title = {
                Text(
                    text = strFileManager,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            navigationIcon = {
                IconButton(onClick = onMenuClick) {
                    Icon(Icons.Default.Menu, contentDescription = strMenu)
                }
            },
            actions = {
                IconButton(onClick = onSearchClick) {
                    Icon(Icons.Default.Search, contentDescription = strSearch)
                }
                Box {
                    IconButton(onClick = { isSortExpanded = !isSortExpanded }) {
                        Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = strSort)
                    }
                    // 当前排序指示器
                    if (sortConfig.field != SortField.NAME || sortConfig.order != SortOrder.ASCENDING) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                                .size(6.dp)
                                .background(
                                    MaterialTheme.colorScheme.primary,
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
                if (isDesktop) {
                    Box {
                        IconButton(onClick = { showMoreMenu = !showMoreMenu }) {
                            Icon(Icons.Default.MoreVert, contentDescription = strMore)
                        }
                        LiquidGlassDropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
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
                                enabled = !FtpPathUtils.isFtpPath(panelState.path),
                                onClick = {
                                    onOpenTerminal()
                                    showMoreMenu = false
                                }
                            )
                        }
                    }
                }
            },
        )
        if (panelState.path.isNotBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                PathBreadcrumb(
                    path = panelState.path,
                    onSegmentClick = onBreadcrumbClick,
                    onSegmentLongPress = onBreadcrumbLongPress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            )
        }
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
                    placeholder = { Text(stringResource(Res.string.search_files)) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(inputFocusRequester),
                    isError = regexError != null,
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (query.isNotBlank()) {
                            IconButton(onClick = { query = ""; regexError = null }) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = stringResource(Res.string.close),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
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
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = showHistory,
                        onDismissRequest = { showHistory = false }
                    ) {
                        if (searchHistory.isEmpty()) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        noHistory,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                onClick = { showHistory = false }
                            )
                        } else {
                            searchHistory.take(10).forEach { historyItem ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = historyItem,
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
                    Text(
                        "Aa",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        lineHeight = 14.sp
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
                    Text(
                        ".*",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 14.sp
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
                            Text(
                                text = strScanProgress.format(scanned, searchResults.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (searchProgress?.contentUnsupported == true) {
                            Text(
                                text = strContentUnsupported,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    searchState == DeepSearchState.DONE || searchState == DeepSearchState.CANCELLED -> {
                        Text(
                            text = if (searchResults.isEmpty()) noResults
                            else foundCount.format(searchResults.size) +
                                if (searchResults.size >= 500) reachedLimit else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "$strScope：$displayedScopeLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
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
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = stringResource(Res.string.search_scope_change),
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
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
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        }
                    )
                    .clickable { showAdvanced = !showAdvanced }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    Icons.Filled.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strAdvanced,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (showAdvanced) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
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
                        placeholder = { Text(strContentContains) },
                        singleLine = true,
                        enabled = !effectiveIsFtpScope,
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = onlyTextFiles, onCheckedChange = { onlyTextFiles = it }, enabled = !effectiveIsFtpScope)
                        Text(strOnlyTextFiles, style = MaterialTheme.typography.bodySmall)
                    }
                    if (effectiveIsFtpScope) {
                        Text(
                            text = strContentUnsupported,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (regexError != null) {
                Text(
                    text = regexError ?: regexInvalid,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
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
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = currentPath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp).fillMaxWidth()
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
                            Text(
                                text = stringResource(Res.string.search_scope_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp)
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
            tint = if (isDirectory) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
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
        if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHigh
    val contentColor =
        if (selected) MaterialTheme.colorScheme.onPrimaryContainer
        else MaterialTheme.colorScheme.onSurfaceVariant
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
            tint = if (file.isDirectory) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = file.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = file.path,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        text = { Text(strName) },
        onClick = {
            val newOrder = if (currentConfig.field == SortField.NAME) {
                if (currentConfig.order == SortOrder.ASCENDING) SortOrder.DESCENDING else SortOrder.ASCENDING
            } else SortOrder.ASCENDING
            onSortChange(SortConfig(SortField.NAME, newOrder))
        },
        trailingIcon = { SortIndicator(currentConfig, SortField.NAME) }
    )
    LiquidGlassDropdownMenuItem(
        text = { Text(strSize) },
        onClick = {
            val newOrder = if (currentConfig.field == SortField.SIZE) {
                if (currentConfig.order == SortOrder.ASCENDING) SortOrder.DESCENDING else SortOrder.ASCENDING
            } else SortOrder.ASCENDING
            onSortChange(SortConfig(SortField.SIZE, newOrder))
        },
        trailingIcon = { SortIndicator(currentConfig, SortField.SIZE) }
    )
    LiquidGlassDropdownMenuItem(
        text = { Text(strTime) },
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
        Text(arrow, style = MaterialTheme.typography.bodySmall)
    }
}
