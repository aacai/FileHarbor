package zhiqiu.app.fileobservers.core.lan.security

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * PinAuthenticator 单元测试
 */
class PinAuthenticatorTest {

    @Test
    fun testHashPin() {
        val pin = "1234"
        val hash = PinAuthenticator.hashPin(pin)

        // 验证哈希不为空
        assertTrue(hash.isNotEmpty())

        // 验证哈希是固定的 SHA-256 输出（64字符十六进制）
        assertEquals(64, hash.length)

        // 验证相同 PIN 产生相同哈希
        val hash2 = PinAuthenticator.hashPin(pin)
        assertEquals(hash, hash2)
    }

    @Test
    fun testHashEmptyPin() {
        val hash = PinAuthenticator.hashPin("")
        assertEquals("", hash)
    }

    @Test
    fun testValidatePinWithCorrectPin() {
        val pin = "1234"
        val hash = PinAuthenticator.hashPin(pin)

        assertTrue(PinAuthenticator.validatePin(pin, hash))
    }

    @Test
    fun testValidatePinWithWrongPin() {
        val correctPin = "1234"
        val hash = PinAuthenticator.hashPin(correctPin)

        assertFalse(PinAuthenticator.validatePin("5678", hash))
    }

    @Test
    fun testValidatePinWithEmptyStoredHash() {
        // 如果未设置 PIN（空哈希），应该允许访问
        assertTrue(PinAuthenticator.validatePin("1234", ""))
    }

    @Test
    fun testValidatePinWithInvalidFormat() {
        val hash = PinAuthenticator.hashPin("1234")

        // 测试长度不足
        assertFalse(PinAuthenticator.validatePin("123", hash))

        // 测试长度过长
        assertFalse(PinAuthenticator.validatePin("1234567", hash))

        // 测试包含非数字字符
        assertFalse(PinAuthenticator.validatePin("abcd", hash))
    }

    @Test
    fun testIsValidPinFormat() {
        // 有效格式
        assertTrue(PinAuthenticator.isValidPinFormat("1234"))
        assertTrue(PinAuthenticator.isValidPinFormat("12345"))
        assertTrue(PinAuthenticator.isValidPinFormat("123456"))

        // 无效格式
        assertFalse(PinAuthenticator.isValidPinFormat(""))
        assertFalse(PinAuthenticator.isValidPinFormat("123"))
        assertFalse(PinAuthenticator.isValidPinFormat("1234567"))
        assertFalse(PinAuthenticator.isValidPinFormat("abcd"))
        assertFalse(PinAuthenticator.isValidPinFormat("12ab"))
    }

    @Test
    fun testGenerateRandomPin() {
        val pin4 = PinAuthenticator.generateRandomPin(4)
        assertEquals(4, pin4.length)
        assertTrue(pin4.all { it.isDigit() })

        val pin5 = PinAuthenticator.generateRandomPin(5)
        assertEquals(5, pin5.length)
        assertTrue(pin5.all { it.isDigit() })

        val pin6 = PinAuthenticator.generateRandomPin(6)
        assertEquals(6, pin6.length)
        assertTrue(pin6.all { it.isDigit() })
    }

    @Test
    fun testGenerateRandomPinWithInvalidLength() {
        // 测试长度小于最小值时会被调整为最小值
        val pinMin = PinAuthenticator.generateRandomPin(2)
        assertEquals(4, pinMin.length)

        // 测试长度大于最大值时会被调整为最大值
        val pinMax = PinAuthenticator.generateRandomPin(10)
        assertEquals(6, pinMax.length)
    }
}