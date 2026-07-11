package zhiqiu.app.fileobservers.ui.screen.nativeeditor

/**
 * 单词边界工具：用于「长按选词」等 Android 风格文本交互。
 *
 * 词字符定义为字母 / 数字 / 下划线，以适配代码标识符（如 `foo_bar1`）。
 */
object WordBoundary {

    /** 是否为单词字符（字母、数字、下划线）。 */
    fun isWordChar(c: Char): Boolean = c.isLetterOrDigit() || c == '_'

    /**
     * 返回 [col] 处所在单词的范围 `[startInclusive, endExclusive)`。
     *
     * 规则（对齐 Android 长按选词直觉）：
     * - 优先看光标右侧字符 `line[col]`，其次看左侧字符 `line[col-1]`；
     * - 命中词字符后向两侧扩展至单词边界；
     * - 若两侧都不是词字符（空白/标点/行尾空处），返回 `null`。
     *
     * 返回的 end 为开区间下标，可直接用于 `substring(start, end)` 与 `SelectionRange` 的列号。
     */
    fun wordRangeAt(line: String, col: Int): Pair<Int, Int>? {
        if (line.isEmpty()) return null
        val c = col.coerceIn(0, line.length)
        val pivot =
            when {
                c < line.length && isWordChar(line[c]) -> c
                c > 0 && isWordChar(line[c - 1]) -> c - 1
                else -> return null
            }
        var start = pivot
        while (start > 0 && isWordChar(line[start - 1])) start--
        var end = pivot + 1
        while (end < line.length && isWordChar(line[end])) end++
        return start to end
    }
}
