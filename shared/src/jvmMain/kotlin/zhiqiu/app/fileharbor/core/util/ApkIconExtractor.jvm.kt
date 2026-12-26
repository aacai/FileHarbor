package zhiqiu.app.fileharbor.core.util

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Image as SkiaImage

internal actual fun extractApkIconPlatform(apkPath: String): ImageBitmap? = null

internal actual fun decodeApkIconBytes(bytes: ByteArray): ImageBitmap? {
    return runCatching {
        SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
    }.getOrNull()
}

actual fun loadApkArchiveBasicInfo(apkPath: String): ApkArchiveBasicInfo? = null
