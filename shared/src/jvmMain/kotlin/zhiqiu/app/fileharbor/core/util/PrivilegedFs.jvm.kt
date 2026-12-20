package zhiqiu.app.fileharbor.core.util

import zhiqiu.app.fileharbor.domain.model.FileInfo
import java.io.File
import java.nio.file.Files
import java.nio.file.Paths
import java.nio.file.attribute.PosixFilePermission

/**
 * Desktop：普通 listFiles 失败时的回退。
 * - Windows「此电脑」（`/` / `\`）：[File.listRoots]
 * - NIO directory stream / shell `ls`·`dir`
 * - 对 `/` 与用户主目录：探测常见特殊文件夹名
 */
actual fun tryFallbackListDirectory(path: String): List<FileInfo>? =
    DesktopFallbackFs.listDirectory(path)

actual fun listFileSystemRoots(): List<FileInfo> = DesktopFallbackFs.listDrives()

actual fun requestPrivilegedAccess() = Unit

actual fun describePermissionProblem(path: String): String? {
    val os = System.getProperty("os.name").orEmpty().lowercase()
    val isMac = os.contains("mac") || os.contains("darwin")
    if (os.contains("win")) return null
    val dir = File(path)
    if (!dir.exists() || !dir.isDirectory) return null
    return runCatching {
        val p = dir.toPath()
        val owner = Files.getOwner(p).name
        val perms = Files.getPosixFilePermissions(p)
        val current = System.getProperty("user.name").orEmpty()
        val ownerCanRead = perms.contains(PosixFilePermission.OWNER_READ)
        val ownerCanExecute = perms.contains(PosixFilePermission.OWNER_EXECUTE)
        val groupCanRead = perms.contains(PosixFilePermission.GROUP_READ)
        val otherCanRead = perms.contains(PosixFilePermission.OTHERS_READ)
        when {
            owner == "root" && owner != current && !groupCanRead && !otherCanRead -> "ROOT_ONLY"
            isMac && owner == current && ownerCanRead && ownerCanExecute -> "TCC"
            else -> "DESKTOP"
        }
    }.getOrNull()
}

actual fun rootLaunchCommand(): String? {
    val os = System.getProperty("os.name").orEmpty().lowercase()
    if (os.contains("win")) return null
    val appPath = System.getProperty("jpackage.app-path").orEmpty()
    if (appPath.isNotBlank()) {
        return if (os.contains("mac") || os.contains("darwin")) {
            "sudo '$appPath'"
        } else {
            "sudo -E '$appPath'"
        }
    }
    return if (os.contains("mac") || os.contains("darwin")) {
        "sudo '/Applications/zhiqiu.app.fileharbor.app/Contents/MacOS/zhiqiu.app.fileharbor'"
    } else {
        "sudo -E '/opt/zhiqiu.app.fileharbor/bin/zhiqiu.app.fileharbor'"
    }
}

internal object DesktopFallbackFs {
    private val osName: String =
        System.getProperty("os.name").orEmpty().lowercase()

    private val isWindows: Boolean = osName.contains("win")

    /** Unix/macOS 根下常见项（沙盒偶发无法 list `/` 时探测）。 */
    private val WELL_KNOWN_UNIX_ROOT =
        listOf(
            "Applications", "Library", "System", "Users", "Volumes",
            "bin", "cores", "dev", "etc", "home", "opt", "private",
            "sbin", "tmp", "usr", "var",
        )

    /** 用户主目录下常见特殊文件夹（含 Windows / macOS）。 */
    private val WELL_KNOWN_HOME =
        listOf(
            "Desktop", "Documents", "Downloads", "Movies", "Music",
            "Pictures", "Public", "Library", "Applications",
            "AppData", "OneDrive", "Favorites", "Links", "Videos",
            "3D Objects", "Contacts", "Saved Games", "Searches",
        )

    /** 列举 Windows 磁盘盘符（含网络映射盘）。非 Windows 返回空。 */
    fun listDrives(): List<FileInfo> {
        if (!isWindows) return emptyList()
        return File.listRoots().map { root ->
            toFileInfo(root).copy(
                totalSpace = runCatching { root.totalSpace }.getOrDefault(0L),
                freeSpace = runCatching { root.freeSpace }.getOrDefault(0L),
            )
        }
    }

