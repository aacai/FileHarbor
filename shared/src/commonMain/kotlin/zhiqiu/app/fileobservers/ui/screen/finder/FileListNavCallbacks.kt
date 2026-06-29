package zhiqiu.app.fileobservers.ui.screen.finder

/**
 * 文件列表通用的导航回调，供 mobile/desktop/finder 三种模式复用
 */
data class FileListNavCallbacks(
    val onNavigateToSettings: () -> Unit,
    val onNavigateToTranslate: () -> Unit,
    val onNavigateToFtpServer: () -> Unit,
    val onNavigateToQrScanner: () -> Unit,
    val onNavigateToAiChat: () -> Unit = {},
    val onOpenTextFile: (String) -> Unit,
    val onOpenImageFile: (directoryPath: String, initialIndex: Int) -> Unit,
    val onOpenDexViewer: (List<String>) -> Unit,
    val onOpenSoFile: (String) -> Unit,
    val onOpenArscFile: (String) -> Unit,
    val onControlFlowObfuscate: (dexFiles: List<String>, apkPath: String?) -> Unit,
    val onOpenVideoFile: (String) -> Unit
)
