package zhiqiu.app.fileharbor.core.util

import androidx.compose.ui.graphics.ImageBitmap
import net.dongliu.apk.parser.ApkFile
import java.io.File

fun extractApkIcon(apkPath: String): ImageBitmap? {
    if (InstallerFormatVerifier.detect(apkPath) != InstallerFormat.APK) return null
    val file = File(apkPath)
    if (!file.exists()) return null

    // Android：优先 PackageManager（能正确处理 adaptive icon）
    extractApkIconPlatform(apkPath)?.let { return it }

    val iconBytes = runCatching {
        ApkFile(file).use { apkFile ->
            apkFile.allIcons
                .asSequence()
                .map { it.data }
                .filter { isRasterImageBytes(it) }
                .maxByOrNull { it.size }
        }
    }.getOrNull() ?: return null

    return decodeApkIconBytes(iconBytes)
}

/** PNG / JPEG / WEBP，排除 adaptive icon 的 XML 等无法 Bitmap 解码的数据 */
internal fun isRasterImageBytes(bytes: ByteArray): Boolean {
    if (bytes.size < 12) return false
    // PNG
    if (bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()) {
        return true
    }
    // JPEG
    if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) return true
    // WEBP: RIFF....WEBP
    if (bytes[0] == 0x52.toByte() && bytes[1] == 0x49.toByte() && bytes[2] == 0x46.toByte() && bytes[3] == 0x46.toByte() &&
        bytes[8] == 0x57.toByte() && bytes[9] == 0x45.toByte() && bytes[10] == 0x42.toByte() && bytes[11] == 0x50.toByte()
    ) {
        return true
    }
    return false
}

internal expect fun extractApkIconPlatform(apkPath: String): ImageBitmap?

internal expect fun decodeApkIconBytes(bytes: ByteArray): ImageBitmap?

/** PackageManager / 平台侧可读的基础 APK 信息（apk-parser 失败时的回退） */
data class ApkArchiveBasicInfo(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val targetSdkVersion: Int,
    val minSdkVersion: Int?,
    val icon: ImageBitmap? = null,
)

expect fun loadApkArchiveBasicInfo(apkPath: String): ApkArchiveBasicInfo?
