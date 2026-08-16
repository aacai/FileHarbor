package zhiqiu.app.fileobservers.core.util

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class ElfFile(
    val header: ElfHeader,
    val sections: List<ElfSection>,
    val programs: List<ElfProgram>,
    val symbols: List<ElfSymbol>,
    val dynamicSymbols: List<ElfSymbol>,
    val neededLibraries: List<String>,
    val soname: String?
)

data class ElfHeader(
    val elfClass: Int,
    val endian: Int,
    val osAbi: Int,
    val type: Int,
    val machine: Int,
    val version: Int,
    val entry: Long,
    val phOffset: Long,
    val shOffset: Long,
    val flags: Int,
    val ehSize: Int,
    val phEntrySize: Int,
    val phCount: Int,
    val shEntrySize: Int,
    val shCount: Int,
    val shStrIndex: Int
) {
    val className: String get() = if (elfClass == 2) "64-bit" else "32-bit"
    val endianName: String get() = if (endian == 1) "Little Endian" else "Big Endian"
    val typeName: String get() = when (type) {
        0 -> "NONE"
        1 -> "REL"
        2 -> "EXEC"
        3 -> "DYN"
        4 -> "CORE"
        else -> "Unknown($type)"
    }
    val machineName: String get() = when (machine) {
        0x03 -> "x86"
        0x3E -> "x86-64"
        0x28 -> "ARM"
        0xB7 -> "AArch64"
        0x08 -> "MIPS"
        0xF3 -> "RISC-V"
        else -> "Unknown(0x${machine.toString(16)})"
    }
    val osAbiName: String get() = when (osAbi) {
        0 -> "System V"
        1 -> "HP-UX"
        2 -> "NetBSD"
        3 -> "Linux"
        64 -> "ARM EABI"
        97 -> "ARM AABI"
        else -> "Unknown($osAbi)"
    }
}

data class ElfSection(
    val name: String,
    val type: Int,
    val flags: Long,
    val address: Long,
    val offset: Long,
    val size: Long,
    val link: Int,
    val info: Int,
    val addralign: Long,
    val entSize: Long
) {
    val typeName: String get() = when (type) {
        0 -> "NULL"
        1 -> "PROGBITS"
        2 -> "SYMTAB"
        3 -> "STRTAB"
        4 -> "RELA"
        5 -> "HASH"
        6 -> "DYNAMIC"
        7 -> "NOTE"
        8 -> "NOBITS"
        9 -> "REL"
        10 -> "SHLIB"
        11 -> "DYNSYM"
        14 -> "INIT_ARRAY"
        15 -> "FINI_ARRAY"
        0x6ffffff6 -> "GNU_HASH"
        0x6ffffffd -> "VERDEF"
        0x6ffffffe -> "VERNEED"
        0x6fffffff -> "VERSYM"
        else -> "0x${type.toString(16)}"
    }
    val isSymbolTable: Boolean get() = type == 2 || type == 11
    val isDynamic: Boolean get() = type == 6
    val isStringTable: Boolean get() = type == 3
}

data class ElfProgram(
    val type: Int,
    val flags: Int,
    val offset: Long,
    val vaddr: Long,
    val paddr: Long,
    val fileSz: Long,
    val memSz: Long,
    val align: Long
) {
    val typeName: String get() = when (type) {
        0 -> "NULL"
        1 -> "LOAD"
        2 -> "DYNAMIC"
        3 -> "INTERP"
        4 -> "NOTE"
        6 -> "PHDR"
        7 -> "TLS"
        0x6474e550 -> "GNU_EH_FRAME"
        0x6474e551 -> "GNU_STACK"
        0x6474e552 -> "GNU_RELRO"
        else -> "0x${type.toString(16)}"
    }
    val flagsName: String get() = buildString {
        if (flags and 4 != 0) append('R')
        if (flags and 2 != 0) append('W')
        if (flags and 1 != 0) append('E')
    }
}

