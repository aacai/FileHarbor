package zhiqiu.app.fileharbor

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.PointerEvent

/** 鸿蒙端 Platform.kt 的 actual 实现：基础路径走原生文件模块，平台专属能力安全降级。 */
private object OhosPlatform : Platform {
    override val name: String = "HarmonyOS"
}

private fun storageRoot(): String = java.io.File.separator

actual fun getPlatform(): Platform = OhosPlatform
actual fun getDefaultStoragePath(): String = storageRoot()
actual fun getDefaultWorkDirPath(): String = storageRoot()
actual fun hasStoragePermission(): Boolean = true
actual fun installApk(filePath: String): Boolean = false
actual fun extractVideoThumbnail(videoPath: String, timeUs: Long): ImageBitmap? = null
actual fun extractImageThumbnail(imagePath: String, maxSize: Int): ImageBitmap? = null
actual fun checkApkSignatureMatch(apkPath: String): SignatureMismatchInfo? = null
actual fun uninstallApp(packageName: String): Boolean = false
actual fun getTempDir(): String = storageRoot()
actual fun getHomeDir(): String = storageRoot()
actual fun getSigningKeyDir(): String = storageRoot()
actual fun currentTimeMillis(): Long =
    kotlin.system.getTimeMillis()
actual fun openFileWithSystem(filePath: String): Boolean = false
internal actual fun readImageFormat(imagePath: String): String? = null
internal actual fun readImageDimensions(imagePath: String): Pair<Int, Int>? = null
internal actual fun supportsImageWallpaper(): Boolean = false
internal actual suspend fun setImageWallpaper(imagePath: String): Boolean = false
actual fun openTerminal(path: String, terminalType: String): Boolean = false
actual fun isWindows(): Boolean = false
internal actual fun PointerEvent.isSecondaryClick(): Boolean = false
actual fun getDefaultReceiveDir(): String = storageRoot()
actual fun getInstalledApks(): List<InstalledAppInfo> = emptyList()
actual fun loadAppIcon(packageName: String): ImageBitmap? = null
actual fun hasQueryAllPackagesPermission(): Boolean = false
