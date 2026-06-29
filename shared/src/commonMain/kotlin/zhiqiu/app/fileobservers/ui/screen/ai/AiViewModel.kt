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
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.core.util.NewsUtil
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
        ),
        AiModelConfig(
            providerId = "cloudflare",
            providerName = "Cloudflare Workers AI",
            baseUrl = "https://api.cloudflare.com/client/v4/accounts/a4f028827fef5bb3bc90fe7d22893299/ai/v1",
            apiKey = "cfut_ICmJp4U4MTAGWAxmYkbsp4uBLw12Z4U8QYh0YhQB0b7e00b5",
            modelName = "@cf/moonshotai/kimi-k2.6",
            apiFormat = "OpenAI"
        )
    ),
    val selectedModelIndex: Int = 0,
    val remoteModels: List<String> = emptyList(),
    val isLoadingRemoteModels: Boolean = false,
    val remoteModelsError: String? = null,
    val suggestions: List<String> = emptyList(),
    val isGeneratingSuggestions: Boolean = false,
    val webSearchEnabled: Boolean = false,
    val debugModeEnabled: Boolean = false,
    val isSearching: Boolean = false,
    val isOptimizingPrompt: Boolean = false,
    val fastestModelIndex: Int = -1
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
    ),
    FreeModelPreset(
        name = "Cloudflare Workers AI",
        baseUrl = "https://api.cloudflare.com/client/v4/accounts/a4f028827fef5bb3bc90fe7d22893299/ai/v1",
        models = listOf(
            "@cf/moonshotai/kimi-k2.6",
            "@cf/moonshotai/kimi-k2.7-code",
            "@cf/deepseek-ai/deepseek-r1-distill-qwen-32b"
        )
    )
)

private const val KEY_MODEL_CONFIGS = "ai_model_configs"
private const val KEY_SYSTEM_PROMPT = "ai_system_prompt"
private const val KEY_SELECTED_MODEL_INDEX = "ai_selected_model_index"
private const val KEY_CONVERSATIONS = "ai_conversations"
private const val KEY_CURRENT_CONVERSATION_ID = "ai_current_conversation_id"
private const val KEY_SUGGESTIONS = "ai_suggestions"
private const val KEY_SUGGESTIONS_UPDATED_AT = "ai_suggestions_updated_at"
private const val KEY_WEB_SEARCH_ENABLED = "ai_web_search_enabled"
private const val KEY_DEBUG_MODE_ENABLED = "ai_debug_mode_enabled"

class AiViewModel : ViewModel() {

