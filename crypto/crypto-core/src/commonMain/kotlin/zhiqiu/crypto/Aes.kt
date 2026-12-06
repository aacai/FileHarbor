package zhiqiu.crypto

// 通用 AES 模式：支持 128 / 192 / 256 位密钥（复用包内 AES 内核）

private fun checkAesKey(key: ByteArray) {
    require(key.size == 16 || key.size == 24 || key.size == 32) { "AES 密钥须为 16/24/32 字节" }
}

private fun aesXor(a: ByteArray, b: ByteArray): ByteArray =
    ByteArray(a.size) { (a[it].toInt() xor b[it].toInt()).toByte() }

// ---------------------------------------------------------------- CTR

/** AES-CTR 加解密（密钥 16/24/32 字节，IV 16 字节）。计数器按 128 位大端整数递增。 */
fun aesCtr(key: ByteArray, iv: ByteArray, data: ByteArray): ByteArray {
    checkAesKey(key)
    require(iv.size == 16) { "CTR 模式需要 16 字节 IV" }
    val rk = keyExpansion(key)
    val out = ByteArray(data.size)
    val counter = iv.copyOf()
    var pos = 0
    while (pos < data.size) {
        val ks = aesEncryptBlock(counter, rk)
        val n = minOf(16, data.size - pos)
        for (j in 0 until n) out[pos + j] = (data[pos + j].toInt() xor ks[j].toInt()).toByte()
        incrementCounter(counter)
        pos += n
    }
    return out
}

/** AES-CTR 加解密（数据为 UTF-8 文本）。 */
fun aesCtr(key: ByteArray, iv: ByteArray, data: String): ByteArray =
    aesCtr(key, iv, data.encodeToByteArray())

// ---------------------------------------------------------------- CBC

/** AES-CBC 加密（无填充，[data] 长度须为 16 字节整数倍）。 */
fun aesCbcEncryptRaw(key: ByteArray, iv: ByteArray, data: ByteArray): ByteArray {
    checkAesKey(key)
    require(iv.size == 16) { "CBC 需要 16 字节 IV" }
    require(data.size % 16 == 0) { "CBC 明文需为 16 字节整数倍" }
    val rk = keyExpansion(key)
    val out = ByteArray(data.size)
    var prev = iv.copyOf()
    var pos = 0
    while (pos < data.size) {
        val enc = aesEncryptBlock(aesXor(data.copyOfRange(pos, pos + 16), prev), rk)
        enc.copyInto(out, pos)
        prev = enc
        pos += 16
    }
    return out
}

/** AES-CBC 解密（无填充，[data] 长度须为 16 字节整数倍）。 */
fun aesCbcDecryptRaw(key: ByteArray, iv: ByteArray, data: ByteArray): ByteArray {
    checkAesKey(key)
    require(iv.size == 16) { "CBC 需要 16 字节 IV" }
    require(data.size % 16 == 0) { "CBC 密文需为 16 字节整数倍" }
    val rk = keyExpansion(key)
    val out = ByteArray(data.size)
    var prev = iv.copyOf()
    var pos = 0
    while (pos < data.size) {
        val block = data.copyOfRange(pos, pos + 16)
        aesXor(aesDecryptBlock(block, rk), prev).copyInto(out, pos)
        prev = block
        pos += 16
    }
    return out
}

/** AES-CBC 加密并做 PKCS#7 填充。 */
fun aesCbcEncrypt(key: ByteArray, iv: ByteArray, plaintext: ByteArray): ByteArray =
    aesCbcEncryptRaw(key, iv, pkcs7Pad(plaintext))

/** AES-CBC 解密并去除 PKCS#7 填充。 */
fun aesCbcDecrypt(key: ByteArray, iv: ByteArray, ciphertext: ByteArray): ByteArray =
    pkcs7Unpad(aesCbcDecryptRaw(key, iv, ciphertext))

// ---------------------------------------------------------------- GCM

/** AES-GCM 认证加密（密钥 16/24/32 字节，返回 `(密文, 16 字节 tag)`）。 */
fun aesGcmEncrypt(
    key: ByteArray, iv: ByteArray, plaintext: ByteArray, aad: ByteArray = ByteArray(0),
): Pair<ByteArray, ByteArray> {
    checkAesKey(key)
    val rk = keyExpansion(key)
    val h = aesEncryptBlock(ByteArray(16), rk)
    val j0 = computeJ0(iv, h)
    val ks = gcmKeystream(rk, j0, plaintext.size)
    val ct = ByteArray(plaintext.size) { (plaintext[it].toInt() xor ks[it].toInt()).toByte() }
    val s = ghash(h, buildAuthData(aad, ct))
    val eJ0 = aesEncryptBlock(j0, rk)
    val tag = ByteArray(16) { (s[it].toInt() xor eJ0[it].toInt()).toByte() }
    return ct to tag
}

/** AES-GCM 解密校验：标签不符返回 null。 */
fun aesGcmDecryptOrNull(
    key: ByteArray, iv: ByteArray, ciphertext: ByteArray, tag: ByteArray, aad: ByteArray = ByteArray(0),
): ByteArray? {
    checkAesKey(key)
    val rk = keyExpansion(key)
    val h = aesEncryptBlock(ByteArray(16), rk)
    val j0 = computeJ0(iv, h)
    val s = ghash(h, buildAuthData(aad, ciphertext))
    val eJ0 = aesEncryptBlock(j0, rk)
    val expected = ByteArray(16) { (s[it].toInt() xor eJ0[it].toInt()).toByte() }
    if (!constantTimeEquals(expected, tag)) return null
    val ks = gcmKeystream(rk, j0, ciphertext.size)
    return ByteArray(ciphertext.size) { (ciphertext[it].toInt() xor ks[it].toInt()).toByte() }
}

/** AES-GCM 解密；标签校验失败抛 [IllegalArgumentException]。 */
fun aesGcmDecrypt(
    key: ByteArray, iv: ByteArray, ciphertext: ByteArray, tag: ByteArray, aad: ByteArray = ByteArray(0),
): ByteArray =
    aesGcmDecryptOrNull(key, iv, ciphertext, tag, aad)
        ?: throw IllegalArgumentException("AES-GCM 认证标签校验失败")

/** AES-GCM 加密（明文与 AAD 为 UTF-8 文本）。 */
fun aesGcmEncrypt(
    key: ByteArray, iv: ByteArray, plaintext: String, aad: String = "",
): Pair<ByteArray, ByteArray> = aesGcmEncrypt(key, iv, plaintext.encodeToByteArray(), aad.encodeToByteArray())
