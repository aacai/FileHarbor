package zhiqiu.dbviewer

import com.mysql.cj.jdbc.MysqlDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.Connection
import java.sql.ResultSet
import java.sql.SQLException

private fun q(name: String) = "`" + name.replace("`", "``") + "`"
private val Table.sql get() = q(database) + "." + q(name)
private const val MAX_CHARS = 65536
private val binaryTypes = setOf("binary", "varbinary", "blob", "tinyblob", "longblob", "mediumblob",
    "bit", "geometry", "point", "polygon", "linestring", "multipoint", "multilinestring", "multipolygon", "geometrycollection")

class LocalMySql(port: Int, user: String, password: String) : Catalog {
    private val source = MysqlDataSource().apply {
        require(port in 1..65535 && user.isNotBlank())
        setServerName("127.0.0.1")
        setPort(port)
        setUser(user)
        setPassword(password)
        setConnectTimeout(5000)
        setSocketTimeout(20000)
        setTinyInt1isBit(false)
        setAllowMultiQueries(false)
        setAllowLoadLocalInfile(false)
    }

    private suspend fun <T> execute(write: Boolean = false, block: (Connection) -> T) = withContext(Dispatchers.IO) {
        var committing = false
        try {
            source.connection.use { c ->
                c.isReadOnly = !write
                c.autoCommit = false
                try {
                    val result = block(c)
                    if (write) {
                        committing = true
                        c.commit()
                    } else c.rollback()
                    result
                } catch (e: Exception) {
                    if (!committing) runCatching { c.rollback() }
                    throw e
                }
            }
        } catch (e: SQLException) {
            if (committing) throw DatabaseError("提交结果未知，请刷新核对后再操作。", true)
            if (e is com.mysql.cj.jdbc.exceptions.MySQLStatementCancelledException)
                throw DatabaseError("驱动已中断查询，服务器状态未确认。", interruption = QueryInterruption.DRIVER_CANCELLED)
            if (e.errorCode == 1317)
                throw DatabaseError("服务器已中断查询。", interruption = QueryInterruption.SERVER_INTERRUPTED)
            throw DatabaseError(when (e.errorCode) {
                1045 -> "用户名或密码不正确，请检查 MySQL 账号。"
                1044, 1142, 1143 -> "当前账号没有执行此操作的权限。"
                1062 -> "主键或唯一索引重复，请检查输入。"
                1451, 1452 -> "外键约束阻止了操作，请检查关联记录。"
                1205, 1213 -> "记录正被其他会话修改，请刷新后重试。"
                1048, 1364 -> "必填字段不能为空或缺少默认值。"
                1264, 1265, 1292, 1366, 1406 -> "输入值与列类型、长度或范围不匹配。"
                1064 -> "SQL 语法错误，请检查查询。"
                else -> if (e.sqlState?.startsWith("08") == true) "连接失败，请检查 MySQL 服务和端口。"
                    else "MySQL 错误 ${e.errorCode}（${e.sqlState}）"
            }, line = if (e.errorCode == 1064)
                Regex("""at line (\d+)$""").find(e.message.orEmpty())?.groupValues?.get(1)?.toIntOrNull() else null)
        }
    }

    private suspend fun names(sql: String) = execute { c ->
        c.createStatement().use { s -> s.executeQuery(sql).use { r ->
            buildList { while (r.next()) add(r.getString(1)) }.sorted()
        } }
    }

    override suspend fun databases() = names("SHOW DATABASES")
    override suspend fun tables(database: String) = execute { c ->
        c.prepareStatement("""SELECT TABLE_NAME, ENGINE, TABLE_ROWS, TABLE_COMMENT
            FROM information_schema.TABLES WHERE TABLE_SCHEMA=? ORDER BY TABLE_NAME""").use { s ->
            s.setString(1, database)
            s.executeQuery().use { r ->
                buildList {
                    while (r.next()) add(TableInfo(r.getString(1), r.getString(2) ?: "VIEW",
                        r.getString(3)?.toLongOrNull(), r.getString(4).orEmpty()))
                }
            }
        }
    }

