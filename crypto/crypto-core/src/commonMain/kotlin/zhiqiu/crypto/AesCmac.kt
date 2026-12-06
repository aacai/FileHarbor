package zhiqiu.crypto

// AES-CMAC（NIST SP 800-38B / RFC 4493）：基于 AES 的消息认证码

private fun cmacDouble(block: ByteArray): ByteArray {
    val out = block.copyOf()
    val carry = (out[0].toInt() ushr 7) and 1
    for (i in 0..14) {
        val nextMsb = (out[i + 1].toInt() ushr 7) and 1
        out[i] = (((out[i].toInt() shl 1) or nextMsb) and 0xFF).toByte()
    }
    out[15] = ((out[15].toInt() shl 1) and 0xFF).toByte()
    if (carry == 1) out[15] = (out[15].toInt() xor 0x87).toByte()
    return out
}

private fun cmacXor(a: ByteArray, b: ByteArray): ByteArray =
    ByteArray(16) { (a[it].toInt() xor b[it].toInt()).toByte() }

/**
 * AES-CMAC 消息认证码（NIST SP 800-38B）。
 * @param key AES 密钥（16 / 24 / 32 字节）
 * @param message 待认证消息（任意长度，含空消息）
 * @return 16 字节 MAC
 */
fun aesCmac(key: ByteArray, message: ByteArray): ByteArray {
    require(key.size == 16 || key.size == 24 || key.size == 32) { "AES 密钥须为 16/24/32 字节" }
    val rk = keyExpansion(key)
    val l = aesEncryptBlock(ByteArray(16), rk)
    val k1 = cmacDouble(l)
    val k2 = cmacDouble(k1)

    val n = maxOf(1, (message.size + 15) / 16)
    val completeLast = message.isNotEmpty() && message.size % 16 == 0
    var x = ByteArray(16)
    for (i in 0 until n - 1) {
        val block = message.copyOfRange(i * 16, i * 16 + 16)
        x = aesEncryptBlock(cmacXor(x, block), rk)
    }
    val lastStart = (n - 1) * 16
    val last = if (completeLast) {
        cmacXor(message.copyOfRange(lastStart, message.size), k1)
    } else {
        val padded = ByteArray(16)
        if (lastStart < message.size) message.copyInto(padded, 0, lastStart, message.size)
        padded[message.size - lastStart] = 0x80.toByte()
        cmacXor(padded, k2)
    }
    return aesEncryptBlock(cmacXor(x, last), rk)
}

/** AES-CMAC（消息为 UTF-8 文本）。 */
fun aesCmac(key: ByteArray, message: String): ByteArray = aesCmac(key, message.encodeToByteArray())
