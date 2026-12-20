package zhiqiu.app.fileharbor.core.util

import zhiqiu.app.fileharbor.core.saf.getSafParentPath
import zhiqiu.app.fileharbor.core.saf.isSafPath
import zhiqiu.app.fileharbor.core.saf.scanSafDirectory
import zhiqiu.app.fileharbor.getDefaultStoragePath
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.app.fileharbor.domain.model.HiddenKind
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.IOException
import java.nio.file.DirectoryNotEmptyException
import java.nio.file.FileVisitResult
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.FileAlreadyExistsException
import java.nio.file.LinkOption
import java.nio.file.StandardCopyOption

internal enum class LocalConflictChoice { REPLACE, SKIP, KEEP_BOTH }

internal typealias LocalConflictResolver = suspend (source: File, target: File, canReplace: Boolean) -> LocalConflictChoice

object FileUtils {

    private val osJunkNames = setOf(
        ".DS_Store",
        ".Spotlight-V100",
        ".Trashes",
        ".fseventsd",
        ".VolumeIcon.icns",
        ".apdisk",
        ".AppleDB",
        ".AppleDesktop",
        ".AppleDouble",
        ".TemporaryItems",
        "Thumbs.db",
        "ehthumbs.db",
        "ehthumbs_vista.db",
        "desktop.ini",
        "\$RECYCLE.BIN",
        "System Volume Information",
    )

    fun isOsJunkName(name: String): Boolean =
        (name.startsWith("._") && name.length > 2) ||
            osJunkNames.any { it.equals(name, ignoreCase = true) }

    /**
     * 区分两种隐藏形式：点前缀名称与文件系统隐藏属性。
     * `File.isHidden()` 在 Unix/Android 上即点前缀，在 Windows 上读取 DOS 隐藏属性；
     * 因此排除点前缀后的结果就是纯粹的「系统属性隐藏」。
     */
    fun hiddenKindOf(file: File): HiddenKind {
        val byName = file.name.startsWith(".") && file.name != ".."
        val byAttribute = !byName && runCatching { file.isHidden }.getOrDefault(false)
        return when {
            byName -> HiddenKind.DOT_PREFIX
            byAttribute -> HiddenKind.OS_ATTRIBUTE
            else -> HiddenKind.NONE
        }
    }

    fun scanDirectory(dir: File): List<FileInfo> {
        // 可列则直接用；不可列/不存在时再走平台回退（Android `/`、Windows「此电脑」等）
        if (dir.exists() && dir.isDirectory) {
            val children = dir.listFiles()
            if (children != null) {
                return children.map { file ->
                    FileInfo(
                        name = file.name,
                        path = file.absolutePath,
                        size = if (file.isDirectory) 0L else file.length(),
                        lastModified = file.lastModified(),
                        isDirectory = file.isDirectory,
                        mimeType = resolveMimeType(file),
                        hiddenKind = hiddenKindOf(file),
                    )
                }
            }
        }
        // listFiles()==null 或虚拟根：平台回退；仍失败则无权限（勿当成空目录）
        val fallback = tryFallbackListDirectory(dir.path)
        if (fallback != null) return fallback
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        val diagnostic = describePermissionProblem(dir.path).orEmpty()
        throw SecurityException("listFiles null: ${dir.absolutePath};diagnostic=$diagnostic")
    }

    /** 本地 File 路径或 SAF content URI。 */
    fun scanDirectoryPath(path: String): List<FileInfo> {
        if (isSafPath(path)) return scanSafDirectory(path)
        return scanDirectory(File(path))
    }

    fun resolveMimeType(file: File): String {
        if (file.isDirectory) return "inode/directory"
        val extension = file.extension.lowercase()
        return MIME_TYPE_MAP[extension] ?: "application/octet-stream"
    }

    fun sortFiles(files: List<FileInfo>, field: SortField, order: SortOrder): List<FileInfo> {
        val fieldComparator = when (field) {
            SortField.NAME -> compareBy<FileInfo> { it.name.lowercase() }.thenBy { it.name }
            SortField.SIZE -> compareBy { it.size }
            SortField.LAST_MODIFIED -> compareBy { it.lastModified }
        }
        val comparator = compareBy<FileInfo> { !it.isDirectory }
            .then(fieldComparator.let { if (order == SortOrder.DESCENDING) it.reversed() else it })
        return files.sortedWith(comparator)
    }

    fun getExternalStoragePath(): String = getDefaultStoragePath()

    /**
     * 判断给定路径是否还有父目录（可用于“返回上一级”）
     * FTP/SFTP 路径使用 [FtpPathUtils] 解析，本地路径使用 [File.parent]
     */
    fun hasParentPath(path: String): Boolean {
        // 「此电脑」无上级；盘符根可返回「此电脑」
        if (VirtualRootPaths.isComputer(path)) return false
        if (VirtualRootPaths.isWindowsDriveRoot(path)) return true
        if (FtpPathUtils.isFtpPath(path)) {
            return FtpPathUtils.getParentPath(path) != null
        }
        if (isSafPath(path)) {
            return getSafParentPath(path) != null
        }
        return File(path).parent != null
    }

