package zhiqiu.app.fileobservers.ui.screen.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.data.SettingsPersistence
import zhiqiu.app.fileobservers.ui.screen.ai.model.AiConversation
import zhiqiu.app.fileobservers.ui.screen.ai.model.AiMessage
import zhiqiu.app.fileobservers.ui.screen.ai.model.AiRole
import zhiqiu.app.fileobservers.ui.screen.ai.provider.AiChatProvider
import zhiqiu.app.fileobservers.ui.screen.ai.provider.AiConfig
import zhiqiu.app.fileobservers.ui.screen.ai.provider.AnthropicProvider
import zhiqiu.app.fileobservers.ui.screen.ai.provider.OpenAiProvider
import java.net.HttpURLConnection
import java.net.URL

data class AiChatState(
    val conversations: List<AiConversation> = emptyList(),
    val currentConversationId: String? = null,
    val isStreaming: Boolean = false,
    val error: String? = null,
    val systemPrompt: String = "You are a helpful assistant.",
    val providers: List<AiChatProvider> = listOf(
        OpenAiProvider(),
        AnthropicProvider()
    ),
    val selectedProviderId: String = "openai",
    val providerConfigs: MutableMap<String, ProviderConfig> = mutableMapOf(),
    val isTestingConnection: Boolean = false,
    val testResult: String? = null,
    val existingModelConfigs: List<AiModelConfig> = listOf(
        AiModelConfig(
            providerId = "zhipu",
            providerName = "智谱 AI (GLM)",
            baseUrl = "https://open.bigmodel.cn/api/paas/v4",
            apiKey = "ae9ee004546d4285a90e968a74dc12d4.oMbzXUEnjB8RHIUd",
            modelName = "glm-4.7-flash",
            apiFormat = "OpenAI"
        )
    ),
    val selectedModelIndex: Int = 0,
    val remoteModels: List<String> = emptyList(),
    val isLoadingRemoteModels: Boolean = false,
    val remoteModelsError: String? = null
)

data class ProviderConfig(
    val baseUrl: String = "",
    val apiKey: String = "",
    val selectedModel: String = "",
    val apiFormat: String = "OpenAI",
    // AI Parameters
    val temperature: Float = 0.7f,
    val topP: Float = 1.0f,
    val maxTokens: Int = 4096,
    val frequencyPenalty: Float = 0.0f,
    val presencePenalty: Float = 0.0f,
    val streamOutput: Boolean = true,
    val timeoutSeconds: Int = 300
)

// 常见免费模型预设
data class FreeModelPreset(
    val name: String,
    val baseUrl: String,
    val models: List<String>
)

val FREE_MODEL_PRESETS = listOf(
    FreeModelPreset(
        name = "LM Studio",
        baseUrl = "http://localhost:1234/v1",
        models = emptyList() // 从 API 动态获取
    ),
    FreeModelPreset(
        name = "NVIDIA NIM",
        baseUrl = "https://integrate.api.nvidia.com/v1",
        models = listOf(
            "deepseek-ai/deepseek-v4-flash",
            "deepseek-ai/deepseek-v4-pro",
            "z-ai/glm-5.1",
            "minimaxai/minimax-m3",
            "minimaxai/minimax-m2.7",
            "moonshotai/kimi-k2.6",
            "moonshotai/kimi-k2.5",
            "nvidia/nemotron-3-super-120b-a12b",
            "meta/llama-3.3-70b-instruct"
        )
    ),
    FreeModelPreset(
        name = "DeepSeek",
        baseUrl = "https://api.deepseek.com/v1",
        models = listOf("deepseek-v4-flash", "deepseek-v4-pro", "deepseek-r1-v4", "deepseek-v3.2")
    ),
    FreeModelPreset(
        name = "通义千问 (Qwen)",
        baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
        models = listOf("qwen3.7-max", "qwen3.7-plus", "qwen3.6-35b-a3b", "qwen3.5-397b")
    ),
    FreeModelPreset(
        name = "智谱 AI (GLM)",
        baseUrl = "https://open.bigmodel.cn/api/paas/v4",
        models = listOf("glm-5.2", "glm-5.1", "glm-5", "glm-4-flash")
    ),
    FreeModelPreset(
        name = "月之暗面 (Kimi)",
        baseUrl = "https://api.moonshot.cn/v1",
        models = listOf("kimi-k3", "kimi-k2.6", "kimi-k2.5", "moonshot-v1-128k")
    ),
    FreeModelPreset(
        name = "零一万物 (Yi)",
        baseUrl = "https://api.lingyiwanwu.com/v1",
        models = listOf("yi-large", "yi-medium", "yi-spark")
    ),
    FreeModelPreset(
        name = "百川 (Baichuan)",
        baseUrl = "https://api.baichuan-ai.com/v1",
        models = listOf("Baichuan4", "Baichuan3-Turbo", "Baichuan2-Turbo")
    ),
    FreeModelPreset(
        name = "MiniMax",
        baseUrl = "https://api.minimax.chat/v1",
        models = listOf("minimax-m3", "minimax-m2.7", "abab6.5-chat")
    ),
    FreeModelPreset(
        name = "硅基流动 (SiliconFlow)",
        baseUrl = "https://api.siliconflow.cn/v1",
        models = listOf("deepseek-ai/DeepSeek-V4-Flash", "Qwen/Qwen3.7-Plus", "THUDM/glm-5.2")
    ),
    FreeModelPreset(
        name = "Groq",
        baseUrl = "https://api.groq.com/openai/v1",
        models = listOf("llama-3.3-70b-versatile", "mixtral-8x7b-32768", "gemma2-9b-it")
    ),
    FreeModelPreset(
        name = "Together AI",
        baseUrl = "https://api.together.xyz/v1",
        models = listOf("meta-llama/Meta-Llama-3.1-70B-Instruct-Turbo", "mistralai/Mixtral-8x22B-Instruct-v0.1")
    ),
    FreeModelPreset(
        name = "OpenRouter",
        baseUrl = "https://openrouter.ai/api/v1",
        models = listOf("meta-llama/llama-3.1-70b-instruct", "google/gemini-flash-1.5", "anthropic/claude-3-haiku")
    )
)

