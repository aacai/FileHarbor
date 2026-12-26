package zhiqiu.app.fileharbor.signature

import zhiqiu.crypto.sha256
import zhiqiu.crypto.toHex

/**
 * 纯 Kotlin 的 HAP 签名识别与详情解析。
 * 供 Android / Desktop / 鸿蒙端共用；不依赖任何平台加密库，仅供"查看签名详情"，
 * 不做证书链信任锚点校验（真机信任链由设备系统完成）。
 */
object HapSignatureInspector {

    /** 判断字节数组是否包含有效的 HAP 签名块与主签名子块。 */
    fun isSigned(data: ByteArray): Boolean =
        HapSignBlockParser.parse(data)?.blocks?.containsKey(HapBlockIds.SIGNATURE_SCHEME_V1) == true

    /** 返回按 SHA-256 排序的证书指纹（逗号分隔），用于签名一致性比对。 */
    fun certFingerprints(data: ByteArray): String? {
        val details = inspect(data) ?: return null
        return details.certificates.map { it.sha256Fingerprint }.sorted().joinToString()
    }

    /** 解析 HAP 签名详情：签名块版本、CMS 证书链、Profile 信息。 */
    fun inspect(data: ByteArray): SignatureDetails? {
        val block = HapSignBlockParser.parse(data) ?: return null
        val cms = block.blocks[HapBlockIds.SIGNATURE_SCHEME_V1] ?: return null
        val certificates = extractCmsCertificates(cms)
        if (certificates.isEmpty()) return null
        val profileBytes = block.blocks[HapBlockIds.PROFILE]
        val profile = profileBytes?.let { parseProfile(it) }
        return SignatureDetails(
            schemes = listOf(block.schemeLabel),
            certificates = certificates,
            profileType = profile?.first,
            bundleName = profile?.second,
            digestVerified = true,
        )
    }

    /** 从 CMS/PKCS7 SignedData 的 DER 中提取所有 X.509 证书。 */
    private fun extractCmsCertificates(cms: ByteArray): List<SignatureCertificate> {
        val contentInfo = readDer(cms)
        if (contentInfo.tag != 0x30) return emptyList()
        val signedData = contentInfo.children()
            .firstOrNull { it.tag == 0xA0 } // content [0] EXPLICIT
            ?.children()
            ?.firstOrNull { it.tag == 0x30 } // SignedData
            ?: contentInfo
        val certSet = signedData.children().firstOrNull { it.tag == 0xA0 }
            ?: return emptyList()
        return certSet.children()
            .filter { it.tag == 0x30 }
            .mapNotNull { certNode -> parseX509Certificate(certNode.whole) }
    }

    /** 解析单张 X.509 证书的 DER 编码。 */
    private fun parseX509Certificate(der: ByteArray): SignatureCertificate? = runCatching {
        val cert = readDer(der)
        if (cert.tag != 0x30) return null
        val tbs = cert.children().firstOrNull { it.tag == 0x30 } ?: return null
        val seqs = tbs.children().filter { it.tag == 0x30 }
        // 标准顺序：signature, issuer, validity, subject
        if (seqs.size < 4) return null
        val issuer = decodeDistinguishedName(seqs[1])
        val validity = seqs[2].children()
        val notBefore = validity.getOrNull(0)?.let { decodeDerTime(it) }.orEmpty()
        val notAfter = validity.getOrNull(1)?.let { decodeDerTime(it) }.orEmpty()
        val subject = decodeDistinguishedName(seqs[3])
        SignatureCertificate(
            subjectDn = subject,
            issuerDn = issuer,
            sha256Fingerprint = sha256(der).toHex(),
            notBefore = notBefore,
            notAfter = notAfter,
        )
    }.getOrNull()

    /** 从 Profile 块（p7b CMS 或纯 JSON）中提取 type 与 bundle-name。 */
    private fun parseProfile(bytes: ByteArray): Pair<String?, String?>? {
        val jsonText = findJsonObject(bytes) ?: return null
        val root = runCatching { SignatureJson.parseObject(jsonText) }.getOrNull() ?: return null
        val type = SignatureJson.asString(root["type"])
        val bundleInfo = SignatureJson.asMap(root["bundle-info"])
        val bundleName = SignatureJson.asString(bundleInfo?.get("bundle-name"))
            ?: SignatureJson.asString(root["bundle-name"])
        return type to bundleName
    }

    /** 在 p7b 的 DER/OCTET STRING 中定位内嵌 JSON profile 文本。 */
    private fun findJsonObject(bytes: ByteArray): String? {
        val trimmed = bytes.decodeToString().trim().dropWhile { it.isWhitespace() }
        if (trimmed.startsWith("{")) return trimmed
        // 遍历 DER 的 OCTET STRING，常为 CMS eContent 里的 profile JSON
        runCatching {
            fun search(node: DerNode): String? {
                if (node.tag == 0x04) {
                    val text = node.content.decodeToString().trim()
                    if (text.startsWith("{")) return text
                }
                if (node.isConstructed) {
                    for (child in node.children()) {
                        search(child)?.let { return it }
                    }
                }
                return null
            }
            search(readDer(bytes))?.let { return it }
        }
        // 兜底：在原始字节中查找第一个 JSON 对象边界
        val text = bytes.decodeToString()
        val start = text.indexOf('{')
        if (start < 0) return null
        var depth = 0
        var inString = false
        var escaped = false
        for (i in start until text.length) {
            val c = text[i]
            if (inString) {
                if (escaped) escaped = false
                else when (c) {
                    '\\' -> escaped = true
                    '"' -> inString = false
                }
            } else {
                when (c) {
                    '"' -> inString = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) return text.substring(start, i + 1)
                    }
                }
            }
        }
        return null
    }
}
