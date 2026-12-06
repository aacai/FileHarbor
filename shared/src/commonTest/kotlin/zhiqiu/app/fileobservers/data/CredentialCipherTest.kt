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
