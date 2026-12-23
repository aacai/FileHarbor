package zhiqiu.app.fileharbor.core.util

import io.github.smyrgeorge.sqlx4k.ResultSet
import io.github.smyrgeorge.sqlx4k.mysql.MySQL
import io.github.smyrgeorge.sqlx4k.postgres.PostgreSQL
import kotlinx.coroutines.runBlocking

actual fun openRemoteSession(
    type: String,
    host: String,
    port: Int,
    database: String,
    user: String,
    password: String,
): DbSession {
    val normalizedType = type.lowercase()
    return when (normalizedType) {
        "postgresql" -> {
            val url = buildString {
                append("postgresql://").append(host)
                if (port > 0) append(':').append(port)
                if (database.isNotBlank()) append('/').append(database)
            }
            val db = PostgreSQL(url = url, username = user, password = password)
            Sqlx4kDbSession(
                query = { db.fetchAll(it).getOrThrow() },
                exec = { db.execute(it).getOrThrow() },
                closeDb = { runBlocking { db.close().getOrThrow() } },
                database = database.ifBlank { "public" },
                isMySql = false,
            )
        }
        "mysql", "mariadb" -> {
            val url = buildString {
                append("mysql://").append(host)
                if (port > 0) append(':').append(port)
                if (database.isNotBlank()) append('/').append(database)
            }
            val db = MySQL(url = url, username = user, password = password)
            Sqlx4kDbSession(
                query = { db.fetchAll(it).getOrThrow() },
                exec = { db.execute(it).getOrThrow() },
                closeDb = { runBlocking { db.close().getOrThrow() } },
                database = database,
                isMySql = true,
            )
        }
        else -> error("不支持的远端数据库类型: $type")
    }
}

