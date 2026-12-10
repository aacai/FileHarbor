package zhiqiu.app.fileharbor.core.util

import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import org.bouncycastle.asn1.pkcs.EncryptedPrivateKeyInfo
import org.bouncycastle.asn1.pkcs.PrivateKeyInfo
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.openssl.jcajce.JcaPEMKeyConverter

/** Reads the legacy JKS format on hosts without a JKS security provider. */
internal object JksKeyReader {
    private const val DIGEST_SIZE = 20
    private const val MAX_STORE_SIZE = 16 * 1024 * 1024

    fun read(file: File, alias: String, storePassword: String, keyPassword: String): KeyStore.PrivateKeyEntry {
        check(file.length() in 32..MAX_STORE_SIZE) { "JKS 文件大小无效" }
        val contents = file.readBytes()
        val dataLength = contents.size - DIGEST_SIZE
        val password = storePassword.toByteArray(Charsets.UTF_16BE)
        val digest = try {
            MessageDigest.getInstance("SHA-1").apply {
                update(password)
                update("Mighty Aphrodite".toByteArray(Charsets.UTF_8))
                update(contents, 0, dataLength)
            }.digest()
        } finally {
            password.fill(0)
        }
        check(MessageDigest.isEqual(digest, contents.copyOfRange(dataLength, contents.size))) {
            "JKS 密码错误或文件损坏"
        }

        return DataInputStream(ByteArrayInputStream(contents, 0, dataLength)).use { input ->
            check(input.readInt() == 0xfeedfeed.toInt()) { "文件不是 JKS" }
            val version = input.readInt()
            check(version == 1 || version == 2) { "不支持此 JKS 版本" }
            val count = input.readInt()
            check(count in 0..(input.available() / 14)) { "JKS 条目数量无效" }
            val factory = CertificateFactory.getInstance("X.509")
            fun readCertificate(): java.security.cert.Certificate {
                if (version == 2) check(input.readUTF() in setOf("X.509", "X509")) { "证书格式不是 X.509" }
                return factory.generateCertificate(input.block().inputStream())
            }
            repeat(count) {
                val tag = input.readInt()
                val name = input.readUTF()
                input.readLong()
                when (tag) {
                    1 -> {
                        val encrypted = input.block()
                        val chainLength = input.readInt()
                        check(chainLength in 0..(input.available() / 4))
                        val certificates = Array(chainLength) { readCertificate() }
                        if (name.equals(alias, ignoreCase = true)) {
                            check(certificates.isNotEmpty()) { "JKS 私钥缺少证书" }
                            return@use KeyStore.PrivateKeyEntry(decrypt(encrypted, keyPassword), certificates)
                        }
                    }
                    2 -> readCertificate()
                    else -> error("JKS 条目类型无效")
                }
            }
            error("JKS 中找不到别名 $alias 对应的私钥")
        }
    }

    private fun DataInputStream.block(): ByteArray {
        val length = readInt()
        check(length in 1..available()) { "JKS 数据长度无效" }
        return ByteArray(length).also(::readFully)
    }

    private fun decrypt(encrypted: ByteArray, keyPassword: String): java.security.PrivateKey {
        val container = EncryptedPrivateKeyInfo.getInstance(encrypted)
        check(container.encryptionAlgorithm.algorithm.id == "1.3.6.1.4.1.42.2.17.1.1") {
            "不支持此 JKS 私钥保护格式"
        }
        val bytes = container.encryptedData
        check(bytes.size > DIGEST_SIZE * 2)
        val password = keyPassword.toByteArray(Charsets.UTF_16BE)
        val decoded = ByteArray(bytes.size - DIGEST_SIZE * 2)
        try {
            val digest = MessageDigest.getInstance("SHA-1")
            var block = bytes.copyOfRange(0, DIGEST_SIZE)
            for (index in decoded.indices) {
                if (index % DIGEST_SIZE == 0) {
                    digest.update(password)
                    block = digest.digest(block)
                }
                decoded[index] = (bytes[index + DIGEST_SIZE].toInt() xor block[index % DIGEST_SIZE].toInt()).toByte()
            }
            digest.update(password)
            check(MessageDigest.isEqual(digest.digest(decoded), bytes.copyOfRange(bytes.size - DIGEST_SIZE, bytes.size))) {
                "JKS 私钥密码错误"
            }
            return JcaPEMKeyConverter().setProvider(BouncyCastleProvider()).getPrivateKey(PrivateKeyInfo.getInstance(decoded))
        } finally {
            password.fill(0)
            decoded.fill(0)
        }
    }
}
