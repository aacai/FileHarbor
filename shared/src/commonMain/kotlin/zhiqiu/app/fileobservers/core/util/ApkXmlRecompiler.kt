package zhiqiu.app.fileobservers.core.util

import java.io.File
import zhiqiu.app.fileobservers.core.archive.ArchiveManager

/**
 * 把编辑后的文本 XML 回编译为二进制 XML，并写回原 APK 对应 entry。
 *
 * 流程：
 * 1. [BinaryXmlEncoder] 将文本 XML 编码为 Android 二进制 XML 字节；
 * 2. [ArchiveManager.updateZipEntries] 用二进制 XML 替换 APK 内对应 entry；
 * 3. 可选 [ApkSigner.signApk] 重新签名（应用内编辑默认推迟到退出 ZIP 视图时再签）。
 */
object ApkXmlRecompiler {

    fun recompile(
        apkPath: String,
        entryName: String,
        textXml: String,
        resign: Boolean = true,
    ): Result<Unit> = runCatching {
        val bytes = BinaryXmlEncoder.encodeXml(textXml, apkPath)
        val apk = File(apkPath)
        if (!apk.exists()) error("APK 不存在: $apkPath")

        val tmpBin = File(
            apk.parent,
            "${apk.nameWithoutExtension}_recompiled_${entryName.hashCode().toUInt()}.xml",
        )
        tmpBin.writeBytes(bytes)

        try {
            ArchiveManager.updateZipEntries(apk, mapOf(entryName to tmpBin), {}, { false })
            if (resign) {
                val signedApk = File(
                    apk.parentFile,
                    "${apk.nameWithoutExtension}_sign.${apk.extension}",
                )
                ApkSigner.signApk(
                    inputApk = apk.absolutePath,
                    outputApk = signedApk.absolutePath,
                    keystoreInfo = null,
                    v1SigningEnabled = false,
                    v2SigningEnabled = true,
                    v3SigningEnabled = true,
                )
                val backup = File(apk.parentFile, "${apk.name}.bak")
                apk.renameTo(backup)
                signedApk.renameTo(apk)
                backup.delete()
            }
        } finally {
            runCatching { tmpBin.delete() }
        }
    }
}
