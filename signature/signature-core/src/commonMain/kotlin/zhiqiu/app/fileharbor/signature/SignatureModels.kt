package zhiqiu.app.fileharbor.signature

/** 签名密钥类型。与平台无关，Android / Desktop / 鸿蒙端共用同一套管理模型。 */
enum class SignatureKeyType {
    JKS,
    PK8_PEM,
    BKS,
}

/**
 * 一条已导入的签名数据（密钥库）。
 * 纯 Kotlin 数据模型，不包含任何平台类型，可安全跨端序列化与传输。
 */
data class SignatureKey(
    val id: String,
    val name: String,
    val filePath: String,
    val alias: String,
    val storePassword: String = "",
    val keyPassword: String = "",
    val isDebug: Boolean = false,
    val type: SignatureKeyType = SignatureKeyType.JKS,
    val certificatePath: String? = null,
    val locked: Boolean = false,
)

/** 签名证书详情（X.509）。 */
data class SignatureCertificate(
    val subjectDn: String,
    val issuerDn: String,
    val sha256Fingerprint: String,
    val notBefore: String,
    val notAfter: String,
)

/**
 * 统一的签名详情：APK (V1/V2/V3) 与 HAP (SigningBlock V2/V3 + CMS/Profile) 共用。
 * [schemes] 例如 ["V1", "V2", "V3"] 或 ["HAP V3"]。
 */
data class SignatureDetails(
    val schemes: List<String> = emptyList(),
    val certificates: List<SignatureCertificate> = emptyList(),
    val profileType: String? = null,
    val bundleName: String? = null,
    val digestVerified: Boolean = true,
) {
    val isSigned: Boolean get() = certificates.isNotEmpty()
    val schemeLabel: String get() = schemes.joinToString(", ")
}