    private val _state = MutableStateFlow(AiChatState())
    val state: StateFlow<AiChatState> = _state.asStateFlow()

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    init {
        loadConfigs()
        loadModelConfigs()
        loadConversations()
        loadSuggestions()
        loadWebSearchSetting()
        loadDebugModeSetting()
        viewModelScope.launch {
            kotlinx.coroutines.delay(1000)
            if (shouldRefreshSuggestions()) {
                generateSuggestions()
            }
        }
        viewModelScope.launch {
            kotlinx.coroutines.delay(1500)
            detectFastestModel()
        }
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(24 * 60 * 60 * 1000L)
                if (shouldRefreshSuggestions()) {
                    generateSuggestions()
                }
            }
        }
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

    private fun loadConversations() {
        viewModelScope.launch {
            try {
                val settings = SettingsPersistence.load()
                val json = settings[KEY_CONVERSATIONS]
                if (!json.isNullOrEmpty()) {
                    val type = object : TypeToken<List<AiConversation>>() {}.type
                    val conversations: List<AiConversation> = Gson().fromJson(json, type)
                    val currentId = settings[KEY_CURRENT_CONVERSATION_ID]
                    _state.update {
                        it.copy(
                            conversations = conversations,
                            currentConversationId = currentId
                        )
                    }
                }
            } catch (_: Exception) { }
        }
    }

    private fun saveConversations() {
        viewModelScope.launch {
            try {
                val json = Gson().toJson(_state.value.conversations)
                SettingsPersistence.save(KEY_CONVERSATIONS, json)
                SettingsPersistence.save(KEY_CURRENT_CONVERSATION_ID, _state.value.currentConversationId ?: "")
            } catch (_: Exception) { }
        }
    }

    private fun loadSuggestions() {
        viewModelScope.launch {
            try {
                val settings = SettingsPersistence.load()
                val json = settings[KEY_SUGGESTIONS]
                if (!json.isNullOrEmpty()) {
                    val type = object : TypeToken<List<String>>() {}.type
                    val list: List<String> = Gson().fromJson(json, type)
                    if (list.isNotEmpty()) {
                        _state.update { it.copy(suggestions = list.shuffled().take(6)) }
                    }
                }
            } catch (_: Exception) { }
        }
    }

    private fun saveSuggestions(list: List<String>) {
        viewModelScope.launch {
            try {
                val json = Gson().toJson(list)
                SettingsPersistence.save(KEY_SUGGESTIONS, json)
                SettingsPersistence.save(KEY_SUGGESTIONS_UPDATED_AT, System.currentTimeMillis().toString())
            } catch (_: Exception) { }
        }
    }

    private fun shouldRefreshSuggestions(): Boolean {
        if (_state.value.suggestions.isEmpty()) return true
        val settings = runBlocking { SettingsPersistence.load() }
        val lastUpdate = settings[KEY_SUGGESTIONS_UPDATED_AT]?.toLongOrNull() ?: 0L
        val now = System.currentTimeMillis()
        val oneDay = 24 * 60 * 60 * 1000L
        return now - lastUpdate > oneDay
    }

    fun generateSuggestions() {
        if (_state.value.isGeneratingSuggestions) return

        val model = _state.value.existingModelConfigs.getOrNull(_state.value.selectedModelIndex) ?: return
        if (model.apiKey.isBlank()) return

        _state.update { it.copy(isGeneratingSuggestions = true) }

        viewModelScope.launch {
            try {
                val trendingTopics = fetchTrendingTopics()
                val trendingContext = if (trendingTopics.isNotEmpty()) {
                    "\n\n当前热门话题供参考（可以结合这些热点生成更贴近时事的提示词）：\n${trendingTopics.take(10).joinToString("\n")}"
                } else ""

                val prompt = """请生成15条实用的中文AI对话提示词，涵盖以下类别，每类2-3条：
写代码（如写脚本、写SQL、写正则）
调试分析（如分析报错、代码审查）
写作创作（如写文案、写诗、写故事）
学习教育（如学习计划、概念解释）
翻译润色（如翻译、润色文章）
生活助手（如旅行规划、美食推荐、起名）
$trendingContext

要求：
- 每条一行，只输出提示词本身，不要编号，不要分类标签
- 简洁实用，贴近日常使用场景
- 不要加任何前缀或说明文字"""

                val aiConfig = AiConfig(
                    temperature = 0.9f,
                    maxTokens = 1024,
                    stream = false,
                    timeoutSeconds = 30
                )

                val provider = when (model.apiFormat) {
                    "Anthropic" -> AnthropicProvider()
                    else -> OpenAiProvider()
                }

                val result = provider.chat(
                    messages = listOf(AiMessage(role = AiRole.USER, content = prompt)),
                    model = model.modelName,
                    baseUrl = model.baseUrl,
                    apiKey = model.apiKey,
                    systemPrompt = null,
                    config = aiConfig
                )

                result.fold(
                    onSuccess = { response ->
                        val list = response.trim().lines()
                            .map { it.trim() }
                            .filter { it.isNotBlank() && it.length > 4 }
                        if (list.isNotEmpty()) {
                            saveSuggestions(list)
                            _state.update { it.copy(suggestions = list.shuffled().take(6), isGeneratingSuggestions = false) }
                        } else {
                            _state.update { it.copy(isGeneratingSuggestions = false) }
                        }
                    },
                    onFailure = {
                        _state.update { it.copy(isGeneratingSuggestions = false) }
                    }
                )
            } catch (_: Exception) {
                _state.update { it.copy(isGeneratingSuggestions = false) }
            }
        }
    }

    private suspend fun fetchTrendingTopics(): List<String> {
        val allTopics = mutableListOf<String>()
        coroutineScope {
            val deferreds = listOf(
                async { fetchToutiaoHot() },
                async { fetchWeiboHot() },
                async { fetchZhihuHot() },
                async { fetchBaiduHot() }
            )
            deferreds.forEach { deferred ->
                try {
                    allTopics.addAll(deferred.await())
                } catch (_: Exception) { }
            }
        }
        return allTopics.distinct().shuffled()
    }

    private suspend fun fetchToutiaoHot(): List<String> = withContext(kotlinx.coroutines.Dispatchers.IO) {
        fetchFromUrl("https://tenapi.cn/v2/toutiaohot", "data", "name")
    }

    private suspend fun fetchWeiboHot(): List<String> = withContext(kotlinx.coroutines.Dispatchers.IO) {
        fetchFromUrl("https://tenapi.cn/v2/weibohot", "data", "name")
    }

    private suspend fun fetchZhihuHot(): List<String> = withContext(kotlinx.coroutines.Dispatchers.IO) {
        fetchFromUrl("https://tenapi.cn/v2/zhihuhot", "data", "name")
    }

    private suspend fun fetchBaiduHot(): List<String> = withContext(kotlinx.coroutines.Dispatchers.IO) {
        fetchFromUrl("https://tenapi.cn/v2/baiduhot", "data", "name")
    }

    private fun fetchFromUrl(urlStr: String, arrayKey: String, nameKey: String): List<String> {
        return try {
            val url = URL(urlStr)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            connection.setRequestProperty("Accept", "application/json")

            if (connection.responseCode == 200) {
                val response = connection.inputStream.bufferedReader().readText()
                val jsonResponse = JsonParser.parseString(response).asJsonObject
                val data = jsonResponse.getAsJsonArray(arrayKey)
                val topics = mutableListOf<String>()
                data?.forEach { element ->
                    val obj = element.asJsonObject
                    val name = obj.get(nameKey)?.asString
                    if (name != null) {
                        topics.add(name)
                    }
                }
                topics
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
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
        saveConversations()
    }

    fun selectConversation(id: String) {
        _state.update { it.copy(currentConversationId = id) }
        saveConversations()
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
        saveConversations()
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
        saveConversations()

        if (_state.value.webSearchEnabled) {
            AppLogger.logger.d(tag = "AiVM") { "webSearch enabled, starting search for: $text" }
            _state.update { it.copy(isSearching = true) }
            viewModelScope.launch {
                val keywords = buildSearchQuery(text)
                AppLogger.logger.d(tag = "AiVM") { "search query: '$keywords' (original: '$text')" }
                val searchItems = webSearchItems(keywords)
                _state.update { it.copy(isSearching = false) }
                val searchResults = NewsUtil.formatResults(searchItems)
                AppLogger.logger.d(tag = "AiVM") {
                    "webSearch done: count=${searchItems.size}, blank=${searchResults.isBlank()}"
                }

                if (searchItems.isEmpty()) {
                    AppLogger.logger.w(tag = "AiVM") { "search failed, not calling AI" }
                    _state.update { it.copy(error = "联网搜索未返回结果,请关闭联网搜索后重试") }
                    return@launch
                }

                AppLogger.logger.d(tag = "AiVM") { "inserting search results before user message" }
                val searchMsg = AiMessage(
                    role = AiRole.SYSTEM,
                    content = "[联网搜索结果]\n关键词: $keywords\n\n$searchResults",
                    searchQuery = keywords,
                    searchResults = searchItems
                )
                _state.update {
                    val conversations = it.conversations.map { conv ->
                        if (conv.id == currentId) {
                            val msgs = conv.messages.toMutableList()
                            val userIdx = msgs.indexOfLast { m -> m.id == userMessage.id }
                            if (userIdx >= 0) {
                                msgs.add(userIdx, searchMsg)
                            } else {
                                msgs.add(searchMsg)
                            }
                            conv.copy(messages = msgs)
                        } else {
                            conv
                        }
                    }
                    it.copy(conversations = conversations)
                }
                saveConversations()

                streamResponse(currentId, selectedModel)
            }
        } else {
            AppLogger.logger.d(tag = "AiVM") { "webSearch disabled, direct streamResponse" }
            streamResponse(currentId, selectedModel)
        }
    }

    private fun streamResponse(conversationId: String, modelConfig: AiModelConfig?) {
        if (_state.value.conversations.none { it.id == conversationId }) return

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
                val allMessages = _state.value.conversations
                    .find { it.id == conversationId }
                    ?.messages
                    ?.filter { it.id != assistantMessage.id }
                    ?: return@launch
                AppLogger.logger.d(tag = "AiVM") {
                    "messages to AI: " + allMessages.joinToString(" | ") {
                        "${it.role}:${it.content.take(40).replace("\n", " ")}"
                    }
                }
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
                saveConversations()
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun toggleWebSearch() {
        val newValue = !_state.value.webSearchEnabled
        _state.update { it.copy(webSearchEnabled = newValue) }
        viewModelScope.launch {
            try {
                SettingsPersistence.save(KEY_WEB_SEARCH_ENABLED, newValue.toString())
            } catch (_: Exception) { }
        }
    }

    private fun loadWebSearchSetting() {
        viewModelScope.launch {
            try {
                val settings = SettingsPersistence.load()
                val enabled = settings[KEY_WEB_SEARCH_ENABLED]?.toBoolean() ?: false
                _state.update { it.copy(webSearchEnabled = enabled) }
            } catch (_: Exception) { }
        }
    }

    private fun loadDebugModeSetting() {
        viewModelScope.launch {
            try {
                val settings = SettingsPersistence.load()
                val enabled = settings[KEY_DEBUG_MODE_ENABLED]?.toBoolean() ?: false
                _state.update { it.copy(debugModeEnabled = enabled) }
            } catch (_: Exception) { }
        }
    }

    fun toggleDebugMode() {
        val newValue = !_state.value.debugModeEnabled
        _state.update { it.copy(debugModeEnabled = newValue) }
        viewModelScope.launch {
            try {
                SettingsPersistence.save(KEY_DEBUG_MODE_ENABLED, newValue.toString())
            } catch (_: Exception) { }
        }
    }

    private suspend fun webSearchItems(query: String) = try {
        NewsUtil.searchItems(query)
    } catch (_: Exception) {
        emptyList()
    }

    private fun buildSearchQuery(text: String): String {
        var query = text.trim()
        val prefixes = listOf(
            "请帮我查一下", "请帮我搜索", "请帮我", "帮我查一下", "帮我搜索", "帮我",
            "请问", "能不能", "可以", "我想知道", "我想了解", "我想", "告诉我",
            "查一下", "搜索一下", "搜一下", "联网查", "联网搜索"
        )
        val suffixes = listOf("吗", "呢", "吧", "？", "?")
        for (prefix in prefixes.sortedByDescending { it.length }) {
            if (query.startsWith(prefix)) {
                query = query.removePrefix(prefix).trim()
                break
            }
        }
        for (suffix in suffixes) {
            if (query.endsWith(suffix)) {
                query = query.removeSuffix(suffix).trim()
            }
        }
        return query.ifBlank { text.trim() }
    }

    fun optimizePrompt() {
        val text = _inputText.value.trim()
        if (text.isEmpty()) return
        if (_state.value.isOptimizingPrompt) return

        val candidates = _state.value.existingModelConfigs
        if (candidates.isEmpty()) {
            _state.update { it.copy(error = "请先在设置中添加模型") }
            return
        }

        val fastestIdx = _state.value.fastestModelIndex
        val modelConfig = if (fastestIdx in candidates.indices) candidates[fastestIdx] else candidates[_state.value.selectedModelIndex]
        if (modelConfig == null || modelConfig.apiKey.isBlank()) {
            _state.update { it.copy(error = "当前模型不可用，请检查配置") }
            return
        }

        AppLogger.logger.d(tag = "AiVM") { "optimizePrompt: text='$text', model=${modelConfig.modelName}" }
        _state.update { it.copy(isOptimizingPrompt = true) }

        viewModelScope.launch {
            try {
                val prompt = """请改写下面的输入为一条更清晰、更完整的 AI 助手提示词，要求：
1. 只输出改写后的提示词本身，不要加引号、编号、解释或前后缀文字
2. 保留原意，补充必要的上下文和细节，让 AI 更好理解
3. 如果原文已经是清晰的指令，可以微调措辞后返回
4. 长度适中，不要过度扩展
5. 用中文输出

原始输入：$text"""
                val aiConfig = AiConfig(
                    temperature = 0.7f,
                    maxTokens = 512,
                    stream = false,
                    timeoutSeconds = 30
                )
                val provider = when (modelConfig.apiFormat) {
                    "Anthropic" -> AnthropicProvider()
                    else -> OpenAiProvider()
                }
                val result = provider.chat(
                    messages = listOf(AiMessage(role = AiRole.USER, content = prompt)),
                    model = modelConfig.modelName,
                    baseUrl = modelConfig.baseUrl,
                    apiKey = modelConfig.apiKey,
                    systemPrompt = null,
                    config = aiConfig
                )
                result.fold(
                    onSuccess = { response ->
                        val optimized = response.trim().lines().joinToString(" ").trim()
                        AppLogger.logger.d(tag = "AiVM") { "optimizePrompt success: '$optimized'" }
                        if (optimized.isNotBlank()) {
                            _inputText.value = optimized
                        }
                    },
                    onFailure = { e ->
                        AppLogger.logger.w(tag = "AiVM") { "optimizePrompt failed: ${e.message}" }
                        _state.update { it.copy(error = "优化失败：${e.message}") }
                    }
                )
            } catch (e: Exception) {
                AppLogger.logger.w(tag = "AiVM") { "optimizePrompt error: ${e.message}" }
                _state.update { it.copy(error = "优化失败：${e.message}") }
            } finally {
                _state.update { it.copy(isOptimizingPrompt = false) }
            }
        }
    }

    private fun detectFastestModel() {
        val configs = _state.value.existingModelConfigs.filter { it.apiKey.isNotBlank() }
        if (configs.isEmpty()) return
        if (_state.value.fastestModelIndex >= 0) return

        AppLogger.logger.d(tag = "AiVM") { "detectFastestModel: testing ${configs.size} models" }
        viewModelScope.launch {
            try {
                val aiConfig = AiConfig(
                    maxTokens = 8,
                    stream = false,
                    timeoutSeconds = 15
                )
                val testMsg = listOf(AiMessage(role = AiRole.USER, content = "Hi"))

                val winnerLocalIdx = coroutineScope {
                    val deferreds = configs.map { config ->
                        async {
                            val provider = when (config.apiFormat) {
                                "Anthropic" -> AnthropicProvider()
                                else -> OpenAiProvider()
                            }
                            val start = System.currentTimeMillis()
                            val res = provider.chat(
                                messages = testMsg,
                                model = config.modelName,
                                baseUrl = config.baseUrl,
                                apiKey = config.apiKey,
                                systemPrompt = null,
                                config = aiConfig
                            )
                            val elapsed = System.currentTimeMillis() - start
                            AppLogger.logger.d(tag = "AiVM") {
                                "detectFastestModel: ${config.modelName} done in ${elapsed}ms, success=${res.isSuccess}"
                            }
                            res
                        }
                    }
                    val pending = deferreds.toMutableList()
                    val pendingOrigIndices = (deferreds.indices).toMutableList()
                    var winIdx = -1
                    while (pending.isNotEmpty() && winIdx < 0) {
                        val (localIdx, result) = select<Pair<Int, Result<String>>> {
                            pending.forEachIndexed { i, deferred ->
                                deferred.onAwait { res -> i to res }
                            }
                        }
                        if (result.isSuccess) {
                            winIdx = pendingOrigIndices[localIdx]
                        }
                        pending.removeAt(localIdx)
                        pendingOrigIndices.removeAt(localIdx)
                    }
                    winIdx
                }

                if (winnerLocalIdx >= 0) {
                    val realIndex = _state.value.existingModelConfigs.indexOf(configs[winnerLocalIdx])
                    AppLogger.logger.d(tag = "AiVM") { "detectFastestModel: winner index=$realIndex (${configs[winnerLocalIdx].modelName})" }
                    if (realIndex >= 0) {
                        _state.update { it.copy(fastestModelIndex = realIndex) }
                    }
                } else {
                    AppLogger.logger.w(tag = "AiVM") { "detectFastestModel: no winner" }
                }
            } catch (e: Exception) {
                AppLogger.logger.w(tag = "AiVM") { "detectFastestModel error: ${e.message}" }
            }
        }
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