    internal suspend fun copyFile(
        source: File,
        destDir: File,
        copySlots: Semaphore,
        resolveConflict: LocalConflictResolver? = null,
        onBytesCopied: (Long) -> Unit,
    ): File = copyTree(source, destDir, copySlots, resolveConflict, onBytesCopied) {}

    private suspend fun copyTree(
        source: File,
        destDir: File,
        copySlots: Semaphore,
        resolveConflict: LocalConflictResolver?,
        onBytesCopied: (Long) -> Unit,
        onSkipped: (Path) -> Unit,
    ): File = coroutineScope {
        val sourcePath = source.absoluteFile.toPath().normalize()
        val dest = File(destDir, source.name)
        val destPath = dest.absoluteFile.toPath().normalize()
        val canonicalDestination = dest.canonicalFile.toPath()
        if (canonicalDestination.startsWith(source.canonicalFile.toPath())) {
            throw IOException("Cannot copy a file or directory into itself")
        }

        val files = Channel<CopyEntry>(16)
        repeat(4) {
            launch {
                for (entry in files) {
                    copySlots.withPermit {
                        copyWithProgress(entry.source.toFile(), entry.target.toFile(), entry.replace, onBytesCopied)
                    }
                }
            }
        }
        val ancestors = mutableSetOf<Path>()
        var copiedRoot = dest

        suspend fun visit(entry: Path, destination: Path) {
            ensureActive()
            val directory = Files.isDirectory(entry)
            val exists = Files.exists(destination, LinkOption.NOFOLLOW_LINKS)
            val merge = directory && Files.isDirectory(destination, LinkOption.NOFOLLOW_LINKS)
            val canReplace = !directory && !Files.isDirectory(destination, LinkOption.NOFOLLOW_LINKS)
            val choice = if (exists && !merge && resolveConflict != null) {
                resolveConflict(entry.toFile(), destination.toFile(), canReplace)
            } else null
            val target = when (choice) {
                LocalConflictChoice.SKIP -> {
                    onSkipped(entry)
                    return
                }
                LocalConflictChoice.KEEP_BOTH -> availableSibling(destination, directory)
                LocalConflictChoice.REPLACE -> {
                    if (!canReplace) throw FileAlreadyExistsException(destination.toString())
                    destination
                }
                null -> destination
            }

            if (entry == sourcePath) copiedRoot = target.toFile()
            if (directory) {
                val realPath = entry.toRealPath()
                if (realPath.startsWith(canonicalDestination) || !ancestors.add(realPath)) {
                    throw IOException("Cannot recursively copy directory: $entry")
                }
                try {
                    if (Files.isSymbolicLink(target)) throw FileAlreadyExistsException(target.toString())
                    if (!merge) Files.createDirectory(target)
                    Files.newDirectoryStream(entry).use { children ->
                        for (child in children) visit(child, target.resolve(child.fileName))
                    }
                } finally {
                    ancestors.remove(realPath)
                }
            } else {
                files.send(CopyEntry(entry, target, resolveConflict == null || choice == LocalConflictChoice.REPLACE))
            }
        }

        try {
            Files.createDirectories(destPath.parent)
            visit(sourcePath, destPath)
        } finally {
            files.close()
        }
        copiedRoot
    }

    private data class CopyEntry(val source: Path, val target: Path, val replace: Boolean)

    private fun availableSibling(path: Path, directory: Boolean): Path {
        val name = path.fileName.toString()
        val extensionStart = if (directory) -1 else name.lastIndexOf('.')
        val base = if (extensionStart > 0) name.substring(0, extensionStart) else name
        val extension = if (extensionStart > 0) name.substring(extensionStart) else ""
        var number = 2
        while (true) {
            val candidate = path.resolveSibling("$base ($number)$extension")
            if (!Files.exists(candidate, LinkOption.NOFOLLOW_LINKS)) return candidate
            number++
        }
    }

    private suspend fun copyWithProgress(source: File, dest: File, replace: Boolean, onBytesCopied: (Long) -> Unit) {
        val size = source.length()
        if (size < 8L * 1024 * 1024) {
            copyFileData(source, dest, replace)
            currentCoroutineContext().ensureActive()
            onBytesCopied(size)
            return
        }
        val pending = Files.createTempFile(dest.toPath().parent, ".copy-", ".part")
        try {
            trackFileGrowth(pending.toFile(), onBytesCopied) { copyToStagingFile(source, pending) }
            currentCoroutineContext().ensureActive()
            installCopy(pending, dest.toPath(), replace)
        } finally {
            Files.deleteIfExists(pending)
        }
    }

