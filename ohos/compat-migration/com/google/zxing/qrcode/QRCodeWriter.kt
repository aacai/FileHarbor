package com.google.zxing.qrcode

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlin.math.max

/**
 * 鸿蒙侧 QRCodeWriter：纯 Kotlin 二维码编码（字节模式，版本 1~20，支持 L/M/Q/H 纠错）。
 * 实现标准 ISO/IEC 18004 编码流程：数据编码 → 分块 + Reed-Solomon → 交织 → 矩阵排布 → 掩码 → 格式/版本信息。
 */
class QRCodeWriter {
    fun encode(
        content: String,
        format: BarcodeFormat,
        width: Int,
        height: Int,
        hints: Map<EncodeHintType, Any>? = null,
    ): BitMatrix {
        require(format == BarcodeFormat.QR_CODE) { "Only QR_CODE supported" }
        val ecLevel = hints?.get(EncodeHintType.ERROR_CORRECTION) as? ErrorCorrectionLevel
            ?: ErrorCorrectionLevel.M
        val margin = (hints?.get(EncodeHintType.MARGIN) as? Int) ?: 4
        val data = content.encodeToByteArray()

        val ecOrdinal = when (ecLevel) {
            ErrorCorrectionLevel.L -> 0
            ErrorCorrectionLevel.M -> 1
            ErrorCorrectionLevel.Q -> 2
            ErrorCorrectionLevel.H -> 3
        }
        // 每个版本每个纠错等级的 (总码字数, 纠错码字数, 块数)
        val version = (1..20).firstOrNull { v ->
            val cap = dataCapacity(v, ecOrdinal)
            data.size <= cap
        } ?: throw IllegalArgumentException("Data too large for QR version 1..20")

        val (totalCodewords, ecPerBlock, blockCount) = ecParams(version, ecOrdinal)
        val shortBlockLen = totalCodewords / blockCount
        val numShortBlocks = blockCount - (totalCodewords % blockCount)
        val dataCodewords = totalCodewords - ecPerBlock * blockCount

        // 1. 字节模式编码
        val bits = BitBuffer()
        bits.put(4, 4) // 字节模式
        bits.put(data.size, charCountBits(version))
        for (b in data) bits.put(b.toInt() and 0xFF, 8)
        val capacityBits = dataCodewords * 8
        bits.put(0, minOf(4, capacityBits - bits.size))
        while (bits.size % 8 != 0) bits.put(0, 1)
        val dataBytes = ByteArray(capacityBits / 8)
        var pad: Byte = 0xEC.toByte()
        for (i in dataBytes.indices) {
            dataBytes[i] = if (i < bits.size / 8) bits.bytes[i]
            else { pad.also { pad = if (pad == 0xEC.toByte()) 0x11.toByte() else 0xEC.toByte() } }
        }

        // 2. 分块 + Reed-Solomon
        val dataBlocks = mutableListOf<ByteArray>()
        val ecBlocks = mutableListOf<ByteArray>()
        var offset = 0
        for (b in 0 until blockCount) {
            val len = shortBlockLen - ecPerBlock + (if (b < numShortBlocks) 0 else 1)
            val block = dataBytes.copyOfRange(offset, offset + len)
            offset += len
            dataBlocks.add(block)
            ecBlocks.add(reedSolomon(block, ecPerBlock))
        }

        // 3. 交织
        val codewords = mutableListOf<Byte>()
        val maxDataLen = dataBlocks.maxOf { it.size }
        for (i in 0 until maxDataLen) {
            for (b in dataBlocks.indices) if (i < dataBlocks[b].size) codewords.add(dataBlocks[b][i])
        }
        for (i in 0 until ecPerBlock) {
            for (b in ecBlocks.indices) codewords.add(ecBlocks[b][i])
        }

        val modules = buildMatrix(version, codewords, ecOrdinal)
        val size = version * 4 + 17
        val out = BitMatrix(max(width, size + margin * 2), max(height, size + margin * 2))
        val scaleW = out.width.toFloat() / (size + margin * 2)
        val scaleH = out.height.toFloat() / (size + margin * 2)
        for (y in 0 until out.height) {
            for (x in 0 until out.width) {
                val mx = (x / scaleW).toInt() - margin
                val my = (y / scaleH).toInt() - margin
                if (mx in 0 until size && my in 0 until size && modules[my][mx]) out.set(x, y)
            }
        }
        return out
    }

