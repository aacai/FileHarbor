package zhiqiu.crypto

// ---------------------------------------------------------------- HKDF (RFC 5869)

private fun hkdfExpand(
    hmac: (ByteArray, ByteArray) -> ByteArray,
    hashLen: Int,
    prk: ByteArray,
    info: ByteArray,
    keyLen: Int,
): ByteArray {
    require(keyLen in 1..(255 * hashLen)) { "HKDF 输出长度须在 1..${255 * hashLen} 之间" }
    val out = ByteArray(keyLen)
    var t = ByteArray(0)
    var offset = 0
    var i = 1
    while (offset < keyLen) {
        t = hmac(prk, t + info + byteArrayOf(i.toByte()))
        val n = minOf(hashLen, keyLen - offset)
        t.copyInto(out, offset, 0, n)
        offset += n
        i++
    }
    return out
}

/**
 * HKDF-SHA256 提取-扩展密钥派生（RFC 5869）。
 *
 * @param ikm 输入密钥材料（应含足够熵，如 ECDH 共享secret）
 * @param salt 盐（可公开；省略时使用 32 字节零串）
 * @param info 上下文信息（区分不同用途，可为空）
 * @param keyLen 输出密钥长度（1..8160 字节）
 */
fun hkdfSha256(ikm: ByteArray, salt: ByteArray = ByteArray(32), info: ByteArray = ByteArray(0), keyLen: Int): ByteArray {
    val prk = hmacSha256(salt, ikm)
    return hkdfExpand(::hmacSha256, 32, prk, info, keyLen)
}

/** HKDF-SHA512 密钥派生（RFC 5869），[keyLen] 上限 16320 字节。 */
fun hkdfSha512(ikm: ByteArray, salt: ByteArray = ByteArray(64), info: ByteArray = ByteArray(0), keyLen: Int): ByteArray {
    val prk = hmacSha512(salt, ikm)
    return hkdfExpand(::hmacSha512, 64, prk, info, keyLen)
}

// ---------------------------------------------------------------- PBKDF2 通用实现

private fun pbkdf2(
    hmac: (ByteArray, ByteArray) -> ByteArray,
    hLen: Int,
    password: ByteArray,
    salt: ByteArray,
    iterations: Int,
    keyLen: Int,
): ByteArray {
    require(iterations > 0) { "迭代次数须为正数" }
    require(keyLen > 0) { "密钥长度须为正数" }
    val l = (keyLen + hLen - 1) / hLen
    val r = keyLen - (l - 1) * hLen
    val out = ByteArray(keyLen)
    var offset = 0
    for (i in 1..l) {
        var u = hmac(password, salt + int32ToBytes(i))
        val t = u.copyOf()
        for (j in 2..iterations) {
            u = hmac(password, u)
            for (k in t.indices) t[k] = (t[k].toInt() xor u[k].toInt()).toByte()
        }
        val copyLen = if (i == l) r else hLen
        t.copyInto(out, offset, 0, copyLen)
        offset += copyLen
    }
    return out
}

/** PBKDF2-HMAC-SHA1（RFC 6070），兼容旧系统；新系统优先 [pbkdf2HmacSha256] / [argon2id]。 */
fun pbkdf2HmacSha1(password: ByteArray, salt: ByteArray, iterations: Int, keyLen: Int): ByteArray =
    pbkdf2(::hmacSha1, 20, password, salt, iterations, keyLen)

/** PBKDF2-HMAC-SHA512（RFC 8018），输出长度上限 64 * 2^32 - 1 字节。 */
fun pbkdf2HmacSha512(password: ByteArray, salt: ByteArray, iterations: Int, keyLen: Int): ByteArray =
    pbkdf2(::hmacSha512, 64, password, salt, iterations, keyLen)