private const val KEY_MODEL_CONFIGS = "ai_model_configs"
private const val KEY_SYSTEM_PROMPT = "ai_system_prompt"
private const val KEY_SELECTED_MODEL_INDEX = "ai_selected_model_index"

class AiViewModel : ViewModel() {

    private val _state = MutableStateFlow(AiChatState())
    val state: StateFlow<AiChatState> = _state.asStateFlow()

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    init {
        loadConfigs()
        loadModelConfigs()
    }

    private fun loadConfigs() {
        val configs = mutableMapOf<String, ProviderConfig>()
        _state.value.providers.forEach { provider ->
            configs[provider.id] = ProviderConfig(
                baseUrl = provider.defaultBaseUrl,
                selectedModel = provider.defaultModels.firstOrNull()?.first ?: ""
            )
        }
        _state.update { it.copy(providerConfigs = configs) }
    }

    private fun loadModelConfigs() {
        viewModelScope.launch {
            try {
                val settings = SettingsPersistence.load()
                val json = settings[KEY_MODEL_CONFIGS]
                if (!json.isNullOrEmpty()) {
                    val type = object : TypeToken<List<AiModelConfig>>() {}.type
                    val configs: List<AiModelConfig> = Gson().fromJson(json, type)
                    val current = _state.value.existingModelConfigs
                    // 合并保存的配置和内置默认配置，去重
                    val merged = (current + configs).distinctBy { it.modelName }
                    _state.update { it.copy(existingModelConfigs = merged) }
                }
                val systemPrompt = settings[KEY_SYSTEM_PROMPT]
                if (!systemPrompt.isNullOrEmpty()) {
                    _state.update { it.copy(systemPrompt = systemPrompt) }
                }
                val savedIndex = settings[KEY_SELECTED_MODEL_INDEX]
                if (!savedIndex.isNullOrEmpty()) {
                    _state.update { it.copy(selectedModelIndex = savedIndex.toIntOrNull() ?: 0) }
                }
            } catch (_: Exception) { }
        }
    }

    private fun saveModelConfigs() {
        viewModelScope.launch {
            try {
                val json = Gson().toJson(_state.value.existingModelConfigs)
                SettingsPersistence.save(KEY_MODEL_CONFIGS, json)
                SettingsPersistence.save(KEY_SYSTEM_PROMPT, _state.value.systemPrompt)
            } catch (e: Exception) {
                // 忽略保存错误
            }
        }
    }

    fun onInputTextChange(text: String) {
        _inputText.value = text
    }

    fun createConversation() {
        val selectedModel = _state.value.existingModelConfigs.getOrNull(_state.value.selectedModelIndex)
        val conversation = AiConversation(
            providerId = selectedModel?.providerId ?: "openai",
            modelId = selectedModel?.modelName ?: "gpt-4o"
        )
        _state.update {
            it.copy(
                conversations = it.conversations + conversation,
                currentConversationId = conversation.id
            )
        }
    }

    fun selectConversation(id: String) {
        _state.update { it.copy(currentConversationId = id) }
    }

    fun deleteConversation(id: String) {
        _state.update {
            val newConversations = it.conversations.filter { conv -> conv.id != id }
            val newCurrentId = if (it.currentConversationId == id) {
                newConversations.firstOrNull()?.id
            } else {
                it.currentConversationId
            }
            it.copy(
                conversations = newConversations,
                currentConversationId = newCurrentId
            )
        }
    }

