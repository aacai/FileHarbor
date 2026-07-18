package zhiqiu.app.fileobservers.core.util

import java.io.InputStream

/**
 * 基于 Boyer‑Moore‑Horspool（坏字符跳转）的子串匹配器集合。
 *
 * - [SubstringMatcher]：面向文件名等 [CharSequence] 的匹配（支持大小写不敏感）。
 * - [ByteSubstringMatcher]：面向文件内容（UTF‑8 字节流）的匹配，配合 [InputStream.streamContains]
 *   实现跨缓冲边界的流式匹配，绝不整文件读入内存。
 *
 * 选型理由：Boyer‑Moore‑Horspool 是公认的高效子串算法，query 仅预处理一次（坏字符跳表），
 * 平均跳过大量字符，优于逐次 [String.contains]。
 */

/** 文件名匹配（CharSequence）。 */
class SubstringMatcher(needle: String, private val ignoreCase: Boolean = false) {
    private val needle = if (ignoreCase) needle.lowercase() else needle
    private val n = needle.length
    private val badChar = IntArray(65536) { n }

    init {
        // 仅记录除末字符外的每个字符最右出现位置对应的跳转
        for (j in 0 until n - 1) {
            badChar[needle[j].code and 0xFFFF] = n - 1 - j
        }
    }

    fun matches(haystack: CharSequence): Boolean = indexIn(haystack) >= 0

    fun indexIn(haystack: CharSequence, startIndex: Int = 0): Int {
        if (n == 0) return startIndex.coerceAtMost(haystack.length)
        val hlen = haystack.length
        if (hlen - startIndex < n) return -1
        var i = startIndex + n - 1
        val last = hlen - 1
        while (i <= last) {
            var j = n - 1
            var k = i
            while (j >= 0 && charEq(haystack[k], needle[j])) {
                j--
                k--
            }
            if (j < 0) return i - (n - 1)
            i += shiftFor(haystack[i])
        }
        return -1
    }

    private fun charEq(a: Char, b: Char): Boolean =
        if (ignoreCase) a.equals(b, ignoreCase = true) else a == b

    private fun shiftFor(c: Char): Int {
        val idx = if (ignoreCase) c.lowercaseChar().code else c.code
        return if (idx in 0..65535) badChar[idx] else n
    }
}

/** 内容匹配（UTF‑8 字节）。 */
class ByteSubstringMatcher(needleBytes: ByteArray, private val ignoreCase: Boolean = false) {
    val needleLength = needleBytes.size
    private val needle = needleBytes.copyOf()
    private val badChar = IntArray(256) { needleLength }

    init {
        for (j in 0 until needleLength - 1) {
            badChar[lowerAscii(needle[j].toInt() and 0xFF)] = needleLength - 1 - j
        }
    }

    /** 在 [buf] 的 [from, to) 区间查找，返回首个命中下标（相对 buf），未命中返回 -1。 */
    fun findIn(buf: ByteArray, from: Int = 0, to: Int = buf.size): Int {
        val n = needleLength
        if (n == 0) return from
        val len = to - from
        if (len < n) return -1
        var i = from + n - 1
        val last = to - 1
        while (i <= last) {
            var j = n - 1
            var k = i
            while (j >= 0 && byteEq(buf[k], needle[j])) {
                j--
                k--
            }
            if (j < 0) return i - (n - 1)
            i += badChar[lowerAscii(buf[i].toInt() and 0xFF)]
        }
        return -1
    }

    private fun byteEq(a: Byte, b: Byte): Boolean {
        val x = a.toInt() and 0xFF
        val y = b.toInt() and 0xFF
        return if (ignoreCase) lowerAscii(x) == lowerAscii(y) else x == y
    }

    private fun lowerAscii(b: Int): Int = if (b in 'A'.code..'Z'.code) b + 32 else b
}

/**
 * 在输入流上做 UTF‑8 字节级流式匹配，跨缓冲边界不漏匹配。
 * 通过复用一块窗口缓冲（overlap = 末尾 needleLength-1 字节）将边界纳入下一轮扫描。
 *
 * @param bufferSize 单块读取缓冲大小（默认 16KiB）
 * @param maxBytes 单文件内容扫描上限（默认 16MiB），超出视为不匹配（调用方已按体积跳过）
 * @return 流中是否包含 needle
 */
fun InputStream.streamContains(
    matcher: ByteSubstringMatcher,
    bufferSize: Int = 16 * 1024,
    maxBytes: Long = 16 * 1024 * 1024
): Boolean {
    val n = matcher.needleLength
    if (n == 0) return true
    val buf = ByteArray(bufferSize + (n - 1).coerceAtLeast(0))
    var overlap = 0
    var total = 0L
    while (true) {
        if (total >= maxBytes) return false
        val read = read(buf, overlap, buf.size - overlap)
        if (read <= 0) {
            // 流结束：若窗口中仍有未扫区域则补扫一次
            return if (overlap == 0) false else matcher.findIn(buf, 0, overlap) >= 0
        }
        val end = overlap + read
        if (matcher.findIn(buf, 0, end) >= 0) return true
        val keep = (n - 1).coerceAtMost(end)
        if (keep > 0) {
            for (i in 0 until keep) buf[i] = buf[end - keep + i]
        }
        overlap = keep
        total += read
    }
}

/**
 * 判断文件是否可能为文本（用于内容搜索的"仅文本类文件"过滤与二进制快速跳过）。
 * 先按扩展名/类型识别；对无扩展名或未知类型，扫描首块字节：
 * 含 NUL 字节直接判为二进制；控制字符（除 \t\n\r）比例过高也判为二进制。
 */
fun isLikelyTextFile(name: String, firstChunk: ByteArray, chunkLen: Int): Boolean {
    if (isEditableTextFile(FileTypeUtils.guessMimeType(name), name)) return true
    if (chunkLen == 0) return true // 空文件：无内容可搜，视为文本以免误杀
    var nul = 0
    var control = 0
    for (i in 0 until chunkLen) {
        val b = firstChunk[i].toInt() and 0xFF
        if (b == 0) {
            nul++
            if (nul > 0) return false // 任何 NUL 直接判二进制
        } else if (b < 0x20 && b != '\t'.code && b != '\n'.code && b != '\r'.code) {
            control++
        }
    }
    // 控制字符占比超过 10% 视为二进制
    return control <= chunkLen / 10
}
