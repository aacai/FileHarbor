package zhiqiu.app.fileharbor.core.util

import zhiqiu.app.fileharbor.data.KeystoreInfo

/** 鸿蒙 HAP 签名识别、签名详情与签名能力（Android / Desktop 共用实现）。 */
expect object HapSigner {
    fun isHapSigned(hapPath: String): Boolean

    fun getHapSignatureDetails(hapPath: String): ApkSignatureDetails?

    fun getHapCertFingerprints(hapPath: String): String?

    /**
     * 使用已导入的签名数据给 HAP 写入签名块，输出到 [outputHap]。
     * 注意：HAP 真机安装需要华为签发的证书链与 Profile；使用自建密钥签出的包
     * 具备完整签名块结构，但不能直接安装到真机。
     */
    fun signHap(
        inputHap: String,
        outputHap: String,
        keystoreInfo: KeystoreInfo? = null,
    )
}