    fun updateSystemPrompt(prompt: String) {
        _state.update { it.copy(systemPrompt = prompt) }
        saveModelConfigs()
    }

    fun addModelConfig(config: AiModelConfig) {
        _state.update {
            it.copy(existingModelConfigs = it.existingModelConfigs + config)
        }
        saveModelConfigs()
    }

    fun removeModelConfig(index: Int) {
        _state.update {
            val newConfigs = it.existingModelConfigs.toMutableList()
            if (index in newConfigs.indices) {
                newConfigs.removeAt(index)
            }
            it.copy(
                existingModelConfigs = newConfigs,
                selectedModelIndex = if (it.selectedModelIndex == index) -1
                else if (it.selectedModelIndex > index) it.selectedModelIndex - 1
                else it.selectedModelIndex
            )
        }
        saveModelConfigs()
    }

    fun selectModelConfig(config: AiModelConfig) {
        val index = _state.value.existingModelConfigs.indexOf(config)
        _state.update { it.copy(selectedModelIndex = index) }
        viewModelScope.launch {
            try {
                SettingsPersistence.save(KEY_SELECTED_MODEL_INDEX, index.toString())
            } catch (_: Exception) { }
        }
    }

    fun testModelConfig(config: AiModelConfig) {
        if (config.apiKey.isBlank()) {
            _state.update { it.copy(testResult = "请先填写 API Key") }
            return
        }

        if (config.baseUrl.isBlank()) {
            _state.update { it.copy(testResult = "请先填写 API 地址") }
            return
        }

        _state.update { it.copy(isTestingConnection = true, testResult = null) }

        viewModelScope.launch {
            try {
                val testMessage = listOf(
                    AiMessage(role = AiRole.USER, content = "Hi")
                )
                val aiConfig = AiConfig(
                    maxTokens = 32,
                    stream = false,
                    timeoutSeconds = 30
                )

                val provider = when (config.apiFormat) {
                    "Anthropic" -> AnthropicProvider()
                    else -> OpenAiProvider()
                }

                val result = provider.chat(
                    messages = testMessage,
                    model = config.modelName,
                    baseUrl = config.baseUrl,
                    apiKey = config.apiKey,
                    systemPrompt = null,
                    config = aiConfig
                )

                result.fold(
                    onSuccess = { _ ->
                        _state.update {
                            it.copy(
                                isTestingConnection = false,
                                testResult = "✓ 连接成功！"
                            )
                        }
                    },
                    onFailure = { e ->
                        _state.update {
                            it.copy(
                                isTestingConnection = false,
                                testResult = "✗ 失败：${e.message}"
                            )
                        }
                    }
                )
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isTestingConnection = false,
                        testResult = "✗ 错误：${e.message}"
                    )
                }
            }
        }
    }

    fun clearTestResult() {
        _state.update { it.copy(testResult = null) }
    }

    fun selectProvider(providerId: String) {
        _state.update { it.copy(selectedProviderId = providerId) }
    }

    fun updateProviderConfig(providerId: String, config: ProviderConfig) {
        _state.update {
            val newConfigs = it.providerConfigs.toMutableMap()
            newConfigs[providerId] = config
            it.copy(providerConfigs = newConfigs)
        }
    }

    fun sendMessage() {
        val text = _inputText.value.trim()
        if (text.isEmpty()) return

        val currentId = _state.value.currentConversationId ?: run {
            createConversation()
            _state.value.currentConversationId
        } ?: return

        val selectedModel = _state.value.existingModelConfigs.getOrNull(_state.value.selectedModelIndex)
        AppLogger.logger.d(tag = "AiVM") { "sendMessage: text=$text, model=${selectedModel?.modelName}" }

        val userMessage = AiMessage(
            role = AiRole.USER,
            content = text
        )

        _state.update {
            val conversations = it.conversations.map { conv ->
                if (conv.id == currentId) {
                    conv.copy(
                        messages = conv.messages + userMessage,
                        updatedAt = System.currentTimeMillis()
                    )
                } else {
                    conv
                }
            }
            it.copy(conversations = conversations)
        }

        _inputText.value = ""
        streamResponse(currentId, selectedModel)
    }

    private fun streamResponse(conversationId: String, modelConfig: AiModelConfig?) {
        val conversation = _state.value.conversations.find { it.id == conversationId } ?: return

        if (modelConfig == null) {
            AppLogger.logger.w(tag = "AiVM") { "streamResponse: no model config" }
            _state.update { it.copy(error = "请先在设置中添加模型") }
            return
        }

        if (modelConfig.apiKey.isBlank()) {
            AppLogger.logger.w(tag = "AiVM") { "streamResponse: api key blank" }
            _state.update { it.copy(error = "API Key 不能为空") }
            return
        }

        AppLogger.logger.d(tag = "AiVM") { "streamResponse: model=${modelConfig.modelName}, provider=${modelConfig.apiFormat}, baseUrl=${modelConfig.baseUrl}" }

        _state.update { it.copy(isStreaming = true, error = null) }

        val assistantMessage = AiMessage(
            role = AiRole.ASSISTANT,
            content = "",
            isStreaming = true
        )

        _state.update {
            val conversations = it.conversations.map { conv ->
                if (conv.id == conversationId) {
                    conv.copy(messages = conv.messages + assistantMessage)
                } else {
                    conv
                }
            }
            it.copy(conversations = conversations)
        }

        viewModelScope.launch {
            var streamingError: String? = null
            try {
                val allMessages = conversation.messages
                val aiConfig = AiConfig(
                    temperature = 0.7f,
                    topP = 1.0f,
                    maxTokens = 4096,
                    stream = true,
                    timeoutSeconds = 300
                )

                val provider = when (modelConfig.apiFormat) {
                    "Anthropic" -> AnthropicProvider()
                    else -> OpenAiProvider()
                }

                AppLogger.logger.d(tag = "AiVM") { "streamResponse: starting chatStream, messageCount=${allMessages.size}" }

                provider.chatStream(
                    messages = allMessages,
                    model = modelConfig.modelName,
                    baseUrl = modelConfig.baseUrl,
                    apiKey = modelConfig.apiKey,
                    systemPrompt = _state.value.systemPrompt,
                    config = aiConfig
                ).collect { chunk ->
                    _state.update {
                        val conversations = it.conversations.map { conv ->
                            if (conv.id == conversationId) {
                                val messages = conv.messages.map { msg ->
                                    if (msg.id == assistantMessage.id) {
                                        msg.copy(content = msg.content + chunk)
                                    } else {
                                        msg
                                    }
                                }
                                conv.copy(messages = messages)
                            } else {
                                conv
                            }
                        }
                        it.copy(conversations = conversations)
                    }
                }

                AppLogger.logger.d(tag = "AiVM") { "streamResponse: stream completed" }
            } catch (e: Exception) {
                streamingError = e.message
                AppLogger.logger.e(tag = "AiVM") { "streamResponse error: ${e.message}" }
                e.printStackTrace()
            } finally {
                AppLogger.logger.d(tag = "AiVM") { "streamResponse: finally block, error=$streamingError" }
                _state.update { current ->
                    val conversations = current.conversations.map { conv ->
                        if (conv.id == conversationId) {
                            val messages = if (streamingError != null) {
                                conv.messages.filter { msg -> msg.id != assistantMessage.id }
                            } else {
                                conv.messages.map { msg ->
                                    if (msg.id == assistantMessage.id) {
                                        msg.copy(isStreaming = false)
                                    } else {
                                        msg
                                    }
                                }
                            }
                            conv.copy(messages = messages)
                        } else {
                            conv
                        }
                    }
                    if (streamingError != null) {
                        current.copy(conversations = conversations, isStreaming = false, error = streamingError)
                    } else {
                        current.copy(conversations = conversations, isStreaming = false)
                    }
                }
                AppLogger.logger.d(tag = "AiVM") { "streamResponse: state updated, isStreaming should be false now" }
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun fetchRemoteModels(baseUrl: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoadingRemoteModels = true, remoteModelsError = null) }
            try {
                val url = URL("$baseUrl/models")
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 300000
                connection.readTimeout = 300000
                connection.setRequestProperty("Accept", "application/json")

                val responseCode = connection.responseCode
                if (responseCode == 200) {
                    val response = connection.inputStream.bufferedReader().readText()
                    val jsonResponse = JsonParser.parseString(response).asJsonObject
                    val data = jsonResponse.getAsJsonArray("data")
                    val models = mutableListOf<String>()
                    data?.forEach { element ->
                        val modelObj = element.asJsonObject
                        val id = modelObj.get("id")?.asString
                        if (id != null) {
                            models.add(id)
                        }
                    }
                    _state.update { it.copy(remoteModels = models, isLoadingRemoteModels = false) }
                } else {
                    _state.update { it.copy(remoteModelsError = "HTTP $responseCode", isLoadingRemoteModels = false) }
                }
            } catch (e: Exception) {
                _state.update { it.copy(remoteModelsError = e.message ?: "获取模型列表失败", isLoadingRemoteModels = false) }
            }
        }
    }

    fun clearRemoteModels() {
        _state.update { it.copy(remoteModels = emptyList(), remoteModelsError = null) }
    }

    fun getCurrentConversation(): AiConversation? {
        return _state.value.conversations.find { it.id == _state.value.currentConversationId }
    }
}
