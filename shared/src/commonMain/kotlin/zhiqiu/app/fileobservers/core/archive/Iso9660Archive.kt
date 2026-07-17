package zhiqiu.app.fileobservers.core.archive

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset
import java.util.Calendar
import java.util.TimeZone

/**
 * 轻量 ISO9660 / Joliet 读取器：支持列表预览与按条目抽取。
 * 优先使用 Joliet（Unicode 文件名），否则回退到 Primary Volume Descriptor。
 */
internal object Iso9660Archive {

    private const val SECTOR_SIZE = 2048
    private const val VD_START_SECTOR = 16
    private const val VD_TYPE_PRIMARY = 1
    private const val VD_TYPE_SUPPLEMENTARY = 2
    private const val VD_TYPE_TERMINATOR = 255
    private const val FLAG_DIRECTORY = 0x02

    data class Entry(
        val path: String,
        val name: String,
        val isDirectory: Boolean,
        val size: Long,
        val lastModified: Long,
        val extentLba: Long,
    )

    fun listChildren(isoFile: File, innerPath: String): List<ArchiveEntryInfo> {
        open(isoFile).use { reader ->
            val normalizedInner = innerPath.trim('/').let { if (it.isBlank()) "" else "$it/" }
            val children = linkedMapOf<String, ArchiveEntryInfo>()
            reader.listAll().forEach { entry ->
                val entryName = entry.path.trim('/')
                if (!entryName.startsWith(normalizedInner) || entryName == normalizedInner.trimEnd('/')) {
                    return@forEach
                }
                val remainder = if (normalizedInner.isEmpty()) {
                    entryName
                } else {
                    entryName.removePrefix(normalizedInner)
                }
                if (remainder.isEmpty()) return@forEach
                val childName = remainder.substringBefore('/').ifBlank { return@forEach }
                val childPath = normalizedInner + childName
                val isDirectory = remainder.contains('/') || entry.isDirectory
                val existing = children[childPath]
                if (existing == null || (!existing.isDirectory && isDirectory)) {
                    children[childPath] = ArchiveEntryInfo(
                        name = childName,
                        path = childPath,
                        size = if (isDirectory) 0L else entry.size,
                        lastModified = entry.lastModified,
                        isDirectory = isDirectory,
                    )
                }
            }
            return children.values.toList()
        }
    }

    /** 扁平列出镜像内全部条目（搜索用） */
    fun listAllEntries(isoFile: File): List<ArchiveEntryInfo> {
        open(isoFile).use { reader ->
            return reader.listAll().map { entry ->
                ArchiveEntryInfo(
                    name = entry.name,
                    path = entry.path,
                    size = if (entry.isDirectory) 0L else entry.size,
                    lastModified = entry.lastModified,
                    isDirectory = entry.isDirectory,
                )
            }
        }
    }

    fun extractAll(
        isoFile: File,
        outputDirectory: File,
        onProgress: (Int) -> Unit,
        shouldCancel: () -> Boolean,
    ) {
        open(isoFile).use { reader ->
            val entries = reader.listAll().filter { !it.isDirectory }
            val total = entries.size.coerceAtLeast(1)
            entries.forEachIndexed { index, entry ->
                if (shouldCancel()) throw IOException("任务已取消")
                val outFile = File(outputDirectory, entry.path)
                outFile.parentFile?.mkdirs()
                reader.extractEntry(entry, outFile)
                onProgress(((index + 1) * 100) / total)
            }
            onProgress(100)
        }
    }

    fun extractSingle(isoFile: File, entryPath: String, outputFile: File) {
        val normalized = entryPath.trim('/')
        open(isoFile).use { reader ->
            val entry = reader.listAll().find { it.path.trim('/') == normalized && !it.isDirectory }
                ?: throw IOException("压缩包中未找到: $normalized")
            outputFile.parentFile?.mkdirs()
            reader.extractEntry(entry, outputFile)
        }
    }

    private fun open(isoFile: File): Reader = Reader(isoFile)

