package zhiqiu.app.fileobservers.core.util

import java.io.File
import java.util.zip.ZipFile
import net.dongliu.apk.parser.struct.resource.ResourceTable

/**
 * 在解码后的 Android XML 中，为资源引用追加符合 XML 规范的注释。
 *
 * 注释必须在标签外（`>` / `/>` 之后），例如：
 *   `<TextView android:text="@string/ok" /> <!-- @string/ok = "确定" -->`
 *
 * layout 默认跳过；drawable/shape 等可展开文件内容；超长按 [Options.maxValueLines] 省略中间。
 */
object XmlResourceAnnotator {

    data class Options(
        /** 是否启用标注 */
        val enabled: Boolean = true,
        /** 注释内容超过该行数时省略中间，默认 50 */
        val maxValueLines: Int = 50,
        /** 是否展开 drawable/anim 等指向的 XML 文件内容（shape 等） */
        val expandXmlFiles: Boolean = true,
        /** 跳过的资源类型（默认 layout / id） */
        val skipTypes: Set<String> = DEFAULT_SKIP_TYPES,
    ) {
        companion object {
            val DEFAULT_SKIP_TYPES = setOf("layout", "id")
            val DEFAULT = Options()
        }
    }

    // 匹配属性值中的资源引用
    private val ATTR_REF =
        Regex("""(=["'])([@?](?:[a-zA-Z_][\w.]*:)?(?:0x[0-9a-fA-F]+|[\w.]+/[\w.]+|[\w.]+))(["'])""")

    private val ANNOTATION_MARKER = Regex("""<!--\s*@[\w.]+/""")

    /** 可作为文件展开的资源类型 */
    private val FILE_EXPAND_TYPES = setOf(
        "drawable", "mipmap", "anim", "animator", "interpolator",
        "menu", "xml", "transition", "color", "raw"
    )

    fun countAnnotations(xml: String): Int = ANNOTATION_MARKER.findAll(xml).count()

    fun annotate(
        xml: String,
        resourceMap: Map<Int, ResourceInfo>,
        apkPath: String? = null,
        options: Options = Options.DEFAULT,
        resourceTable: ResourceTable? = null,
    ): String {
        if (!options.enabled || resourceMap.isEmpty()) return xml
        val nameIndex = resourceMap.values.associateBy { it.typeName to it.entryName }
        val table = resourceTable ?: apkPath?.let { ResourceIdResolver.getResourceTable(it) }

        val sb = StringBuilder(xml.length + xml.length / 8)
        var i = 0
        val n = xml.length
        while (i < n) {
            if (xml[i] != '<') {
                sb.append(xml[i])
                i++
                continue
            }
            // 注释 / PI / CDATA / DOCTYPE：原样拷贝
            when {
                xml.startsWith("<!--", i) -> {
                    val end = xml.indexOf("-->", i + 4).let { if (it < 0) n else it + 3 }
                    sb.append(xml, i, end)
                    i = end
                }
                xml.startsWith("<?", i) -> {
                    val end = xml.indexOf("?>", i + 2).let { if (it < 0) n else it + 2 }
                    sb.append(xml, i, end)
                    i = end
                }
                xml.startsWith("<![CDATA[", i) -> {
                    val end = xml.indexOf("]]>", i + 9).let { if (it < 0) n else it + 3 }
                    sb.append(xml, i, end)
                    i = end
                }
                xml.startsWith("<!", i) -> {
                    val end = findTagEnd(xml, i)
                    sb.append(xml, i, end)
                    i = end
                }
                xml.startsWith("</", i) -> {
                    val end = findTagEnd(xml, i)
                    sb.append(xml, i, end)
                    i = end
                }
                else -> {
                    val end = findTagEnd(xml, i)
                    val tag = xml.substring(i, end)
                    sb.append(tag)
                    i = end

                    // 已标注过则跳过，避免重复
                    if (hasOurAnnotationAhead(xml, end)) continue

                    val comments = collectCommentsForTag(tag, resourceMap, nameIndex, apkPath, table, options)
                    if (comments.isEmpty()) continue
                    for (comment in comments) {
                        val safe = sanitizeXmlComment(comment)
                        if (safe.contains('\n')) {
                            sb.append("\n<!-- ").append(safe).append(" -->")
                        } else {
                            sb.append(" <!-- ").append(safe).append(" -->")
                        }
                    }
                }
            }
        }
        return sb.toString()
    }

    /** 移除本注释器追加的 ` <!-- @type/name ... -->`，回编译前调用。 */
    fun stripAnnotations(xml: String): String {
        if (!xml.contains("<!--")) return xml
        val sb = StringBuilder(xml.length)
        var i = 0
        while (i < xml.length) {
            val start = xml.indexOf("<!--", i)
            if (start < 0) {
                sb.append(xml, i, xml.length)
                break
            }
            sb.append(xml, i, start)
            val end = xml.indexOf("-->", start + 4)
            if (end < 0) {
                sb.append(xml, start, xml.length)
                break
            }
            val body = xml.substring(start + 4, end).trimStart()
            val isOurs = body.startsWith("@") && body.contains('/')
            if (!isOurs) {
                sb.append(xml, start, end + 3)
            } else {
                // 去掉紧挨注释前的空白（含换行），避免留下空行
                while (sb.isNotEmpty() && (sb.last() == ' ' || sb.last() == '\t')) {
                    sb.deleteCharAt(sb.length - 1)
                }
                if (sb.isNotEmpty() && sb.last() == '\n') {
                    // 多行注释前常有换行；若再前一行也空则多删一层
                    sb.deleteCharAt(sb.length - 1)
                    if (sb.isNotEmpty() && sb.last() == '\r') sb.deleteCharAt(sb.length - 1)
                }
            }
            i = end + 3
        }
        return sb.toString()
    }