private class Sqlx4kDbSession(
    private val query: suspend (String) -> ResultSet,
    private val exec: suspend (String) -> Long,
    private val closeDb: () -> Unit,
    private val database: String,
    private val isMySql: Boolean,
) : DbSession {
    private fun splitSchema(table: String): Pair<String, String> {
        val dot = table.indexOf('.')
        return if (dot > 0) table.substring(0, dot) to table.substring(dot + 1)
        else database to table
    }

    override fun quoteIdentifier(name: String): String =
        name.split('.').joinToString(".") { part ->
            if (isMySql) "`${part.replace("`", "``")}`" else "\"${part.replace("\"", "\"\"")}\""
        }

    override fun listObjects(): List<SqliteObjectInfo> {
        val sql = if (isMySql) {
            val schemaFilter = if (database.isNotBlank()) {
                "table_schema = ${sqlString(database)}"
            } else {
                "table_schema NOT IN ('mysql', 'information_schema', 'performance_schema', 'sys')"
            }
            "SELECT table_schema, table_name, table_type FROM information_schema.tables " +
                "WHERE $schemaFilter ORDER BY table_schema, table_name"
        } else {
            "SELECT 'public', table_name, table_type FROM information_schema.tables " +
                "WHERE table_schema = 'public' ORDER BY table_name"
        }
        return fetch(sql).rows.mapNotNull { row ->
            val schema = row.get(0).asStringOrNull() ?: return@mapNotNull null
            val name = row.get(1).asStringOrNull() ?: return@mapNotNull null
            val rawType = row.get(2).asStringOrNull()?.lowercase() ?: "table"
            val type = if (rawType.contains("view")) "view" else "table"
            val displayName = if (isMySql && database.isBlank()) "$schema.$name" else name
            SqliteObjectInfo(name = displayName, type = type, sql = "")
        }
    }

    override fun tableInfo(table: String): List<SqliteColumnInfo> {
        val (schema, name) = splitSchema(table)
        val t = sqlString(name)
        val sql = if (isMySql) {
            "SELECT column_name, data_type, is_nullable, column_default, column_key = 'PRI' AS pk " +
                "FROM information_schema.columns WHERE table_schema = ${sqlString(schema)} AND table_name = $t ORDER BY ordinal_position"
        } else {
            "SELECT c.column_name, c.data_type, c.is_nullable, c.column_default, " +
                "EXISTS (SELECT 1 FROM information_schema.table_constraints tc " +
                "JOIN information_schema.key_column_usage kcu ON tc.constraint_name = kcu.constraint_name " +
                "WHERE tc.constraint_type = 'PRIMARY KEY' AND tc.table_name = c.table_name " +
                "AND kcu.column_name = c.column_name) AS pk " +
                "FROM information_schema.columns c WHERE c.table_schema = 'public' AND c.table_name = $t " +
                "ORDER BY c.ordinal_position"
        }
        return fetch(sql).rows.map { row ->
            SqliteColumnInfo(
                name = row.get(0).asStringOrNull() ?: "",
                type = row.get(1).asStringOrNull() ?: "",
                notNull = row.get(2).asStringOrNull()?.equals("NO", ignoreCase = true) == true,
                defaultValue = row.get(3).asStringOrNull(),
                primaryKey = row.get(4).asStringOrNull() in setOf("true", "1", "YES", "Y"),
            )
        }
    }

    override fun foreignKeys(table: String): List<SqliteForeignKeyInfo> {
        val (schema, name) = splitSchema(table)
        val t = sqlString(name)
        val sql = if (isMySql) {
            "SELECT referenced_table_name, column_name, referenced_column_name " +
                "FROM information_schema.key_column_usage " +
                "WHERE table_schema = ${sqlString(schema)} AND table_name = $t AND referenced_table_name IS NOT NULL"
        } else {
            "SELECT ccu.table_name, kcu.column_name, ccu.column_name " +
                "FROM information_schema.table_constraints tc " +
                "JOIN information_schema.key_column_usage kcu ON tc.constraint_name = kcu.constraint_name " +
                "JOIN information_schema.constraint_column_usage ccu ON tc.constraint_name = ccu.constraint_name " +
                "WHERE tc.constraint_type = 'FOREIGN KEY' AND tc.table_name = $t"
        }
        return fetch(sql).rows.map { row ->
            SqliteForeignKeyInfo(
                table = row.get(0).asStringOrNull() ?: "",
                from = row.get(1).asStringOrNull() ?: "",
                to = row.get(2).asStringOrNull() ?: "",
            )
        }
    }

    override fun execute(sql: String, maxRows: Int): SqliteQueryResult {
        val trimmed = sql.trim().trimEnd(';', ' ', '\n', '\r')
        if (trimmed.isEmpty()) return SqliteQueryResult()
        val isRead = trimmed.startsWith("select", ignoreCase = true) ||
            trimmed.startsWith("with", ignoreCase = true) ||
            trimmed.startsWith("show", ignoreCase = true) ||
            trimmed.startsWith("explain", ignoreCase = true) ||
            trimmed.startsWith("describe", ignoreCase = true) ||
            trimmed.startsWith("pragma", ignoreCase = true)
        if (isRead) return fromResultSet(fetch(trimmed), maxRows)
        return SqliteQueryResult(affectedRows = runBlocking { exec(trimmed) }.toInt())
    }

    override fun executeScript(sql: String, maxRows: Int): List<SqliteQueryResult> =
        splitSqlStatements(sql).map { execute(it, maxRows) }

    override fun beginTransaction() {
        runBlocking { exec("BEGIN") }
    }

    override fun commit() {
        runBlocking { exec("COMMIT") }
    }

    override fun rollback() {
        runBlocking { exec("ROLLBACK") }
    }

    override fun close() = closeDb()

    private fun fetch(sql: String): ResultSet = runBlocking { query(sql) }

    private fun fromResultSet(result: ResultSet, maxRows: Int): SqliteQueryResult {
        val count = result.metadata.getColumnCount()
        val columns = (0 until count).map { result.metadata.getColumn(it).name }
        val rows = result.rows.take(maxRows).map { row ->
            (0 until count).map { index ->
                val column = row.get(index)
                if (column.isNull()) "NULL" else column.asStringOrNull() ?: ""
            }
        }
        return SqliteQueryResult(columns = columns, rows = rows, isSelect = true)
    }

    private fun sqlString(value: String): String = "'${value.replace("'", "''")}'"
}
