package zhiqiu.app.fileharbor.core.webdav

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.timeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.prepareRequest
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.contentLength
import io.ktor.utils.io.readAvailable
import io.ktor.http.HttpMethod
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.w3c.dom.Element
import org.w3c.dom.Node
import zhiqiu.app.fileharbor.core.util.FtpPathUtils
import zhiqiu.app.fileharbor.data.room.FtpMountEntity
import zhiqiu.app.fileharbor.domain.model.FileInfo
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.net.URI
import java.net.URLDecoder
import java.text.SimpleDateFormat
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

typealias WebDavProgressCallback = (bytesDone: Long, totalBytes: Long, speedBytesPerSecond: Long) -> Unit

/**
 * WebDAV / WebDAVs 客户端。
 *
 * mount.host 可填完整 base URL（http/https），也可只填主机名；
 * mount.protocol 为 webdav / webdavs，mount.rootPath 为挂载根路径。
 */
object WebDavClientManager {

    private val client = HttpClient(CIO) {
        install(HttpTimeout)
    }

    private val propfind = HttpMethod("PROPFIND")
    private val mkcol = HttpMethod("MKCOL")
    private val move = HttpMethod("MOVE")

    suspend fun testConnection(mount: FtpMountEntity): Result<Unit> = runCatching {
        metadata(mount, dirUrl(mount, "/"), propfind, mapOf("Depth" to "0"))
    }.map { }

    suspend fun listFiles(mount: FtpMountEntity, remotePath: String): Result<List<FileInfo>> = runCatching {
        val directoryUrl = dirUrl(mount, remotePath)
        val xml = metadata(mount, directoryUrl, propfind, mapOf("Depth" to "1"))
        parseMultiStatus(mount, remotePath, directoryUrl, xml)
    }

