package zhiqiu.app.fileobservers.ui.screen.arscviewer

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.HorizontalDivider
import zhiqiu.app.fileobservers.ui.component.MacProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.arsc_discard
import fileobserverskm.shared.generated.resources.arsc_save
import fileobserverskm.shared.generated.resources.arsc_save_message
import fileobserverskm.shared.generated.resources.arsc_save_title
import fileobserverskm.shared.generated.resources.arsc_search_placeholder
import fileobserverskm.shared.generated.resources.arsc_unsaved_message
import fileobserverskm.shared.generated.resources.arsc_unsaved_title
import fileobserverskm.shared.generated.resources.cancel
import org.jetbrains.compose.resources.stringResource
import androidx.compose.material3.Text
import zhiqiu.app.fileobservers.ui.component.MessageDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.uniqueScreenKey
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import zhiqiu.app.fileobservers.ui.screen.arscviewer.components.ArscDetailPanel
import zhiqiu.app.fileobservers.ui.screen.arscviewer.components.ArscEditActionBar
import zhiqiu.app.fileobservers.ui.screen.arscviewer.components.ArscResourceTreeView
import zhiqiu.app.fileobservers.ui.screen.arscviewer.components.ArscSearchResultView
import zhiqiu.app.fileobservers.ui.screen.arscviewer.components.ArscTabBar
import zhiqiu.app.fileobservers.ui.screen.arscviewer.components.ArscTopBar

data class ArscViewerScreen(
    val arscPath: String
) : Screen {

    override val key = uniqueScreenKey

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        ArscViewerScreenContent(
            arscPath = arscPath,
            onBack = { navigator.pop() }
        )
    }
}

@Composable
fun ArscViewerScreenContent(
    arscPath: String,
    onBack: () -> Unit,
    viewModel: ArscViewerViewModel = remember { ArscViewerViewModel() }
) {
    val state by viewModel.state.collectAsState()
    val toastState = rememberCustomToastState()
    var showSaveDialog by remember { mutableStateOf(false) }
    var showUnsavedDialog by remember { mutableStateOf(false) }

    val handleBack = {
        if (state.isModified) {
            showUnsavedDialog = true
        } else {
            onBack()
        }
    }

    LaunchedEffect(arscPath) {
        viewModel.loadArscFile(arscPath)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ArscViewerViewModel.ArscEvent.SaveResult -> {
                    toastState.show(event.message)
                }
            }
        }
    }

    if (showUnsavedDialog) {
        MessageDialog(
            title = stringResource(Res.string.arsc_unsaved_title),
            message = stringResource(Res.string.arsc_unsaved_message),
            confirmLabel = stringResource(Res.string.arsc_discard),
            dismissLabel = stringResource(Res.string.cancel),
            onConfirm = {
                showUnsavedDialog = false
                onBack()
            },
            onDismiss = { showUnsavedDialog = false }
        )
    }

    if (showSaveDialog) {
        MessageDialog(
            title = stringResource(Res.string.arsc_save_title),
            message = stringResource(Res.string.arsc_save_message),
            confirmLabel = stringResource(Res.string.arsc_save),
            dismissLabel = stringResource(Res.string.cancel),
            onConfirm = {
                showSaveDialog = false
                viewModel.saveEdits()
            },
            onDismiss = { showSaveDialog = false }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                ArscTopBar(
                    onBack = { handleBack() },
                    onSave = { showSaveDialog = true }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (state.isLoading) {
                    MacProgressIndicator(
                        progress = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                    )
                }

                val error = state.error
                if (error != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        SelectionContainer {
                            Text(error, color = MaterialTheme.colorScheme.error)
                        }
                    }
                } else {
                    ArscTabBar(
                        currentTab = state.activeTab,
                        onTabSelected = { viewModel.setActiveTab(it) }
                    )
                    HorizontalDivider()

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        when (state.activeTab) {
                            ArscTab.BROWSE -> {
                                ArscResourceTreeView(
                                    packages = state.packages,
                                    expandedPackages = state.expandedPackages,
                                    expandedTypes = state.expandedTypes,
                                    onTogglePackage = { viewModel.togglePackage(it) },
                                    onToggleType = { viewModel.toggleType(it) },
                                    onTypeSubItemClicked = { type, pkgId, subTab ->
                                        viewModel.selectType(type, pkgId, subTab)
                                    }
                                )
                            }
                            ArscTab.SEARCH -> {
                                ArscSearchTab(
                                    state = state,
                                    onSearchQueryChange = { viewModel.setSearchQuery(it) },
                                    onEntrySelected = { viewModel.selectEntry(it) },
                                    onEntryLongClicked = { viewModel.enterSelectionMode(it) },
                                    onEntrySelectionToggled = { viewModel.toggleEntrySelection(it) },
                                    getFilteredEntries = { viewModel.getFilteredEntries() }
                                )
                            }
                            ArscTab.DETAIL -> {
                                ArscDetailPanel(
                                    selectedType = state.selectedType,
                                    selectedTypePkgId = state.selectedTypePkgId,
                                    selectedEntry = state.selectedEntry,
                                    isEditing = state.isEditing,
                                    editingValue = state.editingValue,
                                    isModified = state.isModified,
                                    detailSubTab = state.detailSubTab,
                                    typeInfoXml = viewModel.generateTypeInfoXml(),
                                    typeContentXml = viewModel.generateTypeContentXml(),
                                    onBack = { viewModel.setActiveTab(ArscTab.BROWSE) },
                                    onEdit = { viewModel.startEditing() },
                                    onEditValueChange = { viewModel.updateEditingValue(it) },
                                    onCommitEdit = { viewModel.commitEdit() },
                                    onCancelEdit = { viewModel.cancelEdit() },
                                    onUndo = { viewModel.undoLastEdit() },
                                    onDetailSubTabChanged = { viewModel.setDetailSubTab(it) },
                                    onPreviewFile = { viewModel.loadPreviewFile(it) },
                                    previewContent = state.previewContent,
                                    previewFilePath = state.previewFilePath,
                                    previewLoading = state.previewLoading,
                                    onDismissPreview = { viewModel.clearPreview() }
                                )
                            }
                        }

                        ArscEditActionBar(
                            selectedCount = state.selectedEntryIds.size,
                            onClose = { viewModel.exitSelectionMode() },
                            onEdit = { viewModel.editSelectedEntries() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArscSearchTab(
    state: ArscViewerState,
    onSearchQueryChange: (String) -> Unit,
    onEntrySelected: (ArscEntry) -> Unit,
    onEntryLongClicked: (ArscEntry) -> Unit,
    onEntrySelectionToggled: (ArscEntry) -> Unit,
    getFilteredEntries: () -> List<ArscEntry>
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                placeholder = {
                    Text(
                        stringResource(Res.string.arsc_search_placeholder),
                        fontSize = 13.sp
                    )
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall,
                shape = MaterialTheme.shapes.medium
            )
        }

        val filtered = remember(state.searchQuery, state.packages) { getFilteredEntries() }
        ArscSearchResultView(
            entries = filtered,
            isSelectionMode = state.isSelectionMode,
            selectedEntryIds = state.selectedEntryIds,
            onEntrySelected = onEntrySelected,
            onEntryLongClicked = onEntryLongClicked,
            onEntrySelectionToggled = onEntrySelectionToggled
        )
    }
}