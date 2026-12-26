package zhiqiu.app.fileharbor.signature

import zhiqiu.crypto.sha256

internal fun u16le(b: ByteArray, off: Int): Int =
    (b[off].toInt() and 0xFF) or ((b[off + 1].toInt() and 0xFF) shl 8)

internal fun u32le(b: ByteArray, off: Int): Long =
    (b[off].toLong() and 0xFF) or
        ((b[off + 1].toLong() and 0xFF) shl 8) or
        ((b[off + 2].toLong() and 0xFF) shl 16) or
        ((b[off + 3].toLong() and 0xFF) shl 24)

internal fun putU32le(target: ByteArray, off: Int, value: Int) {
    target[off] = (value and 0xFF).toByte()
    target[off + 1] = ((value ushr 8) and 0xFF).toByte()
    target[off + 2] = ((value ushr 16) and 0xFF).toByte()
    target[off + 3] = ((value ushr 24) and 0xFF).toByte()
}

internal fun putU64le(target: ByteArray, off: Int, value: Long) {
    putU32le(target, off, value.toInt())
    putU32le(target, off + 4, (value ushr 32).toInt())
}

/** HAP 签名块中定义的子块类型（与 OpenHarmony developtools_hapsigner 一致）。 */
object HapBlockIds {
    const val SIGNATURE_SCHEME_V1 = 0x20000000
    const val PROOF_OF_ROTATION = 0x20000001
    const val PROFILE = 0x20000002
    const val PROPERTY = 0x20000003
    const val ENTERPRISE_RE_SIGN = 0x20000004
    const val ENTERPRISE_CODE_RE_SIGN = 0x20000005
    const val CODE_SIGN = 0x30000001
    const val PERMISSION_SIGN = 0x30000002
}

/** ZIP 布局：Central Directory 起始偏移、大小与 EOCD 位置。 */
data class HapZipLayout(
    val cdOffset: Int,
    val cdSize: Int,
    val eocdOffset: Int,
)

/** 解析出的 HAP 签名块。 */
data class HapSignBlock(
    val version: Int,
    val blockCount: Int,
    val blocks: Map<Int, ByteArray>,
    /** 签名块在整个文件中的起始偏移，供重签名时剥离旧块。 */
    val startOffset: Int,
    val totalSize: Int,
    val cdOffset: Int,
) {
    val schemeLabel: String get() = "HAP V$version"
}

/**
 * 纯 Kotlin 解析 / 构造 HarmonyOS HAP 签名块。
 *
 * HAP 本质是 ZIP，签名块位于「最后一个文件条目」与「ZIP Central Directory」之间，
 * 紧邻 CD 前的 32 字节定位头为：
 *   uint32 blockCount | uint64 hapSigBlockSize | byte[16] magic | uint32 version
 * 定位头之前是 N 个 12 字节描述符 (uint32 type | uint32 length | uint32 offset)，
 * 描述符之后是按序排列的 value 区，offset 相对整个签名块起始位置。
 *
 * magic:
 *   V2 = "HAP Sig Block 42"
 *   V3 = "<hap sign block>"
 */
object HapSignBlockParser {
    internal val MAGIC_V2 = "HAP Sig Block 42".encodeToByteArray()
    internal val MAGIC_V3 = "<hap sign block>".encodeToByteArray()
    internal const val FOOTER_SIZE = 32
    internal const val DESCRIPTOR_SIZE = 12

    fun findEocd(data: ByteArray): Int? {
        val min = (data.size - 65557).coerceAtLeast(0)
        for (i in data.lastIndex - 21 downTo min) {
            if (i < 0) break
            if (u32le(data, i) == 0x06054b50L) {
                val commentLen = u16le(data, i + 20)
                if (i + 22 + commentLen == data.size) return i
            }
        }
        return null
    }

    fun readZipLayout(data: ByteArray): HapZipLayout? = runCatching {
        val eocd = findEocd(data) ?: return null
        var cdSize = u32le(data, eocd + 12)
        var cdOffset = u32le(data, eocd + 16)
        if (cdSize == 0xFFFFFFFFL || cdOffset == 0xFFFFFFFFL) {
            val locator = eocd - 20
            if (locator < 0 || u32le(data, locator) != 0x07064b50L) return null
            val zip64Eocd = u32le(data, locator + 8).toInt()
            if (zip64Eocd < 0 || zip64Eocd + 56 > data.size) return null
            cdSize = u32le(data, zip64Eocd + 40)
            cdOffset = u32le(data, zip64Eocd + 48)
        }
        if (cdOffset < 0 || cdOffset > data.size) return null
        HapZipLayout(cdOffset.toInt(), cdSize.toInt(), eocd)
    }.getOrNull()

