package zhiqiu.app.fileharbor.core.util

/**
 * 虚拟根目录的哨兵路径。这类路径不对应真实文件系统条目，而是让 ViewModel 切换到
 * 特殊数据源（类似 ftp:// 与 content://）。使用独立 scheme，避免与真实路径冲突。
 */
object VirtualRootPaths {
    /** Windows「此电脑」：展示所有磁盘盘符的根。 */
    const val COMPUTER = "fileharbor://computer"

    fun isComputer(path: String): Boolean = path == COMPUTER

    /**
     * 本地盘符根（如 `C:\`、`D:/`）。用于从盘符内返回「此电脑」。
     */
    fun isWindowsDriveRoot(path: String): Boolean {
        val p = path.replace('/', '\\')
        return p.length == 3 && p[0].isLetter() && p[1] == ':' && p[2] == '\\'
    }
}
