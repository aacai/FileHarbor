package zhiqiu.app.fileharbor.ui.screen.filelist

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

    // 「此电脑」虚拟根：单一面包屑段
    if (path == "fileharbor://computer") {
        return listOf(BreadcrumbSegment("此电脑", path))
    }

    // Android SAF content://…：面包屑只保留树根 + 当前名（中间层 URI 构建依赖平台 API）
    if (path.startsWith("content://", ignoreCase = true)) {
        if (!path.contains("/document/")) {
            return listOf(BreadcrumbSegment("SAF", path))
        }
        val tree = path.substringBefore("/document/")
        val docEncoded = path.substringAfterLast("/document/")
        val decoded =
            docEncoded
                .replace("%2F", "/", ignoreCase = true)
                .replace("%3A", ":", ignoreCase = true)
                .replace("+", " ")
        val leaf = decoded.substringAfterLast('/').substringAfterLast(':').ifBlank { "…" }
        return listOf(
            BreadcrumbSegment("SAF", tree),
            BreadcrumbSegment(leaf, path),
        )
    }

    // Windows 盘符：C:\ 或 C:/
    val winDrive = Regex("""^([a-zA-Z]:)[\\/]?""").find(path)
    if (winDrive != null) {
        val drive = winDrive.groupValues[1] + "\\"
        val rest = path.removePrefix(winDrive.groupValues[1]).trimStart('/', '\\')
        val parts = rest.split('\\', '/').filter { it.isNotEmpty() }
        val segs = mutableListOf(BreadcrumbSegment(drive, drive))
        parts.forEachIndexed { i, part ->
            // 前缀不带尾部分隔符：C:\a 而不是 C:\a\，导航与复制出来的路径才和规范写法一致
            segs.add(BreadcrumbSegment(part, drive + parts.take(i + 1).joinToString("\\")))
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
    val parts = norm.split('/').filter { it.isNotEmpty() }
    val segs = mutableListOf<BreadcrumbSegment>()
    // 根目录单独成段：否则 "/a/b" 没有任何一段能跳回文件系统根
    val root = if (norm.startsWith("/")) "/" else ""
    if (root.isNotEmpty()) segs.add(BreadcrumbSegment(root, root))
    parts.forEachIndexed { i, part ->
        segs.add(BreadcrumbSegment(part, root + parts.take(i + 1).joinToString("/")))
    }
    return segs
}