    fun listDirectory(path: String): List<FileInfo>? {
        val raw = path.trim()
        if (isComputerRoot(raw)) {
            return listDrives().takeIf { it.isNotEmpty() }
        }

        listViaNio(raw)?.let { return it }
        listViaShell(raw)?.let { return it }
        listViaProbe(raw)?.let { return it }
        // Windows：盘符根偶发 list 失败时再试 listRoots 子集匹配
        if (isWindows && looksLikeDriveRoot(raw)) {
            File.listRoots()
                .firstOrNull { it.absolutePath.equals(File(raw).absolutePath, ignoreCase = true) }
                ?.listFiles()
                ?.map { toFileInfo(it) }
                ?.let { return it }
        }
        return null
    }

    /** Windows 用 `/` 或 `\` 表示「此电脑」。 */
    private fun isComputerRoot(path: String): Boolean {
        if (!isWindows) return false
        val n = path.replace('/', '\\').trimEnd('\\')
        return n.isEmpty() || n == "\\" || path == "/" || path == "\\"
    }

    private fun looksLikeDriveRoot(path: String): Boolean =
        path.matches(Regex("""^[A-Za-z]:[\\/]?$"""))

    private fun listViaNio(path: String): List<FileInfo>? =
        runCatching {
            val p = Paths.get(path)
            if (!Files.isDirectory(p)) return@runCatching null
            Files.newDirectoryStream(p).use { stream ->
                stream.map { toFileInfo(it.toFile()) }.toList()
            }
        }.getOrNull()

    private fun listViaShell(path: String): List<FileInfo>? {
        val text =
            runCatching {
                val pb =
                    if (isWindows) {
                        ProcessBuilder("cmd", "/c", "dir", "/b", "/a", path)
                    } else {
                        ProcessBuilder("ls", "-1A", "--", path)
                    }
                pb.redirectErrorStream(true)
                val proc = pb.start()
                val out = proc.inputStream.bufferedReader().readText()
                if (proc.waitFor() != 0) return@runCatching null
                out
            }.getOrNull() ?: return null

        val parent = File(path)
        val names =
            text.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && it != "." && it != ".." }
                .filterNot {
                    it.startsWith("ls:") ||
                        it.contains("Access is denied", ignoreCase = true) ||
                        it.contains("Permission denied", ignoreCase = true)
                }
                .toList()
        if (names.isEmpty()) return null
        return names.map { name -> toFileInfo(File(parent, name)) }
    }

    private fun listViaProbe(path: String): List<FileInfo>? {
        val dir = File(path)
        val normalized = path.trimEnd('/', '\\').ifEmpty { if (isWindows) return null else "/" }
        val home = System.getProperty("user.home").orEmpty()
        val candidates: List<String> =
            when {
                !isWindows && (normalized == "/" || normalized.isEmpty()) -> WELL_KNOWN_UNIX_ROOT
                home.isNotEmpty() &&
                    File(home).absolutePath.equals(dir.absolutePath, ignoreCase = isWindows) ->
                    WELL_KNOWN_HOME
                else -> return null
            }
        val found =
            candidates.mapNotNull { name ->
                val child = File(dir, name)
                if (runCatching { child.exists() }.getOrDefault(false)) toFileInfo(child) else null
            }
        return found.takeIf { it.isNotEmpty() }
    }

    private fun toFileInfo(file: File): FileInfo {
        val isDir = runCatching { file.isDirectory }.getOrDefault(false)
        return FileInfo(
            name = file.name.ifEmpty { file.path }, // C:\ 等盘符 name 可能为空
            path = file.absolutePath,
            size = if (isDir) 0L else runCatching { file.length() }.getOrDefault(0L),
            lastModified = runCatching { file.lastModified() }.getOrDefault(0L),
            isDirectory = isDir,
            mimeType = if (isDir) "inode/directory" else FileUtils.resolveMimeType(file),
            hiddenKind = FileUtils.hiddenKindOf(file),
        )
    }
}
