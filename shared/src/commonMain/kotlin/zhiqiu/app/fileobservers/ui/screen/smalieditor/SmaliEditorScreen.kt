package zhiqiu.app.fileobservers.ui.screen.smalieditor

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.editor_read_failed
import fileobserverskm.shared.generated.resources.editor_save_failed
import fileobserverskm.shared.generated.resources.editor_saved
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import zhiqiu.app.fileobservers.ui.component.MacProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.uniqueScreenKey
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import zhiqiu.app.fileobservers.core.util.DecompilerUtils
import zhiqiu.app.fileobservers.core.util.SmaliCodeHelper
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.app.fileobservers.ui.screen.iranalyzer.IrAnalysisScreen
import zhiqiu.app.fileobservers.ui.screen.smalinativeeditor.JavaDecompileNativeScreen
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.core.util.SmaliMember
import zhiqiu.app.fileobservers.core.util.SmaliMemberType
import zhiqiu.app.fileobservers.ui.screen.ai.AiViewModelHolder
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.DecompileModeDialog
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.SavingDialog
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.SmaliAiSidePanel
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.SmaliCodeMenuDialog
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.SmaliEditorTopBar
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.SmaliMembersDialog
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.UnsavedChangesDialog
import zhiqiu.app.fileobservers.ui.screen.texteditor.EditorError
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.EditorStatusBar
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.EditorWebView
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.SearchReplacePanel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class SmaliEditorScreen(
    val dexPath: String,
    val className: String
) : Screen {

    override val key = uniqueScreenKey

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val settingsRepository = LocalSettingsRepository.current
        val isDarkTheme = settingsRepository.isDarkTheme()
        val decompileType by settingsRepository.decompileType.collectAsState(initial = SettingsRepository.VALUE_DECOMPILE_JADX)
        val decompileJadxMode by settingsRepository.decompileJadxMode.collectAsState(initial = SettingsRepository.VALUE_JADX_MODE_AUTO)
        val javaDecompileEngine by settingsRepository.javaDecompileEngine.collectAsState(initial = SettingsRepository.VALUE_JAVA_ENGINE_WEBVIEW)
        SmaliEditorScreenContent(
            dexPath = dexPath,
            className = className,
            isDarkTheme = isDarkTheme,
            onBack = { navigator.pop() },
            onNavigateToDecompile = { type, mode ->
                if (javaDecompileEngine == SettingsRepository.VALUE_JAVA_ENGINE_NATIVE) {
                    navigator.push(JavaDecompileNativeScreen(dexPath, className, type, mode))
                } else {
                    navigator.push(JavaDecompileScreen(dexPath, className, type, mode))
                }
            },
            onNavigateToIrAnalysis = {
                navigator.push(IrAnalysisScreen(dexPath, className))
            },
            decompileType = decompileType,
            decompileJadxMode = decompileJadxMode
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

@Composable
fun SmaliEditorScreenContent(
    dexPath: String,
    className: String,
    isDarkTheme: Boolean = false,
    onBack: () -> Unit,
    onNavigateToDecompile: (DecompilerUtils.DecompilerType, DecompilerUtils.JadxMode) -> Unit = { _, _ -> },
    onNavigateToIrAnalysis: () -> Unit = {},
    decompileType: String = SettingsRepository.VALUE_DECOMPILE_JADX,
    decompileJadxMode: String = SettingsRepository.VALUE_JADX_MODE_AUTO,
    editorViewModel: TextEditorViewModel = remember { TextEditorViewModel() },
    viewModel: SmaliEditorViewModel = remember { SmaliEditorViewModel(editorViewModel) }
) {
    val editorState by editorViewModel.state.collectAsState()
    val smaliState by viewModel.state.collectAsState()
    val toastState = rememberCustomToastState()
    val scope = rememberCoroutineScope()
    var showCodeMenuDialog by remember { mutableStateOf(false) }
    var showDecompileDialog by remember { mutableStateOf(false) }
    var showMembersDialog by remember { mutableStateOf(false) }
    var showUnsavedDialog by remember { mutableStateOf(false) }
    var showAiSidePanel by remember { mutableStateOf(false) }
    var isSavingAndExit by remember { mutableStateOf(false) }
    val isDesktop = !getPlatform().name.startsWith("Android")
    val settingsRepository = LocalSettingsRepository.current
    val aiViewModel = remember { AiViewModelHolder.getViewModel() }

    val currentJadxMode = when (decompileJadxMode) {
        SettingsRepository.VALUE_JADX_MODE_RESTRUCTURE -> DecompilerUtils.JadxMode.RESTRUCTURE
        SettingsRepository.VALUE_JADX_MODE_SIMPLE -> DecompilerUtils.JadxMode.SIMPLE
        SettingsRepository.VALUE_JADX_MODE_FALLBACK -> DecompilerUtils.JadxMode.FALLBACK
        else -> DecompilerUtils.JadxMode.AUTO
    }
    val navigateWithCurrentDecompileSettings = {
        onNavigateToDecompile(DecompilerUtils.DecompilerType.JADX, currentJadxMode)
    }

    val savedMsg = stringResource(Res.string.editor_saved)
    val saveFailedMsg = stringResource(Res.string.editor_save_failed)
    val readFailedMsg = stringResource(Res.string.editor_read_failed)

    LaunchedEffect(dexPath, className) {
        viewModel.loadSmaliFromDex(dexPath, className)
    }

    LaunchedEffect(isDarkTheme) {
        editorViewModel.setDarkTheme(isDarkTheme)
    }

    LaunchedEffect(editorState.isEditorReady, editorState.fileName) {
        if (editorState.isEditorReady && editorState.fileName.endsWith(".smali", ignoreCase = true)) {
            editorViewModel.setLanguage("smali")
        }
    }

    LaunchedEffect(Unit) {
        editorViewModel.events.collect { event ->
            when (event) {
                is TextEditorViewModel.EditorEvent.ShowSnackbar -> {
                    toastState.show(event.message)
                }
                is TextEditorViewModel.EditorEvent.NavigateBack -> onBack()
            }
        }
    }

    DisposableEffect(viewModel, savedMsg, saveFailedMsg) {
        editorViewModel.customSaveHandler = {
            viewModel.saveSmaliToDex { success ->
                toastState.show(if (success) savedMsg else saveFailedMsg)
            }
        }
        onDispose { editorViewModel.customSaveHandler = null }
    }

    val handleBack = {
        if (editorState.isModified && !editorState.isReadOnly) {
            showUnsavedDialog = true
        } else {
            onBack()
        }
    }
    val appendSmaliContext = { title: String, content: String ->
        aiViewModel.appendToInput("### $title\n```smali\n$content\n```")
        showAiSidePanel = true
    }
    val appendSelectionToAi = {
        val selection = editorState.selectionInfo?.text.orEmpty()
        if (selection.isBlank()) {
            toastState.show("No selection")
        } else {
            appendSmaliContext("选区里的 smali 代码", selection)
        }
    }
    val appendCurrentMemberToAi = {
        val cursorLine = editorState.cursorInfo.line
        val member = smaliState.members.lastOrNull {
            it.type == SmaliMemberType.METHOD && it.line <= cursorLine
        }
        if (member == null) {
            toastState.show("当前光标不在方法里")
        } else {
            editorViewModel.getCurrentContent { content ->
                val memberText = content?.let { extractSmaliMemberText(it, member, smaliState.members) }.orEmpty()
                if (memberText.isBlank()) {
                    toastState.show("没有拿到当前方法代码")
                } else {
                    scope.launch {
                        toastState.show("正在反编译 Java...")
                        val targetClassName = smaliState.className.ifBlank { className }
                        val javaMethod = runCatching {
                            withContext(Dispatchers.IO) {
                                val javaCode = DecompilerUtils.decompileWithJadx(
                                    dexFile = File(dexPath),
                                    className = targetClassName,
                                    mode = currentJadxMode
                                )
                                SmaliCodeHelper.extractJavaMethod(javaCode, member, targetClassName)
                            }
                        }.getOrNull()

                        val methodTitle = "${member.name}${member.descriptor}".trim()
                        aiViewModel.appendToInput(
                            buildString {
                                appendLine("### $methodTitle 方法的 smali 代码")
                                appendLine("```smali")
                                appendLine(memberText)
                                appendLine("```")
                                if (!javaMethod.isNullOrBlank()) {
                                    appendLine()
                                    appendLine("### $methodTitle 对应的 Java 代码")
                                    appendLine("```java")
                                    appendLine(javaMethod)
                                    appendLine("```")
                                }
                            }
                        )
                        showAiSidePanel = true
                        if (javaMethod.isNullOrBlank()) {
                            toastState.show("没匹配到对应的 Java 方法")
                        }
                    }
                }
            }
        }
    }
    val appendCurrentFileToAi = {
        editorViewModel.getCurrentContent { content ->
            if (content.isNullOrBlank()) {
                toastState.show("No file content")
            } else {
                appendSmaliContext("${editorState.fileName.ifBlank { smaliState.className }} 的 smali 代码", content)
            }
        }
    }
    if (showUnsavedDialog) {
        UnsavedChangesDialog(
            onDismiss = { showUnsavedDialog = false },
            onSaveAndExit = {
                showUnsavedDialog = false
                isSavingAndExit = true
                viewModel.saveSmaliToDex { success ->
                    isSavingAndExit = false
                    if (success) onBack()
                }
            },
            onDiscardAndExit = {
                showUnsavedDialog = false
                onBack()
            }
        )
    }

    if (isSavingAndExit) {
        SavingDialog()
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            SmaliEditorTopBar(
                editorState = editorState,
                editorViewModel = editorViewModel,
                onBackClick = handleBack,
                onDecompileClick = navigateWithCurrentDecompileSettings,
                onDecompileLongClick = { showDecompileDialog = true },
                onIrAnalysisClick = onNavigateToIrAnalysis,
                onTitleClick = { showMembersDialog = true },
                onCodeMenuClick = { showCodeMenuDialog = true },
                onAiClick = { showAiSidePanel = !showAiSidePanel }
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
            if (editorState.isLoading) {
                MacProgressIndicator(progress = null, modifier = Modifier.fillMaxWidth())
            }

            editorState.error?.let { error ->
                val errorMsg = when (error) {
                    is EditorError.ReadFailed -> readFailedMsg.format(error.message)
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
                Row(modifier = Modifier.weight(1f)) {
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
                    if (isDesktop && showAiSidePanel) {
                        SmaliAiSidePanel(
                            onClose = { showAiSidePanel = false },
                            onAddSelection = appendSelectionToAi,
                            onAddCurrentMember = appendCurrentMemberToAi,
                            onAddCurrentFile = appendCurrentFileToAi,
                            viewModel = aiViewModel
                        )
                    }
                }
            }
        }
    }

        if (isDesktop && showCodeMenuDialog) {
            SmaliCodeMenuDialog(
                onDismiss = { showCodeMenuDialog = false },
                onDecompileClick = {
                    showCodeMenuDialog = false
                    navigateWithCurrentDecompileSettings()
                },
                onDecompileLongClick = {
                    showCodeMenuDialog = false
                    showDecompileDialog = true
                },
                onIrAnalysisClick = {
                    showCodeMenuDialog = false
                    onNavigateToIrAnalysis()
                },
                onCopySelection = {
                    showCodeMenuDialog = false
                    editorViewModel.copySelection()
                },
                onJumpToLine = {
                    showCodeMenuDialog = false
                    editorViewModel.jumpToLine()
                }
            )
        }
        if (showDecompileDialog) {
            DecompileModeDialog(
                className = smaliState.className.removePrefix("L").removeSuffix(";").replace('/', '.'),
                currentType = decompileType,
                currentJadxMode = decompileJadxMode,
                settingsRepository = settingsRepository,
                onDismiss = { showDecompileDialog = false },
                onSelect = { type, mode ->
                    showDecompileDialog = false
                    onNavigateToDecompile(type, mode)
                }
            )
        }
        if (showMembersDialog) {
            SmaliMembersDialog(
                members = smaliState.members,
                onDismiss = { showMembersDialog = false },
                onMemberClick = { line -> editorViewModel.goToLine(line) }
            )
        }

    }
}

private fun extractSmaliMemberText(
    content: String,
    member: SmaliMember,
    members: List<SmaliMember>
): String {
    val lines = content.lines()
    if (lines.isEmpty()) return ""
    val startIndex = (member.line - 1).coerceIn(0, lines.lastIndex)
    val nextMemberLine = members
        .filter { it.line > member.line }
        .minOfOrNull { it.line }
    val endExclusive = nextMemberLine?.let { (it - 1).coerceAtLeast(startIndex + 1) } ?: lines.size
    return lines.subList(startIndex, endExclusive.coerceAtMost(lines.size)).joinToString("\n").trimEnd()
}