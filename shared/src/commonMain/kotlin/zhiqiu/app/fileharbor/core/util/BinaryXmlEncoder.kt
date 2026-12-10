package zhiqiu.app.fileharbor.core.util

import org.w3c.dom.Attr
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayOutputStream
import java.io.StringReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.xml.parsers.DocumentBuilderFactory
import org.xml.sax.InputSource

/**
 * 纯 Kotlin 实现的 Android 二进制 XML 编码器。
 *
 * 将带 `@type/name` 符号引用的文本 XML 重新编码为 Android 二进制 XML（AXML）字节流，
 * 写回 APK 时使用原始二进制 XML 的属性类型及资源 ID 校验编辑值。
 */
object BinaryXmlEncoder {

    private const val CHUNK_XML = 0x0003
    private const val CHUNK_STRING_POOL = 0x0001
    private const val CHUNK_RESOURCE_MAP = 0x0180
    private const val CHUNK_NS_START = 0x0100
    private const val CHUNK_NS_END = 0x0101
    private const val CHUNK_ELEMENT_START = 0x0102
    private const val CHUNK_ELEMENT_END = 0x0103
    private const val CHUNK_CDATA = 0x0104
    private const val FLAG_UTF8 = 0x00000100

    private const val TYPE_REFERENCE = 0x01
    private const val TYPE_ATTRIBUTE = 0x02
    private const val TYPE_STRING = 0x03

    private const val NO_ENTRY = -1 // 以 u32 写出即为 0xFFFFFFFF