    private fun schema(c: Connection, table: Table): Schema {
        // Lock table metadata for the duration of this transaction before validating column indices.
        c.createStatement().use { it.executeQuery("SELECT * FROM ${table.sql} LIMIT 0").close() }
        fun <T> metadata(sql: String, read: (ResultSet) -> T) = c.prepareStatement(sql).use { s ->
            s.setString(1, table.database)
            s.setString(2, table.name)
            s.executeQuery().use(read)
        }
        val engine = metadata("SELECT ENGINE FROM information_schema.TABLES WHERE TABLE_SCHEMA=? AND TABLE_NAME=?") {
            if (!it.next()) throw DatabaseError("表已不存在，请刷新目录。")
            it.getString(1) ?: "VIEW"
        }
        val keys = metadata("""SELECT INDEX_NAME, COLUMN_NAME, NULLABLE FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA=? AND TABLE_NAME=? AND NON_UNIQUE=0 ORDER BY INDEX_NAME, SEQ_IN_INDEX""") { r ->
            val indexes = linkedMapOf<String, MutableList<String?>>()
            while (r.next()) indexes.getOrPut(r.getString(1)) { mutableListOf() }
                .add(r.getString(2)?.takeIf { r.getString(3) != "YES" })
            indexes["PRIMARY"] ?: indexes.values.firstOrNull { null !in it }.orEmpty()
        }
        val fields = metadata("""SELECT COLUMN_NAME,COLUMN_TYPE,IS_NULLABLE,COLUMN_DEFAULT,EXTRA,DATA_TYPE,COLUMN_COMMENT
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=? AND TABLE_NAME=? ORDER BY ORDINAL_POSITION""") { r ->
            buildList {
                while (r.next()) {
                    val extra = r.getString(5)
                    add(Field(r.getString(1), r.getString(2), r.getString(1) in keys,
                        r.getString(3) == "YES", r.getString(4), extra.contains("auto_increment"),
                        extra.contains(" GENERATED"), r.getString(6).lowercase() in binaryTypes, r.getString(7)))
                }
            }
        }
        if (fields.isEmpty() || fields.count { it.key } != keys.size) throw DatabaseError("无法读取完整表结构。")
        return Schema(table, fields, engine)
    }

    private fun projection(schema: Schema) = schema.fields.joinToString { field ->
        val col = q(field.name)
        val value = if (field.binary) "HEX(LEFT($col, ${MAX_CHARS / 2 + 1}))" else "CAST($col AS CHAR CHARACTER SET utf8mb4)"
        "LEFT($value, ${MAX_CHARS + 1})"
    }

    private fun row(r: ResultSet, schema: Schema) = schema.fields.indices.map { r.getString(it + 1) }
    private fun Values.oversized() = any { it != null && it.length > MAX_CHARS }

    override suspend fun page(table: Table, query: Browse) = execute { c ->
        require(query.number >= 0)
        val schema = schema(c, table)
        val search = schema.fields.filterNot { it.binary }.filter { query.search.isNotBlank() }
        val textSearch = search.joinToString(" OR ") {
            "LOCATE(?, CAST(${q(it.name)} AS CHAR CHARACTER SET utf8mb4)) > 0"
        }
        val condition = query.condition
        val columnFilter = condition?.let {
            val column = q(it.field(schema).name)
            when (it.operator) {
                FilterOperator.IS_NULL -> "$column IS NULL"
                FilterOperator.EQUALS -> "BINARY CAST(${column} AS CHAR CHARACTER SET utf8mb4) = BINARY ?"
                FilterOperator.CONTAINS -> "LOCATE(LOWER(?), LOWER(CAST(${column} AS CHAR CHARACTER SET utf8mb4))) > 0"
            }
        }
        val where = listOfNotNull(textSearch.takeIf { it.isNotEmpty() }?.let { "($it)" }, columnFilter)
            .takeIf { it.isNotEmpty() }?.joinToString(" AND ", " WHERE ").orEmpty()
        val sort = schema.fields.firstOrNull { it.name == query.sort }
        val order = buildList {
            if (sort != null) add(q(sort.name) + if (query.desc) " DESC" else " ASC")
            schema.fields.filter { it.key && it != sort }.forEach { add(q(it.name)) }
        }
        val by = if (order.isEmpty()) "" else order.joinToString(prefix = " ORDER BY ")
        val sql = "SELECT ${projection(schema)} FROM ${table.sql}$where$by LIMIT ${PAGE_SIZE + 1} OFFSET ${query.number.toLong() * PAGE_SIZE}"
        c.prepareStatement(sql).use { s ->
            search.indices.forEach { s.setString(it + 1, query.search) }
            if (condition != null && condition.operator != FilterOperator.IS_NULL)
                s.setString(search.size + 1, condition.value)
            s.executeQuery().use { r ->
                val rows = buildList { while (size < PAGE_SIZE && r.next()) add(row(r, schema)) }
                Page(schema, rows, r.next(), rows.indices.filter { rows[it].oversized() }.toSet())
            }
        }
    }

