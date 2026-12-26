package zhiqiu.app.fileharbor.core.util

data class ApkCertDetails(
    val subjectDn: String,
    val issuerDn: String,
    val sha256Fingerprint: String,
    val notBefore: String,
    val notAfter: String,
)

data class ApkSignatureDetails(
    val v1Signed: Boolean,
    val v2Signed: Boolean,
    val v3Signed: Boolean,
    val certificates: List<ApkCertDetails>,
    /** HAP 签名块版本描述（如 "HAP V3"）；非空时优先展示，替代 V1/V2/V3 文案。 */
    val hapScheme: String? = null,
)
