package zhiqiu.dbviewer

/** A single execution. stop() requests cancellation, only execute() reports the outcome. */
interface QueryTask {
    suspend fun execute(): Page
    suspend fun stop()
}

data class SqlRange(val start: Int, val end: Int) {
    fun text(script: String) = script.substring(start, end)
}

private data class Statement(val range: SqlRange, val delimiter: Int, val select: Boolean)

/** Offsets are UTF-16, like the editor. Ignore comments and quoted tokens when classifying keywords. */
private fun scan(sql: String, dialect: SqlDialect): List<Statement> = buildList {
    val postgres = dialect == SqlDialect.POSTGRESQL
    var i = 0
    var start = -1
    var select = false
    fun finish() {
        if (start >= 0) {
            var end = i
            while (end > start && sql[end - 1].isWhitespace()) end--
            add(Statement(SqlRange(start, end), i, select))
            start = -1
        }
    }
    fun unclear(): Nothing = throw DatabaseError("无法确定语句边界，请检查引号、注释或手动选择单条 SELECT。")
    while (i < sql.length) {
        val ch = sql[i]
        when {
            ch.isWhitespace() -> i++
            ch == ';' -> { finish(); i++ }
            !postgres && ch == '#' || sql.startsWith("--", i) && (postgres || (sql.getOrNull(i + 2)?.code ?: 0) <= 32) ->
                while (i < sql.length && sql[i] != '\n' && sql[i] != '\r') i++
            sql.startsWith("/*", i) -> {
                if (!postgres && (sql.startsWith("/*!", i) || sql.startsWith("/*M!", i, true))) unclear()
                i += 2
                var depth = 1
                while (depth > 0) {
                    when {
                        i >= sql.length -> unclear()
                        postgres && sql.startsWith("/*", i) -> { depth++; i += 2 }
                        sql.startsWith("*/", i) -> { depth--; i += 2 }
                        else -> i++
                    }
                }
            }
            else -> {
                val first = start < 0
                if (first) { start = i; select = false }
                when {
                    postgres && ch == '$' -> {
                        var end = i + 1
                        while (end < sql.length && (sql[end].isLetterOrDigit() || sql[end] == '_')) end++
                        if (sql.getOrNull(end) != '$') { i++; continue }
                        val tag = sql.substring(i, end + 1)
                        val close = sql.indexOf(tag, end + 1)
                        if (close < 0) unclear()
                        i = close + tag.length
                    }
                    ch == '\'' || ch == '"' || !postgres && ch == '`' -> {
                        val escapes = if (postgres) ch == '\'' && sql.getOrNull(i - 1)?.uppercaseChar() == 'E'
                            else ch != '`'
                        i++
                        while (true) {
                            if (i >= sql.length) unclear()
                            val c = sql[i++]
                            if (c == '\\' && escapes) i++
                            else if (c == ch) {
                                if (sql.getOrNull(i) != ch) break
                                i++
                            }
                        }
                    }
                    ch.isLetterOrDigit() || ch == '_' || ch == '$' -> {
                        val from = i++
                        while (i < sql.length && (sql[i].isLetterOrDigit() || sql[i] in "_$")) i++
                        val word = sql.substring(from, i).uppercase()
                        if (first && word == "DELIMITER") unclear()
                        if (first) select = word == "SELECT"
                        if (word == "INTO" || !postgres && (word == "OUTFILE" || word == "DUMPFILE")) select = false
                    }
                    else -> i++
                }
            }
        }
    }
    finish()
}

fun selectRange(script: String, anchor: Int, caret: Int, whole: Boolean = false,
                dialect: SqlDialect = SqlDialect.MYSQL): SqlRange {
    val explicit = whole || anchor != caret
    val offset = if (explicit && !whole) minOf(anchor, caret) else 0
    val end = if (explicit && !whole) maxOf(anchor, caret) else script.length
    val statements = scan(script.substring(offset, end), dialect)
    val current = if (explicit) statements.singleOrNull() else
        statements.firstOrNull { caret <= it.delimiter } ?: statements.lastOrNull()
    if (current == null || !current.select)
        throw DatabaseError("仅支持单条只读 SELECT，请检查光标或选区。")
    return SqlRange(offset + current.range.start, offset + current.range.end)
}
