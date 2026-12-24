package zhiqiu.dbviewer

import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission
import java.util.Comparator
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LocalCredentialsTest {
    @Test
    fun savesUpdatesAndForgetsInPrivateDirectory() = runBlocking {
        val root = Files.createTempDirectory("dbviewer-credentials-test-")
        try {
            val directory = root.resolve("credentials")
            val credentials = LocalCredentials(directory)
            val first = "postgresql://127.0.0.1:5432/postgres"
            val second = "mysql://127.0.0.1:3306/root"
            assertNull(credentials.load(first))
            credentials.save(first, "first password")
            credentials.save(second, "separate password")
            credentials.save(first, "updated password")
            assertEquals("updated password", credentials.load(first))
            assertEquals("separate password", credentials.load(second))
            val entries = Files.list(directory).use { it.toList() }
            assertEquals(2, entries.size)
            assertFalse(entries.any { it.fileName.toString().contains("postgres") })
            if (Files.getFileStore(directory).supportsFileAttributeView("posix")) {
                val allowed = setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE)
                assertEquals(allowed + PosixFilePermission.OWNER_EXECUTE,
                    Files.getPosixFilePermissions(directory))
                assertTrue(entries.all { Files.getPosixFilePermissions(it) == allowed })
            }
            credentials.forget(first)
            assertNull(credentials.load(first))
            assertEquals("separate password", credentials.load(second))
        } finally {
            Files.walk(root).use { paths ->
                paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists)
            }
        }
    }
}
