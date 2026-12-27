package zhiqiu.app.fileharbor.ui.screen.ai.model
import zhiqiu.app.fileharbor.currentTimeMillis

import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
data class AiConversation(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "新对话",
    val messages: List<AiMessage> = emptyList(),
    val providerId: String = "openai",
    val modelId: String = "gpt-4o",
    val createdAt: Long = currentTimeMillis(),
    val updatedAt: Long = currentTimeMillis()
)
