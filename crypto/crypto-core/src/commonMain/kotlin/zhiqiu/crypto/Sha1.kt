package zhiqiu.crypto

/**
 * SHA-1 摘要（20 字节，FIPS 180-4）。
 *
 * 注意：SHA-1 的抗碰撞性已被攻破，**不可**用于数字签名或新的安全协议设计；
 * 仅用于兼容既有系统（TOTP / HOTP、OAuth 1.0、Git 对象 ID、旧证书指纹等）。
 */
fun sha1(message: ByteArray): ByteArray {
    fun Int.rotL(n: Int) = (this shl n) or (this ushr (32 - n))
    var h0 = 0x67452301
    var h1 = 0xefcdab89.toInt()
    var h2 = 0x98badcfe.toInt()
    var h3 = 0x10325476
    var h4 = 0xc3d2e1f0.toInt()

    val bitLen = message.size.toLong() shl 3
    val padTotal = ((message.size + 9 + 63) / 64) * 64
    val bytes = ByteArray(padTotal)
    message.copyInto(bytes)
    bytes[message.size] = 0x80.toByte()
    for (i in 0..7) bytes[padTotal - 8 + i] = ((bitLen ushr (56 - 8 * i)) and 0xFF).toByte()

    val w = IntArray(80)
    for (chunkStart in bytes.indices step 64) {
        for (i in 0..15) {
            val j = chunkStart + i * 4
            w[i] = ((bytes[j].toInt() and 0xFF) shl 24) or
                ((bytes[j + 1].toInt() and 0xFF) shl 16) or
                ((bytes[j + 2].toInt() and 0xFF) shl 8) or
                (bytes[j + 3].toInt() and 0xFF)
        }
        for (i in 16..79) w[i] = (w[i - 3] xor w[i - 8] xor w[i - 14] xor w[i - 16]).rotL(1)

        var a = h0; var b = h1; var c = h2; var d = h3; var e = h4
        for (i in 0..79) {
            val f: Int
            val k: Int
            when {
                i < 20 -> { f = (b and c) or (b.inv() and d); k = 0x5a827999 }
                i < 40 -> { f = b xor c xor d; k = 0x6ed9eba1 }
                i < 60 -> { f = (b and c) or (b and d) or (c and d); k = 0x8f1bbcdc.toInt() }
                else -> { f = b xor c xor d; k = 0xca62c1d6.toInt() }
            }
            val temp = a.rotL(5) + f + e + k + w[i]
            e = d; d = c; c = b.rotL(30); b = a; a = temp
        }
        h0 += a; h1 += b; h2 += c; h3 += d; h4 += e
    }
    return intsToBytes(intArrayOf(h0, h1, h2, h3, h4))
}

/** 对 UTF-8 文本计算 SHA-1 摘要，并以十六进制小写串返回。 */
fun String.sha1Hex(): String = sha1(encodeToByteArray()).toHex()

/**
 * HMAC-SHA1 消息认证码（RFC 2104），返回 20 字节 MAC。
 * 常用于旧协议；新协议优先使用 [hmacSha256] / [hmacSha512]。
 */
fun hmacSha1(key: ByteArray, data: ByteArray): ByteArray {
    val blockSize = 64
    val k = if (key.size > blockSize) sha1(key) else key.copyOf(blockSize)
    val oKeyPad = ByteArray(blockSize) { (k[it].toInt() xor 0x5c).toByte() }
    val iKeyPad = ByteArray(blockSize) { (k[it].toInt() xor 0x36).toByte() }
    return sha1(oKeyPad + sha1(iKeyPad + data))
}
