package zhiqiu.app.fileharbor.core.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import zhiqiu.app.fileharbor.getApplicationContext
import java.io.File

internal actual fun extractApkIconPlatform(apkPath: String): ImageBitmap? {
    return loadApkArchiveBasicInfo(apkPath)?.icon
}

actual fun loadApkArchiveBasicInfo(apkPath: String): ApkArchiveBasicInfo? {
    val context = getApplicationContext() ?: return null
    return runCatching {
        val pm = context.packageManager
        val pkgInfo = pm.getPackageArchiveInfo(apkPath, 0) ?: return null
        val appInfo = pkgInfo.applicationInfo ?: return null
        // 未安装 APK 必须手动指定 sourceDir，否则 loadIcon / label 拿不到资源
        appInfo.sourceDir = apkPath
        appInfo.publicSourceDir = apkPath
        val label = runCatching { appInfo.loadLabel(pm)?.toString() }.getOrNull().orEmpty()
        val icon = runCatching {
            appInfo.loadIcon(pm)?.let { drawableToImageBitmap(it) }
        }.getOrNull()
        @Suppress("DEPRECATION")
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode
        } else {
            pkgInfo.versionCode.toLong()
        }
        ApkArchiveBasicInfo(
            appName = label.ifBlank { File(apkPath).name },
            packageName = pkgInfo.packageName.orEmpty(),
            versionName = pkgInfo.versionName.orEmpty(),
            versionCode = versionCode,
            targetSdkVersion = appInfo.targetSdkVersion,
            minSdkVersion = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                appInfo.minSdkVersion
            } else {
                null
            },
            icon = icon
        )
    }.getOrNull()
}

internal actual fun decodeApkIconBytes(bytes: ByteArray): ImageBitmap? {
    if (bytes.isEmpty()) return null
    val options = BitmapFactory.Options().apply {
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
}

internal fun drawableToImageBitmap(drawable: Drawable): ImageBitmap? {
    if (drawable is BitmapDrawable) {
        val bmp = drawable.bitmap ?: return null
        // 拷贝一份，避免原 drawable 位图被回收后 Compose 画不出
        val copy = bmp.copy(Bitmap.Config.ARGB_8888, false) ?: bmp
        return copy.asImageBitmap()
    }

    val isAdaptive = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable
    val width = if (isAdaptive) 108 else drawable.intrinsicWidth.coerceAtLeast(1)
    val height = if (isAdaptive) 108 else drawable.intrinsicHeight.coerceAtLeast(1)

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, width, height)
    drawable.draw(canvas)
    return bitmap.asImageBitmap()
}