    fun copyFileContent(source: File, dest: File) {
        dest.parentFile?.let { Files.createDirectories(it.toPath()) }
        copyFileData(source, dest)
    }

    private fun copyFileData(source: File, dest: File, replace: Boolean = true) {
        val sourcePath = source.toPath()
        val target = dest.absoluteFile.toPath()
        val copyFailure = try {
            // The common case for small files needs neither a staging file nor a separate stat.
            Files.copy(sourcePath, target, StandardCopyOption.COPY_ATTRIBUTES)
            return
        } catch (existing: FileAlreadyExistsException) {
            if (!replace || Files.isDirectory(target, LinkOption.NOFOLLOW_LINKS)) throw existing
            if (!Files.isSymbolicLink(target) && Files.isSameFile(sourcePath, target)) return
            existing
        } catch (failure: IOException) {
            if (!source.isFile || Files.isDirectory(target, LinkOption.NOFOLLOW_LINKS)) throw failure
            failure
        }
        val pending = Files.createTempFile(target.parent, ".copy-", ".part")
        try {
            copyToStagingFile(source, pending)
            installCopy(pending, target, replace)
        } catch (failure: IOException) {
            failure.addSuppressed(copyFailure)
            throw failure
        } finally {
            Files.deleteIfExists(pending)
        }
    }

    private fun copyToStagingFile(source: File, pending: Path) {
        try {
            Files.copy(source.toPath(), pending, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES)
        } catch (copyFailure: IOException) {
            if (!source.isFile) throw copyFailure
            try {
                FileInputStream(source).use { input ->
                    FileOutputStream(pending.toFile()).use { output ->
                        val size = input.channel.size()
                        var copied = 0L
                        while (copied < size) {
                            val count = input.channel.transferTo(copied, size - copied, output.channel)
                            if (count == 0L) {
                                input.channel.position(copied)
                                copied += input.copyTo(output)
                                break
                            }
                            copied += count
                        }
                        if (copied != size) throw IOException("Incomplete copy: ${source.name}")
                    }
                }
                Files.setLastModifiedTime(pending, Files.getLastModifiedTime(source.toPath()))
            } catch (fallbackFailure: IOException) {
                fallbackFailure.addSuppressed(copyFailure)
                throw fallbackFailure
            }
        }
    }

    private fun installCopy(pending: Path, target: Path, replace: Boolean) {
        if (Files.isDirectory(target, LinkOption.NOFOLLOW_LINKS)) throw FileAlreadyExistsException(target.toString())
        if (replace) Files.move(pending, target, StandardCopyOption.REPLACE_EXISTING)
        else Files.move(pending, target)
    }

    internal suspend fun moveFile(
        source: File,
        destDir: File,
        copySlots: Semaphore,
        resolveConflict: LocalConflictResolver? = null,
        onBytesCopied: (Long) -> Unit,
    ): File {
        val dest = File(destDir, source.name)
        val sourcePath = source.absoluteFile.toPath().normalize()
        val target = dest.absoluteFile.toPath()
        if (source.canonicalFile == dest.canonicalFile) return dest
        if (resolveConflict == null && source.renameTo(dest)) return dest
        if (!Files.exists(target, LinkOption.NOFOLLOW_LINKS) &&
            Files.isDirectory(target.parent) &&
            Files.getFileStore(sourcePath) == Files.getFileStore(target.parent)
        ) {
            try {
                Files.move(sourcePath, target)
                return dest
            } catch (_: IOException) {
                // Resolve a destination that appeared during the rename in the copy path.
            }
        }
        val skipped = mutableSetOf<Path>()
        val copied = copyTree(source, destDir, copySlots, resolveConflict, onBytesCopied) { skipped.add(it) }
        currentCoroutineContext().ensureActive()
        Files.walkFileTree(sourcePath, object : SimpleFileVisitor<Path>() {
            override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult =
                if (dir in skipped) FileVisitResult.SKIP_SUBTREE else FileVisitResult.CONTINUE

            override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                if (file !in skipped && skipped.none { it.startsWith(file) }) Files.delete(file)
                return FileVisitResult.CONTINUE
            }

            override fun postVisitDirectory(dir: Path, error: IOException?): FileVisitResult {
                if (error != null) throw error
                try {
                    Files.delete(dir)
                } catch (notEmpty: DirectoryNotEmptyException) {
                    if (skipped.none { it.startsWith(dir) }) throw notEmpty
                }
                return FileVisitResult.CONTINUE
            }
        })
        return copied
    }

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
        "heic" to "image/heic",
        "heif" to "image/heif",
        "tiff" to "image/tiff",
        "tif" to "image/tiff",
        "avif" to "image/avif",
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
}

enum class SortField {
    NAME, SIZE, LAST_MODIFIED
}

enum class SortOrder {
    ASCENDING, DESCENDING
}

data class SortConfig(
    val field: SortField = SortField.NAME,
    val order: SortOrder = SortOrder.ASCENDING
)