    private class Reader(isoFile: File) : AutoCloseable {
        private val raf = RandomAccessFile(isoFile, "r")
        private val root: DirRecord
        private val utf16: Charset = Charset.forName("UTF-16BE")
        private val useJoliet: Boolean

        init {
            val volume = findVolumeDescriptor()
                ?: throw IOException("无效的 ISO 镜像：未找到卷描述符")
            root = volume.root
            useJoliet = volume.joliet
        }

        fun listAll(): List<Entry> {
            val result = ArrayList<Entry>()
            walk(root, parentPath = "", result = result, depth = 0)
            return result
        }

        fun extractEntry(entry: Entry, outputFile: File) {
            var left = entry.size
            raf.seek(entry.extentLba * SECTOR_SIZE)
            val buffer = ByteArray(64 * 1024)
            FileOutputStream(outputFile).use { fos ->
                while (left > 0) {
                    val toRead = minOf(buffer.size.toLong(), left).toInt()
                    val read = raf.read(buffer, 0, toRead)
                    if (read <= 0) break
                    fos.write(buffer, 0, read)
                    left -= read
                }
            }
            if (left > 0) {
                throw IOException("ISO 抽取不完整: ${entry.path}")
            }
        }

        private fun walk(dir: DirRecord, parentPath: String, result: MutableList<Entry>, depth: Int) {
            if (depth > 64) return
            val records = readDirectory(dir.extentLba, dir.dataLength)
            for (record in records) {
                if (record.isSelfOrParent) continue
                val name = record.fileName ?: continue
                val path = if (parentPath.isEmpty()) name else "$parentPath/$name"
                result += Entry(
                    path = path,
                    name = name,
                    isDirectory = record.isDirectory,
                    size = record.dataLength,
                    lastModified = record.lastModified,
                    extentLba = record.extentLba,
                )
                if (record.isDirectory) {
                    walk(record, path, result, depth + 1)
                }
            }
        }

        private data class VolumeInfo(val root: DirRecord, val joliet: Boolean)

        private fun findVolumeDescriptor(): VolumeInfo? {
            var primaryRoot: DirRecord? = null
            var jolietRoot: DirRecord? = null
            var sector = VD_START_SECTOR
            while (sector < VD_START_SECTOR + 32) {
                val sectorBytes = readSector(sector.toLong())
                val type = sectorBytes[0].toInt() and 0xFF
                if (type == VD_TYPE_TERMINATOR) break
                when (type) {
                    VD_TYPE_PRIMARY -> {
                        primaryRoot = parseRootFromVd(sectorBytes, joliet = false)
                    }
                    VD_TYPE_SUPPLEMENTARY -> {
                        // Joliet escape sequences at offset 88: %/@, %/C, %/E
                        val escape = sectorBytes.copyOfRange(88, 91)
                        val isJoliet = escape[0] == 0x25.toByte() &&
                            escape[1] == 0x2F.toByte() &&
                            (escape[2] == 0x40.toByte() ||
                                escape[2] == 0x43.toByte() ||
                                escape[2] == 0x45.toByte())
                        if (isJoliet) {
                            jolietRoot = parseRootFromVd(sectorBytes, joliet = true)
                        }
                    }
                }
                sector++
            }
            return when {
                jolietRoot != null -> VolumeInfo(jolietRoot, joliet = true)
                primaryRoot != null -> VolumeInfo(primaryRoot, joliet = false)
                else -> null
            }
        }

        private fun parseRootFromVd(vd: ByteArray, joliet: Boolean): DirRecord {
            val rootBytes = vd.copyOfRange(156, 190)
            return parseDirRecord(rootBytes, 0, joliet)
                ?: throw IOException("ISO 根目录记录无效")
        }

        private fun readDirectory(extentLba: Long, dataLength: Long): List<DirRecord> {
            val result = ArrayList<DirRecord>()
            var offset = 0L
            while (offset < dataLength) {
                val sectorIndex = extentLba + (offset / SECTOR_SIZE)
                val sectorOff = (offset % SECTOR_SIZE).toInt()
                val sectorData = readSector(sectorIndex)
                val len = sectorData[sectorOff].toInt() and 0xFF
                if (len == 0) {
                    val advance = SECTOR_SIZE - sectorOff
                    offset += advance
                    continue
                }
                if (sectorOff + len > SECTOR_SIZE) {
                    offset += len
                    continue
                }
                parseDirRecord(sectorData, sectorOff, useJoliet)?.let { result += it }
                offset += len
            }
            return result
        }

