package zhiqiu.crypto

// XChaCha20 / XChaCha20-Poly1305（draft-irtf-cfrg-xchacha）：24 字节 nonce 的扩展变体

/**
 * HChaCha20：从 32 字节密钥与 16 字节 nonce 派生 32 字节子密钥。
 * 用于 XChaCha20 中把 24 字节 nonce 的前 16 字节混入子密钥。
 */
fun hChaCha20(key: ByteArray, nonce: ByteArray): ByteArray {
    require(key.size == 32) { "HChaCha20 需要 32 字节密钥" }
    require(nonce.size == 16) { "HChaCha20 需要 16 字节 nonce" }
    val state = IntArray(16)
    state[0] = CHACHA_CONST0; state[1] = CHACHA_CONST1; state[2] = CHACHA_CONST2; state[3] = CHACHA_CONST3
    for (i in 0..7) state[4 + i] = le32(key, i * 4)
    for (i in 0..3) state[12 + i] = le32(nonce, i * 4)
    val w = state.copyOf()
    repeat(10) {
        chachaQuarterRound(w, 0, 4, 8, 12); chachaQuarterRound(w, 1, 5, 9, 13)
        chachaQuarterRound(w, 2, 6, 10, 14); chachaQuarterRound(w, 3, 7, 11, 15)
        chachaQuarterRound(w, 0, 5, 10, 15); chachaQuarterRound(w, 1, 6, 11, 12)
        chachaQuarterRound(w, 2, 7, 8, 13); chachaQuarterRound(w, 3, 4, 9, 14)
    }
    val out = ByteArray(32)
    for (i in 0..3) le32ToBytes(w[i], out, i * 4)
    for (i in 0..3) le32ToBytes(w[12 + i], out, 16 + i * 4)
    return out
}

private fun xchachaSubkeyAndNonce(key: ByteArray, nonce: ByteArray): Pair<ByteArray, ByteArray> {
    require(key.size == 32) { "XChaCha20 需要 32 字节密钥" }
    require(nonce.size == 24) { "XChaCha20 需要 24 字节 nonce" }
    val subKey = hChaCha20(key, nonce.copyOfRange(0, 16))
    val ccNonce = ByteArray(12)
    nonce.copyInto(ccNonce, destinationOffset = 4, startIndex = 16, endIndex = 24)
    return subKey to ccNonce
}

/** XChaCha20 流密码，24 字节 nonce（比 ChaCha20 的 12 字节更适合随机生成）。 */
fun xchacha20(key: ByteArray, counter: Int, nonce: ByteArray, plaintext: ByteArray): ByteArray {
    val (subKey, ccNonce) = xchachaSubkeyAndNonce(key, nonce)
    return chacha20(subKey, counter, ccNonce, plaintext)
}

/**
 * XChaCha20-Poly1305 AEAD 加密。
 * @param key 32 字节密钥
 * @param nonce 24 字节随机数（随机生成即可，碰撞概率极低；仍建议同一密钥下不复用）
 * @param aad 附加认证数据
 * @return `密文 || 16 字节 tag`
 */
fun xchacha20Poly1305Seal(
    key: ByteArray, nonce: ByteArray, plaintext: ByteArray, aad: ByteArray = ByteArray(0),
): ByteArray {
    val (subKey, ccNonce) = xchachaSubkeyAndNonce(key, nonce)
    return chacha20Poly1305Seal(subKey, ccNonce, plaintext, aad)
}

/** XChaCha20-Poly1305 AEAD 解密；标签校验失败抛 [IllegalArgumentException]。 */
fun xchacha20Poly1305Open(
    key: ByteArray, nonce: ByteArray, ciphertextAndTag: ByteArray, aad: ByteArray = ByteArray(0),
): ByteArray {
    val (subKey, ccNonce) = xchachaSubkeyAndNonce(key, nonce)
    return chacha20Poly1305Open(subKey, ccNonce, ciphertextAndTag, aad)
}

/** XChaCha20-Poly1305 AEAD 加密（明文与 AAD 为 UTF-8 文本）。 */
fun xchacha20Poly1305Seal(key: ByteArray, nonce: ByteArray, plaintext: String, aad: String = ""): ByteArray =
    xchacha20Poly1305Seal(key, nonce, plaintext.encodeToByteArray(), aad.encodeToByteArray())
