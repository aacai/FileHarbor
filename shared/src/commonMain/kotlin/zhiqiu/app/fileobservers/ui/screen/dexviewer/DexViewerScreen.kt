package zhiqiu.app.fileobservers.ui.screen.dexviewer

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.dex_parse_error
import fileobserverskm.shared.generated.resources.dex_parsing
import fileobserverskm.shared.generated.resources.dex_parse_stage_building
import fileobserverskm.shared.generated.resources.dex_parse_stage_loading
import fileobserverskm.shared.generated.resources.dex_parse_stage_parsing
import fileobserverskm.shared.generated.resources.dex_save_failed
import fileobserverskm.shared.generated.resources.dex_save_signing_apk
import fileobserverskm.shared.generated.resources.dex_save_success
import fileobserverskm.shared.generated.resources.dex_save_updating_dex
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.unit.dp
import java.io.File
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.uniqueScreenKey
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import zhiqiu.app.fileobservers.core.util.DexClassInfo
import zhiqiu.app.fileobservers.core.util.DexPackageNode
import zhiqiu.app.fileobservers.ui.screen.dexviewer.components.DexRecentContent
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexParseProgress
import zhiqiu.app.fileobservers.ui.component.ProgressOverlay
import zhiqiu.app.fileobservers.ui.screen.dexviewer.components.DexSearchContent
import zhiqiu.app.fileobservers.ui.screen.dexviewer.components.DexSelectionActionBar
import zhiqiu.app.fileobservers.ui.screen.dexviewer.components.DexTabBar
import zhiqiu.app.fileobservers.ui.screen.dexviewer.components.DexTopBar
import zhiqiu.app.fileobservers.ui.screen.dexviewer.components.DexSaveProgressDialog
import zhiqiu.app.fileobservers.ui.screen.dexviewer.components.DexUnsavedChangesDialog
import zhiqiu.app.fileobservers.ui.screen.dexviewer.components.PackageTreeView
import zhiqiu.app.fileobservers.ui.screen.smalieditor.SmaliEditorScreen
import zhiqiu.app.fileobservers.ui.screen.smalinativeeditor.SmaliNativeEditorScreen
import zhiqiu.app.fileobservers.data.ApkSignSchemeConfig
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.navigation.LocalKeystoreRepository
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import kotlinx.coroutines.launch

data class DexViewerScreen(
    val dexFiles: List<String>,
    val archiveContext: DexArchiveContext? = null
) : Screen {

    override val key = uniqueScreenKey

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val settingsRepository = LocalSettingsRepository.current
        val smaliEditorEngine by settingsRepository.smaliEditorEngine.collectAsState(
            initial = SettingsRepository.VALUE_SMALI_ENGINE_WEBVIEW
        )
        val useNativeSmaliEditor = smaliEditorEngine == SettingsRepository.VALUE_SMALI_ENGINE_NATIVE
        DexViewerScreenContent(
            dexFiles = dexFiles,
            archiveContext = archiveContext,
            onBack = { navigator.pop() },
            onOpenSmaliCode = { dexPath, className ->
                if (useNativeSmaliEditor) {
                    navigator.push(SmaliNativeEditorScreen(dexPath = dexPath, className = className))
                } else {
                    navigator.push(SmaliEditorScreen(dexPath = dexPath, className = className))
                }
            }
        )
    }
}

