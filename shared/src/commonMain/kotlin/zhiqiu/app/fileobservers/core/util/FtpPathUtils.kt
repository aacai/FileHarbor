package zhiqiu.app.fileobservers.core.util

/**
 * FTP/SFTP 路径解析工具
 * 统一管理 FTP 路径相关的正则表达式和操作
 */
object FtpPathUtils {
    private val FTP_PATTERN = Regex("^(ftp|sftp)://(\\d+)/(.*)$")

    /**
     * 检查路径是否为 FTP/SFTP 路径
     */
    fun isFtpPath(path: String): Boolean = path.startsWith("ftp://") || path.startsWith("sftp://")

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
