package zhiqiu.app.fileobservers.core.ftp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.remote.RemoteFileManager
import zhiqiu.app.fileobservers.core.util.FtpPathUtils
import zhiqiu.app.fileobservers.data.FtpMountRepository
import zhiqiu.app.fileobservers.getTempDir
import java.io.File

/**
 * FTP 文件本地缓存与回写辅助类。
 * 将 FTP/SFTP 路径透明地下载为本地临时文件，供预览/编辑使用；
 * 编辑保存后再把临时文件上传回原 FTP 路径。
 */
object FtpFileResolver {

    var repository: FtpMountRepository? = null

    private val ftpToTemp = mutableMapOf<String, File>()
    private val tempToFtp = mutableMapOf<String, String>()

    /**
     * 将 FTP 路径解析为本地临时文件。已缓存且文件仍存在时直接返回缓存。
     *
     * @param totalBytes 文件总字节数，用于计算进度；未知时传 -1。
     * @param onProgress 下载进度回调，参数为 (已读字节, 总字节, 速度 bytes/s)。
     */
    suspend fun resolve(
        ftpPath: String,
        totalBytes: Long = -1,
        onProgress: FtpProgressCallback? = null
    ): File? {
        ftpToTemp[ftpPath]?.takeIf { it.exists() }?.let { return it }

        val repo = repository ?: return null
        val mountId = FtpPathUtils.getMountId(ftpPath) ?: return null
        val remotePath = FtpPathUtils.getRemotePath(ftpPath)
        val mount = repo.getById(mountId) ?: return null

        val name = ftpPath.substringAfterLast('/').takeIf { it.isNotBlank() } ?: "ftp_file"
        val hash = ftpPath.hashCode().toString(16).padStart(8, '0')
        val tempDir = File(getTempDir(), "ftp_cache").apply { mkdirs() }
        val tempFile = File(tempDir, "${hash}_$name")

        return try {
            withContext(Dispatchers.IO) {
                RemoteFileManager.downloadFile(mount, remotePath, tempFile, totalBytes, onProgress).getOrThrow()
            }
            ftpToTemp[ftpPath] = tempFile
            tempToFtp[tempFile.absolutePath] = ftpPath
            tempFile
        } catch (e: Exception) {
            null
        }
    }

    /**
     * 如果 [tempPath] 是 FTP 缓存文件，返回其原始 FTP 路径。
     */
    fun getOriginalFtpPath(tempPath: String): String? = tempToFtp[tempPath]

    /**
     * 如果 [tempPath] 是 FTP 缓存文件，将其上传回对应的原始 FTP 路径。
     */
    suspend fun uploadBack(tempPath: String): Boolean {
        val ftpPath = tempToFtp[tempPath] ?: return false
        val repo = repository ?: return false
        val mountId = FtpPathUtils.getMountId(ftpPath) ?: return false
        val remotePath = FtpPathUtils.getRemotePath(ftpPath)
        val mount = repo.getById(mountId) ?: return false
        val localFile = File(tempPath)

        return try {
            withContext(Dispatchers.IO) {
                RemoteFileManager.uploadFile(mount, remotePath, localFile).isSuccess
            }
        } catch (e: Exception) {
            false
        }
    }
}
