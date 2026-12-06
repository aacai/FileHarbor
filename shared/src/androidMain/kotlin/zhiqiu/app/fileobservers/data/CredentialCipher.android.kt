package zhiqiu.app.fileobservers.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val KEYSTORE = "AndroidKeyStore"
private const val KEY_ALIAS = "fileobservers_credential_aes_gcm"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val IV_SIZE = 12
private const val TAG_LENGTH_BITS = 128

private val key: SecretKey by lazy { loadOrCreateKey() }

private fun loadOrCreateKey(): SecretKey {
    val ks = KeyStore.getInstance(KEYSTORE).also { it.load(null) }
    ks.getKey(KEY_ALIAS, null)?.let { return it as SecretKey }
    val spec = KeyGenParameterSpec.Builder(
        KEY_ALIAS,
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

internal actual fun encryptCredential(plain: String): String {
    val cipher = Cipher.getInstance(TRANSFORMATION).also { it.init(Cipher.ENCRYPT_MODE, key) }
    val iv = cipher.iv
    val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
    return Base64.getEncoder().encodeToString(iv + encrypted)
}

internal actual fun decryptCredential(stored: String): String {
    val all = Base64.getDecoder().decode(stored)
    val iv = all.copyOfRange(0, IV_SIZE)
    val encrypted = all.copyOfRange(IV_SIZE, all.size)
    val cipher = Cipher.getInstance(TRANSFORMATION).also {
        it.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
    }
    return String(cipher.doFinal(encrypted), Charsets.UTF_8)
}
