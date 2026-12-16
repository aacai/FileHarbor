package zhiqiu.app.fileharbor.core.util

import java.io.InputStream

/** Recognizes the encoded format without trusting the name or decoding pixels. */
internal fun detectImageHeaderFormat(input: InputStream): String? {
    val buffer = ByteArray(4096)
    var length = 0
    while (length < buffer.size) {
        val read = input.read(buffer, length, buffer.size - length)
        if (read <= 0) break
        length += read
    }
    val header = buffer.copyOf(length)
    val signature = String(header, Charsets.ISO_8859_1)
    return when {
        signature.startsWith("\u00ff\u00d8\u00ff") -> "JPEG"
        signature.startsWith("\u0089PNG\r\n\u001a\n") -> "PNG"
        signature.startsWith("GIF87a") || signature.startsWith("GIF89a") -> "GIF"
        signature.startsWith("RIFF") && signature.startsWith("WEBP", 8) -> "WebP"
        signature.startsWith("BM") -> "BMP"
        signature.startsWith("II*\u0000") || signature.startsWith("MM\u0000*") ||
            signature.startsWith("II+\u0000") || signature.startsWith("MM\u0000+") -> "TIFF"
        signature.startsWith("\u0000\u0000\u0001\u0000") -> "ICO"
        signature.startsWith("ftyp", 4) -> detectIsoImageFormat(header, signature)
        svgRoot.containsMatchIn(header.decodeToString().removePrefix("\uFEFF")) -> "SVG"
        else -> null
    }
}

private fun detectIsoImageFormat(header: ByteArray, signature: String): String? {
    if (header.size < 16) return null
    val boxSize = (0..3).fold(0L) { size, index -> (size shl 8) or (header[index].toLong() and 255) }
    if (boxSize < 16) return null
    val limit = minOf(boxSize, header.size.toLong()).toInt()
    val brands = buildSet {
        add(signature.substring(8, 12))
        for (offset in 16..limit - 4 step 4) add(signature.substring(offset, offset + 4))
    }
    return when {
        "avif" in brands || "avis" in brands -> "AVIF"
        brands.any { it in heicBrands } -> "HEIC"
        "mif1" in brands || "msf1" in brands -> "HEIF"
        else -> null
    }
}

private val heicBrands = setOf("heic", "heix", "hevc", "hevx", "heim", "heis", "hevm", "hevs")
private val svgRoot = Regex("""^\s*(?:(?:<\?[^>]*\?>|<!--[\s\S]*?-->|<!DOCTYPE\s+svg\b[^>]*>)\s*)*<(?:[\w.-]+:)?svg(?=[\s/>])""")
