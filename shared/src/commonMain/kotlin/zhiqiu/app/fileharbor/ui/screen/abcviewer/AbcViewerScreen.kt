package zhiqiu.app.fileharbor.ui.screen.abcviewer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import zhiqiu.applewidgets.kmp.oink.form.OinkTextField
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.app.fileharbor.ui.component.MessageDialog
import zhiqiu.app.fileharbor.ui.m3.IconButton
import zhiqiu.app.fileharbor.ui.m3.MaterialTheme
import zhiqiu.app.fileharbor.ui.m3.Scaffold
import zhiqiu.app.fileharbor.ui.m3.Text
import zhiqiu.app.fileharbor.ui.m3.TextButton
import zhiqiu.app.fileharbor.ui.m3.TopAppBar
import zhiqiu.app.fileharbor.ui.screen.soviewer.components.HexEditorPanel

private enum class AbcTab { DISASM, METHODS, HEX }

/** 方舟字节码（.abc）查看器：pandasm 反汇编 + 方法偏移联动 + 字节级 Hex 定点补丁。 */
@Composable
fun AbcViewerScreenContent(
    abcPath: String,
    onBack: () -> Unit,
    viewModel: AbcViewerViewModel = remember(abcPath) { AbcViewerViewModel() },
) {
    val state = viewModel.state
    val hexState by viewModel.hexViewModel.state.collectAsState()
    val scope = rememberCoroutineScope()
    val fileName = remember(abcPath) { abcPath.substringAfterLast('/') }
    var dialogMessage by remember { mutableStateOf<String?>(null) }
    var showClasses by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf(AbcTab.DISASM) }

    LaunchedEffect(abcPath) { viewModel.load(abcPath) }
    LaunchedEffect(Unit) {
        viewModel.hexViewModel.events.collect { event ->
            when (event) {
                is zhiqiu.app.fileharbor.ui.screen.soviewer.SoViewerViewModel.SoEvent.SaveResult ->
                    dialogMessage = event.message
            }
        }
    }

    val base = remember(abcPath) { abcPath.substringBeforeLast('.', abcPath) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(fileName, maxLines = 1)
                        if (state.summary.isNotEmpty()) {
                            Text(state.summary, style = OinkTheme.textStyles.caption, maxLines = 1)
                        }
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Text("←") } },
                actions = {
                    if (state.classes.isNotEmpty()) {
                        TextButton(onClick = { showClasses = !showClasses }) {
                            Text("类 ${state.classes.size}")
                        }
                    }
                    TextButton(onClick = {
                        scope.launch { dialogMessage = viewModel.exportPa("$base.pa") }
                    }) { Text("导出 .pa") }
                    if (tab == AbcTab.HEX && hexState.patchCount > 0) {
                        TextButton(onClick = { viewModel.hexViewModel.savePatches() }) {
                            Text("保存(${hexState.patchCount})")
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AbcTab.entries.forEach { item ->
                    val label = when (item) {
                        AbcTab.DISASM -> "反汇编"
                        AbcTab.METHODS -> "方法偏移"
                        AbcTab.HEX -> "Hex 补丁"
                    }
                    val active = tab == item
                    TextButton(onClick = { tab = item }) {
                        Text(if (active) "[$label]" else label)
                    }
                }
            }
            if (tab == AbcTab.DISASM || tab == AbcTab.METHODS) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OinkTextField(
                        value = filter,
                        onValueChange = { filter = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = "过滤方法名/包名",
                    )
                    TextButton(onClick = {
                        scope.launch {
                            if (tab == AbcTab.DISASM) viewModel.query(filter)
                            else viewModel.queryMethods(filter)
                        }
                    }) { Text("过滤") }
                }
                val status = if (tab == AbcTab.DISASM) state.status else state.methodStatus
                if (status.isNotEmpty()) {
                    Text(
                        status,
                        style = OinkTheme.textStyles.caption,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        maxLines = 2,
                    )
                }
            }
            Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                when {
                    state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("正在解析方舟字节码…")
                    }
                    state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(state.error.orEmpty())
                    }
                    tab == AbcTab.HEX -> HexEditorPanel(hexState, viewModel.hexViewModel)
                    showClasses -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(state.classes.size) { i ->
                            val cls = state.classes[i]
                            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                                BasicText(
                                    text = cls.descriptor,
                                    style = TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                )
                                Text("方法 ${cls.methods} · 字段 ${cls.fields}", style = OinkTheme.textStyles.caption)
                            }
                        }
                    }
                    tab == AbcTab.METHODS -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(state.methods.size) { i ->
                            val m = state.methods[i]
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .background(
                                        if (m.codeOff > 0L) OinkTheme.colors.wellHi else OinkTheme.colors.surface,
                                    )
                                    .then(
                                        if (m.codeOff > 0L) Modifier.clickable {
                                            viewModel.jumpToAddress(m.codeOff)
                                            tab = AbcTab.HEX
                                        } else Modifier,
                                    ),
                            ) {
                                BasicText(
                                    text = "${m.name}  @${m.descriptor}",
                                    style = TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                )
                                Text(
                                    if (m.codeOff > 0L) {
                                        "codeOff=0x${m.codeOff.toString(16).uppercase()} · len=${m.codeLen} · insns=${m.insns}"
                                    } else {
                                        "无字节码（abstract/native）"
                                    },
                                    style = OinkTheme.textStyles.caption,
                                )
                            }
                        }
                    }
                    else -> {
                        val scroll = rememberScrollState()
                        SelectionContainer(
                            modifier = Modifier
                                .fillMaxSize()
                                .horizontalScroll(scroll)
                                .padding(12.dp),
                        ) {
                            BasicText(
                                text = state.text,
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
    dialogMessage?.let { msg ->
        MessageDialog(
            title = "ABC",
            message = msg,
            confirmLabel = "确定",
            onConfirm = { dialogMessage = null },
        )
    }
}
