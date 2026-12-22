package zhiqiu.app.fileharbor.ui.screen.smalinativeeditor
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WrapText
import zhiqiu.app.fileharbor.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.IconButton
import zhiqiu.app.fileharbor.ui.m3.LinearProgressIndicator
import zhiqiu.app.fileharbor.ui.m3.Scaffold
import zhiqiu.app.fileharbor.ui.m3.TopAppBar
import zhiqiu.app.fileharbor.ui.m3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.editor_annotate_resources
import fileharbor.shared.generated.resources.editor_go_to_line
import fileharbor.shared.generated.resources.editor_resource_lookup
import fileharbor.shared.generated.resources.editor_search_hint
import fileharbor.shared.generated.resources.editor_word_wrap_off
import fileharbor.shared.generated.resources.editor_word_wrap_on
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.core.util.DecompilerUtils
import zhiqiu.app.fileharbor.core.util.ResourceIdResolver
import zhiqiu.app.fileharbor.data.EditorDocuments
import zhiqiu.app.fileharbor.data.EditorSessionStore
import zhiqiu.app.fileharbor.getPlatform
import zhiqiu.app.fileharbor.ui.component.rememberCustomToastState
import zhiqiu.app.fileharbor.ui.component.ResponsiveTopBarActions
import zhiqiu.app.fileharbor.ui.component.TopBarItem
import zhiqiu.app.fileharbor.ui.navigation.LocalSettingsRepository
import zhiqiu.codeeditor.render.EditorTheme

import zhiqiu.codeeditor.components.NativeEditorStatusBar
import zhiqiu.codeeditor.components.NativeGoToLineDialog
import zhiqiu.codeeditor.components.NativeSearchReplacePanel
import zhiqiu.app.fileharbor.ui.screen.smalieditor.components.DecompileErrorDialog
import zhiqiu.app.fileharbor.ui.screen.smalieditor.components.DecompilingDialog
import zhiqiu.app.fileharbor.ui.screen.smalieditor.components.ResourceLookupDialog
import zhiqiu.app.fileharbor.ui.screen.texteditor.ApplyEditorFontSetting
import zhiqiu.app.fileharbor.ui.screen.texteditor.EditorSessionAutosave
import zhiqiu.app.fileharbor.ui.screen.texteditor.cycleEditorFont
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.app.fileharbor.core.util.AppEditorFileBridge
import zhiqiu.codeeditor.NativeEditorViewModel

/**
 * 原生编辑器版「Java 反编译结果查看」（对应 [zhiqiu.app.fileharbor.ui.screen.smalieditor.JavaDecompileScreen]）。
 *
 * 与 web view 版本的差异只是编辑器实现：这里用 zhiqiu.codeeditor.components.NativeCodeEditor + [NativeEditorViewModel] 取代
 * [zhiqiu.app.fileharbor.ui.screen.texteditor.components.EditorWebView] + TextEditorViewModel，
 * 其余反编译/资源注释/资源查找逻辑完全一致（复用 [JavaDecompileNativeViewModel]）。
 */

