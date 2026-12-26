package zhiqiu.app.fileharbor.core.util

import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.isActive
import net.lingala.zip4j.ZipFile
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.archivers.zip.ZipFile as CommonsZipFile
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import org.apache.commons.compress.compressors.zstandard.ZstdCompressorInputStream
import zhiqiu.app.fileharbor.core.archive.ArchiveManager
import zhiqiu.app.fileharbor.core.archive.Iso9660Archive
import zhiqiu.app.fileharbor.domain.model.FileInfo
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream
import java.io.RandomAccessFile
import java.io.SequenceInputStream
import java.nio.channels.SeekableByteChannel
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

object FileSearchEngine {

    private class SearchLimitReached : RuntimeException()

    /** 统一搜索入口：按 [SearchRequest.scope] 分流，支持文件名 + 内容组合，并上报进度。 */
    fun search(
        request: SearchRequest,
        onProgress: (DeepSearchProgress) -> Unit
    ): Flow<FileInfo> = channelFlow {
        // The filesystem visitor is synchronous. Blocking at the channel boundary
        // applies backpressure and preserves every match when the UI is busy.
        val sendFile: (FileInfo) -> Boolean = { trySendBlocking(it).isSuccess }
        val nameMatcher = buildNameMatcher(request)
        val contentMatcher = buildContentMatcher(request)

        var scanned = 0
        var found = 0
        var reachedLimit = false
        var lastReportedScan = 0
        val onScan: (String) -> Unit = { path ->
            scanned++
            // Directory walkers can visit hundreds of thousands of entries. Reporting
            // every entry creates avoidable allocations and UI work, while the VM
            // already throttles the progress stream to 100 ms.
            if (scanned - lastReportedScan >= 32) {
                lastReportedScan = scanned
                onProgress(DeepSearchProgress(scanned, found, path))
            }
            if (reachedLimit) throw SearchLimitReached()
        }
        val emit: (FileInfo) -> Unit = { file ->
            if (found < request.maxResults) {
                if (sendFile(file)) {
                    found++
                    if (found >= request.maxResults) reachedLimit = true
                    onProgress(DeepSearchProgress(scanned, found))
                }
            }
        }

        try {
            when (val scope = request.scope) {
                is SearchScope.Local -> searchLocalContent(
                rootDir = scope.rootDir,
                request = request,
                nameMatcher = nameMatcher,
                contentMatcher = contentMatcher,
                onScan = onScan,
                emit = emit,
                shouldStop = { reachedLimit }
            )
                is SearchScope.Archive -> searchArchiveContent(
                archivePath = scope.archivePath,
                password = scope.password,
                request = request,
                nameMatcher = nameMatcher,
                contentMatcher = contentMatcher,
                onScan = onScan,
                onContentUnsupported = { onProgress(DeepSearchProgress(scanned, found, null, contentUnsupported = true)) },
                emit = emit
            )
                is SearchScope.FtpCached -> searchCachedContent(
                cachedFiles = scope.cachedFiles,
                nameMatcher = nameMatcher,
                contentMatcher = contentMatcher,
                onScan = onScan,
                emit = emit
                )
            }
        } catch (_: SearchLimitReached) {
            // The requested result limit is a normal successful completion.
        }
        onProgress(DeepSearchProgress(scanned, found))
    }

    // ---------- 文件名匹配器 ----------

