package zhiqiu.app.fileobservers.ui.screen.dexviewer.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.confirm
import fileobserverskm.shared.generated.resources.dex_search_button
import fileobserverskm.shared.generated.resources.dex_search_case_sensitive
import fileobserverskm.shared.generated.resources.dex_search_code_prefix
import fileobserverskm.shared.generated.resources.dex_search_field_prefix
import fileobserverskm.shared.generated.resources.dex_search_filter_title
import fileobserverskm.shared.generated.resources.dex_search_history
import fileobserverskm.shared.generated.resources.dex_search_history_empty
import fileobserverskm.shared.generated.resources.dex_search_input_label
import fileobserverskm.shared.generated.resources.dex_search_integer_prefix
import fileobserverskm.shared.generated.resources.dex_search_invalid_regex
import fileobserverskm.shared.generated.resources.dex_search_method_prefix
import fileobserverskm.shared.generated.resources.dex_search_no_results
import fileobserverskm.shared.generated.resources.dex_search_path_dialog_title
import fileobserverskm.shared.generated.resources.dex_search_path_label
import fileobserverskm.shared.generated.resources.dex_search_regex
import fileobserverskm.shared.generated.resources.dex_search_result_count
import fileobserverskm.shared.generated.resources.dex_search_scope_label
import fileobserverskm.shared.generated.resources.dex_search_type_all
import fileobserverskm.shared.generated.resources.dex_search_type_code
import fileobserverskm.shared.generated.resources.dex_search_type_field
import fileobserverskm.shared.generated.resources.dex_search_type_integer
import fileobserverskm.shared.generated.resources.dex_search_type_method
import fileobserverskm.shared.generated.resources.deselect_all
import fileobserverskm.shared.generated.resources.select_all
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.FolderOpen
import zhiqiu.app.fileobservers.ui.m3.Button
import zhiqiu.app.fileobservers.ui.m3.ButtonDefaults
import zhiqiu.app.fileobservers.ui.m3.Checkbox
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.OutlinedButton
import zhiqiu.app.fileobservers.ui.m3.OutlinedTextField
import zhiqiu.app.fileobservers.ui.m3.TextButton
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
import zhiqiu.app.fileobservers.core.util.DexPackageNode
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.DialogCheckboxRow
import zhiqiu.app.fileobservers.ui.component.DialogPrimaryButton
import zhiqiu.app.fileobservers.ui.component.DialogTextButton
import zhiqiu.app.fileobservers.ui.component.DialogTitle
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexSearchResult
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexSearchType
import zhiqiu.app.fileobservers.ui.screen.dexviewer.PackageSelectionState

@Composable
private fun DexSearchType.label(): String = when (this) {
    DexSearchType.CODE -> stringResource(Res.string.dex_search_type_code)
    DexSearchType.METHOD -> stringResource(Res.string.dex_search_type_method)
    DexSearchType.FIELD -> stringResource(Res.string.dex_search_type_field)
    DexSearchType.INTEGER -> stringResource(Res.string.dex_search_type_integer)
}

@Composable
private fun formatSearchScope(types: Set<DexSearchType>): String {
    if (types.size == DexSearchType.entries.size) {
        return stringResource(Res.string.dex_search_type_all)
    }
    val labels = buildList {
        for (type in DexSearchType.entries) {
            if (type in types) {
                add(
                    when (type) {
                        DexSearchType.CODE -> stringResource(Res.string.dex_search_type_code)
                        DexSearchType.METHOD -> stringResource(Res.string.dex_search_type_method)
                        DexSearchType.FIELD -> stringResource(Res.string.dex_search_type_field)
                        DexSearchType.INTEGER -> stringResource(Res.string.dex_search_type_integer)
                    }
                )
            }
        }
    }
    return labels.joinToString(", ")
}

