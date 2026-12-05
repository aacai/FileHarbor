package zhiqiu.app.fileobservers.ui.screen.smalieditor.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SmartToy
import zhiqiu.app.fileobservers.ui.m3.AssistChip
import zhiqiu.app.fileobservers.ui.m3.HorizontalDivider
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.basic.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.ui.screen.ai.AiViewModel
import zhiqiu.app.fileobservers.ui.screen.ai.AiViewModelHolder
import zhiqiu.app.fileobservers.ui.screen.ai.components.ChatInputBar
import zhiqiu.app.fileobservers.ui.screen.ai.components.ChatMessageBubble

@Composable
fun SmaliAiSidePanel(
    onClose: () -> Unit,
    onAddSelection: () -> Unit,
    onAddCurrentMember: () -> Unit,
    onAddCurrentFile: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AiViewModel = AiViewModelHolder.getViewModel()
) {
    val state by viewModel.state.collectAsState()
    val inputText by viewModel.inputText.collectAsState()
    val listState = rememberLazyListState()
    val currentConversation = state.conversations.find { it.id == state.currentConversationId }
    val messages = currentConversation?.messages.orEmpty()
    val currentModel = state.existingModelConfigs.getOrNull(state.selectedModelIndex)
    val density = LocalDensity.current
    var panelWidth by remember { mutableStateOf(420.dp) }
    var inputExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(panelWidth)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = ResizeHandleWidth),
            color = OinkTheme.colors.surface,
            border = BorderStroke(1.dp, OinkTheme.colors.line)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.SmartToy, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(
                            text = "AI 侧栏",
                            style = OinkTheme.textStyles.label.copy(color = LocalContentColor.current)
                        )
                        BasicText(
                            text = currentModel?.modelName ?: "未选择模型",
                            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { viewModel.createConversation() }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "新建对话")
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "关闭")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ContextChip(label = "选区 smali", onClick = onAddSelection)
                    ContextChip(label = "当前方法 smali + Java", onClick = onAddCurrentMember)
                    ContextChip(label = "整个文件 smali", onClick = onAddCurrentFile)
                }

                HorizontalDivider(modifier = Modifier.padding(top = 8.dp))

                if (messages.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        BasicText(
                            text = "把选区、当前方法或整个 smali 加进输入框，然后直接提问。",
                            style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(messages, key = { it.id }) { message ->
                            ChatMessageBubble(
                                message = message,
                                debugModeEnabled = state.debugModeEnabled,
                                onRegenerate = if (!message.isStreaming) {
                                    { viewModel.sendMessage() }
                                } else null,
                                onReadAloud = if (!message.isStreaming && message.content.isNotEmpty()) {
                                    { text -> viewModel.readAloud(text) }
                                } else null,
                                ttsModels = state.existingModelConfigs.filter { it.category == "tts" },
                                selectedTtsModel = state.selectedTtsModelName,
                                onSelectTtsModel = { viewModel.selectTtsModel(it.modelName) }
                            )
                        }
                    }
                }

                ChatInputBar(
                    inputText = inputText,
                    onInputChange = viewModel::onInputTextChange,
                    onSend = {
                        if (state.currentConversationId == null) {
                            viewModel.createConversation()
                        }
                        viewModel.sendMessage()
                    },
                    isLoading = state.isStreaming || state.isSearching,
                    isSearching = state.isSearching,
                    webSearchEnabled = state.webSearchEnabled,
                    onToggleWebSearch = { viewModel.toggleWebSearch() },
                    isOptimizingPrompt = state.isOptimizingPrompt,
                    onOptimizePrompt = { viewModel.optimizePrompt() },
                    selectedImages = state.selectedImages,
                    onRemoveImage = { viewModel.removeImage(it) },
                    showImagePicker = false,
                    expanded = inputExpanded,
                    onToggleExpanded = { inputExpanded = !inputExpanded }
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(ResizeHandleWidth)
                .background(OinkTheme.colors.line.copy(alpha = 0.45f))
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = with(density) { dragAmount.x.toDp() }
                        panelWidth = (panelWidth - delta).coerceIn(MinPanelWidth, MaxPanelWidth)
                    }
                }
        )
    }
}

private val ResizeHandleWidth: Dp = 6.dp
private val MinPanelWidth: Dp = 320.dp
private val MaxPanelWidth: Dp = 760.dp

@Composable
private fun ContextChip(
    label: String,
    onClick: () -> Unit
) {
    AssistChip(
        onClick = onClick,
        label = { BasicText(
            text = label,
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current),
            maxLines = 1
        ) }
    )
}
