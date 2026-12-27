package zhiqiu.app.fileharbor.core.ftp
import zhiqiu.app.fileharbor.currentTimeMillis

import org.apache.commons.net.ftp.FTPClient
import org.apache.commons.net.ftp.FTP
import org.apache.sshd.client.SshClient
import org.apache.sshd.sftp.client.SftpClient
import org.apache.sshd.sftp.client.SftpClientFactory
import zhiqiu.app.fileharbor.data.room.FtpMountEntity
import zhiqiu.app.fileharbor.domain.model.FileInfo
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.TimeUnit

typealias FtpProgressCallback = (bytesRead: Long, totalBytes: Long, speedBytesPerSecond: Long) -> Unit

object FtpClientManager {

    fun testConnection(mount: FtpMountEntity): Result<Unit> {
        return try {
            when (mount.protocol) {
                "sftp" -> testConnectionSftp(mount)
                else -> testConnectionFtp(mount)
            }
            Result.success(Unit)
        } catch (e: IOException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(IOException(getErrorMessage(e), e))
        }
    }

    private fun testConnectionFtp(mount: FtpMountEntity) {
        if (RustFtp.available) {
            RustFtp.testConnection(mount)
            return
        }
        val client = FTPClient()
        try {
            client.connectTimeout = 5_000
            client.connect(mount.host, mount.port)
            if (!client.login(mount.username.ifBlank { "anonymous" }, mount.password)) {
                throw wrapFtpError(client, IOException("登录失败：用户名或密码错误"))
            }
        } catch (e: IOException) {
            throw e
        } catch (e: Exception) {
            throw wrapFtpError(client, e)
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
        } catch (e: IOException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(IOException(getErrorMessage(e), e))
        }
    }

