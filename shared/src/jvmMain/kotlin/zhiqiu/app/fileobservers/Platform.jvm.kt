package zhiqiu.app.fileobservers

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import net.dongliu.apk.parser.ApkFile
import org.jetbrains.skia.Image as SkiaImage
import java.io.File

class JVMPlatform: Platform {
    override val name: String = "Java ${System.getProperty("java.version")}"
}

actual fun getPlatform(): Platform = JVMPlatform()

actual fun getDefaultStoragePath(): String = System.getProperty("user.home") ?: "/"

actual fun getDefaultWorkDirPath(): String = System.getProperty("user.home")?.let { "$it/Downloads" } ?: "/"

actual fun hasStoragePermission(): Boolean = true

actual fun installApk(filePath: String): Boolean = false

actual fun checkApkSignatureMatch(apkPath: String): SignatureMismatchInfo? = null

actual fun uninstallApp(packageName: String): Boolean = false

actual fun extractApkIcon(apkPath: String): ImageBitmap? {
    val file = File(apkPath)
    if (!file.exists()) return null

    return runCatching {
        val apkFile = ApkFile(file)
        val allIcons = apkFile.allIcons
        if (allIcons.isEmpty()) return null
        // Pick the largest icon (highest density)
        val iconBytes = allIcons.maxByOrNull { it.data.size }?.data ?: return null
        val skiaImage = SkiaImage.makeFromEncoded(iconBytes)
        skiaImage.toComposeImageBitmap()
    }.getOrNull()
}