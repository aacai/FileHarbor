package zhiqiu.app.fileobservers.core.archive

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.CompressionMethod
import net.lingala.zip4j.model.enums.EncryptionMethod
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorOutputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorOutputStream
import org.apache.commons.compress.compressors.zstandard.ZstdCompressorInputStream
import org.apache.commons.compress.compressors.zstandard.ZstdCompressorOutputStream
import zhiqiu.app.fileobservers.core.util.FileTypeUtils
import zhiqiu.app.fileobservers.domain.model.FileInfo
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.channels.FileChannel
import java.nio.channels.SeekableByteChannel

enum class ArchiveFormat(val ext: String, val displayName: String) {
    ZIP("zip", "ZIP"),
    SEVEN_Z("7z", "7z"),
    TAR("tar", "TAR"),
    TAR_GZ("tar.gz", "TAR.GZ"),
    TAR_BZ2("tar.bz2", "TAR.BZ2"),
    TAR_XZ("tar.xz", "TAR.XZ"),
    TAR_ZST("tar.zst", "TAR.ZST")
}

enum class ZipCompressionMethod(val displayName: String) {
    STORE("STORE"),
    DEFLATE("DEFLATE"),
    DEFLATE64("DEFLATE64"),
    LZ4("LZ4"),
    ZSTD("ZSTD"),
    BZIP2("BZIP2"),
    XZ("XZ")
}

enum class SevenZCompressionMethod(val displayName: String) {
    STORE("STORE"),
    LZMA("LZMA"),
    LZMA2("LZMA2"),
    DEFLATE("DEFLATE"),
    BZIP2("BZIP2"),
    ZSTD("ZSTD")
}

enum class CompressionLevel(val displayName: String) {
    FASTEST("Fastest"),
    FAST("Fast"),
    NORMAL("Normal"),
    MAXIMUM("Maximum"),
    ULTRA("Ultra")
}

/** 分卷模式：不分卷 / 按每卷大小 / 按卷数 */
enum class SplitMode(val displayName: String) {
    NONE("None"),
    BY_SIZE("By Size"),
    BY_COUNT("By Count")
}

data class ArchiveCreateOptions(
    val outputName: String,
    val format: ArchiveFormat = ArchiveFormat.ZIP,
    val zipMethod: ZipCompressionMethod = ZipCompressionMethod.DEFLATE,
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
            val now = System.currentTimeMillis()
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
        val resolved = resolvePreviewArchiveFile(archiveFile)
        when (detectArchiveKind(resolved.name)) {
            ArchiveKind.SEVEN_Z -> listSevenZEntries(resolved, innerPath, password)
            ArchiveKind.ISO -> listIsoEntries(resolved, innerPath)
            ArchiveKind.TAR, ArchiveKind.TAR_GZ, ArchiveKind.TAR_BZ2,
            ArchiveKind.TAR_XZ, ArchiveKind.TAR_ZST -> listTarEntries(resolved, innerPath)
            ArchiveKind.ZIP -> listZip4jEntries(resolved, innerPath, password)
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
            SevenZOutputFile(channel).use { sz ->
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
        outputDirectory.mkdirs()
        val resolved = resolvePreviewArchiveFile(archiveFile)
        when (detectArchiveKind(resolved.name)) {
            ArchiveKind.SEVEN_Z -> extractSevenZ(resolved, outputDirectory, password, onProgress, shouldCancel)
            ArchiveKind.ISO -> {
                val emit = makeProgressEmitter(onProgress)
                Iso9660Archive.extractAll(resolved, outputDirectory, emit, shouldCancel)
            }
            ArchiveKind.TAR, ArchiveKind.TAR_GZ, ArchiveKind.TAR_BZ2,
            ArchiveKind.TAR_XZ, ArchiveKind.TAR_ZST -> extractTar(resolved, outputDirectory, onProgress, shouldCancel)
            ArchiveKind.ZIP -> extractZip4j(resolved, outputDirectory, password, onProgress, shouldCancel)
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
        val resolved = resolvePreviewArchiveFile(archiveFile)
        when (detectArchiveKind(resolved.name)) {
            ArchiveKind.SEVEN_Z -> extractSevenZSingleEntry(resolved, normalizedEntry, outputFile, password)
            ArchiveKind.ISO -> Iso9660Archive.extractSingle(resolved, normalizedEntry, outputFile)
            ArchiveKind.TAR, ArchiveKind.TAR_GZ, ArchiveKind.TAR_BZ2,
            ArchiveKind.TAR_XZ, ArchiveKind.TAR_ZST -> extractTarSingleEntry(resolved, normalizedEntry, outputFile)
            ArchiveKind.ZIP -> extractZip4jSingleEntry(resolved, normalizedEntry, outputFile, password)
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