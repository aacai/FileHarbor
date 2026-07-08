package zhiqiu.app.fileobservers

import androidx.compose.ui.graphics.ImageBitmap
import net.dongliu.apk.parser.ApkFile
import java.io.File

fun extractApkIcon(apkPath: String): ImageBitmap? {
    val file = File(apkPath)
    if (!file.exists()) return null

    val iconBytes = runCatching {
        ApkFile(file).use { apkFile ->
            apkFile.allIcons.maxByOrNull { it.data.size }?.data
        }
    }.getOrNull() ?: return null

    return decodeApkIconBytes(iconBytes)
}

internal expect fun decodeApkIconBytes(bytes: ByteArray): ImageBitmap?
