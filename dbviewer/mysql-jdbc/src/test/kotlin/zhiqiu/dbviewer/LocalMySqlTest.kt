package zhiqiu.dbviewer

import java.sql.DriverManager
import java.util.UUID
import kotlin.test.*
import kotlinx.coroutines.*

class LocalMySqlTest {
    @Test fun realTransactions() {
        val password = System.getenv("DBVIEWER_TEST_PASSWORD") ?: return
        val db = "dbviewer_test_" + UUID.randomUUID().toString().replace("-", "")
        val port = System.getenv("DBVIEWER_TEST_PORT")?.toInt() ?: 3306
        val catalog = LocalMySql(port, "root", password)
        DriverManager.getConnection("jdbc:mysql://127.0.0.1:$port/", "root", password).use { c ->
            c.createStatement().use { s ->
                s.execute("CREATE DATABASE $db CHARACTER SET utf8mb4")
                try {
                    s.execute("CREATE TABLE $db.items (id INT PRIMARY KEY AUTO_INCREMENT, title VARCHAR(80) UNIQUE, note TEXT, enabled TINYINT(1) DEFAULT 1) ENGINE=InnoDB")
                    val table = Table(db, "items")
                    runBlocking {
                        assertTrue(db in catalog.databases())
                        assertEquals(listOf("items"), catalog.tables(db).map { it.name })
                        suspend fun read() = catalog.page(table, Browse())
                        val schema = read().schema
                        val add = Change(schema, null, mapOf(1 to "A'中文", 2 to null), Operation.INSERT)
                        catalog.commit(add)
                        val old = read().rows.single()
                        assertEquals(listOf("1", "A'中文", null, "1"), old)
                        assertFailsWith<DatabaseError> { catalog.commit(add) }
                        val edit = Change(schema, old, mapOf(2 to ""), Operation.UPDATE)
                        catalog.commit(edit)
                        assertEquals("", read().rows.single()[2])
                        assertFailsWith<DatabaseError> { catalog.commit(edit.copy(values = mapOf(2 to "stale"))) }
                        val search = Browse(search = "A'中", sort = "title", desc = true)
                        val current = catalog.page(table, search).rows.single()
                        assertEquals("", current[2])
                        assertEquals("A'中文", catalog.query(db, "SELECT title FROM items").rows.single().single())
                        assertEquals("a;b", catalog.query(db, "/* ; */ SELECT 'a;b'; -- end").rows.single().single())
                        assertFailsWith<DatabaseError> { catalog.query(db, "SELECT 1; DELETE FROM items") }
                        val slow = catalog.prepareQuery(db, "SELECT SLEEP(10)")
                        val execution = async { runCatching { slow.execute() } }
                        delay(500)
                        slow.stop()
                        val stopped = withTimeout(5000) { execution.await() }.exceptionOrNull()
                        assertIs<DatabaseError>(stopped)
                        assertTrue(stopped.interruption in setOf(QueryInterruption.SERVER_INTERRUPTED, QueryInterruption.DRIVER_CANCELLED))
                        catalog.commit(Change(schema, current, emptyMap(), Operation.DELETE))
                        assertTrue(read().rows.isEmpty())
                    }
                } finally {
                    s.execute("DROP DATABASE $db")
                }
            }
        }
    }
}
