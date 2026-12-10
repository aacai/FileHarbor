package zhiqiu.app.fileharbor.core.util

import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.math.roundToLong

internal object AndroidRecompileGuard {
    const val STRING = 3
    const val BOOLEAN = 0x12
    private val dimensionUnits = listOf("px", "dp", "sp", "pt", "in", "mm")
    private val numberWithUnit = Regex("""([+-]?(?:\d+(?:\.\d*)?|\.\d+)(?:[eE][+-]?\d+)?)(px|dp|dip|sp|pt|in|mm|%p|%)""")

    fun primitive(type: Int, value: String, field: String): Int {
        val text = value.trim()
        fun invalid(): Nothing = error("$field: 值「$value」与 Android 类型 0x${type.toString(16)} 不匹配")
        return when (type) {
            BOOLEAN -> when (text.lowercase()) {
                "true" -> -1
                "false" -> 0
                else -> invalid()
            }
            0x04 -> text.toFloatOrNull()?.takeIf { it.isFinite() }?.toRawBits() ?: invalid()
            0x05, 0x06 -> {
                val match = numberWithUnit.matchEntire(text) ?: invalid()
                val unit = match.groupValues[2].let { if (it == "dip") "dp" else it }
                val scale = if (type == 0x06) 100 else 1
                val unitIndex = if (type == 0x06) listOf("%", "%p").indexOf(unit) else dimensionUnits.indexOf(unit)
                if (unitIndex < 0) invalid()
                val amount = (match.groupValues[1].toDoubleOrNull() ?: invalid()) / scale
                if (!amount.isFinite() || amount < -8388608 || amount > 8388607) invalid()
                val factors = listOf(1L, 128L, 32768L, 8388608L)
                val radix = if (amount % 1 == 0.0) 0 else factors.indexOfLast {
                    (amount * it).roundToLong() in -8388608L..8388607L
                }
                if (radix < 0) invalid()
                ((amount * factors[radix]).roundToLong().toInt() shl 8) or (radix shl 4) or unitIndex
            }
            0x10, 0x11 -> integer(text) ?: AndroidResourceDecoder.parseFlagValue(field.substringAfterLast(":"), text)
                ?: invalid()
            in 0x1c..0x1f -> color(type, text) ?: invalid()
            else -> invalid()
        }
    }

    fun renderPrimitive(type: Int, data: Int): String? = when (type) {
        BOOLEAN -> (data != 0).toString()
        0x04 -> Float.fromBits(data).toString()
        0x05, 0x06 -> {
            val radix = (data ushr 4) and 3
            val unit = data and 0xf
            val suffix = if (type == 0x05) dimensionUnits.getOrNull(unit) else listOf("%", "%p").getOrNull(unit)
            suffix?.let {
                val value = (data shr 8) / listOf(1.0, 128.0, 32768.0, 8388608.0)[radix]
                val scaled = if (type == 0x06) value * 100 else value
                java.math.BigDecimal.valueOf(scaled).stripTrailingZeros().toPlainString() + it
            }
        }
        0x1c -> "#${data.toUInt().toString(16).padStart(8, '0')}"
        0x1d -> "#${(data and 0xffffff).toString(16).padStart(6, '0')}"
        0x1e, 0x1f -> "#" + (if (type == 0x1e) 3 downTo 0 else 2 downTo 0).joinToString("") {
            ((data ushr (8 * it)) and 0xf).toString(16)
        }
        else -> null
    }

    fun integer(text: String): Int? =
        if (text.startsWith("0x", ignoreCase = true)) text.drop(2).toUIntOrNull(16)?.toInt()
        else text.toIntOrNull()

    private fun color(type: Int, text: String): Int? {
        if (!text.startsWith("#")) return null
        val digits = text.drop(1)
        val expanded = when (digits.length) {
            3, 4 -> digits.map { "$it$it" }.joinToString("")
            6, 8 -> digits
            else -> return null
        }
        val value = expanded.toUIntOrNull(16)?.toInt() ?: return null
        val argb = if (expanded.length == 6) value or 0xff000000.toInt() else value
        if (type in setOf(0x1d, 0x1f) && argb ushr 24 != 0xff) return null
        // Short color types still carry expanded 8-bit channels in Res_value.
        if (type >= 0x1e && (0..3).any { ((argb ushr (it * 8)) and 0xff) % 17 != 0 }) return null
        return argb
    }

    fun replaceFile(temporary: Path, destination: Path) {
        try {
            Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING)
        }
    }

    fun requireSmaliClass(expected: String, actual: Set<String>) {
        check(actual == setOf(expected)) {
            "Smali 类声明必须是 $expected，汇编结果：${actual.joinToString().ifEmpty { "无类" }}"
        }
    }
}
