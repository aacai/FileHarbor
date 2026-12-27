package zhiqiu.app.fileharbor.core.download

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.head
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.utils.io.toByteArray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import zhiqiu.app.fileharbor.download.DownloadPlatform
import zhiqiu.app.fileharbor.getDefaultWorkDirPath
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile

/** JVM + Android 共用的下载平台实现：Ktor CIO 负责 HTTP，java.io 负责随机写/追加/合并。 */
class JvmDownloadPlatform : DownloadPlatform {

    private val client = HttpClient(CIO) {
        install(HttpTimeout)
    }

    override fun defaultDownloadDir(): String {
        val dir = File(getDefaultWorkDirPath(), "FileHarborDownloads")
        return dir.absolutePath
    }

    override suspend fun fetchText(url: String): String = withContext(Dispatchers.IO) {
        val response = client.get(url) {
            timeout { requestTimeoutMillis = 30_000L }
        }
        check(response.status.value in 200..299) { "HTTP ${response.status.value}" }
        response.bodyAsText()
    }

    override suspend fun probeLength(url: String): Long = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.head(url) {
                timeout { requestTimeoutMillis = 20_000L }
            }
            response.headers[HttpHeaders.ContentLength]?.toLongOrNull() ?: 0L
        }.getOrDefault(0L)
    }

    override suspend fun fetchRange(url: String, start: Long, end: Long): ByteArray =
        withContext(Dispatchers.IO) {
            val response = client.get(url) {
                header(HttpHeaders.Range, "bytes=$start-$end")
                timeout { requestTimeoutMillis = 60_000L }
            }
            check(response.status.value in 200..299) { "HTTP ${response.status.value}" }
            response.bodyAsChannel().toByteArray()
        }

    override suspend fun fetchAll(url: String): ByteArray = withContext(Dispatchers.IO) {
        val response = client.get(url) {
            timeout { requestTimeoutMillis = 60_000L }
        }
        check(response.status.value in 200..299) { "HTTP ${response.status.value}" }
        response.bodyAsChannel().toByteArray()
    }

    override fun createOrTruncate(path: String, size: Long): Boolean = runCatching {
        val file = File(path)
        file.parentFile?.mkdirs()
        RandomAccessFile(file, "rw").use { raf ->
            if (size > 0L) raf.setLength(size)
        }
        true
    }.getOrDefault(false)

    override fun writeAt(path: String, offset: Long, data: ByteArray): Boolean = runCatching {
        RandomAccessFile(File(path), "rw").use { raf ->
            raf.seek(offset)
            raf.write(data)
        }
        true
    }.getOrDefault(false)

    override fun appendBytes(path: String, data: ByteArray): Boolean = runCatching {
        FileOutputStream(File(path), true).use { it.write(data) }
        true
    }.getOrDefault(false)

    override fun readBytes(path: String): ByteArray? = runCatching {
        File(path).readBytes()
    }.getOrNull()

    override fun mkdirs(path: String): Boolean = runCatching {
        File(path).mkdirs()
    }.getOrDefault(false)

    override fun deleteRecursive(path: String) {
        runCatching { File(path).deleteRecursively() }
    }
}

actual fun createDownloadPlatform(): DownloadPlatform = JvmDownloadPlatform()
