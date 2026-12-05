package zhiqiu.app.fileobservers.core.util

/**
 * 远端挂载路径解析工具（FTP / SFTP / WebDAV / WebDAVs）
 */
object FtpPathUtils {
    private val FTP_PATTERN = Regex("^(ftp|sftp|webdav|webdavs)://(\\d+)/(.*)$")
    private val REMOTE_PREFIXES = listOf("ftp://", "sftp://", "webdav://", "webdavs://")

    /**
     * 检查路径是否为远端挂载路径。
     */
    fun isFtpPath(path: String): Boolean = REMOTE_PREFIXES.any { path.startsWith(it) }

    /** 语义化别名，供非 FTP 代码使用。 */
    fun isRemotePath(path: String): Boolean = isFtpPath(path)

    /**
     * 获取 FTP 路径的父路径
     * @return 父路径，如果已在根目录则返回 null
     */
    fun getParentPath(path: String): String? {
        val match = FTP_PATTERN.find(path) ?: return null
        val mountId = match.groupValues[2]
        val remotePath = match.groupValues[3]

        if (remotePath.isBlank()) return null

        val parentPath = remotePath.substringBeforeLast('/', "")
        return "${match.groupValues[1]}://$mountId/$parentPath"
    }

    /**
     * 从 FTP 路径中提取挂载 ID
     */
    fun getMountId(path: String): Long? {
        val match = FTP_PATTERN.find(path) ?: return null
        return match.groupValues[2].toLongOrNull()
    }

    /**
     * 从 FTP 路径中提取远程路径
     */
    fun getRemotePath(path: String): String {
        val match = FTP_PATTERN.find(path) ?: return "/"
        val remotePath = match.groupValues[3]
        return "/$remotePath".ifBlank { "/" }
    }

    /**
     * 从 FTP 路径中提取协议
     */
    fun getProtocol(path: String): String? {
        val match = FTP_PATTERN.find(path) ?: return null
        return match.groupValues[1]
    }

    /**
     * 构建 FTP 路径
     */
    fun buildPath(protocol: String, mountId: Long, remotePath: String): String {
        val normalizedRemote = remotePath.trimStart('/')
        return "$protocol://$mountId/$normalizedRemote"
    }
}
