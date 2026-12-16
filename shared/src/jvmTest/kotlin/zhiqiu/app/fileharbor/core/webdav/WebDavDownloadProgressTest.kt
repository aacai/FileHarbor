package zhiqiu.app.fileharbor.core.webdav

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertTrue
import zhiqiu.app.fileharbor.data.room.FtpMountEntity

class WebDavDownloadProgressTest {
    @Test
    fun reportsSpeedBeforeDownloadCompletes() = runBlocking {
        val payload = ByteArray(96 * 1024) { it.toByte() }
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/file.bin") { exchange ->
            exchange.sendResponseHeaders(200, payload.size.toLong())
            exchange.responseBody.use { body ->
                val chunkSize = payload.size / 3
                repeat(3) { chunk ->
                    if (chunk > 0) Thread.sleep(450)
                    body.write(payload, chunk * chunkSize, chunkSize)
                    body.flush()
                }
            }
        }
        val target = Files.createTempFile("webdav-download", ".bin").toFile()
        server.start()
        try {
            var reportedDuringTransfer = false
            WebDavClientManager.downloadFile(
                mount = FtpMountEntity(
                    displayName = "WebDAV test",
                    host = "http://127.0.0.1:${server.address.port}",
                    protocol = "webdav",
                ),
                remotePath = "/file.bin",
                localFile = target,
                totalBytes = payload.size.toLong(),
                onProgress = { bytes, total, speed ->
                    if (bytes in 1 until total && speed > 0) reportedDuringTransfer = true
                },
            ).getOrThrow()
            assertTrue(reportedDuringTransfer)
            assertContentEquals(payload, target.readBytes())
        } finally {
            server.stop(0)
            target.delete()
        }
    }
}
