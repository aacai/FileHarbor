package zhiqiu.app.fileobservers.core.util

import androidx.compose.ui.graphics.ImageBitmap
import net.dongliu.apk.parser.ApkFile
import java.io.File

import zhiqiu.app.fileobservers.extractApkIcon

data class ApkInfo(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val icon: ImageBitmap? = null,
    val targetSdkVersion: Int,
    val minSdkVersion: Int?,
    val fileSize: Long,
    val filePath: String,
    val features: List<String> = emptyList(),
    val installPath: String? = null,
    val dataPath: String? = null,
    val isSigned: Boolean = false,
    val signatureDetails: ApkSignatureDetails? = null
) {
    companion object {
        fun loadFromFile(path: String): ApkInfo? {
            return runCatching {
                val file = File(path)
                val apkFile = ApkFile(file)
                val meta = apkFile.apkMeta
                val signed = ApkSigner.isApkSigned(path)
                val signatureDetails = if (signed) ApkSigner.getApkSignatureDetails(path) else null
                val icon = extractApkIcon(path)

                ApkInfo(
                    appName = meta.label ?: file.name,
                    packageName = meta.packageName ?: "",
                    versionName = meta.versionName ?: "",
                    versionCode = meta.versionCode ?: 0L,
                    icon = icon,
                    targetSdkVersion = meta.targetSdkVersion?.toIntOrNull() ?: 0,
                    minSdkVersion = meta.minSdkVersion?.toIntOrNull(),
                    fileSize = file.length(),
                    filePath = path,
                    features = apkFile.apkMeta.usesFeatures.map { it.name },
                    isSigned = signed,
                    signatureDetails = signatureDetails
                )
            }.getOrNull()
        }
    }
}