package zhiqiu.app.fileharbor

import zhiqiu.app.fileharbor.core.util.detectImageHeaderFormat
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEvent
import zhiqiu.app.fileharbor.core.util.FtpPathUtils
import zhiqiu.app.fileharbor.core.util.FileTypeUtils
import zhiqiu.app.fileharbor.core.util.InstallerKind
import zhiqiu.app.fileharbor.platform.resolveTerminalCommand
import zhiqiu.app.fileharbor.platform.applyDesktopWallpaper
import zhiqiu.app.fileharbor.platform.wallpaperDesktop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Image as SkiaImage
import org.jetbrains.skia.Codec
import org.jetbrains.skia.Data
import org.jcodec.api.FrameGrab
import org.jcodec.common.io.NIOUtils
import org.jcodec.common.model.ColorSpace
import org.jcodec.common.model.Picture
import org.jcodec.scale.RgbToBgr
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import javax.imageio.ImageIO

class JVMPlatform : Platform {
    override val name: String = "Java ${System.getProperty("java.version")}"
}

actual fun getPlatform(): Platform = JVMPlatform()

actual fun getDefaultStoragePath(): String = System.getProperty("user.home") ?: "/"

actual fun getDefaultWorkDirPath(): String = System.getProperty("user.home")?.let { "$it/Downloads" } ?: "/"

actual fun getDefaultReceiveDir(): String =
    File(getDefaultWorkDirPath(), "FileHarborReceived").absolutePath

actual fun hasStoragePermission(): Boolean = true

actual fun installApk(filePath: String): Boolean = false

actual fun checkApkSignatureMatch(apkPath: String): SignatureMismatchInfo? = null

actual fun getTempDir(): String = System.getProperty("java.io.tmpdir") ?: "/tmp"

actual fun getHomeDir(): String = System.getProperty("user.home") ?: "/"

actual fun getSigningKeyDir(): String = java.io.File(getHomeDir(), ".fileharbor/signing-keys").absolutePath

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

actual fun uninstallApp(packageName: String): Boolean = false

actual fun extractVideoThumbnail(videoPath: String, timeUs: Long): ImageBitmap? {
    val file = File(videoPath)
    if (!file.exists()) return null

    return runCatching {
        val timeSec = timeUs / 1_000_000.0
        val channel = NIOUtils.readableChannel(file)
        try {
            val grab = FrameGrab.createFrameGrab(channel)
            grab.seekToSecondPrecise(timeSec)
            val picture = grab.nativeFrame ?: return@runCatching null
            val rgb = convertToRGB(picture)
            val bufferedImage = pictureToBufferedImage(rgb)
            scaleImage(bufferedImage, 320)
        } finally {
            NIOUtils.closeQuietly(channel)
        }
    }.getOrNull()
}

actual fun extractImageThumbnail(imagePath: String, maxSize: Int): ImageBitmap? {
    val file = File(imagePath)
    if (!file.exists()) return null

    return runCatching {
        val image = ImageIO.read(file) ?: return null
        scaleImage(image, maxSize)
    }.getOrNull()
}

private fun convertToRGB(picture: Picture): Picture {
    if (picture.color == ColorSpace.RGB) return picture
    val rgb = Picture.create(picture.width, picture.height, ColorSpace.RGB)
    val transform = RgbToBgr()
    transform.transform(picture, rgb)
    return rgb
}

private fun pictureToBufferedImage(picture: Picture): BufferedImage {
    val w = picture.width
    val h = picture.height
    val data = picture.getPlaneData(0)
    val img = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
    for (y in 0 until h) {
        for (x in 0 until w) {
            val idx = y * w * 3 + x * 3
            val r: Int = data[idx].toInt() and 0xFF
            val g: Int = data[idx + 1].toInt() and 0xFF
            val b: Int = data[idx + 2].toInt() and 0xFF
            img.setRGB(x, y, (r shl 16) or (g shl 8) or b)
        }
    }
    return img
}

