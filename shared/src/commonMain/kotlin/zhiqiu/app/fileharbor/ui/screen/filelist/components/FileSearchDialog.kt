package zhiqiu.app.fileharbor.ui.screen.filelist.components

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.cancel
import fileharbor.shared.generated.resources.close
import fileharbor.shared.generated.resources.close_search
import fileharbor.shared.generated.resources.confirm
import fileharbor.shared.generated.resources.dex_search_history
import fileharbor.shared.generated.resources.dex_search_history_empty
import fileharbor.shared.generated.resources.editor_match_case
import fileharbor.shared.generated.resources.editor_regex
import fileharbor.shared.generated.resources.editor_regex_invalid
import fileharbor.shared.generated.resources.search_advanced
import fileharbor.shared.generated.resources.search_content_contains
import fileharbor.shared.generated.resources.search_content_unsupported
import fileharbor.shared.generated.resources.search_files
import fileharbor.shared.generated.resources.search_no_results
import fileharbor.shared.generated.resources.search_only_text_files
import fileharbor.shared.generated.resources.search_reached_limit
import fileharbor.shared.generated.resources.search_results_count
import fileharbor.shared.generated.resources.search_save
import fileharbor.shared.generated.resources.search_save_title
import fileharbor.shared.generated.resources.search_scan_progress
import fileharbor.shared.generated.resources.search_scope
import fileharbor.shared.generated.resources.search_scope_change
import fileharbor.shared.generated.resources.search_stop
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.core.util.DeepSearchProgress
import zhiqiu.app.fileharbor.core.util.FileUtils
import zhiqiu.app.fileharbor.core.util.SavedSearch
import zhiqiu.app.fileharbor.core.util.SearchCriteria
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.app.fileharbor.ui.component.AppDialog
import zhiqiu.app.fileharbor.ui.component.DialogPrimaryButton
import zhiqiu.app.fileharbor.ui.component.DialogTextButton
import zhiqiu.app.fileharbor.ui.component.DialogTitle
import zhiqiu.app.fileharbor.ui.component.InputDialog
import zhiqiu.app.fileharbor.ui.m3.Checkbox
import zhiqiu.app.fileharbor.ui.m3.CircularProgressIndicator
import zhiqiu.app.fileharbor.ui.m3.DropdownMenu
import zhiqiu.app.fileharbor.ui.m3.DropdownMenuItem
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.IconButton
import zhiqiu.app.fileharbor.ui.m3.LocalContentColor
import zhiqiu.app.fileharbor.ui.m3.MaterialTheme
import zhiqiu.app.fileharbor.ui.m3.OutlinedTextField
import zhiqiu.app.fileharbor.ui.screen.filelist.DeepSearchState
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

@Composable
fun FileSearchDialog(
    initialQuery: String,
    searchHistory: List<String>,
    savedSearches: List<SavedSearch> = emptyList(),
    isCaseSensitive: Boolean,
    isUseRegex: Boolean = false,
    searchResults: List<FileInfo> = emptyList(),
    searchState: DeepSearchState = DeepSearchState.IDLE,
    searchProgress: DeepSearchProgress? = null,
    searchScopeLabel: String = "",
    isFtpScope: Boolean = false,
    initialScopePath: String = "",
    initialScopeRoot: String? = null,
    initialContentQuery: String = "",
    initialOnlyTextFiles: Boolean = true,
    onDismiss: () -> Unit,
    onStartSearch: (query: String, caseSensitive: Boolean, useRegex: Boolean, content: String, onlyTextFiles: Boolean, scopeRoot: String?) -> Unit,
    onCancelSearch: () -> Unit,
    onResultClick: (FileInfo) -> Unit,
    onClear: () -> Unit,
    onSaveSearch: (String, SearchCriteria) -> Unit = { _, _ -> }
) {
    var query by remember { mutableStateOf(initialQuery) }
    var caseSensitive by remember { mutableStateOf(isCaseSensitive) }
    var useRegex by remember { mutableStateOf(isUseRegex) }
    var showHistory by remember { mutableStateOf(false) }
    var regexError by remember { mutableStateOf<String?>(null) }
    var contentQuery by remember { mutableStateOf(initialContentQuery) }
    var onlyTextFiles by remember { mutableStateOf(initialOnlyTextFiles) }
    var showAdvanced by remember { mutableStateOf(initialContentQuery.isNotBlank()) }
    var scopeRoot by remember { mutableStateOf(initialScopeRoot) }
    var showScopePicker by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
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

    fun submitSearch() {
        if (query.isBlank() && contentQuery.isBlank()) return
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
    }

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
                    onClick = { submitSearch() },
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
                        .focusRequester(inputFocusRequester)
                        .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.type != KeyEventType.KeyDown) {
                                return@onPreviewKeyEvent false
                            }
                            when (keyEvent.key) {
                                Key.Enter, Key.NumPadEnter -> {
                                    submitSearch()
                                    true
                                }
                                else -> false
                            }
                        },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submitSearch() }),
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
                        if (searchHistory.isEmpty() && savedSearches.isEmpty()) {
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
                            savedSearches.take(10).forEach { saved ->
                                DropdownMenuItem(
                                    text = {
                                        BasicText(
                                            text = "★ ${saved.name}",
                                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    onClick = {
                                        query = saved.criteria.nameQuery
                                        contentQuery = saved.criteria.contentQuery
                                        caseSensitive = saved.criteria.caseSensitive
                                        useRegex = saved.criteria.useRegex
                                        onlyTextFiles = saved.criteria.onlyTextFiles
                                        scopeRoot = saved.criteria.scopeRoot
                                        showHistory = false
                                    }
                                )
                            }
                        }
                    }
                }
                IconButton(
                    onClick = { showSaveDialog = true },
                    enabled = query.isNotBlank() || contentQuery.isNotBlank()
                ) {
                    Icon(Icons.Default.Star, contentDescription = stringResource(Res.string.search_save), tint = OinkTheme.colors.accent)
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .onPreviewKeyEvent { keyEvent ->
                                if (keyEvent.type != KeyEventType.KeyDown) {
                                    return@onPreviewKeyEvent false
                                }
                                when (keyEvent.key) {
                                    Key.Enter, Key.NumPadEnter -> {
                                        submitSearch()
                                        true
                                    }
                                    else -> false
                                }
                            },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { submitSearch() }),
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
                            query = query,
                            caseSensitive = caseSensitive,
                            useRegex = useRegex,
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

    if (showSaveDialog) {
        InputDialog(
            title = stringResource(Res.string.search_save_title),
            initialValue = query.ifBlank { contentQuery },
            positiveLabel = stringResource(Res.string.search_save),
            onDismiss = { showSaveDialog = false },
            onConfirm = { name ->
                onSaveSearch(
                    name,
                    SearchCriteria(query, caseSensitive, useRegex, contentQuery, onlyTextFiles, scopeRoot)
                )
                showSaveDialog = false
            }
        )
    }
}