    private fun collectCommentsForTag(
        tag: String,
        resourceMap: Map<Int, ResourceInfo>,
        nameIndex: Map<Pair<String, String>, ResourceInfo>,
        apkPath: String?,
        resourceTable: ResourceTable?,
        options: Options,
    ): List<String> {
        val out = mutableListOf<String>()
        for (match in ATTR_REF.findAll(tag)) {
            val ref = match.groupValues[2]
            val info = resolveRef(ref, resourceMap, nameIndex) ?: continue
            if (info.typeName in options.skipTypes) continue
            val comment = buildComment(info, apkPath, resourceTable, options) ?: continue
            out += comment
        }
        return out
    }

    /** 标签结束后若已有本工具的注释，视为已标注。 */
    private fun hasOurAnnotationAhead(xml: String, from: Int): Boolean {
        var j = from
        while (j < xml.length && (xml[j] == ' ' || xml[j] == '\t')) j++
        if (j < xml.length && (xml[j] == '\n' || xml[j] == '\r')) {
            if (xml[j] == '\r' && j + 1 < xml.length && xml[j + 1] == '\n') j += 2 else j++
            while (j < xml.length && (xml[j] == ' ' || xml[j] == '\t')) j++
        }
        if (!xml.startsWith("<!--", j)) return false
        val bodyStart = j + 4
        val bodyEnd = xml.indexOf("-->", bodyStart).let { if (it < 0) xml.length else it }
        val body = xml.substring(bodyStart, bodyEnd).trimStart()
        return body.startsWith("@") && body.contains('/')
    }

    /** 找到标签结束的 `>`，忽略引号内的 `>` */
    private fun findTagEnd(xml: String, start: Int): Int {
        var i = start + 1
        var quote: Char? = null
        while (i < xml.length) {
            val c = xml[i]
            when {
                quote != null -> if (c == quote) quote = null
                c == '"' || c == '\'' -> quote = c
                c == '>' -> return i + 1
            }
            i++
        }
        return xml.length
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

    private fun buildComment(
        info: ResourceInfo,
        apkPath: String?,
        resourceTable: ResourceTable?,
        options: Options,
    ): String? {
        val name = "@${info.typeName}/${info.entryName}"
        val raw = info.value.trim()
        if (raw.isBlank()) return null

        // 指向 XML 文件时展开内容（shape / selector 等）
        if (options.expandXmlFiles &&
            info.typeName in FILE_EXPAND_TYPES &&
            looksLikeXmlPath(raw) &&
            !apkPath.isNullOrBlank()
        ) {
            val content = loadXmlEntryContent(apkPath, raw, resourceTable)
            if (!content.isNullOrBlank()) {
                val truncated = truncateLines(content.trim(), options.maxValueLines)
                return "$name =\n$truncated"
            }
        }

        return when (info.typeName) {
            "string", "plurals" -> "$name = \"${escapeForComment(raw)}\""
            "dimen", "integer", "bool", "color", "fraction", "style", "attr" ->
                "$name = ${truncateLines(escapeForComment(raw), options.maxValueLines)}"
            else -> {
                val body = truncateLines(escapeForComment(raw), options.maxValueLines)
                "$name = $body"
            }
        }
    }

    private fun looksLikeXmlPath(value: String): Boolean {
        val v = value.trim().trim('"')
        return v.endsWith(".xml", ignoreCase = true) &&
            (v.contains('/') || v.startsWith("res", ignoreCase = true))
    }

    private fun loadXmlEntryContent(
        apkPath: String,
        entryPath: String,
        resourceTable: ResourceTable?,
    ): String? {
        val normalized = entryPath.trim().trim('"').trimStart('/')
        return runCatching {
            ZipFile(File(apkPath)).use { zip ->
                val entry = zip.getEntry(normalized)
                    ?: zip.entries().asSequence().firstOrNull {
                        !it.isDirectory && (
                            it.name.equals(normalized, ignoreCase = true) ||
                                it.name.endsWith("/${normalized.substringAfterLast('/')}")
                            )
                    }
                    ?: return@use null
                val bytes = zip.getInputStream(entry).use { it.readBytes() }
                val tmp = File.createTempFile("fo_xml_ann_", ".xml")
                try {
                    tmp.writeBytes(bytes)
                    if (AndroidResourceDecoder.isBinaryXml(tmp)) {
                        AndroidResourceDecoder.decodeBinaryXml(tmp, resourceTable)
                    } else {
                        bytes.toString(Charsets.UTF_8)
                    }
                } finally {
                    tmp.delete()
                }
            }
        }.getOrNull()
    }

    /** 超过 maxLines 时保留头尾，省略中间 */
    fun truncateLines(text: String, maxLines: Int): String {
        if (maxLines <= 0) return text
        val lines = text.lines()
        if (lines.size <= maxLines) return text
        val headCount = (maxLines / 2).coerceAtLeast(1)
        val tailCount = (maxLines - headCount).coerceAtLeast(1)
        val omitted = lines.size - headCount - tailCount
        return buildString {
            lines.take(headCount).forEach { appendLine(it) }
            appendLine("... ($omitted lines omitted) ...")
            lines.takeLast(tailCount).forEachIndexed { i, line ->
                if (i < tailCount - 1) appendLine(line) else append(line)
            }
        }
    }

    /** XML 注释体不能含 `--` */
    private fun sanitizeXmlComment(comment: String): String =
        comment.replace("--", "- -")

    private fun escapeForComment(value: String): String =
        value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
}
