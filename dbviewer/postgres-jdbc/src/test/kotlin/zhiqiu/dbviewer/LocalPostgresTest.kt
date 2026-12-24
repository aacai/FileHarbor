package zhiqiu.dbviewer

import java.sql.DriverManager
import java.util.UUID
import kotlin.test.*
import kotlinx.coroutines.*

class LocalPostgresTest {
    @Test fun isolatedDatabase() {
        val password = System.getenv("DBVIEWER_PG_TEST_PASSWORD") ?: return
        val port = System.getenv("DBVIEWER_PG_TEST_PORT")?.toInt() ?: 5432
        val user = System.getenv("DBVIEWER_PG_TEST_USER") ?: "postgres"
        val catalog = LocalPostgres(port, user, password)
        val url = "jdbc:postgresql://127.0.0.1:$port/"
        val db = "dbviewer_test_" + UUID.randomUUID().toString().replace("-", "")
        DriverManager.getConnection(url + "postgres", user, password).use { admin ->
            admin.createStatement().use { create ->
                create.execute("CREATE DATABASE $db")
                try {
                    DriverManager.getConnection(url + db, user, password).use { c ->
                        c.createStatement().use { s ->
                            s.execute("CREATE SCHEMA archive")
                            s.execute("""CREATE TABLE public.items(id int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                title varchar(80) NOT NULL UNIQUE, note text, enabled boolean DEFAULT true,
                                size int GENERATED ALWAYS AS (length(title)) STORED)""")
                            s.execute("CREATE TABLE archive.items(id int)")
                            s.execute("CREATE VIEW public.item_names AS SELECT title FROM public.items")
                        }
                    }
                    runBlocking {
                        assertTrue(db in catalog.databases())
                        assertEquals(listOf("archive.items", "public.item_names", "public.items"),
                            catalog.tables(db).map { it.displayName })
                        val table = Table(db, "items", "public")
                        suspend fun read() = catalog.page(table, Browse())
                        assertNotNull(catalog.page(table.copy(namespace = "archive"), Browse()).schema.readOnly)
                        assertNotNull(catalog.page(table.copy(name = "item_names"), Browse()).schema.readOnly)
                        val schema = read().schema
                        assertNull(schema.readOnly)
                        assertTrue(schema.fields[0].auto && schema.fields[4].generated)
                        val add = Change(schema, null, mapOf(1 to "A'中文", 2 to null), Operation.INSERT)
                        catalog.commit(add)
                        assertFailsWith<DatabaseError> { catalog.commit(add) }
                        val before = read().rows.single()
                        assertEquals(listOf("1", "A'中文", null, "true", "4"), before)
                        suspend fun filtered(column: String, op: FilterOperator, value: String = "") =
                            catalog.page(table, Browse(condition = ColumnFilter(column, op, value))).rows
                        assertEquals(listOf(before), filtered("title", FilterOperator.EQUALS, "A'中文"))
                        assertEquals(listOf(before), filtered("title", FilterOperator.CONTAINS, "a'中"))
                        assertEquals(listOf(before), filtered("note", FilterOperator.IS_NULL))
                        assertTrue(filtered("note", FilterOperator.EQUALS).isEmpty())
                        assertFailsWith<DatabaseError> { filtered("missing", FilterOperator.EQUALS, "1") }
                        val update = Change(schema, before, mapOf(2 to "", 3 to "false"), Operation.UPDATE)
                        catalog.commit(update)
                        val conflict = assertFailsWith<DatabaseError> { catalog.commit(update) }
                        val current = catalog.page(table, Browse(search = "a'中", sort = "title", desc = true)).rows.single()
                        assertEquals(current, conflict.conflictingRow)
                        assertEquals("", current[2])
                        assertEquals("false", current[3])
                        assertEquals("A'中文", catalog.query(db, "SELECT title FROM public.items").rows.single().single())
                        assertEquals("on", catalog.query(db, "SELECT current_setting('transaction_read_only')").rows.single().single())
                        assertFailsWith<DatabaseError> { catalog.query(db, "SELECT 1; DELETE FROM public.items") }
                        assertFailsWith<DatabaseError> { catalog.query(db, "SELECT 1 INTO t") }
                        val invalid = assertFailsWith<DatabaseError> { catalog.query(db, "SELECT missing FROM public.items") }
                        assertEquals(8, invalid.position)
                        val page = catalog.query(db, "SELECT generate_series(1, 100)")
                        assertTrue(page.hasNext && page.rows.size == PAGE_SIZE)
                        val slow = catalog.prepareQuery(db, "SELECT pg_sleep(10)")
                        val execution = async { runCatching { slow.execute() } }
                        delay(500)
                        slow.stop()
                        val stopped = withTimeout(5000) { execution.await() }.exceptionOrNull()
                        assertIs<DatabaseError>(stopped)
                        assertEquals(QueryInterruption.SERVER_INTERRUPTED, stopped.interruption)
                        catalog.commit(Change(schema, current, emptyMap(), Operation.DELETE))
                        assertTrue(read().rows.isEmpty())
                        assertTrue(catalog.dependencies(schema, schema.fields.first { it.name == "title" }).any { "item_names" in it })
                        assertFailsWith<DatabaseError> { catalog.applyStructure(StructureEdit.Drop(schema), "items") }
                        structure(catalog, db)
                    }
                } finally {
                    create.execute("DROP DATABASE $db")
                    create.executeQuery("SELECT 1 FROM pg_database WHERE datname='$db'").use { assertFalse(it.next()) }
                }
            }
        }
    }

