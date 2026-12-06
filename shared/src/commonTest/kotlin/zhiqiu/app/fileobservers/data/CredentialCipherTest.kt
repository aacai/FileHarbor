package zhiqiu.app.fileobservers.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CredentialCipherTest {
    @Test
    fun roundTrip_encryptsAndDecrypts() {
        val plain = "MyP@ssw0rd!中文abc"
        val stored = encodeCredential(plain)
        assertTrue(isEncryptedCredential(stored), "存储值应为密文格式")
        assertFalse(stored.contains(plain), "密文不应包含明文")
        // ChaCha20-Poly1305 信封：ENCE1:<nonceHex>.<ciphertextAndTagHex>
        val body = stored.removePrefix("ENCE1:")
        assertTrue(body.contains('.'), "应含 nonce 与密文分隔点")
        val parts = body.split(".", limit = 2)
        assertEquals(24, parts[0].length, "nonce 应为 12 字节 = 24 位十六进制")
        assertEquals(plain.encodeToByteArray().size * 2 + 32, parts[1].length, "密文应含 16 字节 Poly1305 tag")
        assertEquals(plain, decodeCredential(stored))
    }

    @Test
    fun emptyString_notEncrypted() {
        assertEquals("", encodeCredential(""))
        assertEquals("", decodeCredential(""))
    }

    @Test
    fun legacyPlainText_passesThrough() {
        // 历史数据在 DB 里是明文，decode 必须原样返回（平滑迁移，不丢连接）
        assertEquals("legacy-password", decodeCredential("legacy-password"))
        // 但新写入时会被加密
        assertTrue(isEncryptedCredential(encodeCredential("legacy-password")))
    }

    @Test
    fun alreadyEncrypted_notDoubleEncrypted() {
        val first = encodeCredential("secret")
        assertEquals(first, encodeCredential(first), "重复编码不应二次加密")
    }
}