    private fun listFilesFtp(mount: FtpMountEntity, remotePath: String): List<FileInfo> {
        val normalizedPath = remotePath.ifBlank { "/" }
        if (RustFtp.available) {
            RustFtp.listFields(mount, normalizedPath)?.let { fields ->
                return fields.asList().chunked(4).mapNotNull { (name, directory, size, modified) ->
                    if (name == "." || name == "..") return@mapNotNull null
                    val isDirectory = directory.toBoolean()
                    FileInfo(
                        name = name,
                        path = "${mount.protocol}://${mount.id}${normalizedPath.trimEnd('/')}/$name",
                        size = size.toLong(),
                        lastModified = modified.toLong(),
                        isDirectory = isDirectory,
                        mimeType = if (isDirectory) "inode/directory" else guessMimeType(name),
                    )
                }.sortedWith(compareBy<FileInfo> { !it.isDirectory }.thenBy { it.name.lowercase() })
            }
        }

        val client = FTPClient()
        try {
            client.connectTimeout = 10_000
            client.controlEncoding = "UTF-8"
            client.connect(mount.host, mount.port)

            if (!client.login(mount.username.ifBlank { "anonymous" }, mount.password)) {
                throw wrapFtpError(client, IOException("登录失败：用户名或密码错误"))
            }
            client.enterLocalPassiveMode()
            client.setFileType(FTP.BINARY_FILE_TYPE)

            val entries = client.listFiles(normalizedPath) ?: emptyArray()

            if (client.replyCode in 500..599) {
                throw wrapFtpError(client, IOException("获取目录列表失败"))
            }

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
        } catch (e: IOException) {
            throw e
        } catch (e: Exception) {
            throw wrapFtpError(client, e)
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

    fun downloadFile(
        mount: FtpMountEntity,
        remotePath: String,
        localFile: File,
        totalBytes: Long = -1,
        onProgress: FtpProgressCallback? = null
    ): Result<Unit> {
        return try {
            when (mount.protocol) {
                "sftp" -> downloadFileSftp(mount, remotePath, localFile, totalBytes, onProgress)
                else -> downloadFileFtp(mount, remotePath, localFile, totalBytes, onProgress)
            }
            Result.success(Unit)
        } catch (e: IOException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(IOException(getErrorMessage(e), e))
        }
    }

    private fun downloadFileFtp(
        mount: FtpMountEntity,
        remotePath: String,
        localFile: File,
        totalBytes: Long,
        onProgress: FtpProgressCallback?
    ) {
        if (RustFtp.available) {
            val bytes = RustFtp.download(mount, remotePath, localFile, totalBytes, onProgress)
            onProgress?.invoke(bytes, if (totalBytes > 0) totalBytes else bytes, 0)
            return
        }
        val client = FTPClient()
        try {
            client.connectTimeout = 10_000
            client.controlEncoding = "UTF-8"
            client.connect(mount.host, mount.port)

            if (!client.login(mount.username.ifBlank { "anonymous" }, mount.password)) {
                throw wrapFtpError(client, IOException("登录失败：用户名或密码错误"))
            }
            client.enterLocalPassiveMode()
            client.setFileType(FTP.BINARY_FILE_TYPE)

            localFile.parentFile?.mkdirs()
            val total = if (totalBytes > 0) totalBytes else {
                client.listFiles(remotePath).firstOrNull()?.size ?: -1L
            }
            FileOutputStream(localFile).use { output ->
                client.retrieveFileStream(remotePath).use { input ->
                    if (input == null) {
                        throw wrapFtpError(client, IOException("下载文件失败：$remotePath"))
                    }
                    copyWithProgress(input, output, total, onProgress)
                }
                if (!client.completePendingCommand()) {
                    throw wrapFtpError(client, IOException("下载文件失败：$remotePath"))
                }
            }
        } catch (e: IOException) {
            throw e
        } catch (e: Exception) {
            throw wrapFtpError(client, e)
        } finally {
            try {
                if (client.isConnected) client.disconnect()
            } catch (_: Exception) {}
        }
    }

    private fun downloadFileSftp(
        mount: FtpMountEntity,
        remotePath: String,
        localFile: File,
        totalBytes: Long,
        onProgress: FtpProgressCallback?
    ) {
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
            try {
                localFile.parentFile?.mkdirs()
                val total = if (totalBytes > 0) totalBytes else {
                    runCatching { sftpClient.stat(remotePath).size }.getOrDefault(-1L)
                }
                sftpClient.read(remotePath).use { input ->
                    FileOutputStream(localFile).use { output ->
                        copyWithProgress(input, output, total, onProgress)
                    }
                }
            } finally {
                sftpClient.close()
            }
        } finally {
            sshClient.stop()
        }
    }

    fun uploadFile(
        mount: FtpMountEntity,
        remotePath: String,
        localFile: File,
        onProgress: FtpProgressCallback? = null
    ): Result<Unit> {
        return try {
            when (mount.protocol) {
                "sftp" -> uploadFileSftp(mount, remotePath, localFile, onProgress)
                else -> uploadFileFtp(mount, remotePath, localFile, onProgress)
            }
            Result.success(Unit)
        } catch (e: IOException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(IOException(getErrorMessage(e), e))
        }
    }

    private fun uploadFileFtp(
        mount: FtpMountEntity,
        remotePath: String,
        localFile: File,
        onProgress: FtpProgressCallback?
    ) {
        if (RustFtp.available) {
            val bytes = RustFtp.upload(mount, remotePath, localFile, onProgress)
            onProgress?.invoke(bytes, bytes, 0)
            return
        }
        val client = FTPClient()
        try {
            client.connectTimeout = 10_000
            client.controlEncoding = "UTF-8"
            client.connect(mount.host, mount.port)

            if (!client.login(mount.username.ifBlank { "anonymous" }, mount.password)) {
                throw wrapFtpError(client, IOException("登录失败：用户名或密码错误"))
            }
            client.enterLocalPassiveMode()
            client.setFileType(FTP.BINARY_FILE_TYPE)

            val total = localFile.length()
            FileInputStream(localFile).use { input ->
                val countingInput = countingInputStream(input, total, onProgress)
                if (!client.storeFile(remotePath, countingInput)) {
                    throw wrapFtpError(client, IOException("上传文件失败：$remotePath"))
                }
            }
        } catch (e: IOException) {
            throw e
        } catch (e: Exception) {
            throw wrapFtpError(client, e)
        } finally {
            try {
                if (client.isConnected) client.disconnect()
            } catch (_: Exception) {}
        }
    }

    private fun uploadFileSftp(
        mount: FtpMountEntity,
        remotePath: String,
        localFile: File,
        onProgress: FtpProgressCallback?
    ) {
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
            try {
                val total = localFile.length()
                FileInputStream(localFile).use { input ->
                    sftpClient.write(remotePath).use { output ->
                        copyWithProgress(input, output, total, onProgress)
                    }
                }
            } finally {
                sftpClient.close()
            }
        } finally {
            sshClient.stop()
        }
    }

