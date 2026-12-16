package zhiqiu.app.fileharbor

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.PointerEvent

interface Platform {
    val name: String
}

data class SignatureMismatchInfo(
    val packageName: String,
    val apkSignature: String,
    val installedSignature: String
)

expect fun getPlatform(): Platform

expect fun getDefaultStoragePath(): String

expect fun getDefaultWorkDirPath(): String

expect fun hasStoragePermission(): Boolean

expect fun installApk(filePath: String): Boolean

expect fun extractVideoThumbnail(videoPath: String, timeUs: Long = 333_333L): ImageBitmap?

/** 解码图片缩略图；HEIC/HEIF 等 Coil 不支持的格式需走平台解码 */
expect fun extractImageThumbnail(imagePath: String, maxSize: Int = 256): ImageBitmap?

expect fun checkApkSignatureMatch(apkPath: String): SignatureMismatchInfo?

expect fun uninstallApp(packageName: String): Boolean

expect fun getTempDir(): String

expect fun getHomeDir(): String

expect fun getSigningKeyDir(): String

expect fun currentTimeMillis(): Long

/** 用系统默认应用打开任意文件（按扩展名自动推断 MIME）。失败时返回 false。 */
expect fun openFileWithSystem(filePath: String): Boolean

internal expect fun readImageFormat(imagePath: String): String?

internal expect fun readImageDimensions(imagePath: String): Pair<Int, Int>?

internal expect fun supportsImageWallpaper(): Boolean

internal expect suspend fun setImageWallpaper(imagePath: String): Boolean

/** 在指定本地路径打开系统终端。FTP/SFTP 等非本地路径或当前平台不支持时返回 false。 */
expect fun openTerminal(path: String, terminalType: String): Boolean

/** 当前是否为 Windows 平台（仅桌面端有意义，Android 恒为 false）。 */
expect fun isWindows(): Boolean

/** 桌面端次级点击（macOS 双指点击 / 鼠标右键）；Android 恒为 false。 */
internal expect fun PointerEvent.isSecondaryClick(): Boolean

/** 接收文件的默认保存目录（默认位于「下载」目录下的 FileHarborReceived）。 */
expect fun getDefaultReceiveDir(): String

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

expect fun getInstalledApks(): List<InstalledAppInfo>

/** 按需加载单个应用图标，供列表可见行调用并缓存，避免一次性加载全部应用图标。 */
expect fun loadAppIcon(packageName: String): ImageBitmap?

/** Android 11+ 需 QUERY_ALL_PACKAGES 才能枚举全部已安装应用 */
expect fun hasQueryAllPackagesPermission(): Boolean
