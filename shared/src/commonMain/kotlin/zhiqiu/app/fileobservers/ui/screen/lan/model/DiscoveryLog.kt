package zhiqiu.app.fileobservers.ui.screen.lan.model

data class DiscoveryLog(
    val timestamp: Long,
    val level: LogLevel,
    val category: LogCategory,
    val message: String,
    val details: Map<String, String> = emptyMap()
)

enum class LogLevel { INFO, WARN, ERROR }
enum class LogCategory { UDP, HTTP, PAIR, ERROR }