data class ElfSymbol(
    val name: String,
    val info: Int,
    val other: Int,
    val shndx: Int,
    val value: Long,
    val size: Long
) {
    val binding: Int get() = info shr 4
    val type: Int get() = info and 0xf
    val bindingName: String get() = when (binding) {
        0 -> "LOCAL"
        1 -> "GLOBAL"
        2 -> "WEAK"
        else -> "Unknown($binding)"
    }
    val typeName: String get() = when (type) {
        0 -> "NOTYPE"
        1 -> "OBJECT"
        2 -> "FUNC"
        3 -> "SECTION"
        4 -> "FILE"
        6 -> "TLS"
        10 -> "LOOS"
        else -> "0x${type.toString(16)}"
    }
    val isFunc: Boolean get() = type == 2
    val isObject: Boolean get() = type == 1
    val isGlobal: Boolean get() = binding == 1
    val isWeak: Boolean get() = binding == 2
    val isLocal: Boolean get() = binding == 0
    val isImported: Boolean get() = shndx == 0 && name.isNotEmpty()
    val isExported: Boolean get() = shndx != 0 && (binding == 1 || binding == 2) && name.isNotEmpty()
}

object ElfParser {

    fun parse(file: File): ElfFile {
        RandomAccessFile(file, "r").use { raf ->
            val magic = ByteArray(16)
            raf.readFully(magic)
            if (magic[0] != 0x7f.toByte() || magic[1] != 'E'.code.toByte() ||
                magic[2] != 'L'.code.toByte() || magic[3] != 'F'.code.toByte()
            ) {
                throw IllegalArgumentException("Not an ELF file")
            }

            val elfClass = magic[4].toInt() and 0xff
            val endian = magic[5].toInt() and 0xff
            val osAbi = magic[7].toInt() and 0xff
            val is64 = elfClass == 2
            val order = if (endian == 1) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN

            raf.seek(0)
            val headerBytes = ByteArray(if (is64) 64 else 52)
            raf.readFully(headerBytes)
            val hb = ByteBuffer.wrap(headerBytes).order(order)

            hb.position(16)
            val type = hb.short.toInt() and 0xffff
            val machine = hb.short.toInt() and 0xffff
            val version = hb.int

            val entry: Long
            val phOffset: Long
            val shOffset: Long

            if (is64) {
                entry = hb.long
                phOffset = hb.long
                shOffset = hb.long
            } else {
                entry = hb.int.toLong() and 0xffffffffL
                phOffset = hb.int.toLong() and 0xffffffffL
                shOffset = hb.int.toLong() and 0xffffffffL
            }

            val flags = hb.int

            val ehSize = hb.short.toInt() and 0xffff
            val phEntrySize = hb.short.toInt() and 0xffff
            val phCount = hb.short.toInt() and 0xffff
            val shEntrySize = hb.short.toInt() and 0xffff
            val shCount = hb.short.toInt() and 0xffff
            val shStrIndex = hb.short.toInt() and 0xffff

            val header = ElfHeader(
                elfClass = elfClass,
                endian = endian,
                osAbi = osAbi,
                type = type,
                machine = machine,
                version = version,
                entry = entry,
                phOffset = phOffset,
                shOffset = shOffset,
                flags = flags,
                ehSize = ehSize,
                phEntrySize = phEntrySize,
                phCount = phCount,
                shEntrySize = shEntrySize,
                shCount = shCount,
                shStrIndex = shStrIndex
            )

            val shStrTab = if (shStrIndex > 0 && shStrIndex < shCount) {
                readStringTable(raf, shOffset, shEntrySize, shStrIndex, is64, order)
            } else null

            val sections = readSections(raf, shOffset, shCount, shEntrySize, is64, order, shStrTab)
            val programs = readPrograms(raf, phOffset, phCount, phEntrySize, is64, order)

            val strTabSections = sections.filter { it.type == 3 }
            val strTabMap = mutableMapOf<Int, ByteArray>()
            for (sec in strTabSections) {
                if (sec.size > 0 && sec.offset > 0) {
                    raf.seek(sec.offset)
                    val data = ByteArray(sec.size.toInt())
                    raf.readFully(data)
                    strTabMap[sections.indexOf(sec)] = data
                }
            }

            val symTabSymbols = mutableListOf<ElfSymbol>()
            val dynSymSymbols = mutableListOf<ElfSymbol>()
            for ((index, sec) in sections.withIndex()) {
                if (!sec.isSymbolTable || sec.size == 0L) continue
                val strData = strTabMap[sec.link]
                if (strData == null) continue
                val syms = readSymbols(raf, sec, is64, order, strData)
                if (sec.type == 11) {
                    dynSymSymbols.addAll(syms)
                } else {
                    symTabSymbols.addAll(syms)
                }
            }

            val neededLibraries = mutableListOf<String>()
            var soname: String? = null
            for (sec in sections) {
                if (!sec.isDynamic || sec.size == 0L) continue
                val dynStrSec = sections.getOrNull(sec.link) ?: continue
                if (!dynStrSec.isStringTable || dynStrSec.size == 0L) continue
                raf.seek(dynStrSec.offset)
                val dynStrData = ByteArray(dynStrSec.size.toInt())
                raf.readFully(dynStrData)

                raf.seek(sec.offset)
                val dynEntries = (sec.size / (if (is64) 16L else 8L)).toInt()
                for (i in 0 until dynEntries) {
                    val tag: Long
                    val value: Long
                    if (is64) {
                        tag = raf.readLong(order)
                        value = raf.readLong(order)
                    } else {
                        tag = raf.readInt(order).toLong() and 0xffffffffL
                        value = raf.readInt(order).toLong() and 0xffffffffL
                    }
                    if (tag == 1L) {
                        neededLibraries.add(readString(dynStrData, value.toInt()))
                    } else if (tag == 14L) {
                        soname = readString(dynStrData, value.toInt())
                    } else if (tag == 0L) {
                        break
                    }
                }
            }

            val allSymbols = if (dynSymSymbols.isNotEmpty()) dynSymSymbols else symTabSymbols

            return ElfFile(
                header = header,
                sections = sections,
                programs = programs,
                symbols = symTabSymbols,
                dynamicSymbols = dynSymSymbols,
                neededLibraries = neededLibraries,
                soname = soname
            )
        }
    }

