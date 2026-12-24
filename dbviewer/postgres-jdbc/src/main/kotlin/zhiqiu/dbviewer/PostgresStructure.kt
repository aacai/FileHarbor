package zhiqiu.dbviewer

private fun invalid(message: String): Nothing = throw DatabaseError(message)

private fun identifier(name: String): String {
    if (name.isBlank() || name.any { it.isISOControl() } || name.encodeToByteArray().size > 63)
        invalid("名称不能为空、含控制字符或超过 63 个 UTF-8 字节。")
    return quote(name)
}

private val simpleTypes = setOf(
    "smallint", "integer", "int", "bigint", "real", "double precision", "numeric", "decimal",
    "boolean", "text", "varchar", "character varying", "date", "time", "timestamp", "timestamptz",
    "timestamp with time zone", "timestamp without time zone", "uuid", "json", "jsonb", "bytea", "interval"
)
private val sizedType = Regex("""(varchar|character varying|char|character)\([1-9]\d{0,7}\)|(numeric|decimal)\([1-9]\d{0,3}(,\s?\d{1,4})?\)""")

private fun typeName(raw: String): String {
    val type = raw.trim().lowercase()
    if (type !in simpleTypes && !sizedType.matches(type))
        invalid("暂不支持此类型。可使用 integer、bigint、text、varchar(长度)、numeric(精度,小数位)、boolean、date、timestamp、uuid 或 jsonb 等。")
    return type
}

private fun literal(text: String): String {
    if ('\u0000' in text) invalid("文本不能含 NUL 字符。")
    return "E'" + text.replace("\\", "\\\\").replace("'", "''") + "'"
}

private fun ColumnDefinition.definition(): String {
    val type = typeName(type)
    if (identity && (defaultValue != null || type !in setOf("smallint", "integer", "int", "bigint")))
        invalid("自增列需要整数类型，不能另设默认值。")
    return buildString {
        append(identifier(name)).append(' ').append(type)
        if (identity) append(" GENERATED ALWAYS AS IDENTITY")
        if (!nullable || key || identity) append(" NOT NULL")
        if (defaultValue != null) append(" DEFAULT ").append(literal(requireNotNull(defaultValue)))
    }
}

internal fun postgresPlan(edit: StructureEdit): List<String> {
    val table = edit.table
    val namespace = table.namespace ?: invalid("请指定 schema。")
    if (namespace.startsWith("pg_") || namespace == "information_schema") invalid("禁止修改系统 schema。")
    val target = identifier(namespace) + "." + identifier(table.name)
    val before = edit.original
    if (before != null && (before.engine != "PostgreSQL" || before.objectId == null))
        invalid("仅可修改 PostgreSQL 普通表。")
    val alter = "ALTER TABLE $target"
    return when (edit) {
        is StructureEdit.Create -> {
            val columns = edit.columns
            if (columns.isEmpty()) invalid("至少需要一列。")
            if (columns.distinctBy { it.name }.size != columns.size) invalid("列名不能重复。")
            val definitions = columns.map { it.definition() }.toMutableList()
            val keys = columns.filter { it.key }
            if (keys.isNotEmpty()) definitions.add(keys.joinToString(prefix = "PRIMARY KEY (", postfix = ")") { identifier(it.name) })
            listOf("CREATE TABLE $target (\n  ${definitions.joinToString(",\n  ")}\n)")
        }
        is StructureEdit.Rename -> {
            if (edit.name == table.name) invalid("请输入新的表名。")
            listOf("$alter RENAME TO ${identifier(edit.name)}")
        }
        is StructureEdit.Drop -> listOf("DROP TABLE $target RESTRICT")
        is StructureEdit.Add -> {
            if (edit.column.key) invalid("已有表不支持在此处追加主键。")
            if (before!!.fields.any { it.name == edit.column.name }) invalid("列名已存在。")
            listOf("$alter ADD COLUMN ${edit.column.definition()}")
        }
        is StructureEdit.Comment -> {
            val field = edit.field
            if (field != null && field !in before!!.fields) invalid("请重新选择列。")
            val subject = if (field == null) "TABLE $target" else "COLUMN $target.${identifier(field.name)}"
            val value = if (edit.text.isEmpty()) "NULL" else literal(edit.text)
            listOf("COMMENT ON $subject IS $value")
        }
        is StructureEdit.Remove -> {
            if (edit.field !in before!!.fields) invalid("请重新选择列。")
            if (before.fields.size <= 1) invalid("请至少保留一列。")
            listOf("$alter DROP COLUMN ${identifier(edit.field.name)} RESTRICT")
        }
        is StructureEdit.Alter -> buildList {
            val field = edit.field
            if (field !in before!!.fields) invalid("请重新选择列。")
            val col = identifier(field.name)
            val prefix = "$alter ALTER COLUMN $col"
            if ((field.generated || field.auto || field.key) &&
                (edit.type != field.type || edit.nullable != field.nullable || edit.changeDefault))
                invalid("主键、自增和生成列仅支持在此重命名。")
            if (edit.changeDefault && field.default != null) add("$prefix DROP DEFAULT")
            if (edit.type != field.type) add("$prefix TYPE ${typeName(edit.type)}")
            if (edit.changeDefault) edit.defaultValue?.let { add("$prefix SET DEFAULT ${literal(it)}") }
            if (edit.nullable != field.nullable) add("$prefix " + if (edit.nullable) "DROP NOT NULL" else "SET NOT NULL")
            if (edit.name != field.name) {
                if (before.fields.any { it.name == edit.name }) invalid("列名已存在。")
                add("$alter RENAME COLUMN $col TO ${identifier(edit.name)}")
            }
            if (isEmpty()) invalid("尚未修改列。")
        }
    }
}
