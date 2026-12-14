package zhiqiu.app.fileharbor.ui.screen.apkextractor

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.apk_extractor_empty
import fileharbor.shared.generated.resources.apk_extractor_extract_failed
import fileharbor.shared.generated.resources.apk_extractor_extracting
import fileharbor.shared.generated.resources.apk_extractor_no_results
import fileharbor.shared.generated.resources.apk_extractor_permission_required
import fileharbor.shared.generated.resources.apk_extractor_search_hint
import fileharbor.shared.generated.resources.apk_extractor_sort_ascending
import fileharbor.shared.generated.resources.apk_extractor_sort_by_name
import fileharbor.shared.generated.resources.apk_extractor_sort_by_time
import fileharbor.shared.generated.resources.apk_extractor_sort_descending
import fileharbor.shared.generated.resources.apk_extractor_sort_newest_first
import fileharbor.shared.generated.resources.apk_extractor_sort_oldest_first
import fileharbor.shared.generated.resources.apk_extractor_tab_system
import fileharbor.shared.generated.resources.apk_extractor_tab_user
import fileharbor.shared.generated.resources.apk_extractor_title
import fileharbor.shared.generated.resources.parent_dir
import org.jetbrains.compose.resources.stringResource
import zhiqiu.applewidgets.kmp.oink.basic.OinkDots
import zhiqiu.applewidgets.kmp.oink.form.OinkSearchInput
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.app.fileharbor.InstalledAppInfo
import zhiqiu.app.fileharbor.data.SettingsRepository
import zhiqiu.app.fileharbor.ui.component.LoadingDialog
import zhiqiu.app.fileharbor.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileharbor.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import zhiqiu.app.fileharbor.ui.component.rememberCustomToastState
import zhiqiu.app.fileharbor.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileharbor.ui.m3.HorizontalDivider
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.IconButton
import zhiqiu.app.fileharbor.ui.m3.PrimaryScrollableTabRow
import zhiqiu.app.fileharbor.ui.m3.Scaffold
import zhiqiu.app.fileharbor.ui.m3.Tab
import zhiqiu.app.fileharbor.ui.m3.TopAppBar
import zhiqiu.app.fileharbor.ui.screen.apkextractor.components.AppDetailDialog
import zhiqiu.app.fileharbor.ui.screen.apkextractor.components.AppRow
import zhiqiu.app.fileharbor.ui.screen.apkextractor.components.ExtractionResultDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApkExtractorScreenContent(
    settingsRepository: SettingsRepository,
    onBack: () -> Unit,
    onViewInstallDir: (String) -> Unit,
    onLocateFile: (String) -> Unit
) {
    val viewModel = remember { ApkExtractorViewModel() }
    val state by viewModel.state.collectAsState()
    val icons by viewModel.icons.collectAsState()
    val extractDir by settingsRepository.apkExtractDir.collectAsState(initial = "")

    val toastState = rememberCustomToastState()
    var searchActive by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var selectedApp by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var isExtracting by remember { mutableStateOf(false) }
    var resultPath by remember { mutableStateOf<String?>(null) }
    val rootFocusRequester = remember { FocusRequester() }
    val searchFocusRequester = remember { FocusRequester() }

    val failedTemplate = stringResource(Res.string.apk_extractor_extract_failed)
    val extractingText = stringResource(Res.string.apk_extractor_extracting)
    val userTabLabel = stringResource(Res.string.apk_extractor_tab_user)
    val systemTabLabel = stringResource(Res.string.apk_extractor_tab_system)
    val nameSortIndicator = if (state.sortField == ApkSortField.NAME) {
        stringResource(
            if (state.sortOrder == ApkSortOrder.ASCENDING) Res.string.apk_extractor_sort_ascending
            else Res.string.apk_extractor_sort_descending
        )
    } else null
    val timeSortIndicator = if (state.sortField == ApkSortField.TIME) {
        stringResource(
            if (state.sortOrder == ApkSortOrder.DESCENDING) Res.string.apk_extractor_sort_newest_first
            else Res.string.apk_extractor_sort_oldest_first
        )
    } else null

    val apps = remember(state.sections) { state.sections.flatMap { it.apps } }

    LaunchedEffect(rootFocusRequester) { rootFocusRequester.requestFocus() }
    LaunchedEffect(searchActive) {
        if (searchActive) searchFocusRequester.requestFocus()
    }

    fun closeSearch() {
        searchActive = false
        viewModel.setSearchQuery("")
    }

    RequestInstalledAppsPermission { granted ->
        if (granted) viewModel.loadApps() else viewModel.onPermissionDenied()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (searchActive) {
                        OinkSearchInput(
                            value = state.searchQuery,
                            onValueChange = { viewModel.setSearchQuery(it) },
                            placeholder = stringResource(Res.string.apk_extractor_search_hint),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                        )
                    } else {
                        BasicText(
                            text = stringResource(Res.string.apk_extractor_title),
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { if (searchActive) closeSearch() else onBack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.parent_dir)
                        )
                    }
                },
                actions = {
                    if (!searchActive) {
                        IconButton(onClick = { searchActive = true }) {
                            Icon(Icons.Default.Search, contentDescription = null)
                        }
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = null)
                        }
                        LiquidGlassDropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            LiquidGlassDropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BasicText(
                                            text = stringResource(Res.string.apk_extractor_sort_by_name),
                                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                                        )
                                        nameSortIndicator?.let {
                                            BasicText(
                                                text = it,
                                                style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.accent)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    if (state.sortField == ApkSortField.NAME) {
                                        viewModel.setSortOrder(
                                            if (state.sortOrder == ApkSortOrder.ASCENDING) ApkSortOrder.DESCENDING
                                            else ApkSortOrder.ASCENDING
                                        )
                                    } else {
                                        viewModel.setSortField(ApkSortField.NAME)
                                    }
                                    showMenu = false
                                }
                            )
                            LiquidGlassDropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BasicText(
                                            text = stringResource(Res.string.apk_extractor_sort_by_time),
                                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                                        )
                                        timeSortIndicator?.let {
                                            BasicText(
                                                text = it,
                                                style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.accent)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    if (state.sortField == ApkSortField.TIME) {
                                        viewModel.setSortOrder(
                                            if (state.sortOrder == ApkSortOrder.ASCENDING) ApkSortOrder.DESCENDING
                                            else ApkSortOrder.ASCENDING
                                        )
                                    } else {
                                        viewModel.setSortField(ApkSortField.TIME)
                                    }
                                    showMenu = false
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .focusRequester(rootFocusRequester)
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    if (keyEvent.key != Key.Escape) return@onPreviewKeyEvent false
                    when {
                        resultPath != null -> resultPath = null
                        isExtracting -> Unit
                        selectedApp != null -> selectedApp = null
                        searchActive -> closeSearch()
                        else -> onBack()
                    }
                    true
                }
        ) {
            when {
                state.isLoading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    OinkDots(dotSize = 10.dp)
                }
                state.needsPackageListPermission -> CenteredMessage(
                    text = stringResource(Res.string.apk_extractor_permission_required)
                )
                state.totalCount == 0 -> CenteredMessage(text = stringResource(Res.string.apk_extractor_empty))
                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        PrimaryScrollableTabRow(
                            selectedTabIndex = state.selectedTab.ordinal,
                            edgePadding = OinkMetrics.Space3,
                            containerColor = OinkTheme.colors.surface,
                            divider = {
                                HorizontalDivider(color = OinkTheme.colors.line.copy(alpha = 0.5f))
                            }
                        ) {
                            Tab(
                                selected = state.selectedTab == AppTab.USER,
                                onClick = { viewModel.setTab(AppTab.USER) },
                                text = {
                                    BasicText(
                                        text = userTabLabel,
                                        style = OinkTheme.textStyles.label.copy(color = LocalContentColor.current)
                                    )
                                }
                            )
                            Tab(
                                selected = state.selectedTab == AppTab.SYSTEM,
                                onClick = { viewModel.setTab(AppTab.SYSTEM) },
                                text = {
                                    BasicText(
                                        text = systemTabLabel,
                                        style = OinkTheme.textStyles.label.copy(color = LocalContentColor.current)
                                    )
                                }
                            )
                        }

                        if (apps.isEmpty() && state.searchQuery.isNotBlank()) {
                            CenteredMessage(text = stringResource(Res.string.apk_extractor_no_results))
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .imePadding(),
                                contentPadding = PaddingValues(
                                    horizontal = OinkMetrics.Space3,
                                    vertical = OinkMetrics.Space2
                                ),
                                verticalArrangement = Arrangement.spacedBy(OinkMetrics.Space2)
                            ) {
                                items(apps, key = { it.packageName }) { app ->
                                    AppRow(
                                        app = app,
                                        iconFlow = viewModel.icons,
                                        onRequestIcon = viewModel::loadIcon,
                                        onClick = { selectedApp = app }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isExtracting) {
            LoadingDialog(message = extractingText)
        }

        selectedApp?.let { app ->
            AppDetailDialog(
                app = app,
                icon = app.icon ?: icons[app.packageName],
                onView = {
                    selectedApp = null
                    onViewInstallDir(app.sourceDir)
                },
                onExtract = {
                    val dir = extractDir.ifBlank { settingsRepository.apkExtractDirFirst }
                    selectedApp = null
                    isExtracting = true
                    viewModel.extractApk(app, dir) { success, message ->
                        isExtracting = false
                        if (success) {
                            resultPath = message
                        } else {
                            toastState.show(failedTemplate.format(message))
                        }
                    }
                },
                onDismiss = { selectedApp = null }
            )
        }

        resultPath?.let { path ->
            ExtractionResultDialog(
                filePath = path,
                onLocate = {
                    resultPath = null
                    onLocateFile(path)
                },
                onDismiss = { resultPath = null }
            )
        }
    }
}

@Composable
private fun CenteredMessage(text: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = OinkMetrics.Space6),
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            text = text,
            style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
        )
    }
}
