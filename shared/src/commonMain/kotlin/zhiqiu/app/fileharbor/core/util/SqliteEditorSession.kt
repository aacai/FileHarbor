package zhiqiu.app.fileharbor.core.util

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

data class SqliteObjectInfo(
    val name: String,
    val type: String,
    val sql: String,
)

data class SqliteColumnInfo(
    val name: String,
    val type: String,
    val notNull: Boolean,
    val primaryKey: Boolean,
    val defaultValue: String?,
)

data class SqliteForeignKeyInfo(
    val table: String,
    val from: String,
    val to: String,
)

data class SqliteQueryResult(
    val columns: List<String> = emptyList(),
    val rows: List<List<String>> = emptyList(),
    val affectedRows: Int = 0,
    val isSelect: Boolean = false,
)

/** 数据库会话抽象：本地 SQLite 与未来的远端驱动都实现这一层。 */
interface DbSession {
    fun listObjects(): List<SqliteObjectInfo>
    fun tableInfo(table: String): List<SqliteColumnInfo>
    fun foreignKeys(table: String): List<SqliteForeignKeyInfo>
    fun execute(sql: String, maxRows: Int = 500): SqliteQueryResult
    fun executeScript(sql: String, maxRows: Int = 500): List<SqliteQueryResult>
    fun beginTransaction()
    fun commit()
    fun rollback()
    fun close()

    /** 引用表名/列名；MySQL 使用反引号，SQLite/PostgreSQL 使用双引号。 */
    fun quoteIdentifier(name: String): String = "\"${name.replace("\"", "\"\"")}\""
}

/**
 * 运行时 SQLite 会话：直接用 BundledSQLiteDriver 打开任意库文件，不经过 Room。
 * 所有调用方应在 IO 线程使用，并在结束后 [close]。
 */
class SqliteEditorSession internal constructor(
    private val connection: SQLiteConnection,
) : DbSession {
    override fun listObjects(): List<SqliteObjectInfo> {
        val result = mutableListOf<SqliteObjectInfo>()
        connection.prepare("SELECT name, type, sql FROM sqlite_master ORDER BY type, name").use {
            while (it.step()) {
                result += SqliteObjectInfo(
                    name = it.getText(0),
                    type = it.getText(1),
                    sql = if (it.isNull(2)) "" else it.getText(2),
                )
            }
        }
        return result
    }

    override fun tableInfo(table: String): List<SqliteColumnInfo> {
        val result = mutableListOf<SqliteColumnInfo>()
        connection.prepare("PRAGMA table_info(${quote(table)})").use {
            while (it.step()) {
                result += SqliteColumnInfo(
                    name = it.getText(1),
                    type = it.getText(2),
                    notNull = it.getInt(3) != 0,
                    defaultValue = if (it.isNull(4)) null else it.getText(4),
                    primaryKey = it.getInt(5) != 0,
                )
            }
        }
        return result
    }

    override fun foreignKeys(table: String): List<SqliteForeignKeyInfo> {
        val result = mutableListOf<SqliteForeignKeyInfo>()
        connection.prepare("PRAGMA foreign_key_list(${quote(table)})").use {
            while (it.step()) {
                result += SqliteForeignKeyInfo(
                    table = it.getText(2),
                    from = it.getText(3),
                    to = it.getText(4),
                )
            }
        }
        return result
    }

    /**
     * 执行单条 SQL。是否为查询由 SQLite 返回列数决定，不再靠 SQL 前缀猜测。
     * 查询最多抓取 [maxRows] 行；写操作返回影响行数。
     */
    override fun execute(sql: String, maxRows: Int): SqliteQueryResult {
        val trimmed = sql.trim().trimEnd(';', ' ', '\n', '\r')
        if (trimmed.isEmpty()) return SqliteQueryResult()
        val stmt = connection.prepare(trimmed)
        stmt.use {
            val columnCount = it.getColumnCount()
            if (columnCount > 0) {
                val columns = (0 until columnCount).map(it::getColumnName)
                val rows = mutableListOf<List<String>>()
                while (it.step() && rows.size < maxRows) {
                    rows += (0 until columnCount).map { index -> cellText(it, index) }
                }
                return SqliteQueryResult(columns = columns, rows = rows, isSelect = true)
            }
            while (it.step()) { /* DDL / DML 的 step 不返回行 */ }
        }
        return SqliteQueryResult(affectedRows = changes())
    }

    override fun executeScript(sql: String, maxRows: Int): List<SqliteQueryResult> =
        splitSqlStatements(sql).map { execute(it, maxRows) }

    override fun beginTransaction() = exec("BEGIN")

    override fun commit() = exec("COMMIT")

    override fun rollback() = exec("ROLLBACK")

    override fun close() = connection.close()

    private fun changes(): Int =
        connection.prepare("SELECT changes()").use { if (it.step()) it.getInt(0) else 0 }

    private fun exec(sql: String) {
        connection.prepare(sql).use { while (it.step()) { /* no rows */ } }
    }

    private fun cellText(stmt: SQLiteStatement, index: Int): String {
        if (stmt.isNull(index)) return "NULL"
        // 1=INTEGER 2=FLOAT 3=TEXT 4=BLOB 5=NULL（androidx.sqlite 列类型常量）
        return when (stmt.getColumnType(index)) {
            1 -> stmt.getLong(index).toString()
            2 -> stmt.getDouble(index).toString()
            4 -> {
                val blob = stmt.getBlob(index)
                "<BLOB ${blob.size}B>"
            }
            else -> stmt.getText(index)
        }
    }
}

