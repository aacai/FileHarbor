package zhiqiu.app.fileharbor

import zhiqiu.app.fileharbor.core.util.detectImageHeaderFormat
import android.app.PendingIntent
import android.app.WallpaperManager
import android.content.ClipData
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.Manifest
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import zhiqiu.app.fileharbor.core.saf.getPersistedSafTreeUri
import zhiqiu.app.fileharbor.core.saf.hasSafTreeAccess
import zhiqiu.app.fileharbor.core.util.ApkSigner
import zhiqiu.app.fileharbor.core.util.ShizukuApkInstaller
import android.media.MediaMetadataRetriever
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile
import kotlin.math.max
import kotlin.math.min

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

actual fun getPlatform(): Platform = AndroidPlatform()

actual fun getDefaultStoragePath(): String {
    // 无全部文件访问时，用已持久化的 SAF 树作为浏览根，才能正确管理用户授权目录
    val hasAllFiles =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()
    if (!hasAllFiles) {
        getPersistedSafTreeUri()?.let { return it }
    }
    return Environment.getExternalStorageDirectory().absolutePath
}

actual fun getDefaultWorkDirPath(): String =
    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).absolutePath

actual fun getDefaultReceiveDir(): String {
    // 公共「下载」目录下的 FileHarborReceived。
    // 本 App 已声明并申请 MANAGE_EXTERNAL_STORAGE（hasStoragePermission 也据此判断），
    // 因此 Android 11+ 也能直接对该目录做 File 读写（moveFileToDestination 内部已 mkdirs）。
    val base = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
    return File(base, "FileHarborReceived").absolutePath
}

actual fun hasStoragePermission(): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        if (Environment.isExternalStorageManager()) return true
        return hasSafTreeAccess()
    }
    return true
}

