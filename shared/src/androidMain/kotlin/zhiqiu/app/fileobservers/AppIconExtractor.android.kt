package zhiqiu.app.fileobservers

import androidx.compose.ui.graphics.ImageBitmap

internal actual fun extractAppBundleIcon(appPath: String): ImageBitmap? = null

internal actual fun extractInstalledAppIcon(packageName: String): ImageBitmap? {
    val context = getApplicationContext() ?: return null
    return runCatching {
        val pm = context.packageManager
        val appInfo = pm.getApplicationInfo(packageName, 0) ?: return null
        val drawable = appInfo.loadIcon(pm) ?: return null
        drawableToImageBitmap(drawable)
    }.getOrNull()
}
