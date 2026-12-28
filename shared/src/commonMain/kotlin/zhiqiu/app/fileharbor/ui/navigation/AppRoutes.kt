package zhiqiu.app.fileharbor.ui.navigation

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import zhiqiu.app.fileharbor.domain.model.LanDevice
import zhiqiu.app.fileharbor.ui.screen.dexviewer.DexArchiveContext

private val navJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

@Serializable
data object FileListRoute

@Serializable
data object DbManagerRoute

@Serializable
data object SettingsRoute

@Serializable
data object SignatureManagementRoute

@Serializable
data object AboutRoute

@Serializable
data object LicensesRoute

@Serializable
data object TranslateRoute

@Serializable
data object FtpServerRoute

@Serializable
data object QrScannerRoute

@Serializable
data object AiChatRoute

@Serializable
data object AiSettingsRoute

@Serializable
data object DownloadRoute

@Serializable
data object ApkExtractorRoute

@Serializable
data object LanRoute

@Serializable
data object LanSettingsRoute

@Serializable
data class SqliteEditorRoute(
    val filePath: String = "",
    val connectionId: String? = null,
)

@Serializable
data class TextEditorRoute(
    val filePath: String = "",
    val sourceApkPath: String = "",
    val sourceEntryName: String = "",
    val initialSearchQuery: String = "",
    val initialSearchCaseSensitive: Boolean = false,
    val initialSearchRegex: Boolean = false,
)

@Serializable
data class ImagePreviewRoute(
    val pathsJson: String,
    val initialIndex: Int = 0,
) {
    fun paths(): List<String> = navJson.decodeFromString(pathsJson)

    companion object {
        fun of(paths: List<String>, initialIndex: Int = 0) =
            ImagePreviewRoute(navJson.encodeToString(paths), initialIndex)
    }
}

@Serializable
data class DexViewerRoute(
    val dexFilesJson: String,
    val archiveContextJson: String = "",
) {
    fun dexFiles(): List<String> = navJson.decodeFromString(dexFilesJson)

    fun archiveContext(): DexArchiveContext? =
        archiveContextJson.takeIf { it.isNotBlank() }?.let { navJson.decodeFromString(it) }

    companion object {
        fun of(dexFiles: List<String>, archiveContext: DexArchiveContext? = null) =
            DexViewerRoute(
                dexFilesJson = navJson.encodeToString(dexFiles),
                archiveContextJson = archiveContext?.let { navJson.encodeToString(it) } ?: "",
            )
    }
}

@Serializable
data class SoViewerRoute(val soPath: String)

@Serializable
data class ArscViewerRoute(val arscPath: String)

@Serializable
data class AbcViewerRoute(val abcPath: String)

@Serializable
data class ArscXmlEditorRoute(
    val arscPath: String,
    val typeId: Int,
    val pkgId: Int,
)

@Serializable
data class TextDiffRoute(val leftPath: String, val rightPath: String)

@Serializable
data class DeviceTransferRoute(val deviceJson: String) {
    fun device(): LanDevice = navJson.decodeFromString(deviceJson)

    companion object {
        fun of(device: LanDevice) = DeviceTransferRoute(navJson.encodeToString(device))
    }
}

@Serializable
data class SmaliEditorRoute(
    val dexPath: String,
    val className: String,
    val stripLineInfo: Boolean = false,
)

@Serializable
data class JavaDecompileRoute(
    val dexPath: String,
    val className: String,
    val decompileType: String,
    val jadxMode: String,
)

@Serializable
data class IrAnalysisRoute(val dexPath: String, val className: String)
