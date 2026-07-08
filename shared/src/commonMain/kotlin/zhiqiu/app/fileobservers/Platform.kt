package zhiqiu.app.fileobservers

import androidx.compose.ui.graphics.ImageBitmap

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

expect fun currentTimeMillis(): Long

expect fun openVideoFile(filePath: String): Boolean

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

/** Android 11+ 需 QUERY_ALL_PACKAGES 才能枚举全部已安装应用 */
expect fun hasQueryAllPackagesPermission(): Boolean