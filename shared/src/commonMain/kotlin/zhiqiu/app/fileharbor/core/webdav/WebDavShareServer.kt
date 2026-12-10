package zhiqiu.app.fileharbor.core.webdav

import io.ktor.utils.io.readAvailable
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.request.header
import io.ktor.server.request.receiveChannel
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondOutputStream
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.options
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import zhiqiu.app.fileharbor.core.ftp.FtpServerManager
import zhiqiu.app.fileharbor.core.remote.RemoteFileManager
import zhiqiu.app.fileharbor.data.FtpMountRepository
import zhiqiu.app.fileharbor.getTempDir
import java.io.File
import java.net.URLEncoder
import java.util.Base64

/**
 * 把本机 WebDAV 挂载通过局域网暴露成标准 WebDAV 端点。
 *
 * 服务随 App 进程启动，离开页面或切到后台都不会停止；
 * 仅共享用户显式开启 [zhiqiu.app.fileharbor.data.room.FtpMountEntity.shareWithLan] 的挂载。
 */
object WebDavShareServer {

    private val propfind = HttpMethod("PROPFIND")
    private val _state = MutableStateFlow(ServerState.STOPPED)
    val state: StateFlow<ServerState> = _state.asStateFlow()

    private val _port = MutableStateFlow(8089)
    val port: StateFlow<Int> = _port.asStateFlow()

    private var repository: FtpMountRepository? = null
    private var server: EmbeddedServer<*, *>? = null

    enum class ServerState { STOPPED, RUNNING, ERROR }

    fun setRepository(repository: FtpMountRepository) {
        this.repository = repository
    }

    fun hasRepository(): Boolean = repository != null

    fun setPort(port: Int) {
        _port.value = port.coerceIn(1, 65535)
    }

    fun ensureStarted() {
        if (server != null) return
        try {
            val currentPort = _port.value
            server = embeddedServer(CIO, host = "0.0.0.0", port = currentPort) {
                routing {
                    options("/dav/{mountId}/{path...}") {
                        call.response.header("DAV", "1,2")
                        call.respond(HttpStatusCode.OK)
                    }
                    route("/dav/{mountId}/{path...}", propfind) {
                        handle { handlePropfind(call) }
                    }
                    route("/dav/{mountId}", propfind) {
                        handle { handlePropfind(call) }
                    }
                    get("/dav/{mountId}/{path...}") {
                        handleDownload(call)
                    }
                    put("/dav/{mountId}/{path...}") {
                        handleUpload(call)
                    }
                }
            }.also { it.start(wait = false) }
            _state.value = ServerState.RUNNING
        } catch (e: Exception) {
            _state.value = ServerState.ERROR
        }
    }

    fun restart() {
        stop()
        ensureStarted()
    }

    fun stop() {
        runCatching { server?.stop(1000, 2000) }
        server = null
        _state.value = ServerState.STOPPED
    }

    fun shareUrl(mountId: Long): String =
        "http://${FtpServerManager.instance.serverIp.value}:${_port.value}/dav/$mountId/"

    private suspend fun handlePropfind(call: io.ktor.server.application.ApplicationCall) {
        val mount = resolveMount(call) ?: run {
            call.respond(HttpStatusCode.NotFound)
            return
        }
        if (!isAuthorized(call, mount)) {
            challenge(call)
            return
        }
        val path = call.parameters["path"]?.trim('/').orEmpty()
        val result = RemoteFileManager.listFiles(mount, "/$path")
        if (result.isFailure) {
            call.respond(HttpStatusCode.BadGateway, result.exceptionOrNull()?.message.orEmpty())
            return
        }
        val entries = result.getOrThrow()
        call.response.header("DAV", "1,2")
        call.respondText(
            text = buildMultiStatus(mount.id, path, entries),
            contentType = ContentType.Application.Xml,
        )
    }

    private suspend fun handleDownload(call: io.ktor.server.application.ApplicationCall) {
        val mount = resolveMount(call) ?: run {
            call.respond(HttpStatusCode.NotFound)
            return
        }
        if (!isAuthorized(call, mount)) {
            challenge(call)
            return
        }
        val path = "/" + call.parameters["path"]?.trim('/').orEmpty()
        val temp = withContext(Dispatchers.IO) { File.createTempFile("webdav_share_", ".part", File(getTempDir())) }
        try {
            val result = RemoteFileManager.downloadFile(mount, path, temp)
            if (result.isFailure) {
                call.respond(HttpStatusCode.BadGateway, result.exceptionOrNull()?.message.orEmpty())
                return
            }
            call.respondOutputStream(ContentType.Application.OctetStream, contentLength = temp.length()) {
                withContext(Dispatchers.IO) {
                    temp.inputStream().use { it.copyTo(this@respondOutputStream) }
                }
            }
        } finally {
            temp.delete()
        }
    }