    suspend fun downloadFile(
        mount: FtpMountEntity,
        remotePath: String,
        localFile: File,
        totalBytes: Long = -1,
        onProgress: WebDavProgressCallback? = null,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val url = fileUrl(mount, remotePath)
            var expected = totalBytes
            var bytes = 0L
            var lastBytes = 0L
            var lastTime = System.nanoTime()
            fun report(count: Long, force: Boolean = false) {
                bytes += count
                val now = System.nanoTime()
                val elapsed = now - lastTime
                if (elapsed < 250_000_000L && !force) return
                val speed = (bytes - lastBytes) * 1_000_000_000.0 / elapsed.coerceAtLeast(1)
                onProgress?.invoke(bytes, expected, speed.toLong())
                lastBytes = bytes
                lastTime = now
            }
            if (RustWebDav.available) {
                RustWebDav.download(url, authorization(mount), localFile) { report(it) }
            } else {
                val target = localFile.absoluteFile.toPath()
                Files.createDirectories(target.parent)
                val pending = Files.createTempFile(target.parent, ".webdav-", ".part")
                try {
                    client.prepareRequest {
                        url(url)
                        method = HttpMethod.Get
                        configureRequest(mount)
                    }.execute { response ->
                        if (!response.status.isSuccess()) throw IOException("WebDAV GET: HTTP ${response.status.value}")
                        expected = response.contentLength() ?: totalBytes
                        val channel = response.bodyAsChannel()
                        Files.newOutputStream(pending).use { output ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val count = channel.readAvailable(buffer, 0, buffer.size)
                                if (count < 0) break
                                output.write(buffer, 0, count)
                                report(count.toLong())
                            }
                        }
                    }
                    Files.move(pending, target, StandardCopyOption.REPLACE_EXISTING)
                } finally {
                    Files.deleteIfExists(pending)
                }
            }
            if (bytes > lastBytes || lastBytes == 0L) report(0, force = true)
            Unit
        }
    }

    suspend fun uploadFile(
        mount: FtpMountEntity,
        remotePath: String,
        localFile: File,
        onProgress: WebDavProgressCallback? = null,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val url = fileUrl(mount, remotePath)
            val transferred = if (RustWebDav.available) {
                val size = localFile.length()
                RustWebDav.upload(url, authorization(mount), localFile)
                size
            } else {
                val bytes = localFile.readBytes()
                execute(mount, url, HttpMethod.Put, mapOf("Content-Type" to "application/octet-stream"), bytes)
                bytes.size.toLong()
            }
            onProgress?.invoke(transferred, transferred, transferred)
            Unit
        }
    }

    suspend fun mkdir(mount: FtpMountEntity, remotePath: String): Result<Unit> = runCatching {
        metadata(mount, dirUrl(mount, remotePath), mkcol)
    }.map { }

    suspend fun delete(mount: FtpMountEntity, remotePath: String): Result<Unit> = runCatching {
        metadata(mount, fileUrl(mount, remotePath), HttpMethod.Delete)
    }.map { }

    suspend fun rename(mount: FtpMountEntity, fromPath: String, toPath: String): Result<Unit> = runCatching {
        metadata(
            mount = mount,
            url = fileUrl(mount, fromPath),
            method = move,
            extraHeaders = mapOf("Destination" to fileUrl(mount, toPath), "Overwrite" to "T"),
        )
    }.map { }

    private suspend fun metadata(
        mount: FtpMountEntity,
        url: String,
        method: HttpMethod,
        extraHeaders: Map<String, String> = emptyMap(),
    ): String {
        if (!RustWebDav.available) {
            val response = execute(mount, url, method, extraHeaders)
            return if (method == propfind) response.bodyAsText() else ""
        }
        return withContext(Dispatchers.IO) {
            val headers = extraHeaders.flatMap { (name, value) -> listOf(name, value) }.toTypedArray()
            RustWebDav.requestMetadata(method.value, url, authorization(mount), headers)
        }
    }

    private suspend fun execute(
        mount: FtpMountEntity,
        url: String,
        method: HttpMethod,
        extraHeaders: Map<String, String> = emptyMap(),
        body: ByteArray? = null,
    ): HttpResponse {
        val response = client.request {
            url(url)
            this.method = method
            configureRequest(mount)
            extraHeaders.forEach { (key, value) -> header(key, value) }
            if (body != null) setBody(body)
        }
        if (!response.status.isSuccess()) {
            throw IOException("WebDAV ${method.value} 失败：HTTP ${response.status.value}")
        }
        return response
    }

    private fun HttpRequestBuilder.configureRequest(mount: FtpMountEntity) {
        authorization(mount)?.let { header("Authorization", it) }
        timeout {
            connectTimeoutMillis = 10_000
            requestTimeoutMillis = 30_000
            socketTimeoutMillis = 30_000
        }
    }

    private fun parseMultiStatus(
        mount: FtpMountEntity,
        remotePath: String,
        directoryUrl: String,
        xml: String,
    ): List<FileInfo> {
        if (xml.isBlank()) return emptyList()
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val document = factory.newDocumentBuilder().parse(xml.byteInputStream(Charsets.UTF_8))
        val responses = document.getElementsByTagNameNS("*", "response")
        val requestedPath = URI(directoryUrl).path.orEmpty().trimEnd('/')
        val result = mutableListOf<FileInfo>()

        for (i in 0 until responses.length) {
            val response = responses.item(i) as? Element ?: continue
            val href = firstByLocalName(response, "href")?.textContent?.trim().orEmpty()
            if (href.isBlank()) continue
            val hrefPath = decodedPath(href).trimEnd('/')
            if (hrefPath.isEmpty() || hrefPath == requestedPath) continue
            val name = hrefPath.substringAfterLast('/')
            if (name.isBlank()) continue

            val resourceType = firstByLocalName(response, "resourcetype")
            val isDirectory = resourceType?.let { firstByLocalName(it, "collection") != null } ?: false
            val size = firstByLocalName(response, "getcontentlength")?.textContent?.trim()?.toLongOrNull() ?: 0L
            val modifiedText = firstByLocalName(response, "getlastmodified")?.textContent?.trim().orEmpty()
            val modified = parseHttpDate(modifiedText)
            val childRemotePath = "${normalizeRemote(remotePath).trimEnd('/')}/$name"

            result += FileInfo(
                name = name,
                path = FtpPathUtils.buildPath(mount.protocol, mount.id, childRemotePath),
                size = if (isDirectory) 0L else size,
                lastModified = modified,
                isDirectory = isDirectory,
                mimeType = if (isDirectory) "inode/directory" else guessMimeType(name),
            )
        }
        return result.sortedWith(compareBy<FileInfo> { !it.isDirectory }.thenBy { it.name.lowercase() })
    }

    private fun decodedPath(href: String): String = runCatching {
        if (href.startsWith("http://", true) || href.startsWith("https://", true)) {
            URI(href).path.orEmpty()
        } else {
            URLDecoder.decode(href.substringBefore('?'), "UTF-8")
        }
    }.getOrDefault(href)

    private fun parseHttpDate(value: String): Long {
        if (value.isBlank()) return 0L
        return runCatching {
            SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss 'GMT'", Locale.US).parse(value)?.time ?: 0L
        }.getOrDefault(0L)
    }

    private fun firstByLocalName(node: Node, localName: String): Element? {
        if (node is Element && node.localName == localName) return node
        val children = node.childNodes
        for (i in 0 until children.length) {
            firstByLocalName(children.item(i), localName)?.let { return it }
        }
        return null
    }

    private fun baseUrl(mount: FtpMountEntity): String {
        val raw = mount.host.trim().trimEnd('/')
        if (raw.startsWith("http://", true) || raw.startsWith("https://", true)) return raw
        val scheme = if (mount.protocol.equals("webdavs", true)) "https" else "http"
        val hostWithPort = if (mount.port > 0 && !raw.substringAfter("://").contains(':')) {
            "$raw:${mount.port}"
        } else {
            raw
        }
        return "$scheme://$hostWithPort"
    }

    private fun fileUrl(mount: FtpMountEntity, remotePath: String): String {
        val root = normalizeRemote(mount.rootPath)
        val relative = normalizeRemote(remotePath).trim('/')
        val path = if (root == "/") "/$relative" else "${root.trimEnd('/')}/$relative"
        return baseUrl(mount) + path
    }

    private fun dirUrl(mount: FtpMountEntity, remotePath: String): String =
        fileUrl(mount, remotePath).trimEnd('/') + "/"

    private fun normalizeRemote(path: String): String {
        val trimmed = path.trim().replace('\\', '/')
        return when {
            trimmed.isBlank() || trimmed == "/" -> "/"
            trimmed.startsWith("/") -> trimmed.trimEnd('/')
            else -> "/${trimmed.trimEnd('/')}"
        }
    }

    private fun authorization(mount: FtpMountEntity): String? =
        mount.username.takeIf { it.isNotBlank() }?.let { basicHeader(it, mount.password) }

    private fun basicHeader(username: String, password: String): String =
        "Basic ${base64("$username:$password")}"

    private fun base64(input: String): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val bytes = input.toByteArray(Charsets.UTF_8)
        val out = StringBuilder()
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val b1 = if (i + 1 < bytes.size) bytes[i + 1].toInt() and 0xFF else -1
            val b2 = if (i + 2 < bytes.size) bytes[i + 2].toInt() and 0xFF else -1
            out.append(alphabet[b0 shr 2])
            out.append(alphabet[((b0 and 0x03) shl 4) or (if (b1 >= 0) b1 shr 4 else 0)])
            out.append(if (b1 >= 0) alphabet[((b1 and 0x0F) shl 2) or (if (b2 >= 0) b2 shr 6 else 0)] else '=')
            out.append(if (b2 >= 0) alphabet[b2 and 0x3F] else '=')
            i += 3
        }
        return out.toString()
    }

    private fun guessMimeType(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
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
        "html", "htm" -> "text/html"
        "apk" -> "application/vnd.android.package-archive"
        else -> "application/octet-stream"
    }
}
