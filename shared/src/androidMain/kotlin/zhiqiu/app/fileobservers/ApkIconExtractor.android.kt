package zhiqiu.app.fileobservers

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

internal actual fun extractApkIconPlatform(apkPath: String): ImageBitmap? {
    val context = getApplicationContext() ?: return null
    return runCatching {
        val pm = context.packageManager
        val pkgInfo = pm.getPackageArchiveInfo(apkPath, 0) ?: return null
        val appInfo = pkgInfo.applicationInfo ?: return null
        // 未安装 APK 必须手动指定 sourceDir，否则 loadIcon 拿不到资源
        appInfo.sourceDir = apkPath
        appInfo.publicSourceDir = apkPath
        val drawable = appInfo.loadIcon(pm) ?: return null
        drawableToImageBitmap(drawable)
    }.getOrNull()
}

internal actual fun decodeApkIconBytes(bytes: ByteArray): ImageBitmap? {
    if (bytes.isEmpty()) return null
    val options = BitmapFactory.Options().apply {
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
}

private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap? {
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
