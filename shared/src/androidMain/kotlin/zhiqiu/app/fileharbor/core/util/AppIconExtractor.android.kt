package zhiqiu.app.fileharbor.core.util

import androidx.compose.ui.graphics.ImageBitmap
import zhiqiu.app.fileharbor.getApplicationContext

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
