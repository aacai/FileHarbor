package zhiqiu.app.fileobservers.ui.screen.ai
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import zhiqiu.app.fileobservers.ui.m3.AlertDialog
import zhiqiu.app.fileobservers.ui.m3.CircularProgressIndicator
import zhiqiu.app.fileobservers.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileobservers.ui.m3.FilterChip
import zhiqiu.app.fileobservers.ui.m3.HorizontalDivider
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.OutlinedTextField
import zhiqiu.app.fileobservers.ui.m3.Scaffold
import zhiqiu.app.fileobservers.ui.basic.Surface
import zhiqiu.switcher.PillSwitcher
import zhiqiu.app.fileobservers.ui.m3.TextButton
import zhiqiu.app.fileobservers.ui.m3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import kotlinx.serialization.Serializable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.ai_settings_title
import fileobserverskm.shared.generated.resources.ai_settings_added_models
import fileobserverskm.shared.generated.resources.ai_settings_no_models
import fileobserverskm.shared.generated.resources.ai_settings_chat_models
import fileobserverskm.shared.generated.resources.ai_settings_image_models
import fileobserverskm.shared.generated.resources.ai_settings_asr_models
import fileobserverskm.shared.generated.resources.ai_settings_tts_models
import fileobserverskm.shared.generated.resources.ai_settings_embedding_models
import fileobserverskm.shared.generated.resources.ai_settings_debug
import fileobserverskm.shared.generated.resources.ai_settings_debug_mode
import fileobserverskm.shared.generated.resources.ai_settings_debug_mode_desc
import fileobserverskm.shared.generated.resources.ai_settings_system_prompt
import fileobserverskm.shared.generated.resources.ai_settings_system_prompt_desc

