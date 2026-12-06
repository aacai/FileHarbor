package zhiqiu.crypto

// Base64 编解码（RFC 4648，标准字母表 + '=' 填充）

private const val BASE64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

/** 字节数组编码为标准 Base64 字符串（带 '=' 填充）。 */
fun ByteArray.toBase64(): String = buildString(((size + 2) / 3) * 4) {
    val src = this@toBase64
    var i = 0
    while (i + 3 <= src.size) {
        val n = ((src[i].toInt() and 0xFF) shl 16) or
            ((src[i + 1].toInt() and 0xFF) shl 8) or
            (src[i + 2].toInt() and 0xFF)
        append(BASE64_ALPHABET[(n ushr 18) and 0x3F])
        append(BASE64_ALPHABET[(n ushr 12) and 0x3F])
        append(BASE64_ALPHABET[(n ushr 6) and 0x3F])
        append(BASE64_ALPHABET[n and 0x3F])
        i += 3
    }
    when (src.size - i) {
        1 -> {
            val n = (src[i].toInt() and 0xFF) shl 16
            append(BASE64_ALPHABET[(n ushr 18) and 0x3F])
            append(BASE64_ALPHABET[(n ushr 12) and 0x3F])
            append("==")
        }
        2 -> {
            val n = ((src[i].toInt() and 0xFF) shl 16) or ((src[i + 1].toInt() and 0xFF) shl 8)
            append(BASE64_ALPHABET[(n ushr 18) and 0x3F])
            append(BASE64_ALPHABET[(n ushr 12) and 0x3F])
            append(BASE64_ALPHABET[(n ushr 6) and 0x3F])
            append('=')
        }
    }
}

/** 标准 Base64 字符串解码为字节数组；忽略换行与空白，校验填充合法性。 */
fun String.fromBase64(): ByteArray {
    val s = filter { it != '\n' && it != '\r' && it != ' ' && it != '\t' }
    require(s.length % 4 == 0) { "非法的 Base64 长度" }
    val out = ByteArray(s.length / 4 * 3)
    var written = 0
    var i = 0
    while (i < s.length) {
        val a = base64Val(s[i])
        val b = base64Val(s[i + 1])
        val c = if (s[i + 2] == '=') -1 else base64Val(s[i + 2])
        val d = if (s[i + 3] == '=') -1 else base64Val(s[i + 3])
        require(!(c < 0 && d >= 0)) { "非法的 Base64 填充" }
        val n = (a shl 18) or (b shl 12) or ((if (c >= 0) c else 0) shl 6) or (if (d >= 0) d else 0)
        out[written++] = (n ushr 16).toByte()
        if (c >= 0) out[written++] = (n ushr 8).toByte()
        if (d >= 0) out[written++] = n.toByte()
        i += 4
        if (c < 0) require(i == s.length) { "Base64 填充后仍有数据" }
    }
    return out.copyOf(written)
}

private fun base64Val(c: Char): Int {
    val v = BASE64_ALPHABET.indexOf(c)
    require(v >= 0) { "非法的 Base64 字符: $c" }
    return v
}
