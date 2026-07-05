package zhiqiu.app.fileobservers.ui.screen.smalieditor

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.uniqueScreenKey
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import zhiqiu.app.fileobservers.core.util.DecompilerUtils
import zhiqiu.app.fileobservers.core.util.ResourceIdResolver
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.ui.component.CustomToastHost
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.DecompileErrorDialog
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.DecompilingDialog
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.JavaDecompileMenuDialog
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.JavaDecompileTopBar
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.ResourceLookupDialog
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.EditorStatusBar
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.EditorWebView
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.SearchReplacePanel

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
    val toastState = rememberCustomToastState()
    var showResourceLookup by remember { mutableStateOf(false) }
    var showMenuDialog by remember { mutableStateOf(false) }
    val apkPath = remember(dexPath) { ResourceIdResolver.findApkForDex(dexPath) }
    val actionsEnabled = decompileState.rawJavaCode != null && !decompileState.isDecompiling
    val isDesktop = !getPlatform().name.startsWith("Android")

    LaunchedEffect(dexPath, className, apkPath) {
        viewModel.decompile(dexPath, className, decompileType, jadxMode, apkPath)
    }

    LaunchedEffect(isDarkTheme) {
        editorViewModel.setDarkTheme(isDarkTheme)
    }

    LaunchedEffect(editorState.isEditorReady, editorState.fileName) {
        if (editorState.isEditorReady && editorState.fileName.endsWith(".java", ignoreCase = true)) {
            editorViewModel.setLanguage("java")
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { message ->
            toastState.show(message)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                JavaDecompileTopBar(
                    editorState = editorState,
                    editorViewModel = editorViewModel,
                    fileName = decompileState.fileName,
                    actionsEnabled = actionsEnabled,
                    annotateResources = decompileState.annotateResources,
                    hasApkResources = apkPath != null,
                    onBackClick = onBack,
                    onMenuClick = { showMenuDialog = true },
                    onToggleAnnotate = {
                        viewModel.setAnnotateResources(!decompileState.annotateResources)
                    },
                    onResourceLookup = { showResourceLookup = true }
                )
            },
            bottomBar = {
                EditorStatusBar(
                    state = editorState,
                    viewModel = editorViewModel,
                    showLanguageSelector = false,
                    fixedLanguageLabel = "Java"
                )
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

        if (isDesktop && showMenuDialog) {
            JavaDecompileMenuDialog(
                annotateResources = decompileState.annotateResources,
                hasApkResources = apkPath != null,
                onDismiss = { showMenuDialog = false },
                onToggleAnnotate = {
                    viewModel.setAnnotateResources(!decompileState.annotateResources)
                },
                onResourceLookup = { showResourceLookup = true },
                onSearch = { editorViewModel.openSearch() },
                onJumpToLine = { editorViewModel.jumpToLine() },
                onToggleWordWrap = { editorViewModel.toggleWordWrap() },
                isWordWrap = editorState.isWordWrap
            )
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

        if (showResourceLookup && apkPath != null) {
            ResourceLookupDialog(
                onDismiss = { showResourceLookup = false },
                onSearch = { query -> ResourceIdResolver.search(apkPath, query) },
                onLookupId = { hex -> ResourceIdResolver.lookupHex(apkPath, hex) }
            )
        }

        CustomToastHost(toastState = toastState)
    }
}