    private fun readStringTable(
        raf: RandomAccessFile,
        shOffset: Long,
        shEntrySize: Int,
        shStrIndex: Int,
        is64: Boolean,
        order: ByteOrder
    ): ByteArray {
        val offset = shOffset + shStrIndex.toLong() * shEntrySize
        raf.seek(offset + (if (is64) 24 else 16))
        val strOffset = if (is64) raf.readLong(order) else raf.readInt(order).toLong() and 0xffffffffL
        val strSize = if (is64) raf.readLong(order) else raf.readInt(order).toLong() and 0xffffffffL
        raf.seek(strOffset)
        val data = ByteArray(strSize.toInt())
        raf.readFully(data)
        return data
    }

    private fun readSections(
        raf: RandomAccessFile,
        shOffset: Long,
        shCount: Int,
        shEntrySize: Int,
        is64: Boolean,
        order: ByteOrder,
        shStrTab: ByteArray?
    ): List<ElfSection> {
        if (shCount == 0 || shOffset == 0L) return emptyList()
        val sections = mutableListOf<ElfSection>()
        for (i in 0 until shCount) {
            raf.seek(shOffset + i.toLong() * shEntrySize)
            val nameIdx = raf.readInt(order)
            val type = raf.readInt(order)
            val flags: Long
            val address: Long
            val offset: Long
            val size: Long
            if (is64) {
                flags = raf.readLong(order)
                address = raf.readLong(order)
                offset = raf.readLong(order)
                size = raf.readLong(order)
            } else {
                flags = raf.readInt(order).toLong() and 0xffffffffL
                address = raf.readInt(order).toLong() and 0xffffffffL
                offset = raf.readInt(order).toLong() and 0xffffffffL
                size = raf.readInt(order).toLong() and 0xffffffffL
            }
            val link = raf.readInt(order)
            val info = raf.readInt(order)
            val addralign: Long
            val entSize: Long
            if (is64) {
                addralign = raf.readLong(order)
                entSize = raf.readLong(order)
            } else {
                addralign = raf.readInt(order).toLong() and 0xffffffffL
                entSize = raf.readInt(order).toLong() and 0xffffffffL
            }
            val name = shStrTab?.let { readString(it, nameIdx) } ?: ""
            sections.add(ElfSection(name, type, flags, address, offset, size, link, info, addralign, entSize))
        }
        return sections
    }