    private class BitBuffer {
        val bytes = ByteArray(4096)
        var size = 0
        fun put(value: Int, len: Int) {
            repeat(len) { bit ->
                val idx = size / 8
                if (idx < bytes.size) {
                    val shift = 7 - (size % 8)
                    if ((value shr (len - 1 - bit)) and 1 != 0) bytes[idx] = (bytes[idx].toInt() or (1 shl shift)).toByte()
                }
                size++
            }
        }
    }

    private fun charCountBits(v: Int): Int = if (v < 10) 8 else 16

    private fun dataCapacity(v: Int, ec: Int): Int {
        val (total, ecPer, blocks) = ecParams(v, ec)
        return total - ecPer * blocks - 2
    }

    /** 返回 (总码字数, 每块纠错码字数, 块数)，取各版本 L/M/Q/H。 */
    private fun ecParams(v: Int, ec: Int): Triple<Int, Int, Int> {
        val table = arrayOf(
            intArrayOf(26,20,18,14), intArrayOf(44,34,28,20), intArrayOf(70,55,44,34),
            intArrayOf(100,80,64,46), intArrayOf(134,108,86,60), intArrayOf(172,136,108,76),
            intArrayOf(196,156,124,88), intArrayOf(242,194,154,110), intArrayOf(292,232,182,132),
            intArrayOf(346,274,216,154), intArrayOf(404,322,254,180), intArrayOf(466,370,290,206),
            intArrayOf(532,428,334,244), intArrayOf(581,461,365,261), intArrayOf(655,523,415,295),
            intArrayOf(733,589,453,325), intArrayOf(815,647,507,367), intArrayOf(901,721,563,397),
            intArrayOf(991,795,627,445), intArrayOf(1085,861,669,485),
        )
        val ecCodewords = arrayOf(
            intArrayOf(7,10,13,17), intArrayOf(10,16,22,28), intArrayOf(15,26,18,22),
            intArrayOf(20,18,26,16), intArrayOf(26,24,18,22), intArrayOf(18,16,24,28),
            intArrayOf(20,18,30,24), intArrayOf(24,22,18,30), intArrayOf(30,22,28,24),
            intArrayOf(18,26,28,28), intArrayOf(20,30,24,28), intArrayOf(24,22,30,24),
            intArrayOf(26,22,24,28), intArrayOf(30,24,20,30), intArrayOf(22,24,30,24),
            intArrayOf(24,28,28,30), intArrayOf(28,30,24,30), intArrayOf(30,24,30,30),
            intArrayOf(28,28,30,30), intArrayOf(28,30,30,30),
        )
        val blocks = arrayOf(
            intArrayOf(1,1,1,1), intArrayOf(1,1,1,1), intArrayOf(1,1,2,2),
            intArrayOf(1,2,2,4), intArrayOf(1,2,4,4), intArrayOf(2,4,4,4),
            intArrayOf(2,4,6,5), intArrayOf(2,6,6,6), intArrayOf(2,6,8,8),
            intArrayOf(2,8,8,11), intArrayOf(4,8,8,11), intArrayOf(4,10,11,11),
            intArrayOf(4,12,16,16), intArrayOf(6,16,12,18), intArrayOf(6,17,16,19),
            intArrayOf(6,18,19,21), intArrayOf(7,21,18,25), intArrayOf(8,23,22,25),
            intArrayOf(9,25,22,25), intArrayOf(9,27,27,25),
        )
        val i = v - 1
        return Triple(table[i][ec], ecCodewords[i][ec], blocks[i][ec])
    }

