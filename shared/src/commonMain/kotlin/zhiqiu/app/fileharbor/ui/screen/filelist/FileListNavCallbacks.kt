package zhiqiu.app.fileharbor.ui.screen.filelist

import zhiqiu.app.fileharbor.ui.screen.dexviewer.DexArchiveContext

/**
 * 文件列表通用的导航回调
 */
data class FileListNavCallbacks(
    val onNavigateToSettings: () -> Unit,
    val onNavigateToDbManager: () -> Unit = {},
    val onNavigateToAbout: () -> Unit = {},
    val onNavigateToTranslate: () -> Unit,
    val onNavigateToFtpServer: () -> Unit,
    val onNavigateToQrScanner: () -> Unit,
    val onNavigateToAiChat: () -> Unit = {},
    val onNavigateToApkExtractor: () -> Unit = {},
    val onNavigateToTextEditor: () -> Unit = {},
    val onNavigateToLan: () -> Unit = {},
    val onNavigateToDownload: () -> Unit = {},
    val onNavigateToNativeEditor: (String) -> Unit = {},
    val onOpenDiff: (String, String) -> Unit = { _, _ -> },
    val onOpenTextFile: (String) -> Unit,
    /** 打开文本编辑器并自动高亮、定位到搜索关键词（默认回退到普通打开） */
    val onOpenTextFileWithHighlight: (filePath: String, query: String, caseSensitive: Boolean, useRegex: Boolean) -> Unit =
        { filePath, _, _, _ -> onOpenTextFile(filePath) },
    val onOpenAndroidXml: (filePath: String, apkPath: String, entryName: String) -> Unit = { filePath, _, _ ->
        onOpenTextFile(filePath)
    },
    val onOpenImageFile: (imagePaths: List<String>, initialIndex: Int) -> Unit,
    val onOpenDexViewer: (List<String>, DexArchiveContext?) -> Unit,
    val onOpenSoFile: (String) -> Unit,
    val onOpenArscFile: (String) -> Unit,
    val onOpenAbcFile: (String) -> Unit = {},
    val onOpenSqliteFile: (String) -> Unit = {},
)
