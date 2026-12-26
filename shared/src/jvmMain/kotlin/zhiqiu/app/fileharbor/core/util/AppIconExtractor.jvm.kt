package zhiqiu.app.fileharbor.core.util

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Image as SkiaImage
import java.io.File

internal actual fun extractAppBundleIcon(appPath: String): ImageBitmap? {
    val appDir = File(appPath)
    if (!appDir.isDirectory) return null

    // Info.plist 里 CFBundleIconFile 可能带或不带 .icns 后缀
    val iconName = runCatching {
        val plist = File(appDir, "Contents/Info.plist")
        if (!plist.isFile) return@runCatching null
        val text = plist.readText(Charsets.UTF_8)
        val regex = Regex("<key>CFBundleIconFile</key>\\s*<string>([^<]+)</string>")
        regex.find(text)?.groupValues?.get(1)?.trim()
    }.getOrNull()

    val resources = File(appDir, "Contents/Resources")
    if (!resources.isDirectory) return null

    // 候选：Info.plist 指定项优先，其次常见名字，最后是 Resources 下任意 icns
    val candidates = linkedSetOf<String>()
    iconName?.let { name ->
        candidates += name
        if (!name.endsWith(".icns", ignoreCase = true)) candidates += "$name.icns"
    }
    candidates += listOf("AppIcon.icns", "icon.icns", "Icon.icns")

    fun tryDecode(name: String): ImageBitmap? {
        val file = File(resources, name)
        if (!file.isFile) return null
        return decodeIcns(file.readBytes())
    }

    for (name in candidates) {
        tryDecode(name)?.let { return it }
    }
    resources.listFiles { f -> f.isFile && f.extension.equals("icns", ignoreCase = true) }
        ?.sortedByDescending { it.length() }
        ?.forEach { file ->
            decodeIcns(file.readBytes())?.let { return it }
        }
    return null
}

/**
 * 从 ICNS 数据中挑最大的可用 PNG chunk 解码。
 * ICNS 格式：'icns' + 4字节总长，随后若干 (4字节类型 + 4字节长度 + 数据)。
 * ic07~ic14 / icp4 等现代类型的数据是完整 PNG，可直接交给 Skia。
 */
private fun decodeIcns(bytes: ByteArray): ImageBitmap? {
    if (bytes.size < 16) return null
    if (bytes[0] != 'i'.code.toByte() || bytes[1] != 'c'.code.toByte() ||
        bytes[2] != 'n'.code.toByte() || bytes[3] != 's'.code.toByte()
    ) {
        // 也兼容直接是 PNG 的文件
        return decodePng(bytes)
    }
    var offset = 8
    var best: ByteArray? = null
    var bestLen = 0
    while (offset + 8 <= bytes.size) {
        val len = readU32(bytes, offset + 4).toLong()
        if (len < 8 || offset + len > bytes.size) break
        val dataStart = offset + 8
        val dataLen = (len - 8).toInt()
        val type = String(bytes, offset, 4, Charsets.US_ASCII)
        // 现代 icns chunk 存的是 PNG；老式 (icp4/icp5/...) 是裸位图，跳过
        if (isPngChunkType(type) && dataLen > 8 && isPngHeader(bytes, dataStart)) {
            if (dataLen > bestLen) {
                bestLen = dataLen
                best = bytes.copyOfRange(dataStart, dataStart + dataLen)
            }
        }
        offset += len.toInt()
    }
    return best?.let { decodePng(it) }
}

private fun isPngChunkType(type: String): Boolean {
    if (type.length != 4 || !type.startsWith("ic")) return false
    val n = type.substring(2).toIntOrNull() ?: return false
    return n in 7..14
}

private fun isPngHeader(bytes: ByteArray, offset: Int): Boolean {
    if (offset + 8 > bytes.size) return false
    return bytes[offset] == 0x89.toByte() && bytes[offset + 1] == 0x50.toByte() &&
        bytes[offset + 2] == 0x4E.toByte() && bytes[offset + 3] == 0x47.toByte()
}

private fun readU32(bytes: ByteArray, offset: Int): Int =
    (bytes[offset].toInt() and 0xFF) shl 24 or
        ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
        ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
        (bytes[offset + 3].toInt() and 0xFF)

private fun decodePng(bytes: ByteArray): ImageBitmap? =
    runCatching {
        SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
    }.getOrNull()

internal actual fun extractInstalledAppIcon(packageName: String): ImageBitmap? = null
