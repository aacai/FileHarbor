package zhiqiu.dbviewer

const val PAGE_SIZE = 50

enum class SqlDialect { MYSQL, POSTGRESQL }

interface Catalog {
    val dialect: SqlDialect get() = SqlDialect.MYSQL
    suspend fun databases(): List<String>
    suspend fun tables(database: String): List<TableInfo>
    suspend fun page(table: Table, query: Browse): Page
    suspend fun commit(change: Change)
    suspend fun query(database: String, sql: String): Page
    fun prepareQuery(database: String, sql: String): QueryTask = object : QueryTask {
        override suspend fun execute() = query(database, sql)
        override suspend fun stop() = Unit
    }
}

data class Table(val database: String, val name: String, val namespace: String? = null)
data class TableInfo(val name: String, val engine: String, val estimate: Long?, val comment: String, val namespace: String? = null) {
    val displayName get() = namespace?.let { "$it.$name" } ?: name
}
enum class FilterOperator { EQUALS, CONTAINS, IS_NULL }

data class ColumnFilter(val column: String, val operator: FilterOperator, val value: String = "") {
    fun field(schema: Schema): Field = schema.fields.firstOrNull {
        it.name == column && (!it.binary || operator == FilterOperator.IS_NULL)
    } ?: throw DatabaseError("筛选列不可用，请清除或重新选择筛选列。")
}

data class Browse(val number: Int = 0, val search: String = "", val sort: String? = null, val desc: Boolean = false,
                  val condition: ColumnFilter? = null)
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

data class Schema(val table: Table, val fields: List<Field>, val engine: String, val objectId: Long? = null, val comment: String = "") {
    val keys get() = fields.indices.filter { fields[it].key }
    val readOnly: String? get() = when {
        table.namespace != null && (table.namespace.startsWith("pg_") || table.namespace == "information_schema") -> "系统 schema 只读"
        table.namespace != null && engine != "PostgreSQL" -> "视图、分区、继承或外部表只读"
        table.namespace != null && (keys.isEmpty() || keys.any { fields[it].binary }) -> "缺少可用主键"
        table.namespace != null -> null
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

// An absent entry means “keep original” or “let the database supply the default”. A present null is SQL NULL.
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

enum class QueryInterruption { NOT_SENT, DRIVER_CANCELLED, SERVER_INTERRUPTED }

class DatabaseError(
    message: String,
    val uncertain: Boolean = false,
    val line: Int? = null,
    val position: Int? = null,
    val interruption: QueryInterruption? = null,
    val conflictingRow: Values? = null,
) : Exception(message)