/** 只读打开：SQLite 原生 OPEN_READONLY，并额外打开 query_only 防止绕过。 */
fun openSqliteSession(path: String, readOnly: Boolean = false): SqliteEditorSession {
    val flags = if (readOnly) SQLITE_OPEN_READONLY else SQLITE_OPEN_READWRITE or SQLITE_OPEN_CREATE
    val session = SqliteEditorSession(BundledSQLiteDriver().open(path, flags))
    if (readOnly) {
        session.execute("PRAGMA query_only = ON")
    }
    return session
}

private const val SQLITE_OPEN_READONLY = 0x00000001
private const val SQLITE_OPEN_READWRITE = 0x00000002
private const val SQLITE_OPEN_CREATE = 0x00000004

/** 按分号拆分脚本，忽略字符串与注释里的分号。 */
internal fun splitSqlStatements(sql: String): List<String> {
    val statements = mutableListOf<String>()
    val current = StringBuilder()
    var inSingle = false
    var inDouble = false
    var lineComment = false
    var blockComment = false
    var i = 0
    while (i < sql.length) {
        val c = sql[i]
        val next = sql.getOrNull(i + 1)
        when {
            lineComment -> {
                current.append(c)
                if (c == '\n') lineComment = false
            }
            blockComment -> {
                current.append(c)
                if (c == '*' && next == '/') {
                    current.append(next)
                    i++
                    blockComment = false
                }
            }
            inSingle -> {
                current.append(c)
                if (c == '\'') {
                    if (next == '\'') {
                        current.append(next)
                        i++
                    } else {
                        inSingle = false
                    }
                }
            }
            inDouble -> {
                current.append(c)
                if (c == '"') {
                    if (next == '"') {
                        current.append(next)
                        i++
                    } else {
                        inDouble = false
                    }
                }
            }
            c == '-' && next == '-' -> {
                current.append(c).append(next)
                i++
                lineComment = true
            }
            c == '/' && next == '*' -> {
                current.append(c).append(next)
                i++
                blockComment = true
            }
            c == '\'' -> {
                current.append(c)
                inSingle = true
            }
            c == '"' -> {
                current.append(c)
                inDouble = true
            }
            c == ';' -> {
                val statement = current.toString().trim()
                if (statement.isNotEmpty()) statements += statement
                current.setLength(0)
            }
            else -> current.append(c)
        }
        i++
    }
    val tail = current.toString().trim()
    if (tail.isNotEmpty()) statements += tail
    return statements
}

private fun quote(name: String): String = "\"${name.replace("\"", "\"\"")}\""
