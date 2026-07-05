package zhiqiu.app.fileobservers.core.util

/**
 * 在 JADX 反编译的 Java 代码中，为整数资源 ID 添加行内注释。
 * 例如：getString(2131165184) → getString(2131165184 /* @string/ok = "确定" */)
 */
object JavaResourceAnnotator {

    private val NUMBER_LITERAL = Regex("""(?<![\w.])(0x[0-9a-fA-F]+|\d{5,10})(?![\w.]|L\b)""")
    private val ANNOTATION_MARKER = Regex("""/\* @\w+/""")

    fun countAnnotations(javaCode: String): Int = ANNOTATION_MARKER.findAll(javaCode).count()

    fun annotate(javaCode: String, resourceMap: Map<Int, ResourceInfo>): String {
        if (resourceMap.isEmpty()) return javaCode
        return javaCode.lines().joinToString("\n") { annotateLine(it, resourceMap) }
    }

    private fun annotateLine(line: String, resourceMap: Map<Int, ResourceInfo>): String {
        if (line.trimStart().startsWith("//")) return line

        val matches = NUMBER_LITERAL.findAll(line).toList()
        if (matches.isEmpty()) return line

        var result = line
        for (match in matches.reversed()) {
            val literal = match.groupValues[1]
            val id = parseJavaIntLiteral(literal) ?: continue
            val info = resourceMap[id] ?: continue

            val end = match.range.last + 1
            if (end < result.length) {
                val after = result.substring(end).trimStart()
                if (after.startsWith("/*") || after.startsWith("//")) continue
            }

            val comment = " /* ${formatComment(info)} */"
            result = result.substring(0, end) + comment + result.substring(end)
        }
        return result
    }

    private fun formatComment(info: ResourceInfo): String {
        val name = "@${info.typeName}/${info.entryName}"
        return when (info.typeName) {
            "string", "plurals" -> {
                if (info.value.isNotBlank()) "$name = \"${escapeComment(info.value)}\""
                else name
            }
            "dimen", "integer", "bool", "color" -> {
                if (info.value.isNotBlank()) "$name = ${info.value}"
                else name
            }
            else -> name
        }
    }

    private fun escapeComment(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")

    private fun parseJavaIntLiteral(literal: String): Int? = runCatching {
        when {
            literal.startsWith("0x", ignoreCase = true) -> java.lang.Long.decode(literal).toInt()
            else -> literal.toLong().toInt()
        }
    }.getOrNull()
}
