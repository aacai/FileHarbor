package zhiqiu.app.fileharbor.core.util

internal object AndroidFrameworkXmlSchema {
    const val NAMESPACE = "http://schemas.android.com/apk/res/android"

    data class Attribute(val id: Int, val formats: Set<String>, val symbols: Map<String, Int>) {
        fun literal(name: String, raw: String, field: String): Pair<Int, Int>? {
            val value = raw.trim()
            if ("flag" in formats) {
                val tokens = value.split('|').map(String::trim)
                val allowedMask = symbols.values.fold(0, Int::or)
                var usedState = false
                var usedAdjustment = false
                val mask = tokens.fold(0) { current, token ->
                    val bits = symbols[token] ?: AndroidRecompileGuard.integer(token)?.takeIf {
                        it and allowedMask.inv() == 0
                    } ?: error("$field: 不支持「$token」。可用值：${symbols.keys.joinToString("、")}")
                    if (name == "windowSoftInputMode") {
                        val hasState = token.startsWith("state") || bits and 0xf != 0
                        val hasAdjustment = token.startsWith("adjust") || bits and 0xf0 != 0
                        check(!(usedState && hasState) && !(usedAdjustment && hasAdjustment)) {
                            "$field: 最多允许一个 state… 和一个 adjust… 值"
                        }
                        usedState = usedState || hasState
                        usedAdjustment = usedAdjustment || hasAdjustment
                    }
                    current or bits
                }
                if (name == "windowSoftInputMode") {
                    check(mask and 0x0f in 0..5 && mask and 0xf0 in setOf(0, 0x10, 0x20, 0x30)) {
                        "$field: 键盘状态或布局调整标志无效"
                    }
                }
                return 0x11 to mask
            }

            symbols[value]?.let { return 0x10 to it }
            val candidates = buildList {
                if ("color" in formats && value.startsWith('#')) {
                    val colorType = when (value.length - 1) {
                        3 -> 0x1f
                        4 -> 0x1e
                        6 -> 0x1d
                        8 -> 0x1c
                        else -> null
                    }
                    if (colorType != null) add(colorType)
                }
                if ("boolean" in formats) add(AndroidRecompileGuard.BOOLEAN)
                if ("dimension" in formats) add(0x05)
                if ("fraction" in formats) add(0x06)
                if ("integer" in formats) add(if (value.startsWith("0x", true)) 0x11 else 0x10)
                if ("float" in formats) add(0x04)
            }
            for (type in candidates) {
                runCatching { AndroidRecompileGuard.primitive(type, value, field) }.getOrNull()?.let {
                    return type to it
                }
            }
            if ("enum" in formats) {
                val integer = AndroidRecompileGuard.integer(value)
                if (integer != null && integer in symbols.values) return 0x10 to integer
            }
            if ("string" in formats || formats.isEmpty()) return null
            val expected = if (symbols.isNotEmpty()) symbols.keys.joinToString("、") else formats.joinToString("、")
            error("$field: 值「$raw」无效。可用类型或取值：$expected")
        }
    }

    private data class Index(val attributes: Map<String, Attribute>, val ids: Map<String, Int>)
    private val index by lazy {
        val attributes = mutableMapOf<String, Attribute>()
        val ids = mutableMapOf<String, Int>()
        for (block in androidFrameworkXmlData) {
            for (row in block.lineSequence()) {
                val columns = row.split('\t')
                val type = columns[0]
                val name = columns[1]
                val id = parseInt(columns[2])
                ids["$type/$name"] = id
                if (type != "attr") continue
                val formats = columns.getOrNull(3)?.split('|')?.toSet().orEmpty()
                val symbols = columns.getOrNull(4)?.split('|')?.associate {
                    it.substringBefore('=') to parseInt(it.substringAfter('='))
                }.orEmpty()
                attributes[name] = Attribute(id, formats, symbols)
            }
        }
        Index(attributes, ids)
    }

    fun attribute(namespace: String?, name: String): Attribute? =
        if (namespace == NAMESPACE) index.attributes[name] else null

    fun resourceId(type: String, name: String): Int? = index.ids["$type/$name"]

    private fun parseInt(value: String): Int =
        checkNotNull(AndroidRecompileGuard.integer(value)) { "无法解析框架资源常量：$value" }
}
