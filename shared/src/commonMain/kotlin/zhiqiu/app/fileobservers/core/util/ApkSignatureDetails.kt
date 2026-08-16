package zhiqiu.app.fileobservers.core.util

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
)
