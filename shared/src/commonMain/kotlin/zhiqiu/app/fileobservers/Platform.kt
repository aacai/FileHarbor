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

expect fun extractApkIcon(apkPath: String): ImageBitmap?

expect fun extractVideoThumbnail(videoPath: String, timeUs: Long = 1_000_000L): ImageBitmap?

expect fun checkApkSignatureMatch(apkPath: String): SignatureMismatchInfo?

expect fun uninstallApp(packageName: String): Boolean

expect fun getTempDir(): String

expect fun getHomeDir(): String

expect fun currentTimeMillis(): Long

expect fun openVideoFile(filePath: String): Boolean