package zhiqiu.app.fileobservers.core.util

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** 安全读取 JSON 字符串字段，忽略 null / JsonNull / 字面量 "null"。 */
fun JsonObject.stringFieldOrNull(key: String): String? {
    return when (val element = this[key]) {
        null, JsonNull -> null
        is JsonPrimitive -> element.contentOrNull
            ?.trim()
            ?.takeIf { it.isNotEmpty() && it != "null" }
        else -> null
    }
}

/** OpenAI 兼容流式 delta：优先 content，否则 reasoning_content（Kimi 等思考模型）。 */
fun JsonObject.extractStreamText(): String? {
    return stringFieldOrNull("content") ?: stringFieldOrNull("reasoning_content")
}

/** OpenAI 兼容非流式 message：合并 content 与 reasoning_content。 */
fun JsonObject.extractMessageText(): String {
    val content = stringFieldOrNull("content")
    val reasoning = stringFieldOrNull("reasoning_content")
    return when {
        content != null && reasoning != null && content != reasoning -> content + reasoning
        content != null -> content
        reasoning != null -> reasoning
        else -> ""
    }
}
