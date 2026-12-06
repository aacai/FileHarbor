package zhiqiu.app.fileobservers.data

/**
 * 凭据加解密（AES-GCM）：只在持久化边界使用，业务层看到的始终是明文。
 * 密文格式：`ENCE1:<base64(iv || ciphertext)>`，便于识别旧明文数据并平滑迁移。
 */
internal expect fun encryptCredential(plain: String): String

internal expect fun decryptCredential(stored: String): String

private const val PREFIX = "ENCE1:"

/** 已是新格式密文则原样返回，否则加密。空串不加密。 */
internal fun encodeCredential(plain: String): String {
    if (plain.isEmpty() || plain.startsWith(PREFIX)) return plain
    return PREFIX + encryptCredential(plain)
}

/** 新格式密文解密，旧明文原样返回（兼容历史数据）。 */
internal fun decodeCredential(stored: String): String {
    if (stored.isEmpty() || !stored.startsWith(PREFIX)) return stored
    return runCatching { decryptCredential(stored.removePrefix(PREFIX)) }
        // 解密失败（密钥丢失/数据损坏）返回空，避免把密文当密码发给服务器
        .getOrDefault("")
}

/** 供测试断言是否密文化 */
internal fun isEncryptedCredential(stored: String): Boolean = stored.startsWith(PREFIX)
