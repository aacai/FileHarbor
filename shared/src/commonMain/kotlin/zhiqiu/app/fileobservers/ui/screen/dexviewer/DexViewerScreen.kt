package zhiqiu.app.fileobservers.ui.screen.dexviewer

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.dex_parse_error
import fileobserverskm.shared.generated.resources.dex_parsing
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import zhiqiu.app.fileobservers.ui.screen.dexviewer.components.DexSearchContent
import zhiqiu.app.fileobservers.ui.screen.dexviewer.components.DexSelectionActionBar
import zhiqiu.app.fileobservers.ui.screen.dexviewer.components.DexTabBar
import zhiqiu.app.fileobservers.ui.screen.dexviewer.components.DexTopBar
import zhiqiu.app.fileobservers.ui.screen.dexviewer.components.PackageTreeView
import zhiqiu.app.fileobservers.ui.screen.smalieditor.SmaliEditorScreen

data class DexViewerScreen(
    val dexFiles: List<String>
) : Screen {

    override val key = uniqueScreenKey

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        DexViewerScreenContent(
            dexFiles = dexFiles,
            onBack = { navigator.pop() },
            onOpenSmaliCode = { dexPath, className ->
                navigator.push(SmaliEditorScreen(dexPath = dexPath, className = className))
            }
        )
    }
}

@Composable
fun DexViewerScreenContent(
    dexFiles: List<String>,
    onBack: () -> Unit,
    onOpenSmaliCode: (dexPath: String, className: String) -> Unit = { _, _ -> },
    viewModel: DexViewerViewModel = remember { DexViewerViewModel() }
) {
    val state by viewModel.state.collectAsState()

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

    LaunchedEffect(dexFiles) {
        if (dexFiles.isNotEmpty() && viewModel.state.value.packageTree == null) {
            viewModel.setDexFiles(dexFiles)
            viewModel.startParsing()
        }
    }

    if (state.isSelectionMode) {    }

    Scaffold(
        topBar = {
            DexTopBar(
                onBack = if (state.isSelectionMode) {
                    { viewModel.exitSelectionMode() }
                } else {
                    onBack
                },
                onSave = { viewModel.saveDecompiled() }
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
                    DexTab.BROWSE -> DexBrowseContent(
                        isLoading = state.isLoading,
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
                        selectedDexFiles = state.selectedDexFiles,
                        dexFileList = state.dexFiles,
                        searchHistory = state.searchHistory,
                        isCaseSensitive = state.isCaseSensitive,
                        isUseRegex = state.isUseRegex,
                        onQueryChanged = { viewModel.setSearchQuery(it) },
                        onSearch = { query, types, caseSensitive, useRegex ->
                            viewModel.setCaseSensitive(caseSensitive)
                            viewModel.setUseRegex(useRegex)
                            viewModel.performSearch(query, types, caseSensitive, useRegex)
                        },
                        onToggleSearchType = { viewModel.toggleSearchType(it) },
                        onToggleDexFileSelection = { viewModel.toggleDexFileSelection(it) },
                        onSetCaseSensitive = { viewModel.setCaseSensitive(it) },
                        onSetUseRegex = { viewModel.setUseRegex(it) },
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

@Composable
private fun DexBrowseContent(
    isLoading: Boolean,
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
        isLoading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(stringResource(Res.string.dex_parsing), style = MaterialTheme.typography.bodyMedium)
                }
            }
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