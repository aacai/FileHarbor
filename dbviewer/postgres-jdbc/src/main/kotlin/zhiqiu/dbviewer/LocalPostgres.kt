package zhiqiu.dbviewer

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.postgresql.ds.PGSimpleDataSource
import org.postgresql.util.PSQLException
import java.sql.Connection
import java.sql.ResultSet
import java.sql.SQLException
import java.sql.Statement
import java.sql.Types

private const val MAX_CHARS = 65536
internal fun quote(name: String) = "\"" + name.replace("\"", "\"\"") + "\""
private val Table.sql get() = quote(requireNotNull(namespace)) + "." + quote(name)

class LocalPostgres(private val port: Int, private val user: String, private val password: String) : Catalog, StructureEditor {
    override val dialect = SqlDialect.POSTGRESQL

    private fun connect(db: String) = PGSimpleDataSource().apply {
        serverNames = arrayOf("127.0.0.1")
        portNumbers = intArrayOf(port)
        databaseName = db
        connectTimeout = 5
        socketTimeout = 20
        applicationName = "dbviewer"
        readOnlyMode = "always"
        options = "-c standard_conforming_strings=on -c statement_timeout=15000 -c lock_timeout=5000"
    }.getConnection(user, password)

    private suspend fun <T> transaction(db: String, write: Boolean = false, block: (Connection) -> T): T =
        withContext(Dispatchers.IO) {
            var committing = false
            try {
                connect(db).use { c ->
                    c.isReadOnly = !write
                    c.autoCommit = false
                    try {
                        val value = block(c)
                        if (write) {
                            committing = true
                            c.commit()
                        } else c.rollback()
                        value
                    } catch (e: Exception) {
                        if (!committing) runCatching { c.rollback() }
                        throw e
                    }
                }
            } catch (e: SQLException) {
                if (committing && (e.sqlState == null || e.sqlState.startsWith("08")))
                    throw DatabaseError("提交结果未知，请重新读取核对。", uncertain = true)
                if (e.sqlState == "57014")
                    throw DatabaseError("服务器已中断查询（取消或超时）。", interruption = QueryInterruption.SERVER_INTERRUPTED)
                throw DatabaseError(when (e.sqlState) {
                    "28P01", "28000" -> "用户名或密码不正确，或服务器拒绝认证。"
                    "3D000" -> "数据库不存在，请刷新目录。"
                    "42501" -> "当前账号没有执行此操作的权限。"
                    "23505" -> "主键或唯一索引重复。"
                    "23503" -> "外键约束阻止了操作。"
                    "23502" -> "必填字段不能为空。"
                    "23514" -> "数据不符合检查约束。"
                    "42P07", "42701" -> "表名或列名已存在。"
                    "2BP01" -> "存在依赖对象，已取消删除。请先检查相关视图和约束。"
                    "42804", "42846" -> "无法自动转换类型，请检查现有数据和默认值。"
                    "3F000" -> "目标 schema 不存在。"
                    "42P01" -> "找不到表或视图，请检查 schema 和名称。"
                    "42703" -> "找不到指定的列。"
                    "42601" -> "SQL 语法错误。"
                    "25006" -> "只读查询禁止写入。"
                    "55P03", "40P01", "40001" -> "锁等待或并发冲突，请刷新后核对。"
                    else -> when (e.sqlState?.take(2)) {
                        "08" -> "连接失败，请检查 PostgreSQL 服务和端口。"
                        "22" -> "输入值与类型或长度不匹配。"
                        else -> "PostgreSQL 错误 ${e.sqlState.orEmpty()}"
                    }
                }, position = (e as? PSQLException)?.serverErrorMessage?.position?.takeIf { it > 0 })
            }
        }

    override suspend fun databases() = transaction("postgres") { c ->
        c.createStatement().use { s ->
            s.executeQuery("""SELECT datname FROM pg_catalog.pg_database
                WHERE datallowconn AND NOT datistemplate AND has_database_privilege(datname, 'CONNECT')
                ORDER BY datname""").use { r -> buildList { while (r.next()) add(r.getString(1)) } }
        }
    }

    override suspend fun tables(database: String) = transaction(database) { c ->
        c.createStatement().use { s ->
            s.executeQuery("""SELECT n.nspname, c.relname, c.relkind, c.reltuples::bigint,
                    obj_description(c.oid, 'pg_class')
                FROM pg_catalog.pg_class c JOIN pg_catalog.pg_namespace n ON n.oid=c.relnamespace
                WHERE c.relkind IN ('r','p','v','m','f') AND n.nspname !~ '^pg_' AND n.nspname <> 'information_schema'
                  AND has_schema_privilege(n.oid, 'USAGE') AND has_table_privilege(c.oid, 'SELECT')
                ORDER BY n.nspname, c.relname""").use { r ->
                buildList {
                    while (r.next()) add(TableInfo(r.getString(2), kind(r.getString(3)),
                        r.getLong(4).takeIf { it >= 0 }, r.getString(5).orEmpty(), r.getString(1)))
                }
            }
        }
    }