    fun parse(data: ByteArray): HapSignBlock? = runCatching {
        val layout = readZipLayout(data) ?: return null
        val cdOffset = layout.cdOffset
        if (cdOffset < FOOTER_SIZE) return null
        val footer = cdOffset - FOOTER_SIZE
        val blockCount = u32le(data, footer).toInt()
        val blockSize = u32le(data, footer + 4)
        if (blockSize < FOOTER_SIZE || blockSize > Int.MAX_VALUE - 8) return null
        val magic = data.copyOfRange(footer + 12, footer + 28)
        val version = u32le(data, footer + 28).toInt()
        val expectedMagic = if (version == 3) MAGIC_V3 else if (version == 2) MAGIC_V2 else return null
        if (!magic.contentEquals(expectedMagic)) return null
        if (blockCount < 1 || FOOTER_SIZE + blockCount.toLong() * DESCRIPTOR_SIZE > blockSize) return null

        val start = cdOffset - blockSize
        if (start < 0) return null
        val startInt = start.toInt()
        val blocks = LinkedHashMap<Int, ByteArray>(blockCount)
        for (i in 0 until blockCount) {
            val desc = startInt + i * DESCRIPTOR_SIZE
            val type = u32le(data, desc).toInt()
            val length = u32le(data, desc + 4).toInt()
            val valueOffset = u32le(data, desc + 8).toInt()
            val valueEnd = valueOffset.toLong() + length
            if (length < 0 || valueOffset < 0 || valueEnd > blockSize - FOOTER_SIZE) return null
            val absStart = startInt + valueOffset
            blocks[type] = data.copyOfRange(absStart, absStart + length)
        }
        HapSignBlock(version, blockCount, blocks, startInt, blockSize.toInt(), cdOffset)
    }.getOrNull()
}

/** 纯 Kotlin 构造 HAP 签名块与内容摘要，供 Android/Desktop 与鸿蒙端共用。 */
object HapSignBlockBuilder {
    private const val CHUNK_SIZE = 1024 * 1024
    private const val FIRST_LEVEL_PREFIX = 0x5A.toByte()
    private const val SECOND_LEVEL_PREFIX = 0xA5.toByte()

    /** 按 OpenHarmony HapUtils.computeDigests 的规则计算 HAP 内容摘要。 */
    fun computeContentDigest(
        segments: List<ByteArray>,
        optionalBlockValues: List<ByteArray>,
    ): ByteArray {
        var chunkCount = 0
        for (seg in segments) {
            chunkCount += (seg.size + CHUNK_SIZE - 1) / CHUNK_SIZE
        }
        val level1 = ByteArray(5 + chunkCount * 32)
        level1[0] = FIRST_LEVEL_PREFIX
        putU32le(level1, 1, chunkCount)
        var chunkIndex = 0
        for (seg in segments) {
            var offset = 0
            while (offset < seg.size) {
                val size = minOf(CHUNK_SIZE, seg.size - offset)
                val chunk = seg.copyOfRange(offset, offset + size)
                val prefix = ByteArray(5)
                prefix[0] = SECOND_LEVEL_PREFIX
                putU32le(prefix, 1, size)
                val digest = sha256(prefix + chunk)
                digest.copyInto(level1, 5 + chunkIndex * 32)
                offset += size
                chunkIndex++
            }
        }
        val finalInput = level1 + optionalBlockValues.fold(byteArrayOf()) { acc, v -> acc + v }
        return sha256(finalInput)
    }

    /** 编码 unsignedHapDigest：version(2) | blockNumber | pairs(length|id|valueLength|value)。 */
    fun encodeDigestPairs(pairs: List<Pair<Int, ByteArray>>): ByteArray {
        val size = 8 + pairs.sumOf { 12 + it.second.size }
        val out = ByteArray(size)
        putU32le(out, 0, 2)
        putU32le(out, 4, pairs.size)
        var pos = 8
        for ((id, value) in pairs) {
            putU32le(out, pos, 8 + value.size)
            putU32le(out, pos + 4, id)
            putU32le(out, pos + 8, value.size)
            value.copyInto(out, pos + 12)
            pos += 12 + value.size
        }
        return out
    }

    /** 构造完整 HAP signing block（描述符表 + value 区 + 32 字节定位头）。 */
    fun build(blocks: List<Pair<Int, ByteArray>>, version: Int = 3): ByteArray {
        val magic = if (version == 3) HapSignBlockParser.MAGIC_V3 else HapSignBlockParser.MAGIC_V2
        val count = blocks.size
        val descriptorSize = count * HapSignBlockParser.DESCRIPTOR_SIZE
        val values = blocks.fold(byteArrayOf()) { acc, (_, v) -> acc + v }
        val totalSize = descriptorSize + values.size + HapSignBlockParser.FOOTER_SIZE
        val out = ByteArray(totalSize)
        var valueOffset = descriptorSize
        blocks.forEachIndexed { i, (type, value) ->
            val desc = i * HapSignBlockParser.DESCRIPTOR_SIZE
            putU32le(out, desc, type)
            putU32le(out, desc + 4, value.size)
            putU32le(out, desc + 8, valueOffset)
            value.copyInto(out, valueOffset)
            valueOffset += value.size
        }
        val footer = totalSize - HapSignBlockParser.FOOTER_SIZE
        putU32le(out, footer, count)
        putU64le(out, footer + 4, totalSize.toLong())
        magic.copyInto(out, footer + 12)
        putU32le(out, footer + 28, version)
        return out
    }

    /** 更新 EOCD 中的 Central Directory 偏移（插入签名块后）。 */
    fun updateEocdCdOffset(zipTail: ByteArray, newCdOffset: Int): ByteArray {
        val eocd = HapSignBlockParser.findEocd(zipTail) ?: error("ZIP EOCD not found")
        val out = zipTail.copyOf()
        putU32le(out, eocd + 16, newCdOffset)
        return out
    }
}
