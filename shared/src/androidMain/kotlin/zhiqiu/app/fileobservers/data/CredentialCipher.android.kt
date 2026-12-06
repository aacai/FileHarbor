package zhiqiu.app.fileobservers.data

import zhiqiu.app.fileobservers.getApplicationContext
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val KEYSTORE = "AndroidKeyStore"
private const val WRAP_ALIAS = "fileobservers_credential_wrap_aes_gcm"
private const val KEY_SIZE = 32
private const val NONCE_SIZE = 12
private const val WRAP_TRANSFORMATION = "AES/GCM/NoPadding"

private val wrappedKey: ByteArray by lazy { loadOrCreateWrappedKey() }
private val wrapKey: SecretKey by lazy { loadOrCreateWrapKey() }

private fun wrapKeyFile(): File {
    val context = getApplicationContext()
        ?: error("CredentialCipher 初始化过早：ApplicationContext 尚未就绪")
    return File(context.filesDir, ".credential_wrapped.key")
}

private fun loadOrCreateWrapKey(): SecretKey {
    val ks = KeyStore.getInstance(KEYSTORE).also { it.load(null) }
    ks.getKey(WRAP_ALIAS, null)?.let { return it as SecretKey }
    val spec = KeyGenParameterSpec.Builder(
        WRAP_ALIAS,
        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
    )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
    return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        .apply { init(spec) }
        .generateKey()
}

/** 用 AndroidKeyStore 的 AES-GCM 密钥包裹/解包 32 字节 ChaCha 密钥。 */
private fun loadOrCreateWrappedKey(): ByteArray {
    val file = wrapKeyFile()
    if (file.isFile) {
        runCatching {
            val wrapped = file.readBytes()
            val iv = wrapped.copyOfRange(0, NONCE_SIZE)
            val ct = wrapped.copyOfRange(NONCE_SIZE, wrapped.size)
            val cipher = Cipher.getInstance(WRAP_TRANSFORMATION).also {
                it.init(Cipher.DECRYPT_MODE, wrapKey, GCMParameterSpec(128, iv))
            }
            val plain = cipher.doFinal(ct)
            if (plain.size == KEY_SIZE) return plain
        }
    }
    val plain = ByteArray(KEY_SIZE).also { SecureRandom().nextBytes(it) }
    val cipher = Cipher.getInstance(WRAP_TRANSFORMATION).also { it.init(Cipher.ENCRYPT_MODE, wrapKey) }
    val sealed = cipher.doFinal(plain)
    file.writeBytes(cipher.iv + sealed)
    return plain
}

internal actual fun credentialKey(): ByteArray = wrappedKey

internal actual fun credentialNonce(): ByteArray =
    ByteArray(NONCE_SIZE).also { SecureRandom().nextBytes(it) }
