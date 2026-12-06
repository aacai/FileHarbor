package zhiqiu.app.fileobservers.data

import java.io.File
import java.security.SecureRandom

private const val KEY_SIZE = 32
private const val NONCE_SIZE = 12

private val key: ByteArray by lazy { loadOrCreateKey() }

private fun keyFile(): File = File(System.getProperty("user.home"), ".fileobservers/.credential.key")

private fun loadOrCreateKey(): ByteArray {
    val file = keyFile()
    if (file.isFile) {
        runCatching {
            val bytes = file.readBytes()
            if (bytes.size == KEY_SIZE) return bytes
        }
    }
    val bytes = ByteArray(KEY_SIZE).also { SecureRandom().nextBytes(it) }
    file.parentFile?.mkdirs()
    file.writeBytes(bytes)
    // 仅当前用户可读写（0600），避免同机其他用户读取密钥解密数据库
    runCatching {
        file.setReadable(false, false)
        file.setReadable(true, true)
        file.setWritable(false, false)
        file.setWritable(true, true)
    }
    return bytes
}

internal actual fun credentialKey(): ByteArray = key

internal actual fun credentialNonce(): ByteArray =
    ByteArray(NONCE_SIZE).also { SecureRandom().nextBytes(it) }
