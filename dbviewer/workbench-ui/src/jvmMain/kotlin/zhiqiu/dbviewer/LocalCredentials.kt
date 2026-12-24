package zhiqiu.dbviewer

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermission
import java.security.MessageDigest
import java.util.HexFormat

/** Passwords are stored in the current user's application data directory. */
val localCredentials: Credentials = LocalCredentials(defaultCredentialDirectory())

private fun defaultCredentialDirectory(): Path {
    val home = Path.of(System.getProperty("user.home"))
    return when {
        System.getProperty("os.name").startsWith("Mac") ->
            home.resolve("Library/Application Support/dbviewer/credentials")
        System.getProperty("os.name").startsWith("Windows") ->
            Path.of(System.getenv("APPDATA") ?: home.resolve("AppData/Roaming").toString())
                .resolve("dbviewer/credentials")
        else -> Path.of(System.getenv("XDG_DATA_HOME") ?: home.resolve(".local/share").toString())
            .resolve("dbviewer/credentials")
    }
}

internal class LocalCredentials(private val directory: Path) : Credentials {
    private val ownerOnly = setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE)
    private val directoryOwnerOnly = ownerOnly + PosixFilePermission.OWNER_EXECUTE

    private fun entry(account: String): Path {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(account.toByteArray(StandardCharsets.UTF_8))
        return directory.resolve(HexFormat.of().formatHex(bytes) + ".secret")
    }

    private fun privatePermissions(path: Path, directory: Boolean) {
        try {
            Files.setPosixFilePermissions(path, if (directory) directoryOwnerOnly else ownerOnly)
        } catch (_: UnsupportedOperationException) {
            val file = path.toFile()
            file.setReadable(false, false)
            file.setWritable(false, false)
            file.setExecutable(false, false)
            file.setReadable(true, true)
            file.setWritable(true, true)
            if (directory) file.setExecutable(true, true)
        }
    }

    private fun prepareDirectory() {
        Files.createDirectories(directory)
        if (Files.isSymbolicLink(directory)) throw DatabaseError("密码目录不能是符号链接。")
        privatePermissions(directory, true)
    }

    override suspend fun load(account: String): String? = withContext(Dispatchers.IO) {
        val file = entry(account)
        if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)) return@withContext null
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))
            throw DatabaseError("密码文件不可读取。")
        Files.readString(file, StandardCharsets.UTF_8)
    }

    override suspend fun save(account: String, password: String) = withContext(Dispatchers.IO) {
        prepareDirectory()
        val file = entry(account)
        if (Files.exists(file, LinkOption.NOFOLLOW_LINKS) &&
            !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))
            throw DatabaseError("密码文件不可写入。")
        val temp = Files.createTempFile(directory, ".credential-", ".tmp")
        try {
            privatePermissions(temp, false)
            Files.writeString(temp, password, StandardCharsets.UTF_8)
            try {
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING)
            }
            privatePermissions(file, false)
        } finally {
            Files.deleteIfExists(temp)
        }
    }

    override suspend fun forget(account: String) = withContext(Dispatchers.IO) {
        Files.deleteIfExists(entry(account))
        Unit
    }
}