    override suspend fun commit(change: Change) = execute(write = true) { c ->
        change.validate()
        val (expected, before, values, op) = change
        val schema = schema(c, expected.table)
        if (schema != expected) throw DatabaseError("表结构已变化，请重新加载。")
        val target = schema.table.sql
        val where = schema.keys.joinToString(" AND ") { q(schema.fields[it].name) + "=?" }
        val key = schema.keys.map { before?.get(it) }
        if (before != null) {
            require(!before.oversized())
            c.prepareStatement("SELECT ${projection(schema)} FROM $target WHERE $where FOR UPDATE").use { s ->
                key.forEachIndexed { i, value -> s.setString(i + 1, value) }
                s.executeQuery().use { r ->
                    if (!r.next()) throw DatabaseError("记录已被删除或定位键已变化，请刷新。")
                    val current = row(r, schema)
                    if (r.next()) throw DatabaseError("定位键匹配多条记录，已取消写入。")
                    if (current != before) throw DatabaseError("记录已被修改，已回滚。请对照冲突值并刷新。",
                        conflictingRow = current)
                }
            }
        }
        val columns = values.keys.map { q(schema.fields[it].name) }
        val sql = when (op) {
            Operation.INSERT -> "INSERT INTO $target (${columns.joinToString()}) VALUES (${columns.joinToString { "?" }})"
            Operation.UPDATE -> "UPDATE $target SET ${columns.joinToString { "$it=?" }} WHERE $where"
            Operation.DELETE -> "DELETE FROM $target WHERE $where"
        }
        c.prepareStatement(sql).use { s ->
            val args = values.values.toList() + if (before == null) emptyList() else key
            args.forEachIndexed { i, value -> s.setString(i + 1, value) }
            if (s.executeUpdate() != 1 || s.warnings != null) throw DatabaseError("写入有警告或影响行数异常，已回滚。")
        }
    }

    override suspend fun query(database: String, sql: String) = prepareQuery(database, sql).execute()

    override fun prepareQuery(database: String, sql: String) = object : QueryTask {
        @Volatile private var stopped = false
        @Volatile private var active: java.sql.Statement? = null

        override suspend fun stop() = withContext(Dispatchers.IO) {
            stopped = true
            active?.cancel()
            Unit
        }

        override suspend fun execute(): Page {
            val statement = selectRange(sql, 0, 0, whole = true).text(sql)
            try {
                return execute { c ->
                    c.catalog = database
                    c.createStatement().use { s ->
                        s.queryTimeout = 15
                        s.maxRows = PAGE_SIZE + 1
                        s.maxFieldSize = 4096
                        active = s
                        if (stopped) throw DatabaseError("已停止，查询未发送。", interruption = QueryInterruption.NOT_SENT)
                        s.executeQuery(statement).use { r ->
                            val md = r.metaData
                            val fields = (1..md.columnCount).map { Field(md.getColumnLabel(it), md.getColumnTypeName(it)) }
                            val schema = Schema(Table(database, "查询结果"), fields, "SELECT")
                            val rows = buildList { while (size < PAGE_SIZE && r.next()) add(row(r, schema)) }
                            Page(schema, rows, r.next())
                        }
                    }
                }
            } finally {
                active = null
            }
        }
    }
}