    private fun kind(code: String) = when (code) {
        "r" -> "PostgreSQL"
        "v", "m" -> "VIEW"
        "p" -> "分区表"
        else -> "外部表"
    }

    private fun schema(c: Connection, table: Table): Schema {
        val sql = """SELECT a.attname, format_type(a.atttypid,a.atttypmod), a.attnotnull,
              pg_get_expr(d.adbin,d.adrelid), a.attidentity, a.attgenerated, a.atttypid='bytea'::regtype,
              col_description(t.oid,a.attnum), a.attnum = ANY(k.conkey), t.relkind, t.relhassubclass OR t.relispartition OR
              EXISTS (SELECT 1 FROM pg_catalog.pg_inherits i WHERE i.inhrelid=t.oid), t.oid, obj_description(t.oid, 'pg_class')
            FROM pg_catalog.pg_class t JOIN pg_catalog.pg_namespace n ON n.oid=t.relnamespace
            JOIN pg_catalog.pg_attribute a ON a.attrelid=t.oid
            LEFT JOIN pg_catalog.pg_attrdef d ON d.adrelid=t.oid AND d.adnum=a.attnum
            LEFT JOIN pg_catalog.pg_constraint k ON k.conrelid=t.oid AND k.contype='p'
            WHERE n.nspname=? AND t.relname=? AND a.attnum>0 AND NOT a.attisdropped ORDER BY a.attnum"""
        return c.prepareStatement(sql).use { s ->
            s.setString(1, table.namespace)
            s.setString(2, table.name)
            s.executeQuery().use { r ->
                var engine = ""
                var oid: Long? = null
                var comment = ""
                val fields = buildList {
                    while (r.next()) {
                        oid = r.getLong(12)
                        comment = r.getString(13).orEmpty()
                        engine = if (r.getBoolean(11)) "继承或分区表" else kind(r.getString(10))
                        val default = r.getString(4)
                        add(Field(r.getString(1), r.getString(2), r.getBoolean(9), !r.getBoolean(3), default,
                            r.getString(5).isNotEmpty() || default?.startsWith("nextval(") == true,
                            r.getString(6).isNotEmpty(), r.getBoolean(7), r.getString(8).orEmpty()))
                    }
                }
                if (fields.isEmpty()) throw DatabaseError("没有可读取的字段，请刷新目录。")
                Schema(table, fields, engine, oid, comment)
            }
        }
    }

    private fun projection(schema: Schema) = schema.fields.joinToString { "left(${quote(it.name)}::text, ${MAX_CHARS + 1})" }
    private fun ResultSet.values(schema: Schema) = schema.fields.indices.map { getString(it + 1) }
    private fun Values.oversized() = any { it != null && it.length > MAX_CHARS }

    private fun readPage(r: ResultSet, schema: Schema): Page {
        val rows = buildList { while (size < PAGE_SIZE && r.next()) add(r.values(schema)) }
        return Page(schema, rows, r.next(), rows.indices.filter { rows[it].oversized() }.toSet())
    }

    override suspend fun page(table: Table, query: Browse) = transaction(table.database) { c ->
        require(query.number >= 0)
        val schema = schema(c, table)
        val search = schema.fields.filter { !it.binary && query.search.isNotBlank() }
        val textSearch = search.joinToString(" OR ") {
            "strpos(lower(${quote(it.name)}::text),lower(?)) > 0"
        }
        val condition = query.condition
        val columnFilter = condition?.let {
            val column = quote(it.field(schema).name)
            when (it.operator) {
                FilterOperator.IS_NULL -> "$column IS NULL"
                FilterOperator.EQUALS -> "${column}::text = ?"
                FilterOperator.CONTAINS -> "strpos(lower(${column}::text),lower(?)) > 0"
            }
        }
        val where = listOfNotNull(textSearch.takeIf { it.isNotEmpty() }?.let { "($it)" }, columnFilter)
            .takeIf { it.isNotEmpty() }?.joinToString(" AND ", " WHERE ").orEmpty()
        val sort = schema.fields.find { it.name == query.sort }
        val order = buildList {
            if (sort != null) add(quote(sort.name) + if (query.desc) " DESC" else " ASC")
            schema.fields.filter { it.key && it != sort }.forEach { add(quote(it.name)) }
        }
        val by = if (order.isEmpty()) "" else order.joinToString(prefix = " ORDER BY ")
        val sql = "SELECT ${projection(schema)} FROM ${table.sql}$where$by LIMIT ${PAGE_SIZE + 1} OFFSET ${query.number.toLong() * PAGE_SIZE}"
        c.prepareStatement(sql).use { s ->
            search.indices.forEach { s.setString(it + 1, query.search) }
            if (condition != null && condition.operator != FilterOperator.IS_NULL)
                s.setString(search.size + 1, condition.value)
            s.executeQuery().use { readPage(it, schema) }
        }
    }

