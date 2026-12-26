package zhiqiu.app.fileharbor.core.util

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.util.zip.ZipFile

/**
 * 安装包真实格式探测：只看扩展名会把重命名的普通压缩包/畸形文件交给 APK/HAP 解析器，
 * 可能触发解析异常或被构造恶意包利用。所有 APK/HAP 解析入口必须先通过本校验。
 *
 * 只做随机访问与受控读取，不落盘解压，避免 Zip Slip 与 zip bomb。
 */
enum class InstallerFormat { APK, HAP }

/** 按文件头 magic 识别出的归档容器，用于与扩展名交叉校验，防止伪装文件进入解析器。 */
enum class ArchiveContainer { ZIP, SEVEN_Z, GZIP, BZIP2, XZ, ZSTD, TAR, ISO, UNKNOWN }

object InstallerFormatVerifier {
    private const val MIN_ZIP_BYTES = 22L
    private const val MAX_FILE_BYTES = 2L * 1024 * 1024 * 1024
    private const val MAX_ENTRIES = 65535
    private const val ISO_PRIMARY_VOLUME_OFFSET = 0x8001L

    private val ZIP_LOCAL_HEADER = byteArrayOf(0x50, 0x4B, 0x03, 0x04)
    private val ZIP_EMPTY = byteArrayOf(0x50, 0x4B, 0x05, 0x06)
    private val ZIP_SPANNED = byteArrayOf(0x50, 0x4B, 0x07, 0x08)
    private val SEVEN_Z_MAGIC = byteArrayOf(0x37, 0x7A, 0xBC.toByte(), 0xAF.toByte(), 0x27, 0x1C)
    private val GZIP_MAGIC = byteArrayOf(0x1F, 0x8B.toByte())
    private val BZIP2_MAGIC = byteArrayOf(0x42, 0x5A, 0x68) // "BZh"
    private val XZ_MAGIC = byteArrayOf(0xFD.toByte(), 0x37, 0x7A, 0x58, 0x5A, 0x00)
    private val ZSTD_MAGIC = byteArrayOf(0x28, 0xB5.toByte(), 0x2F, 0xFD.toByte())
    private val ISO_MAGIC = byteArrayOf(0x43, 0x44, 0x30, 0x30, 0x31) // "CD001"
    private val TAR_USTAR_MAGIC = byteArrayOf(0x75, 0x73, 0x74, 0x61, 0x72) // "ustar" @257

    fun detect(path: String): InstallerFormat? = runCatching {
        val file = File(path)
        if (!file.isFile) return null
        val length = file.length()
        if (length < MIN_ZIP_BYTES || length > MAX_FILE_BYTES) return null
        if (!hasZipMagic(file)) return null

        ZipFile(file).use { zip ->
            if (zip.size() > MAX_ENTRIES) return null
            val entries = zip.entries()
            var hasAndroidManifest = false
            var hasHapConfig = false
            while (entries.hasMoreElements()) {
                when (entries.nextElement().name) {
                    "AndroidManifest.xml" -> hasAndroidManifest = true
                    "config.json", "module.json", "module.json5",
                    "app.json", "app.json5", "AppScope/app.json", "AppScope/app.json5",
                    -> hasHapConfig = true
                }
                if (hasAndroidManifest && hasHapConfig) return null
            }
            when {
                hasHapConfig && !hasAndroidManifest -> InstallerFormat.HAP
                hasAndroidManifest && !hasHapConfig -> InstallerFormat.APK
                else -> null
            }
        }
    }.getOrNull()

    private fun hasZipMagic(file: File): Boolean {
        RandomAccessFile(file, "r").use { raf ->
            val header = ByteArray(4)
            raf.readFully(header)
            return header.contentEquals(ZIP_LOCAL_HEADER) || header.contentEquals(ZIP_EMPTY) ||
                header.contentEquals(ZIP_SPANNED)
        }
    }

    /** 按文件头 magic 探测真实归档容器；无法识别返回 UNKNOWN。 */
    fun sniffArchiveContainer(file: File): ArchiveContainer {
        if (!file.isFile || file.length() < 4) return ArchiveContainer.UNKNOWN
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val head = ByteArray(8)
                val length = raf.length()
                raf.readFully(head, 0, minOf(head.size.toLong(), length).toInt())
                when {
                    head.startsWith(ZIP_LOCAL_HEADER) || head.startsWith(ZIP_EMPTY) ||
                        head.startsWith(ZIP_SPANNED) -> ArchiveContainer.ZIP
                    head.startsWith(SEVEN_Z_MAGIC) -> ArchiveContainer.SEVEN_Z
                    head.startsWith(GZIP_MAGIC) -> ArchiveContainer.GZIP
                    head.startsWith(BZIP2_MAGIC) -> ArchiveContainer.BZIP2
                    head.startsWith(XZ_MAGIC) -> ArchiveContainer.XZ
                    head.startsWith(ZSTD_MAGIC) -> ArchiveContainer.ZSTD
                    isTarHeader(raf) -> ArchiveContainer.TAR
                    isIsoHeader(raf, length) -> ArchiveContainer.ISO
                    else -> ArchiveContainer.UNKNOWN
                }
            }
        }.getOrDefault(ArchiveContainer.UNKNOWN)
    }

    /**
     * 校验归档内容 magic 与扩展名期望一致，不一致时抛 [IOException] 拒绝进入解析器。
     * 注意：TAR 为纯文本头（无统一魔数），允许 UNKNOWN 由 tar 解析器自身校验；
     * 其余容器必须命中对应 magic，避免任意文件重命名后缀后被当作压缩包处理。
     */
    fun verifyArchiveContent(file: File, expected: ArchiveContainer) {
        val actual = sniffArchiveContainer(file)
        val matches = actual == expected ||
            (expected == ArchiveContainer.TAR && actual == ArchiveContainer.UNKNOWN)
        if (!matches) {
            throw IOException("文件内容与扩展名不符，不是有效的压缩包（期望 $expected，实际 $actual）")
        }
    }

    private fun ByteArray.startsWith(prefix: ByteArray): Boolean {
        if (size < prefix.size) return false
        for (i in prefix.indices) if (this[i] != prefix[i]) return false
        return true
    }

    private fun isTarHeader(raf: RandomAccessFile): Boolean {
        if (raf.length() < 512) return false
        raf.seek(257)
        val magic = ByteArray(5)
        raf.readFully(magic)
        return magic.contentEquals(TAR_USTAR_MAGIC)
    }

    private fun isIsoHeader(raf: RandomAccessFile, length: Long): Boolean {
        if (length <= ISO_PRIMARY_VOLUME_OFFSET + 5) return false
        raf.seek(ISO_PRIMARY_VOLUME_OFFSET)
        val magic = ByteArray(5)
        raf.readFully(magic)
        return magic.contentEquals(ISO_MAGIC)
    }

    /** 受控读取单个 ZIP 条目，超过上限直接拒绝，防止 zip bomb。 */
    fun readEntry(zip: ZipFile, name: String, maxBytes: Int): ByteArray? {
        val entry = zip.getEntry(name) ?: return null
        if (entry.size < 0 || entry.size > maxBytes) return null
        return zip.getInputStream(entry).use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                if (out.size() + n > maxBytes) return null
                out.write(buffer, 0, n)
            }
            out.toByteArray()
        }
    }
}
