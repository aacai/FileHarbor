package zhiqiu.app.fileobservers.core.lan.security

import java.security.MessageDigest

/**
 * PIN 认证器
 * 提供 PIN 验证、哈希和生成功能
 */
object PinAuthenticator {
    
    private const val MIN_PIN_LENGTH = 4
    private const val MAX_PIN_LENGTH = 6
    
    /**
     * 使用 SHA-256 哈希 PIN
     * @param pin 原始 PIN 码
     * @return 哈希后的 PIN（十六进制字符串）
     */
    fun hashPin(pin: String): String {
        if (pin.isEmpty()) return ""
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(pin.toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }
    
    /**
     * 验证 PIN
     * @param inputPin 用户输入的 PIN
     * @param storedHash 存储的 PIN 哈希值
     * @return 如果 PIN 匹配返回 true，否则返回 false
     */
    fun validatePin(inputPin: String, storedHash: String): Boolean {
        // 如果未设置 PIN（空哈希），则允许访问
        if (storedHash.isEmpty()) return true
        
        // 验证输入格式
        if (!isValidPinFormat(inputPin)) return false
        
        // 计算输入 PIN 的哈希并对比
        val inputHash = hashPin(inputPin)
        return inputHash == storedHash
    }
    
    /**
     * 生成随机 PIN
     * @param length PIN 长度（4-6 位）
     * @return 随机生成的数字 PIN
     */
    fun generateRandomPin(length: Int = 4): String {
        val actualLength = length.coerceIn(MIN_PIN_LENGTH, MAX_PIN_LENGTH)
        return (1..actualLength)
            .map { (0..9).random() }
            .joinToString("")
    }
    
    /**
     * 验证 PIN 格式是否有效
     * @param pin 待验证的 PIN
     * @return 如果是有效的 PIN 格式返回 true
     */
    fun isValidPinFormat(pin: String): Boolean {
        return pin.isNotEmpty() &&
               pin.length in MIN_PIN_LENGTH..MAX_PIN_LENGTH &&
               pin.all { it.isDigit() }
    }
}
