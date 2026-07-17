package zhiqiu.app.fileobservers.core.util

import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import net.lingala.zip4j.ZipFile
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import org.apache.commons.compress.compressors.zstandard.ZstdCompressorInputStream
import zhiqiu.app.fileobservers.core.archive.Iso9660Archive
import zhiqiu.app.fileobservers.domain.model.FileInfo
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.nio.channels.SeekableByteChannel
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

object FileSearchEngine {

    fun searchLocal(
        rootDir: String,
        query: String,
        caseSensitive: Boolean,
        useRegex: Boolean
    ): Flow<FileInfo> = channelFlow {
        val matcher = buildMatcher(query, caseSensitive, useRegex) ?: return@channelFlow
        val root = Path.of(rootDir)
        if (!Files.isDirectory(root)) return@channelFlow

        Files.walkFileTree(root, object : SimpleFileVisitor<Path>() {
            override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                if (!isActive) return FileVisitResult.TERMINATE
                val name = file.fileName?.toString() ?: return FileVisitResult.CONTINUE
                if (matcher(name)) {
                    val f = file.toFile()
                    trySend(FileInfo(
                        name = name,
                        path = f.absolutePath,
                        size = attrs.size(),
                        lastModified = attrs.lastModifiedTime().toMillis(),
                        isDirectory = false,
                        mimeType = guessMimeType(name)
                    ))
                }
                return FileVisitResult.CONTINUE
            }

            override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult {
                if (!isActive) return FileVisitResult.TERMINATE
                if (dir != root) {
                    val name = dir.fileName?.toString() ?: return FileVisitResult.CONTINUE
                    if (matcher(name)) {
                        val f = dir.toFile()
                        trySend(FileInfo(
                            name = name,
                            path = f.absolutePath,
                            size = 0L,
                            lastModified = attrs.lastModifiedTime().toMillis(),
                            isDirectory = true,
                            mimeType = "inode/directory"
                        ))
                    }
                }
                return FileVisitResult.CONTINUE
            }

            override fun visitFileFailed(file: Path, exc: java.io.IOException?): FileVisitResult {
                return FileVisitResult.CONTINUE
            }
        })
    }

    fun searchArchive(
        archivePath: String,
        password: String?,
        query: String,
        caseSensitive: Boolean,
        useRegex: Boolean
    ): Flow<FileInfo> = channelFlow {
        val matcher = buildMatcher(query, caseSensitive, useRegex) ?: return@channelFlow
        val file = File(archivePath)
        if (!file.isFile) return@channelFlow

        val lower = file.name.lowercase()
        when {
            lower.endsWith(".zip") || lower.endsWith(".apk") || lower.endsWith(".jar") ||
            lower.endsWith(".aar") -> searchZipEntries(file, password, matcher)
            lower.endsWith(".7z") -> searchSevenZEntries(file, password, matcher)
            lower.endsWith(".iso") -> searchIsoEntries(file, matcher)
            lower.endsWith(".tar") || lower.endsWith(".tar.gz") || lower.endsWith(".tgz") ||
            lower.endsWith(".tar.bz2") || lower.endsWith(".tbz2") ||
            lower.endsWith(".tar.xz") || lower.endsWith(".txz") ||
            lower.endsWith(".tar.zst") -> searchTarEntries(file, matcher)
        }
    }

    fun searchCachedFiles(
        cachedFiles: List<FileInfo>,
        query: String,
        caseSensitive: Boolean,
        useRegex: Boolean
    ): Flow<FileInfo> = flow {
        val matcher = buildMatcher(query, caseSensitive, useRegex) ?: return@flow
        for (file in cachedFiles) {
            if (!currentCoroutineContext().isActive) break
            if (matcher(file.name)) {
                emit(file)
            }
        }
    }

    private fun ProducerScope<FileInfo>.searchZipEntries(
        archiveFile: File,
        password: String?,
        matcher: (String) -> Boolean
    ) {
        val zipFile = if (password.isNullOrBlank()) ZipFile(archiveFile)
        else ZipFile(archiveFile, password.toCharArray())
        zipFile.use { zf ->
            zf.fileHeaders.forEach { header ->
                if (!isActive) return
                val entryName = header.fileName.trimEnd('/')
                val name = entryName.substringAfterLast('/')
                if (name.isNotBlank() && matcher(name)) {
                    trySend(FileInfo(
                        name = name,
                        path = entryName,
                        size = if (header.isDirectory) 0L else header.uncompressedSize,
                        lastModified = header.lastModifiedTimeEpoch,
                        isDirectory = header.isDirectory,
                        mimeType = if (header.isDirectory) "inode/directory" else guessMimeType(name)
                    ))
                }
            }
        }
    }

    private fun ProducerScope<FileInfo>.searchSevenZEntries(
        archiveFile: File,
        password: String?,
        matcher: (String) -> Boolean
    ) {
        val channel: SeekableByteChannel = RandomAccessFile(archiveFile, "r").channel
        channel.use { ch ->
            val szFile = SevenZFile.Builder().apply {
                setSeekableByteChannel(ch)
                password?.let { setPassword(it.toCharArray()) }
            }.get()
            szFile.use { sf ->
                sf.entries.forEach { entry ->
                    if (!isActive) return
                    val entryName = entry.name.trimEnd('/')
                    val name = entryName.substringAfterLast('/')
                    if (name.isNotBlank() && matcher(name)) {
                        trySend(FileInfo(
                            name = name,
                            path = entryName,
                            size = if (entry.isDirectory) 0L else entry.size,
                            lastModified = entry.lastModifiedDate?.time ?: 0L,
                            isDirectory = entry.isDirectory,
                            mimeType = if (entry.isDirectory) "inode/directory" else guessMimeType(name)
                        ))
                    }
                }
            }
        }
    }

    private fun ProducerScope<FileInfo>.searchIsoEntries(
        archiveFile: File,
        matcher: (String) -> Boolean
    ) {
        Iso9660Archive.listAllEntries(archiveFile).forEach { entry ->
            if (!isActive) return
            if (matcher(entry.name)) {
                trySend(FileInfo(
                    name = entry.name,
                    path = entry.path,
                    size = entry.size,
                    lastModified = entry.lastModified,
                    isDirectory = entry.isDirectory,
                    mimeType = if (entry.isDirectory) "inode/directory" else guessMimeType(entry.name)
                ))
            }
        }
    }

    private fun ProducerScope<FileInfo>.searchTarEntries(
        archiveFile: File,
        matcher: (String) -> Boolean
    ) {
        openTarInputStream(archiveFile).use { tarIn ->
            var entry = tarIn.nextEntry
            while (entry != null) {
                if (!isActive) return
                val entryName = entry.name.trimEnd('/')
                val name = entryName.substringAfterLast('/')
                if (name.isNotBlank() && matcher(name)) {
                    trySend(FileInfo(
                        name = name,
                        path = entryName,
                        size = if (entry.isDirectory) 0L else entry.size,
                        lastModified = entry.lastModifiedDate?.time ?: 0L,
                        isDirectory = entry.isDirectory,
                        mimeType = if (entry.isDirectory) "inode/directory" else guessMimeType(name)
                    ))
                }
                entry = tarIn.nextEntry
            }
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

    private fun buildMatcher(query: String, caseSensitive: Boolean, useRegex: Boolean): ((String) -> Boolean)? {
        if (query.isBlank()) return null
        return if (useRegex) {
            val options = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
            val regex = try { Regex(query, options) } catch (_: Exception) { return null }
            { name -> regex.containsMatchIn(name) }
        } else {
            { name -> name.contains(query, ignoreCase = !caseSensitive) }
        }
    }

    private fun guessMimeType(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "mp4" -> "video/mp4"
            "mp3" -> "audio/mpeg"
            "pdf" -> "application/pdf"
            "zip" -> "application/zip"
            "txt" -> "text/plain"
            "json" -> "application/json"
            "xml" -> "application/xml"
            "html" -> "text/html"
            "apk" -> "application/vnd.android.package-archive"
            "dex" -> "application/x-dex"
            "so" -> "application/x-sharedlib"
            else -> "application/octet-stream"
        }
    }
}
