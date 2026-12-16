package zhiqiu.app.fileharbor.core.update

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.timeout
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.HttpHeaders
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.*
import kotlinx.serialization.json.Json
import zhiqiu.app.fileharbor.APP_VERSION
import java.io.File
import java.net.URI
import java.security.MessageDigest
import kotlin.system.measureNanoTime

private const val API = "https://api.github.com/repos/aacai/fileharbor/releases/latest"
private const val REPO_DOWNLOAD = "https://github.com/aacai/fileharbor/releases/download/"
private val mirrors = listOf(
    "https://v4.gh-proxy.org/",
    "https://v6.gh-proxy.org/",
    "https://cdn.gh-proxy.org/",
    "https://xiwuxian.gh-proxy.org/",
)
private val json = Json { ignoreUnknownKeys = true }

// Use CIO with the default certificate validation. Redirects are handled explicitly
// so neither the API nor a download can be downgraded to HTTP.
private val client = HttpClient(CIO) {
    followRedirects = false
    install(HttpTimeout) {
        connectTimeoutMillis = 12000
        socketTimeoutMillis = 20000
        requestTimeoutMillis = Long.MAX_VALUE
    }
}

private suspend fun <T> request(
    address: String,
    range: Boolean = false,
    redirects: Int = 6,
    consume: suspend (HttpResponse) -> T,
): T {
    require(URI(address).scheme.equals("https", ignoreCase = true)) { "HTTPS required" }
    return client.prepareGet(address) {
        header(HttpHeaders.UserAgent, "FileHarbor/$APP_VERSION")
        header(HttpHeaders.AcceptEncoding, "identity")
        if (range) {
            header(HttpHeaders.Range, "bytes=0-0")
            timeout {
                requestTimeoutMillis = 5000
                connectTimeoutMillis = 4000
                socketTimeoutMillis = 4000
            }
        }
    }.execute { response ->
        if (response.status.value in 300..399) {
            check(redirects > 0) { "Too many redirects" }
            val location = response.headers[HttpHeaders.Location] ?: error("Missing redirect")
            request(URI(address).resolve(location).toString(), range, redirects - 1, consume)
        } else consume(response)
    }
}

actual suspend fun checkAppUpdate(): UpdateCheck = withContext(Dispatchers.IO) {
    request(API) { response ->
        when (val status = response.status.value) {
            404 -> return@request UpdateCheck.NoRelease
            200 -> Unit
            else -> error("GitHub HTTP $status")
        }
        val channel = response.bodyAsChannel()
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = channel.readAvailable(buffer, 0, buffer.size)
            if (count < 0) break
            require(out.size() + count <= 2 * 1024 * 1024) { "Response too large" }
            out.write(buffer, 0, count)
        }
        val release = json.decodeFromString<AppRelease>(out.toString("UTF-8"))
        val comparison = compareReleaseVersions(release.tag_name, APP_VERSION)
            ?: error("Unsupported release version: ${release.tag_name}")
        if (comparison <= 0) UpdateCheck.Current else {
            UpdateCheck.Available(release, release.assets.filter { isSuitableAsset(it.name, updatePackageKind()) })
        }
    }
}

internal fun isSuitableAsset(name: String, kind: String): Boolean {
    val n = name.lowercase()
    // Android release packages currently contain only arm64-v8a libraries.
    if (kind.startsWith("android-") && kind != "android-arm64") return false
    if (n.endsWith(".sha256") || n.endsWith(".sig")) return false
    val arm = Regex("arm64|aarch64").containsMatchIn(n)
    val x64 = Regex("x86_64|x86-64|amd64|x64").containsMatchIn(n)
    val x86 = Regex("(?<![a-z0-9])(?:x86(?![_-]64)|i[3-6]86|armeabi|armv7)").containsMatchIn(n)
    val architectureMatches = when {
        arm -> kind.endsWith("-arm64")
        x64 -> kind.endsWith("-x64")
        x86 -> false
        else -> true
    }
    if (!architectureMatches) return false
    return when {
        kind.startsWith("android-") -> n.endsWith(".apk")
        kind.startsWith("mac-") -> n.endsWith(".dmg")
        kind.startsWith("windows-") -> n.endsWith(".msi") || n.endsWith(".exe")
        kind.startsWith("linux-") -> n.endsWith(".deb") || n.endsWith(".rpm") || n.endsWith(".appimage")
        else -> false
    }
}

actual suspend fun downloadAppUpdate(
    asset: ReleaseAsset,
    onProgress: (Long, Long) -> Unit,
): String = withContext(Dispatchers.IO) {
    val original = asset.browser_download_url
    require(original.startsWith(REPO_DOWNLOAD, ignoreCase = true)) { "Invalid release URL" }
    require(asset.name.isNotBlank() && File(asset.name).name == asset.name &&
        !asset.name.contains('\\') && asset.name != "." && asset.name != "..") { "Invalid filename" }
    val digest = asset.digest?.removePrefix("sha256:")?.lowercase()
        ?.takeIf { Regex("[0-9a-f]{64}").matches(it) }
    // A mirror must never supply an executable without a digest from the official API.
    val candidates = if (digest == null) listOf(original) else {
        coroutineScope {
            (mirrors.map { it + original } + original).map { address ->
                async {
                    val elapsed = try {
                        measureNanoTime {
                            request(address, range = true) { response ->
                                require(response.status.value in 200..299)
                                val byte = ByteArray(1)
                                require(response.bodyAsChannel().readAvailable(byte, 0, 1) > 0)
                            }
                        }
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { Long.MAX_VALUE }
                    address to elapsed
                }
            }.awaitAll().sortedBy { it.second }.map { it.first }.distinct()
        }
    }
    val directory = File(updateDirectory()).apply { check(isDirectory || mkdirs()) }
    var lastError: Exception? = null
    for (address in candidates) {
        ensureActive()
        val temporary = File.createTempFile("update-", ".part", directory)
        try {
            request(address) { response ->
                require(response.status.value == 200) { "Download HTTP ${response.status.value}" }
                val hash = MessageDigest.getInstance("SHA-256")
                val total = asset.size.takeIf { it > 0 }
                    ?: response.headers[HttpHeaders.ContentLength]?.toLongOrNull() ?: -1L
                var received = 0L
                val channel = response.bodyAsChannel()
                temporary.outputStream().buffered().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    onProgress(0, total)
                    while (true) {
                        ensureActive()
                        val count = channel.readAvailable(buffer, 0, buffer.size)
                        if (count < 0) break
                        received += count
                        require(asset.size <= 0 || received <= asset.size) { "Unexpected download size" }
                        hash.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                        onProgress(received, total)
                    }
                }
                require(received > 0 && (asset.size <= 0 || received == asset.size)) { "Incomplete download" }
                val actualHash = hash.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
                require(digest == null || actualHash == digest) { "SHA-256 mismatch" }
            }
            val target = File(directory, asset.name).let {
                if (!it.exists()) it else File(directory, "${System.currentTimeMillis()}-${asset.name}")
            }
            check(temporary.renameTo(target)) { "Cannot finalize download" }
            return@withContext target.absolutePath
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { lastError = e }
        finally { temporary.delete() }
    }
    throw lastError ?: IllegalStateException("Download failed")
}
