package zhiqiu.app.fileharbor.core.util

import net.dongliu.apk.parser.struct.StringPool
import net.dongliu.apk.parser.struct.StringPoolHeader
import net.dongliu.apk.parser.utils.ParseUtils
import org.w3c.dom.Attr
import org.w3c.dom.Element
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal class BinaryXmlSchema(bytes: ByteArray, renderedRoot: Element? = null) {
    data class Name(val namespace: String?, val local: String)
    data class Value(val type: Int, val data: Int, val raw: String?, val id: Int)
    private data class Node(val path: List<Pair<Name, Int>>, val counts: MutableMap<Name, Int> = mutableMapOf())

    val valuesByElement = mutableListOf<List<Value>>()
    private val values = mutableMapOf<Pair<List<Pair<Name, Int>>, Name>, Value>()
    private val displayed = mutableMapOf<Pair<List<Pair<Name, Int>>, Name>, String>()
    private val declarations = mutableMapOf<Name, MutableSet<Pair<Int, Int>>>()

    fun find(attribute: Attr): Value? {
        val name = Name(attribute.namespaceURI, attribute.localName ?: attribute.name)
        val path = pathOf(attribute.ownerElement) to name
        val exact = values[path]
        if (exact != null) return exact.copy(raw = displayed[path] ?: exact.raw)
        val (type, id) = declarations[name]?.singleOrNull() ?: return null
        return Value(type, 0, null, id)
    }

    init {
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        fun u16(at: Int) = buffer.getShort(at).toInt() and 0xffff
        check(bytes.size >= 8 && u16(0) == 3) { "原始文件不是 Android 二进制 XML" }
        val limit = buffer.getInt(4)
        check(limit in 8..bytes.size) { "原始二进制 XML 长度无效" }
        var strings: StringPool? = null
        var ids = IntArray(0)
        val stack = mutableListOf(Node(emptyList()))
        var offset = u16(2)
        check(offset in 8..limit)
        while (offset < limit) {
            check(offset <= limit - 8) { "二进制 XML 块头不完整" }
            val header = u16(offset + 2)
            val size = buffer.getInt(offset + 4)
            check(header in 8..size && size <= limit - offset) { "二进制 XML 块长度无效" }
            fun name(at: Int): Name {
                val pool = checkNotNull(strings)
                return Name(buffer.getInt(at).takeIf { it >= 0 }?.let(pool::get), pool.get(buffer.getInt(at + 4)))
            }
            when (u16(offset)) {
                1 -> {
                    check(header >= 28)
                    val poolHeader = StringPoolHeader(header, size.toLong()).apply {
                        setStringCount(buffer.getInt(offset + 8).toLong())
                        setStyleCount(buffer.getInt(offset + 12).toLong())
                        flags = buffer.getInt(offset + 16).toLong()
                        stringsStart = buffer.getInt(offset + 20).toLong()
                        stylesStart = buffer.getInt(offset + 24).toLong()
                    }
                    check(poolHeader.stringCount in 0..((size - header) / 4))
                    buffer.position(offset + header)
                    strings = ParseUtils.readStringPool(buffer, poolHeader)
                }
                0x180 -> ids = IntArray((size - header) / 4) { buffer.getInt(offset + header + it * 4) }
                0x102 -> {
                    check(size >= 36)
                    val tag = name(offset + 16)
                    val parent = stack.last()
                    val index = parent.counts.getOrDefault(tag, 0)
                    parent.counts[tag] = index + 1
                    val path = parent.path + (tag to index)
                    stack += Node(path)
                    val start = 16 + u16(offset + 24)
                    val stride = u16(offset + 26)
                    val count = u16(offset + 28)
                    check(start in 36..size && stride >= 20 && count <= (size - start) / stride)
                    valuesByElement += List(count) { i ->
                        val at = offset + start + i * stride
                        val key = name(at)
                        val id = ids.getOrElse(buffer.getInt(at + 4)) { 0 }
                        val raw = buffer.getInt(at + 8).takeIf { it >= 0 }?.let(checkNotNull(strings)::get)
                        val value = Value(buffer.get(at + 15).toInt() and 255, buffer.getInt(at + 16), raw, id)
                        values[path to key] = value
                        declarations.getOrPut(key) { mutableSetOf() }.add(value.type to id)
                        value
                    }
                }
                0x103 -> {
                    check(stack.size > 1)
                    stack.removeAt(stack.lastIndex)
                }
            }
            offset += size
        }
        check(stack.size == 1 && strings != null) { "原始二进制 XML 结构不完整" }
        if (renderedRoot != null) recordDisplayed(renderedRoot)
    }

    private fun recordDisplayed(element: Element) {
        val path = pathOf(element)
        for (index in 0 until element.attributes.length) {
            val attr = element.attributes.item(index) as Attr
            displayed[path to Name(attr.namespaceURI, attr.localName ?: attr.name)] = attr.value
        }
        var child = element.firstChild
        while (child != null) {
            if (child is Element) recordDisplayed(child)
            child = child.nextSibling
        }
    }

    private fun pathOf(element: Element): List<Pair<Name, Int>> {
        val path = mutableListOf<Pair<Name, Int>>()
        var current: Element? = element
        while (current != null) {
            val key = Name(current.namespaceURI, current.localName ?: current.tagName)
            var previous = current.previousSibling
            var index = 0
            while (previous != null) {
                if (previous is Element && Name(previous.namespaceURI, previous.localName ?: previous.tagName) == key) index++
                previous = previous.previousSibling
            }
            path += key to index
            current = current.parentNode as? Element
        }
        return path.asReversed()
    }
}
