package zhiqiu.app.fileobservers.ui.screen.ai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.launch
import zhiqiu.app.fileobservers.ui.screen.ai.components.ChatInputBar
import zhiqiu.app.fileobservers.ui.screen.ai.components.ChatMessageBubble
import zhiqiu.app.fileobservers.ui.screen.ai.components.ConversationList

class AiChatScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        AiChatScreenContent(
            onBack = { navigator.pop() },
            onSettings = { navigator.push(AiSettingsScreen()) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiChatScreenContent(
    onBack: () -> Unit,
    onSettings: () -> Unit,
    viewModel: AiViewModel = remember { AiViewModelHolder.getViewModel() }
) {
    val state by viewModel.state.collectAsState()
    val inputText by viewModel.inputText.collectAsState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    var showModelSelector by remember { mutableStateOf(false) }
    var showSettingsHint by remember { mutableStateOf(false) }

    val currentConversation = state.conversations.find { it.id == state.currentConversationId }
    val hasExistingModels = state.existingModelConfigs.isNotEmpty()
    val currentModel = state.existingModelConfigs.getOrNull(state.selectedModelIndex)

    if (showModelSelector) {
        ModelSelectionDialog(
            models = state.existingModelConfigs,
            selectedIndex = state.selectedModelIndex,
            onSelect = { index ->
                state.existingModelConfigs.getOrNull(index)?.let { viewModel.selectModelConfig(it) }
                showModelSelector = false
            },
            onDismiss = { showModelSelector = false }
        )
    }

    if (showSettingsHint) {
        AlertDialog(
            onDismissRequest = { showSettingsHint = false },
            title = { Text("提示") },
            text = { Text("暂无可用模型，请先在设置中添加模型") },
            confirmButton = {
                TextButton(onClick = {
                    showSettingsHint = false
                    onSettings()
                }) { Text("去设置") }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsHint = false }) { Text("取消") }
            }
        )
    }

    LaunchedEffect(state.error) {
        state.error?.let { error ->
            snackbarHostState.showSnackbar(error, duration = SnackbarDuration.Short)
            viewModel.clearError()
        }
    }

    val messageCount = currentConversation?.messages?.size ?: 0
    val lastContentLength = currentConversation?.messages?.lastOrNull()?.content?.length ?: 0

    LaunchedEffect(messageCount) {
        if (messageCount > 0) {
            listState.animateScrollToItem(messageCount - 1)
        }
    }

    LaunchedEffect(lastContentLength) {
        if (messageCount == 0) return@LaunchedEffect
        val firstVisible = listState.firstVisibleItemIndex
        if (firstVisible >= messageCount - 2) {
            listState.animateScrollToItem(messageCount - 1)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.fillMaxWidth(0.82f)) {
                ConversationList(
                    conversations = state.conversations,
                    currentConversationId = state.currentConversationId,
                    onSelectConversation = { id ->
                        viewModel.selectConversation(id)
                        scope.launch { drawerState.close() }
                    },
                    onDeleteConversation = { viewModel.deleteConversation(it) },
                    onNewConversation = {
                        viewModel.createConversation()
                        scope.launch { drawerState.close() }
                    }
                )
            }
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
                TopAppBar(
                    title = {
                        ModelSelectorChip(
                            modelName = if (hasExistingModels) currentModel?.modelName ?: "选择模型" else "暂无模型",
                            onClick = {
                                if (hasExistingModels) showModelSelector = true else showSettingsHint = true
                            }
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            if (hasExistingModels) {
                                viewModel.createConversation()
                            } else {
                                showSettingsHint = true
                            }
                        }) {
                            Icon(Icons.Default.Add, contentDescription = "新建对话")
                        }
                        IconButton(onClick = {
                            scope.launch { drawerState.open() }
                        }) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "对话列表")
                        }
                        IconButton(onClick = onSettings) {
                            Icon(Icons.Default.Settings, contentDescription = "设置")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
            ) {
                if (currentConversation == null || currentConversation.messages.isEmpty()) {
                    WelcomeScreen(
                        modifier = Modifier.weight(1f),
                        hasExistingModels = hasExistingModels,
                        suggestions = state.suggestions,
                        isGeneratingSuggestions = state.isGeneratingSuggestions,
                        onSuggestionClick = { suggestion ->
                            if (state.currentConversationId == null) {
                                viewModel.createConversation()
                            }
                            viewModel.onInputTextChange(suggestion)
                            viewModel.sendMessage()
                        },
                        onRefreshSuggestions = { viewModel.generateSuggestions() }
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        items(currentConversation.messages, key = { it.id }) { message ->
                            ChatMessageBubble(
                                message = message,
                                debugModeEnabled = state.debugModeEnabled,
                                onRegenerate = { viewModel.sendMessage() }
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
                    onOptimizePrompt = { viewModel.optimizePrompt() }
                )
            }
        }
    }
}

@Composable
private fun ModelSelectorChip(
    modelName: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .background(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFF6CA8FF), Color(0xFF9B6BFF))
                        ),
                        shape = RoundedCornerShape(6.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.SmartToy,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = Color.White
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = modelName,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Icon(
                Icons.Default.ArrowDropDown,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeScreen(
    modifier: Modifier = Modifier,
    hasExistingModels: Boolean,
    suggestions: List<String> = emptyList(),
    isGeneratingSuggestions: Boolean = false,
    onSuggestionClick: (String) -> Unit,
    onRefreshSuggestions: () -> Unit = {}
) {
    val iconList = listOf(
        Icons.Default.Code,
        Icons.Default.Bolt,
        Icons.Default.Palette,
        Icons.Default.MenuBook,
        Icons.Default.Translate,
        Icons.Default.AutoAwesome
    )
    val titleList = listOf(
        "帮我写代码",
        "调试分析",
        "写作创作",
        "学习教育",
        "翻译润色",
        "生活助手"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // 渐变 AI 图标
        Box(
            modifier = Modifier
                .size(84.dp)
                .background(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF6CA8FF), Color(0xFF9B6BFF))
                    ),
                    shape = RoundedCornerShape(28.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.SmartToy,
                contentDescription = null,
                modifier = Modifier.size(44.dp),
                tint = Color.White
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "你好，我是 AI 助手",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.SemiBold
            ),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (hasExistingModels) "有什么可以帮你的？" else "请先在设置中添加模型",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        if (hasExistingModels) {
            Spacer(modifier = Modifier.height(32.dp))

            if (suggestions.isEmpty() && isGeneratingSuggestions) {
                Text(
                    text = "正在生成推荐...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            } else if (suggestions.isEmpty()) {
                TextButton(onClick = onRefreshSuggestions) {
                    Text("点击生成推荐")
                }
            } else {
                // 2 列卡片网格
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    maxItemsInEachRow = 2
                ) {
                    suggestions.forEachIndexed { index, prompt ->
                        val icon = iconList[index % iconList.size]
                        val title = titleList[index % titleList.size]
                        SuggestionCard(
                            item = SuggestionItem(icon, title, "", prompt),
                            modifier = Modifier.weight(1f),
                            onClick = { onSuggestionClick(prompt) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                IconButton(
                    onClick = onRefreshSuggestions,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "刷新推荐",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private data class SuggestionItem(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val desc: String,
    val prompt: String,
)

@Composable
private fun SuggestionCard(
    item: SuggestionItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(96.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    item.icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Column {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = item.desc,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ModelSelectionDialog(
    models: List<AiModelConfig>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择模型") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (models.isEmpty()) {
                    Text(
                        text = "暂无可用模型",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    models.forEachIndexed { index, config ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(index) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (index == selectedIndex) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(
                                            brush = Brush.linearGradient(
                                                listOf(Color(0xFF6CA8FF), Color(0xFF9B6BFF))
                                            ),
                                            shape = RoundedCornerShape(10.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.SmartToy,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = Color.White
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = config.modelName,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "${config.providerName} · ${config.apiFormat}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (index == selectedIndex) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        if (index < models.size - 1) {
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}
