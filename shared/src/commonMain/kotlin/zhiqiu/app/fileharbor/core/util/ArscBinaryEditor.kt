package zhiqiu.app.fileharbor.core.util

import net.dongliu.apk.parser.struct.StringPoolHeader
import net.dongliu.apk.parser.utils.ParseUtils
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files

/** Updates existing scalar resource values without changing their Res_value type. */
object ArscBinaryEditor {
    data class Edit(val resourceId: Int, val originalValue: String, val newValue: String)

    fun applyEdits(arscPath: String, edits: List<Edit>): Result<Unit> = runCatching {
        if (edits.isEmpty()) return@runCatching
        val file = File(arscPath).absoluteFile
        require(file.isFile) { "ARSC 不存在: $arscPath" }
        val bytes = file.readBytes()
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val table = chunk(buffer, 0, bytes.size)
        check(table.type == 2 && table.header >= 12) { "无效的 Android 资源表" }
        val topLevel = children(buffer, table).toList()
        val poolChunk = topLevel.firstOrNull { it.type == 1 }
        val pool = poolChunk?.let { readStringPool(buffer, it).toMutableList() }
        val originalPoolSize = pool?.size ?: 0

        for (edit in edits) {
            if (edit.newValue == edit.originalValue) continue
            val label = "资源 0x${edit.resourceId.toUInt().toString(16)}"
            val offsets = findValues(buffer, topLevel, edit.resourceId)
            check(offsets.isNotEmpty()) { "$label: 找不到可修改的值" }
            val offset = if (offsets.size == 1) offsets.single() else {
                offsets.singleOrNull { position ->
                    val type = buffer.get(position + 3).toInt() and 0xff
                    val data = buffer.getInt(position + 4)
                    when (type) {
                        AndroidRecompileGuard.STRING -> pool?.getOrNull(data) == edit.originalValue
                        else -> runCatching {
                            AndroidRecompileGuard.primitive(type, edit.originalValue, label) == data
                        }.getOrDefault(false)
                    }
                } ?: error("$label: 多个资源配置共用该 ID，无法确定要修改哪一项")
            }
            val type = buffer.get(offset + 3).toInt() and 0xff
            val data = when (type) {
                AndroidRecompileGuard.STRING -> {
                    checkNotNull(pool) { "$label: 资源表缺少字符串池" }
                    check(buffer.getInt(offset + 4) in pool.indices) { "$label: 字符串索引无效" }
                    val index = pool.indexOf(edit.newValue)
                    if (index >= 0) index else {
                        check(buffer.getInt(checkNotNull(poolChunk).start + 12) == 0) {
                            "$label: 当前无法向带样式的字符串池新增字符串"
                        }
                        pool.size.also { pool.add(edit.newValue) }
                    }
                }
                0x01, 0x02 -> {
                    val text = edit.newValue.trim()
                    val marker = if (type == 0x01) '@' else '?'
                    val id = AndroidRecompileGuard.integer(text.removePrefix(marker.toString()))
                    check(id != null && id ushr 16 != 0 &&
                        (id ushr 24 == 1 || findValues(buffer, topLevel, id, validateScalar = false).isNotEmpty())
                    ) { "$label: 无效或不存在的资源 ID $text" }
                    id
                }
                else -> AndroidRecompileGuard.primitive(type, edit.newValue, label)
            }
            buffer.putInt(offset + 4, data)
        }
        val output = if (pool != null && poolChunk != null && pool.size != originalPoolSize) {
            val replacement = BinaryXmlEncoder.encodeStringPool(pool)
            val delta = replacement.size - (poolChunk.end - poolChunk.start)
            buffer.putInt(4, table.end + delta)
            bytes.copyOfRange(0, poolChunk.start) + replacement + bytes.copyOfRange(poolChunk.end, bytes.size)
        } else bytes
        val temporary = Files.createTempFile(file.parentFile.toPath(), ".arsc-", ".tmp")
        try {
            Files.write(temporary, output)
            AndroidRecompileGuard.replaceFile(temporary, file.toPath())
        } finally {
            Files.deleteIfExists(temporary)
        }
    }

    private data class Chunk(val type: Int, val start: Int, val header: Int, val end: Int)

