package java.security

import zhiqiu.crypto.sha256

/**
 * 鸿蒙侧 java.security.MessageDigest 兼容实现：委托已直接复用的纯 KMP crypto-core。
 * 让主应用 commonMain 的 SHA-256 调用（如 PinAuthenticator、证书指纹）零改动编译并真跑。
 */
open class MessageDigest private constructor(private val algorithm: String) {

    fun digest(input: ByteArray): ByteArray {
        return when (algorithm.uppercase()) {
            "SHA-256", "SHA256" -> sha256(input)
            else -> throw NoSuchAlgorithmException("Unsupported algorithm: $algorithm")
        }
    }

    fun digest(): ByteArray {
        val result = digest(accumulated)
        accumulated = ByteArray(0)
        return result
    }

    fun update(input: ByteArray) {
        accumulated += input
    }

    fun reset() {
        accumulated = ByteArray(0)
    }

    private var accumulated: ByteArray = ByteArray(0)

    companion object {
        fun getInstance(algorithm: String): MessageDigest {
            val upper = algorithm.uppercase()
            if (upper != "SHA-256" && upper != "SHA256") {
                throw NoSuchAlgorithmException("Unsupported algorithm: $algorithm")
            }
            return MessageDigest(upper)
        }
    }
}

class NoSuchAlgorithmException(message: String) : Exception(message)
