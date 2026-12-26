package zhiqiu.app.fileharbor.signature

/**
 * 零依赖的轻量 JSON 编解码器，仅用于签名核心的密钥库元数据持久化与 profile 解析。
 * 支持对象、数组、字符串、布尔、数字、null；不依赖 kotlinx.serialization，
 * 以便同一份 commonMain 源码可直接被 ohos/Kuikly 工程复用。
 */
object SignatureJson {

    fun encode(value: Any?): String = buildString { appendValue(value) }

    private fun StringBuilder.appendValue(value: Any?) {
        when (value) {
            null -> append("null")
            is Boolean -> append(if (value) "true" else "false")
            is Number -> append(value.toString())
            is String -> appendString(value)
            is Map<*, *> -> {
                append('{')
                var first = true
                for ((k, v) in value) {
                    if (!first) append(',')
                    first = false
                    appendString(k.toString())
                    append(':')
                    appendValue(v)
                }
                append('}')
            }
            is Iterable<*> -> {
                append('[')
                var first = true
                for (item in value) {
                    if (!first) append(',')
                    first = false
                    appendValue(item)
                }
                append(']')
            }
            else -> appendString(value.toString())
        }
    }

    private fun StringBuilder.appendString(s: String) {
        append('"')
        for (ch in s) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                else -> {
                    if (ch.code < 0x20) {
                        append("\\u")
                        append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        append(ch)
                    }
                }
            }
        }
        append('"')
    }

    fun parse(text: String): Any? {
        val parser = Parser(text)
        parser.skipWs()
        val result = parser.parseValue()
        parser.skipWs()
        return result
    }

    fun parseObject(text: String): Map<String, Any?> =
        parse(text) as? Map<String, Any?> ?: emptyMap()

    @Suppress("UNCHECKED_CAST")
    fun asString(value: Any?): String? = value as? String

    @Suppress("UNCHECKED_CAST")
    fun asMap(value: Any?): Map<String, Any?>? = value as? Map<String, Any?>

    @Suppress("UNCHECKED_CAST")
    fun asList(value: Any?): List<Any?>? = value as? List<Any?>

    private class Parser(private val s: String) {
        private var pos = 0

        fun skipWs() {
            while (pos < s.length && s[pos] in " \t\r\n") pos++
        }

        fun parseValue(): Any? {
            skipWs()
            if (pos >= s.length) return null
            return when (s[pos]) {
                '{' -> parseObject0()
                '[' -> parseArray0()
                '"' -> parseString()
                't' -> literal("true", true)
                'f' -> literal("false", false)
                'n' -> literal("null", null)
                else -> parseNumber()
            }
        }

        private fun literal(word: String, value: Any?): Any? {
            if (s.startsWith(word, pos)) {
                pos += word.length
                return value
            }
            throw IllegalArgumentException("Invalid JSON literal at $pos")
        }

        private fun parseObject0(): Map<String, Any?> {
            pos++ // '{'
            val result = LinkedHashMap<String, Any?>()
            skipWs()
            if (pos < s.length && s[pos] == '}') {
                pos++
                return result
            }
            while (pos < s.length) {
                skipWs()
                require(pos < s.length && s[pos] == '"') { "Expected string key at $pos" }
                val key = parseString()
                skipWs()
                require(pos < s.length && s[pos] == ':') { "Expected ':' at $pos" }
                pos++
                result[key] = parseValue()
                skipWs()
                if (pos < s.length && s[pos] == ',') {
                    pos++
                    continue
                }
                require(pos < s.length && s[pos] == '}') { "Expected '}' at $pos" }
                pos++
                return result
            }
            throw IllegalArgumentException("Unterminated JSON object")
        }

        private fun parseArray0(): List<Any?> {
            pos++ // '['
            val result = ArrayList<Any?>()
            skipWs()
            if (pos < s.length && s[pos] == ']') {
                pos++
                return result
            }
            while (pos < s.length) {
                result.add(parseValue())
                skipWs()
                if (pos < s.length && s[pos] == ',') {
                    pos++
                    continue
                }
                require(pos < s.length && s[pos] == ']') { "Expected ']' at $pos" }
                pos++
                return result
            }
            throw IllegalArgumentException("Unterminated JSON array")
        }

        private fun parseString(): String {
            require(pos < s.length && s[pos] == '"') { "Expected '\"' at $pos" }
            pos++
            val sb = StringBuilder()
            while (pos < s.length) {
                val c = s[pos++]
                if (c == '"') return sb.toString()
                if (c != '\\') {
                    sb.append(c)
                    continue
                }
                require(pos < s.length) { "Unterminated escape at $pos" }
                when (val esc = s[pos++]) {
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    '/' -> sb.append('/')
                    'b' -> sb.append('\b')
                    'f' -> sb.append(12.toChar())
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> {
                        require(pos + 4 <= s.length) { "Invalid unicode escape at $pos" }
                        val hex = s.substring(pos, pos + 4)
                        pos += 4
                        sb.append(hex.toInt(16).toChar())
                    }
                    else -> throw IllegalArgumentException("Invalid escape \\$esc at $pos")
                }
            }
            throw IllegalArgumentException("Unterminated JSON string")
        }

        private fun parseNumber(): Any? {
            val start = pos
            if (pos < s.length && s[pos] == '-') pos++
            while (pos < s.length && s[pos] in '0'..'9') pos++
            val isFloat = if (pos < s.length && s[pos] == '.') {
                pos++
                while (pos < s.length && s[pos] in '0'..'9') pos++
                true
            } else false
            if (pos < s.length && s[pos] in "eE") {
                pos++
                if (pos < s.length && s[pos] in "+-") pos++
                while (pos < s.length && s[pos] in '0'..'9') pos++
            }
            require(pos > start) { "Invalid JSON number at $start" }
            val token = s.substring(start, pos)
            return if (isFloat) token.toDoubleOrNull() else token.toLongOrNull() ?: token.toDoubleOrNull()
        }
    }
}
