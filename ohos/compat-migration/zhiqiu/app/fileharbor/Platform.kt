package zhiqiu.app.fileharbor

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.PointerEvent

/** 鸿蒙侧 Platform.kt 的统一实现（expect/actual 合并为单份降级实现，供全量迁移源集使用）。 */

interface Platform {
    val name: String
}

data class SignatureMismatchInfo(
    val packageName: String,
    val apkSignature: String,
    val installedSignature: String
)

private object OhosPlatform : Platform {
    override val name: String = "HarmonyOS"
}

private fun storageRoot(): String = "/"

fun getPlatform(): Platform = OhosPlatform
fun getDefaultStoragePath(): String = storageRoot()
fun getDefaultWorkDirPath(): String = storageRoot()
fun hasStoragePermission(): Boolean = true
fun installApk(filePath: String): Boolean = false
fun extractVideoThumbnail(videoPath: String, timeUs: Long = 333_333L): ImageBitmap? = null
fun extractImageThumbnail(imagePath: String, maxSize: Int = 256): ImageBitmap? = null
fun checkApkSignatureMatch(apkPath: String): SignatureMismatchInfo? = null
fun uninstallApp(packageName: String): Boolean = false
fun getTempDir(): String = "/tmp"
fun getHomeDir(): String = storageRoot()
fun getSigningKeyDir(): String = storageRoot()
fun currentTimeMillis(): Long = kotlin.system.getTimeMillis()
fun openFileWithSystem(filePath: String): Boolean = false
internal fun readImageFormat(imagePath: String): String? = null
internal fun readImageDimensions(imagePath: String): Pair<Int, Int>? = null
internal fun supportsImageWallpaper(): Boolean = false
internal suspend fun setImageWallpaper(imagePath: String): Boolean = false
fun openTerminal(path: String, terminalType: String): Boolean = false
fun isWindows(): Boolean = false
internal fun PointerEvent.isSecondaryClick(): Boolean = false
fun getDefaultReceiveDir(): String = "/Downloads"

data class InstalledAppInfo(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val sourceDir: String,
    val lastUpdateTime: Long,
    val icon: ImageBitmap? = null,
    val isSystemApp: Boolean = false,
    val fileSize: Long = 0L
)

fun getInstalledApks(): List<InstalledAppInfo> = emptyList()
fun loadAppIcon(packageName: String): ImageBitmap? = null
fun hasQueryAllPackagesPermission(): Boolean = false
