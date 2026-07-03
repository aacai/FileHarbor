package zhiqiu.app.fileobservers.core.ftp

import org.apache.commons.net.ftp.FTPClient
import org.apache.commons.net.ftp.FTP
import org.apache.sshd.client.SshClient
import org.apache.sshd.sftp.client.SftpClient
import org.apache.sshd.sftp.client.SftpClientFactory
import zhiqiu.app.fileobservers.data.room.FtpMountEntity
import zhiqiu.app.fileobservers.domain.model.FileInfo
import java.io.IOException
import java.util.concurrent.TimeUnit

object FtpClientManager {

    fun testConnection(mount: FtpMountEntity): Result<Unit> {
        return try {
            when (mount.protocol) {
                "sftp" -> testConnectionSftp(mount)
                else -> testConnectionFtp(mount)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IOException(getErrorMessage(e), e))
        }
    }

    private fun testConnectionFtp(mount: FtpMountEntity) {
        val client = FTPClient()
        try {
            client.connectTimeout = 5_000
            client.connect(mount.host, mount.port)
            if (!client.login(mount.username.ifBlank { "anonymous" }, mount.password)) {
                throw IOException("登录失败：用户名或密码错误")
            }
        } finally {
            try { if (client.isConnected) client.disconnect() } catch (_: Exception) {}
        }
    }

    private fun testConnectionSftp(mount: FtpMountEntity) {
        val sshClient = SshClient.setUpDefaultClient()
        sshClient.start()
        try {
            val session = sshClient.connect(
                mount.username.ifBlank { "root" }, mount.host, mount.port
            ).verify(5_000, TimeUnit.MILLISECONDS).session
            if (mount.password.isNotBlank()) {
                session.addPasswordIdentity(mount.password)
            }
            session.auth().verify(5_000, TimeUnit.MILLISECONDS)
            session.close()
        } finally {
            sshClient.stop()
        }
    }

    fun listFiles(mount: FtpMountEntity, remotePath: String): Result<List<FileInfo>> {
        return try {
            val files = when (mount.protocol) {
                "sftp" -> listFilesSftp(mount, remotePath)
                else -> listFilesFtp(mount, remotePath)
            }
            Result.success(files)
        } catch (e: Exception) {
            Result.failure(IOException(getErrorMessage(e), e))
        }
    }

    private fun listFilesFtp(mount: FtpMountEntity, remotePath: String): List<FileInfo> {
        val client = FTPClient()
        try {
            client.connectTimeout = 10_000
            client.controlEncoding = "UTF-8"
            client.connect(mount.host, mount.port)

            if (!client.login(mount.username.ifBlank { "anonymous" }, mount.password)) {
                throw IOException("登录失败：用户名或密码错误")
            }
            client.enterLocalPassiveMode()
            client.setFileType(FTP.BINARY_FILE_TYPE)

            val normalizedPath = remotePath.ifBlank { "/" }
            val entries = client.listFiles(normalizedPath) ?: emptyArray()

            return entries
                .filter { it.name != "." && it.name != ".." }
                .map { entry ->
                    FileInfo(
                        name = entry.name,
                        path = "${mount.protocol}://${mount.id}${normalizedPath.trimEnd('/')}/${entry.name}",
                        size = entry.size,
                        lastModified = entry.timestamp?.timeInMillis ?: 0L,
                        isDirectory = entry.isDirectory,
                        mimeType = if (entry.isDirectory) "inode/directory" else guessMimeType(entry.name)
                    )
                }
                .sortedWith(compareBy<FileInfo> { !it.isDirectory }.thenBy { it.name.lowercase() })
        } finally {
            try {
                if (client.isConnected) client.disconnect()
            } catch (_: Exception) {}
        }
    }

    private fun listFilesSftp(mount: FtpMountEntity, remotePath: String): List<FileInfo> {
        val sshClient = SshClient.setUpDefaultClient()
        sshClient.start()
        try {
            val connectFuture = sshClient.connect(
                mount.username.ifBlank { "root" },
                mount.host,
                mount.port
            )
            val session = connectFuture.verify(10_000, TimeUnit.MILLISECONDS).session

            if (mount.password.isNotBlank()) {
                session.addPasswordIdentity(mount.password)
            }
            session.auth().verify(10_000, TimeUnit.MILLISECONDS)

            val sftpClient = SftpClientFactory.instance().createSftpClient(session)
            val normalizedPath = remotePath.ifBlank { "/" }

            try {
                val allEntries = sftpClient.readDir(normalizedPath).toList()

                return allEntries
                    .filter { entry ->
                        val name = entry.filename
                        name != "." && name != ".."
                    }
                    .map { entry ->
                        val attrs = entry.attributes
                        val name = entry.filename
                        FileInfo(
                            name = name,
                            path = "${mount.protocol}://${mount.id}${normalizedPath.trimEnd('/')}/$name",
                            size = attrs.size,
                            lastModified = attrs.modifyTime?.toMillis() ?: 0L,
                            isDirectory = attrs.isDirectory,
                            mimeType = if (attrs.isDirectory) "inode/directory" else guessMimeType(name)
                        )
                    }
                    .sortedWith(compareBy<FileInfo> { !it.isDirectory }.thenBy { it.name.lowercase() })
            } finally {
                sftpClient.close()
            }
        } finally {
            sshClient.stop()
        }
    }

    private fun guessMimeType(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "mp4" -> "video/mp4"
            "mp3" -> "audio/mpeg"
            "pdf" -> "application/pdf"
            "zip" -> "application/zip"
            "txt" -> "text/plain"
            "json" -> "application/json"
            "xml" -> "application/xml"
            "html" -> "text/html"
            "apk" -> "application/vnd.android.package-archive"
            else -> "application/octet-stream"
        }
    }

    private fun getErrorMessage(e: Exception): String {
        return when {
            e.message?.contains("Connection refused", true) == true ->
                "连接被拒绝：服务器未运行或端口错误"
            e.message?.contains("Connection timed out", true) == true ->
                "连接超时：服务器无响应"
            e.message?.contains("Unknown host", true) == true ->
                "未知主机：无法解析服务器地址"
            e.message?.contains("login", true) == true || e.message?.contains("auth", true) == true ->
                "认证失败：用户名或密码错误"
            e.message?.contains("No route to host", true) == true ->
                "无法连接到主机：网络不可达"
            e.message?.contains("Software caused connection abort", true) == true ->
                "连接中断：网络不稳定"
            else ->
                "连接失败：${e.message ?: "未知错误"}"
        }
    }
}
