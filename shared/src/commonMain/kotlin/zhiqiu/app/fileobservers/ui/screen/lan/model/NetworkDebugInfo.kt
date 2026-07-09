package zhiqiu.app.fileobservers.ui.screen.lan.model

data class NetworkDebugInfo(
    val localIp: String = "",
    val udpPort: Int = 53417,
    val httpPort: Int = 53417,
    val networkInterfaceName: String = "",
    val broadcastAddress: String = "",
    val multicastLockAcquired: Boolean = false,
    val httpServerRunning: Boolean = false,
    val lastError: String = "",
    val scanRound: Int = 0
)
