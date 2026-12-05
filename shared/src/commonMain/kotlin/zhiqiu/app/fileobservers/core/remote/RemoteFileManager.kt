package zhiqiu.app.fileobservers.core.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.ftp.FtpClientManager
import zhiqiu.app.fileobservers.core.ftp.FtpProgressCallback
import zhiqiu.app.fileobservers.core.webdav.WebDavClientManager
import zhiqiu.app.fileobservers.data.room.FtpMountEntity
import zhiqiu.app.fileobservers.domain.model.FileInfo
import java.io.File
import java.io.IOException

/**
 * 远端文件统一入口。FTP/SFTP 保持原有阻塞实现并在 IO 线程执行，
 * WebDAV 走 Ktor 挂起实现。
 */
object RemoteFileManager {

    fun isWebDav(mount: FtpMountEntity): Boolean =
        mount.protocol.equals("webdav", true) || mount.protocol.equals("webdavs", true)

    suspend fun testConnection(mount: FtpMountEntity): Result<Unit> =
        if (isWebDav(mount)) {
            WebDavClientManager.testConnection(mount)
        } else {
            withContext(Dispatchers.IO) { FtpClientManager.testConnection(mount) }
        }

    suspend fun listFiles(mount: FtpMountEntity, remotePath: String): Result<List<FileInfo>> =
        if (isWebDav(mount)) {
            WebDavClientManager.listFiles(mount, remotePath)
        } else {
            withContext(Dispatchers.IO) { FtpClientManager.listFiles(mount, remotePath) }
        }

    suspend fun downloadFile(
        mount: FtpMountEntity,
        remotePath: String,
        localFile: File,
        totalBytes: Long = -1,
        onProgress: FtpProgressCallback? = null,
    ): Result<Unit> =
        if (isWebDav(mount)) {
            WebDavClientManager.downloadFile(mount, remotePath, localFile, totalBytes, onProgress)
        } else {
            withContext(Dispatchers.IO) {
                FtpClientManager.downloadFile(mount, remotePath, localFile, totalBytes, onProgress)
            }
        }

    suspend fun uploadFile(
        mount: FtpMountEntity,
        remotePath: String,
        localFile: File,
        onProgress: FtpProgressCallback? = null,
    ): Result<Unit> =
        if (isWebDav(mount)) {
            WebDavClientManager.uploadFile(mount, remotePath, localFile, onProgress)
        } else {
            withContext(Dispatchers.IO) {
                FtpClientManager.uploadFile(mount, remotePath, localFile, onProgress)
            }
        }

    suspend fun mkdir(mount: FtpMountEntity, remotePath: String): Result<Unit> =
        if (isWebDav(mount)) {
            WebDavClientManager.mkdir(mount, remotePath)
        } else {
            runCatching { throw IOException("当前 FTP/SFTP 挂载暂不支持新建目录") }
        }

    suspend fun delete(mount: FtpMountEntity, remotePath: String): Result<Unit> =
        if (isWebDav(mount)) {
            WebDavClientManager.delete(mount, remotePath)
        } else {
            runCatching { throw IOException("当前 FTP/SFTP 挂载暂不支持删除") }
        }

    suspend fun rename(mount: FtpMountEntity, fromPath: String, toPath: String): Result<Unit> =
        if (isWebDav(mount)) {
            WebDavClientManager.rename(mount, fromPath, toPath)
        } else {
            runCatching { throw IOException("当前 FTP/SFTP 挂载暂不支持重命名") }
        }
}
