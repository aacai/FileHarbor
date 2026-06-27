package zhiqiu.app.fileobservers.ui.screen.texteditor

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.editor_save_exit
import fileobserverskm.shared.generated.resources.editor_unsaved_changes
import fileobserverskm.shared.generated.resources.editor_unsaved_message
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.uniqueScreenKey
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.component.ConfirmDialog
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.EditorStatusBar
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.EditorTopBar
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.EditorWebView
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.SearchReplacePanel

data class TextEditorScreen(
    val filePath: String,
    val readOnly: Boolean = false
) : Screen {

    override val key = uniqueScreenKey

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val settingsRepository = LocalSettingsRepository.current
        val isDarkTheme = settingsRepository.isDarkTheme()
        TextEditorScreenContent(
            filePath = filePath,
            isDarkTheme = isDarkTheme,
            isReadOnly = readOnly,
            onBack = { navigator.pop() }
        )
    }
}

@Composable
private fun SettingsRepository.isDarkTheme(): Boolean {
    val darkMode by darkMode.collectAsState(initial = SettingsRepository.VALUE_FOLLOW_SYSTEM)
    return when (darkMode) {
        SettingsRepository.VALUE_DARK -> true
        SettingsRepository.VALUE_LIGHT -> false
        else -> androidx.compose.foundation.isSystemInDarkTheme()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextEditorScreenContent(
    filePath: String,
    isDarkTheme: Boolean = false,
    isReadOnly: Boolean = false,
    onBack: () -> Unit,
    viewModel: TextEditorViewModel = remember { TextEditorViewModel(filePath) }
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showExitDialog by remember { mutableStateOf(false) }

    val unsavedTitle = stringResource(Res.string.editor_unsaved_changes)
    val unsavedMessage = stringResource(Res.string.editor_unsaved_message)
    val saveExitLabel = stringResource(Res.string.editor_save_exit)

    LaunchedEffect(filePath) {
        viewModel.loadFile(filePath)
    }

    LaunchedEffect(isDarkTheme) {
        viewModel.setDarkTheme(isDarkTheme)
    }

    LaunchedEffect(state.isEditorReady, state.fileName) {
        if (state.isEditorReady && state.fileName.isNotBlank()) {
            val ext = state.fileName.substringAfterLast('.', "").lowercase()
            if (ext.isNotEmpty() && state.currentLanguage == "Plain Text") {
                viewModel.setLanguage(ext)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is TextEditorViewModel.EditorEvent.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(event.message, duration = SnackbarDuration.Short)
                }
                is TextEditorViewModel.EditorEvent.NavigateBack -> onBack()
            }
        }
    }

    if (showExitDialog) {
        ConfirmDialog(
            title = unsavedTitle,
            message = unsavedMessage,
            confirmLabel = saveExitLabel,
            isDestructive = false,
            onConfirm = {
                showExitDialog = false
                viewModel.saveAndExit()
            },
            onDismiss = {
                showExitDialog = false
                viewModel.discardAndExit()
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            EditorTopBar(
                state = state,
                viewModel = viewModel,
                onBackClick = {
                    if (state.isModified) showExitDialog = true else onBack()
                }
            )
        },
        bottomBar = {
            EditorStatusBar(state = state, viewModel = viewModel)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            state.error?.let { error ->
                val errorMsg = when (error) {
                    is EditorError.ReadFailed -> "Read failed: ${error.message}"
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(errorMsg, color = MaterialTheme.colorScheme.error)
                }
            } ?: run {
                Box(modifier = Modifier.weight(1f)) {
                    EditorWebView(
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                    SearchReplacePanel(
                        state = state,
                        viewModel = viewModel,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }
}