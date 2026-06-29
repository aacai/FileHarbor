package zhiqiu.app.fileobservers.ui.screen.ai.provider

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import zhiqiu.app.fileobservers.ui.screen.ai.model.AiMessage
import zhiqiu.app.fileobservers.ui.screen.ai.model.AiRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import java.io.OutputStreamWriter
import java.net.URL
import javax.net.ssl.HttpsURLConnection

class OpenAiProvider : AiChatProvider {

    override val id = "openai"
    override val name = "OpenAI"
    override val defaultBaseUrl = "https://api.openai.com/v1"
    override val defaultModels = listOf(
        "gpt-4o" to "GPT-4o",
        "gpt-4o-mini" to "GPT-4o Mini",
        "gpt-4-turbo" to "GPT-4 Turbo",
        "gpt-3.5-turbo" to "GPT-3.5 Turbo"
    )

    override suspend fun chat(
        messages: List<AiMessage>,
        model: String,
        baseUrl: String,
        apiKey: String,
        systemPrompt: String?,
        config: AiConfig
    ): Result<String> = runCatching {
        val body = buildRequestBody(messages, model, systemPrompt, config.copy(stream = false))
        val headers = mapOf("Authorization" to "Bearer $apiKey")
        val response = sendRequest("$baseUrl/chat/completions", body, headers, config.timeoutSeconds)
        parseResponse(response)
    }

    override fun chatStream(
        messages: List<AiMessage>,
        model: String,
        baseUrl: String,
        apiKey: String,
        systemPrompt: String?,
        config: AiConfig
    ): Flow<String> {
        val body = buildRequestBody(messages, model, systemPrompt, config.copy(stream = true))
        val headers = mapOf("Authorization" to "Bearer $apiKey")
        return sendStreamRequest("$baseUrl/chat/completions", body, headers, config.timeoutSeconds)
            .mapNotNull { value ->
                val json = JsonParser.parseString(value).asJsonObject
                val choices = json.getAsJsonArray("choices")
                if (choices.size() > 0) {
                    val delta = choices[0].asJsonObject.getAsJsonObject("delta")
                    val content = delta?.get("content")?.let {
                        if (it.isJsonNull) null else it.asString
                    }?.takeIf { it.isNotEmpty() }
                    if (content != null) return@mapNotNull content
                    delta?.get("reasoning_content")?.let {
                        if (it.isJsonNull) null else it.asString
                    }?.takeIf { it.isNotEmpty() }
                } else {
                    null
                }
            }
    }

    override fun buildRequestBody(
        messages: List<AiMessage>,
        model: String,
        systemPrompt: String?,
        config: AiConfig
    ): String {
        val json = JsonObject().apply {
            addProperty("model", model)
            addProperty("stream", config.stream)
            addProperty("max_tokens", config.maxTokens)
            addProperty("temperature", config.temperature.toDouble())
            addProperty("top_p", config.topP.toDouble())
            addProperty("frequency_penalty", config.frequencyPenalty.toDouble())
            addProperty("presence_penalty", config.presencePenalty.toDouble())

            val messagesArray = JsonArray()

            systemPrompt?.let { prompt ->
                messagesArray.add(JsonObject().apply {
                    addProperty("role", "system")
                    addProperty("content", prompt)
                })
            }

            messages.forEach { msg ->
                messagesArray.add(JsonObject().apply {
                    addProperty("role", when (msg.role) {
                        AiRole.USER -> "user"
                        AiRole.ASSISTANT -> "assistant"
                        AiRole.SYSTEM -> "system"
                    })
                    if (msg.images.isNotEmpty()) {
                        val contentArray = JsonArray()
                        contentArray.add(JsonObject().apply {
                            addProperty("type", "text")
                            addProperty("text", msg.content)
                        })
                        msg.images.forEach { imageUrl ->
                            contentArray.add(JsonObject().apply {
                                addProperty("type", "image_url")
                                add("image_url", JsonObject().apply {
                                    addProperty("url", imageUrl)
                                })
                            })
                        }
                        add("content", contentArray)
                    } else {
                        addProperty("content", msg.content)
                    }
                })
            }
            add("messages", messagesArray)
        }
        return json.toString()
    }

    override fun parseResponse(response: String): String {
        val json = JsonParser.parseString(response).asJsonObject
        val choices = json.getAsJsonArray("choices")
        if (choices.size() > 0) {
            val message = choices[0].asJsonObject.getAsJsonObject("message")
            val content = message.get("content")?.let {
                if (it.isJsonNull) null else it.asString
            }?.takeIf { it.isNotEmpty() }
            if (content != null) return content
            val reasoning = message.get("reasoning_content")?.let {
                if (it.isJsonNull) null else it.asString
            }?.takeIf { it.isNotEmpty() }
            if (reasoning != null) return reasoning
        }
        return ""
    }
}
