package zhiqiu.app.fileharbor.core.util

import org.bouncycastle.asn1.ASN1Encoding
import org.bouncycastle.cert.jcajce.JcaCertStore
import org.bouncycastle.cms.CMSProcessableByteArray
import org.bouncycastle.cms.CMSSignedData
import org.bouncycastle.cms.CMSSignedDataGenerator
import org.bouncycastle.cms.jcajce.JcaSimpleSignerInfoGeneratorBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import zhiqiu.app.fileharbor.data.KeystoreInfo
import zhiqiu.app.fileharbor.data.KeystoreType
import zhiqiu.app.fileharbor.signature.HapBlockIds
import zhiqiu.app.fileharbor.signature.HapSignBlockBuilder
import zhiqiu.app.fileharbor.signature.HapSignBlockParser
import zhiqiu.app.fileharbor.signature.HapSignatureInspector
import java.io.File
import java.security.PrivateKey
import java.security.cert.X509Certificate

actual object HapSigner {
    private const val MAX_INSPECT_BYTES = 512L * 1024 * 1024

    private fun readForInspect(path: String): ByteArray? {
        val file = File(path)
        if (!file.isFile || file.length() > MAX_INSPECT_BYTES) return null
        return file.readBytes()
    }

    actual fun isHapSigned(hapPath: String): Boolean = runCatching {
        val data = readForInspect(hapPath) ?: return false
        HapSignatureInspector.isSigned(data)
    }.getOrDefault(false)

    actual fun getHapCertFingerprints(hapPath: String): String? = runCatching {
        val data = readForInspect(hapPath) ?: return null
        HapSignatureInspector.certFingerprints(data)
    }.getOrNull()

    actual fun getHapSignatureDetails(hapPath: String): ApkSignatureDetails? = runCatching {
        val data = readForInspect(hapPath) ?: return null
        val details = HapSignatureInspector.inspect(data) ?: return null
        ApkSignatureDetails(
            v1Signed = false,
            v2Signed = details.schemes.contains("HAP V2"),
            v3Signed = details.schemes.contains("HAP V3"),
            certificates = details.certificates.map {
                ApkCertDetails(
                    subjectDn = it.subjectDn,
                    issuerDn = it.issuerDn,
                    sha256Fingerprint = it.sha256Fingerprint,
                    notBefore = it.notBefore,
                    notAfter = it.notAfter,
                )
            },
            hapScheme = details.schemes.firstOrNull(),
        )
    }.getOrNull()

    actual fun signHap(
        inputHap: String,
        outputHap: String,
        keystoreInfo: KeystoreInfo?,
    ) {
        check(keystoreInfo?.locked != true) { "所选签名密钥已锁定，请在签名管理中输入密码" }
        val input = File(inputHap)
        require(input.exists()) { "待签名的 HAP 文件不存在" }
        val data = input.readBytes()
        val layout = HapSignBlockParser.readZipLayout(data)
            ?: error("无效的 HAP/ZIP 文件结构")
        val oldBlock = HapSignBlockParser.parse(data)

        // 剥离旧签名块：保留原始文件数据区与 CD+EOCD，以及原有可选块（profile 等）
        val signBlockOffset = oldBlock?.startOffset ?: layout.cdOffset
        val prefix = data.copyOfRange(0, signBlockOffset)
        val zipTail = data.copyOfRange(layout.cdOffset, data.size)
        val optionalBlocks = (oldBlock?.blocks ?: emptyMap())
            .filterKeys { it != HapBlockIds.SIGNATURE_SCHEME_V1 }
            .toList()

        val (privateKey, chain) = resolveKeyMaterial(keystoreInfo)
        val (sigAlgId, sigAlgName) = when (privateKey.algorithm.uppercase()) {
            "EC", "ECDSA" -> 0x201 to "SHA256withECDSA"
            "RSA" -> 0x104 to "SHA256withRSA"
            else -> error("HAP 签名暂不支持私钥算法: ${privateKey.algorithm}")
        }
        val contentDigest = HapSignBlockBuilder.computeContentDigest(
            segments = listOf(prefix, zipTail),
            optionalBlockValues = optionalBlocks.map { it.second },
        )
        val unsignedHapDigest = HapSignBlockBuilder.encodeDigestPairs(listOf(sigAlgId to contentDigest))
        val cms = generateCms(unsignedHapDigest, privateKey, chain, sigAlgName)

        val allBlocks = optionalBlocks + (HapBlockIds.SIGNATURE_SCHEME_V1 to cms)
        val signingBlock = HapSignBlockBuilder.build(allBlocks, version = 3)
        val updatedTail = HapSignBlockBuilder.updateEocdCdOffset(zipTail, signBlockOffset + signingBlock.size)

        val output = File(outputHap)
        output.writeBytes(prefix + signingBlock + updatedTail)
    }

    private fun resolveKeyMaterial(
        keystoreInfo: KeystoreInfo?,
    ): Pair<PrivateKey, List<X509Certificate>> {
        if (keystoreInfo == null) {
            val (key, cert) = ApkSigner.resolveDefaultKeyPair()
            return key to listOf(cert)
        }
        return if (keystoreInfo.type == KeystoreType.PK8_PEM) {
            val candidates = listOfNotNull(
                keystoreInfo.certificatePath,
                keystoreInfo.filePath.removeSuffix(".pk8") + ".x509",
                keystoreInfo.filePath.removeSuffix(".pk8") + ".pem",
            )
            val certFile = candidates.map(::File).firstOrNull { it.exists() }
                ?: error("找不到 PK8 对应的 X.509 证书")
            val (key, cert) = ApkSigner.loadPk8Pair(File(keystoreInfo.filePath), certFile)
            key to listOf(cert)
        } else {
            val entry = ApkSigner.readStoreEntry(
                File(keystoreInfo.filePath),
                keystoreInfo.type,
                keystoreInfo.alias,
                keystoreInfo.storePassword,
                keystoreInfo.keyPassword,
            ) ?: error("找不到签名别名或密码错误")
            entry.privateKey to entry.certificateChain.map { it as X509Certificate }
        }
    }

    private fun generateCms(
        content: ByteArray,
        privateKey: PrivateKey,
        chain: List<X509Certificate>,
        sigAlgName: String,
    ): ByteArray {
        val signerInfo = JcaSimpleSignerInfoGeneratorBuilder()
            .setProvider(BouncyCastleProvider())
            .build(sigAlgName, privateKey, chain.first())
        val generator = CMSSignedDataGenerator().apply {
            addSignerInfoGenerator(signerInfo)
            addCertificates(JcaCertStore(chain))
        }
        val ber = generator.generate(CMSProcessableByteArray(content), false).encoded
        return CMSSignedData(ber).getEncoded(ASN1Encoding.DER)
    }
}