actual fun installApk(filePath: String): Boolean {
    val context = _applicationContext ?: return false
    val file = File(filePath)
    if (!file.exists()) return false

    val ext = file.extension.lowercase()
    if (ext == "apks" || ext == "xapk") {
        return installSplitContainer(context, file)
    }

    // 有 Shizuku 权限时优先会话安装（免系统确认框）；未授权会顺带弹出授权请求
    if (ShizukuApkInstaller.tryInstall(listOf(file))) {
        return true
    }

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

/**
 * 安装 .apks / .xapk 容器：解压内部所有 APK，借助 [PackageInstaller] 多包会话安装。
 * 拆分/增量 APK 无法用单文件 ACTION_VIEW 安装。
 */
private fun installSplitContainer(context: Context, container: File): Boolean {
    val tempDir = File(context.cacheDir, "apk_install_" + System.nanoTime())
    if (!tempDir.mkdirs()) return false
    val apks = extractContainerApksAndroid(container, tempDir)
    if (apks.isEmpty()) {
        tempDir.deleteRecursively()
        return false
    }
    // 拆分包同样优先 Shizuku；失败再走本应用 PackageInstaller（可能仍需用户确认）
    if (ShizukuApkInstaller.tryInstall(apks)) {
        tempDir.deleteRecursively()
        return true
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        !context.packageManager.canRequestPackageInstalls()
    ) {
        try {
            val intent = Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (t: Throwable) {
        }
        tempDir.deleteRecursively()
        return false
    }
    return try {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        val sessionId = installer.createSession(params)
        val session = installer.openSession(sessionId)
        try {
            for (apk in apks) {
                session.openWrite(apk.name, 0, apk.length()).use { out ->
                    apk.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
            }
            val action = "zhiqiu.app.fileharbor.INSTALL_STATUS"
            val pi = PendingIntent.getBroadcast(
                context,
                sessionId,
                Intent(action).setPackage(context.packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(c: Context?, intent: Intent?) {
                    try { context.unregisterReceiver(this) } catch (_: Exception) {
                    }
                }
            }
            context.registerReceiver(receiver, IntentFilter(action))
            session.commit(pi.intentSender)
            true
        } catch (t: Throwable) {
            try { session.abandon() } catch (_: Exception) {
            }
            false
        } finally {
            tempDir.deleteRecursively()
        }
    } catch (t: Throwable) {
        tempDir.deleteRecursively()
        false
    }
}

private fun extractContainerApksAndroid(container: File, tempDir: File): List<File> {
    val out = mutableListOf<File>()
    try {
        ZipFile(container).use { zip ->
            for (entry in zip.entries()) {
                if (entry.isDirectory) continue
                if (entry.name.lowercase().endsWith(".apk")) {
                    val target = File(tempDir, File(entry.name).name)
                    zip.getInputStream(entry).use { input -> target.outputStream().use { input.copyTo(it) } }
                    out.add(target)
                }
            }
        }
    } catch (t: Throwable) {
        return emptyList()
    }
    return out
}

/**
 * 容器（.apks/.xapk）解压出 base.apk（没有则取首个 APK）用于读取包名；单 APK 直接返回。
 */
private fun resolveBaseApkForAndroid(apkPath: String): File? {
    val file = File(apkPath)
    if (!file.exists()) return null
    val ext = file.extension.lowercase()
    if (ext != "apks" && ext != "xapk") return file
    val dir = File(System.getProperty("java.io.tmpdir"), "apkbase_" + System.nanoTime())
    if (!dir.mkdirs()) return null
    var base: File? = null
    try {
        ZipFile(file).use { zip ->
            for (entry in zip.entries()) {
                if (entry.isDirectory) continue
                if (!entry.name.lowercase().endsWith(".apk")) continue
                val target = File(dir, File(entry.name).name)
                zip.getInputStream(entry).use { input -> target.outputStream().use { input.copyTo(it) } }
                if (entry.name.equals("base.apk", ignoreCase = true)) {
                    base = target
                    break
                }
                if (base == null) base = target
            }
        }
    } catch (t: Throwable) {
        dir.deleteRecursively()
        return null
    }
    return base ?: run { dir.deleteRecursively(); null }
}

private var _applicationContext: android.content.Context? = null

fun initPlatformContext(context: android.content.Context) {
    _applicationContext = context.applicationContext
    ShizukuApkInstaller.init()
}

fun getApplicationContext(): android.content.Context? = _applicationContext

actual fun extractVideoThumbnail(videoPath: String, timeUs: Long): ImageBitmap? {
    val file = File(videoPath)
    if (!file.exists()) return null

    return runCatching {
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(videoPath)
        val bitmap = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        retriever.release()
        bitmap?.asImageBitmap()
    }.getOrNull()
}

actual fun extractImageThumbnail(imagePath: String, maxSize: Int): ImageBitmap? {
    val file = File(imagePath)
    if (!file.exists()) return null

    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(file)
            val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val minDim = min(info.size.width, info.size.height).coerceAtLeast(1)
                var sampleSize = max(1, minDim / maxSize.coerceAtLeast(1))
                sampleSize = sampleSize.takeHighestOneBit()
                decoder.setTargetSampleSize(sampleSize)
            }
            bitmap.asImageBitmap()
        } else {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(imagePath, options)
            options.inSampleSize = calculateInSampleSize(options, maxSize, maxSize)
            options.inJustDecodeBounds = false
            BitmapFactory.decodeFile(imagePath, options)?.asImageBitmap()
        }
    }.getOrNull()
}

private fun calculateInSampleSize(
    options: BitmapFactory.Options,
    reqWidth: Int,
    reqHeight: Int,
): Int {
    val height = options.outHeight
    val width = options.outWidth
    var inSampleSize = 1
    if (height > reqHeight || width > reqWidth) {
        val halfHeight = height / 2
        val halfWidth = width / 2
        while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
            inSampleSize *= 2
        }
    }
    return inSampleSize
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
    val baseFile = resolveBaseApkForAndroid(apkPath) ?: file
    val tempToClean = if (baseFile.absolutePath != apkPath) baseFile.parentFile else null

    val apkPackageName = runCatching {
        pm.getPackageArchiveInfo(baseFile.absolutePath, 0)
    }.getOrNull()?.packageName ?: return null.also { tempToClean?.deleteRecursively() }

    // 应用未安装则不存在签名冲突
    runCatching { pm.getPackageInfo(apkPackageName, 0) }.getOrNull()
        ?: return null.also { tempToClean?.deleteRecursively() }

    // base apk 临时文件仅用于读取包名；证书比对由 getApkCertFingerprints 自行解压容器，此处可清理
    tempToClean?.deleteRecursively()

    // 取已安装 APK 的实体文件路径（base.apk），用与待安装 APK 完全相同的 ApkVerifier 验签，
    // 避免 PackageManager 签名信息（apkContentsSigners）与 APK 文件验签结果不一致导致误判。
    val installedApkPath = runCatching {
        val appInfo = pm.getApplicationInfo(apkPackageName, 0)
        appInfo.publicSourceDir ?: appInfo.sourceDir
    }.getOrNull()

    val apkCerts = ApkSigner.getApkCertFingerprints(apkPath) ?: return null
    val installedCerts = installedApkPath?.let { ApkSigner.getApkCertFingerprints(it) }
        ?: getInstalledAppCertFingerprints(pm, apkPackageName) // 兜底：文件不可读时回退 PM
        ?: return null

    return if (apkCerts != installedCerts) {
        SignatureMismatchInfo(apkPackageName, apkCerts, installedCerts)
    } else {
        null
    }
}