@Serializable
data class AiModelConfig(
    val providerId: String,
    val providerName: String,
    val baseUrl: String,
    val apiKey: String,
    val modelName: String,
    val apiFormat: String,
    val supportsVision: Boolean = false,
    val category: String = "chat"
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AiSettingsScreenContent(
    onBack: () -> Unit,
    viewModel: AiViewModel = remember { AiViewModelHolder.getViewModel() }
) {
    val state by viewModel.state.collectAsState()
    var showAddModelDialog by remember { mutableStateOf(false) }

    val providerConfig = state.providerConfigs[state.selectedProviderId]

    if (showAddModelDialog) {
        AddModelDialog(
            existingModels = state.existingModelConfigs,
            onDismiss = { showAddModelDialog = false },
            onConfirm = { config ->
                viewModel.addModelConfig(config)
                showAddModelDialog = false
            },
            onTest = { config ->
                viewModel.testModelConfig(config)
            },
            isTesting = state.isTestingConnection,
            testResult = state.testResult,
            viewModel = viewModel
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { BasicText(
                    text = stringResource(Res.string.ai_settings_title),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // 已添加的模型列表
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = stringResource(Res.string.ai_settings_added_models),
                    modifier = Modifier.weight(1f),
                    style = OinkTheme.textStyles.h4.copy(color = LocalContentColor.current)
                )
                IconButton(onClick = { showAddModelDialog = true }) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "添加模型",
                        tint = OinkTheme.colors.accent
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (state.existingModelConfigs.isEmpty()) {
                BasicText(
                    text = stringResource(Res.string.ai_settings_no_models),
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                )
            } else {
                val categories = listOf(
                    "chat" to stringResource(Res.string.ai_settings_chat_models),
                    "image" to stringResource(Res.string.ai_settings_image_models),
                    "asr" to stringResource(Res.string.ai_settings_asr_models),
                    "tts" to stringResource(Res.string.ai_settings_tts_models),
                    "embedding" to stringResource(Res.string.ai_settings_embedding_models)
                )
                categories.forEach { (catKey, catLabel) ->
                    val modelsInCat = state.existingModelConfigs.filter { it.category == catKey }
                    if (modelsInCat.isNotEmpty()) {
                        BasicText(
                            text = catLabel,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                            style = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.accent)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            modelsInCat.forEach { config ->
                                val globalIndex = state.existingModelConfigs.indexOf(config)
                                val shortName = config.modelName
                                    .removePrefix("@cf/")
                                    .let { if (it.length > 26) it.take(26) + "…" else it }
                                FilterChip(
                                    selected = config.modelName == providerConfig?.selectedModel,
                                    onClick = { viewModel.selectModelConfig(config) },
                                    label = {
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                BasicText(
                                                    text = shortName,
                                                    style = OinkTheme.textStyles.caption.copy(color = LocalContentColor.current),
                                                    maxLines = 1
                                                )
                                                if (config.supportsVision) {
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Icon(
                                                        Icons.Default.Visibility,
                                                        contentDescription = "支持图像",
                                                        modifier = Modifier.size(11.dp),
                                                        tint = OinkTheme.colors.accent
                                                    )
                                                }
                                            }
                                            BasicText(
                                                text = config.providerName,
                                                style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2)
                                            )
                                        }
                                    },
                                    leadingIcon = if (config.modelName == providerConfig?.selectedModel) {
                                        {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    trailingIcon = {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "删除",
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clickable { viewModel.removeModelConfig(globalIndex) }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            HorizontalDivider()

            Spacer(modifier = Modifier.height(24.dp))

            BasicText(
                text = stringResource(Res.string.ai_settings_debug),
                style = OinkTheme.textStyles.h4.copy(color = LocalContentColor.current)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = stringResource(Res.string.ai_settings_debug_mode),
                        style = OinkTheme.textStyles.bodyLarge.copy(color = LocalContentColor.current)
                    )
                    BasicText(
                        text = stringResource(Res.string.ai_settings_debug_mode_desc),
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                    )
                }
                PillSwitcher(
                    checked = state.debugModeEnabled,
                    onCheckedChange = { viewModel.toggleDebugMode() }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            HorizontalDivider()

            Spacer(modifier = Modifier.height(24.dp))

            // 系统提示词
            BasicText(
                text = stringResource(Res.string.ai_settings_system_prompt),
                style = OinkTheme.textStyles.h4.copy(color = LocalContentColor.current)
            )

            Spacer(modifier = Modifier.height(4.dp))

            BasicText(
                text = stringResource(Res.string.ai_settings_system_prompt_desc),
                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
            )

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SYSTEM_PROMPT_PRESETS.forEach { preset ->
                    val selected = state.systemPrompt.trim() == preset.prompt.trim()
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.updateSystemPrompt(preset.prompt) },
                        label = {
                            Column {
                                BasicText(
                                    text = preset.name,
                                    style = OinkTheme.textStyles.label.copy(color = LocalContentColor.current)
                                )
                                BasicText(
                                    text = preset.description,
                                    style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2)
                                )
                            }
                        },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = state.systemPrompt,
                onValueChange = viewModel::updateSystemPrompt,
                label = { BasicText(
                    text = "System Prompt",
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                maxLines = 14
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun AddModelDialog(
    existingModels: List<AiModelConfig>,
    onDismiss: () -> Unit,
    onConfirm: (AiModelConfig) -> Unit,
    onTest: (AiModelConfig) -> Unit,
    isTesting: Boolean,
    testResult: String?,
    viewModel: AiViewModel
) {
    var selectedProviderIndex by remember { mutableStateOf(-1) }
    var customBaseUrl by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }
    var modelName by remember { mutableStateOf("") }
    var selectedFormat by remember { mutableStateOf("OpenAI") }
    var showProviderDialog by remember { mutableStateOf(false) }
    var showModelPickDialog by remember { mutableStateOf(false) }

    val state by viewModel.state.collectAsState()
    val formats = listOf("OpenAI", "Anthropic")
    val currentProvider = FREE_MODEL_PRESETS.getOrNull(selectedProviderIndex)
    val providerDisplayName = if (selectedProviderIndex == -1) "自定义提供商" else currentProvider?.name ?: ""
    val isLmStudio = currentProvider?.name == "LM Studio"
    val showBaseUrlInput = selectedProviderIndex == -1 || isLmStudio
    val showFetchModelsButton = showBaseUrlInput && customBaseUrl.isNotBlank()

    if (showProviderDialog) {
        ProviderPickDialog(
            onSelect = { index ->
                selectedProviderIndex = index
                // LM Studio 使用默认地址
                if (FREE_MODEL_PRESETS.getOrNull(index)?.name == "LM Studio") {
                    customBaseUrl = FREE_MODEL_PRESETS[index].baseUrl
                } else {
                    customBaseUrl = ""
                }
                viewModel.clearRemoteModels()
                showProviderDialog = false
            },
            onDismiss = { showProviderDialog = false }
        )
    }

    if (showModelPickDialog) {
        val modelsToShow = if (currentProvider?.models?.isNotEmpty() == true) {
            currentProvider.models
        } else {
            state.remoteModels
        }
        ModelPickDialog(
            models = modelsToShow,
            onSelect = { selectedModel ->
                modelName = selectedModel
                showModelPickDialog = false
            },
            onDismiss = { showModelPickDialog = false }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { BasicText(
            text = "添加模型",
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        ) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                // 提供商选择
                BasicText(
                    text = "提供商",
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showProviderDialog = true },
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, OinkTheme.colors.line2)
                ) {
                    BasicText(
                        text = providerDisplayName.ifEmpty { "点击选择提供商" },
                        modifier = Modifier.padding(16.dp),
                        style = OinkTheme.textStyles.body.copy(color = if (providerDisplayName.isEmpty()) {
                            OinkTheme.colors.text2
                        } else {
                            OinkTheme.colors.text
                        })
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // API 地址（自定义提供商或 LM Studio 时显示）
                if (showBaseUrlInput) {
                    OutlinedTextField(
                        value = customBaseUrl,
                        onValueChange = { customBaseUrl = it },
                        label = { BasicText(
                            text = "API 地址",
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        ) },
                        placeholder = { BasicText(
                            text = "http://localhost:1234/v1",
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        ) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // 获取模型列表按钮
                    if (showFetchModelsButton) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = { viewModel.fetchRemoteModels(customBaseUrl) },
                                enabled = !state.isLoadingRemoteModels
                            ) {
                                if (state.isLoadingRemoteModels) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                BasicText(
                                    text = "获取模型列表",
                                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                                )
                            }
                        }

                        // 模型列表错误提示
                        state.remoteModelsError?.let { error ->
                            BasicText(
                                text = error,
                                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.danger)
                            )
                        }

                        // 获取到的模型列表
                        if (state.remoteModels.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            BasicText(
                                text = "点击选择模型 (${state.remoteModels.size} 个可用)",
                                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.accent)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }

                // API Key（LM Studio 不需要）
                if (!isLmStudio) {
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { BasicText(
                            text = "API Key",
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        ) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                } else {
                    BasicText(
                        text = "LM Studio 本地部署无需 API Key",
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // 模型名称
                val presetModels = currentProvider?.models ?: emptyList()
                val hasPresetModels = presetModels.isNotEmpty()

                if (hasPresetModels) {
                    // 有预设模型时显示选择列表
                    BasicText(
                        text = "选择模型",
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showModelPickDialog = true },
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, OinkTheme.colors.line2)
                    ) {
                        BasicText(
                            text = modelName.ifEmpty { "点击选择模型" },
                            modifier = Modifier.padding(16.dp),
                            style = OinkTheme.textStyles.body.copy(color = if (modelName.isEmpty()) {
                                OinkTheme.colors.text2
                            } else {
                                OinkTheme.colors.text
                            })
                        )
                    }
                } else {
                    // 没有预设模型时显示输入框
                    OutlinedTextField(
                        value = modelName,
                        onValueChange = { modelName = it },
                        label = { BasicText(
                            text = "模型名称",
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        ) },
                        placeholder = { BasicText(
                            text = "例如: gpt-4o",
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        ) },
                        trailingIcon = {
                            if (state.remoteModels.isNotEmpty()) {
                                IconButton(onClick = { showModelPickDialog = true }) {
                                    Icon(
                                        Icons.Default.ArrowDropDown,
                                        contentDescription = "从列表选择"
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 输出格式
                BasicText(
                    text = "输出格式",
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row {
                    formats.forEach { format ->
                        FilterChip(
                            selected = format == selectedFormat,
                            onClick = { selectedFormat = format },
                            label = { BasicText(
                                text = format,
                                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                            ) },
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                }

                // 测试结果
                testResult?.let { result ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (result.startsWith("✓")) Icons.Default.Check else Icons.Default.Close,
                            contentDescription = null,
                            tint = if (result.startsWith("✓")) OinkTheme.colors.accent else OinkTheme.colors.danger,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        BasicText(
                            text = result,
                            style = OinkTheme.textStyles.caption.copy(color = if (result.startsWith("✓")) OinkTheme.colors.accent else OinkTheme.colors.danger)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row {
                // 测试按钮
                TextButton(
                    onClick = {
                        val baseUrl = if (selectedProviderIndex == -1) {
                            customBaseUrl
                        } else {
                            currentProvider?.baseUrl ?: ""
                        }
                        onTest(
                            AiModelConfig(
                                providerId = if (selectedProviderIndex == -1) "custom" else currentProvider?.name ?: "",
                                providerName = if (selectedProviderIndex == -1) "自定义" else currentProvider?.name ?: "",
                                baseUrl = baseUrl,
                                apiKey = apiKey,
                                modelName = modelName,
                                apiFormat = selectedFormat
                            )
                        )
                    },
                    enabled = !isTesting && apiKey.isNotBlank() && modelName.isNotBlank() &&
                            (selectedProviderIndex != -1 || customBaseUrl.isNotBlank())
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        BasicText(
                            text = "测试",
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // 取消按钮
                TextButton(onClick = onDismiss) {
                    BasicText(
                        text = "取消",
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // 确定按钮
                TextButton(
                    onClick = {
                        val baseUrl = if (selectedProviderIndex == -1) {
                            customBaseUrl
                        } else {
                            currentProvider?.baseUrl ?: ""
                        }
                        onConfirm(
                            AiModelConfig(
                                providerId = if (selectedProviderIndex == -1) "custom" else currentProvider?.name ?: "",
                                providerName = if (selectedProviderIndex == -1) "自定义" else currentProvider?.name ?: "",
                                baseUrl = baseUrl,
                                apiKey = apiKey,
                                modelName = modelName,
                                apiFormat = selectedFormat
                            )
                        )
                    },
                    enabled = apiKey.isNotBlank() && modelName.isNotBlank() &&
                            (selectedProviderIndex != -1 || customBaseUrl.isNotBlank())
                ) {
                    BasicText(
                        text = "确定",
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                }
            }
        }
    )
}

@Composable
fun ProviderPickDialog(
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { BasicText(
            text = "选择提供商",
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        ) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                // 自定义提供商
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(-1) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(
                            text = "自定义提供商",
                            style = OinkTheme.textStyles.bodyLarge.copy(color = LocalContentColor.current)
                        )
                        BasicText(
                            text = "填写自定义 API 地址",
                            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                        )
                    }
                }

                HorizontalDivider()

                // 预设提供商列表
                FREE_MODEL_PRESETS.forEachIndexed { index, preset ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(index) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText(
                                text = preset.name,
                                style = OinkTheme.textStyles.bodyLarge.copy(color = LocalContentColor.current)
                            )
                            BasicText(
                                text = if (preset.models.isEmpty()) "从服务器获取模型" else preset.models.take(2).joinToString(", "),
                                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                BasicText(
                    text = "取消",
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
            }
        }
    )
}

@Composable
fun ModelPickDialog(
    models: List<String>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { BasicText(
            text = "选择模型",
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        ) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                models.forEach { model ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(model) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            text = model,
                            style = OinkTheme.textStyles.bodyLarge.copy(color = LocalContentColor.current)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                BasicText(
                    text = "取消",
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
            }
        }
    )
}
