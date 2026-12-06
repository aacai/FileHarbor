package zhiqiu.app.fileobservers.data

import java.io.File
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private const val ALGORITHM = "AES"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val KEY_SIZE = 32 // AES-256
private const val IV_SIZE = 12
private const val TAG_LENGTH_BITS = 128

private val key: SecretKeySpec by lazy { loadOrCreateKey() }

private fun keyFile(): File = File(System.getProperty("user.home"), ".fileobservers/.credential.key")

private fun loadOrCreateKey(): SecretKeySpec {
    val file = keyFile()
    if (file.isFile) {
        runCatching {
            val bytes = file.readBytes()
            if (bytes.size == KEY_SIZE) return SecretKeySpec(bytes, ALGORITHM)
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
    return SecretKeySpec(bytes, ALGORITHM)
}

internal actual fun encryptCredential(plain: String): String {
    val iv = ByteArray(IV_SIZE).also { SecureRandom().nextBytes(it) }
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
    val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
    return Base64.getEncoder().encodeToString(iv + encrypted)
}

internal actual fun decryptCredential(stored: String): String {
    val all = Base64.getDecoder().decode(stored)
    val iv = all.copyOfRange(0, IV_SIZE)
    val encrypted = all.copyOfRange(IV_SIZE, all.size)
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
    return String(cipher.doFinal(encrypted), Charsets.UTF_8)
}
