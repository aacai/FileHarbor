package zhiqiu.app.fileharbor.signature

/**
 * 最小可用 ASN.1 DER 解析器，用于从 CMS/PKCS#7 与 X.509 证书中读取签名详情。
 * 纯 Kotlin 实现，无 BouncyCastle 等平台依赖。
 */
internal data class DerNode(
    val tag: Int,
    val startOffset: Int,
    val contentOffset: Int,
    val contentEnd: Int,
    val bytes: ByteArray,
) {
    val content: ByteArray get() = bytes.copyOfRange(contentOffset, contentEnd)
    val whole: ByteArray get() = bytes.copyOfRange(startOffset, contentEnd)
    val isConstructed: Boolean get() = (tag and 0x20) != 0

    fun children(): List<DerNode> {
        if (!isConstructed) return emptyList()
        val result = mutableListOf<DerNode>()
        var pos = contentOffset
        while (pos + 2 <= contentEnd) {
            val node = readAt(bytes, pos, contentEnd)
            if (node.tag == 0x00) break // BER EOC
            result.add(node)
            pos = node.contentEnd
        }
        return result
    }
}

internal fun readDer(bytes: ByteArray): DerNode = readAt(bytes, 0, bytes.size)

internal fun readAt(bytes: ByteArray, offset: Int, limit: Int): DerNode {
    require(offset + 2 <= limit) { "DER truncated at $offset" }
    val tag = bytes[offset].toInt() and 0xFF
    var p = offset + 1
    val firstLen = bytes[p++].toInt() and 0xFF
    if (firstLen == 0x80) {
        // BER 不定长：扫描子 TLV 直到 EOC (00 00)
        var cursor = p
        while (cursor + 2 <= limit) {
            if (bytes[cursor] == 0.toByte() && bytes[cursor + 1] == 0.toByte()) {
                return DerNode(tag, offset, p, cursor + 2, bytes)
            }
            val child = readAt(bytes, cursor, limit)
            cursor = child.contentEnd
        }
        return DerNode(tag, offset, p, limit, bytes)
    }
    val length = if ((firstLen and 0x80) == 0) {
        firstLen
    } else {
        val count = firstLen and 0x7F
        require(count in 1..4 && p + count <= limit) { "Invalid DER length at $offset" }
        var len = 0
        repeat(count) { len = (len shl 8) or (bytes[p++].toInt() and 0xFF) }
        len
    }
    val contentStart = p
    val contentEnd = contentStart + length
    require(contentEnd <= limit) { "DER content overflow at $offset" }
    return DerNode(tag, offset, contentStart, contentEnd, bytes)
}

/** 解析 ASN.1 OBJECT IDENTIFIER 的点分十进制字符串。 */
internal fun decodeOid(content: ByteArray): String {
    if (content.isEmpty()) return ""
    val parts = mutableListOf<String>()
    var value = 0L
    var started = false
    for (b in content) {
        val v = b.toInt() and 0xFF
        value = (value shl 7) or (v and 0x7F).toLong()
        started = true
        if ((v and 0x80) == 0) {
            if (parts.isEmpty()) {
                val first = (value / 40).coerceAtMost(2)
                parts.add(first.toString())
                parts.add((value - first * 40).toString())
            } else {
                parts.add(value.toString())
            }
            value = 0L
            started = false
        }
    }
    if (started) parts.add(value.toString())
    return parts.joinToString(".")
}

private val DN_OID_NAMES = mapOf(
    "2.5.4.3" to "CN",
    "2.5.4.6" to "C",
    "2.5.4.7" to "L",
    "2.5.4.8" to "ST",
    "2.5.4.10" to "O",
    "2.5.4.11" to "OU",
    "2.5.4.5" to "SERIALNUMBER",
    "2.5.4.9" to "STREET",
    "1.2.840.113549.1.9.1" to "EMAIL",
)

/** 解析 X.509 Name（SEQUENCE OF SET OF SEQUENCE { OID, value }）为可读 DN。 */
internal fun decodeDistinguishedName(nameNode: DerNode): String {
    if (nameNode.tag != 0x30) return ""
    val rdns = nameNode.children()
    val segments = mutableListOf<String>()
    for (rdn in rdns) {
        if (rdn.tag != 0x31) continue
        for (attr in rdn.children()) {
            if (attr.tag != 0x30) continue
            val parts = attr.children()
            if (parts.size < 2 || parts[0].tag != 0x06) continue
            val oid = decodeOid(parts[0].content)
            val key = DN_OID_NAMES[oid] ?: oid
            val value = decodeDerString(parts[1])
            segments.add("$key=$value")
        }
    }
    return segments.joinToString(", ")
}

private fun decodeDerString(node: DerNode): String = when (node.tag) {
    0x0C, 0x13, 0x16, 0x14 -> node.content.decodeToString()
    0x1E -> buildString {
        val c = node.content
        var i = 0
        while (i + 1 < c.size) {
            append(((c[i].toInt() and 0xFF) shl 8 or (c[i + 1].toInt() and 0xFF)).toChar())
            i += 2
        }
    }
    else -> node.content.decodeToString()
}

/** 解析 X.509 Time（UTCTime / GeneralizedTime）为可读文本。 */
internal fun decodeDerTime(node: DerNode): String {
    val raw = node.content.decodeToString().trim()
    return when {
        raw.length >= 13 && node.tag == 0x17 -> {
            // UTCTime: YYMMDDHHMMSSZ
            val year = raw.substring(0, 2).toIntOrNull()?.let { if (it >= 50) 1900 + it else 2000 + it }
            if (year != null && raw.length >= 13) {
                "%04d-%s-%s %s:%s:%s".format(
                    year,
                    raw.substring(2, 4),
                    raw.substring(4, 6),
                    raw.substring(6, 8),
                    raw.substring(8, 10),
                    raw.substring(10, 12),
                )
            } else raw
        }
        raw.length >= 15 && node.tag == 0x18 -> {
            // GeneralizedTime: YYYYMMDDHHMMSSZ
            "%s-%s-%s %s:%s:%s".format(
                raw.substring(0, 4),
                raw.substring(4, 6),
                raw.substring(6, 8),
                raw.substring(8, 10),
                raw.substring(10, 12),
                raw.substring(12, 14),
            )
        }
        else -> raw
    }
}
