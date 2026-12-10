package zhiqiu.app.fileharbor.core.util

import java.io.File
import java.nio.file.Files
import java.util.zip.ZipFile
import zhiqiu.app.fileharbor.core.archive.ArchiveManager
import zhiqiu.app.fileharbor.data.ApkSignSchemeConfig
import zhiqiu.app.fileharbor.data.KeystoreInfo

object ApkXmlRecompiler {
    fun validate(apkPath: String, entryName: String, textXml: String): Result<Unit> = runCatching {
        encode(File(apkPath), entryName, textXml)
    }.map { }

    @Synchronized
    fun recompile(
        apkPath: String,
        entryName: String,
        textXml: String,
        resign: Boolean = true,
        keystore: KeystoreInfo? = null,
        scheme: ApkSignSchemeConfig = ApkSignSchemeConfig(v1Enabled = false),
    ): Result<Unit> = runCatching {
        val apk = File(apkPath).absoluteFile
        val bytes = encode(apk, entryName, textXml)
        check(!resign || scheme.hasAnyEnabled) { "至少选择一种 APK 签名方案" }

        val staging = Files.createTempDirectory(apk.parentFile.toPath(), ".recompiled-").toFile()
        try {
            val binary = File(staging, "entry.xml").apply { writeBytes(bytes) }
            val updatedApk = apk.copyTo(File(staging, "updated.apk"))
            ArchiveManager.updateZipEntries(updatedApk, mapOf(entryName to binary), {}, { false })
            ZipFile(updatedApk).use { zip ->
                val entry = zip.getEntry(entryName) ?: error("更新后的 APK 找不到条目：$entryName")
                check(zip.getInputStream(entry).use { it.readBytes() }.contentEquals(bytes)) {
                    "APK XML 写回校验失败：$entryName"
                }
            }
            val output = if (resign) {
                File(staging, "signed.apk").also { signed ->
                    ApkSigner.signApk(
                        updatedApk.path, signed.path, keystore,
                        scheme.v1Enabled, scheme.v2Enabled, scheme.v3Enabled,
                    )
                }
            } else updatedApk
            AndroidRecompileGuard.replaceFile(output.toPath(), apk.toPath())
        } finally {
            staging.deleteRecursively()
        }
    }

    private fun encode(apk: File, entryName: String, textXml: String): ByteArray {
        check(apk.isFile) { "APK 不存在：${apk.path}" }
        val original = ZipFile(apk).use { zip ->
            val entry = zip.getEntry(entryName) ?: error("APK 中找不到 XML 条目：$entryName")
            zip.getInputStream(entry).use { it.readBytes() }
        }
        return BinaryXmlEncoder.encodeXml(textXml, apk.path, original)
    }
}
