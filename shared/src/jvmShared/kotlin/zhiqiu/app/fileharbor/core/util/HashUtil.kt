package zhiqiu.app.fileharbor.core.util

import java.io.File
import java.security.MessageDigest

private fun ByteArray.hex(): String = joinToString("") { "%02x".format(it) }

actual object HashUtil {
    actual fun md5File(path: String): String {
        val digest = MessageDigest.getInstance("MD5")
        File(path).inputStream().use { input ->
            val buffer = ByteArray(8192)
            var bytesRead: Int
            while (input.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        return digest.digest().hex()
    }

    actual fun sha256(bytes: ByteArray): String {
        return MessageDigest.getInstance("SHA-256").digest(bytes).hex()
    }

    actual fun sha256File(path: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        File(path).inputStream().use { input ->
            val buffer = ByteArray(8192)
            var bytesRead: Int
            while (input.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        return digest.digest().hex()
    }

    actual fun sha1File(path: String): String {
        val digest = MessageDigest.getInstance("SHA-1")
        File(path).inputStream().use { input ->
            val buffer = ByteArray(8192)
            var bytesRead: Int
            while (input.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        return digest.digest().hex()
    }

    actual fun hashFile(path: String): FileHashes {
        val md5 = MessageDigest.getInstance("MD5")
        val sha256 = MessageDigest.getInstance("SHA-256")
        val sha1 = MessageDigest.getInstance("SHA-1")
        File(path).inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            var bytesRead: Int
            while (input.read(buffer).also { bytesRead = it } != -1) {
                md5.update(buffer, 0, bytesRead)
                sha256.update(buffer, 0, bytesRead)
                sha1.update(buffer, 0, bytesRead)
            }
        }
        return FileHashes(md5.digest().hex(), sha256.digest().hex(), sha1.digest().hex())
    }
}