@Composable
fun DexViewerScreenContent(
    dexFiles: List<String>,
    archiveContext: DexArchiveContext? = null,
    onBack: () -> Unit,
    onOpenSmaliCode: (dexPath: String, className: String) -> Unit = { _, _ -> },
    viewModel: DexViewerViewModel = remember { DexViewerViewModel() }
) {
    val state by viewModel.state.collectAsState()
    val settingsRepository = LocalSettingsRepository.current
    val keystoreRepository = LocalKeystoreRepository.current
    val activeKeystore by keystoreRepository.activeKeystore.collectAsState()
    val apkSignV1 by settingsRepository.apkSignV1.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val apkSignV2 by settingsRepository.apkSignV2.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val apkSignV3 by settingsRepository.apkSignV3.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val currentSignScheme = remember(apkSignV1, apkSignV2, apkSignV3) {
        ApkSignSchemeConfig(
            v1Enabled = apkSignV1 == SettingsRepository.VALUE_TRUE,
            v2Enabled = apkSignV2 == SettingsRepository.VALUE_TRUE,
            v3Enabled = apkSignV3 == SettingsRepository.VALUE_TRUE
        )
    }
    val toastState = rememberCustomToastState()
    val scope = rememberCoroutineScope()
    var showUnsavedDialog by remember { mutableStateOf(false) }
    val saveSuccessMsg = stringResource(Res.string.dex_save_success)
    val saveFailedMsg = stringResource(Res.string.dex_save_failed)
    val updatingDexTitle = stringResource(Res.string.dex_save_updating_dex)
    val signingApkTitle = stringResource(Res.string.dex_save_signing_apk)

    fun runSave(onSuccess: () -> Unit = {}) {
        viewModel.saveModifications(
            signScheme = currentSignScheme,
            keystoreInfo = activeKeystore,
            updatingDexTitle = updatingDexTitle,
            signingApkTitle = signingApkTitle
        ) { success ->
            scope.launch {
                toastState.show(
                    if (success) saveSuccessMsg else saveFailedMsg
                )
            }
            if (success) onSuccess()
        }
    }

    val expandedPaths = rememberSaveable(
        stateSaver = listSaver<Set<String>, String>(
            save = { it.toList() },
            restore = { it.toSet() }
        )
    ) { mutableStateOf(setOf<String>()) }

    val focusRequester = remember { FocusRequester() }
    val recentClassEntries by RecentClassEntry.entriesFlow.collectAsState()
    var recentSortOrder by remember { mutableStateOf(RecentSortOrder.TIME) }
    var currentTab by rememberSaveable(
        stateSaver = Saver<DexTab, String>(
            save = { it.name },
            restore = { DexTab.valueOf(it) }
        )
    ) { mutableStateOf(DexTab.BROWSE) }

    val handleOpenSmaliCode: (String, String) -> Unit = { dexPath, className ->
        RecentClassEntry.addEntry(className, dexPath)
        onOpenSmaliCode(dexPath, className)
    }

    LaunchedEffect(dexFiles, archiveContext) {
        if (dexFiles.isNotEmpty() && viewModel.state.value.packageTree == null) {
            viewModel.setDexFiles(dexFiles)
            viewModel.setArchiveContext(archiveContext)
            viewModel.startParsing()
        }
    }

    DisposableEffect(viewModel) {
        DexEditSession.onDexModified = { path -> viewModel.markDexModified(path) }
        onDispose { DexEditSession.onDexModified = null }
    }

    val handleBack = {
        if (state.isSelectionMode) {
            viewModel.exitSelectionMode()
        } else if (viewModel.hasModifications()) {
            showUnsavedDialog = true
        } else {
            onBack()
        }
    }

    if (showUnsavedDialog) {
        DexUnsavedChangesDialog(
            modifiedDexPaths = state.modifiedDexFiles,
            onDismiss = { showUnsavedDialog = false },
            onSaveAndExit = {
                showUnsavedDialog = false
                runSave(onSuccess = onBack)
            },
            onDiscardAndExit = {
                showUnsavedDialog = false
                viewModel.discardModifications { onBack() }
            }
        )
    }

    if (state.saveTask != null) {
        DexSaveProgressDialog(
            title = state.saveTask!!.title,
            progress = state.saveTask!!.progress
        )
    }

    if (state.isSelectionMode) {    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
            DexTopBar(
                onBack = handleBack,
                onSave = { runSave() },
                saveEnabled = viewModel.hasModifications() && state.saveTask == null
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val isMeta = keyEvent.isMetaPressed || keyEvent.isCtrlPressed
                    if (isMeta && keyEvent.key == Key.F) {
                        currentTab = DexTab.SEARCH
                        true
                    } else {
                        false
                    }
                }
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                DexTabBar(
                    currentTab = currentTab,
                    onTabSelected = { currentTab = it }
                )

                when (currentTab) {
                    DexTab.BROWSE ->                 DexBrowseContent(
                        isLoading = state.isLoading,
                        parseProgress = state.parseProgress,
                        error = state.error,
                        packageTree = state.packageTree,
                        isSelectionMode = state.isSelectionMode,
                        selectedClassNames = state.selectedClassNames,
                        expandedPaths = expandedPaths.value,
                        onTogglePath = { path ->
                            expandedPaths.value = if (path in expandedPaths.value) {
                                expandedPaths.value - path
                            } else {
                                expandedPaths.value + path
                            }
                        },
                        onClassSelected = { cls ->
                            val dexPath = cls.dexPath.ifBlank { state.dexFiles.firstOrNull().orEmpty() }
                            val className = cls.fullName.ifBlank { cls.name }
                            handleOpenSmaliCode(dexPath, className)
                        },
                        onClassLongClicked = { cls ->
                            viewModel.enterSelectionMode(cls)
                        },
                        onClassSelectionToggled = { cls ->
                            viewModel.toggleClassSelection(cls)
                        }
                    )
                    DexTab.RECENT -> DexRecentContent(
                        recentClasses = recentClassEntries,
                        sortOrder = recentSortOrder,
                        onSortOrderChanged = { recentSortOrder = it },
                        onClearAll = { RecentClassEntry.clearEntries() },
                        onClassSelected = { dexPath, className ->
                            handleOpenSmaliCode(dexPath, className)
                        }
                    )
                    DexTab.SEARCH -> DexSearchContent(
                        searchQuery = state.searchQuery,
                        searchResults = state.searchResults,
                        selectedSearchTypes = state.selectedSearchTypes,
                        packageTree = state.packageTree,
                        selectedSearchPackages = state.selectedSearchPackages,
                        searchHistory = state.searchHistory,
                        isCaseSensitive = state.isCaseSensitive,
                        isUseRegex = state.isUseRegex,
                        onQueryChanged = { viewModel.setSearchQuery(it) },
                        onSearch = { query, types, caseSensitive, useRegex ->
                            viewModel.setCaseSensitive(caseSensitive)
                            viewModel.setUseRegex(useRegex)
                            viewModel.setSelectedSearchTypes(types)
                            viewModel.performSearch(query, types, caseSensitive, useRegex)
                        },
                        onSearchPackagesChanged = { viewModel.setSelectedSearchPackages(it) },
                        onAddSearchHistory = { viewModel.addSearchHistory(it) },
                        onClassSelected = { cls ->
                            val dexPath = cls.dexPath.ifBlank { state.dexFiles.firstOrNull().orEmpty() }
                            val className = cls.fullName.ifBlank { cls.name }
                            handleOpenSmaliCode(dexPath, className)
                        }
                    )
                }
            }

            if (state.isSelectionMode) {
                DexSelectionActionBar(
                    selectedCount = state.selectedClassNames.size,
                    onClose = { viewModel.exitSelectionMode() },
                    onDelete = { viewModel.deleteSelectedClasses() },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                )
            }
        }
    }
    }
}