private fun getInstalledAppCertFingerprints(pm: PackageManager, packageName: String): String? {
    val sigBytesList = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo ?: return null
            signingInfo.apkContentsSigners.toList()
        } else {
            @Suppress("DEPRECATION")
            val info = pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
            info.signatures?.toList() ?: return null
        }
    }.getOrNull() ?: return null

    return sigBytesList
        .map { sig ->
            val md = MessageDigest.getInstance("SHA-256")
            md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }
        .sorted()
        .joinToString()
}

actual fun getTempDir(): String =
    _applicationContext?.cacheDir?.absolutePath ?: Environment.getExternalStorageDirectory().absolutePath

actual fun getHomeDir(): String = getDefaultStoragePath()

actual fun getSigningKeyDir(): String = java.io.File(
    checkNotNull(_applicationContext).filesDir, "signing-keys",
).absolutePath

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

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

internal actual fun readImageFormat(imagePath: String): String? = runCatching {
    if (imagePath.startsWith("content://", ignoreCase = true)) {
        _applicationContext?.contentResolver?.openInputStream(Uri.parse(imagePath))?.use(::detectImageHeaderFormat)
    } else {
        File(imagePath).inputStream().use(::detectImageHeaderFormat)
    }
}.getOrNull()

internal actual fun readImageDimensions(imagePath: String): Pair<Int, Int>? = runCatching {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    if (imagePath.startsWith("content://", ignoreCase = true)) {
        _applicationContext?.contentResolver?.openInputStream(Uri.parse(imagePath))?.use {
            BitmapFactory.decodeStream(it, null, options)
        }
    } else {
        BitmapFactory.decodeFile(imagePath, options)
    }
    if (options.outWidth > 0 && options.outHeight > 0) options.outWidth to options.outHeight else null
}.getOrNull()

internal actual fun supportsImageWallpaper(): Boolean {
    val context = _applicationContext ?: return false
    val manager = WallpaperManager.getInstance(context)
    return manager.isWallpaperSupported && manager.isSetWallpaperAllowed
}

