package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.uniqueScreenKey
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow

/** 原生编辑器屏幕 整合编辑器组件、下载功能和性能面板 */
class NativeEditorScreen(private val filePath: String? = null) : Screen {

    override val key = uniqueScreenKey

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        NativeEditorScreenContent(onBack = { navigator.pop() }, initialFilePath = filePath)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NativeEditorScreenContent(
        onBack: () -> Unit,
        initialFilePath: String? = null,
        viewModel: NativeEditorViewModel = remember { NativeEditorViewModel() }
) {
    val state by viewModel.state.collectAsState()

    var showLanguageMenu by remember { mutableStateOf(false) }

    // 首次进入时加载传入的文件；若未指定则回退到项目根目录的 TextView.java
    LaunchedEffect(initialFilePath) {
        if (state.content.lineCount <= 1 && !state.isLoading) {
            viewModel.onEvent(NativeEditorEvent.LoadFile(initialFilePath ?: "TextView.java"))
        }
    }

    Scaffold(
            topBar = {
                TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                        text = state.fileName.ifEmpty { "Native Editor" },
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 14.sp
                                )
                                if (state.isModified) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                            text = "●",
                                            color = MaterialTheme.colorScheme.error,
                                            fontSize = 10.sp
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { onBack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                            }
                        },
                        actions = {
                            Box {
                                TextButton(onClick = { showLanguageMenu = true }) {
                                    Text(state.language.name, fontSize = 12.sp)
                                }
                                DropdownMenu(
                                        expanded = showLanguageMenu,
                                        onDismissRequest = { showLanguageMenu = false }
                                ) {
                                    EditorLanguage.entries.forEach { language ->
                                        DropdownMenuItem(
                                                text = { Text(language.name, fontSize = 12.sp) },
                                                onClick = {
                                                    viewModel.onEvent(
                                                            NativeEditorEvent.LanguageChanged(
                                                                    language
                                                            )
                                                    )
                                                    showLanguageMenu = false
                                                }
                                        )
                                    }
                                }
                            }

                            // 只读 / 编辑模式切换
                            IconButton(
                                    onClick = {
                                        viewModel.onEvent(NativeEditorEvent.ToggleReadOnly)
                                    }
                            ) {
                                Icon(
                                        imageVector =
                                                if (state.isReadOnly) Icons.Outlined.Lock
                                                else Icons.Outlined.Edit,
                                        contentDescription =
                                                if (state.isReadOnly) "只读模式（点击切换为可编辑）"
                                                else "可编辑模式（点击切换为只读）",
                                        tint = MaterialTheme.colorScheme.onSurface
                                )
                            }

                        },
                        colors =
                                TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                                )
                )
            }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (state.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            state.error?.let { error ->
                Row(
                        modifier =
                                Modifier.fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.errorContainer)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                            text = error,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier =
                                    Modifier.weight(1f)
                                            .heightIn(max = 160.dp)
                                            .verticalScroll(rememberScrollState())
                    )
                    IconButton(onClick = { viewModel.onEvent(NativeEditorEvent.DismissError) }) {
                        Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "关闭错误提示",
                                tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                NativeCodeEditor(
                        state = state,
                        onLineContentChange = { lineIndex, newLineText ->
                            viewModel.onEvent(
                                    NativeEditorEvent.LineContentChanged(lineIndex, newLineText)
                            )
                        },
                        onCursorChange = { line, column ->
                            viewModel.onEvent(NativeEditorEvent.CursorMoved(line, column))
                        },
                        onEnterKey = { line, column ->
                            viewModel.onEvent(NativeEditorEvent.EnterPressed(line, column))
                        },
                        onSelectionStarted = { line, col ->
                            viewModel.onEvent(NativeEditorEvent.SelectionStarted(line, col))
                        },
                        onSelectionUpdated = { line, col ->
                            viewModel.onEvent(NativeEditorEvent.SelectionUpdated(line, col))
                        },
                        onSelectWord = { line, col ->
                            viewModel.onEvent(NativeEditorEvent.SelectWord(line, col))
                        },
                        onSelectionHandleDragged = { anchorLine, anchorCol, dragLine, dragCol ->
                            viewModel.onEvent(
                                    NativeEditorEvent.SelectionHandleDragged(
                                            anchorLine,
                                            anchorCol,
                                            dragLine,
                                            dragCol
                                    )
                            )
                        },
                        onSelectionCleared = {
                            viewModel.onEvent(NativeEditorEvent.SelectionCleared)
                        },
                        onFontSizeChanged = {
                            viewModel.onEvent(NativeEditorEvent.FontSizeChanged(it))
                        },
                        highlightCache = viewModel.highlightCache,
                        theme =
                                if (MaterialTheme.colorScheme.background.red < 0.5f) {
                                    EditorTheme.dark()
                                } else {
                                    EditorTheme.light()
                                },
                        modifier = Modifier.fillMaxSize()
                )
            }

            if (state.performanceMetrics.lineCount > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                PerformancePanel(
                        metrics = state.performanceMetrics,
                        theme =
                                if (MaterialTheme.colorScheme.background.red < 0.5f) {
                                    EditorTheme.dark()
                                } else {
                                    EditorTheme.light()
                                },
                        modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