    private fun reedSolomon(data: ByteArray, ecLen: Int): ByteArray {
        val gen = ByteArray(ecLen)
        gen[ecLen - 1] = 1
        var root = 1
        for (i in 0 until ecLen) {
            var j = ecLen - 1
            while (j > 0) {
                gen[j] = (gen[j].toInt() xor gfMul(gen[j - 1].toInt(), root)).toByte()
                j--
            }
            gen[0] = gfMul(gen[0].toInt(), root).toByte()
            root = gfMul(root, 2)
        }
        val res = ByteArray(ecLen)
        for (b in data) {
            val factor = b.toInt() xor (res[0].toInt() and 0xFF)
            for (i in 0 until ecLen - 1) res[i] = res[i + 1]
            res[ecLen - 1] = 0
            if (factor != 0) for (i in 0 until ecLen) {
                res[i] = (res[i].toInt() xor gfMul(gen[i].toInt(), factor)).toByte()
            }
        }
        return res
    }

    private fun gfMul(a: Int, b: Int): Int {
        var x = a and 0xFF
        var y = b and 0xFF
        var z = 0
        repeat(8) {
            if (y and 1 != 0) z = z xor x
            val hi = x and 0x80
            x = (x shl 1) and 0xFF
            if (hi != 0) x = x xor 0x1D
            y = y ushr 1
        }
        return z and 0xFF
    }

    private fun buildMatrix(version: Int, codewords: List<Byte>, ec: Int): Array<BooleanArray> {
        val size = version * 4 + 17
        val m = Array(size) { BooleanArray(size) }
        val setFunc = BooleanArray(size * size)
        fun setModule(x: Int, y: Int, v: Boolean) {
            if (x in 0 until size && y in 0 until size) { m[y][x] = v; setFunc[y * size + x] = true }
        }
        fun drawFinder(cx: Int, cy: Int) {
            for (dy in -4..4) for (dx in -4..4) {
                val d = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                setModule(cx + dx, cy + dy, d != 2 && d != 4)
            }
        }
        drawFinder(3, 3); drawFinder(size - 4, 3); drawFinder(3, size - 4)
        // timing
        for (i in 8 until size - 8) {
            setModule(i, 6, i % 2 == 0)
            setModule(6, i, i % 2 == 0)
        }
        // alignment patterns
        val align = alignmentPositions(version)
        for (ay in align) for (ax in align) {
            if ((ax == 6 && ay == 6) || (ax == 6 && ay == size - 7) || (ax == size - 7 && ay == 6)) continue
            for (dy in -2..2) for (dx in -2..2) {
                val d = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                setModule(ax + dx, ay + dy, d != 1)
            }
        }
        // dark module + format reserved
        setModule(8, size - 8, true)
        for (i in 0..8) { if (i != 6) { setModule(8, i, false); setModule(i, 8, false) } }
        for (i in 0..7) { setModule(size - 1 - i, 8, false); setModule(8, size - 1 - i, false) }
        // version info
        if (version >= 7) drawVersion(m, setFunc, version, size)

        // data placement (zig-zag)
        var bitIdx = 0
        val totalBits = codewords.size * 8
        var up = true
        for (right in size - 1 downTo 1 step 2) {
            val col = if (right == 6) 5 else right
            for (i in 0 until size) {
                val y = if (up) size - 1 - i else i
                for (j in 0..1) {
                    val x = col - j
                    if (!setFunc[y * size + x]) {
                        val bit = if (bitIdx < totalBits) {
                            (codewords[bitIdx / 8].toInt() shr (7 - (bitIdx % 8))) and 1
                        } else 0
                        m[y][x] = bit != 0
                        bitIdx++
                    }
                }
            }
            up = !up
        }

        // choose best mask
        var bestMask = 0
        var bestScore = Int.MAX_VALUE
        for (mask in 0..7) {
            val test = m.map { it.copyOf() }.toTypedArray()
            applyMask(test, setFunc, mask, size)
            drawFormat(test, ec, mask, size)
            val score = penalty(test, size)
            if (score < bestScore) { bestScore = score; bestMask = mask }
        }
        applyMask(m, setFunc, bestMask, size)
        drawFormat(m, ec, bestMask, size)
        return m
    }

