package zhiqiu.app.fileobservers.core.util

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * 二进制 Android XML (AXML) 资源引用补丁工具。
 *
 * 解析 AXML 结构，定位所有 TYPE_REFERENCE / TYPE_ATTRIBUTE 属性的
 * data 字段偏移量，在保存时将 @type/name 反查到 resourceId 并原地 patch。
 */
class BinaryXmlPatcher(private val originalBytes: ByteArray) {

    data class RefAttribute(
        val byteOffset: Int,
        val oldResourceId: Int,
        val dataType: Int
    )

    private val refAttributes = mutableListOf<RefAttribute>()

    init {
        parse()
    }

    fun getRefAttributes(): List<RefAttribute> = refAttributes

    /**
     * 将编辑后的 XML 文本中变更的资源引用 patch 回二进制。
     *
     * @param patches  按顺序排列的 (index, newResourceId) 列表，
     *                 index 对应 [refAttributes] 的索引
     * @return patch 后的字节数组副本
     */
    fun applyPatches(patches: List<Pair<Int, Int>>): ByteArray {
        val patched = originalBytes.copyOf()
        val buf = ByteBuffer.wrap(patched).order(ByteOrder.LITTLE_ENDIAN)
        for ((idx, newId) in patches) {
            if (idx !in refAttributes.indices) continue
            val attr = refAttributes[idx]
            buf.putInt(attr.byteOffset, newId)
        }
        return patched
    }

    // ---- AXML binary format parsing ----

    companion object {
        private const val RES_XML_START_ELEMENT_TYPE: Short = 0x0102
        private const val TYPE_REFERENCE = 0x01
        private const val TYPE_ATTRIBUTE = 0x02
        private const val CHUNK_HEADER_SIZE = 8
    }

    private fun parse() {
        if (originalBytes.size < 8) return
        val buf = ByteBuffer.wrap(originalBytes).order(ByteOrder.LITTLE_ENDIAN)
        val fileType = buf.getShort(0)
        if (fileType != 0x0003.toShort()) return
        val fileSize = buf.getInt(4)
        var pos = 8
        while (pos < fileSize && pos + CHUNK_HEADER_SIZE <= originalBytes.size) {
            val chunkType = buf.getShort(pos)
            val chunkHeaderSize = buf.getShort(pos + 2).toInt() and 0xFFFF
            val chunkSize = buf.getInt(pos + 4)
            if (chunkSize < CHUNK_HEADER_SIZE || pos + chunkSize > originalBytes.size) break

            if (chunkType == RES_XML_START_ELEMENT_TYPE) {
                parseStartElement(buf, pos, chunkHeaderSize)
            }
            pos += chunkSize
        }
    }

    private fun parseStartElement(buf: ByteBuffer, chunkStart: Int, headerSize: Int) {
        // ResXMLTree_attrExt starts at chunkStart + headerSize - 20 (in standard format)
        // But more reliably: header is at chunkStart, after the 8-byte chunk header + 8-byte node header
        // Standard layout:
        //   [0..1]  type
        //   [2..3]  headerSize
        //   [4..7]  size
        //   [8..11] lineNumber
        //   [12..15] comment
        //   --- attrExt ---
        //   [16..19] ns (namespace)
        //   [20..23] name
        //   [24..25] attributeStart (offset from start of attrExt to first attr)
        //   [26..27] attributeSize  (size of each attribute, typically 20)
        //   [28..29] attributeCount
        //   [30..31] idIndex
        //   [32..33] classIndex
        //   [34..35] styleIndex

        if (chunkStart + 36 > buf.limit()) return

        val attrExtStart = chunkStart + 16
        val attributeStart = buf.getShort(attrExtStart + 8).toInt() and 0xFFFF
        val attributeSize = buf.getShort(attrExtStart + 10).toInt() and 0xFFFF
        val attributeCount = buf.getShort(attrExtStart + 12).toInt() and 0xFFFF

        if (attributeSize < 20 || attributeCount == 0) return

        val firstAttrPos = attrExtStart + attributeStart
        for (i in 0 until attributeCount) {
            val attrPos = firstAttrPos + i * attributeSize
            if (attrPos + 20 > buf.limit()) break
            // Attribute layout (20 bytes minimum):
            //  [0..3]  ns
            //  [4..7]  name
            //  [8..11] rawValue
            //  [12..13] typedValue.size
            //  [14]    typedValue.res0
            //  [15]    typedValue.dataType
            //  [16..19] typedValue.data
            val dataType = buf.get(attrPos + 15).toInt() and 0xFF
            if (dataType == TYPE_REFERENCE || dataType == TYPE_ATTRIBUTE) {
                val dataOffset = attrPos + 16
                val oldId = buf.getInt(dataOffset)
                refAttributes.add(RefAttribute(dataOffset, oldId, dataType))
            }
        }
    }
}

/**
 * 从编辑后的 XML 文本中解析所有资源引用（@type/name 和 ?type/name），
 * 返回按文档顺序排列的列表。
 */
fun parseResourceRefsFromXmlText(xml: String): List<XmlResourceRef> {
    val results = mutableListOf<XmlResourceRef>()
    val pattern = Regex("""([="])\s*(@|[?])([a-zA-Z_][a-zA-Z0-9_]*)/([a-zA-Z_][a-zA-Z0-9_.]*)""")
    for (match in pattern.findAll(xml)) {
        val prefix = match.groupValues[2]
        val typeName = match.groupValues[3]
        val entryName = match.groupValues[4]
        val isAttrRef = prefix == "?"
        results.add(XmlResourceRef(typeName, entryName, isAttrRef))
    }
    return results
}

data class XmlResourceRef(
    val typeName: String,
    val entryName: String,
    val isAttrRef: Boolean
)

/**
 * 对比原始解码后的 XML 和用户编辑后的 XML，
 * 找出变更的资源引用并生成 patch 列表。
 *
 * @return Pair(patches, errors):
 *   patches = list of (refIndex, newResourceId)
 *   errors  = list of 未找到的资源引用描述
 */
fun diffAndBuildPatches(
    originalXml: String,
    editedXml: String,
    patcher: BinaryXmlPatcher,
    apkPath: String
): Pair<List<Pair<Int, Int>>, List<String>> {
    val originalRefs = parseResourceRefsFromXmlText(originalXml)
    val editedRefs = parseResourceRefsFromXmlText(editedXml)
    val binaryRefs = patcher.getRefAttributes()

    val patches = mutableListOf<Pair<Int, Int>>()
    val errors = mutableListOf<String>()

    val minSize = minOf(originalRefs.size, editedRefs.size, binaryRefs.size)
    for (i in 0 until minSize) {
        val orig = originalRefs[i]
        val edit = editedRefs[i]
        if (orig.typeName != edit.typeName || orig.entryName != edit.entryName) {
            val newId = ResourceIdResolver.findResourceIdByName(apkPath, edit.typeName, edit.entryName)
            if (newId != null) {
                patches.add(i to newId)
            } else {
                errors.add("@${edit.typeName}/${edit.entryName}")
            }
        }
    }

    if (editedRefs.size > binaryRefs.size) {
        errors.add("不支持新增资源引用属性")
    }

    return patches to errors
}
