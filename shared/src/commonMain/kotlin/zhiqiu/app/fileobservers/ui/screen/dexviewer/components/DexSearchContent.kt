package zhiqiu.app.fileobservers.ui.screen.dexviewer.components

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.confirm
import fileobserverskm.shared.generated.resources.dex_search_button
import fileobserverskm.shared.generated.resources.dex_search_case_sensitive
import fileobserverskm.shared.generated.resources.dex_search_history
import fileobserverskm.shared.generated.resources.dex_search_history_empty
import fileobserverskm.shared.generated.resources.dex_search_input_label
import fileobserverskm.shared.generated.resources.dex_search_invalid_regex
import fileobserverskm.shared.generated.resources.dex_search_no_results
import fileobserverskm.shared.generated.resources.dex_search_options
import fileobserverskm.shared.generated.resources.dex_search_path_count
import fileobserverskm.shared.generated.resources.dex_search_path_label
import fileobserverskm.shared.generated.resources.dex_search_regex
import fileobserverskm.shared.generated.resources.dex_search_result_count
import fileobserverskm.shared.generated.resources.dex_search_filter_title
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.core.util.DexClassInfo
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.DialogCheckboxRow
import zhiqiu.app.fileobservers.ui.component.DialogPrimaryButton
import zhiqiu.app.fileobservers.ui.component.DialogTextButton
import zhiqiu.app.fileobservers.ui.component.DialogTitle
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexSearchResult
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexSearchType

