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
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorOutputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream
import org.apache.commons.compress.compressors.xz.XZCompressorOutputStream
import org.apache.commons.compress.compressors.zstandard.ZstdCompressorOutputStream
import zhiqiu.app.fileobservers.domain.model.FileInfo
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

data class ArchiveCreateOptions(
    val outputName: String,
    val format: ArchiveFormat = ArchiveFormat.ZIP,
    val zipMethod: ZipCompressionMethod = ZipCompressionMethod.DEFLATE,
    val sevenZMethod: SevenZCompressionMethod = SevenZCompressionMethod.LZMA2,
    val compressionLevel: CompressionLevel = CompressionLevel.NORMAL,
    val password: String? = null,
    val splitArchive: Boolean = false,
    val splitSizeBytes: Long = ArchiveManager.DEFAULT_SPLIT_SIZE_BYTES
)

data class ArchiveEntryInfo(
    val name: String,
    val path: String,
    val size: Long,
    val lastModified: Long,
    val isDirectory: Boolean
)

object ArchiveManager {
    const val DEFAULT_SPLIT_SIZE_BYTES = 100L * 1024L * 1024L
    private const val MIN_SPLIT_SIZE_BYTES = 64L * 1024L

    private val ARCHIVE_EXTENSIONS = setOf("zip", "7z", "tar", "gz", "bz2", "xz", "zst", "rar")
    private val PREVIEWABLE_EXTENSIONS = setOf("zip", "7z")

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

    fun isArchiveFile(file: File): Boolean {
        if (!file.isFile) return false
        val name = file.name.lowercase()
        return ARCHIVE_EXTENSIONS.any { ext -> name.endsWith(".$ext") }
    }

    fun isPreviewableArchive(file: File): Boolean {
        if (!file.isFile) return false
        val name = file.name.lowercase()
        return PREVIEWABLE_EXTENSIONS.any { ext -> name.endsWith(".$ext") }
    }

