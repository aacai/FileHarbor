package zhiqiu.app.fileobservers.ui.screen.ai.model

import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
data class AiMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: AiRole,
    val content: String,
    val images: List<String> = emptyList(),
    val timestamp: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false,
    val searchQuery: String? = null,
    val searchResults: List<WebSearchResultItem>? = null
)

@Serializable
enum class AiRole {
    USER,
    ASSISTANT,
    SYSTEM
}
