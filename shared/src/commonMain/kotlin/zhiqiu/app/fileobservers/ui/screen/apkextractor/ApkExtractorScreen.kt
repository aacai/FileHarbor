package zhiqiu.app.fileobservers.ui.screen.apkextractor
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.apk_extractor_empty
import fileobserverskm.shared.generated.resources.apk_extractor_extract_failed
import fileobserverskm.shared.generated.resources.apk_extractor_extracting
import fileobserverskm.shared.generated.resources.apk_extractor_permission_required
import fileobserverskm.shared.generated.resources.apk_extractor_sort_ascending
import fileobserverskm.shared.generated.resources.apk_extractor_sort_by_name
import fileobserverskm.shared.generated.resources.apk_extractor_sort_by_time
import fileobserverskm.shared.generated.resources.apk_extractor_sort_descending
import fileobserverskm.shared.generated.resources.apk_extractor_sort_newest_first
import fileobserverskm.shared.generated.resources.apk_extractor_sort_oldest_first
import fileobserverskm.shared.generated.resources.apk_extractor_tab_system
import fileobserverskm.shared.generated.resources.apk_extractor_tab_user
import fileobserverskm.shared.generated.resources.apk_extractor_title
import fileobserverskm.shared.generated.resources.close
import fileobserverskm.shared.generated.resources.parent_dir
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import zhiqiu.app.fileobservers.ui.m3.CircularProgressIndicator
import zhiqiu.app.fileobservers.ui.component.ProgressOverlay
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import zhiqiu.app.fileobservers.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileobservers.ui.m3.FilterChip
import zhiqiu.app.fileobservers.ui.m3.HorizontalDivider
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.Scaffold
import zhiqiu.app.fileobservers.ui.m3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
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
import zhiqiu.app.fileobservers.InstalledAppInfo
import zhiqiu.app.fileobservers.core.util.ApkInfo
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.component.ApkInfoDialog
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileobservers.ui.screen.apkextractor.components.AppRow
import zhiqiu.app.fileobservers.ui.screen.apkextractor.components.ExtractionResultCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApkExtractorScreenContent(
    settingsRepository: SettingsRepository,
    onBack: () -> Unit,
    onViewApkAsArchive: (String) -> Unit,
    onLocateFile: (String) -> Unit
) {
    val viewModel = remember { ApkExtractorViewModel() }
    val state by viewModel.state.collectAsState()
    val extractDir by settingsRepository.apkExtractDir.collectAsState(initial = "")
    val toastState = rememberCustomToastState()
    var showMenu by remember { mutableStateOf(false) }
    var selectedApkInfo by remember { mutableStateOf<ApkInfo?>(null) }
    var isExtracting by remember { mutableStateOf(false) }
    var extractedFilePath by remember { mutableStateOf<String?>(null) }
    val focusRequester = remember { FocusRequester() }

    val failedTemplate = stringResource(Res.string.apk_extractor_extract_failed)
    val extractingText = stringResource(Res.string.apk_extractor_extracting)

    // 排序指示文本与排序无关的重组合无关，记忆避免每次重组重新计算
    val nameSortIndicator = remember(state.sortField, state.sortOrder) {
        if (state.sortField == ApkSortField.NAME)
            (if (state.sortOrder == ApkSortOrder.ASCENDING) "A→Z" else "Z→A") else null
    }
    val newestFirstText = stringResource(Res.string.apk_extractor_sort_newest_first)
    val oldestFirstText = stringResource(Res.string.apk_extractor_sort_oldest_first)
    val timeSortIndicator = remember(state.sortField, state.sortOrder, newestFirstText, oldestFirstText) {
        if (state.sortField == ApkSortField.TIME)
            (if (state.sortOrder == ApkSortOrder.DESCENDING) newestFirstText else oldestFirstText) else null
    }

    fun onAppClick(app: InstalledAppInfo) {
        val quickInfo = ApkInfo(
            appName = app.appName,
            packageName = app.packageName,
            versionName = app.versionName,
            versionCode = app.versionCode,
            icon = app.icon,
            targetSdkVersion = 0,
            minSdkVersion = null,
            fileSize = app.fileSize,
            filePath = app.sourceDir
        )
        selectedApkInfo = quickInfo
        viewModel.loadApkInfo(app.sourceDir) { info ->
            if (info != null) selectedApkInfo = info
        }
    }

    RequestInstalledAppsPermission { granted ->
        if (granted) viewModel.loadApps()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { BasicText(
                    text = stringResource(Res.string.apk_extractor_title),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.parent_dir)
                        )
                    }
                },
                actions = {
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
                                            if (state.sortOrder == ApkSortOrder.ASCENDING) ApkSortOrder.DESCENDING else ApkSortOrder.ASCENDING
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
                                            if (state.sortOrder == ApkSortOrder.ASCENDING) ApkSortOrder.DESCENDING else ApkSortOrder.ASCENDING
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
        LaunchedEffect(focusRequester) {
            focusRequester.requestFocus()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    if (keyEvent.key == Key.Escape) {
                        if (selectedApkInfo != null) {
                            selectedApkInfo = null
                        } else {
                            onBack()
                        }
                        true
                    } else {
                        false
                    }
                }
        ) {
            when {
                state.isLoading -> {
                    ProgressOverlay(
                        title = stringResource(Res.string.apk_extractor_extracting),
                        progress = null
                    )
                }
                state.needsPackageListPermission -> {
                    BasicText(
                        text = stringResource(Res.string.apk_extractor_permission_required),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp),
                        style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
                    )
                }
                state.apps.isEmpty() -> {
                    BasicText(
                        text = stringResource(Res.string.apk_extractor_empty),
                        modifier = Modifier.align(Alignment.Center),
                        style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
                    )
                }
                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                AppTab.USER to Res.string.apk_extractor_tab_user,
                                AppTab.SYSTEM to Res.string.apk_extractor_tab_system
                            ).forEach { (tab, labelRes) ->
                                FilterChip(
                                    selected = state.selectedTab == tab,
                                    onClick = { viewModel.setTab(tab) },
                                    label = { BasicText(
                                        text = stringResource(labelRes),
                                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                                    ) }
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.apps, key = { it.packageName }) { app ->
                                AppRow(
                                    app = app,
                                    onClick = { onAppClick(app) }
                                )
                            }
                        }
                    }
                }
            }

            extractedFilePath?.let { path ->
                ExtractionResultCard(
                    filePath = path,
                    onLocate = { onLocateFile(path) },
                    onClose = { extractedFilePath = null },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                )
            }

        }
    }

    selectedApkInfo?.let { info ->
        ApkInfoDialog(
            apkInfo = info,
            onFeatures = null,
            onView = {
                val path = info.filePath
                selectedApkInfo = null
                onViewApkAsArchive(path)
            },
            onExtract = {
                if (!isExtracting) {
                    isExtracting = true
                    toastState.show(extractingText)
                    val dir = extractDir.ifBlank { settingsRepository.apkExtractDirFirst }
                    viewModel.extractApk(info.filePath, dir) { success, message ->
                        isExtracting = false
                        if (success) {
                            extractedFilePath = message
                            selectedApkInfo = null
                        } else {
                            toastState.show(failedTemplate.format(message))
                        }
                    }
                }
            },
            onDismiss = { selectedApkInfo = null }
        )
    }
}