    private fun chunk(buffer: ByteBuffer, start: Int, end: Int): Chunk {
        check(start <= end - 8) { "资源表块头不完整" }
        val header = buffer.getShort(start + 2).toInt() and 0xffff
        val length = buffer.getInt(start + 4)
        check(header in 8..length && length <= end - start) { "资源表块长度无效" }
        return Chunk(buffer.getShort(start).toInt() and 0xffff, start, header, start + length)
    }

    private fun children(buffer: ByteBuffer, parent: Chunk): Sequence<Chunk> = sequence {
        var offset = parent.start + parent.header
        while (offset < parent.end) {
            val child = chunk(buffer, offset, parent.end)
            yield(child)
            offset = child.end
        }
    }

    private fun readStringPool(buffer: ByteBuffer, chunk: Chunk): List<String> {
        check(chunk.header >= 28)
        val poolHeader = StringPoolHeader(chunk.header, (chunk.end - chunk.start).toLong()).apply {
            setStringCount(buffer.getInt(chunk.start + 8).toLong())
            setStyleCount(buffer.getInt(chunk.start + 12).toLong())
            flags = buffer.getInt(chunk.start + 16).toLong()
            stringsStart = buffer.getInt(chunk.start + 20).toLong()
            stylesStart = buffer.getInt(chunk.start + 24).toLong()
        }
        check(poolHeader.stringCount in 0..((chunk.end - chunk.start - chunk.header) / 4))
        val view = buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        view.position(chunk.start + chunk.header)
        view.limit(chunk.end)
        val strings = ParseUtils.readStringPool(view, poolHeader)
        return List(poolHeader.stringCount) { strings.get(it) }
    }

    private fun findValues(
        buffer: ByteBuffer,
        topLevel: List<Chunk>,
        resourceId: Int,
        validateScalar: Boolean = true,
    ): List<Int> {
        val entryIndex = resourceId and 0xffff
        val typeId = (resourceId ushr 16) and 0xff
        val packageId = resourceId ushr 24
        val offsets = mutableListOf<Int>()
        fun u16(at: Int) = buffer.getShort(at).toInt() and 0xffff
        for (pkg in topLevel) {
            if (pkg.type != 0x200 || pkg.header < 284 || buffer.getInt(pkg.start + 8) != packageId) continue
            val typeIdOffset = if (pkg.header >= 288) buffer.getInt(pkg.start + 284) else 0
            for (type in children(buffer, pkg)) {
                if (type.type != 0x201 || type.header < 20 ||
                    (buffer.get(type.start + 8).toInt() and 0xff) + typeIdOffset != typeId
                ) continue
                val flags = buffer.get(type.start + 9).toInt()
                val count = buffer.getInt(type.start + 12)
                val dataStart = buffer.getInt(type.start + 16)
                val tableStart = type.start + type.header
                val width = if (flags and 1 == 0 && flags and 2 != 0) 2 else 4
                check(dataStart in type.header..(type.end - type.start) &&
                    count in 0..((dataStart - type.header) / width))
                val relative = when {
                    flags and 1 != 0 -> (0 until count).firstOrNull { u16(tableStart + it * 4) == entryIndex }
                        ?.let { u16(tableStart + it * 4 + 2) * 4 } ?: continue
                    entryIndex >= count -> continue
                    width == 2 -> u16(tableStart + entryIndex * 2).takeUnless { it == 0xffff }?.times(4) ?: continue
                    else -> buffer.getInt(tableStart + entryIndex * 4).takeUnless { it == -1 } ?: continue
                }
                check(relative in 0..(type.end - type.start - dataStart - 8))
                val entry = type.start + dataStart + relative
                if (!validateScalar) {
                    offsets += entry
                    continue
                }
                check(u16(entry + 2) and 0x0009 == 0) {
                    "资源 0x${resourceId.toUInt().toString(16)}: 暂不支持复杂或紧凑条目"
                }
                val entrySize = u16(entry)
                val value = entry + entrySize
                check(entrySize >= 8 && value <= type.end - 8 && u16(value) == 8) { "资源值结构无效" }
                offsets += value
            }
        }
        return offsets
    }
}
