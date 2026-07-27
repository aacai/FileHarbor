package zhiqiu.app.fileobservers.core.util

import org.w3c.dom.Attr
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayOutputStream
import java.io.StringReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.xml.parsers.DocumentBuilderFactory
import org.xml.sax.InputSource
import androidx.collection.MutableScatterMap

/**
 * 纯 Kotlin 实现的 Android 二进制 XML 编码器。
 *
 * 将带 `@type/name` 符号引用的文本 XML 重新编码为 Android 二进制 XML（AXML）字节流，
 * 供写回 APK 使用。编码策略：
 * - `@type/name` / `?attr/name` 类引用：通过 arsc 资源表解析为资源 ID，写入 REFERENCE / ATTRIBUTE 类型；
 * - 其余属性值（字符串、尺寸、颜色、布尔等）：以字符串类型存储（Android 在 aapt 编译时按属性格式重新解析，
 *   因此这种写法可被 apk-parser / aapt2 正确识别）。
 *
 * 生成的字节流遵循 AOSP ResourceTypes.h 的二进制布局，可被 Android 资源解析器正常读取。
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

    fun encodeXml(textXml: String, apkPath: String? = null): ByteArray {
        val dbFactory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            isIgnoringComments = true
            isCoalescing = false
        }
        val doc: Document = dbFactory.newDocumentBuilder()
            .parse(InputSource(StringReader(textXml)))
        val root = doc.documentElement ?: throw IllegalArgumentException("XML 没有根元素")

        val pool = StringPool()
        val resourceIds = LinkedHashSet<Int>()

        val namespaces = LinkedHashSet<Pair<String, String>>()
        val prefixToUri = MutableScatterMap<String, String>()
        collectNamespaces(root, namespaces, prefixToUri)

        val nsStartChunks = namespaces.map { (prefix, uri) ->
            makeNamespaceChunk(CHUNK_NS_START, pool.add(prefix), pool.add(uri))
        }
        val nsEndChunks = namespaces.map { (prefix, uri) ->
            makeNamespaceChunk(CHUNK_NS_END, pool.add(prefix), pool.add(uri))
        }

        val tree = buildElement(root, pool, resourceIds, prefixToUri, apkPath)

        val body = ByteArrayOutputStream()
        body.write(makeStringPool(pool))
        if (resourceIds.isNotEmpty()) body.write(makeResourceMap(resourceIds.toList()))
        nsStartChunks.forEach { body.write(it) }
        tree.forEach { body.write(it) }
        nsEndChunks.forEach { body.write(it) }

        val bodyBytes = body.toByteArray()
        val header = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(CHUNK_XML.toShort())
            putShort(8)
            putInt(8 + bodyBytes.size)
        }.array()
        return header + bodyBytes
    }

    private fun collectNamespaces(
        el: Element,
        out: LinkedHashSet<Pair<String, String>>,
        prefixToUri: MutableScatterMap<String, String>,
    ) {
        val attrs = el.attributes
        for (i in 0 until attrs.length) {
            val a = attrs.item(i)
            val q = a.nodeName
            val v = a.nodeValue
            if (q == "xmlns") {
                if (!prefixToUri.containsKey("")) {
                    prefixToUri[""] = v
                    out.add("" to v)
                }
            } else if (q.startsWith("xmlns:")) {
                val p = q.substringAfter("xmlns:")
                if (!prefixToUri.containsKey(p)) {
                    prefixToUri[p] = v
                    out.add(p to v)
                }
            }
        }
        val children = el.childNodes
        for (i in 0 until children.length) {
            val n = children.item(i)
            if (n.nodeType == Node.ELEMENT_NODE) {
                collectNamespaces(n as Element, out, prefixToUri)
            }
        }
    }

    private fun buildElement(
        el: Element,
        pool: StringPool,
        resourceIds: LinkedHashSet<Int>,
        prefixToUri: MutableScatterMap<String, String>,
        apkPath: String?,
    ): List<ByteArray> {
        val nameIdx = pool.add(el.tagName)
        val attrs = mutableListOf<ByteArray>()
        val attrNodes = el.attributes
        for (i in 0 until attrNodes.length) {
            val a = attrNodes.item(i) as Attr
            val q = a.name
            if (q == "xmlns" || q.startsWith("xmlns:")) continue
            attrs.add(buildAttr(a, pool, resourceIds, prefixToUri, apkPath))
        }

        val start = makeElementStart(nameIdx, attrs)
        val result = mutableListOf(start)

        val children = el.childNodes
        var hasElementChild = false
        for (i in 0 until children.length) {
            if (children.item(i).nodeType == Node.ELEMENT_NODE) {
                hasElementChild = true
                break
            }
        }

        if (!hasElementChild) {
            val sb = StringBuilder()
            for (i in 0 until children.length) {
                val n = children.item(i)
                if (n.nodeType == Node.TEXT_NODE) sb.append(n.nodeValue)
            }
            val text = sb.toString().trim()
            if (text.isNotEmpty()) result.add(makeCdata(pool.add(text)))
        } else {
            for (i in 0 until children.length) {
                val n = children.item(i)
                if (n.nodeType == Node.ELEMENT_NODE) {
                    result.addAll(
                        buildElement(
                            n as Element,
                            pool,
                            resourceIds,
                            prefixToUri,
                            apkPath,
                        ),
                    )
                }
            }
        }

        result.add(makeElementEnd(nameIdx))
        return result
    }

    private fun buildAttr(
        a: Attr,
        pool: StringPool,
        resourceIds: LinkedHashSet<Int>,
        prefixToUri: MutableScatterMap<String, String>,
        apkPath: String?,
    ): ByteArray {
        val q = a.name
        val (prefix, local) = if (q.contains(":")) {
            q.substringBefore(":") to q.substringAfter(":")
        } else {
            "" to q
        }
        val nsIdx = if (prefix.isNotEmpty()) {
            prefixToUri[prefix]?.let { pool.add(it) } ?: NO_ENTRY
        } else {
            NO_ENTRY
        }
        val nameIdx = pool.add(local)
        val (dataType, data, rawIdx) = encodeValue(a.value, pool, resourceIds, apkPath)
        return makeAttribute(nsIdx, nameIdx, rawIdx, dataType, data)
    }

    private fun encodeValue(
        raw: String,
        pool: StringPool,
        resourceIds: LinkedHashSet<Int>,
        apkPath: String?,
    ): Triple<Int, Int, Int> {
        val trimmed = raw.trim()

        // @type/name 引用（排除 @android: 框架引用与 @+id 新增）
        if (trimmed.startsWith("@") &&
            !trimmed.startsWith("@android:") &&
            !trimmed.startsWith("@+")
        ) {
            val ref = trimmed.substring(1)
            val slash = ref.indexOf('/')
            if (slash > 0) {
                val type = ref.substring(0, slash)
                val name = ref.substring(slash + 1)
                val id = resolveId(apkPath, type, name)
                if (id != null) {
                    resourceIds.add(id)
                    val rawIdx = pool.add(trimmed)
                    return Triple(TYPE_REFERENCE, id, rawIdx)
                }
                // 有 APK 时必须解析成合法资源 ID，禁止降级为普通字符串
                if (!apkPath.isNullOrBlank()) {
                    error("无法解析资源引用: $trimmed（请对照 ArscViewer 确认 type/name）")
                }
            }
            val idx = pool.add(trimmed)
            return Triple(TYPE_STRING, idx, idx)
        }

        // ?attr/name 主题引用
        if (trimmed.startsWith("?")) {
            val ref = trimmed.substring(1)
            val (type, name) = if (ref.contains("/")) {
                ref.substringBefore("/") to ref.substringAfter("/")
            } else {
                "attr" to ref
            }
            val id = resolveId(apkPath, type, name)
            if (id != null) {
                resourceIds.add(id)
                val rawIdx = pool.add(trimmed)
                return Triple(TYPE_ATTRIBUTE, id, rawIdx)
            }
            if (!apkPath.isNullOrBlank()) {
                error("无法解析主题引用: $trimmed（请对照 ArscViewer 确认 attr/name）")
            }
            val idx = pool.add(trimmed)
            return Triple(TYPE_STRING, idx, idx)
        }

        val idx = pool.add(trimmed)
        return Triple(TYPE_STRING, idx, idx)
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
        private val index = MutableScatterMap<String, Int>()

        fun add(s: String): Int {
            val existing = index[s]
            if (existing != null) return existing
            list.add(s)
            val idx = list.lastIndex
            index[s] = idx
            return idx
        }
    }

    private fun makeStringPool(pool: StringPool): ByteArray {
        val strings = pool.list
        val encoded = strings.map { encodeString(it) }
        val offsetArraySize = strings.size * 4
        val stringsStart = 28 + offsetArraySize
        val offsets = IntArray(strings.size)
        var dataPos = 0
        for (i in strings.indices) {
            offsets[i] = dataPos
            dataPos += encoded[i].size
        }
        val total = 28 + offsetArraySize + dataPos

        val buf = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort(CHUNK_STRING_POOL.toShort())
        buf.putShort(28)
        buf.putInt(total)
        buf.putInt(strings.size)
        buf.putInt(0) // style count
        buf.putInt(FLAG_UTF8)
        buf.putInt(stringsStart)
        buf.putInt(0) // stylesStart
        offsets.forEach { buf.putInt(it) }
        encoded.forEach { buf.put(it) }
        return buf.array()
    }

    private fun encodeString(s: String): ByteArray {
        val utf16 = s.length
        val utf8 = s.toByteArray(Charsets.UTF_8)
        val out = ByteArrayOutputStream()
        writeLength(out, utf16)
        writeLength(out, utf8.size)
        out.write(utf8)
        out.write(0) // null 结尾
        return out.toByteArray()
    }

    private fun writeLength(out: ByteArrayOutputStream, value: Int) {
        if (value < 0x80) {
            out.write(value)
        } else {
            out.write((value and 0x7F) or 0x80)
            out.write((value shr 7) and 0xFF)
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

    private fun makeElementStart(nameIdx: Int, attrs: List<ByteArray>): ByteArray {
        val attrBytes = attrs.sumOf { it.size }
        // 16(node header) + 20(attrExt 至 styleIndex) + attrs
        val total = 36 + attrBytes
        val buf = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort(CHUNK_ELEMENT_START.toShort())
        buf.putShort(16.toShort())
        buf.putInt(total)
        buf.putInt(NO_ENTRY) // lineNumber
        buf.putInt(NO_ENTRY) // comment
        buf.putInt(NO_ENTRY) // ns
        buf.putInt(nameIdx) // name
        // attributeStart：相对 attrExt（ns 字段）起点，固定为 20
        buf.putShort(20.toShort()) // attributeStart
        buf.putShort(20.toShort()) // attributeSize（每条属性 20 字节，无独立 chunk 头）
        buf.putShort(attrs.size.toShort()) // attributeCount
        buf.putShort(0.toShort()) // idIndex
        buf.putShort(0.toShort()) // classIndex
        buf.putShort(0.toShort()) // styleIndex
        attrs.forEach { buf.put(it) }
        return buf.array()
    }

    private fun makeElementEnd(nameIdx: Int): ByteArray {
        val buf = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort(CHUNK_ELEMENT_END.toShort())
        buf.putShort(16)
        buf.putInt(24)
        buf.putInt(NO_ENTRY)
        buf.putInt(NO_ENTRY)
        buf.putInt(NO_ENTRY) // ns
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