@Composable
fun DexSearchContent(
    searchQuery: String,
    searchResults: List<DexSearchResult>,
    selectedSearchTypes: Set<DexSearchType>,
    packageTree: DexPackageNode?,
    selectedSearchPackages: Set<String>,
    searchHistory: List<String>,
    isCaseSensitive: Boolean,
    isUseRegex: Boolean,
    onQueryChanged: (String) -> Unit,
    onSearch: (String, Set<DexSearchType>, Boolean, Boolean) -> Unit,
    onSearchPackagesChanged: (Set<String>) -> Unit,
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
                containerColor = OinkTheme.colors.well,
                contentColor = OinkTheme.colors.text
            )
        ) {
            Icon(
                Icons.Default.Search,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            BasicText(
                text = stringResource(Res.string.dex_search_button),
                style = OinkTheme.textStyles.bodyLarge.copy(color = LocalContentColor.current)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (searchResults.isNotEmpty() || (searchQuery.isNotBlank() && searchResults.isEmpty())) {
            BasicText(
                text = if (searchResults.isEmpty()) {
                    stringResource(Res.string.dex_search_no_results)
                } else {
                    stringResource(Res.string.dex_search_result_count, searchResults.size)
                },
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
            )
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            itemsIndexed(searchResults) { _, result ->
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
            packageTree = packageTree,
            selectedSearchPackages = selectedSearchPackages,
            searchHistory = searchHistory,
            isCaseSensitive = isCaseSensitive,
            isUseRegex = isUseRegex,
            onDismiss = { showSearchDialog = false },
            onSearchPackagesChanged = onSearchPackagesChanged,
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
    packageTree: DexPackageNode?,
    selectedSearchPackages: Set<String>,
    searchHistory: List<String>,
    isCaseSensitive: Boolean,
    isUseRegex: Boolean,
    onSearchPackagesChanged: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (query: String, types: Set<DexSearchType>, caseSensitive: Boolean, useRegex: Boolean) -> Unit
) {
    var query by remember { mutableStateOf(initialQuery) }
    var pendingTypes by remember { mutableStateOf(selectedTypes) }
    var pendingCaseSensitive by remember { mutableStateOf(isCaseSensitive) }
    var pendingUseRegex by remember { mutableStateOf(isUseRegex) }
    var pendingPackages by remember { mutableStateOf(selectedSearchPackages) }
    var showHistory by remember { mutableStateOf(false) }
    var showPathSelection by remember { mutableStateOf(false) }
    var showScopeMenu by remember { mutableStateOf(false) }
    var regexError by remember { mutableStateOf<String?>(null) }
    val invalidRegexText = stringResource(Res.string.dex_search_invalid_regex)
    val scopeSummary = formatSearchScope(pendingTypes)

    if (showPathSelection && packageTree != null) {
        SearchPackagePathDialog(
            packageTree = packageTree,
            selectedPackages = pendingPackages,
            onPackagesChanged = { pendingPackages = it },
            onDismiss = { showPathSelection = false },
            onConfirm = {
                onSearchPackagesChanged(pendingPackages)
                showPathSelection = false
            }
        )
        return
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
                            onSearchPackagesChanged(pendingPackages)
                            onConfirm(query, pendingTypes, pendingCaseSensitive, pendingUseRegex)
                        } catch (e: Exception) {
                            regexError = invalidRegexText
                        }
                    } else {
                        regexError = null
                        onSearchPackagesChanged(pendingPackages)
                        onConfirm(query, pendingTypes, pendingCaseSensitive, pendingUseRegex)
                    }
                },
                enabled = query.isNotBlank() && pendingTypes.isNotEmpty() && pendingPackages.isNotEmpty()
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        regexError = null
                    },
                    label = { BasicText(
                        text = stringResource(Res.string.dex_search_input_label),
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    ) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    trailingIcon = {
                        if (query.isNotBlank()) {
                            TextButton(onClick = { query = "" }) {
                                BasicText(
                                    text = "✕",
                                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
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
                            contentDescription = stringResource(Res.string.dex_search_history),
                            tint = OinkTheme.colors.text2
                        )
                    }
                    LiquidGlassDropdownMenu(
                        expanded = showHistory,
                        onDismissRequest = { showHistory = false }
                    ) {
                        if (searchHistory.isEmpty()) {
                            LiquidGlassDropdownMenuItem(
                                text = {
                                    BasicText(
                                        text = stringResource(Res.string.dex_search_history_empty),
                                        style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
                                    )
                                },
                                onClick = { showHistory = false }
                            )
                        } else {
                            searchHistory.take(10).forEach { historyItem ->
                                LiquidGlassDropdownMenuItem(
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

            if (regexError != null) {
                BasicText(
                    text = regexError!!,
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.danger)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = packageTree != null) { showPathSelection = true }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.FolderOpen,
                    contentDescription = null,
                    tint = OinkTheme.colors.accent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                BasicText(
                    text = stringResource(Res.string.dex_search_path_label),
                    style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
                )
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = scopeSummary,
                    onValueChange = {},
                    readOnly = true,
                    label = { BasicText(
                        text = stringResource(Res.string.dex_search_scope_label),
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    ) },
                    trailingIcon = {
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showScopeMenu = true },
                    enabled = false
                )
                LiquidGlassDropdownMenu(
                    expanded = showScopeMenu,
                    onDismissRequest = { showScopeMenu = false }
                ) {
                    DexSearchType.entries.forEach { type ->
                        val checked = type in pendingTypes
                        LiquidGlassDropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(checked = checked, onCheckedChange = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    BasicText(
                                        text = type.label(),
                                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                                    )
                                }
                            },
                            onClick = {
                                pendingTypes = if (checked) {
                                    if (pendingTypes.size > 1) pendingTypes - type else pendingTypes
                                } else {
                                    pendingTypes + type
                                }
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    DialogCheckboxRow(
                        checked = pendingCaseSensitive,
                        onCheckedChange = { pendingCaseSensitive = it },
                        label = stringResource(Res.string.dex_search_case_sensitive)
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    DialogCheckboxRow(
                        checked = pendingUseRegex,
                        onCheckedChange = { pendingUseRegex = it },
                        label = stringResource(Res.string.dex_search_regex)
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchPackagePathDialog(
    packageTree: DexPackageNode,
    selectedPackages: Set<String>,
    onPackagesChanged: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    var expandedPaths by remember { mutableStateOf(emptySet<String>()) }
    var pendingPackages by remember(selectedPackages) { mutableStateOf(selectedPackages) }

    fun isPathCoveredBySelectedPackage(path: String): Boolean {
        return pendingPackages.any { pkg -> path == pkg || path.startsWith("$pkg.") }
    }

    val flatItems = remember(packageTree, expandedPaths) {
        buildFlatList(packageTree, expandedPaths, "")
    }

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.dex_search_path_dialog_title)) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            DialogPrimaryButton(
                label = stringResource(Res.string.confirm),
                onClick = {
                    onPackagesChanged(pendingPackages)
                    onConfirm()
                },
                enabled = pendingPackages.isNotEmpty()
            )
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            OutlinedButton(
                onClick = {
                    val allPackages = mutableListOf<String>()
                    collectAllPackagePaths(packageTree, "", allPackages)
                    pendingPackages = if (pendingPackages.isEmpty()) allPackages.toSet() else emptySet()
                }
            ) {
                BasicText(
                    text = if (pendingPackages.isEmpty()) stringResource(Res.string.select_all)
                    else stringResource(Res.string.deselect_all),
                    style = OinkTheme.textStyles.micro.copy(color = LocalContentColor.current)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState())
        ) {
            flatItems.forEach { item ->
                if (item is FlatTreeItem.PackageNode) {
                    PackageRow(
                        depth = item.depth,
                        childCount = item.childCount,
                        expanded = item.path in expandedPaths,
                        displayName = item.displayName,
                        isSelectionMode = true,
                        selectionState = if (item.path in pendingPackages || isPathCoveredBySelectedPackage(item.path)) {
                            PackageSelectionState.ALL
                        } else {
                            PackageSelectionState.NONE
                        },
                        onToggle = {
                            expandedPaths = if (item.path in expandedPaths) {
                                expandedPaths - item.path
                            } else {
                                expandedPaths + item.path
                            }
                        },
                        onSelectionToggle = {
                            pendingPackages = if (item.path in pendingPackages) {
                                pendingPackages - item.path - pendingPackages.filter { it.startsWith("${item.path}.") }.toSet()
                            } else {
                                pendingPackages + item.path
                            }
                        },
                        onLongPressSelect = {}
                    )
                }
            }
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

    val codePrefix = stringResource(Res.string.dex_search_code_prefix, result.matchDetail)
    val methodPrefix = stringResource(Res.string.dex_search_method_prefix, result.matchDetail)
    val fieldPrefix = stringResource(Res.string.dex_search_field_prefix, result.matchDetail)
    val integerPrefix = stringResource(Res.string.dex_search_integer_prefix, result.matchDetail)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val icon = when (result.matchType) {
            DexSearchType.CODE -> Icons.Default.Description
            DexSearchType.METHOD -> Icons.Default.Description
            DexSearchType.FIELD -> Icons.Default.Description
            DexSearchType.INTEGER -> Icons.Default.Numbers
        }
        val iconTint = when (result.matchType) {
            DexSearchType.CODE -> OinkTheme.colors.accent
            DexSearchType.METHOD -> OinkTheme.colors.text2
            DexSearchType.FIELD -> OinkTheme.colors.danger
            DexSearchType.INTEGER -> OinkTheme.colors.accent
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = "${result.classInfo.name}.class",
                style = OinkTheme.textStyles.body.copy(fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
            )

            if (packageName.isNotBlank()) {
                BasicText(
                    text = packageName,
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (result.matchDetail.isNotBlank()) {
                val detailText = when (result.matchType) {
                    DexSearchType.CODE -> codePrefix
                    DexSearchType.METHOD -> methodPrefix
                    DexSearchType.FIELD -> fieldPrefix
                    DexSearchType.INTEGER -> integerPrefix
                }
                BasicText(
                    text = detailText,
                    style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.accent),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val dexName = result.classInfo.dexPath
                .substringAfterLast('/', missingDelimiterValue = "")
                .substringAfterLast('\\', missingDelimiterValue = "")
            if (dexName.isNotBlank()) {
                BasicText(
                    text = dexName,
                    style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.line2),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
