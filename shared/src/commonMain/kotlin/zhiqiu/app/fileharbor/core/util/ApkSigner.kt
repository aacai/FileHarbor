package zhiqiu.app.fileharbor.core.util

import zhiqiu.app.fileharbor.data.KeystoreInfo

expect object ApkSigner {

    fun signApk(
        inputApk: String,
        outputApk: String,
        keystoreInfo: KeystoreInfo? = null,
        v1SigningEnabled: Boolean = true,
        v2SigningEnabled: Boolean = true,
        v3SigningEnabled: Boolean = true
    )

    fun isApkSigned(apkPath: String): Boolean

    fun getApkCertFingerprints(apkPath: String): String?

    fun getApkSignatureDetails(apkPath: String): ApkSignatureDetails?

    fun importKeystore(
        sourcePath: String,
        id: String,
        name: String,
        alias: String,
        storePassword: String,
        keyPassword: String
    ): KeystoreInfo?
    fun importKeyPair(sourceKey: String, sourceCertificate: String, id: String, name: String): KeystoreInfo?
}