    private fun parseXml(text: String): Element {
        check(!text.contains("<!DOCTYPE", ignoreCase = true)) { "Android XML 不支持 DOCTYPE" }
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            isIgnoringComments = true
            isCoalescing = true
        }
        return factory.newDocumentBuilder().parse(InputSource(StringReader(text))).documentElement
            ?: error("XML 没有根元素")
    }

    fun encodeXml(textXml: String, apkPath: String? = null, originalBytes: ByteArray? = null): ByteArray {
        val root = parseXml(textXml)
        val schema = originalBytes?.let { bytes ->
            val table = apkPath?.let { ResourceIdResolver.getResourceTable(it) }
            val rendered = AndroidResourceDecoder.decodeBinaryXml(bytes, table)
            val renderedRoot = runCatching {
                parseXml(rendered.replace("xmlns:null=", "xmlns="))
            }.getOrNull()
            BinaryXmlSchema(bytes, renderedRoot)
        }

        val pool = StringPool()
        val resourceIds = mutableMapOf<Int, Int>()

        val tree = buildElement(root, pool, resourceIds, apkPath, schema)

        val body = ByteArrayOutputStream()
        body.write(encodeStringPool(pool.list))
        if (resourceIds.isNotEmpty()) body.write(makeResourceMap(List(resourceIds.keys.max() + 1) { resourceIds[it] ?: 0 }))
        tree.forEach { body.write(it) }

        val bodyBytes = body.toByteArray()
        val header = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(CHUNK_XML.toShort())
            putShort(8)
            putInt(8 + bodyBytes.size)
        }.array()
        return header + bodyBytes
    }

    private fun buildElement(
        el: Element,
        pool: StringPool,
        resourceIds: MutableMap<Int, Int>,
        apkPath: String?,
        schema: BinaryXmlSchema?,
    ): List<ByteArray> {
        val nameIdx = pool.add(el.localName ?: el.tagName)
        val namespaceIdx = el.namespaceURI?.let { pool.add(it) } ?: NO_ENTRY
        val attrs = mutableListOf<ByteArray>()
        val namespaces = mutableListOf<Pair<Int, Int>>()
        var idIndex = 0
        var classIndex = 0
        var styleIndex = 0
        for (i in 0 until el.attributes.length) {
            val attr = el.attributes.item(i) as Attr
            if (attr.namespaceURI == "http://www.w3.org/2000/xmlns/") {
                val prefix = if (attr.name == "xmlns") NO_ENTRY else pool.add(attr.localName)
                namespaces += prefix to pool.add(attr.value)
                continue
            }
            attrs += buildAttr(attr, pool, resourceIds, apkPath, schema)
            when {
                attr.namespaceURI == "http://schemas.android.com/apk/res/android" && attr.localName == "id" ->
                    idIndex = attrs.size
                attr.namespaceURI == null && attr.name == "class" -> classIndex = attrs.size
                attr.namespaceURI == null && attr.name == "style" -> styleIndex = attrs.size
            }
        }
        val result = mutableListOf<ByteArray>()
        namespaces.forEach { (prefix, uri) ->
            result += makeNamespaceChunk(CHUNK_NS_START, prefix, uri)
        }
        result += makeElementStart(namespaceIdx, nameIdx, attrs, idIndex, classIndex, styleIndex)
        val text = StringBuilder()
        var child = el.firstChild
        while (child != null) {
            when (child.nodeType) {
                Node.TEXT_NODE, Node.CDATA_SECTION_NODE -> text.append(child.nodeValue)
                Node.ELEMENT_NODE -> {
                    if (text.isNotBlank()) result += makeCdata(pool.add(text.toString()))
                    text.setLength(0)
                    result.addAll(buildElement(child as Element, pool, resourceIds, apkPath, schema))
                }
            }
            child = child.nextSibling
        }
        if (text.isNotBlank()) result += makeCdata(pool.add(text.toString()))
        result += makeElementEnd(namespaceIdx, nameIdx)
        namespaces.asReversed().forEach { (prefix, uri) ->
            result += makeNamespaceChunk(CHUNK_NS_END, prefix, uri)
        }
        return result
    }

    private fun buildAttr(
        a: Attr,
        pool: StringPool,
        resourceIds: MutableMap<Int, Int>,
        apkPath: String?,
        schema: BinaryXmlSchema?,
    ): ByteArray {
        val local = a.localName ?: a.name
        val nsIdx = a.namespaceURI?.let { pool.add(it) } ?: NO_ENTRY
        val original = schema?.find(a)
        val framework = AndroidFrameworkXmlSchema.attribute(a.namespaceURI, local)
        val resourceId = framework?.id ?: original?.id ?: if (a.namespaceURI?.startsWith("http://schemas.android.com/apk/res/") == true &&
            a.namespaceURI != "http://schemas.android.com/apk/res/android"
        ) resolveId(apkPath, "attr", local) ?: 0 else 0
        if (schema != null && original == null && framework == null && a.namespaceURI != null) {
            error("<${a.ownerElement.tagName}> ${a.name}: 无法确认新增属性的 Android 类型")
        }
        val nameIdx = pool.add(local, resourceId)
        if (resourceId != 0) resourceIds[nameIdx] = resourceId
        val (dataType, data, rawIdx) = encodeValue(a, pool, original, framework, apkPath, schema != null)
        return makeAttribute(nsIdx, nameIdx, rawIdx, dataType, data)
    }

    private fun encodeValue(
        attribute: Attr,
        pool: StringPool,
        original: BinaryXmlSchema.Value?,
        framework: AndroidFrameworkXmlSchema.Attribute?,
        apkPath: String?,
        strict: Boolean,
    ): Triple<Int, Int, Int> {
        val raw = attribute.value
        val text = raw.trim()
        val field = "<${attribute.ownerElement.tagName}> ${attribute.name}"
        val type = original?.type
        fun string(value: String): Triple<Int, Int, Int> = pool.add(value).let { Triple(TYPE_STRING, it, it) }

        val isReference = text.startsWith("@") || text.startsWith("?")
        if (framework != null && !isReference) {
            val unchangedPrimitive = original?.raw == raw && type != null && type != TYPE_STRING
            if (unchangedPrimitive && "enum" !in framework.formats && "flag" !in framework.formats) {
                return Triple(type, original.data, NO_ENTRY)
            }
            val literal = framework.literal(attribute.localName ?: attribute.name, raw, field)
            if (literal != null) return Triple(literal.first, literal.second, NO_ENTRY)
            if ("string" in framework.formats) return string(raw.removePrefix("\\@").let {
                if (it != raw) "@" + it else raw
            })
        }
        if (type == TYPE_STRING && framework == null) return string(raw)
        if (original?.raw == raw && type != null && type != TYPE_STRING) {
            return Triple(type, original.data, NO_ENTRY)
        }
        if (text == "@null" || text == "@empty") {
            return if (text == "@empty") Triple(0, 1, NO_ENTRY) else Triple(TYPE_REFERENCE, 0, NO_ENTRY)
        }
        if (text.startsWith("@") || text.startsWith("?")) {
            val marker = text.first()
            val reference = text.drop(1)
            val qualifier = reference.substringBefore('/', if (marker == '?') "attr" else "")
            val name = reference.substringAfter('/')
            val id = if (reference.startsWith("0x", ignoreCase = true)) {
                AndroidRecompileGuard.integer(reference)
            } else if (reference.matches(Regex("[0-9a-fA-F]{8}"))) {
                reference.toUIntOrNull(16)?.toInt()
            } else if (qualifier.startsWith("android:")) {
                AndroidFrameworkXmlSchema.resourceId(qualifier.substringAfter(':'), name)
            } else if (qualifier.isEmpty()) {
                null
            } else {
                resolveId(apkPath, qualifier.removePrefix("+"), name)
            }
            if (id != null && id ushr 16 != 0) {
                val packageId = id ushr 24
                val known = apkPath?.let { ResourceIdResolver.lookup(it, id) }
                if (strict && packageId != 1 && known == null) error("$field: 资源 ID $text 不在 APK 资源表中")
                if (marker == '?' && known != null && known.typeName != "attr") {
                    error("$field: 主题引用必须指向 attr 资源")
                }
                return Triple(if (marker == '?') TYPE_ATTRIBUTE else TYPE_REFERENCE, id, NO_ENTRY)
            }
            if (strict || apkPath != null) error("$field: 无法解析资源引用 $text")
            return string(raw)
        }
        if (type != null) {
            val value = AndroidRecompileGuard.primitive(type, text, field)
            return Triple(type, value, NO_ENTRY)
        }
        return string(raw)
    }

    private fun resolveId(apkPath: String?, type: String, name: String): Int? {
        if (apkPath.isNullOrBlank()) return null
        return runCatching {
            ResourceIdResolver.findResourceIdByName(apkPath, type, name)
        }.getOrNull()
    }

    // ---- 字符串池 ----

    private class StringPool {
        val list = mutableListOf<String>()
        private val index = mutableMapOf<Pair<String, Int>, Int>()

        fun add(s: String, resourceId: Int = 0): Int {
            val key = s to resourceId
            val existing = index[key]
            if (existing != null) return existing
            list.add(s)
            val idx = list.lastIndex
            index[key] = idx
            return idx
        }
    }

    internal fun encodeStringPool(strings: List<String>): ByteArray {
        val utf8 = strings.map { it.toByteArray(Charsets.UTF_8) }
        val useUtf8 = utf8.all { it.size <= 0x7fff }
        val encoded = strings.mapIndexed { index, string ->
            if (useUtf8) encodeString(string, utf8[index]) else encodeUtf16String(string)
        }
        val offsetArraySize = strings.size * 4
        val stringsStart = 28 + offsetArraySize
        val offsets = IntArray(strings.size)
        var dataPos = 0
        for (i in strings.indices) {
            offsets[i] = dataPos
            dataPos += encoded[i].size
        }
        val total = (28 + offsetArraySize + dataPos + 3) and -4

        val buf = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort(CHUNK_STRING_POOL.toShort())
        buf.putShort(28)
        buf.putInt(total)
        buf.putInt(strings.size)
        buf.putInt(0) // style count
        buf.putInt(if (useUtf8) FLAG_UTF8 else 0)
        buf.putInt(stringsStart)
        buf.putInt(0) // stylesStart
        offsets.forEach { buf.putInt(it) }
        encoded.forEach { buf.put(it) }
        return buf.array()
    }

    private fun encodeString(s: String, utf8: ByteArray): ByteArray {
        val utf16 = s.length
        val out = ByteArrayOutputStream()
        writeLength(out, utf16)
        writeLength(out, utf8.size)
        out.write(utf8)
        out.write(0) // null 结尾
        return out.toByteArray()
    }

    private fun encodeUtf16String(text: String): ByteArray {
        val utf16 = text.toByteArray(Charsets.UTF_16LE)
        val extended = text.length > 0x7fff
        return ByteBuffer.allocate(utf16.size + if (extended) 6 else 4).order(ByteOrder.LITTLE_ENDIAN).apply {
            if (extended) putShort(((text.length ushr 16) or 0x8000).toShort())
            putShort(text.length.toShort())
            put(utf16)
            putShort(0)
        }.array()
    }

    private fun writeLength(out: ByteArrayOutputStream, value: Int) {
        if (value < 0x80) {
            out.write(value)
        } else {
            out.write((value shr 8) or 0x80)
            out.write(value and 0xff)
        }
    }

    private fun makeResourceMap(ids: List<Int>): ByteArray {
        val total = 8 + ids.size * 4
        val buf = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort(CHUNK_RESOURCE_MAP.toShort())
        buf.putShort(8)
        buf.putInt(total)
        ids.forEach { buf.putInt(it) }
        return buf.array()
    }

    private fun makeNamespaceChunk(type: Int, prefixIdx: Int, uriIdx: Int): ByteArray {
        val buf = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort(type.toShort())
        buf.putShort(16)
        buf.putInt(24)
        buf.putInt(NO_ENTRY) // lineNumber
        buf.putInt(NO_ENTRY) // comment
        buf.putInt(prefixIdx)
        buf.putInt(uriIdx)
        return buf.array()
    }

    private fun makeElementStart(
        namespaceIdx: Int, nameIdx: Int, attrs: List<ByteArray>, idIndex: Int, classIndex: Int, styleIndex: Int,
    ): ByteArray {
        val attrBytes = attrs.sumOf { it.size }
        // 16(node header) + 20(attrExt 至 styleIndex) + attrs
        val total = 36 + attrBytes
        val buf = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort(CHUNK_ELEMENT_START.toShort())
        buf.putShort(16.toShort())
        buf.putInt(total)
        buf.putInt(NO_ENTRY) // lineNumber
        buf.putInt(NO_ENTRY) // comment
        buf.putInt(namespaceIdx) // ns
        buf.putInt(nameIdx) // name
        // attributeStart：相对 attrExt（ns 字段）起点，固定为 20
        buf.putShort(20.toShort()) // attributeStart
        buf.putShort(20.toShort()) // attributeSize（每条属性 20 字节，无独立 chunk 头）
        buf.putShort(attrs.size.toShort()) // attributeCount
        buf.putShort(idIndex.toShort()) // idIndex
        buf.putShort(classIndex.toShort()) // classIndex
        buf.putShort(styleIndex.toShort()) // styleIndex
        attrs.forEach { buf.put(it) }
        return buf.array()
    }

    private fun makeElementEnd(namespaceIdx: Int, nameIdx: Int): ByteArray {
        val buf = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort(CHUNK_ELEMENT_END.toShort())
        buf.putShort(16)
        buf.putInt(24)
        buf.putInt(NO_ENTRY)
        buf.putInt(NO_ENTRY)
        buf.putInt(namespaceIdx) // ns
        buf.putInt(nameIdx) // name
        return buf.array()
    }

    private fun makeCdata(stringIdx: Int): ByteArray {
        val buf = ByteBuffer.allocate(28).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort(CHUNK_CDATA.toShort())
        buf.putShort(16)
        buf.putInt(28)
        buf.putInt(NO_ENTRY)
        buf.putInt(NO_ENTRY)
        buf.putInt(stringIdx) // rawValue
        buf.putShort(8.toShort()) // Res_value.size
        buf.put(0.toByte()) // Res_value.res0
        buf.put(TYPE_STRING.toByte()) // Res_value.dataType
        buf.putInt(stringIdx) // Res_value.data
        return buf.array()
    }

    /** ResXMLTree_attribute：ns/name/raw + Res_value，共 20 字节（非独立 chunk）。 */
    private fun makeAttribute(
        nsIdx: Int,
        nameIdx: Int,
        rawIdx: Int,
        dataType: Int,
        data: Int,
    ): ByteArray {
        val buf = ByteBuffer.allocate(20).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(nsIdx)
        buf.putInt(nameIdx)
        buf.putInt(rawIdx)
        buf.putShort(8.toShort()) // Res_value.size
        buf.put(0.toByte()) // Res_value.res0
        buf.put(dataType.toByte()) // Res_value.dataType
        buf.putInt(data) // Res_value.data
        return buf.array()
    }
}
