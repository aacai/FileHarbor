package zhiqiu.app.fileobservers.ui.screen.ai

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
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

class AiSettingsScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        AiSettingsScreenContent(
            onBack = { navigator.pop() }
        )
    }
}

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
                title = { Text(stringResource(Res.string.ai_settings_title)) },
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
                Text(
                    text = stringResource(Res.string.ai_settings_added_models),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showAddModelDialog = true }) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "添加模型",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (state.existingModelConfigs.isEmpty()) {
                Text(
                    text = stringResource(Res.string.ai_settings_no_models),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        Text(
                            text = catLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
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
                                                Text(
                                                    text = shortName,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1
                                                )
                                                if (config.supportsVision) {
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Icon(
                                                        Icons.Default.Visibility,
                                                        contentDescription = "支持图像",
                                                        modifier = Modifier.size(11.dp),
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            Text(
                                                text = config.providerName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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

            Text(
                text = stringResource(Res.string.ai_settings_debug),
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.ai_settings_debug_mode),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = stringResource(Res.string.ai_settings_debug_mode_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.debugModeEnabled,
                    onCheckedChange = { viewModel.toggleDebugMode() }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            HorizontalDivider()

            Spacer(modifier = Modifier.height(24.dp))

            // 系统提示词
            Text(
                text = stringResource(Res.string.ai_settings_system_prompt),
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(Res.string.ai_settings_system_prompt_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                Text(preset.name, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = preset.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                label = { Text("System Prompt") },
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
        title = { Text("添加模型") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                // 提供商选择
                Text(
                    text = "提供商",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showProviderDialog = true },
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = providerDisplayName.ifEmpty { "点击选择提供商" },
                        modifier = Modifier.padding(16.dp),
                        color = if (providerDisplayName.isEmpty()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // API 地址（自定义提供商或 LM Studio 时显示）
                if (showBaseUrlInput) {
                    OutlinedTextField(
                        value = customBaseUrl,
                        onValueChange = { customBaseUrl = it },
                        label = { Text("API 地址") },
                        placeholder = { Text("http://localhost:1234/v1") },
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
                                Text("获取模型列表")
                            }
                        }

                        // 模型列表错误提示
                        state.remoteModelsError?.let { error ->
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        // 获取到的模型列表
                        if (state.remoteModels.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "点击选择模型 (${state.remoteModels.size} 个可用)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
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
                        label = { Text("API Key") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                } else {
                    Text(
                        text = "LM Studio 本地部署无需 API Key",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // 模型名称
                val presetModels = currentProvider?.models ?: emptyList()
                val hasPresetModels = presetModels.isNotEmpty()

                if (hasPresetModels) {
                    // 有预设模型时显示选择列表
                    Text(
                        text = "选择模型",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showModelPickDialog = true },
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = modelName.ifEmpty { "点击选择模型" },
                            modifier = Modifier.padding(16.dp),
                            color = if (modelName.isEmpty()) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                } else {
                    // 没有预设模型时显示输入框
                    OutlinedTextField(
                        value = modelName,
                        onValueChange = { modelName = it },
                        label = { Text("模型名称") },
                        placeholder = { Text("例如: gpt-4o") },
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
                Text(
                    text = "输出格式",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row {
                    formats.forEach { format ->
                        FilterChip(
                            selected = format == selectedFormat,
                            onClick = { selectedFormat = format },
                            label = { Text(format) },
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
                            tint = if (result.startsWith("✓")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = result,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (result.startsWith("✓")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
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
                        Text("测试")
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // 取消按钮
                TextButton(onClick = onDismiss) {
                    Text("取消")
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
                    Text("确定")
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
        title = { Text("选择提供商") },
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
                        Text(
                            text = "自定义提供商",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "填写自定义 API 地址",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = if (preset.models.isEmpty()) "从服务器获取模型" else preset.models.take(2).joinToString(", "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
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
        title = { Text("选择模型") },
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
                        Text(
                            text = model,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
