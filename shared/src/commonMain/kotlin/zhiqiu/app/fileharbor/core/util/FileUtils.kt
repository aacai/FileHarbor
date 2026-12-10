package zhiqiu.app.fileharbor.core.util

import zhiqiu.app.fileharbor.core.saf.getSafParentPath
import zhiqiu.app.fileharbor.core.saf.isSafPath
import zhiqiu.app.fileharbor.core.saf.scanSafDirectory
import zhiqiu.app.fileharbor.getDefaultStoragePath
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.app.fileharbor.domain.model.HiddenKind
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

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
        if (FtpPathUtils.isFtpPath(path)) {
            return FtpPathUtils.getParentPath(path) != null
        }
        if (isSafPath(path)) {
            return getSafParentPath(path) != null
        }
        return File(path).parent != null
    }

    fun copyFile(source: File, destDir: File): File {
        val dest = File(destDir, source.name)
        if (source.isDirectory) {
            dest.mkdirs()
            source.listFiles()?.forEach { child ->
                copyFile(child, dest)
            }
        } else {
            copyFileContent(source, dest)
        }
        return dest
    }

    /**
     * 优先使用 NIO [Files.copy]（Linux copy_file_range / macOS APFS clonefile 等零拷贝/CoW），
     * 不可用时回退到 [FileChannel.transferTo]。
     */
    fun copyFileContent(source: File, dest: File) {
        dest.parentFile?.mkdirs()
        runCatching {
            Files.copy(
                source.toPath(),
                dest.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.COPY_ATTRIBUTES,
            )
        }.getOrElse {
            FileInputStream(source).use { fis ->
                FileOutputStream(dest).use { fos ->
                    fis.channel.transferTo(0, source.length(), fos.channel)
                }
            }
        }
    }

    fun moveFile(source: File, destDir: File): File {
        val dest = File(destDir, source.name)
        if (source.renameTo(dest)) return dest
        val copied = copyFile(source, destDir)
        source.deleteRecursively()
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
