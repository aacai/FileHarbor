package zhiqiu.crypto

// 一次性密码：HOTP (RFC 4226) 与 TOTP (RFC 6238)

/** TOTP 使用的 HMAC 算法。 */
enum class OtpHash { SHA1, SHA256, SHA512 }

private fun pow10(n: Int): Int {
    var p = 1
    repeat(n) { p *= 10 }
    return p
}

private fun counterBytes(counter: Long): ByteArray =
    ByteArray(8) { ((counter ushr (8 * (7 - it))) and 0xFF).toByte() }

private fun dynamicTruncate(mac: ByteArray, digits: Int): Int {
    val offset = mac[mac.size - 1].toInt() and 0x0F
    val code = ((mac[offset].toInt() and 0x7F) shl 24) or
        ((mac[offset + 1].toInt() and 0xFF) shl 16) or
        ((mac[offset + 2].toInt() and 0xFF) shl 8) or
        (mac[offset + 3].toInt() and 0xFF)
    return code % pow10(digits)
}

/**
 * HOTP：基于 HMAC-SHA1 的计数器一次性密码（RFC 4226）。
 * @param key 共享密钥（RFC 4226 测试向量用 20 字节 ASCII 串）
 * @param counter 计数器（客户端与服务端需保持同步）
 * @param digits 输出位数（6..9）
 */
fun hotp(key: ByteArray, counter: Long, digits: Int = 6): Int {
    require(digits in 6..9) { "HOTP 位数须为 6..9" }
    return dynamicTruncate(hmacSha1(key, counterBytes(counter)), digits)
}

/**
 * TOTP：基于时间的一次性密码（RFC 6238）。
 *
 * @param timestampMillis 当前 Unix 时间戳（毫秒）。KMP `commonMain` 不提供系统时间，
 *        请由调用方传入平台时间（JVM：`System.currentTimeMillis()`）。
 * @param periodSeconds 时间步长（默认 30 秒）
 * @param digits 输出位数（6..9）
 * @param hash HMAC 算法（默认 SHA1，兼容 Google Authenticator）
 */
fun totp(
    key: ByteArray,
    timestampMillis: Long,
    periodSeconds: Int = 30,
    digits: Int = 6,
    hash: OtpHash = OtpHash.SHA1,
): Int {
    require(periodSeconds > 0) { "时间步长须为正数" }
    require(digits in 6..9) { "TOTP 位数须为 6..9" }
    val counter = timestampMillis / 1000 / periodSeconds
    val msg = counterBytes(counter)
    val mac = when (hash) {
        OtpHash.SHA1 -> hmacSha1(key, msg)
        OtpHash.SHA256 -> hmacSha256(key, msg)
        OtpHash.SHA512 -> hmacSha512(key, msg)
    }
    return dynamicTruncate(mac, digits)
}

/** 将 OTP 数值格式化为固定位数字符串（不足补前导零）。 */
fun Int.otpString(digits: Int = 6): String = toString().padStart(digits, '0')