@Composable
fun JavaDecompileNativeScreenContent(
        dexPath: String,
        className: String,
        decompileType: DecompilerUtils.DecompilerType,
        jadxMode: DecompilerUtils.JadxMode,
        onBack: () -> Unit,
        nativeEditorViewModel: NativeEditorViewModel = remember { NativeEditorViewModel(fileBridge = AppEditorFileBridge) },
        viewModel: JavaDecompileNativeViewModel =
                remember(nativeEditorViewModel) {
                    JavaDecompileNativeViewModel(nativeEditorViewModel)
                }
) {
    val state by nativeEditorViewModel.state.collectAsState()
    val decompileState by viewModel.state.collectAsState()
    ApplyEditorFontSetting(nativeEditorViewModel)
    val toastState = rememberCustomToastState()
    val scope = rememberCoroutineScope()
    val actions = rememberEditorActions(nativeEditorViewModel, toastState)
    val isDesktop = !getPlatform().name.startsWith("Android")
    val settingsRepository = LocalSettingsRepository.current

    var showResourceLookup by remember { mutableStateOf(false) }
    var showGotoLine by remember { mutableStateOf(false) }

    val apkPath = remember(dexPath) { ResourceIdResolver.findApkForDex(dexPath) }
    val actionsEnabled = decompileState.rawJavaCode != null && !decompileState.isDecompiling



    // 反编译结果只读，会话只记「上次看到哪」；两种反编译模式内容不同，各记各的
    val sessionDocumentId =
        remember(dexPath, className, decompileType, jadxMode) {
            EditorDocuments.java(dexPath, className, decompileType.name, jadxMode.name)
        }
    var sessionRestoreIssued by remember { mutableStateOf(false) }

    LaunchedEffect(dexPath, className, apkPath) {
        val session = EditorSessionStore.peek(sessionDocumentId)?.first
        viewModel.decompile(dexPath, className, decompileType, jadxMode, apkPath, session)
        sessionRestoreIssued = true
    }

    EditorSessionAutosave(
        viewModel = nativeEditorViewModel,
        documentId = sessionDocumentId,
        enabled = sessionRestoreIssued,
        persistDraft = false,
    )

    LaunchedEffect(Unit) { nativeEditorViewModel.uiEvents.collect { toastState.show(it) } }

    LaunchedEffect(Unit) { viewModel.toastEvents.collect { toastState.show(it) } }

    val isDark = OinkTheme.colors.bg.red < 0.5f
    val editorTheme = remember(isDark) { if (isDark) EditorTheme.dark() else EditorTheme.light() }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
                topBar = {
                    JavaDecompileNativeTopBar(
                            isWordWrap = state.isWordWrap,
                            fileName = decompileState.fileName,
                            actionsEnabled = actionsEnabled,
                            annotateResources = decompileState.annotateResources,
                            hasApkResources = apkPath != null,
                            onBackClick = onBack,
                            onOpenSearch = {
                                nativeEditorViewModel.onEvent(NativeEditorEvent.OpenSearch)
                            },
                            onGoToLine = { showGotoLine = true },
                            onToggleWordWrap = {
                                nativeEditorViewModel.onEvent(NativeEditorEvent.ToggleWordWrap)
                            },
                            onToggleAnnotate = {
                                viewModel.setAnnotateResources(!decompileState.annotateResources)
                            },
                            onResourceLookup = { showResourceLookup = true }
                    )
                },
                bottomBar = {
                    NativeEditorStatusBar(
                        state = state,
                        onPositionClick = { showGotoLine = true },
                        onFontFamilyClick = {
                            cycleEditorFont(nativeEditorViewModel, settingsRepository, scope)
                        },
                    )
                }
        ) { innerPadding ->
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (decompileState.isDecompiling) {
                    LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth()
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    SharedCodeEditor(
                            state = state,
                            actions = actions,
                            theme = editorTheme,
                            onGotoLine = { showGotoLine = true },
                            modifier = Modifier.fillMaxSize()
                    )

                    NativeSearchReplacePanel(state = state, viewModel = nativeEditorViewModel)
                }
            }
        }

        if (showGotoLine) {
            NativeGoToLineDialog(
                    lineCount = state.content.lineCount,
                    onConfirm = { line ->
                        showGotoLine = false
                        nativeEditorViewModel.onEvent(NativeEditorEvent.GoToLine(line))
                    },
                    onDismiss = { showGotoLine = false }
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

        actions.TranslateDialog()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JavaDecompileNativeTopBar(
        isWordWrap: Boolean,
        fileName: String,
        actionsEnabled: Boolean,
        annotateResources: Boolean,
        hasApkResources: Boolean,
        onBackClick: () -> Unit,
        onOpenSearch: () -> Unit,
        onGoToLine: () -> Unit,
        onToggleWordWrap: () -> Unit,
        onToggleAnnotate: () -> Unit,
        onResourceLookup: () -> Unit,
) {
    // 获取 i18n 字符串
    val searchText = stringResource(Res.string.editor_search_hint)
    val annotateText = stringResource(Res.string.editor_annotate_resources)
    val lookupText = stringResource(Res.string.editor_resource_lookup)
    val goToLineText = stringResource(Res.string.editor_go_to_line)
    val wordWrapText = stringResource(
        if (isWordWrap) Res.string.editor_word_wrap_on else Res.string.editor_word_wrap_off
    )

    val items = buildList {
        add(TopBarItem("search", Icons.Filled.Search, searchText, onOpenSearch, actionsEnabled))
        if (hasApkResources) {
            add(
                TopBarItem(
                    key = "annotate",
                    icon = Icons.Filled.Comment,
                    label = annotateText,
                    onClick = onToggleAnnotate,
                    enabled = actionsEnabled,
                    tint = if (annotateResources) OinkTheme.colors.accent else null,
                )
            )
            add(TopBarItem("lookup", Icons.Filled.AutoStories, lookupText, onResourceLookup, actionsEnabled))
        }
        add(TopBarItem("goto", Icons.AutoMirrored.Filled.KeyboardArrowRight, goToLineText, onGoToLine, actionsEnabled))
        add(TopBarItem("wrap", Icons.Filled.WrapText, wordWrapText, onToggleWordWrap))
    }

    TopAppBar(
            title = {
                BasicText(
                    text = fileName,
                    style = OinkTheme.textStyles.label.copy(fontSize = 14.sp).copy(color = LocalContentColor.current),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = { ResponsiveTopBarActions(items = items) },
            colors =
                    TopAppBarDefaults.topAppBarColors(
                            containerColor = OinkTheme.colors.card
                    )
    )
}