        private fun parseDirRecord(buf: ByteArray, offset: Int, joliet: Boolean): DirRecord? {
            if (offset >= buf.size) return null
            val length = buf[offset].toInt() and 0xFF
            if (length < 33 || offset + length > buf.size) return null

            val extentLba = readUInt32LE(buf, offset + 2).toLong() and 0xFFFFFFFFL
            val dataLength = readUInt32LE(buf, offset + 10).toLong() and 0xFFFFFFFFL
            val flags = buf[offset + 25].toInt() and 0xFF
            val nameLen = buf[offset + 32].toInt() and 0xFF
            if (offset + 33 + nameLen > buf.size) return null

            val nameBytes = buf.copyOfRange(offset + 33, offset + 33 + nameLen)
            val isSelfOrParent = nameLen == 1 &&
                (nameBytes[0] == 0.toByte() || nameBytes[0] == 1.toByte())
            val fileName = when {
                isSelfOrParent -> null
                joliet -> decodeJolietName(nameBytes)
                else -> decodeIsoName(nameBytes)
            }

            return DirRecord(
                extentLba = extentLba,
                dataLength = dataLength,
                isDirectory = (flags and FLAG_DIRECTORY) != 0,
                isSelfOrParent = isSelfOrParent,
                fileName = fileName,
                lastModified = parseIsoDate(buf, offset + 18),
            )
        }

        private fun decodeIsoName(bytes: ByteArray): String {
            var name = bytes.toString(Charsets.US_ASCII).trim()
            val semi = name.indexOf(';')
            if (semi >= 0) name = name.substring(0, semi)
            if (name.endsWith('.')) name = name.dropLast(1)
            return name
        }

        private fun decodeJolietName(bytes: ByteArray): String {
            val padded = if (bytes.size % 2 == 0) bytes else bytes + 0
            var name = String(padded, utf16).trim { it <= ' ' || it == '\u0000' }
            val semi = name.indexOf(';')
            if (semi >= 0) name = name.substring(0, semi)
            if (name.endsWith('.')) name = name.dropLast(1)
            return name
        }

        private fun parseIsoDate(buf: ByteArray, offset: Int): Long {
            if (offset + 7 > buf.size) return 0L
            val year = (buf[offset].toInt() and 0xFF) + 1900
            val month = buf[offset + 1].toInt() and 0xFF
            val day = buf[offset + 2].toInt() and 0xFF
            val hour = buf[offset + 3].toInt() and 0xFF
            val minute = buf[offset + 4].toInt() and 0xFF
            val second = buf[offset + 5].toInt() and 0xFF
            if (month !in 1..12 || day !in 1..31) return 0L
            return try {
                val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
                cal.clear()
                cal.set(year, month - 1, day, hour, minute, second)
                cal.timeInMillis
            } catch (_: Exception) {
                0L
            }
        }

        private fun readSector(lba: Long): ByteArray {
            val bytes = ByteArray(SECTOR_SIZE)
            raf.seek(lba * SECTOR_SIZE)
            val read = raf.read(bytes)
            if (read < SECTOR_SIZE) {
                throw IOException("读取 ISO 扇区失败: LBA=$lba")
            }
            return bytes
        }

        private fun readUInt32LE(buf: ByteArray, offset: Int): Int {
            return ByteBuffer.wrap(buf, offset, 4).order(ByteOrder.LITTLE_ENDIAN).int
        }

        override fun close() {
            raf.close()
        }
    }

    private data class DirRecord(
        val extentLba: Long,
        val dataLength: Long,
        val isDirectory: Boolean,
        val isSelfOrParent: Boolean,
        val fileName: String?,
        val lastModified: Long,
    )
}
