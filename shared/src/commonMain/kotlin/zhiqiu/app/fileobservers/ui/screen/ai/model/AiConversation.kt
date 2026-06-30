package zhiqiu.app.fileobservers.ui.screen.ai.model

import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
data class AiConversation(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "新对话",
    val messages: List<AiMessage> = emptyList(),
    val providerId: String = "openai",
    val modelId: String = "gpt-4o",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