    private fun buildNameMatcher(request: SearchRequest): ((String) -> Boolean)? {
        val q = request.nameQuery
        if (q.isBlank()) return null
        if (request.useRegex) {
            val options = if (request.caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
            val regex = try {
                Regex(q, options)
            } catch (_: Exception) {
                return null
            }
            return { name -> regex.containsMatchIn(name) }
        }
        val m = SubstringMatcher(q, ignoreCase = !request.caseSensitive)
        return { name -> m.matches(name) }
    }

    private fun buildContentMatcher(request: SearchRequest): ByteSubstringMatcher? {
        val q = request.contentQuery
        if (q.isNullOrBlank()) return null
        return ByteSubstringMatcher(q.toByteArray(Charsets.UTF_8), ignoreCase = !request.caseSensitive)
    }

    // ---------- 本地目录（文件名 + 内容） ----------

    private fun ProducerScope<FileInfo>.searchLocalContent(
        rootDir: String,
        request: SearchRequest,
        nameMatcher: ((String) -> Boolean)?,
        contentMatcher: ByteSubstringMatcher?,
        onScan: (String) -> Unit,
        emit: (FileInfo) -> Unit,
        shouldStop: () -> Boolean = { false }
    ) {
        val root = Path.of(rootDir)
        if (!Files.isDirectory(root)) return

        Files.walkFileTree(root, object : SimpleFileVisitor<Path>() {
            override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult {
                if (!isActive || shouldStop()) return FileVisitResult.TERMINATE
                if (dir == root) return FileVisitResult.CONTINUE
                // 内容搜索下目录无内容，跳过
                if (contentMatcher != null) return FileVisitResult.CONTINUE
                val dname = dir.fileName?.toString() ?: return FileVisitResult.CONTINUE
                if (nameMatcher == null || nameMatcher(dname)) {
                    onScan(dir.toString())
                    val f = dir.toFile()
                    emit(
                        FileInfo(
                            name = dname,
                            path = f.absolutePath,
                            size = 0L,
                            lastModified = attrs.lastModifiedTime().toMillis(),
                            isDirectory = true,
                            mimeType = "inode/directory"
                        )
                    )
                }
                return FileVisitResult.CONTINUE
            }

            override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                if (!isActive || shouldStop()) return FileVisitResult.TERMINATE
                val fname = file.fileName?.toString() ?: return FileVisitResult.CONTINUE
                onScan(file.toString())
                if (nameMatcher != null && !nameMatcher(fname)) return FileVisitResult.CONTINUE
                if (contentMatcher != null) {
                    if (attrs.size() > request.maxFileSizeBytes) return FileVisitResult.CONTINUE
                    val matched = try {
                        FileInputStream(file.toFile()).buffered().use {
                            matchContent(it, fname, contentMatcher, request.onlyTextFiles, request.maxFileSizeBytes)
                        }
                    } catch (_: IOException) {
                        false
                    }
                    if (!matched) return FileVisitResult.CONTINUE
                }
                val f = file.toFile()
                emit(
                    FileInfo(
                        name = fname,
                        path = f.absolutePath,
                        size = attrs.size(),
                        lastModified = attrs.lastModifiedTime().toMillis(),
                        isDirectory = false,
                        mimeType = guessMimeType(fname)
                    )
                )
                return FileVisitResult.CONTINUE
            }

            override fun visitFileFailed(file: Path, exc: IOException?): FileVisitResult {
                return FileVisitResult.CONTINUE
            }
        })
    }

    // ---------- 压缩包（文件名 + 内容） ----------

    private fun ProducerScope<FileInfo>.searchArchiveContent(
        archivePath: String,
        password: String?,
        request: SearchRequest,
        nameMatcher: ((String) -> Boolean)?,
        contentMatcher: ByteSubstringMatcher?,
        onScan: (String) -> Unit,
        onContentUnsupported: () -> Unit,
        emit: (FileInfo) -> Unit
    ) {
        val file = File(archivePath)
        if (!file.isFile) return
        val lower = file.name.lowercase()
        // 内容 magic 校验，防止任意文件改后缀后被当作压缩包解析（搜索同样适用）
        val expected = when {
            isZipLike(lower) -> ArchiveContainer.ZIP
            lower.endsWith(".7z") -> ArchiveContainer.SEVEN_Z
            lower.endsWith(".iso") -> ArchiveContainer.ISO
            lower.endsWith(".tar.gz") || lower.endsWith(".tgz") -> ArchiveContainer.GZIP
            lower.endsWith(".tar.bz2") || lower.endsWith(".tbz2") -> ArchiveContainer.BZIP2
            lower.endsWith(".tar.xz") || lower.endsWith(".txz") -> ArchiveContainer.XZ
            lower.endsWith(".tar.zst") -> ArchiveContainer.ZSTD
            lower.endsWith(".tar") -> ArchiveContainer.TAR
            else -> null
        } ?: return
        val container = runCatching { InstallerFormatVerifier.sniffArchiveContainer(file) }.getOrDefault(ArchiveContainer.UNKNOWN)
        if (container != expected && !(expected == ArchiveContainer.TAR && container == ArchiveContainer.UNKNOWN)) return
        when {
            isZipLike(lower) -> searchZipEntriesContent(file, password, request, nameMatcher, contentMatcher, onScan, emit)
            lower.endsWith(".7z") -> searchSevenZEntriesContent(file, password, request, nameMatcher, contentMatcher, onScan, emit)
            lower.endsWith(".iso") -> {
                if (contentMatcher != null) onContentUnsupported()
                searchIsoEntriesNameOnly(file, nameMatcher, onScan, emit)
            }
            isTarLike(lower) -> searchTarEntriesContent(file, request, nameMatcher, contentMatcher, onScan, emit)
        }
    }

