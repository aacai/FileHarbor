package zhiqiu.app.fileobservers

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import java.io.File

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

actual fun getPlatform(): Platform = AndroidPlatform()

actual fun getDefaultStoragePath(): String = Environment.getExternalStorageDirectory().absolutePath

actual fun hasStoragePermission(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        true
    }
}

actual fun installApk(filePath: String): Boolean {
    val context = _applicationContext ?: return false
    val file = File(filePath)
    if (!file.exists()) return false

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        if (!context.packageManager.canRequestPackageInstalls()) {
            val intent = Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return false
        }
    }

    val intent = Intent(Intent.ACTION_VIEW).apply {
        val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } else {
            Uri.fromFile(file)
        }
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    return runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

private var _applicationContext: android.content.Context? = null

fun initPlatformContext(context: android.content.Context) {
    _applicationContext = context.applicationContext
}

actual fun extractApkIcon(apkPath: String): ImageBitmap? {
    val context = _applicationContext ?: return null
    val file = File(apkPath)
    if (!file.exists()) return null

    return runCatching {
        val pm = context.packageManager
        val info = pm.getPackageArchiveInfo(apkPath, 0) ?: return null
        val appInfo = info.applicationInfo ?: return null
        appInfo.sourceDir = apkPath
        appInfo.publicSourceDir = apkPath
        val drawable = appInfo.loadIcon(pm) ?: return null
        val bitmap = drawableToBitmap(drawable) ?: return null
        bitmap.asImageBitmap()
    }.getOrNull()
}

private fun drawableToBitmap(drawable: Drawable): Bitmap? {
    if (drawable is BitmapDrawable) return drawable.bitmap

    val isAdaptive = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable
    val width = if (isAdaptive) 108 else drawable.intrinsicWidth.coerceAtLeast(1)
    val height = if (isAdaptive) 108 else drawable.intrinsicHeight.coerceAtLeast(1)

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, width, height)
    drawable.draw(canvas)
    return bitmap
}

actual fun checkApkSignatureMatch(apkPath: String): SignatureMismatchInfo? {
    val context = _applicationContext ?: return null
    val pm = context.packageManager
    val file = File(apkPath)
    if (!file.exists()) return null

    val apkInfo = runCatching {
        pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNATURES)
    }.getOrNull() ?: return null

    val apkPackageName = apkInfo.packageName ?: return null
    val apkSigs = apkInfo.signatures?.map { it.toCharsString() }?.sorted()?.joinToString() ?: return null

    val installedInfo = runCatching {
        pm.getPackageInfo(apkPackageName, PackageManager.GET_SIGNATURES)
    }.getOrNull() ?: return null

    val installedSigs = installedInfo.signatures?.map { it.toCharsString() }?.sorted()?.joinToString() ?: return null

    return if (apkSigs != installedSigs) {
        SignatureMismatchInfo(apkPackageName, apkSigs, installedSigs)
    } else {
        null
    }
}

actual fun uninstallApp(packageName: String): Boolean {
    val context = _applicationContext ?: return false
    return runCatching {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}