internal actual suspend fun setImageWallpaper(imagePath: String): Boolean {
    val context = _applicationContext ?: return false
    if (!supportsImageWallpaper()) return false
    val authority = "${context.packageName}.fileprovider"
    var staged: File? = null
    var launched = false
    try {
        val uri = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            if (imagePath.startsWith("content://", ignoreCase = true)) return@withContext Uri.parse(imagePath)
            val source = File(imagePath)
            if (!source.isFile) return@withContext null
            try {
                FileProvider.getUriForFile(context, authority, source)
            } catch (_: IllegalArgumentException) {
                // Extracted and downloaded images may be outside the provider's existing roots.
                val cache = File(context.cacheDir, "wallpaper")
                if (!cache.isDirectory && !cache.mkdirs()) return@withContext null
                val expiry = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
                cache.listFiles()?.filter { it.lastModified() < expiry }?.forEach { it.delete() }
                val suffix = source.extension.takeIf { it.matches(Regex("[a-zA-Z0-9]{1,12}")) }
                val temporary = File.createTempFile("image-", suffix?.let { ".$it" }, cache)
                staged = temporary
                source.copyTo(temporary, overwrite = true)
                FileProvider.getUriForFile(context, authority, temporary)
            }
        } ?: return false
        val intent = WallpaperManager.getInstance(context).getCropAndSetWallpaperIntent(uri).apply {
            clipData = ClipData.newRawUri("Wallpaper", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        launched = true
        return true
    } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        return false
    } finally {
        if (!launched) staged?.delete()
    }
}

actual fun openFileWithSystem(filePath: String): Boolean {
    val context = _applicationContext ?: return false

    if (filePath.startsWith("content://", ignoreCase = true)) {
        val uri = Uri.parse(filePath)
        val mime = context.contentResolver.getType(uri) ?: "*/*"
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    val file = File(filePath)
    if (!file.exists()) return false

    // 按扩展名推断 MIME；推断不出则回退 */*（交由系统自行选择应用）
    val ext = file.extension.lowercase()
    val mime = if (ext.isNotEmpty()) {
        android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
    } else {
        "*/*"
    }

    return runCatching {
        val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } else {
            Uri.fromFile(file)
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

actual fun getInstalledApks(): List<InstalledAppInfo> {
    val context = _applicationContext ?: return emptyList()
    val pm = context.packageManager
    val flags = PackageManager.GET_META_DATA
    @Suppress("DEPRECATION")
    val installedApps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(flags.toLong()))
    } else {
        pm.getInstalledApplications(flags)
    }
    val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }
    @Suppress("DEPRECATION")
    val launcherApps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0))
    } else {
        pm.queryIntentActivities(launcherIntent, 0)
    }.mapNotNull { it.activityInfo?.applicationInfo }

    return (installedApps + launcherApps).distinctBy { it.packageName }.mapNotNull { appInfo ->
        if (appInfo.sourceDir.isNullOrBlank()) return@mapNotNull null
        val pkgInfo = runCatching { pm.getPackageInfo(appInfo.packageName, 0) }.getOrNull()
            ?: return@mapNotNull null
        val label = runCatching { appInfo.loadLabel(pm).toString() }.getOrNull()
            ?: appInfo.packageName
        val versionCodeValue = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkgInfo.longVersionCode else @Suppress("DEPRECATION") pkgInfo.versionCode.toLong()
        InstalledAppInfo(
            appName = label,
            packageName = appInfo.packageName,
            versionName = pkgInfo.versionName ?: "",
            versionCode = versionCodeValue,
            sourceDir = appInfo.sourceDir,
            lastUpdateTime = pkgInfo.lastUpdateTime,
            isSystemApp = (appInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0,
            fileSize = java.io.File(appInfo.sourceDir).length()
        )
    }
}

actual fun loadAppIcon(packageName: String): ImageBitmap? {
    val context = _applicationContext ?: return null
    return runCatching {
        context.packageManager.getApplicationIcon(packageName)
            ?.let { drawableToBitmap(it)?.asImageBitmap() }
    }.getOrNull()
}

actual fun hasQueryAllPackagesPermission(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return true
    val context = _applicationContext ?: return false
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.QUERY_ALL_PACKAGES
    ) == PackageManager.PERMISSION_GRANTED
}

actual fun openTerminal(path: String, terminalType: String): Boolean {
    // Android 无系统终端，统一不支持
    return false
}

actual fun isWindows(): Boolean = false

internal actual fun PointerEvent.isSecondaryClick(): Boolean = false
