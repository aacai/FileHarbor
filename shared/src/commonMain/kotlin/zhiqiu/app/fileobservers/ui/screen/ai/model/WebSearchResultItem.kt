package zhiqiu.app.fileobservers.ui.screen.ai.model

import kotlinx.serialization.Serializable

@Serializable
data class WebSearchResultItem(
    val title: String,
    val snippet: String,
    val url: String,
    val source: String = ""
)
