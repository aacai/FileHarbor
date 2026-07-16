package zhiqiu.app.fileobservers.core.util

import java.io.File
import zhiqiu.app.fileobservers.core.archive.ArchiveManager

/**
 * 把编辑后的文本 XML 回编译为二进制 XML，并写回原 APK 对应 entry，随后用 testkey 重新签名。
 *
 * 流程：
 * 1. [BinaryXmlEncoder] 将文本 XML 编码为 Android 二进制 XML 字节；
 * 2. [ArchiveManager.updateZipEntries] 用二进制 XML 替换 APK 内对应 entry；
 * 3. [ApkSigner.signApk] 以默认 testkey 重新签名（v2/v3，无需 zipalign 对齐）。
 */
object ApkXmlRecompiler {

    fun recompile(apkPath: String, entryName: String, textXml: String): Result<Unit> = runCatching {
        val bytes = BinaryXmlEncoder.encodeXml(textXml, apkPath)
        val apk = File(apkPath)
        if (!apk.exists()) error("APK 不存在: $apkPath")

        val tmpBin = File(
            apk.parent,
            "${apk.nameWithoutExtension}_recompiled_${entryName.hashCode().toUInt()}.xml",
        )
        tmpBin.writeBytes(bytes)

        // 复制原始 APK 作为签名输入（签名输出会覆盖 apk 本身）
        val tmpIn = File(apk.parent, "${apk.nameWithoutExtension}_signin_${System.nanoTime()}.apk")
        apk.copyTo(tmpIn, overwrite = true)

        try {
            // 用二进制 XML 替换 APK 内对应 entry（原地修改 apk）
            ArchiveManager.updateZipEntries(apk, mapOf(entryName to tmpBin), {}, { false })
            // 重新签名：tmpIn -> apk
            ApkSigner.signApk(
                inputApk = tmpIn.absolutePath,
                outputApk = apk.absolutePath,
                keystoreInfo = null,
                v1SigningEnabled = false,
                v2SigningEnabled = true,
                v3SigningEnabled = true,
            )
        } finally {
            runCatching { tmpBin.delete() }
            runCatching { tmpIn.delete() }
        }
    }
}