    private fun ProducerScope<FileInfo>.searchZipEntriesContent(
        archiveFile: File,
        password: String?,
        request: SearchRequest,
        nameMatcher: ((String) -> Boolean)?,
        contentMatcher: ByteSubstringMatcher?,
        onScan: (String) -> Unit,
        emit: (FileInfo) -> Unit
    ) {
        if (ArchiveManager.zipNeedsCommonsFallback(archiveFile)) {
            searchZipCommonsEntriesContent(
                archiveFile, request, nameMatcher, contentMatcher, onScan, emit
            )
            return
        }
        val zipFile = if (password.isNullOrBlank()) ZipFile(archiveFile) else ZipFile(archiveFile, password.toCharArray())
        zipFile.use { zf ->
            zf.fileHeaders.forEach { header ->
                if (!isActive) return
                val entryName = header.fileName.trimEnd('/')
                val name = entryName.substringAfterLast('/')
                if (name.isBlank()) return@forEach
                onScan(entryName)
                if (nameMatcher != null && !nameMatcher(name)) return@forEach
                if (contentMatcher != null) {
                    if (header.isDirectory) return@forEach
                    if (header.uncompressedSize > request.maxFileSizeBytes) return@forEach
                    val matched = try {
                        zf.getInputStream(header).buffered().use {
                            matchContent(it, name, contentMatcher, request.onlyTextFiles, request.maxFileSizeBytes)
                        }
                    } catch (_: IOException) {
                        false
                    }
                    if (!matched) return@forEach
                }
                emit(
                    FileInfo(
                        name = name,
                        path = entryName,
                        size = if (header.isDirectory) 0L else header.uncompressedSize,
                        lastModified = header.lastModifiedTimeEpoch,
                        isDirectory = header.isDirectory,
                        mimeType = if (header.isDirectory) "inode/directory" else guessMimeType(name)
                    )
                )
            }
        }
    }

    private fun ProducerScope<FileInfo>.searchZipCommonsEntriesContent(
        archiveFile: File,
        request: SearchRequest,
        nameMatcher: ((String) -> Boolean)?,
        contentMatcher: ByteSubstringMatcher?,
        onScan: (String) -> Unit,
        emit: (FileInfo) -> Unit
    ) {
        CommonsZipFile(archiveFile).use { zf ->
            val en = zf.entries
            while (en.hasMoreElements()) {
                if (!isActive) return
                val entry = en.nextElement()
                val entryName = entry.name.trimEnd('/')
                val name = entryName.substringAfterLast('/')
                if (name.isBlank()) continue
                onScan(entryName)
                if (nameMatcher != null && !nameMatcher(name)) continue
                if (contentMatcher != null) {
                    if (entry.isDirectory) continue
                    if (entry.size.coerceAtLeast(0) > request.maxFileSizeBytes) continue
                    val matched = try {
                        zf.getInputStream(entry).buffered().use {
                            matchContent(it, name, contentMatcher, request.onlyTextFiles, request.maxFileSizeBytes)
                        }
                    } catch (_: IOException) {
                        false
                    }
                    if (!matched) continue
                }
                emit(
                    FileInfo(
                        name = name,
                        path = entryName,
                        size = if (entry.isDirectory) 0L else entry.size.coerceAtLeast(0),
                        lastModified = entry.lastModifiedDate?.time ?: 0L,
                        isDirectory = entry.isDirectory,
                        mimeType = if (entry.isDirectory) "inode/directory" else guessMimeType(name)
                    )
                )
            }
        }
    }