    fun isSplitZipPart(file: File): Boolean {
        return file.isFile && Regex("""z\d{2,}""", RegexOption.IGNORE_CASE).matches(file.extension)
    }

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
        val name = archiveFile.name.lowercase()
        when {
            name.endsWith(".7z") -> listSevenZEntries(archiveFile, innerPath, password)
            else -> listZip4jEntries(archiveFile, innerPath, password)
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

    private fun listSevenZEntries(
        archiveFile: File, innerPath: String, password: String?
    ): List<FileInfo> {
        val normalizedInnerPath = innerPath.trim('/').let { if (it.isBlank()) "" else "$it/" }
        val children = linkedMapOf<String, ArchiveEntryInfo>()

        openSeekableChannel(archiveFile, readOnly = true).use { channel ->
            SevenZFile.Builder().apply {
                setSeekableByteChannel(channel)
                password?.let { setPassword(it.toCharArray()) }
            }.get().use { szFile ->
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

    suspend fun createArchive(
        sources: List<File>,
        outputDirectory: File,
        options: ArchiveCreateOptions,
        onProgress: (Int) -> Unit,
        shouldCancel: () -> Boolean
    ): File = withContext(Dispatchers.IO) {
        require(sources.isNotEmpty()) { "没有可压缩的文件" }
        outputDirectory.mkdirs()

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

    private fun createZipArchive(
        sources: List<File>,
        outputDirectory: File,
        options: ArchiveCreateOptions,
        onProgress: (Int) -> Unit,
        shouldCancel: () -> Boolean
    ): File {
        val outputFile = File(outputDirectory, options.outputName.ensureExtension("zip"))
        if (outputFile.exists()) outputFile.delete()

        val zipFile = if (options.password.isNullOrBlank()) {
            ZipFile(outputFile)
        } else {
            ZipFile(outputFile, options.password.toCharArray())
        }
        zipFile.isRunInThread = true
        if (options.splitArchive) {
            zipFile.createSplitZipFile(
                sources,
                buildZipParameters(options),
                true,
                options.splitSizeBytes.coerceAtLeast(MIN_SPLIT_SIZE_BYTES)
            )
            return outputFile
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

    private fun createSevenZArchive(
        sources: List<File>,
        outputDirectory: File,
        options: ArchiveCreateOptions,
        onProgress: (Int) -> Unit,
        shouldCancel: () -> Boolean
    ): File {
        val outputFile = File(outputDirectory, options.outputName.ensureExtension("7z"))
        if (outputFile.exists()) outputFile.delete()

        val allFiles = sources.flatMap { collectFiles(it) }
        val total = allFiles.size

        openSeekableChannel(outputFile).use { channel ->
            SevenZOutputFile(channel).use { sz ->
                allFiles.forEachIndexed { index, fileInfo ->
                    check(!shouldCancel()) { "任务已取消" }
                    val entry = sz.createArchiveEntry(fileInfo.file, fileInfo.entryPath)
                    sz.putArchiveEntry(entry)
                    if (fileInfo.file.isFile) {
                        val buf = ByteArray(8192)
                        FileInputStream(fileInfo.file).use { fis ->
                            var n: Int
                            while (fis.read(buf).also { n = it } != -1) {
                                sz.write(buf, 0, n)
                            }
                        }
                    }
                    sz.closeArchiveEntry()
                    onProgress(((index + 1) * 100) / total)
                }
            }
        }

        return outputFile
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
                tarOut.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX)
                allFiles.forEachIndexed { index, fileInfo ->
                    check(!shouldCancel()) { "任务已取消" }
                    val entry = TarArchiveEntry(fileInfo.file, fileInfo.entryPath)
                    tarOut.putArchiveEntry(entry)
                    if (fileInfo.file.isFile) {
                        fileInfo.file.inputStream().use { it.copyTo(tarOut) }
                    }
                    tarOut.closeArchiveEntry()
                    onProgress(((index + 1) * 100) / total)
                }
                tarOut.finish()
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
        val name = archiveFile.name.lowercase()
        when {
            name.endsWith(".7z") -> extractSevenZ(archiveFile, outputDirectory, password, onProgress, shouldCancel)
            else -> extractZip4j(archiveFile, outputDirectory, password, onProgress, shouldCancel)
        }
    }

    private fun extractZip4j(
        archiveFile: File, outputDirectory: File, password: String?,
        onProgress: (Int) -> Unit, shouldCancel: () -> Boolean
    ) {
        val zipFile = openZipFile(archiveFile, password)
        zipFile.isRunInThread = true
        zipFile.extractAll(outputDirectory.absolutePath)
    }

    private fun extractSevenZ(
        archiveFile: File, outputDirectory: File, password: String?,
        onProgress: (Int) -> Unit, shouldCancel: () -> Boolean
    ) {
        openSeekableChannel(archiveFile, readOnly = true).use { channel ->
            SevenZFile.Builder().apply {
                setSeekableByteChannel(channel)
                password?.let { setPassword(it.toCharArray()) }
            }.get().use { szFile ->
                var entry = szFile.nextEntry
                while (entry != null) {
                    check(!shouldCancel()) { "任务已取消" }
                    val outFile = File(outputDirectory, entry.name)
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            szFile.getInputStream(entry).copyTo(fos)
                        }
                    }
                    entry = szFile.nextEntry
                }
            }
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

    fun extractSingleEntry(
        archiveFile: File,
        entryPath: String,
        outputFile: File,
        password: String? = null
    ) {
        val normalizedEntry = entryPath.trim('/')
        val name = archiveFile.name.lowercase()
        when {
            name.endsWith(".7z") -> extractSevenZSingleEntry(archiveFile, normalizedEntry, outputFile, password)
            else -> extractZip4jSingleEntry(archiveFile, normalizedEntry, outputFile, password)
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
            SevenZFile.Builder().apply {
                setSeekableByteChannel(channel)
                password?.let { setPassword(it.toCharArray()) }
            }.get().use { szFile ->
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