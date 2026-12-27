package zhiqiu.app.fileharbor.core.archive
import zhiqiu.app.fileharbor.currentTimeMillis

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.CompressionMethod
import net.lingala.zip4j.model.enums.EncryptionMethod
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.archivers.sevenz.SevenZMethod
import org.apache.commons.compress.archivers.sevenz.SevenZMethodConfiguration
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry as CommonsZipEntry
import org.apache.commons.compress.archivers.zip.ZipFile as CommonsZipFile
import org.apache.commons.compress.archivers.zip.ZipMethod as CommonsZipMethod
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorOutputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorOutputStream
import org.apache.commons.compress.compressors.zstandard.ZstdCompressorInputStream
import org.apache.commons.compress.compressors.zstandard.ZstdCompressorOutputStream
import org.tukaani.xz.LZMA2Options
import zhiqiu.app.fileharbor.core.util.ArchiveContainer
import zhiqiu.app.fileharbor.core.util.FileTypeUtils
import zhiqiu.app.fileharbor.core.util.InstallerFormatVerifier
import zhiqiu.app.fileharbor.domain.model.FileInfo
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.channels.FileChannel
import java.nio.channels.SeekableByteChannel
import java.util.zip.CRC32

enum class ArchiveFormat(val ext: String) {
    ZIP("zip"),
    SEVEN_Z("7z"),
    TAR("tar"),
    TAR_GZ("tar.gz"),
    TAR_BZ2("tar.bz2"),
    TAR_XZ("tar.xz"),
    TAR_ZST("tar.zst")
}

/** ZIP 实际可用的压缩方式（zip4j 仅支持 STORE/DEFLATE，ZSTD 走 commons-compress 手写封装） */
enum class ZipCompressionMethod {
    ZSTD,      // Zstandard：速度与压缩比均衡，7-Zip 21.7+ 可解压
    DEFLATE,   // 标准 ZIP 算法，兼容性最好
    STORE      // 仅存储不压缩
}

/** 7z 实际可用的压缩方式（commons-compress 不支持写入 ZSTD 的 7z） */
enum class SevenZCompressionMethod {
    LZMA2,
    LZMA,
    DEFLATE,
    BZIP2,
    STORE
}

enum class CompressionLevel {
    FASTEST,
    FAST,
    NORMAL,
    MAXIMUM,
    ULTRA
}

/** 分卷模式：不分卷 / 按每卷大小 / 按卷数 */
enum class SplitMode {
    NONE,
    BY_SIZE,
    BY_COUNT
}

data class ArchiveCreateOptions(
    val outputName: String,
    val format: ArchiveFormat = ArchiveFormat.ZIP,
    val zipMethod: ZipCompressionMethod = ZipCompressionMethod.ZSTD,
    val sevenZMethod: SevenZCompressionMethod = SevenZCompressionMethod.LZMA2,
    val compressionLevel: CompressionLevel = CompressionLevel.NORMAL,
    val password: String? = null,
    val splitArchive: Boolean = false,
    val splitSizeBytes: Long = ArchiveManager.DEFAULT_SPLIT_SIZE_BYTES,
    val splitMode: SplitMode = SplitMode.BY_SIZE,
    val splitCount: Int = 0
)