    private suspend fun structure(catalog: LocalPostgres, db: String) {
        val table = Table(db, "order\"s", "archive")
        val columns = listOf(ColumnDefinition("id", "bigint", key = true, identity = true),
            ColumnDefinition("note", "text"))
        val create = StructureEdit.Create(table, columns)
        assertFailsWith<DatabaseError> {
            catalog.preview(StructureEdit.Create(table, listOf(ColumnDefinition("x", "text); DROP TABLE items; --"))))
        }
        assertFailsWith<DatabaseError> { catalog.preview(StructureEdit.Create(table.copy(namespace = "pg_catalog"), columns)) }
        catalog.applyStructure(create, "")
        val initial = catalog.page(table, Browse()).schema
        catalog.commit(Change(initial, null, emptyMap(), Operation.INSERT))
        val renamed = table.copy(name = "订单")
        catalog.applyStructure(StructureEdit.Rename(initial, renamed.name), "")
        suspend fun read() = catalog.page(renamed, Browse())
        val old = read().schema
        catalog.applyStructure(StructureEdit.Comment(old, null, "表 '备注'"), "")
        assertFailsWith<DatabaseError> { catalog.applyStructure(StructureEdit.Comment(old, null, ""), "") }
        val updated = read().schema
        assertEquals("表 '备注'", updated.comment)
        catalog.applyStructure(StructureEdit.Comment(updated, updated.fields.first(), "编号"), "")
        val before = read().schema
        assertEquals("编号", before.fields.first().comment)
        val literal = "a'\\b; -- ?{}"
        catalog.applyStructure(StructureEdit.Add(before, ColumnDefinition("value", "text", defaultValue = literal)), "")
        assertEquals(literal, read().rows.single().last())
        assertFailsWith<DatabaseError> { catalog.applyStructure(StructureEdit.Drop(before), renamed.name) }
        val three = read().schema
        // Default and type changes precede SET NOT NULL. A NULL row must roll all three back.
        assertFailsWith<DatabaseError> {
            catalog.applyStructure(StructureEdit.Alter(three, three.fields[1], "memo", "varchar(80)",
                false, true, "fallback"), "")
        }
        assertEquals(three, read().schema)
        catalog.applyStructure(StructureEdit.Alter(three, three.fields.last(), "label", "varchar(80)",
            false, true, "new"), "")
        val changed = read().schema
        assertEquals("label", changed.fields.last().name)
        assertFalse(changed.fields.last().nullable)
        assertTrue(changed.fields.last().type.contains("80"))
        catalog.commit(Change(changed, null, emptyMap(), Operation.INSERT))
        assertEquals("new", read().rows.last().last())
        val remove = StructureEdit.Remove(changed, changed.fields.last())
        assertFailsWith<DatabaseError> { catalog.applyStructure(remove, "wrong") }
        catalog.applyStructure(remove, "label")
        val two = read().schema
        assertEquals(2, two.fields.size)
        assertFailsWith<DatabaseError> { catalog.applyStructure(StructureEdit.Drop(two), "") }
        catalog.applyStructure(StructureEdit.Drop(two), renamed.name)
        catalog.applyStructure(StructureEdit.Create(renamed, columns), "")
        assertFailsWith<DatabaseError> { catalog.applyStructure(StructureEdit.Drop(two), renamed.name) }
        catalog.applyStructure(StructureEdit.Drop(read().schema), renamed.name)
        assertFalse(catalog.tables(db).any { it.name == renamed.name })
    }
}
