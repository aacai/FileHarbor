package zhiqiu.app.fileobservers.ui.screen.filelist

/**
 * 面包屑分段：label 为展示文本（不含分隔符），path 为该段对应的完整前缀路径（可直接用于导航）。
 */
data class BreadcrumbSegment(val label: String, val path: String)

/**
 * 将文件系统路径拆解为可点击的面包屑分段。纯函数，便于单测。
 *
 * 兼容三种形态：
 *  - Unix：/a/b/c -> ["/", "/a", "/a/b", "/a/b/c"]
 *  - Windows：C:\a\b -> ["C:\", "C:\a", "C:\a\b"]（盘符段不再拆分）
 *  - FTP/SFTP：ftp://12/path -> ["ftp://12", "ftp://12/path"]
 *  - 根目录 "/" 或末尾斜杠会被规范化为单段 / 忽略空段。
 */
fun splitPathForBreadcrumb(path: String): List<BreadcrumbSegment> {
    if (path.isBlank()) return emptyList()

    // Windows 盘符：C:\ 或 C:/
    val winDrive = Regex("""^([a-zA-Z]:)[\\/]?""").find(path)
    if (winDrive != null) {
        val drive = winDrive.groupValues[1] + "\\"
        val rest = path.removePrefix(winDrive.groupValues[1]).trimStart('/', '\\')
        val segs = mutableListOf(BreadcrumbSegment(drive, drive))
        var acc = drive
        for (part in rest.split('\\', '/').filter { it.isNotEmpty() }) {
            acc = acc + part + "\\"
            segs.add(BreadcrumbSegment(part, acc))
        }
        return segs
    }

    // FTP / SFTP：scheme://authority/rest
    val schemeMatch = Regex("""^(ftp|sftp)://([^/]+)""").find(path)
    if (schemeMatch != null) {
        val base = schemeMatch.value
        val rest = path.removePrefix(base).trimStart('/')
        val segs = mutableListOf(BreadcrumbSegment(base, base))
        var acc = base
        for (part in rest.split('/').filter { it.isNotEmpty() }) {
            acc = "$acc/$part"
            segs.add(BreadcrumbSegment(part, acc))
        }
        return segs
    }

    // Unix
    val norm = path.replace('\\', '/')
    if (norm == "/") return listOf(BreadcrumbSegment("/", "/"))
    val segs = mutableListOf<BreadcrumbSegment>()
    var acc = ""
    for (part in norm.split('/').filter { it.isNotEmpty() }) {
        acc += "/$part"
        segs.add(BreadcrumbSegment(part, acc))
    }
    return segs
}
