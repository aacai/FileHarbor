package zhiqiu.app.fileharbor.core.webdav

import zhiqiu.app.fileharbor.core.util.trackFileGrowth
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

internal object RustWebDav {
    val available: Boolean by lazy {
        try {
            val path = System.getProperty("fileharbor.rustTransferLibrary")
            val bundled = System.getProperty("compose.application.resources.dir")
                ?.let { File(it, System.mapLibraryName("fileharbor_transfer")) }
                ?.takeIf(File::isFile)
            when {
                !path.isNullOrBlank() -> System.load(File(path).absolutePath)
                bundled != null -> System.load(bundled.absolutePath)
                else -> System.loadLibrary("fileharbor_transfer")
            }
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        }
    }

    suspend fun download(url: String, authorization: String?, destination: File, onBytes: (Long) -> Unit): Long {
        val target = destination.absoluteFile
        target.parentFile.mkdirs()
        val pending = Files.createTempFile(target.parentFile.toPath(), ".webdav-", ".part")
        try {
            val bytes = trackFileGrowth(pending.toFile(), onBytes) {
                transfer(false, url, authorization, pending.toString())
            }
            Files.move(pending, target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            return bytes
        } finally {
            Files.deleteIfExists(pending)
        }
    }

    fun upload(url: String, authorization: String?, source: File) {
        transfer(true, url, authorization, source.absolutePath)
    }

    external fun requestMetadata(method: String, url: String, authorization: String?, headers: Array<String>): String

    private external fun transfer(upload: Boolean, url: String, authorization: String?, path: String): Long
}
