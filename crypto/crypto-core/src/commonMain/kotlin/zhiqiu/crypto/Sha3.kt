@file:OptIn(kotlin.ExperimentalUnsignedTypes::class)

package zhiqiu.crypto

// Keccak-f[1600] 与 SHA-3 / SHAKE（FIPS 202）

private fun krc(hex: String): Long = hex.toULong(16).toLong()

private val KECCAK_RC = longArrayOf(
    krc("0000000000000001"), krc("0000000000008082"), krc("800000000000808a"), krc("8000000080008000"),
    krc("000000000000808b"), krc("0000000080000001"), krc("8000000080008081"), krc("8000000000008009"),
    krc("000000000000008a"), krc("0000000000000088"), krc("0000000080008009"), krc("000000008000000a"),
    krc("000000008000808b"), krc("800000000000008b"), krc("8000000000008089"), krc("8000000000008003"),
    krc("8000000000008002"), krc("8000000000000080"), krc("000000000000800a"), krc("800000008000000a"),
    krc("8000000080008081"), krc("8000000000008080"), krc("0000000080000001"), krc("8000000080008008"),
)

// Keccak-f 的 rho/pi 紧凑步骤：按 lane 索引轮换（tiny_sha3 风格）
private val KECCAK_ROTC = intArrayOf(
    1, 3, 6, 10, 15, 21, 28, 36, 45, 55, 2, 14,
    27, 41, 56, 8, 25, 43, 62, 18, 39, 61, 20, 44,
)
private val KECCAK_PILN = intArrayOf(
    10, 7, 11, 17, 18, 3, 5, 16, 8, 21, 24, 4,
    15, 23, 19, 13, 12, 2, 20, 14, 22, 9, 6, 1,
)

private fun Long.rotL(n: Int): Long = if (n == 0) this else (this shl n) or (this ushr (64 - n))

private fun keccakF(a: LongArray) {
    val bc = LongArray(5)
    for (round in 0..23) {
        // Theta
        for (i in 0..4) {
            bc[i] = a[i] xor a[i + 5] xor a[i + 10] xor a[i + 15] xor a[i + 20]
        }
        for (i in 0..4) {
            val t = bc[(i + 4) % 5] xor bc[(i + 1) % 5].rotL(1)
            for (j in 0..20 step 5) a[j + i] = a[j + i] xor t
        }
        // Rho + Pi
        var t = a[1]
        for (i in 0..23) {
            val j = KECCAK_PILN[i]
            val tmp = a[j]
            a[j] = t.rotL(KECCAK_ROTC[i])
            t = tmp
        }
        // Chi
        for (j in 0..20 step 5) {
            for (i in 0..4) bc[i] = a[j + i]
            for (i in 0..4) a[j + i] = bc[i] xor (bc[(i + 1) % 5].inv() and bc[(i + 2) % 5])
        }
        // Iota
        a[0] = a[0] xor KECCAK_RC[round]
    }
}

private fun keccakSponge(message: ByteArray, rate: Int, domain: Int, outputLen: Int): ByteArray {
    require(rate > 0 && outputLen > 0) { "无效的 Keccak 参数" }
    val state = LongArray(25)

    // Absorb：完整块逐块置换；最后一块（含剩余消息 + padding）单独置换一次
    var off = 0
    while (off + rate <= message.size) {
        for (i in 0 until rate) {
            state[i / 8] = state[i / 8] xor ((message[off + i].toLong() and 0xFF) shl (8 * (i % 8)))
        }
        keccakF(state)
        off += rate
    }
    val block = ByteArray(rate)
    val rem = message.size - off
    if (rem > 0) message.copyInto(block, 0, off, off + rem)
    block[rem] = (block[rem].toInt() or domain).toByte()
    block[rate - 1] = (block[rate - 1].toInt() or 0x80).toByte()
    for (i in 0 until rate) {
        state[i / 8] = state[i / 8] xor ((block[i].toLong() and 0xFF) shl (8 * (i % 8)))
    }
    keccakF(state)

    // Squeeze
    val out = ByteArray(outputLen)
    var written = 0
    while (written < outputLen) {
        val n = minOf(rate, outputLen - written)
        for (i in 0 until n) {
            out[written + i] = (state[i / 8] ushr (8 * (i % 8))).toByte()
        }
        written += n
        if (written < outputLen) keccakF(state)
    }
    return out
}

/** SHA3-256 摘要（32 字节，FIPS 202）。 */
fun sha3_256(message: ByteArray): ByteArray = keccakSponge(message, 136, 0x06, 32)

/** SHA3-512 摘要（64 字节，FIPS 202）。 */
fun sha3_512(message: ByteArray): ByteArray = keccakSponge(message, 72, 0x06, 64)

/** SHAKE128 可扩展输出函数（XOF），[outputLen] 为期望输出字节数。 */
fun shake128(message: ByteArray, outputLen: Int): ByteArray = keccakSponge(message, 168, 0x1f, outputLen)

/** SHAKE256 可扩展输出函数（XOF），[outputLen] 为期望输出字节数。 */
fun shake256(message: ByteArray, outputLen: Int): ByteArray = keccakSponge(message, 136, 0x1f, outputLen)

/** 对 UTF-8 文本计算 SHA3-256，并以十六进制小写串返回。 */
fun String.sha3_256Hex(): String = sha3_256(encodeToByteArray()).toHex()

/** 对 UTF-8 文本计算 SHA3-512，并以十六进制小写串返回。 */
fun String.sha3_512Hex(): String = sha3_512(encodeToByteArray()).toHex()