    private fun copyWithProgress(
        input: InputStream,
        output: java.io.OutputStream,
        totalBytes: Long,
        onProgress: FtpProgressCallback?
    ) {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var bytesRead = 0L
        var lastReportTime = currentTimeMillis()
        var lastReportBytes = 0L
        while (true) {
            val count = input.read(buffer)
            if (count <= 0) break
            output.write(buffer, 0, count)
            bytesRead += count
            val now = currentTimeMillis()
            if (now - lastReportTime >= 500) {
                val speed = (bytesRead - lastReportBytes) * 1000 / (now - lastReportTime)
                onProgress?.invoke(bytesRead, totalBytes, speed)
                lastReportTime = now
                lastReportBytes = bytesRead
            }
        }
        onProgress?.invoke(bytesRead, totalBytes, 0L)
    }

    private fun countingInputStream(
        source: InputStream,
        totalBytes: Long,
        onProgress: FtpProgressCallback?
    ): InputStream = object : InputStream() {
        private var bytesRead = 0L
        private var lastReportTime = currentTimeMillis()
        private var lastReportBytes = 0L

        override fun read(): Int {
            val b = source.read()
            if (b >= 0) report(1)
            return b
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val count = source.read(b, off, len)
            if (count > 0) report(count)
            return count
        }

        private fun report(delta: Int) {
            bytesRead += delta
            val now = currentTimeMillis()
            if (now - lastReportTime >= 500) {
                val speed = (bytesRead - lastReportBytes) * 1000 / (now - lastReportTime)
                onProgress?.invoke(bytesRead, totalBytes, speed)
                lastReportTime = now
                lastReportBytes = bytesRead
            }
        }
    }

    private fun getErrorMessage(e: Exception, replyCode: Int = 0, replyString: String = ""): String {
        val replyMsg = if (replyCode in 500..599 && replyString.isNotBlank()) {
            val detail = replyString.substringAfter(" ").ifBlank { replyString }
            "（错误码 $replyCode：$detail）"
        } else if (replyCode in 500..599) {
            "（错误码 $replyCode）"
        } else ""

        return when {
            replyCode == 530 ->
                "认证失败：用户名或密码错误$replyMsg"
            replyCode == 550 ->
                "操作被拒绝：权限不足或文件不存在$replyMsg"
            replyCode == 553 ->
                "文件名无效或不允许$replyMsg"
            replyCode == 500 || replyCode == 501 || replyCode == 502 ->
                "服务器不支持该命令$replyMsg"
            replyCode in 500..599 ->
                "服务器错误$replyMsg"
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
                "连接失败：${e.message ?: "未知错误"}$replyMsg"
        }
    }

    private fun wrapFtpError(client: FTPClient, e: Exception): IOException {
        val code = runCatching { client.replyCode }.getOrDefault(0)
        val str = runCatching { client.replyString }.getOrDefault("")
        return IOException(getErrorMessage(e, code, str), e)
    }
}
