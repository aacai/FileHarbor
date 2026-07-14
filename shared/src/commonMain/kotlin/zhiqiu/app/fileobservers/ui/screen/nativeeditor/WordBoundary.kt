package zhiqiu.app.fileobservers.ui.screen.nativeeditor

/**
 * 单词边界工具：用于「双击选词 / 长按选词」等文本交互，对齐 VS Code 的双击选词特征。
 *
 * VS Code 双击选词按字符分成三类，并向两侧扩展到「同类字符连续段」：
 * - Regular(0)：单词字符（字母、数字、下划线，含 Unicode 字母/数字），如 `foo_bar1`、`中文`。
 * - Whitespace(1)：空白字符（空格、Tab、全角空格等）。
 * - Separator(2)：标点分隔符，默认集对齐 VS Code 的 `editor.wordSeparators`：
 *   `` ` ~ ! @ # $ % ^ & * ( ) - = + [ { ] } \ | ; : ' " , < . > / ? ``。
 *
 * 特征示例：
 * - 双击 `user/home/doc` 中的 `home` → 只选中 `home`（Regular 连续段）。
 * - 双击 `a/b` 中的 `/` → 只选中 `/`（Separator 连续段，不含两侧字母）。
 * - 双击 `a./b` 中的 `.` → 选中 `./`（相邻 Separator 视为同一段，与 VS Code 一致）。
 * - 双击 `foo  bar` 中的空格 → 选中该空格连续段。
 */
internal object WordBoundary {
    /** 对齐 VS Code 默认 `editor.wordSeparators`。 */
    private const val WORD_SEPARATORS = "`~!@#$%^&*()-=+[{]}\\|;:'\",.<>/?"

    /** 字符类别：0=单词字符，1=空白，2=分隔符（标点）。 */
    private fun charClass(c: Char): Int =
        when {
            c.isWhitespace() -> 1
            c in WORD_SEPARATORS -> 2
            c.isLetterOrDigit() || c == '_' -> 0
            else -> 2
        }

    /**
     * 返回 [col] 处所在「词」的范围 `[startInclusive, endExclusive)`。
     *
     * 规则（对齐 VS Code 双击选词）：
     * - 优先取光标处字符 `line[col]`，越界则取左邻 `line[col-1]`；
     * - 以该字符的类别为基准，向两侧扩展至类别改变处；
     * - 命中任意类别都返回该连续段（Regular / Whitespace / Separator 皆然）。
     *
     * 返回的 end 为开区间下标，可直接用于 `substring(start, end)` 与 `SelectionRange` 的列号。
     */
    fun wordRangeAt(
        line: String,
        col: Int,
    ): Pair<Int, Int>? {
        if (line.isEmpty()) return null
        val c = col.coerceIn(0, line.length)
        val pivot =
            when {
                c < line.length -> c
                c > 0 -> c - 1
                else -> return null
            }
        val cls = charClass(line[pivot])
        var start = pivot
        while (start > 0 && charClass(line[start - 1]) == cls) start--
        var end = pivot + 1
        while (end < line.length && charClass(line[end]) == cls) end++
        if (start >= end) return null
        return start to end
    }
}