    override suspend fun commit(change: Change) = transaction(change.schema.table.database, write = true) { c ->
        change.validate()
        val (expected, before, values, op) = change
        val target = expected.table.sql
        c.createStatement().use { it.execute("LOCK TABLE $target IN ROW EXCLUSIVE MODE") }
        val schema = schema(c, expected.table)
        if (schema != expected) throw DatabaseError("表结构已变化，请刷新后核对。")
        val where = schema.keys.joinToString(" AND ") { quote(schema.fields[it].name) + "=?" }
        val keys = if (before == null) emptyList() else schema.keys.map { before[it] }
        if (before != null) {
            require(!before.oversized())
            c.prepareStatement("SELECT ${projection(schema)} FROM $target WHERE $where FOR UPDATE").use { s ->
                keys.forEachIndexed { i, v -> s.setObject(i + 1, v, Types.OTHER) }
                s.executeQuery().use { r ->
                    if (!r.next()) throw DatabaseError("记录已被删除或定位键已变化，请刷新。")
                    val current = r.values(schema)
                    if (r.next()) throw DatabaseError("定位键匹配多条记录，已取消写入。")
                    if (current != before) throw DatabaseError("记录已被修改，已回滚。请对照冲突值并刷新。",
                        conflictingRow = current)
                }
            }
        }
        val columns = values.keys.map { quote(schema.fields[it].name) }
        val sql = when (op) {
            Operation.INSERT -> if (columns.isEmpty()) "INSERT INTO $target DEFAULT VALUES"
                else "INSERT INTO $target (${columns.joinToString()}) VALUES (${columns.joinToString { "?" }})"
            Operation.UPDATE -> "UPDATE $target SET ${columns.joinToString { "$it=?" }} WHERE $where"
            Operation.DELETE -> "DELETE FROM $target WHERE $where"
        }
        c.prepareStatement(sql).use { s ->
            (values.values + keys).forEachIndexed { i, v -> s.setObject(i + 1, v, Types.OTHER) }
            if (s.executeUpdate() != 1 || s.warnings != null) throw DatabaseError("写入有警告或影响行数异常，已回滚。")
        }
    }

    override suspend fun dependencies(schema: Schema, field: Field?) = transaction(schema.table.database) { c ->
        if (schema(c, schema.table) != schema) throw DatabaseError("结构已变化，请刷新。")
        val sql = """SELECT DISTINCT pg_catalog.pg_describe_object(d.classid, d.objid, d.objsubid)
            FROM pg_catalog.pg_depend d
            WHERE d.refclassid='pg_catalog.pg_class'::regclass AND d.refobjid=?::oid
              AND (?::text IS NULL OR d.refobjsubid=(SELECT attnum FROM pg_catalog.pg_attribute
                WHERE attrelid=d.refobjid AND attname=? AND NOT attisdropped))
            ORDER BY 1 LIMIT 21"""
        c.prepareStatement(sql).use { s ->
            s.setLong(1, requireNotNull(schema.objectId))
            s.setString(2, field?.name)
            s.setString(3, field?.name)
            s.executeQuery().use { r -> buildList { while (r.next()) add(r.getString(1)) } }
        }
    }

    override fun preview(edit: StructureEdit) = postgresPlan(edit)

    override suspend fun applyStructure(edit: StructureEdit, confirmation: String) {
        val plan = preview(edit)
        if (edit.confirmName != null && confirmation != edit.confirmName)
            throw DatabaseError("确认名称不匹配。")
        transaction(edit.table.database, write = true) { c ->
            c.createStatement().use { s ->
                s.setEscapeProcessing(false)
                if (edit.original != null) {
                    s.execute("LOCK TABLE ONLY ${edit.table.sql} IN ACCESS EXCLUSIVE MODE")
                    if (schema(c, edit.table) != edit.original)
                        throw DatabaseError("原表或列定义已变化，请刷新结构后重新操作。")
                }
                s.execute("SET LOCAL search_path = pg_catalog")
                for (sql in plan) s.execute(sql)
            }
        }
    }

    override suspend fun query(database: String, sql: String) = prepareQuery(database, sql).execute()

    override fun prepareQuery(database: String, sql: String) = object : QueryTask {
        @Volatile private var active: Statement? = null
        @Volatile private var stopped = false

        override suspend fun stop() = withContext(Dispatchers.IO) {
            stopped = true
            active?.cancel()
            Unit
        }

        override suspend fun execute(): Page {
            val text = selectRange(sql, 0, 0, whole = true, dialect = dialect).text(sql)
            try {
                return transaction(database) { c ->
                    c.createStatement().use { s ->
                        s.setEscapeProcessing(false)
                        s.maxRows = PAGE_SIZE + 1
                        s.fetchSize = PAGE_SIZE + 1
                        s.maxFieldSize = 4096
                        active = s
                        if (stopped) throw DatabaseError("已停止，查询未发送。", interruption = QueryInterruption.NOT_SENT)
                        s.executeQuery(text).use { r ->
                            val md = r.metaData
                            val fields = (1..md.columnCount).map { Field(md.getColumnLabel(it), md.getColumnTypeName(it)) }
                            readPage(r, Schema(Table(database, "查询结果"), fields, "SELECT"))
                        }
                    }
                }
            } finally { active = null }
        }
    }
}