data class ArchiveEntryInfo(
    val name: String,
    val path: String,
    val size: Long,
    val lastModified: Long,
    val isDirectory: Boolean
)

    object ArchiveManager {
    private const val IO_BUFFER_SIZE = 64 * 1024
    private val IO_BUFFER = ByteArray(IO_BUFFER_SIZE)

    /**
     * 进度上报节流：避免逐文件/逐 entry 频繁更新 StateFlow 触发 UI 重组风暴。
     * 起点(<=0)与终点(>=100)必定上报，中间按时间间隔合并。
     */
    private fun makeProgressEmitter(onProgress: (Int) -> Unit, intervalMs: Long = 50): (Int) -> Unit {
        var lastEmit = 0L
        return { value ->
            val now = currentTimeMillis()
            if (value >= 100 || value <= 0 || now - lastEmit >= intervalMs) {
                lastEmit = now
                onProgress(value)
            }
        }
    }

    const val DEFAULT_SPLIT_SIZE_BYTES = 100L * 1024L * 1024L
    const val MIN_SPLIT_SIZE_BYTES = 64L * 1024L
    const val MAX_SPLIT_COUNT = 999

    private val MIME_TYPE_MAP = mapOf(
        "txt" to "text/plain",
        "html" to "text/html",
        "htm" to "text/html",
        "css" to "text/css",
        "js" to "application/javascript",
        "json" to "application/json",
        "xml" to "application/xml",
        "pdf" to "application/pdf",
        "zip" to "application/zip",
        "gz" to "application/gzip",
        "tar" to "application/x-tar",
        "7z" to "application/x-7z-compressed",
        "rar" to "application/x-rar-compressed",
        "iso" to "application/x-iso9660-image",
        "jar" to "application/java-archive",
        "apk" to "application/vnd.android.package-archive",
        "dex" to "application/x-dex",
        "so" to "application/x-sharedlib",
        "png" to "image/png",
        "jpg" to "image/jpeg",
        "jpeg" to "image/jpeg",
        "gif" to "image/gif",
        "bmp" to "image/bmp",
        "webp" to "image/webp",
        "svg" to "image/svg+xml",
        "ico" to "image/x-icon",
        "mp3" to "audio/mpeg",
        "wav" to "audio/wav",
        "ogg" to "audio/ogg",
        "flac" to "audio/flac",
        "aac" to "audio/aac",
        "mp4" to "video/mp4",
        "avi" to "video/x-msvideo",
        "mkv" to "video/x-matroska",
        "kt" to "text/x-kotlin",
        "java" to "text/x-java-source",
        "py" to "text/x-python",
        "c" to "text/x-c",
        "cpp" to "text/x-c++",
        "h" to "text/x-c",
        "sh" to "application/x-shellscript",
        "md" to "text/markdown",
        "yml" to "application/x-yaml",
        "yaml" to "application/x-yaml",
        "toml" to "application/toml",
        "properties" to "text/x-java-properties",
        "smali" to "text/x-smali",
        "arsc" to "application/x-arsc"
    )

    private fun resolveMimeType(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return MIME_TYPE_MAP[ext] ?: "application/octet-stream"
    }

    fun isArchiveFile(file: File): Boolean = FileTypeUtils.isArchiveFile(file)

    fun isPreviewableArchive(file: File): Boolean = FileTypeUtils.isPreviewableArchive(file)

    /**
     * 将分卷/分片路径解析为可打开的压缩包主文件。
     * 例如 `.z01` → 同目录下的 `.zip`，`.7z.002` → `.7z.001`。
     */
    fun resolvePreviewArchiveFile(file: File): File {
        if (!file.isFile) return file
        val lower = file.name.lowercase()
        val parent = file.parentFile ?: return file

        // 数字分卷（name.zip.001 / name.7z.001）：合并所有分片为完整文件后再读取（FR-052）
        if (lower.matches(Regex(""".*\.\d{3}$"""))) {
            val baseName = file.nameWithoutExtension
            val bl = baseName.lowercase()
            if (bl.endsWith(".zip") || bl.endsWith(".7z")) {
                val lastExt = bl.substringAfterLast('.')
                val baseNoExt = baseName.substringBeforeLast('.')
                val merged = File(parent, ".$baseNoExt.merged.$lastExt")
                if (mergeNumericSplitParts(parent, baseName, merged)) return merged
            }
            return file
        }

        if (lower.matches(Regex(""".*\.z\d{2,}$"""))) {
            val mainZip = File(parent, "${file.nameWithoutExtension}.zip")
            if (mainZip.isFile) return mainZip
        }

        if (FileTypeUtils.isSplitArchivePart(file.name)) {
            val lastDot = lower.lastIndexOf('.')
            if (lastDot > 0) {
                val lastExt = lower.substring(lastDot + 1)
                if (lastExt.matches(Regex("""\d{3}""")) && lastExt != "001") {
                    val firstPart = File(parent, "${file.nameWithoutExtension}.001")
                    if (firstPart.isFile) return firstPart
                }
            }
        }

        return file
    }

    /**
     * 将同一目录下 `baseName.001`/`.002`/… 数字分卷按序号顺序合并为 [merged]。
     * 若 [merged] 已存在且大小等于各分片之和，则直接复用（避免重复合并）。
     * 返回 true 表示 [merged] 可用。
     */
    private fun mergeNumericSplitParts(parent: File, baseName: String, merged: File): Boolean {
        val escaped = baseName.replace(".", "\\.")
        val pattern = Regex("$escaped\\.(\\d{3})$", RegexOption.IGNORE_CASE)
        val parts = parent.listFiles { _, name -> pattern.matches(name) }
            ?.sortedBy { it.name.takeLast(3).toInt() }
            ?: return false
        if (parts.isEmpty()) return false

        val totalSize = parts.sumOf { it.length() }
        if (merged.isFile && merged.length() == totalSize) return true

        merged.delete()
        FileOutputStream(merged).buffered().use { out ->
            for (part in parts) {
                FileInputStream(part).buffered().use { `in` ->
                    var n: Int
                    while (`in`.read(IO_BUFFER).also { n = it } != -1) {
                        out.write(IO_BUFFER, 0, n)
                    }
                }
            }
        }
        return merged.isFile
    }

    private enum class ArchiveKind {
        ZIP, SEVEN_Z, TAR, TAR_GZ, TAR_BZ2, TAR_XZ, TAR_ZST, ISO
    }

    private fun detectArchiveKind(name: String): ArchiveKind {
        val lower = name.lowercase()
        val normalized = if (lower.matches(Regex(""".*\.\d{3}$"""))) {
            lower.substringBeforeLast('.')
        } else {
            lower
        }
        return when {
            normalized.endsWith(".7z") -> ArchiveKind.SEVEN_Z
            normalized.endsWith(".iso") -> ArchiveKind.ISO
            normalized.endsWith(".tar.gz") || normalized.endsWith(".tgz") -> ArchiveKind.TAR_GZ
            normalized.endsWith(".tar.bz2") || normalized.endsWith(".tbz2") -> ArchiveKind.TAR_BZ2
            normalized.endsWith(".tar.xz") || normalized.endsWith(".txz") -> ArchiveKind.TAR_XZ
            normalized.endsWith(".tar.zst") -> ArchiveKind.TAR_ZST
            normalized.endsWith(".tar") -> ArchiveKind.TAR
            else -> ArchiveKind.ZIP
        }
    }

    /** 解析分卷并做内容 magic 校验：防止任意文件改后缀后被当作压缩包解析。 */
    private fun resolveAndVerify(archiveFile: File): Pair<File, ArchiveKind> {
        val resolved = resolvePreviewArchiveFile(archiveFile)
        val kind = detectArchiveKind(resolved.name)
        val expected = when (kind) {
            ArchiveKind.ZIP -> ArchiveContainer.ZIP
            ArchiveKind.SEVEN_Z -> ArchiveContainer.SEVEN_Z
            ArchiveKind.ISO -> ArchiveContainer.ISO
            ArchiveKind.TAR -> ArchiveContainer.TAR
            ArchiveKind.TAR_GZ -> ArchiveContainer.GZIP
            ArchiveKind.TAR_BZ2 -> ArchiveContainer.BZIP2
            ArchiveKind.TAR_XZ -> ArchiveContainer.XZ
            ArchiveKind.TAR_ZST -> ArchiveContainer.ZSTD
        }
        InstallerFormatVerifier.verifyArchiveContent(resolved, expected)
        return resolved to kind
    }

    fun isPasswordRequiredError(error: Throwable): Boolean {
        val msg = generateSequence(error) { it.cause }
            .mapNotNull { it.message?.lowercase() }
            .joinToString(" ")
        if (msg.isBlank()) return false
        return msg.contains("password") ||
            msg.contains("encrypted") ||
            msg.contains("wrong") ||
            msg.contains("decrypt")
    }

    fun isZipWritableArchive(file: File): Boolean = FileTypeUtils.isZipWritableArchive(file)

    /** 将文件/目录追加写入 zip 系压缩包（不删除源文件） */
    fun addFilesToArchive(archiveFile: File, sources: List<File>) {
        require(isZipWritableArchive(archiveFile)) { "不支持的压缩包格式：${archiveFile.name}" }
        require(sources.isNotEmpty()) { "没有可添加的文件" }
        InstallerFormatVerifier.verifyArchiveContent(archiveFile, ArchiveContainer.ZIP)
        if (zipNeedsCommonsFallback(archiveFile)) {
            throw IOException("该压缩包使用了 ZSTD 等压缩方式，暂不支持直接追加文件")
        }

        openZipFile(archiveFile, password = null).use { zipFile ->
            val params = ZipParameters().apply {
                compressionMethod = CompressionMethod.DEFLATE
            }
            sources.forEach { source ->
                if (source.isDirectory) {
                    zipFile.addFolder(source, params)
                } else {
                    zipFile.addFile(source, params)
                }
            }
        }
    }

    fun isSplitZipPart(file: File): Boolean = FileTypeUtils.isSplitArchivePart(file.name)

    fun isSplitZipSet(files: List<File>): Boolean {
        if (files.isEmpty()) return false
        val zipFiles = files.filter { isArchiveFile(it) }
        val splitParts = files.filter { isSplitZipPart(it) }
        if (zipFiles.size != 1 || splitParts.isEmpty()) return false

        val baseName = zipFiles.first().nameWithoutExtension
        val parent = zipFiles.first().parentFile?.absolutePath
        return splitParts.all {
            it.parentFile?.absolutePath == parent && it.nameWithoutExtension == baseName
        }
    }

    fun archiveDisplayPath(archivePath: String, innerPath: String): String {
        return if (innerPath.isBlank()) archivePath else "$archivePath/$innerPath"
    }

    suspend fun listZipEntries(
        archiveFile: File,
        innerPath: String = "",
        password: String? = null
    ): List<FileInfo> = withContext(Dispatchers.IO) {
        val (resolved, kind) = resolveAndVerify(archiveFile)
        when (kind) {
            ArchiveKind.SEVEN_Z -> listSevenZEntries(resolved, innerPath, password)
            ArchiveKind.ISO -> listIsoEntries(resolved, innerPath)
            ArchiveKind.TAR, ArchiveKind.TAR_GZ, ArchiveKind.TAR_BZ2,
            ArchiveKind.TAR_XZ, ArchiveKind.TAR_ZST -> listTarEntries(resolved, innerPath)
            ArchiveKind.ZIP -> if (zipNeedsCommonsFallback(resolved)) {
                listZipCommons(resolved, innerPath)
            } else {
                listZip4jEntries(resolved, innerPath, password)
            }
        }
    }

    private fun listZip4jEntries(
        archiveFile: File, innerPath: String, password: String?
    ): List<FileInfo> {
        val normalizedInnerPath = innerPath.trim('/').let { if (it.isBlank()) "" else "$it/" }
        val children = linkedMapOf<String, ArchiveEntryInfo>()

        openZipFile(archiveFile, password).use { zipFile ->
            zipFile.fileHeaders.forEach { header ->
                val entryName = header.fileName.trimStart('/')
                if (!entryName.startsWith(normalizedInnerPath) || entryName == normalizedInnerPath) return@forEach

                val remainder = entryName.removePrefix(normalizedInnerPath)
                val childName = remainder.substringBefore('/').ifBlank { return@forEach }
                val childPath = normalizedInnerPath + childName
                val isDirectory = remainder.contains('/') || header.isDirectory

                children[childPath] = ArchiveEntryInfo(
                    name = childName,
                    path = childPath,
                    size = if (isDirectory) 0L else header.uncompressedSize,
                    lastModified = header.lastModifiedTimeEpoch,
                    isDirectory = isDirectory
                )
            }
        }

        return children.values.map { entry ->
            FileInfo(
                name = entry.name,
                path = entry.path,
                size = entry.size,
                lastModified = entry.lastModified,
                isDirectory = entry.isDirectory,
                mimeType = if (entry.isDirectory) "inode/directory" else resolveMimeType(entry.name)
            )
        }
    }

    private fun listZipCommons(archiveFile: File, innerPath: String): List<FileInfo> {
        val normalizedInnerPath = innerPath.trim('/').let { if (it.isBlank()) "" else "$it/" }
        val children = linkedMapOf<String, ArchiveEntryInfo>()

        CommonsZipFile(archiveFile).use { zf ->
            val en = zf.entries
            while (en.hasMoreElements()) {
                val entry = en.nextElement()
                val entryName = entry.name.trimStart('/')
                if (!entryName.startsWith(normalizedInnerPath) || entryName == normalizedInnerPath) continue

                val remainder = entryName.removePrefix(normalizedInnerPath)
                val childName = remainder.substringBefore('/').ifBlank { continue }
                val childPath = normalizedInnerPath + childName
                val isDirectory = remainder.contains('/') || entry.isDirectory

                children[childPath] = ArchiveEntryInfo(
                    name = childName,
                    path = childPath,
                    size = if (isDirectory) 0L else entry.size.coerceAtLeast(0),
                    lastModified = entry.lastModifiedDate?.time ?: 0L,
                    isDirectory = isDirectory
                )
            }
        }

        return children.values.map { entry ->
            FileInfo(
                name = entry.name,
                path = entry.path,
                size = entry.size,
                lastModified = entry.lastModified,
                isDirectory = entry.isDirectory,
                mimeType = if (entry.isDirectory) "inode/directory" else resolveMimeType(entry.name)
            )
        }
    }

    private fun listTarEntries(archiveFile: File, innerPath: String): List<FileInfo> {
        val normalizedInnerPath = innerPath.trim('/').let { if (it.isBlank()) "" else "$it/" }
        val children = linkedMapOf<String, ArchiveEntryInfo>()

        openTarInputStream(archiveFile).use { tarIn ->
            var entry = tarIn.nextEntry
            while (entry != null) {
                val entryName = entry.name.trimStart('/')
                if (entryName.startsWith(normalizedInnerPath) && entryName != normalizedInnerPath) {
                    val remainder = entryName.removePrefix(normalizedInnerPath)
                    val childName = remainder.substringBefore('/').ifBlank { null }
                    if (childName != null) {
                        val childPath = normalizedInnerPath + childName
                        val isDirectory = remainder.contains('/') || entry.isDirectory
                        children[childPath] = ArchiveEntryInfo(
                            name = childName,
                            path = childPath,
                            size = if (isDirectory) 0L else entry.size,
                            lastModified = entry.lastModifiedDate?.time ?: 0L,
                            isDirectory = isDirectory
                        )
                    }
                }
                entry = tarIn.nextEntry
            }
        }

        return children.values.map { entry ->
            FileInfo(
                name = entry.name,
                path = entry.path,
                size = entry.size,
                lastModified = entry.lastModified,
                isDirectory = entry.isDirectory,
                mimeType = if (entry.isDirectory) "inode/directory" else resolveMimeType(entry.name)
            )
        }
    }

    private fun openTarInputStream(archiveFile: File): TarArchiveInputStream {
        val buffered = BufferedInputStream(FileInputStream(archiveFile))
        val lower = archiveFile.name.lowercase()
        val compressed = when {
            lower.endsWith(".tar.gz") || lower.endsWith(".tgz") ->
                GzipCompressorInputStream(buffered)
            lower.endsWith(".tar.bz2") || lower.endsWith(".tbz2") ->
                BZip2CompressorInputStream(buffered)
            lower.endsWith(".tar.xz") || lower.endsWith(".txz") ->
                XZCompressorInputStream(buffered)
            lower.endsWith(".tar.zst") ->
                ZstdCompressorInputStream(buffered)
            else -> buffered
        }
        return TarArchiveInputStream(compressed)
    }

    private fun listSevenZEntries(
        archiveFile: File, innerPath: String, password: String?
    ): List<FileInfo> {
        val normalizedInnerPath = innerPath.trim('/').let { if (it.isBlank()) "" else "$it/" }
        val children = linkedMapOf<String, ArchiveEntryInfo>()

        openSeekableChannel(archiveFile, readOnly = true).use { channel ->
            buildSevenZ(channel, password).use { szFile ->
                szFile.entries.forEach { entry ->
                    val entryName = entry.name.trimStart('/')
                    if (!entryName.startsWith(normalizedInnerPath) || entryName == normalizedInnerPath) return@forEach

                    val remainder = entryName.removePrefix(normalizedInnerPath)
                    val childName = remainder.substringBefore('/').ifBlank { return@forEach }
                    val childPath = normalizedInnerPath + childName
                    val isDirectory = remainder.contains('/') || entry.isDirectory

                    children[childPath] = ArchiveEntryInfo(
                        name = childName,
                        path = childPath,
                        size = if (isDirectory) 0L else entry.size,
                        lastModified = entry.lastModifiedDate?.time ?: 0L,
                        isDirectory = isDirectory
                    )
                }
            }
        }

        return children.values.map { entry ->
            FileInfo(
                name = entry.name,
                path = entry.path,
                size = entry.size,
                lastModified = entry.lastModified,
                isDirectory = entry.isDirectory,
                mimeType = if (entry.isDirectory) "inode/directory" else resolveMimeType(entry.name)
            )
        }
    }

    private fun listIsoEntries(archiveFile: File, innerPath: String): List<FileInfo> {
        return Iso9660Archive.listChildren(archiveFile, innerPath).map { entry ->
            FileInfo(
                name = entry.name,
                path = entry.path,
                size = entry.size,
                lastModified = entry.lastModified,
                isDirectory = entry.isDirectory,
                mimeType = if (entry.isDirectory) "inode/directory" else resolveMimeType(entry.name)
            )
        }
    }

    suspend fun createArchive(
        sources: List<File>,
        outputDirectory: File,
        options: ArchiveCreateOptions,
        onProgress: (Int) -> Unit,
        shouldCancel: () -> Boolean
    ): File = withContext(Dispatchers.IO) {
        require(sources.isNotEmpty()) { "没有可压缩的文件" }
        outputDirectory.mkdirs()

        if (options.splitArchive &&
            (options.format == ArchiveFormat.ZIP || options.format == ArchiveFormat.SEVEN_Z)
        ) {
            return@withContext createSplitArchive(sources, outputDirectory, options, onProgress, shouldCancel)
        }

        when (options.format) {
            ArchiveFormat.ZIP -> createZipArchive(sources, outputDirectory, options, onProgress, shouldCancel)
            ArchiveFormat.SEVEN_Z -> createSevenZArchive(sources, outputDirectory, options, onProgress, shouldCancel)
            ArchiveFormat.TAR -> createTarArchive(sources, outputDirectory, options, onProgress, shouldCancel, compress = null)
            ArchiveFormat.TAR_GZ -> createTarArchive(sources, outputDirectory, options, onProgress, shouldCancel, compress = "gz")
            ArchiveFormat.TAR_BZ2 -> createTarArchive(sources, outputDirectory, options, onProgress, shouldCancel, compress = "bz2")
            ArchiveFormat.TAR_XZ -> createTarArchive(sources, outputDirectory, options, onProgress, shouldCancel, compress = "xz")
            ArchiveFormat.TAR_ZST -> createTarArchive(sources, outputDirectory, options, onProgress, shouldCancel, compress = "zst")
        }
    }

    private fun createZipArchiveToFile(
        sources: List<File>,
        outputFile: File,
        options: ArchiveCreateOptions,
        onProgress: (Int) -> Unit,
        shouldCancel: () -> Boolean
    ): File {
        if (outputFile.exists()) outputFile.delete()

        // ZSTD 仅在无密码且未超手写封装的 32 位/条目数上限时可用（越界则回退 zip4j DEFLATE）
        val zstdFiles = sources.flatMap { collectFiles(it) }
        val useZstd = options.zipMethod == ZipCompressionMethod.ZSTD &&
            options.password.isNullOrBlank() &&
            zstdFiles.none { it.file.isFile && it.file.length() >= ZSTD_ZIP_MAX_FILE_BYTES } &&
            zstdFiles.filter { it.file.isFile }.sumOf { it.file.length() } < ZIP32_MAX_TOTAL_BYTES &&
            zstdFiles.size <= ZIP32_MAX_ENTRIES
        if (useZstd) {
            return createZstdZipToFile(sources, outputFile, options, onProgress, shouldCancel)
        }

        val zipFile = if (options.password.isNullOrBlank()) {
            ZipFile(outputFile)
        } else {
            ZipFile(outputFile, options.password.toCharArray())
        }

        sources.forEachIndexed { index, source ->
            check(!shouldCancel()) { "任务已取消" }
            val parameters = buildZipParameters(options)
            if (source.isDirectory) {
                zipFile.addFolder(source, parameters)
            } else {
                zipFile.addFile(source, parameters)
            }
            onProgress(((index + 1) * 100) / sources.size)
        }

        return outputFile
    }

    private fun createZipArchive(
        sources: List<File>,
        outputDirectory: File,
        options: ArchiveCreateOptions,
        onProgress: (Int) -> Unit,
        shouldCancel: () -> Boolean
    ): File {
        val outputFile = File(outputDirectory, options.outputName.ensureExtension("zip"))
        return createZipArchiveToFile(sources, outputFile, options, onProgress, shouldCancel)
    }

    // ---------- ZSTD 压缩的 ZIP（zip4j 不支持写 ZSTD，此处手写 ZIP 封装） ----------

    /** ZSTD 写入 zip 的单文件上限：zip 各长度字段为 32 位，超过 2GB 回退 DEFLATE */
    private const val ZSTD_ZIP_MAX_FILE_BYTES = 2L * 1024L * 1024L * 1024L
    /** 手写封装不实现 Zip64：压缩后总大小超过 32 位上限时回退 DEFLATE */
    private const val ZIP32_MAX_TOTAL_BYTES = Int.MAX_VALUE.toLong()
    /** 中央目录/结尾记录条目数为 16 位：超过 65535 个条目时回退 DEFLATE */
    private const val ZIP32_MAX_ENTRIES = 65535
    private const val ZIP_METHOD_STORED = 0
    private const val ZIP_METHOD_DEFLATED = 8
    private const val ZIP_METHOD_ZSTD = 93
    private const val ZIP_FLAG_DATA_DESCRIPTOR = 0x08
    /** UTF-8 文件名编码标志（语言编码位），保证中文/多字节文件名被正确解析 */
    private const val ZIP_FLAG_UTF8 = 0x0800
    private const val ZIP_VERSION_ZSTD = 63

    private data class ZstdZipEntry(
        val name: ByteArray,
        val method: Int,
        val crc: Int,
        val compSize: Long,
        val rawSize: Long,
        val localOffset: Long,
        val version: Int,
        val isDir: Boolean
    )

    private fun createZstdZipToFile(
        sources: List<File>,
        outputFile: File,
        options: ArchiveCreateOptions,
        onProgress: (Int) -> Unit,
        shouldCancel: () -> Boolean
    ): File {
        val allFiles = sources.flatMap { collectFiles(it) }
        val total = allFiles.size
        val emit = makeProgressEmitter(onProgress)
        val level = when (options.compressionLevel) {
            CompressionLevel.FASTEST -> 1
            CompressionLevel.FAST -> 3
            CompressionLevel.NORMAL -> 5
            CompressionLevel.MAXIMUM -> 9
            CompressionLevel.ULTRA -> 19
        }
        val entries = mutableListOf<ZstdZipEntry>()
        var offset = 0L

        FileOutputStream(outputFile).buffered().use { out ->
            allFiles.forEachIndexed { index, fileInfo ->
                check(!shouldCancel()) { "任务已取消" }
                val isDir = !fileInfo.file.isFile
                val method = if (isDir) ZIP_METHOD_STORED else ZIP_METHOD_ZSTD
                val version = if (isDir) 20 else ZIP_VERSION_ZSTD
                val nameBytes = (if (isDir) fileInfo.entryPath.trimEnd('/') + "/" else fileInfo.entryPath).toByteArray()
                val localOffset = offset

                // local file header（数据描述符模式，长度未知时写 0）
                writeLeInt(out, 0x04034b50)
                writeLeShort(out, version)
                writeLeShort(out, (if (isDir) 0 else ZIP_FLAG_DATA_DESCRIPTOR) or ZIP_FLAG_UTF8)
                writeLeShort(out, method)
                writeLeShort(out, 0)
                writeLeShort(out, 0)
                writeLeInt(out, 0)
                writeLeInt(out, 0)
                writeLeInt(out, 0)
                writeLeShort(out, nameBytes.size)
                writeLeShort(out, 0)
                out.write(nameBytes)
                offset += 30L + nameBytes.size

                if (isDir) {
                    entries += ZstdZipEntry(nameBytes, method, 0, 0, 0, localOffset, version, true)
                } else {
                    val crc = CRC32()
                    var rawSize = 0L
                    val rawSink = object : OutputStream() {
                        override fun write(b: Int) {
                            crc.update(b); rawSize++
                        }
                        override fun write(b: ByteArray, off: Int, len: Int) {
                            crc.update(b, off, len); rawSize += len
                        }
                    }
                    var compSize = 0L
                    val compSink = object : OutputStream() {
                        override fun write(b: Int) {
                            out.write(b); compSize++
                        }
                        override fun write(b: ByteArray, off: Int, len: Int) {
                            out.write(b, off, len); compSize += len
                        }
                    }
                    ZstdCompressorOutputStream(compSink, level).use { zos ->
                        FileInputStream(fileInfo.file).use { fis ->
                            val buf = ByteArray(IO_BUFFER_SIZE)
                            var n: Int
                            while (fis.read(buf).also { n = it } != -1) {
                                check(!shouldCancel()) { "任务已取消" }
                                zos.write(buf, 0, n)
                                rawSink.write(buf, 0, n)
                            }
                        }
                    }
                    offset += compSize
                    // data descriptor
                    writeLeInt(out, 0x08074b50)
                    writeLeInt(out, crc.value.toInt())
                    writeLeInt(out, compSize.toInt())
                    writeLeInt(out, rawSize.toInt())
                    offset += 16
                    entries += ZstdZipEntry(nameBytes, method, crc.value.toInt(), compSize, rawSize, localOffset, version, false)
                }
                emit((index + 1) * 100 / total)
            }

            // central directory
            val cdOffset = offset
            entries.forEach { e ->
                writeLeInt(out, 0x02014b50)
                writeLeShort(out, e.version)
                writeLeShort(out, e.version)
                writeLeShort(out, (if (e.isDir) 0 else ZIP_FLAG_DATA_DESCRIPTOR) or ZIP_FLAG_UTF8)
                writeLeShort(out, e.method)
                writeLeShort(out, 0)
                writeLeShort(out, 0)
                writeLeInt(out, e.crc)
                writeLeInt(out, e.compSize.toInt())
                writeLeInt(out, e.rawSize.toInt())
                writeLeShort(out, e.name.size)
                writeLeShort(out, 0)
                writeLeShort(out, 0)
                writeLeShort(out, 0)
                writeLeShort(out, 0)
                writeLeInt(out, 0)
                writeLeInt(out, e.localOffset.toInt())
                out.write(e.name)
            }
            val cdSize = entries.sumOf { 46 + it.name.size }

            // end of central directory
            writeLeInt(out, 0x06054b50)
            writeLeShort(out, 0)
            writeLeShort(out, 0)
            writeLeShort(out, entries.size)
            writeLeShort(out, entries.size)
            writeLeInt(out, cdSize)
            writeLeInt(out, cdOffset.toInt())
            writeLeShort(out, 0)
        }

        emit(100)
        return outputFile
    }

    /**
     * 判断 zip 是否含 zip4j 无法处理的压缩方式（ZSTD/BZIP2/DEFLATE64/LZMA 等）。
     * 若含则读取路径需走 commons-compress 回退。
     */
    fun zipNeedsCommonsFallback(archiveFile: File): Boolean {
        return try {
            CommonsZipFile(archiveFile).use { zf ->
                val en = zf.entries
                while (en.hasMoreElements()) {
                    val e = en.nextElement()
                    when (e.method) {
                        ZIP_METHOD_STORED, ZIP_METHOD_DEFLATED -> Unit
                        // AES 加密条目（底层 DEFLATE）：zip4j 可解，commons 无法解密 → 保持 zip4j 路径
                        99 -> return false
                        else -> return true
                    }
                }
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun createSevenZArchiveToFile(
        sources: List<File>,
        outputFile: File,
        options: ArchiveCreateOptions,
        onProgress: (Int) -> Unit,
        shouldCancel: () -> Boolean
    ): File {
        if (outputFile.exists()) outputFile.delete()

        val allFiles = sources.flatMap { collectFiles(it) }
        val total = allFiles.size

        val emit = makeProgressEmitter(onProgress)
        openSeekableChannel(outputFile).use { channel ->
            // 密码必须在构造函数传入（SevenZOutputFile 没有 setPassword）；
            // 之前用单参构造导致勾了「加密」仍写出明文 7z。
            val sevenZPassword = options.password?.takeIf { it.isNotBlank() }?.toCharArray()
            SevenZOutputFile(channel, sevenZPassword).apply {
                val level = when (options.compressionLevel) {
                    CompressionLevel.FASTEST -> 1
                    CompressionLevel.FAST -> 3
                    CompressionLevel.NORMAL -> 5
                    CompressionLevel.MAXIMUM -> 7
                    CompressionLevel.ULTRA -> 9
                }
                // SevenZMethodConfiguration 的 options 语义随方法而变：
                // - LZMA2 的 Number 是字典「字节数」（最小 4 KiB），不是压缩级别，
                //   要表达级别必须传 LZMA2Options(preset)；
                // - DEFLATE/BZIP2 的 Number 才是 1..9 的级别/块大小；
                // - COPY/LZMA 不接受 options，必须用单参构造。
                setContentMethods(
                    listOf(
                        when (options.sevenZMethod) {
                            SevenZCompressionMethod.STORE -> SevenZMethodConfiguration(SevenZMethod.COPY)
                            SevenZCompressionMethod.LZMA -> SevenZMethodConfiguration(SevenZMethod.LZMA)
                            SevenZCompressionMethod.LZMA2 -> SevenZMethodConfiguration(
                                SevenZMethod.LZMA2,
                                LZMA2Options(level),
                            )
                            SevenZCompressionMethod.DEFLATE -> SevenZMethodConfiguration(SevenZMethod.DEFLATE, level)
                            SevenZCompressionMethod.BZIP2 -> SevenZMethodConfiguration(SevenZMethod.BZIP2, level)
                        }
                    )
                )
            }.use { sz ->
                allFiles.forEachIndexed { index, fileInfo ->
                    check(!shouldCancel()) { "任务已取消" }
                    val entry = sz.createArchiveEntry(fileInfo.file, fileInfo.entryPath)
                    sz.putArchiveEntry(entry)
                    if (fileInfo.file.isFile) {
                        FileInputStream(fileInfo.file).use { fis ->
                            var n: Int
                            while (fis.read(IO_BUFFER).also { n = it } != -1) {
                                sz.write(IO_BUFFER, 0, n)
                            }
                        }
                    }
                    sz.closeArchiveEntry()
                    emit(((index + 1) * 100) / total)
                }
            }
        }
        emit(100)

        return outputFile
    }

    private fun createSevenZArchive(
        sources: List<File>,
        outputDirectory: File,
        options: ArchiveCreateOptions,
        onProgress: (Int) -> Unit,
        shouldCancel: () -> Boolean
    ): File {
        val outputFile = File(outputDirectory, options.outputName.ensureExtension("7z"))
        return createSevenZArchiveToFile(sources, outputFile, options, onProgress, shouldCancel)
    }

    private fun ceilDiv(a: Long, b: Long): Long = (a + b - 1) / b

    /**
     * 将单个完整压缩文件 [src] 裸切分为 `.001`/`.002`/… 数字分卷。
     * [baseName] 已含扩展名（如 name.zip），最终卷名 = `$baseName.001`。
     * 流式复制（缓冲 = [IO_BUFFER_SIZE]），单卷内存占用 O(buffer)；卷边界检查取消（FR-051）。
     */
    private fun splitIntoVolumes(
        src: File,
        dir: File,
        baseName: String,
        volumeSize: Long,
        outVolumes: MutableList<File>,
        shouldCancel: () -> Boolean,
        onProgress: (Int) -> Unit
    ) {
        val emit = makeProgressEmitter(onProgress)
        val total = src.length()
        FileInputStream(src).buffered(IO_BUFFER_SIZE).use { input ->
            var copiedTotal = 0L
            var index = 1
            while (copiedTotal < total) {
                check(!shouldCancel()) { "任务已取消" }
                val volume = File(dir, "$baseName.${index.toString().padStart(3, '0')}")
                if (volume.exists()) volume.delete()
                outVolumes += volume
                FileOutputStream(volume).buffered().use { out ->
                    var written = 0L
                    while (written < volumeSize) {
                        val remaining = (total - copiedTotal)
                            .coerceAtMost(volumeSize - written)
                            .coerceAtMost(IO_BUFFER_SIZE.toLong())
                            .toInt()
                        if (remaining <= 0) break
                        val n = input.read(IO_BUFFER, 0, remaining)
                        if (n == -1) break
                        out.write(IO_BUFFER, 0, n)
                        written += n
                        copiedTotal += n
                    }
                }
                emit((copiedTotal * 100 / total).toInt())
                index++
            }
        }
    }

    /**
     * 分卷压缩主流程（ZIP/7z 统一）：先压到临时文件（进度 0–90），再裸切分为数字分卷（90–100），
     * 最后删除临时文件。任何阶段失败/取消均清理已产出分卷与临时文件（FR-040~045）。
     * 产物命名：`name.zip.001` / `name.7z.001`。
     */
    private suspend fun createSplitArchive(
        sources: List<File>,
        outputDirectory: File,
        options: ArchiveCreateOptions,
        onProgress: (Int) -> Unit,
        shouldCancel: () -> Boolean
    ): File = withContext(Dispatchers.IO) {
        val ext = options.format.ext
        val baseName = options.outputName.ensureExtension(ext) // name.zip / name.7z
        val tmpFile = File(outputDirectory, "$baseName.tmp")
        if (tmpFile.exists()) tmpFile.delete()
        val volumes = mutableListOf<File>()
        try {
            // 阶段1：压缩到临时文件，进度映射到 0..90
            val innerOptions = options.copy(splitArchive = false)
            val innerProgress: (Int) -> Unit = { p -> onProgress(p * 90 / 100) }
            when (options.format) {
                ArchiveFormat.ZIP ->
                    createZipArchiveToFile(sources, tmpFile, innerOptions, innerProgress, shouldCancel)
                ArchiveFormat.SEVEN_Z ->
                    createSevenZArchiveToFile(sources, tmpFile, innerOptions, innerProgress, shouldCancel)
                else -> throw IllegalArgumentException("分卷压缩不支持格式：$ext")
            }

            val totalSize = tmpFile.length()
            val volumeSize = when (options.splitMode) {
                SplitMode.BY_SIZE -> options.splitSizeBytes.coerceAtLeast(MIN_SPLIT_SIZE_BYTES)
                SplitMode.BY_COUNT ->
                    ceilDiv(totalSize, options.splitCount.coerceAtLeast(1).toLong())
                        .coerceAtLeast(MIN_SPLIT_SIZE_BYTES)
                SplitMode.NONE -> options.splitSizeBytes.coerceAtLeast(MIN_SPLIT_SIZE_BYTES)
            }

            // FR-044：不足一卷 → 直接改为单个 archive 文件（不带 .001）
            if (totalSize <= volumeSize) {
                val single = File(outputDirectory, baseName)
                if (single.exists()) single.delete()
                tmpFile.renameTo(single)
                onProgress(100)
                return@withContext single
            }

            // 阶段2：切分，进度映射到 90..100
            splitIntoVolumes(tmpFile, outputDirectory, baseName, volumeSize, volumes, shouldCancel) { p ->
                onProgress(90 + p / 10)
            }
            onProgress(100)
            volumes.first()
        } catch (e: Throwable) {
            volumes.forEach { it.delete() } // FR-042 清理已产出分卷
            throw e
        } finally {
            tmpFile.delete() // FR-041/042 删除临时文件
        }
    }

    private fun createTarArchive(
        sources: List<File>,
        outputDirectory: File,
        options: ArchiveCreateOptions,
        onProgress: (Int) -> Unit,
        shouldCancel: () -> Boolean,
        compress: String?
    ): File {
        val ext = when (compress) {
            "gz" -> "tar.gz"
            "bz2" -> "tar.bz2"
            "xz" -> "tar.xz"
            "zst" -> "tar.zst"
            else -> "tar"
        }
        val outputFile = File(outputDirectory, options.outputName.ensureExtension(ext))
        if (outputFile.exists()) outputFile.delete()

        val allFiles = sources.flatMap { collectFiles(it) }
        val total = allFiles.size

        FileOutputStream(outputFile).buffered().use { fos ->
            val wrappedStream = when (compress) {
                "gz" -> GzipCompressorOutputStream(fos)
                "bz2" -> BZip2CompressorOutputStream(fos)
                "xz" -> XZCompressorOutputStream(fos)
                "zst" -> ZstdCompressorOutputStream(fos)
                else -> fos
            }

            TarArchiveOutputStream(wrappedStream).use { tarOut ->
                val emit = makeProgressEmitter(onProgress)
                tarOut.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX)
                allFiles.forEachIndexed { index, fileInfo ->
                    check(!shouldCancel()) { "任务已取消" }
                    val entry = TarArchiveEntry(fileInfo.file, fileInfo.entryPath)
                    tarOut.putArchiveEntry(entry)
                    if (fileInfo.file.isFile) {
                        fileInfo.file.inputStream().use { it.copyTo(tarOut, bufferSize = IO_BUFFER_SIZE) }
                    }
                    tarOut.closeArchiveEntry()
                    emit(((index + 1) * 100) / total)
                }
                tarOut.finish()
                emit(100)
            }
        }

        return outputFile
    }

    private data class CollectedFile(val file: File, val entryPath: String)

    private fun collectFiles(source: File, prefix: String = ""): List<CollectedFile> {
        val entryPath = if (prefix.isEmpty()) source.name else "$prefix/${source.name}"
        if (source.isFile) return listOf(CollectedFile(source, entryPath))
        val result = mutableListOf(CollectedFile(source, entryPath))
        source.listFiles()?.forEach { child ->
            result.addAll(collectFiles(child, entryPath))
        }
        return result
    }

    suspend fun extractZip(
        archiveFile: File,
        outputDirectory: File,
        password: String? = null,
        onProgress: (Int) -> Unit,
        shouldCancel: () -> Boolean
    ) = withContext(Dispatchers.IO) {
        val (resolved, kind) = resolveAndVerify(archiveFile)
        outputDirectory.mkdirs()
        when (kind) {
            ArchiveKind.SEVEN_Z -> extractSevenZ(resolved, outputDirectory, password, onProgress, shouldCancel)
            ArchiveKind.ISO -> {
                val emit = makeProgressEmitter(onProgress)
                Iso9660Archive.extractAll(resolved, outputDirectory, emit, shouldCancel)
            }
            ArchiveKind.TAR, ArchiveKind.TAR_GZ, ArchiveKind.TAR_BZ2,
            ArchiveKind.TAR_XZ, ArchiveKind.TAR_ZST -> extractTar(resolved, outputDirectory, onProgress, shouldCancel)
            ArchiveKind.ZIP -> if (zipNeedsCommonsFallback(resolved)) {
                extractZipCommons(resolved, outputDirectory, onProgress, shouldCancel)
            } else {
                extractZip4j(resolved, outputDirectory, password, onProgress, shouldCancel)
            }
        }
    }

    private fun extractZip4j(
        archiveFile: File, outputDirectory: File, password: String?,
        onProgress: (Int) -> Unit, shouldCancel: () -> Boolean
    ) {
        val zipFile = openZipFile(archiveFile, password)
        onProgress(0)
        zipFile.extractAll(outputDirectory.absolutePath)
        onProgress(100)
    }

    private fun extractZipCommons(
        archiveFile: File, outputDirectory: File,
        onProgress: (Int) -> Unit, shouldCancel: () -> Boolean
    ) {
        CommonsZipFile(archiveFile).use { zf ->
            var total = 0
            var en = zf.entries
            while (en.hasMoreElements()) {
                en.nextElement(); total++
            }
            val emit = makeProgressEmitter(onProgress)
            var index = 0
            en = zf.entries
            while (en.hasMoreElements()) {
                check(!shouldCancel()) { "任务已取消" }
                val entry = en.nextElement()
                val safeName = entry.name.trimStart('/').ifBlank { continue }
                if (safeName.contains("..")) continue
                val outFile = File(outputDirectory, safeName)
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos ->
                        zf.getInputStream(entry).copyTo(fos, bufferSize = IO_BUFFER_SIZE)
                    }
                }
                index++
                emit(index * 100 / total.coerceAtLeast(1))
            }
            emit(100)
        }
    }

    private fun extractSevenZ(
        archiveFile: File, outputDirectory: File, password: String?,
        onProgress: (Int) -> Unit, shouldCancel: () -> Boolean
    ) {
        val emit = makeProgressEmitter(onProgress)
        // 先只计数，避免一次性物化全部 entry 触发 GC
        val total = openSeekableChannel(archiveFile, readOnly = true).use { channel ->
            buildSevenZ(channel, password).use { sz ->
                var count = 0
                while (sz.nextEntry != null) count++
                count
            }
        }
        openSeekableChannel(archiveFile, readOnly = true).use { channel ->
            buildSevenZ(channel, password).use { szFile ->
                var index = 0
                var entry = szFile.nextEntry
                while (entry != null) {
                    check(!shouldCancel()) { "任务已取消" }
                    val outFile = File(outputDirectory, entry.name)
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            szFile.getInputStream(entry).copyTo(fos, bufferSize = IO_BUFFER_SIZE)
                        }
                    }
                    index++
                    emit((index * 100) / total.coerceAtLeast(1))
                    entry = szFile.nextEntry
                }
                emit(100)
            }
        }
    }

    private fun extractTar(
        archiveFile: File, outputDirectory: File,
        onProgress: (Int) -> Unit, shouldCancel: () -> Boolean
    ) {
        openTarInputStream(archiveFile).use { tarIn ->
            val emit = makeProgressEmitter(onProgress)
            var entry = tarIn.nextEntry
            var index = 0
            while (entry != null) {
                check(!shouldCancel()) { "任务已取消" }
                val outFile = File(outputDirectory, entry.name)
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos ->
                        tarIn.copyTo(fos, bufferSize = IO_BUFFER_SIZE)
                    }
                }
                index++
                emit((index * 100).coerceAtMost(100))
                entry = tarIn.nextEntry
            }
            emit(100)
        }
    }

    private fun openZipFile(archiveFile: File, password: String?): ZipFile {
        return if (password.isNullOrBlank()) ZipFile(archiveFile)
        else ZipFile(archiveFile, password.toCharArray())
    }

    private fun buildZipParameters(options: ArchiveCreateOptions): ZipParameters {
        return ZipParameters().apply {
            compressionMethod = when (options.zipMethod) {
                ZipCompressionMethod.STORE -> CompressionMethod.STORE
                else -> CompressionMethod.DEFLATE
            }
            compressionLevel = when (options.compressionLevel) {
                CompressionLevel.FASTEST -> net.lingala.zip4j.model.enums.CompressionLevel.FASTEST
                CompressionLevel.FAST -> net.lingala.zip4j.model.enums.CompressionLevel.FAST
                CompressionLevel.NORMAL -> net.lingala.zip4j.model.enums.CompressionLevel.NORMAL
                CompressionLevel.MAXIMUM -> net.lingala.zip4j.model.enums.CompressionLevel.MAXIMUM
                CompressionLevel.ULTRA -> net.lingala.zip4j.model.enums.CompressionLevel.ULTRA
            }
            if (!options.password.isNullOrBlank()) {
                isEncryptFiles = true
                encryptionMethod = EncryptionMethod.AES
            }
        }
    }

    private fun String.ensureExtension(ext: String): String {
        return if (endsWith(".$ext", ignoreCase = true)) this else "$this.$ext"
    }

    /**
     * 兼容 API 24：用 RandomAccessFile 创建 SeekableByteChannel，
     * 替代 SevenZOutputFile(File) / SevenZFile(File) 内部的 Files.newByteChannel (API 26+)
     */
    private fun openSeekableChannel(file: File, readOnly: Boolean = false): SeekableByteChannel {
        val mode = if (readOnly) "r" else "rw"
        val raf = RandomAccessFile(file, mode)
        return raf.channel
    }

    /** 基于已打开的只读通道构造 SevenZFile（统一密码设置逻辑，避免重复样板） */
    private fun buildSevenZ(channel: SeekableByteChannel, password: String?): SevenZFile {
        return SevenZFile.Builder().apply {
            setSeekableByteChannel(channel)
            password?.let { setPassword(it.toCharArray()) }
        }.get()
    }

    fun extractSingleEntry(
        archiveFile: File,
        entryPath: String,
        outputFile: File,
        password: String? = null
    ) {
        val normalizedEntry = entryPath.trim('/')
        val (resolved, kind) = resolveAndVerify(archiveFile)
        when (kind) {
            ArchiveKind.SEVEN_Z -> extractSevenZSingleEntry(resolved, normalizedEntry, outputFile, password)
            ArchiveKind.ISO -> Iso9660Archive.extractSingle(resolved, normalizedEntry, outputFile)
            ArchiveKind.TAR, ArchiveKind.TAR_GZ, ArchiveKind.TAR_BZ2,
            ArchiveKind.TAR_XZ, ArchiveKind.TAR_ZST -> extractTarSingleEntry(resolved, normalizedEntry, outputFile)
            ArchiveKind.ZIP -> if (zipNeedsCommonsFallback(resolved)) {
                extractZipCommonsSingleEntry(resolved, normalizedEntry, outputFile)
            } else {
                extractZip4jSingleEntry(resolved, normalizedEntry, outputFile, password)
            }
        }
    }

    private fun extractZipCommonsSingleEntry(
        archiveFile: File, normalizedEntry: String, outputFile: File
    ) {
        CommonsZipFile(archiveFile).use { zf ->
            val en = zf.entries
            while (en.hasMoreElements()) {
                val entry = en.nextElement()
                if (entry.name.trim('/') == normalizedEntry && !entry.isDirectory) {
                    outputFile.parentFile?.mkdirs()
                    FileOutputStream(outputFile).use { fos ->
                        zf.getInputStream(entry).copyTo(fos, bufferSize = IO_BUFFER_SIZE)
                    }
                    return
                }
            }
            throw IOException("压缩包中未找到: $normalizedEntry")
        }
    }

    private fun extractZip4jSingleEntry(
        archiveFile: File, normalizedEntry: String, outputFile: File, password: String?
    ) {
        openZipFile(archiveFile, password).use { zipFile ->
            val header = zipFile.fileHeaders.find {
                it.fileName.trim('/') == normalizedEntry
            } ?: throw IOException("压缩包中未找到: $normalizedEntry")
            outputFile.parentFile?.mkdirs()
            zipFile.extractFile(header, outputFile.parentFile?.absolutePath, outputFile.name)
        }
    }

    private fun extractSevenZSingleEntry(
        archiveFile: File, normalizedEntry: String, outputFile: File, password: String?
    ) {
        openSeekableChannel(archiveFile, readOnly = true).use { channel ->
            buildSevenZ(channel, password).use { szFile ->
                var entry = szFile.nextEntry
                while (entry != null) {
                    if (entry.name.trim('/') == normalizedEntry && !entry.isDirectory) {
                        outputFile.parentFile?.mkdirs()
                        FileOutputStream(outputFile).use { fos ->
                            szFile.getInputStream(entry).copyTo(fos)
                        }
                        return
                    }
                    entry = szFile.nextEntry
                }
                throw IOException("压缩包中未找到: $normalizedEntry")
            }
        }
    }

    private fun extractTarSingleEntry(
        archiveFile: File, normalizedEntry: String, outputFile: File
    ) {
        openTarInputStream(archiveFile).use { tarIn ->
            var entry = tarIn.nextEntry
            while (entry != null) {
                if (entry.name.trim('/') == normalizedEntry && !entry.isDirectory) {
                    outputFile.parentFile?.mkdirs()
                    FileOutputStream(outputFile).use { fos ->
                        tarIn.copyTo(fos)
                    }
                    return
                }
                entry = tarIn.nextEntry
            }
            throw IOException("压缩包中未找到: $normalizedEntry")
        }
    }

    fun rebuildZipWithoutEntries(
        archiveFile: File,
        deletedEntries: Set<String>,
        onProgress: (Int) -> Unit,
        shouldCancel: () -> Boolean
    ) {
        if (zipNeedsCommonsFallback(archiveFile)) {
            throw IOException("该压缩包使用了 ZSTD 等压缩方式，暂不支持删除条目")
        }
        val zipFile = ZipFile(archiveFile)
        val normalizedDeleted = deletedEntries.map { it.trim('/') }.toSet()

        val toRemove = zipFile.fileHeaders.filter { header ->
            val entryName = header.fileName.trim('/')
            normalizedDeleted.any { deleted ->
                entryName == deleted || entryName.startsWith("$deleted/")
            }
        }

        toRemove.forEachIndexed { index, header ->
            check(!shouldCancel()) { "任务已取消" }
            zipFile.removeFile(header)
            onProgress(((index + 1) * 100) / toRemove.size.coerceAtLeast(1))
        }
    }

    fun replaceDexInApk(
        apkFile: File,
        outputApk: File,
        dexReplacements: Map<String, File>
    ) {
        val tempZip = File(apkFile.parent, "${apkFile.nameWithoutExtension}_temp.apk")
        apkFile.copyTo(tempZip, overwrite = true)

        val zipFile = ZipFile(tempZip)
        for ((entryName, replacementFile) in dexReplacements) {
            val header = zipFile.getFileHeader(entryName)
            if (header != null) {
                zipFile.removeFile(header)
            }
            val params = ZipParameters()
            params.compressionMethod = CompressionMethod.STORE
            params.fileNameInZip = entryName
            zipFile.addFile(replacementFile, params)
        }

        if (outputApk.exists()) outputApk.delete()
        tempZip.renameTo(outputApk)
    }

    fun updateZipEntries(
        archiveFile: File,
        replacements: Map<String, File>,
        onProgress: (Int) -> Unit,
        shouldCancel: () -> Boolean
    ) {
        val zipFile = ZipFile(archiveFile)
        val entries = replacements.entries.toList()

        entries.forEachIndexed { index, (entryName, replacementFile) ->
            check(!shouldCancel()) { "任务已取消" }
            val header = zipFile.getFileHeader(entryName)
            if (header != null) {
                zipFile.removeFile(header)
            }
            val params = ZipParameters()
            params.compressionMethod = CompressionMethod.DEFLATE
            params.fileNameInZip = entryName
            zipFile.addFile(replacementFile, params)
            onProgress(((index + 1) * 100) / entries.size.coerceAtLeast(1))
        }
    }
}

private fun writeLeShort(out: OutputStream, v: Int) {
    out.write(v and 0xff)
    out.write((v ushr 8) and 0xff)
}

private fun writeLeInt(out: OutputStream, v: Int) {
    out.write(v and 0xff)
    out.write((v ushr 8) and 0xff)
    out.write((v ushr 16) and 0xff)
    out.write((v ushr 24) and 0xff)
}
