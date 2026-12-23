package zhiqiu.dbviewer

const val PAGE_SIZE = 50

interface Catalog {
    suspend fun databases(): List<String>
    suspend fun tables(database: String): List<TableInfo>
    suspend fun page(table: Table, query: Browse): Page
    suspend fun commit(change: Change)
    suspend fun query(database: String, sql: String): Page
}

data class Table(val database: String, val name: String)
data class TableInfo(val name: String, val engine: String, val estimate: Long?, val comment: String)
data class Browse(val number: Int = 0, val search: String = "", val sort: String? = null, val desc: Boolean = false)
data class Field(
    val name: String,
    val type: String,
    val key: Boolean = false,
    val nullable: Boolean = true,
    val default: String? = null,
    val auto: Boolean = false,
    val generated: Boolean = false,
    val binary: Boolean = false,
    val comment: String = "",
) {
    fun editable(insert: Boolean) = !generated && !binary && !auto && (insert || !key)
}

data class Schema(val table: Table, val fields: List<Field>, val engine: String) {
    val keys get() = fields.indices.filter { fields[it].key }
    val readOnly: String? get() = when {
        table.database.lowercase() in setOf("mysql", "information_schema", "performance_schema", "sys") -> "系统库只读"
        !engine.equals("InnoDB", true) -> "视图或非 InnoDB 表只读"
        keys.isEmpty() || keys.any { fields[it].binary } -> "缺少可用主键或非空唯一键"
        else -> null
    }
}

typealias Values = List<String?>
data class Page(val schema: Schema, val rows: List<Values>, val hasNext: Boolean = false,
                val truncated: Set<Int> = emptySet())

enum class Operation(val label: String) { INSERT("新增"), UPDATE("修改"), DELETE("删除") }

// An absent entry means “keep original” or “let MySQL supply the default”. A present null is SQL NULL.
data class Change(val schema: Schema, val before: Values?, val values: Map<Int, String?>, val op: Operation) {
    fun validate() {
        require(schema.readOnly == null)
        val insert = op == Operation.INSERT
        require(if (insert) before == null else before?.size == schema.fields.size)
        require(op != Operation.UPDATE || values.isNotEmpty())
        require(op != Operation.DELETE || values.isEmpty())
        for ((i, value) in values) {
            val field = schema.fields[i]
            require(field.editable(insert) && (value != null || field.nullable))
        }
        if (before != null) require(schema.keys.all { before[it] != null })
    }
}

class DatabaseError(message: String, val uncertain: Boolean = false) : Exception(message)