    private suspend fun handleUpload(call: io.ktor.server.application.ApplicationCall) {
        val mount = resolveMount(call) ?: run {
            call.respond(HttpStatusCode.NotFound)
            return
        }
        if (!isAuthorized(call, mount)) {
            challenge(call)
            return
        }
        if (mount.shareReadOnly) {
            call.respond(HttpStatusCode.Forbidden, "Shared mount is read-only")
            return
        }
        val path = "/" + call.parameters["path"]?.trim('/').orEmpty()
        val temp = withContext(Dispatchers.IO) { File.createTempFile("webdav_upload_", ".part", File(getTempDir())) }
        try {
            withContext(Dispatchers.IO) {
                val channel = call.receiveChannel()
                temp.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val count = channel.readAvailable(buffer, 0, buffer.size)
                        if (count == -1) break
                        output.write(buffer, 0, count)
                    }
                }
            }
            val result = RemoteFileManager.uploadFile(mount, path, temp)
            if (result.isFailure) {
                call.respond(HttpStatusCode.BadGateway, result.exceptionOrNull()?.message.orEmpty())
                return
            }
            call.respond(HttpStatusCode.Created)
        } finally {
            temp.delete()
        }
    }

    private fun isAuthorized(
        call: io.ktor.server.application.ApplicationCall,
        mount: zhiqiu.app.fileharbor.data.room.FtpMountEntity,
    ): Boolean {
        if (mount.username.isBlank()) return true
        val header = call.request.header(HttpHeaders.Authorization) ?: return false
        if (!header.startsWith("Basic ", ignoreCase = true)) return false
        val decoded = runCatching {
            String(Base64.getDecoder().decode(header.removePrefix("Basic ").trim()), Charsets.UTF_8)
        }.getOrNull() ?: return false
        val separator = decoded.indexOf(':')
        if (separator < 0) return false
        return decoded.substring(0, separator) == mount.username &&
            decoded.substring(separator + 1) == mount.password
    }

    private suspend fun challenge(call: io.ktor.server.application.ApplicationCall) {
        call.response.header(HttpHeaders.WWWAuthenticate, "Basic realm=\"FileHarbor WebDAV\"")
        call.respond(HttpStatusCode.Unauthorized)
    }

    private suspend fun resolveMount(call: io.ktor.server.application.ApplicationCall) =
        repository?.getById(call.parameters["mountId"]?.toLongOrNull() ?: -1)
            ?.takeIf { it.shareWithLan && RemoteFileManager.isWebDav(it) }

    private fun buildMultiStatus(mountId: Long, path: String, entries: List<zhiqiu.app.fileharbor.domain.model.FileInfo>): String {
        val base = shareUrl(mountId).trimEnd('/')
        return buildString {
            append("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
            append("<D:multistatus xmlns:D=\"DAV:\">")
            append("<D:response><D:href>$base/${encodePath(path)}/</D:href>")
            append("<D:propstat><D:prop><D:resourcetype><D:collection/></D:resourcetype>")
            append("</D:prop><D:status>HTTP/1.1 200 OK</D:status></D:propstat></D:response>")
            entries.forEach { entry ->
                val name = entry.name.trim('/')
                val href = "$base/${encodePath(path)}/${encodePath(name)}${if (entry.isDirectory) "/" else ""}"
                append("<D:response><D:href>$href</D:href><D:propstat><D:prop>")
                append("<D:displayname>${escapeXml(name)}</D:displayname>")
                if (entry.isDirectory) append("<D:resourcetype><D:collection/></D:resourcetype>")
                else append("<D:resourcetype/><D:getcontentlength>${entry.size}</D:getcontentlength>")
                append("</D:prop><D:status>HTTP/1.1 200 OK</D:status></D:propstat></D:response>")
            }
            append("</D:multistatus>")
        }
    }

    private fun encodePath(path: String): String =
        path.split('/').filter { it.isNotBlank() }
            .joinToString("/") { URLEncoder.encode(it, "UTF-8") }

    private fun escapeXml(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
