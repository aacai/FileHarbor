package zhiqiu.app.fileobservers.ui.screen.filelist.components

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.close_search
import fileobserverskm.shared.generated.resources.confirm
import fileobserverskm.shared.generated.resources.search_files
import fileobserverskm.shared.generated.resources.sort_by_name
import fileobserverskm.shared.generated.resources.sort_by_size
import fileobserverskm.shared.generated.resources.sort_by_time
import fileobserverskm.shared.generated.resources.file_manager
import fileobserverskm.shared.generated.resources.menu
import fileobserverskm.shared.generated.resources.parent_dir
import fileobserverskm.shared.generated.resources.search
import fileobserverskm.shared.generated.resources.sort
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.core.util.SortConfig
import zhiqiu.app.fileobservers.core.util.SortField
import zhiqiu.app.fileobservers.core.util.SortOrder
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.DialogCheckboxRow
import zhiqiu.app.fileobservers.ui.component.DialogPrimaryButton
import zhiqiu.app.fileobservers.ui.component.DialogTextButton
import zhiqiu.app.fileobservers.ui.component.DialogTitle
import zhiqiu.app.fileobservers.ui.screen.filelist.DeepSearchState
import zhiqiu.app.fileobservers.ui.screen.filelist.PanelState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileListTopBar(
    panelState: PanelState,
    onMenuClick: () -> Unit,
    onNavigateUp: () -> Unit,
    onSearchClick: () -> Unit,
    onSort: (SortConfig) -> Unit,
    sortConfig: SortConfig,
    onScanQrClick: () -> Unit = {}
) {
    var isSortExpanded by remember { mutableStateOf(false) }
    val strFileManager = stringResource(Res.string.file_manager)
    val strMenu = stringResource(Res.string.menu)
    val strParentDir = stringResource(Res.string.parent_dir)
    val strSearch = stringResource(Res.string.search)
    val strSort = stringResource(Res.string.sort)

    TopAppBar(
        title = {
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = panelState.path.ifBlank { strFileManager },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = onMenuClick) {
                Icon(Icons.Default.Menu, contentDescription = strMenu)
            }
        },
        actions = {
            LazyRow(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                modifier = Modifier.padding(end = 4.dp)
            ) {
                item(key = "navigate_up") {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strParentDir)
                    }
                }
                item {
                    Spacer(modifier = Modifier.width(12.dp))
                }
                item(key = "search") {
                    IconButton(onClick = onSearchClick) {
                        Icon(Icons.Default.Search, contentDescription = strSearch)
                    }
                }
                item(key = "sort") {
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
                        DropdownMenu(
                            expanded = isSortExpanded,
                            onDismissRequest = { isSortExpanded = false }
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
                }
                item(key = "scan_qr") {
                    IconButton(onClick = onScanQrClick) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR")
                    }
                }
            }
        }
    )
}

@Composable
fun FileSearchDialog(
    initialQuery: String,
    searchHistory: List<String>,
    isCaseSensitive: Boolean,
    isUseRegex: Boolean = false,
    searchResults: List<FileInfo> = emptyList(),
    searchState: DeepSearchState = DeepSearchState.IDLE,
    onDismiss: () -> Unit,
    onStartSearch: (query: String, caseSensitive: Boolean, useRegex: Boolean) -> Unit,
    onCancelSearch: () -> Unit,
    onResultClick: (FileInfo) -> Unit,
    onClear: () -> Unit
) {
    var query by remember { mutableStateOf(initialQuery) }
    var caseSensitive by remember { mutableStateOf(isCaseSensitive) }
    var useRegex by remember { mutableStateOf(isUseRegex) }
    var showHistory by remember { mutableStateOf(false) }
    var regexError by remember { mutableStateOf<String?>(null) }

    val strSearchFiles = stringResource(Res.string.search_files)
    val strCancel = stringResource(Res.string.cancel)
    val strConfirm = stringResource(Res.string.confirm)

    AppDialog(
        onDismiss = {
            onCancelSearch()
            onDismiss()
        },
        title = { DialogTitle(strSearchFiles) },
        buttons = {
            if (searchState == DeepSearchState.SEARCHING) {
                DialogTextButton(label = "停止", onClick = onCancelSearch)
            } else {
                if (searchResults.isNotEmpty() || searchState == DeepSearchState.DONE) {
                    DialogTextButton(label = stringResource(Res.string.close_search), onClick = onClear)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                DialogTextButton(label = strCancel, onClick = onDismiss)
                Spacer(modifier = Modifier.width(8.dp))
                DialogPrimaryButton(
                    label = strConfirm,
                    onClick = {
                        if (useRegex && query.isNotBlank()) {
                            try {
                                Regex(query)
                                regexError = null
                                onStartSearch(query, caseSensitive, useRegex)
                            } catch (_: Exception) {
                                regexError = "正则表达式不合法"
                            }
                        } else {
                            regexError = null
                            onStartSearch(query, caseSensitive, useRegex)
                        }
                    },
                    enabled = query.isNotBlank()
                )
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        regexError = null
                    },
                    label = { Text(strSearchFiles) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    isError = regexError != null,
                    trailingIcon = {
                        if (query.isNotBlank()) {
                            TextButton(onClick = { query = "" }) {
                                Text("✕")
                            }
                        }
                    }
                )
                Spacer(modifier = Modifier.width(4.dp))
                Box {
                    IconButton(onClick = { showHistory = true }) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = "搜索历史",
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
                                        "暂无搜索记录",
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

            if (regexError != null) {
                Text(
                    text = regexError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    DialogCheckboxRow(
                        checked = caseSensitive,
                        onCheckedChange = { caseSensitive = it },
                        label = "区分大小写"
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    DialogCheckboxRow(
                        checked = useRegex,
                        onCheckedChange = {
                            useRegex = it
                            regexError = null
                        },
                        label = "正则表达式"
                    )
                }
            }

            // Search progress and results
            if (searchState == DeepSearchState.SEARCHING) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "正在搜索… 已找到 ${searchResults.size} 项",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (searchState == DeepSearchState.DONE || searchState == DeepSearchState.CANCELLED) {
                Text(
                    text = if (searchResults.isEmpty()) "未找到匹配文件"
                    else "共找到 ${searchResults.size} 项${if (searchResults.size >= 500) "（已达上限）" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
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

    DropdownMenuItem(
        text = { Text(strName) },
        onClick = {
            val newOrder = if (currentConfig.field == SortField.NAME) {
                if (currentConfig.order == SortOrder.ASCENDING) SortOrder.DESCENDING else SortOrder.ASCENDING
            } else SortOrder.ASCENDING
            onSortChange(SortConfig(SortField.NAME, newOrder))
        },
        trailingIcon = { SortIndicator(currentConfig, SortField.NAME) }
    )
    DropdownMenuItem(
        text = { Text(strSize) },
        onClick = {
            val newOrder = if (currentConfig.field == SortField.SIZE) {
                if (currentConfig.order == SortOrder.ASCENDING) SortOrder.DESCENDING else SortOrder.ASCENDING
            } else SortOrder.ASCENDING
            onSortChange(SortConfig(SortField.SIZE, newOrder))
        },
        trailingIcon = { SortIndicator(currentConfig, SortField.SIZE) }
    )
    DropdownMenuItem(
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
