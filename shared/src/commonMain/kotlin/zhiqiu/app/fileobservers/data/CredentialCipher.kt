package zhiqiu.app.fileobservers.data

import zhiqiu.crypto.chacha20Poly1305Open
import zhiqiu.crypto.chacha20Poly1305Seal
import zhiqiu.crypto.fromHex
import zhiqiu.crypto.toHex

/**
 * 凭据加解密：统一使用 crypto-core 的 ChaCha20-Poly1305（RFC 8439，AEAD）。
 * 只在持久化边界使用，业务层看到的始终是明文。
 *
 * 密文格式：`ENCE1:<nonceHex>.<ciphertextAndTagHex>`；
 * `ENCE1:` 前缀用于识别旧明文数据并平滑迁移（见 FtpMountPersistence）。
 */
internal expect fun credentialKey(): ByteArray

internal expect fun credentialNonce(): ByteArray

private const val PREFIX = "ENCE1:"
private const val KEY_SIZE = 32
private const val NONCE_SIZE = 12

internal fun encryptCredential(plain: String): String {
    val key = credentialKey()
    val nonce = credentialNonce()
    require(key.size == KEY_SIZE) { "ChaCha20-Poly1305 需要 32 字节密钥" }
    require(nonce.size == NONCE_SIZE) { "ChaCha20-Poly1305 需要 12 字节 nonce" }
    val sealed = chacha20Poly1305Seal(key, nonce, plain.encodeToByteArray())
    return "$PREFIX${nonce.toHex()}.${sealed.toHex()}"
}

internal fun decryptCredential(stored: String): String {
    val parts = stored.split(".", limit = 2)
    require(parts.size == 2) { "密文格式错误" }
    val key = credentialKey()
    val nonce = parts[0].fromHex()
    val sealed = parts[1].fromHex()
    return chacha20Poly1305Open(key, nonce, sealed).decodeToString()
}

/** 已是新格式密文则原样返回，否则加密。空串不加密。 */
internal fun encodeCredential(plain: String): String {
    if (plain.isEmpty() || plain.startsWith(PREFIX)) return plain
    return encryptCredential(plain)
}

/** 新格式密文解密，旧明文原样返回（兼容历史数据）。 */
internal fun decodeCredential(stored: String): String {
    if (stored.isEmpty() || !stored.startsWith(PREFIX)) return stored
    return runCatching { decryptCredential(stored.removePrefix(PREFIX)) }
        // 解密失败（密钥丢失/数据被篡改）返回空，避免把密文当密码发给服务器
        .getOrDefault("")
}

/** 供测试断言是否密文化 */
internal fun isEncryptedCredential(stored: String): Boolean = stored.startsWith(PREFIX)
