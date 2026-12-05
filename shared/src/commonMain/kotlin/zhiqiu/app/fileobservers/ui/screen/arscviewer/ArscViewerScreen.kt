package zhiqiu.app.fileobservers.ui.screen.arscviewer
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import zhiqiu.app.fileobservers.ui.m3.OutlinedTextField
import zhiqiu.app.fileobservers.ui.m3.HorizontalDivider
import zhiqiu.app.fileobservers.ui.component.MacProgressIndicator
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.m3.Scaffold
import zhiqiu.app.fileobservers.ui.basic.Surface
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
import zhiqiu.app.fileobservers.ui.screen.arscviewer.components.ArscEditActionBar
import zhiqiu.app.fileobservers.ui.screen.arscviewer.ArscType
import zhiqiu.app.fileobservers.ui.screen.arscviewer.components.ArscResourceTreeView
import zhiqiu.app.fileobservers.ui.screen.arscviewer.components.ArscSearchResultView
import zhiqiu.app.fileobservers.ui.screen.arscviewer.components.ArscTabBar
import zhiqiu.app.fileobservers.ui.screen.arscviewer.components.ArscTopBar

@Composable
fun ArscViewerScreenContent(
    arscPath: String,
    onBack: () -> Unit,
    viewModel: ArscViewerViewModel = remember(arscPath) { ArscViewerViewModel() },
    onOpenXmlEditor: (ArscType, Int) -> Unit = { _, _ -> }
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
                    onSave = { showSaveDialog = true },
                    saveEnabled = state.isModified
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
                            BasicText(
                                text = error,
                                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.danger)
                            )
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
                                    onTypeSubItemClicked = { type, pkgId, _ ->
                                        viewModel.selectTypeForEdit(type, pkgId)
                                        onOpenXmlEditor(type, pkgId)
                                    }
                                )
                            }
                            ArscTab.SEARCH -> {
                                ArscSearchTab(
                                    state = state,
                                    onSearchQueryChange = { viewModel.setSearchQuery(it) },
                                    onEntrySelected = { entry ->
                                        viewModel.findTypeContainingEntry(entry)?.let { (type, pkgId) ->
                                            viewModel.selectTypeForEdit(type, pkgId)
                                            onOpenXmlEditor(type, pkgId)
                                        }
                                    },
                                    onEntryLongClicked = { viewModel.enterSelectionMode(it) },
                                    onEntrySelectionToggled = { viewModel.toggleEntrySelection(it) },
                                    getFilteredEntries = { viewModel.getFilteredEntries() }
                                )
                            }
                        }

                        ArscEditActionBar(
                            selectedCount = state.selectedEntryIds.size,
                            onClose = { viewModel.exitSelectionMode() },
                            onEdit = {
                                viewModel.findTypeForSelectedEntries()?.let { (type, pkgId) ->
                                    viewModel.selectTypeForEdit(type, pkgId)
                                    viewModel.exitSelectionMode()
                                    onOpenXmlEditor(type, pkgId)
                                }
                            },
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
            color = OinkTheme.colors.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                placeholder = {
                    BasicText(
                        text = stringResource(Res.string.arsc_search_placeholder),
                        style = OinkTheme.textStyles.body.copy(fontSize = 13.sp).copy(color = LocalContentColor.current)
                    )
                },
                singleLine = true,
                textStyle = OinkTheme.textStyles.caption,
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
