package zhiqiu.app.fileharbor.core.lan.transport
import zhiqiu.app.fileharbor.currentTimeMillis

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import zhiqiu.app.fileharbor.core.util.AppLogger
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.math.BigInteger
import java.security.*
import java.security.cert.CertificateEncodingException
import java.security.cert.X509Certificate
import java.util.*
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x509.*
import org.bouncycastle.cert.X509v3CertificateBuilder
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder

/**
 * TLS自签名证书管理器
 * 每次应用启动生成唯一证书，用于HTTPS加密通信
 */
class TlsCertificateManager {
    private var keyStore: KeyStore? = null
    private var certificate: X509Certificate? = null
    private var privateKey: PrivateKey? = null
    
    private val keyAlias = "lan-transfer-cert"
    private val keyStorePassword = "lan-transfer-keystore-pass".toCharArray()
    private val keyPassword = "lan-transfer-key-pass".toCharArray()
    
    /**
     * 初始化证书，生成或加载自签名证书
     */
    suspend fun initialize(): Boolean = withContext(Dispatchers.IO) {
        if (certificate != null && keyStore != null) {
            AppLogger.logger.d(tag = "TlsCert") { "initialize: 证书已存在 fp=${getFingerprint()?.take(8)}" }
            return@withContext true
        }
        try {
            generateSelfSignedCertificate()
            AppLogger.logger.i(tag = "TlsCert") {
                "initialize: 证书生成成功 fp=${getFingerprint()?.take(8)}"
            }
            true
        } catch (e: Exception) {
            AppLogger.logger.e(tag = "TlsCert") {
                "initialize: TLS 证书生成失败: ${e::class.java.simpleName}: ${e.message}"
            }
            false
        }
    }
    
    /**
     * 生成自签名TLS证书
     */
    private fun generateSelfSignedCertificate() {
        // 生成RSA密钥对
        val keyPairGenerator = KeyPairGenerator.getInstance("RSA")
        keyPairGenerator.initialize(2048)
        val keyPair = keyPairGenerator.generateKeyPair()
        
        // 创建证书主题
        val subject = X500Name("CN=LAN Transfer Service, O=FileHarbor, L=Local, ST=Local, C=CN")
        
        // 创建证书序列号
        val serialNumber = BigInteger.valueOf(currentTimeMillis())
        
        // 创建证书有效期（10年）
        val startDate = Date(currentTimeMillis() - 24 * 60 * 60 * 1000L) // 昨天
        val endDate = Date(currentTimeMillis() + 10L * 365 * 24 * 60 * 60 * 1000) // 10年后
        
        // 构建证书
        val certBuilder = JcaX509v3CertificateBuilder(
            subject,
            serialNumber,
            startDate,
            endDate,
            subject,
            keyPair.public
        )
        
        // 添加扩展
        certBuilder.addExtension(Extension.basicConstraints, true, BasicConstraints(true))
        certBuilder.addExtension(
            Extension.keyUsage,
            true,
            KeyUsage(KeyUsage.keyCertSign + KeyUsage.cRLSign + KeyUsage.digitalSignature + KeyUsage.keyEncipherment)
        )
        
        // 签名证书
        val signerBuilder = JcaContentSignerBuilder("SHA256WithRSAEncryption")
        val signer = signerBuilder.build(keyPair.private)
        val certHolder = certBuilder.build(signer)
        
        // 转换为Java证书
        val certConverter = JcaX509CertificateConverter()
        certificate = certConverter.getCertificate(certHolder)
        privateKey = keyPair.private
        
        // 创建KeyStore（PKCS12 在 Android 与 JVM/桌面均原生支持；JKS 在 Android 上不可用）
        keyStore = KeyStore.getInstance("PKCS12")
        keyStore?.load(null, null)
        keyStore?.setKeyEntry(
            keyAlias,
            privateKey,
            keyPassword,
            arrayOf(certificate!!)
        )
    }
    
    /**
     * 获取证书
     */
    fun getCertificate(): X509Certificate? = certificate

    /**
     * 取 TLS 证书 SHA-256 指纹（小写十六进制）。
     * 与 LocalSend HTTPS 模式 `fingerprint` 规范一致，
     * 用于本机公告与"排除自身"。
     */
    fun getFingerprint(): String? {
        val cert = certificate ?: return null
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val hashed = digest.digest(cert.encoded)
            hashed.joinToString("") { "%02x".format(it) }
        } catch (e: CertificateEncodingException) {
            null
        } catch (e: NoSuchAlgorithmException) {
            null
        }
    }
    
    /**
     * 获取KeyStore
     */
    fun getKeyStore(): KeyStore? = keyStore
    
    /**
     * 获取KeyStore密码
     */
    fun getKeyStorePassword(): CharArray = keyStorePassword
    
    /**
     * 获取密钥别名
     */
    fun getKeyAlias(): String = keyAlias
    
    /**
     * 获取密钥密码
     */
    fun getKeyPassword(): CharArray = keyPassword
}