@Composable
private fun DexBrowseContent(
    isLoading: Boolean,
    parseProgress: DexParseProgress? = null,
    error: String?,
    packageTree: DexPackageNode?,
    isSelectionMode: Boolean,
    selectedClassNames: Set<String>,
    expandedPaths: Set<String> = emptySet(),
    onTogglePath: (String) -> Unit = {},
    onClassSelected: (DexClassInfo) -> Unit,
    onClassLongClicked: (DexClassInfo) -> Unit,
    onClassSelectionToggled: (DexClassInfo) -> Unit
) {
    when {
        isLoading && parseProgress != null -> {
            val title = when (parseProgress.phase) {
                DexParsePhase.LOADING -> stringResource(Res.string.dex_parse_stage_loading, parseProgress.fileName)
                DexParsePhase.PARSING -> stringResource(Res.string.dex_parse_stage_parsing)
                DexParsePhase.BUILDING -> stringResource(Res.string.dex_parse_stage_building)
                else -> stringResource(Res.string.dex_parsing)
            }
            ProgressOverlay(title = title, progress = parseProgress.percent / 100f)
        }
        isLoading -> {
            ProgressOverlay(title = stringResource(Res.string.dex_parsing), progress = null)
        }
        error != null -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(Res.string.dex_parse_error, error),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
        packageTree != null -> {
            PackageTreeView(
                node = packageTree,
                isSelectionMode = isSelectionMode,
                selectedClassNames = selectedClassNames,
                onClassSelected = onClassSelected,
                onClassLongClicked = onClassLongClicked,
                onClassSelectionToggled = onClassSelectionToggled,
                expandedPaths = expandedPaths,
                onTogglePath = onTogglePath
            )
        }
    }
}