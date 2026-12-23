package zhiqiu.dbviewer

import kotlin.test.*

class CatalogTest {
    private val table = Schema(Table("db", "t"),
        listOf(Field("id", "int", key = true, nullable = false), Field("title", "text")), "InnoDB")

    @Test fun enforceIdentityAndNullability() {
        val update = Change(table, listOf("1", ""), mapOf(1 to null), Operation.UPDATE)
        update.validate()
        assertFails { update.copy(values = mapOf(0 to "2")).validate() }
        assertFails { update.copy(before = null).validate() }
        assertFails { update.copy(schema = table.copy(engine = "VIEW")).validate() }
        assertFails { update.copy(op = Operation.INSERT, before = null, values = mapOf(0 to null)).validate() }
    }
}
