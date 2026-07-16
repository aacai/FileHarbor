package zhiqiu.app.fileobservers.core.util

/**
 * 在 smali 代码中为整数资源 ID 添加行内注释。
 * 例如：const v0, 0x7f010000 → const v0, 0x7f010000 # @string/ok = "确定"
 *
 * 与 [JavaResourceAnnotator] 语义一致，仅注释形式改为 smali 行尾 `#` 注释。
 */
object SmaliResourceAnnotator {

    // 仅匹配 smali const 指令行的立即数：const vN, <literal>
    private val CONST_LITERAL = Regex("""(const(?:/\d+)?\s+[vp]\d+,\s+)(0x[0-9a-fA-F]+|\d{5,10})""")
    private val ANNOTATION_MARKER = Regex("""#\s@\w+/""")
    // 用于保存时剥离资源注释：匹配行尾追加的 " # @type/name..." 部分
    private val STRIP_MARKER = Regex("""\s+#\s@\w+/.*$""")

    fun countAnnotations(smali: String): Int = ANNOTATION_MARKER.findAll(smali).count()

    fun annotate(smali: String, resourceMap: Map<Int, ResourceInfo>): String {
        if (resourceMap.isEmpty()) return smali
        return smali.lines().joinToString("\n") { annotateLine(it, resourceMap) }
    }

    /** 移除由本注释器追加的行尾资源注释，用于保存回 dex 前剥离。 */
    fun stripAnnotations(smali: String): String {
        if (!smali.contains("# @")) return smali
        return smali.lines().joinToString("\n") { line ->
            STRIP_MARKER.replace(line) { "" }
        }
    }

    private fun annotateLine(line: String, resourceMap: Map<Int, ResourceInfo>): String {
        val trimmed = line.trimStart()
        if (trimmed.startsWith("#")) return line
        // 已存在行尾注释则不重复追加
        if (line.contains("#")) return line

        val match = CONST_LITERAL.find(line) ?: return line
        val literal = match.groupValues[2]
        val id = ResourceIdResolver.parseResourceIdLiteral(literal) ?: return line
        val info = resourceMap[id] ?: return line

        return "$line # ${formatComment(info)}"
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
}