    private fun alignmentPositions(version: Int): List<Int> {
        val count = version / 7 + 2
        val size = version * 4 + 17
        if (count == 2) return listOf(6, size - 7)
        val step = ((size - 13) / (count - 1) + 1) / 2 * 2
        val pos = mutableListOf(6)
        var p = size - 7
        while (pos.size < count - 1) { pos.add(p); p -= step }
        pos.add(6)
        return pos.reversed()
    }

    private fun applyMask(m: Array<BooleanArray>, setFunc: BooleanArray, mask: Int, size: Int) {
        for (y in 0 until size) for (x in 0 until size) {
            if (setFunc[y * size + x]) continue
            val invert = when (mask) {
                0 -> (x + y) % 2 == 0
                1 -> y % 2 == 0
                2 -> x % 3 == 0
                3 -> (x + y) % 3 == 0
                4 -> (x / 3 + y / 2) % 2 == 0
                5 -> (x * y) % 2 + (x * y) % 3 == 0
                6 -> ((x * y) % 2 + (x * y) % 3) % 2 == 0
                7 -> ((x + y) % 2 + (x * y) % 3) % 2 == 0
                else -> false
            }
            if (invert) m[y][x] = !m[y][x]
        }
    }

    private fun drawFormat(m: Array<BooleanArray>, ec: Int, mask: Int, size: Int) {
        val ecBits = when (ec) { 0 -> 1; 1 -> 0; 2 -> 3; else -> 2 }
        var data = (ecBits shl 3) or mask
        var rem = data
        repeat(10) { rem = (rem shl 1) xor (if ((rem shr 9) and 1 != 0) 0x537 else 0) }
        val bits = ((data shl 10) or rem) xor 0x5412
        for (i in 0..5) m[8][i] = (bits shr i) and 1 != 0
        m[8][7] = (bits shr 6) and 1 != 0
        m[8][8] = (bits shr 7) and 1 != 0
        m[7][8] = (bits shr 8) and 1 != 0
        for (i in 9..14) m[14 - i][8] = (bits shr i) and 1 != 0
        for (i in 0..7) m[size - 1 - i][8] = (bits shr i) and 1 != 0
        for (i in 8..14) m[8][size - 15 + i] = (bits shr i) and 1 != 0
        m[size - 8][8] = true
    }

    private fun drawVersion(m: Array<BooleanArray>, setFunc: BooleanArray, version: Int, size: Int) {
        var rem = version
        repeat(12) { rem = (rem shl 1) xor (if ((rem shr 11) and 1 != 0) 0x1F25 else 0) }
        val bits = (version shl 12) or rem
        for (i in 0..17) {
            val bit = (bits shr i) and 1 != 0
            val a = size - 11 + i % 3
            val b = i / 3
            m[b][a] = bit; setFunc[b * size + a] = true
            m[a][b] = bit; setFunc[a * size + b] = true
        }
    }

    private fun penalty(m: Array<BooleanArray>, size: Int): Int {
        var score = 0
        for (y in 0 until size) {
            var run = 1
            for (x in 1 until size) {
                if (m[y][x] == m[y][x - 1]) run++ else { if (run >= 5) score += 3 + (run - 5); run = 1 }
            }
            if (run >= 5) score += 3 + (run - 5)
        }
        for (x in 0 until size) {
            var run = 1
            for (y in 1 until size) {
                if (m[y][x] == m[y - 1][x]) run++ else { if (run >= 5) score += 3 + (run - 5); run = 1 }
            }
            if (run >= 5) score += 3 + (run - 5)
        }
        return score
    }
}
