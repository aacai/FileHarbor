package zhiqiu.app.fileobservers.ui.screen.xmleditor

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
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
import androidx.compose.ui.text.style.TextOverflow
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.uniqueScreenKey
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.util.AndroidResourceDecoder
import zhiqiu.app.fileobservers.core.util.BinaryXmlPatcher
import zhiqiu.app.fileobservers.core.util.ResourceIdResolver
import zhiqiu.app.fileobservers.core.util.diffAndBuildPatches
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.component.CustomToastHost
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.ResourceLookupDialog
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.EditorStatusBar
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.EditorWebView
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.SearchReplacePanel
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.SimpleMoreMenu
import java.io.File

data class BinaryXmlEditorScreen(
    val binaryXmlPath: String,
    val apkPath: String
) : Screen {

    override val key = uniqueScreenKey

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val settingsRepository = LocalSettingsRepository.current
        val isDarkTheme = settingsRepository.isDarkTheme()
        BinaryXmlEditorScreenContent(
            binaryXmlPath = binaryXmlPath,
            apkPath = apkPath,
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
fun BinaryXmlEditorScreenContent(
    binaryXmlPath: String,
    apkPath: String,
    isDarkTheme: Boolean = false,
    onBack: () -> Unit,
    editorViewModel: TextEditorViewModel = remember { TextEditorViewModel() }
) {
    val editorState by editorViewModel.state.collectAsState()
    val toastState = rememberCustomToastState()
    val scope = rememberCoroutineScope()
    var showResourceLookup by remember { mutableStateOf(false) }
    var showUnsavedDialog by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    var originalBinaryBytes by remember { mutableStateOf<ByteArray?>(null) }
    var originalDecodedXml by remember { mutableStateOf<String?>(null) }
    var patcher by remember { mutableStateOf<BinaryXmlPatcher?>(null) }

    LaunchedEffect(binaryXmlPath, apkPath) {
        withContext(Dispatchers.IO) {
            val binaryFile = File(binaryXmlPath)
            if (!binaryFile.exists()) return@withContext

            val bytes = binaryFile.readBytes()
            originalBinaryBytes = bytes

            val resourceTable = ResourceIdResolver.getResourceTable(apkPath)
            val decoded = AndroidResourceDecoder.decodeBinaryXml(binaryFile, resourceTable)
            originalDecodedXml = decoded

            val p = BinaryXmlPatcher(bytes)
            patcher = p

            val fileName = binaryFile.name
            editorViewModel.loadContent(decoded, fileName, readOnly = false)
        }
    }

    LaunchedEffect(isDarkTheme) {
        editorViewModel.setDarkTheme(isDarkTheme)
    }

    LaunchedEffect(editorState.isEditorReady) {
        if (editorState.isEditorReady) {
            editorViewModel.setLanguage("xml")
        }
    }

    LaunchedEffect(Unit) {
        editorViewModel.events.collect { event ->
            when (event) {
                is TextEditorViewModel.EditorEvent.ShowSnackbar -> toastState.show(event.message)
                is TextEditorViewModel.EditorEvent.NavigateBack -> onBack()
            }
        }
    }

    DisposableEffect(Unit) {
        editorViewModel.customSaveHandler = {
            scope.launch {
                isSaving = true
                val origBytes = originalBinaryBytes
                val origXml = originalDecodedXml
                val p = patcher
                if (origBytes == null || origXml == null || p == null) {
                    toastState.show("二进制 XML 数据丢失")
                    isSaving = false
                    return@launch
                }

                editorViewModel.getCurrentContent { editedXml ->
                    if (editedXml == null) {
                        scope.launch {
                            toastState.show("无法获取编辑内容")
                            isSaving = false
                        }
                        return@getCurrentContent
                    }
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            runCatching {
                                val (patches, errors) = diffAndBuildPatches(origXml, editedXml, p, apkPath)
                                if (errors.isNotEmpty()) {
                                    throw IllegalArgumentException("资源引用不存在: ${errors.joinToString(", ")}")
                                }
                                if (patches.isEmpty()) {
                                    return@runCatching false
                                }
                                val patched = p.applyPatches(patches)
                                File(binaryXmlPath).writeBytes(patched)

                                originalBinaryBytes = patched
                                patcher = BinaryXmlPatcher(patched)
                                originalDecodedXml = editedXml
                                true
                            }
                        }
                        result.onSuccess { changed ->
                            if (changed) {
                                toastState.show("已保存")
                                editorViewModel.markAsSaved()
                            } else {
                                toastState.show("内容无变更")
                            }
                        }.onFailure { e ->
                            toastState.show("保存失败: ${e.message}")
                        }
                        isSaving = false
                    }
                }
            }
        }
        onDispose { editorViewModel.customSaveHandler = null }
    }

    val handleBack = {
        if (editorState.isModified) {
            showUnsavedDialog = true
        } else {
            onBack()
        }
    }

    if (showUnsavedDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showUnsavedDialog = false },
            title = { Text("未保存的更改") },
            text = { Text("有未保存的修改，要丢弃吗？") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    showUnsavedDialog = false
                    onBack()
                }) { Text("丢弃") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showUnsavedDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    if (showResourceLookup) {
        ResourceLookupDialog(
            onDismiss = { showResourceLookup = false },
            onSearch = { query -> ResourceIdResolver.search(apkPath, query) },
            onLookupId = { hex -> ResourceIdResolver.lookupHex(apkPath, hex) }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
                        IconButton(onClick = { handleBack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { editorViewModel.saveFile() },
                            enabled = editorState.isEditorReady && editorState.isModified && !isSaving
                        ) {
                            Icon(
                                Icons.Default.Save,
                                contentDescription = "Save",
                                tint = if (editorState.isModified && !isSaving)
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface.copy(0.38f)
                            )
                        }
                        IconButton(
                            onClick = { showResourceLookup = true },
                            enabled = editorState.isEditorReady
                        ) {
                            Icon(
                                Icons.Default.Translate,
                                contentDescription = "Resource Lookup",
                                tint = if (editorState.isEditorReady) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurface.copy(0.38f)
                            )
                        }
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
                        SimpleMoreMenu(state = editorState, viewModel = editorViewModel)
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
                if (editorState.isLoading || isSaving) {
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

        CustomToastHost(toastState = toastState)
    }
}
