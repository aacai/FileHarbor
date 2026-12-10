package zhiqiu.app.fileharbor.core.ftp

import zhiqiu.app.fileharbor.core.webdav.RustWebDav
import zhiqiu.app.fileharbor.data.room.FtpMountEntity
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.function.LongConsumer

internal object RustFtp {
    val available get() = RustWebDav.available

    fun download(mount: FtpMountEntity, remote: String, destination: File, totalBytes: Long, onProgress: FtpProgressCallback?): Long {
        val target = destination.absoluteFile
        target.parentFile.mkdirs()
        val pending = Files.createTempFile(target.parentFile.toPath(), ".ftp-", ".part")
        try {
            val bytes = copy(false, mount, remote, pending.toString(), totalBytes, onProgress)
            Files.move(pending, target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            return bytes
        } finally {
            Files.deleteIfExists(pending)
        }
    }

    fun upload(mount: FtpMountEntity, remote: String, source: File, onProgress: FtpProgressCallback?): Long =
        copy(true, mount, remote, source.absolutePath, source.length(), onProgress)

    private fun copy(
        upload: Boolean, mount: FtpMountEntity, remote: String, local: String,
        totalBytes: Long, onProgress: FtpProgressCallback?,
    ): Long {
        var lastBytes = 0L
        var lastTime = System.nanoTime()
        val progress = onProgress?.let {
            LongConsumer { bytes ->
                val now = System.nanoTime()
                val elapsed = (now - lastTime).coerceAtLeast(1) / 1_000_000_000.0
                it(bytes, totalBytes, ((bytes - lastBytes) / elapsed).toLong())
                lastBytes = bytes
                lastTime = now
            }
        }
        return transfer(
            upload, mount.host, mount.port, mount.username.ifBlank { "anonymous" }, mount.password, remote, local, progress,
        )
    }

    fun testConnection(mount: FtpMountEntity) {
        listFields(mount, null)
    }

    fun listFields(mount: FtpMountEntity, remote: String?): Array<String>? =
        directory(mount.host, mount.port, mount.username.ifBlank { "anonymous" }, mount.password, remote)

    private external fun directory(
        host: String, port: Int, username: String, password: String, remote: String?,
    ): Array<String>?

    external fun startServer(
        root: String, port: Int, address: String, anonymous: Boolean, username: String, password: String,
    )

    external fun stopServer()

    private external fun transfer(
        upload: Boolean, host: String, port: Int, username: String, password: String, remote: String, local: String,
        progress: LongConsumer?,
    ): Long
}
