package zhiqiu.app.fileharbor.core.util

import androidx.compose.ui.graphics.ImageBitmap
import net.dongliu.apk.parser.ApkFile
import java.io.File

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
    val installPath: String? = null,
    val dataPath: String? = null,
    val isSigned: Boolean = false,
    /** 是否成功判定过签名；失败则详情里不显示签名行 */
    val signatureReadable: Boolean = false,
    val signatureDetails: ApkSignatureDetails? = null,
    /** 鸿蒙 HAP / HSP 包，复用 APK 详情与签名管理 UI，但隐藏 Android 专有字段 */
    val isHap: Boolean = false,
) {
    companion object {
        /**
         * 全平台统一：读到图标才算 APK 并弹窗。
         * 各详情字段尽力读取，失败只打日志、该项留空（UI 不显示）。
         */
        fun loadFromFile(path: String): ApkInfo? {
            val file = File(path)
            if (!file.exists()) {
                AppLogger.logger.w(tag = TAG) { "APK 不存在: $path" }
                return null
            }
            if (InstallerFormatVerifier.detect(path) != InstallerFormat.APK) {
                AppLogger.logger.w(tag = TAG) { "非有效 APK 内容，放弃弹窗: $path" }
                return null
            }

            val icon = extractApkIcon(path)
            if (icon == null) {
                AppLogger.logger.w(tag = TAG) { "读不到 APK 图标，放弃弹窗: $path" }
                return null
            }

            val basic = runCatching { loadApkArchiveBasicInfo(path) }.getOrNull()
            val parsed = runCatching { parseApkMeta(file) }
            parsed.onFailure { e ->
                AppLogger.logger.w(tag = TAG) {
                    "apk-parser 元数据失败（已有图标，仍弹窗）: $path\n" +
                        "${e::class.simpleName}: ${e.message}\n" +
                        e.stackTraceToString().take(2000)
                }
            }
            val meta = parsed.getOrNull()

            val signedResult = runCatching { ApkSigner.isApkSigned(path) }
            signedResult.onFailure { e ->
                AppLogger.logger.w(tag = TAG) {
                    "签名检测失败（详情不显示签名）: $path (${e.message})"
                }
            }
            val isSigned = signedResult.getOrDefault(false)
            val signatureDetails = if (signedResult.isSuccess && isSigned) {
                runCatching { ApkSigner.getApkSignatureDetails(path) }
                    .onFailure { e ->
                        AppLogger.logger.w(tag = TAG) { "签名详情读取失败: $path (${e.message})" }
                    }
                    .getOrNull()
            } else {
                null
            }

            return ApkInfo(
                appName = meta?.appName?.takeIf { it.isNotBlank() }
                    ?: basic?.appName?.takeIf { it.isNotBlank() }
                    ?: file.name,
                packageName = meta?.packageName?.takeIf { it.isNotBlank() }
                    ?: basic?.packageName.orEmpty(),
                versionName = meta?.versionName?.takeIf { it.isNotBlank() }
                    ?: basic?.versionName.orEmpty(),
                versionCode = meta?.versionCode?.takeIf { it > 0 }
                    ?: basic?.versionCode?.takeIf { it > 0 }
                    ?: 0L,
                icon = icon,
                targetSdkVersion = meta?.targetSdkVersion?.takeIf { it > 0 }
                    ?: basic?.targetSdkVersion?.takeIf { it > 0 }
                    ?: 0,
                minSdkVersion = meta?.minSdkVersion ?: basic?.minSdkVersion,
                fileSize = file.length(),
                filePath = path,
                isSigned = isSigned,
                signatureReadable = signedResult.isSuccess,
                signatureDetails = signatureDetails
            )
        }

        /** 加载 HAP/HSP 包信息：内容校验后读取图标与基础信息，识别签名块与证书详情，复用 ApkInfoDialog 展示。 */
        fun loadHapFromFile(path: String): ApkInfo? {
            val file = File(path)
            if (!file.exists()) {
                AppLogger.logger.w(tag = TAG) { "HAP 不存在: $path" }
                return null
            }
            if (InstallerFormatVerifier.detect(path) != InstallerFormat.HAP) {
                AppLogger.logger.w(tag = TAG) { "非有效 HAP 内容，放弃弹窗: $path" }
                return null
            }
            val hap = runCatching { extractHapAppInfo(path) }
                .onFailure { e ->
                    AppLogger.logger.w(tag = TAG) { "HAP 图标/信息读取失败: $path (${e.message})" }
                }
                .getOrNull()
            val details = runCatching { HapSigner.getHapSignatureDetails(path) }
                .onFailure { e ->
                    AppLogger.logger.w(tag = TAG) { "HAP 签名详情读取失败: $path (${e.message})" }
                }
                .getOrNull()
            return ApkInfo(
                appName = hap?.appName ?: file.nameWithoutExtension,
                packageName = hap?.packageName.orEmpty(),
                versionName = hap?.versionName.orEmpty(),
                versionCode = hap?.versionCode ?: 0L,
                icon = hap?.icon,
                targetSdkVersion = 0,
                minSdkVersion = null,
                fileSize = file.length(),
                filePath = path,
                isSigned = details?.certificates?.isNotEmpty() == true,
                signatureReadable = true,
                signatureDetails = details,
                isHap = true,
            )
        }

        private data class ParsedMeta(
            val appName: String?,
            val packageName: String?,
            val versionName: String?,
            val versionCode: Long?,
            val targetSdkVersion: Int?,
            val minSdkVersion: Int?,
        )

        private fun parseApkMeta(file: File): ParsedMeta {
            return ApkFile(file).use { apkFile ->
                val meta = apkFile.apkMeta
                ParsedMeta(
                    appName = meta.label,
                    packageName = meta.packageName,
                    versionName = meta.versionName,
                    versionCode = meta.versionCode,
                    targetSdkVersion = meta.targetSdkVersion?.toIntOrNull(),
                    minSdkVersion = meta.minSdkVersion?.toIntOrNull(),
                )
            }
        }

        private const val TAG = "ApkInfo"
    }
}
