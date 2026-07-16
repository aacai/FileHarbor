package zhiqiu.app.fileobservers.core.util

/**
 * 在解码后的 Android XML（AndroidManifest.xml / res/**/*.xml）中，
 * 为资源引用属性追加「值内联标注」的 XML 注释，例如：
 *   android:text="@string/ok"  →  android:text="@string/ok"<!-- @string/ok = "确定" -->
 *
 * 复用 [ResourceIdResolver] 解析出的资源映射（同 Java 反编译页的标注逻辑保持一致）。
 */
object XmlResourceAnnotator {

    // 匹配一个属性值（被引号包裹）且值形如资源引用 @type/name、@0x7f..、?attr/name 等
    private val ATTR_REF =
        Regex("""(=["'])([@?](?:[a-zA-Z_][\w.]*:)?(?:0x[0-9a-fA-F]+|[\w.]+/[\w.]+|[\w.]+))(["'])""")

    private val ANNOTATION_MARKER = Regex("""<!--\s*@\w+/""")

    fun countAnnotations(xml: String): Int = ANNOTATION_MARKER.findAll(xml).count()

    fun annotate(xml: String, resourceMap: Map<Int, ResourceInfo>): String {
        if (resourceMap.isEmpty()) return xml
        val nameIndex = resourceMap.values
            .associateBy { it.typeName to it.entryName }
        return xml.lines().joinToString("\n") { annotateLine(it, resourceMap, nameIndex) }
    }

    private fun annotateLine(
        line: String,
        resourceMap: Map<Int, ResourceInfo>,
        nameIndex: Map<Pair<String, String>, ResourceInfo>
    ): String {
        if (line.trimStart().startsWith("<!--")) return line
        val matches = ATTR_REF.findAll(line).toList()
        if (matches.isEmpty()) return line

        var result = line
        for (match in matches.reversed()) {
            val ref = match.groupValues[2]
            val info = resolveRef(ref, resourceMap, nameIndex) ?: continue
            val comment = buildComment(info) ?: continue

            val closeQuoteIndex = match.range.last // 结束引号位置
            val after = result.substring(closeQuoteIndex + 1)
            if (after.startsWith("<!--")) continue // 已标注，避免重复

            result = result.substring(0, closeQuoteIndex) +
                "<!-- $comment -->" +
                result.substring(closeQuoteIndex)
        }
        return result
    }

    private fun resolveRef(
        ref: String,
        resourceMap: Map<Int, ResourceInfo>,
        nameIndex: Map<Pair<String, String>, ResourceInfo>
    ): ResourceInfo? {
        if (ref.startsWith("?")) {
            val body = ref.substring(1)
            val name = body.substringAfterLast('/')
            val type = if (body.contains('/')) {
                body.substringBeforeLast('/').substringAfterLast(':')
            } else "attr"
            return nameIndex[Pair(type, name)]
        }
        if (ref.startsWith("@")) {
            val body = ref.substring(1)
            if (body.startsWith("0x", ignoreCase = true)) {
                val id = runCatching { java.lang.Long.decode(body).toInt() }.getOrNull() ?: return null
                return resourceMap[id]
            }
            val name = body.substringAfterLast('/')
            val type = if (body.contains('/')) {
                body.substringBeforeLast('/').substringAfterLast(':')
            } else return null
            return nameIndex[Pair(type, name)]
        }
        return null
    }

    private fun buildComment(info: ResourceInfo): String? {
        val name = "@${info.typeName}/${info.entryName}"
        return when (info.typeName) {
            "string", "plurals" -> if (info.value.isNotBlank()) "$name = \"${escapeXml(info.value)}\"" else null
            "dimen", "integer", "bool", "color" -> if (info.value.isNotBlank()) "$name = ${info.value}" else null
            else -> null
        }
    }

    private fun escapeXml(value: String): String =
        value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
