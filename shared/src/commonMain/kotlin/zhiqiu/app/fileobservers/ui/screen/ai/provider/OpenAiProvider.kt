package zhiqiu.app.fileobservers.ui.screen.ai.provider

import zhiqiu.app.fileobservers.core.util.extractMessageText
import zhiqiu.app.fileobservers.core.util.extractStreamText
import zhiqiu.app.fileobservers.ui.screen.ai.model.AiMessage
import zhiqiu.app.fileobservers.ui.screen.ai.model.AiRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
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
                val json = Json.parseToJsonElement(value).jsonObject
                val choices = json["choices"]?.jsonArray ?: return@mapNotNull null
                if (choices.isEmpty()) return@mapNotNull null
                choices[0].jsonObject["delta"]?.jsonObject?.extractStreamText()
            }
    }

    override fun buildRequestBody(
        messages: List<AiMessage>,
        model: String,
        systemPrompt: String?,
        config: AiConfig
    ): String {
        val json = buildJsonObject {
            put("model", model)
            put("stream", config.stream)
            put("max_tokens", config.maxTokens)
            put("temperature", config.temperature)
            put("top_p", config.topP)
            put("frequency_penalty", config.frequencyPenalty)
            put("presence_penalty", config.presencePenalty)

            val messagesArray = buildJsonArray {
                systemPrompt?.let { prompt ->
                    add(buildJsonObject {
                        put("role", "system")
                        put("content", prompt)
                    })
                }

                messages.forEach { msg ->
                    add(buildJsonObject {
                        put("role", when (msg.role) {
                            AiRole.USER -> "user"
                            AiRole.ASSISTANT -> "assistant"
                            AiRole.SYSTEM -> "system"
                        })
                        if (msg.images.isNotEmpty()) {
                            put("content", buildJsonArray {
                                add(buildJsonObject {
                                    put("type", "text")
                                    put("text", msg.content)
                                })
                                msg.images.forEach { imageUrl ->
                                    add(buildJsonObject {
                                        put("type", "image_url")
                                        put("image_url", buildJsonObject {
                                            put("url", imageUrl)
                                        })
                                    })
                                }
                            })
                        } else {
                            put("content", msg.content)
                        }
                    })
                }
            }
            put("messages", messagesArray)
        }
        return json.toString()
    }

    override fun parseResponse(response: String): String {
        val json = Json.parseToJsonElement(response).jsonObject
        val choices = json["choices"]?.jsonArray
        if (choices != null && choices.isNotEmpty()) {
            return choices[0].jsonObject["message"]?.jsonObject?.extractMessageText() ?: ""
        }
        return ""
    }
}
