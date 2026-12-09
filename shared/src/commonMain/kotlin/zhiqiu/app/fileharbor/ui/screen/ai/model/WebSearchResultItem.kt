package zhiqiu.app.fileharbor.ui.screen.ai.model

import kotlinx.serialization.Serializable

@Serializable
data class WebSearchResultItem(
    val title: String,
    val snippet: String,
    val url: String,
    val source: String = ""
)
