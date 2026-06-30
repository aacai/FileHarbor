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
import zhiqiu.app.fileobservers.ui.screen.ai.components.ImagePickerSheet
import zhiqiu.app.fileobservers.ui.screen.ai.components.rememberCameraLauncher
import zhiqiu.app.fileobservers.ui.screen.ai.components.rememberImagePickerLauncher
import zhiqiu.app.fileobservers.ui.screen.ai.model.AiMessage
import zhiqiu.app.fileobservers.ui.screen.ai.model.AiRole
import zhiqiu.app.fileobservers.ui.screen.ai.model.MessageDeleteHelper
import org.jetbrains.compose.resources.stringResource
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.ai_chat_hello
import fileobserverskm.shared.generated.resources.ai_chat_how_can_help
import fileobserverskm.shared.generated.resources.ai_chat_no_models
import fileobserverskm.shared.generated.resources.ai_chat_add_model_hint
import fileobserverskm.shared.generated.resources.ai_chat_go_settings
import fileobserverskm.shared.generated.resources.ai_chat_thinking
import fileobserverskm.shared.generated.resources.ai_chat_sending
import fileobserverskm.shared.generated.resources.ai_chat_delete_confirm
import fileobserverskm.shared.generated.resources.ai_chat_delete_single
import fileobserverskm.shared.generated.resources.ai_chat_delete_pair
import fileobserverskm.shared.generated.resources.ai_chat_delete_message
import fileobserverskm.shared.generated.resources.ai_chat_select_model
import fileobserverskm.shared.generated.resources.ai_chat_you_may_also_ask
import fileobserverskm.shared.generated.resources.ai_chat_batch_change
import fileobserverskm.shared.generated.resources.ai_chat_generating_suggestions
import fileobserverskm.shared.generated.resources.ai_chat_click_to_generate
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.delete
import fileobserverskm.shared.generated.resources.close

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
    var pendingDeleteMessage by remember { mutableStateOf<AiMessage?>(null) }
    var showImagePickerSheet by remember { mutableStateOf(false) }

    // 图片选择器
    val imagePickerLauncher = rememberImagePickerLauncher(
        onImageSelected = { imageUrl ->
            viewModel.addImage(imageUrl)
        }
    )

    // 拍照选择器
    val cameraLauncher = rememberCameraLauncher(
        onImageCaptured = { imageUrl ->
            viewModel.addImage(imageUrl)
        }
    )

    // 判断当前模型是否支持图片选择
    val currentModel = state.existingModelConfigs.getOrNull(state.selectedModelIndex)
    val showImagePicker = currentModel?.supportsVision == true || currentModel?.category == "image"

    val currentConversation = state.conversations.find { it.id == state.currentConversationId }
    val hasExistingModels = state.existingModelConfigs.isNotEmpty()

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
            title = { Text(stringResource(Res.string.ai_chat_no_models)) },
            text = { Text(stringResource(Res.string.ai_chat_add_model_hint)) },
            confirmButton = {
                TextButton(onClick = {
                    showSettingsHint = false
                    onSettings()
                }) { Text(stringResource(Res.string.ai_chat_go_settings)) }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsHint = false }) { Text(stringResource(Res.string.cancel)) }
            }
        )
    }

    // 图片选择 BottomSheet
    ImagePickerSheet(
        show = showImagePickerSheet,
        onDismiss = { showImagePickerSheet = false },
        onPickFromGallery = { imagePickerLauncher.launch() },
        onTakePhoto = { cameraLauncher.launch() }
    )

    pendingDeleteMessage?.let { message ->
        val conversationId = state.currentConversationId
        val messages = currentConversation?.messages.orEmpty()
        val canDeletePair = MessageDeleteHelper.canDeleteAsQaPair(messages, message.id)
        val pairCount = MessageDeleteHelper.qaTurnMessageIds(messages, message.id).size

        AlertDialog(
            onDismissRequest = { pendingDeleteMessage = null },
            title = { Text(stringResource(Res.string.ai_chat_delete_message)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        if (canDeletePair) stringResource(Res.string.ai_chat_delete_confirm) else stringResource(Res.string.ai_chat_delete_confirm)
                    )
                    if (canDeletePair) {
                        TextButton(
                            onClick = {
                                conversationId?.let {
                                    viewModel.deleteMessages(it, message.id, includeQaPair = false)
                                }
                                pendingDeleteMessage = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(Res.string.ai_chat_delete_single))
                        }
                        TextButton(
                            onClick = {
                                conversationId?.let {
                                    viewModel.deleteMessages(it, message.id, includeQaPair = true)
                                }
                                pendingDeleteMessage = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                stringResource(Res.string.ai_chat_delete_pair, pairCount),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (!canDeletePair) {
                    TextButton(onClick = {
                        conversationId?.let {
                            viewModel.deleteMessages(it, message.id, includeQaPair = false)
                        }
                        pendingDeleteMessage = null
                    }) {
                        Text(stringResource(Res.string.delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteMessage = null }) { Text(stringResource(Res.string.cancel)) }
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
    val hasFollowUpSection = state.followUpSuggestions.isNotEmpty() || state.isGeneratingFollowUpSuggestions
    val listItemCount = messageCount + if (hasFollowUpSection) 1 else 0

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

    LaunchedEffect(state.followUpSuggestions, state.isGeneratingFollowUpSuggestions) {
        if (hasFollowUpSection && listItemCount > 0) {
            listState.animateScrollToItem(listItemCount - 1)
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
                    onDeleteConversations = { viewModel.deleteConversations(it) },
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
                        onRefreshSuggestions = { viewModel.refreshSuggestions() }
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
                            val ttsModels = state.existingModelConfigs.filter { it.category == "tts" }
                            ChatMessageBubble(
                                message = message,
                                debugModeEnabled = state.debugModeEnabled,
                                onRegenerate = if (!message.isStreaming) {
                                    { viewModel.sendMessage() }
                                } else null,
                                onDelete = if (
                                    !message.isStreaming &&
                                    !state.isStreaming &&
                                    (message.role == AiRole.USER || message.role == AiRole.ASSISTANT)
                                ) {
                                    { pendingDeleteMessage = message }
                                } else null,
                                onReadAloud = if (!message.isStreaming && message.content.isNotEmpty()) {
                                    { text -> viewModel.readAloud(text) }
                                } else null,
                                ttsModels = ttsModels,
                                selectedTtsModel = state.selectedTtsModelName,
                                onSelectTtsModel = { model ->
                                    viewModel.selectTtsModel(model.modelName)
                                }
                            )
                        }
                        if (hasFollowUpSection) {
                            item(key = "follow_up_suggestions") {
                                FollowUpSuggestionsBar(
                                    suggestions = state.followUpSuggestions,
                                    isLoading = state.isGeneratingFollowUpSuggestions,
                                    onSuggestionClick = { suggestion ->
                                        viewModel.onInputTextChange(suggestion)
                                        viewModel.sendMessage()
                                    },
                                    onRefresh = { viewModel.refreshFollowUpSuggestions() }
                                )
                            }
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
                    onAddImage = { showImagePickerSheet = true },
                    onRemoveImage = { viewModel.removeImage(it) },
                    showImagePicker = showImagePicker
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
            text = stringResource(Res.string.ai_chat_hello),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.SemiBold
            ),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (hasExistingModels) stringResource(Res.string.ai_chat_how_can_help) else stringResource(Res.string.ai_chat_add_model_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        if (hasExistingModels) {
            Spacer(modifier = Modifier.height(32.dp))

            if (suggestions.isEmpty() && isGeneratingSuggestions) {
                Text(
                    text = stringResource(Res.string.ai_chat_generating_suggestions),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            } else if (suggestions.isEmpty()) {
                TextButton(onClick = onRefreshSuggestions) {
                    Text(stringResource(Res.string.ai_chat_click_to_generate))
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
                        SuggestionCard(
                            item = SuggestionItem(icon, prompt, "", prompt),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FollowUpSuggestionsBar(
    suggestions: List<String>,
    isLoading: Boolean,
    onSuggestionClick: (String) -> Unit,
    onRefresh: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.ai_chat_you_may_also_ask),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!isLoading && suggestions.isNotEmpty()) {
                IconButton(onClick = onRefresh, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = stringResource(Res.string.ai_chat_batch_change),
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (isLoading) {
            Text(
                text = "正在生成推荐...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                suggestions.forEach { suggestion ->
                    FollowUpSuggestionChip(
                        text = suggestion,
                        onClick = { onSuggestionClick(suggestion) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FollowUpSuggestionChip(
    text: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
        )
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SuggestionCard(
    item: SuggestionItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(88.dp)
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
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    lineHeight = 18.sp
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
        title = { Text(stringResource(Res.string.ai_chat_select_model)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (models.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.ai_chat_no_models),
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
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.close)) }
        }
    )
}