    private fun readPrograms(
        raf: RandomAccessFile,
        phOffset: Long,
        phCount: Int,
        phEntrySize: Int,
        is64: Boolean,
        order: ByteOrder
    ): List<ElfProgram> {
        if (phCount == 0 || phOffset == 0L) return emptyList()
        val programs = mutableListOf<ElfProgram>()
        for (i in 0 until phCount) {
            raf.seek(phOffset + i.toLong() * phEntrySize)
            val type: Int
            val flags: Int
            val offset: Long
            val vaddr: Long
            val paddr: Long
            val fileSz: Long
            val memSz: Long
            val align: Long
            if (is64) {
                type = raf.readInt(order)
                flags = raf.readInt(order)
                offset = raf.readLong(order)
                vaddr = raf.readLong(order)
                paddr = raf.readLong(order)
                fileSz = raf.readLong(order)
                memSz = raf.readLong(order)
                align = raf.readLong(order)
            } else {
                type = raf.readInt(order)
                offset = raf.readInt(order).toLong() and 0xffffffffL
                vaddr = raf.readInt(order).toLong() and 0xffffffffL
                paddr = raf.readInt(order).toLong() and 0xffffffffL
                fileSz = raf.readInt(order).toLong() and 0xffffffffL
                memSz = raf.readInt(order).toLong() and 0xffffffffL
                flags = raf.readInt(order)
                align = raf.readInt(order).toLong() and 0xffffffffL
            }
            programs.add(ElfProgram(type, flags, offset, vaddr, paddr, fileSz, memSz, align))
        }
        return programs
    }

    private fun readSymbols(
        raf: RandomAccessFile,
        section: ElfSection,
        is64: Boolean,
        order: ByteOrder,
        strData: ByteArray
    ): List<ElfSymbol> {
        val symSize = if (is64) 24L else 16L
        val count = (section.size / symSize).toInt()
        if (count == 0) return emptyList()
        raf.seek(section.offset)
        val symbols = mutableListOf<ElfSymbol>()
        for (i in 0 until count) {
            if (is64) {
                val nameIdx = raf.readInt(order)
                val info = raf.readByteOrdered().toInt() and 0xff
                val other = raf.readByteOrdered().toInt() and 0xff
                val shndx = raf.readShort(order).toInt() and 0xffff
                val value = raf.readLong(order)
                val size = raf.readLong(order)
                val name = readString(strData, nameIdx)
                symbols.add(ElfSymbol(name, info, other, shndx, value, size))
            } else {
                val nameIdx = raf.readInt(order)
                val value = raf.readInt(order).toLong() and 0xffffffffL
                val size = raf.readInt(order).toLong() and 0xffffffffL
                val info = raf.readByteOrdered().toInt() and 0xff
                val other = raf.readByteOrdered().toInt() and 0xff
                val shndx = raf.readShort(order).toInt() and 0xffff
                val name = readString(strData, nameIdx)
                symbols.add(ElfSymbol(name, info, other, shndx, value, size))
            }
        }
        return symbols
    }

    private fun readString(data: ByteArray, offset: Int): String {
        if (offset < 0 || offset >= data.size) return ""
        val end = indexOf(data, offset, 0)
        return if (end > offset) String(data, offset, end - offset, Charsets.UTF_8) else ""
    }

    private fun indexOf(data: ByteArray, from: Int, value: Int): Int {
        for (i in from until data.size) {
            if (data[i].toInt() and 0xff == value) return i
        }
        return data.size
    }

    private fun RandomAccessFile.readInt(order: ByteOrder): Int {
        val buf = ByteArray(4)
        readFully(buf)
        return ByteBuffer.wrap(buf).order(order).int
    }

    private fun RandomAccessFile.readShort(order: ByteOrder): Short {
        val buf = ByteArray(2)
        readFully(buf)
        return ByteBuffer.wrap(buf).order(order).short
    }

    private fun RandomAccessFile.readLong(order: ByteOrder): Long {
        val buf = ByteArray(8)
        readFully(buf)
        return ByteBuffer.wrap(buf).order(order).long
    }

    private fun RandomAccessFile.readByteOrdered(): Byte {
        val buf = ByteArray(1)
        readFully(buf)
        return buf[0]
    }
}