    private fun ProducerScope<FileInfo>.searchSevenZEntriesContent(
        archiveFile: File,
        password: String?,
        request: SearchRequest,
        nameMatcher: ((String) -> Boolean)?,
        contentMatcher: ByteSubstringMatcher?,
        onScan: (String) -> Unit,
        emit: (FileInfo) -> Unit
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
                    if (name.isBlank()) return@forEach
                    onScan(entryName)
                    if (nameMatcher != null && !nameMatcher(name)) return@forEach
                    if (contentMatcher != null) {
                        if (entry.isDirectory) return@forEach
                        if (entry.size > request.maxFileSizeBytes) return@forEach
                        val matched = try {
                            sf.getInputStream(entry).buffered().use {
                                matchContent(it, name, contentMatcher, request.onlyTextFiles, request.maxFileSizeBytes)
                            }
                        } catch (_: IOException) {
                            false
                        }
                        if (!matched) return@forEach
                    }
                    emit(
                        FileInfo(
                            name = name,
                            path = entryName,
                            size = if (entry.isDirectory) 0L else entry.size,
                            lastModified = entry.lastModifiedDate?.time ?: 0L,
                            isDirectory = entry.isDirectory,
                            mimeType = if (entry.isDirectory) "inode/directory" else guessMimeType(name)
                        )
                    )
                }
            }
        }
    }

    private fun ProducerScope<FileInfo>.searchTarEntriesContent(
        archiveFile: File,
        request: SearchRequest,
        nameMatcher: ((String) -> Boolean)?,
        contentMatcher: ByteSubstringMatcher?,
        onScan: (String) -> Unit,
        emit: (FileInfo) -> Unit
    ) {
        openTarInputStream(archiveFile).use { tarIn ->
            var entry = tarIn.nextEntry
            while (entry != null) {
                if (!isActive) return
                val entryName = entry.name.trimEnd('/')
                val name = entryName.substringAfterLast('/')
                if (name.isNotBlank()) {
                    onScan(entryName)
                    if (nameMatcher == null || nameMatcher(name)) {
                        if (contentMatcher != null) {
                            if (entry.isDirectory) {
                                entry = tarIn.nextEntry
                                continue
                            }
                            if (entry.size > request.maxFileSizeBytes) {
                                entry = tarIn.nextEntry
                                continue
                            }
                            val matched = try {
                                // tar 条目必须被完整消费以保持流对齐；用条目大小作为上限
                                matchContent(tarIn, name, contentMatcher, request.onlyTextFiles, entry.size.coerceAtLeast(0))
                            } catch (_: IOException) {
                                false
                            }
                            if (!matched) {
                                entry = tarIn.nextEntry
                                continue
                            }
                        }
                        emit(
                            FileInfo(
                                name = name,
                                path = entryName,
                                size = if (entry.isDirectory) 0L else entry.size,
                                lastModified = entry.lastModifiedDate?.time ?: 0L,
                                isDirectory = entry.isDirectory,
                                mimeType = if (entry.isDirectory) "inode/directory" else guessMimeType(name)
                            )
                        )
                    }
                }
                entry = tarIn.nextEntry
            }
        }
    }

    private fun ProducerScope<FileInfo>.searchIsoEntriesNameOnly(
        archiveFile: File,
        nameMatcher: ((String) -> Boolean)?,
        onScan: (String) -> Unit,
        emit: (FileInfo) -> Unit
    ) {
        Iso9660Archive.listAllEntries(archiveFile).forEach { entry ->
            if (!isActive) return
            if (nameMatcher != null && !nameMatcher(entry.name)) return@forEach
            onScan(entry.path)
            emit(
                FileInfo(
                    name = entry.name,
                    path = entry.path,
                    size = entry.size,
                    lastModified = entry.lastModified,
                    isDirectory = entry.isDirectory,
                    mimeType = if (entry.isDirectory) "inode/directory" else guessMimeType(entry.name)
                )
            )
        }
    }

    // ---------- FTP（仅缓存文件名） ----------

    private fun ProducerScope<FileInfo>.searchCachedContent(
        cachedFiles: List<FileInfo>,
        nameMatcher: ((String) -> Boolean)?,
        contentMatcher: ByteSubstringMatcher?,
        onScan: (String) -> Unit,
        emit: (FileInfo) -> Unit
    ) {
        // FTP 不支持内容搜索：contentMatcher 被忽略（UI 已灰显内容框）
        for (file in cachedFiles) {
            if (!isActive) return
            onScan(file.path)
            if (nameMatcher == null || nameMatcher(file.name)) {
                emit(file)
            }
        }
    }

    // ---------- 内容匹配（流式，跨缓冲边界） ----------

    private fun matchContent(
        input: InputStream,
        fileName: String,
        matcher: ByteSubstringMatcher,
        onlyText: Boolean,
        maxBytes: Long
    ): Boolean {
        if (onlyText) {
            val probe = ByteArray(8192)
            val n = input.read(probe)
            if (n <= 0) return false
            if (!isLikelyTextFile(fileName, probe, n)) return false
            val combined = SequenceInputStream(ByteArrayInputStream(probe, 0, n), input)
            return combined.streamContains(matcher, maxBytes = maxBytes)
        }
        return input.streamContains(matcher, maxBytes = maxBytes)
    }

    // ---------- 工具 ----------

    private fun isZipLike(lower: String): Boolean =
        lower.endsWith(".zip") || lower.endsWith(".apk") || lower.endsWith(".jar") || lower.endsWith(".aar")

    private fun isTarLike(lower: String): Boolean =
        lower.endsWith(".tar") || lower.endsWith(".tar.gz") || lower.endsWith(".tgz") ||
            lower.endsWith(".tar.bz2") || lower.endsWith(".tbz2") ||
            lower.endsWith(".tar.xz") || lower.endsWith(".txz") ||
            lower.endsWith(".tar.zst")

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