@Composable
fun DexSearchContent(
    searchQuery: String,
    searchResults: List<DexSearchResult>,
    selectedSearchTypes: Set<DexSearchType>,
    selectedDexFiles: Set<String>,
    dexFileList: List<String>,
    searchHistory: List<String>,
    isCaseSensitive: Boolean,
    isUseRegex: Boolean,
    onQueryChanged: (String) -> Unit,
    onSearch: (String, Set<DexSearchType>, Boolean, Boolean) -> Unit,
    onToggleSearchType: (DexSearchType) -> Unit,
    onToggleDexFileSelection: (String) -> Unit,
    onSetCaseSensitive: (Boolean) -> Unit,
    onSetUseRegex: (Boolean) -> Unit,
    onAddSearchHistory: (String) -> Unit,
    onClassSelected: (DexClassInfo) -> Unit
) {
    var showSearchDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = { showSearchDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        ) {
            Icon(
                Icons.Default.Search,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(Res.string.dex_search_button),
                style = MaterialTheme.typography.bodyLarge
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (searchResults.isNotEmpty() || (searchQuery.isNotBlank() && searchResults.isEmpty())) {
            Text(
                text = if (searchResults.isEmpty()) {
                    stringResource(Res.string.dex_search_no_results)
                } else {
                    stringResource(Res.string.dex_search_result_count, searchResults.size)
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            )
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            itemsIndexed(searchResults) { index, result ->
                SearchResultRow(
                    result = result,
                    onClick = { onClassSelected(result.classInfo) }
                )
            }
        }
    }

    if (showSearchDialog) {
        SearchDialog(
            initialQuery = searchQuery,
            selectedTypes = selectedSearchTypes,
            selectedDexFiles = selectedDexFiles,
            dexFileList = dexFileList,
            searchHistory = searchHistory,
            isCaseSensitive = isCaseSensitive,
            isUseRegex = isUseRegex,
            onToggleDexFileSelection = onToggleDexFileSelection,
            onDismiss = { showSearchDialog = false },
            onConfirm = { query, types, caseSensitive, useRegex ->
                onQueryChanged(query)
                onAddSearchHistory(query)
                onSearch(query, types, caseSensitive, useRegex)
                showSearchDialog = false
            }
        )
    }
}

@Composable
private fun SearchDialog(
    initialQuery: String,
    selectedTypes: Set<DexSearchType>,
    selectedDexFiles: Set<String>,
    dexFileList: List<String>,
    searchHistory: List<String>,
    isCaseSensitive: Boolean,
    isUseRegex: Boolean,
    onToggleDexFileSelection: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (query: String, types: Set<DexSearchType>, caseSensitive: Boolean, useRegex: Boolean) -> Unit
) {
    var query by remember { mutableStateOf(initialQuery) }
    var pendingTypes by remember { mutableStateOf(selectedTypes) }
    var pendingCaseSensitive by remember { mutableStateOf(isCaseSensitive) }
    var pendingUseRegex by remember { mutableStateOf(isUseRegex) }
    var showHistory by remember { mutableStateOf(false) }
    var showPathSelection by remember { mutableStateOf(false) }
    var regexError by remember { mutableStateOf<String?>(null) }
    val invalidRegexText = stringResource(Res.string.dex_search_invalid_regex)

    // Path selection dialog
    if (showPathSelection) {
        AppDialog(
            onDismiss = { showPathSelection = false },
            title = { DialogTitle(stringResource(Res.string.dex_search_path_label)) },
            buttons = {
                DialogTextButton(
                    label = stringResource(Res.string.confirm),
                    onClick = { showPathSelection = false }
                )
            }
        ) {
            LazyColumn(modifier = Modifier.height(250.dp)) {
                items(dexFileList) { path ->
                    val fileName = path.substringAfterLast('/')
                        .substringAfterLast('\\')
                    val isSelected = path in selectedDexFiles
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleDexFileSelection(path) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = { onToggleDexFileSelection(path) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = fileName,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.dex_search_filter_title)) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            DialogPrimaryButton(
                label = stringResource(Res.string.confirm),
                onClick = {
                    if (pendingUseRegex && query.isNotBlank()) {
                        try {
                            Regex(query)
                            regexError = null
                            onConfirm(query, pendingTypes, pendingCaseSensitive, pendingUseRegex)
                        } catch (e: Exception) {
                            regexError = invalidRegexText
                        }
                    } else {
                        regexError = null
                        onConfirm(query, pendingTypes, pendingCaseSensitive, pendingUseRegex)
                    }
                },
                enabled = query.isNotBlank() && pendingTypes.isNotEmpty()
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Search query input + history button
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        regexError = null
                    },
                    label = { Text(stringResource(Res.string.dex_search_input_label)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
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
                            contentDescription = stringResource(Res.string.dex_search_history),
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
                                        stringResource(Res.string.dex_search_history_empty),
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

            // Regex error
            if (regexError != null) {
                Text(
                    text = regexError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // Search path
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showPathSelection = true }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.FolderOpen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.dex_search_path_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(Res.string.dex_search_path_count, selectedDexFiles.size),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }

            HorizontalDivider()

            // Search types
            Text(
                text = stringResource(Res.string.dex_search_filter_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            DexSearchType.entries.forEach { type ->
                DialogCheckboxRow(
                    checked = type in pendingTypes,
                    onCheckedChange = { checked ->
                        pendingTypes = if (checked) {
                            pendingTypes + type
                        } else {
                            if (pendingTypes.size > 1) pendingTypes - type else pendingTypes
                        }
                    },
                    label = type.label
                )
            }

            HorizontalDivider()

            // Options
            Text(
                text = stringResource(Res.string.dex_search_options),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            DialogCheckboxRow(
                checked = pendingCaseSensitive,
                onCheckedChange = { pendingCaseSensitive = it },
                label = stringResource(Res.string.dex_search_case_sensitive)
            )
            DialogCheckboxRow(
                checked = pendingUseRegex,
                onCheckedChange = { pendingUseRegex = it },
                label = stringResource(Res.string.dex_search_regex)
            )
        }
    }
}

@Composable
private fun SearchResultRow(
    result: DexSearchResult,
    onClick: () -> Unit
) {
    val packageName = result.classInfo.fullName
        .removePrefix("L")
        .removeSuffix(";")
        .replace('/', '.')
        .substringBeforeLast('.', missingDelimiterValue = "")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val icon = when (result.matchType) {
            DexSearchType.CLASS -> Icons.Default.Description
            DexSearchType.PACKAGE -> Icons.Default.Folder
            DexSearchType.METHOD -> Icons.Default.Description
            DexSearchType.FIELD -> Icons.Default.Description
        }
        val iconTint = when (result.matchType) {
            DexSearchType.CLASS -> MaterialTheme.colorScheme.primary
            DexSearchType.PACKAGE -> MaterialTheme.colorScheme.tertiary
            DexSearchType.METHOD -> MaterialTheme.colorScheme.secondary
            DexSearchType.FIELD -> MaterialTheme.colorScheme.error
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${result.classInfo.name}.class",
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium
            )

            if (packageName.isNotBlank()) {
                Text(
                    text = packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (result.matchDetail.isNotBlank() && result.matchType != DexSearchType.CLASS) {
                val detailPrefix = when (result.matchType) {
                    DexSearchType.METHOD -> "method: "
                    DexSearchType.FIELD -> "field: "
                    DexSearchType.PACKAGE -> "package: "
                    else -> ""
                }
                Text(
                    text = "$detailPrefix${result.matchDetail}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val dexName = result.classInfo.dexPath
                .substringAfterLast('/', missingDelimiterValue = "")
                .substringAfterLast('\\', missingDelimiterValue = "")
            if (dexName.isNotBlank()) {
                Text(
                    text = dexName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
