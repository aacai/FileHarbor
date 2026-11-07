package zhiqiu.app.fileobservers.core.util

import net.dongliu.apk.parser.parser.ResourceTableParser
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * resources.arsc 原地改值（从 ArscViewerViewModel 抽出的无 UI 实现）。
 *
 * - 数字 / `0x…`：改 entry 的 32-bit data
 * - 其它字符串：仅当新旧 UTF-16LE 字节长度相同时原地覆盖 string pool
 */
object ArscBinaryEditor {

    data class Edit(
        val resourceId: Int,
        val originalValue: String,
        val newValue: String,
    )

    fun applyEdits(arscPath: String, edits: List<Edit>): Result<Unit> = runCatching {
        if (edits.isEmpty()) return@runCatching
        val file = File(arscPath)
        require(file.isFile) { "ARSC 不存在: $arscPath" }
        val bytes = file.readBytes()
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        ResourceTableParser(buffer).parse()

        for (edit in edits) {
            val resId = edit.resourceId
            val pkgId = (resId shr 24) and 0xFF
            val typeId = (resId shr 16) and 0xFF
            val entryIndex = resId and 0xFFFF
            val valueStr = edit.newValue
            val oldValueStr = edit.originalValue

            if (valueStr.startsWith("0x") || valueStr.all { it in '0'..'9' }) {
                val numValue = if (valueStr.startsWith("0x")) {
                    valueStr.removePrefix("0x").toLongOrNull(16) ?: continue
                } else {
                    valueStr.toLongOrNull() ?: continue
                }
                val resEntryOffset = findResourceEntryOffset(buffer, pkgId, typeId.toShort(), entryIndex)
                if (resEntryOffset > 0) {
                    val valueOffset = resEntryOffset + 8
                    buffer.position(valueOffset)
                    val size = buffer.short.toInt() and 0xFFFF
                    if (size == 8) {
                        buffer.position(valueOffset + 4)
                        buffer.putInt((numValue and 0xFFFFFFFFL).toInt())
                    }
                }
            } else {
                val strBytes = valueStr.toByteArray(Charsets.UTF_16LE)
                val oldStrBytes = oldValueStr.toByteArray(Charsets.UTF_16LE)
                if (strBytes.size == oldStrBytes.size) {
                    findStringInPool(buffer, oldValueStr)?.put(strBytes)
                } else {
                    error("字符串长度变化不支持原地写入: #$resId (${oldValueStr.length} → ${valueStr.length})")
                }
            }
        }
        file.writeBytes(bytes)
    }

    private fun findResourceEntryOffset(buffer: ByteBuffer, pkgId: Int, typeId: Short, entryIndex: Int): Int {
        return runCatching {
            var offset = 0
            while (offset < buffer.capacity() - 8) {
                buffer.position(offset)
                val chunkType = buffer.short.toInt() and 0xFFFF
                buffer.short
                val chunkSize = buffer.int

                if (chunkType == 0x0200) {
                    buffer.position(offset + 8)
                    val id = buffer.int
                    if (id and 0xFF == pkgId) {
                        var typeChunkOffset = offset + chunkSize
                        while (typeChunkOffset < buffer.capacity() - 8) {
                            buffer.position(typeChunkOffset)
                            val tcType = buffer.short.toInt() and 0xFFFF
                            val tcHeaderSize = buffer.short.toInt() and 0xFFFF
                            val tcSize = buffer.int

                            if (tcType == 0x0001) {
                                buffer.position(typeChunkOffset + 8)
                                val tid = buffer.get().toInt() and 0xFF
                                if (tid == typeId.toInt()) {
                                    buffer.position(typeChunkOffset + 12)
                                    val entryCount = buffer.int
                                    if (entryIndex < entryCount) {
                                        buffer.position(typeChunkOffset + tcHeaderSize + entryIndex * 4)
                                        val entryRelOffset = buffer.int
                                        if (entryRelOffset != -1) {
                                            return@runCatching typeChunkOffset + tcHeaderSize + entryRelOffset
                                        }
                                    }
                                }
                            }
                            if (tcSize <= 0) break
                            typeChunkOffset += tcSize
                        }
                    }
                }
                if (chunkSize <= 0) break
                offset += chunkSize
            }
            -1
        }.getOrDefault(-1)
    }

    private fun findStringInPool(buffer: ByteBuffer, targetString: String): ByteBuffer? {
        return runCatching {
            var offset = 0
            while (offset < buffer.capacity() - 8) {
                buffer.position(offset)
                val chunkType = buffer.short.toInt() and 0xFFFF
                val chunkHeaderSize = buffer.short.toInt() and 0xFFFF
                val chunkSize = buffer.int

                if (chunkType == 0x0001) {
                    buffer.position(offset + 8)
                    val stringCount = buffer.int
                    buffer.position(offset + chunkHeaderSize)
                    val offsets = IntArray(stringCount) { buffer.int }
                    val stringsStart = offset + chunkHeaderSize + stringCount * 4
                    for (i in 0 until stringCount) {
                        val strOffset = stringsStart + offsets[i]
                        if (strOffset >= buffer.capacity()) continue
                        buffer.position(strOffset)
                        val strLen = buffer.short.toInt() and 0xFFFF
                        if (strLen > 0 && strLen < 1024) {
                            val strBytes = ByteArray(strLen * 2)
                            if (buffer.remaining() >= strBytes.size) {
                                buffer.get(strBytes)
                                if (String(strBytes, Charsets.UTF_16LE) == targetString) {
                                    val newBuffer = buffer.duplicate()
                                    newBuffer.position(strOffset + 2)
                                    return@runCatching newBuffer
                                }
                            }
                        }
                    }
                }
                if (chunkSize <= 0) break
                offset += chunkSize
            }
            null
        }.getOrNull()
    }
}
