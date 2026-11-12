package zhiqiu.app.fileobservers.ui.screen.filelist

import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexArchiveContext

/**
 * 文件列表通用的导航回调
 */
data class FileListNavCallbacks(
    val onNavigateToSettings: () -> Unit,
    val onNavigateToAbout: () -> Unit = {},
    val onNavigateToTranslate: () -> Unit,
    val onNavigateToFtpServer: () -> Unit,
    val onNavigateToQrScanner: () -> Unit,
    val onNavigateToAiChat: () -> Unit = {},
    val onNavigateToApkExtractor: () -> Unit = {},
    val onNavigateToTextEditor: () -> Unit = {},
    val onNavigateToLan: () -> Unit = {},
    val onNavigateToNativeEditor: (String) -> Unit = {},
    val onOpenDiff: (String, String) -> Unit = { _, _ -> },
    val onOpenTextFile: (String) -> Unit,
    val onOpenAndroidXml: (filePath: String, apkPath: String, entryName: String) -> Unit = { filePath, _, _ ->
        onOpenTextFile(filePath)
    },
    val onOpenImageFile: (imagePaths: List<String>, initialIndex: Int) -> Unit,
    val onOpenDexViewer: (List<String>, DexArchiveContext?) -> Unit,
    val onOpenSoFile: (String) -> Unit,
    val onOpenArscFile: (String) -> Unit
)