private fun scaleImage(image: BufferedImage, maxWidth: Int): ImageBitmap {
    val ratio = if (image.width > maxWidth) maxWidth.toDouble() / image.width else 1.0
    val w = (image.width * ratio).toInt().coerceAtLeast(1)
    val h = (image.height * ratio).toInt().coerceAtLeast(1)

    val scaled = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
    val g = scaled.createGraphics()
    g.drawImage(image, 0, 0, w, h, null)
    g.dispose()

    val baos = ByteArrayOutputStream()
    ImageIO.write(scaled, "jpg", baos)
    val skiaImage = SkiaImage.makeFromEncoded(baos.toByteArray())
    return skiaImage.toComposeImageBitmap()
}

actual fun openFileWithSystem(filePath: String): Boolean {
    val file = File(filePath)
    if (!file.exists()) return false

    // Windows 安装包交给 ShellExecute 异步提交即可：UAC 弹窗被用户取消时 Desktop.open()
    // 会抛异常，但那不是“打不开”，不能据此报失败。
    if (isWindows() && FileTypeUtils.getInstallerKind(file.name) == InstallerKind.WINDOWS) {
        return runCatching {
            Runtime.getRuntime().exec(arrayOf("cmd", "/c", "start", "", filePath)).isAlive
        }.getOrDefault(false)
    }

    return runCatching {
        val desktop = java.awt.Desktop.getDesktop()
        if (desktop.isSupported(java.awt.Desktop.Action.OPEN)) {
            desktop.open(file)
            true
        } else {
            val os = System.getProperty("os.name").lowercase()
            val process = when {
                os.contains("mac") -> Runtime.getRuntime().exec(arrayOf("open", filePath))
                os.contains("win") -> Runtime.getRuntime().exec(arrayOf("cmd", "/c", "start", "", filePath))
                else -> Runtime.getRuntime().exec(arrayOf("xdg-open", filePath))
            }
            process.waitFor() == 0
        }
    }.getOrDefault(false)
}

actual fun getInstalledApks(): List<InstalledAppInfo> = emptyList()

actual fun loadAppIcon(packageName: String): ImageBitmap? = null

actual fun hasQueryAllPackagesPermission(): Boolean = true

actual fun openTerminal(path: String, terminalType: String): Boolean {
    if (FtpPathUtils.isFtpPath(path)) return false
    val cmd = resolveTerminalCommand(
        osName = System.getProperty("os.name"),
        terminalType = terminalType,
        path = path,
    ) ?: return false
    return runCatching {
        ProcessBuilder(cmd).start().isAlive
    }.getOrDefault(false)
}

actual fun isWindows(): Boolean =
    System.getProperty("os.name").lowercase().contains("win")

@OptIn(ExperimentalComposeUiApi::class)
internal actual fun PointerEvent.isSecondaryClick(): Boolean =
    button == PointerButton.Secondary

internal actual fun readImageFormat(imagePath: String): String? = runCatching {
    File(imagePath).inputStream().use(::detectImageHeaderFormat)
}.getOrNull()

internal actual fun readImageDimensions(imagePath: String): Pair<Int, Int>? = runCatching {
    val file = File(imagePath)
    ImageIO.createImageInputStream(file)?.use { input ->
        val readers = ImageIO.getImageReaders(input)
        if (readers.hasNext()) {
            val reader = readers.next()
            try {
                reader.setInput(input, true, true)
                return reader.getWidth(0) to reader.getHeight(0)
            } finally {
                reader.dispose()
            }
        }
    }
    Data.makeFromBytes(file.readBytes()).use { data ->
        Codec.makeFromData(data).use { codec -> codec.width to codec.height }
    }
}.getOrNull()

internal actual fun supportsImageWallpaper(): Boolean = wallpaperDesktop() != null

internal actual suspend fun setImageWallpaper(imagePath: String): Boolean {
    val desktop = wallpaperDesktop() ?: return false
    return runInterruptible(Dispatchers.IO) {
        try {
            applyDesktopWallpaper(File(imagePath), desktop)
        } catch (_: java.io.IOException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        } catch (_: IllegalStateException) {
            false
        }
    }
}
