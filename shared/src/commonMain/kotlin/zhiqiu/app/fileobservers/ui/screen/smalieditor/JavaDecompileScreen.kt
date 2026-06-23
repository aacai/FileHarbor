package zhiqiu.app.fileobservers.ui.screen.smalieditor

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.uniqueScreenKey
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import zhiqiu.app.fileobservers.core.util.DecompilerUtils
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.DecompileErrorDialog
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.DecompilingDialog
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.EditorStatusBar
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.EditorWebView
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.SearchReplacePanel
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.SimpleMoreMenu

data class JavaDecompileScreen(
    val dexPath: String,
    val className: String,
    val decompileType: DecompilerUtils.DecompilerType = DecompilerUtils.DecompilerType.JADX,
    val jadxMode: DecompilerUtils.JadxMode = DecompilerUtils.JadxMode.AUTO
) : Screen {

    override val key = uniqueScreenKey

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val settingsRepository = LocalSettingsRepository.current
        val isDarkTheme = settingsRepository.isDarkTheme()
        JavaDecompileScreenContent(
            dexPath = dexPath,
            className = className,
            decompileType = decompileType,
            jadxMode = jadxMode,
            isDarkTheme = isDarkTheme,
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
        else -> isSystemInDarkTheme()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JavaDecompileScreenContent(
    dexPath: String,
    className: String,
    decompileType: DecompilerUtils.DecompilerType,
    jadxMode: DecompilerUtils.JadxMode,
    isDarkTheme: Boolean = false,
    onBack: () -> Unit,
    editorViewModel: TextEditorViewModel = remember { TextEditorViewModel() },
    viewModel: JavaDecompileViewModel = remember { JavaDecompileViewModel(editorViewModel) }
) {
    val editorState by editorViewModel.state.collectAsState()
    val decompileState by viewModel.state.collectAsState()

    LaunchedEffect(dexPath, className) {
        viewModel.decompile(dexPath, className, decompileType, jadxMode)
    }

    LaunchedEffect(isDarkTheme) {
        editorViewModel.setDarkTheme(isDarkTheme)
    }
    decompileState.error?.let { error ->
        DecompileErrorDialog(
            error = error,
            onDismiss = {
                viewModel.clearError()
                onBack()
            }
        )
    }

    if (decompileState.isDecompiling) {
        DecompilingDialog()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = editorState.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { editorViewModel.openSearch() },
                        enabled = editorState.isEditorReady
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "Search",
                            tint = if (editorState.isEditorReady) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurface.copy(0.38f)
                        )
                    }
                    SimpleMoreMenu(
                        state = editorState,
                        viewModel = editorViewModel
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        bottomBar = {
            EditorStatusBar(state = editorState, viewModel = editorViewModel)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (editorState.isLoading || decompileState.isDecompiling) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Box(modifier = Modifier.weight(1f)) {
                EditorWebView(
                    viewModel = editorViewModel,
                    modifier = Modifier.fillMaxSize()
                )
                SearchReplacePanel(
                    state = editorState,
                    viewModel = editorViewModel,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}