package zhiqiu.app.fileobservers.core.diff

/**
 * 行级 diff 类型：
 * - EQUAL: 两侧相同
 * - INSERT: 仅右侧新增
 * - DELETE: 仅左侧删除
 * - MODIFY: 左侧一行被右侧一行替换（相似度足够做行内差异）
 */
enum class DiffType { EQUAL, INSERT, DELETE, MODIFY }

/**
 * 一个差异块（用于计数、导航、着色）。
 * 左右区间均为原文件真实行号（闭区间，0-based）。
 * 纯 INSERT 时 [leftRange] 为空区间；纯 DELETE 时 [rightRange] 为空区间。
 *
 * [anchor]：单侧独有行在对侧的精确插入位置（行号，0-based）。
 * DELETE 块为右侧插入位、INSERT 块为左侧插入位；其余类型为 -1。
 * 由 diff 游标直接算出，供行同步（push 到对面）使用。
 */
data class DiffBlock(
    val type: DiffType,
    val leftRange: IntRange,
    val rightRange: IntRange,
    val leftInline: Map<Int, List<IntRange>> = emptyMap(),
    val rightInline: Map<Int, List<IntRange>> = emptyMap(),
    val anchor: Int = -1,
)

data class DiffResult(
    val blocks: List<DiffBlock>,
    val mapping: LineMapping,
    val degraded: Boolean = false,
    internal val ops: List<DiffOp> = emptyList(),
)

/** Myers 内部操作序列（internal，供 LineMapping 复用）。 */
enum class DiffOp { EQUAL, DELETE, INSERT }

/**
 * 行级 Myers diff（O(ND)）。纯 Kotlin，可在 commonTest 单测。
 */
object MyersDiff {

    fun diff(
        left: List<String>,
        right: List<String>,
        ignoreWhitespace: Boolean = false,
    ): DiffResult {
        val a = if (ignoreWhitespace) left.map { normalize(it) } else left
        val b = if (ignoreWhitespace) right.map { normalize(it) } else right
        val ops = computeOps(a, b)
        val blocks = buildBlocks(ops, left, right)
        val mapping = LineMapping.fromOps(ops, left.size, right.size)
        return DiffResult(blocks, mapping, ops = ops)
    }

    /**
     * 退化路径（超时降级用）：仅去掉公共前后缀，中间整体作为 MODIFY/DELETE/INSERT，
     * 不做 LCS，保证极快返回。
     */
    fun fastDiff(left: List<String>, right: List<String>): DiffResult {
        var ls = 0
        var rs = 0
        val ln = left.size
        val rn = right.size
        while (ls < ln && rs < rn && left[ls] == right[rs]) { ls++; rs++ }
        var le = ln
        var re = rn
        while (le > ls && re > rs && left[le - 1] == right[re - 1]) { le--; re-- }
        val blocks = mutableListOf<DiffBlock>()
        var delCount = 0
        for (i in ls until le) {
            val matched = if (rs < re) {
                val ri = rs
                rs++
                val (la, ra) = InlineDiff.compute(left[i], right[ri])
                DiffBlock(DiffType.MODIFY, i..i, ri..ri, mapOf(i to la), mapOf(ri to ra))
            } else {
                DiffBlock(DiffType.DELETE, i..i, -1..-2, anchor = re + delCount++)
            }
            blocks.add(matched)
        }
        for (j in rs until re) {
            blocks.add(DiffBlock(DiffType.INSERT, -1..-2, j..j, anchor = le + (j - rs)))
        }
        val mapping = LineMapping.fromEqualRanges(
            listOf(0 until ls, le until ln),
            listOf(0 until ls, re until rn),
            ln, rn
        )
        val ops = mutableListOf<DiffOp>().apply {
            repeat(ls) { add(DiffOp.EQUAL) }
            for (b in blocks) {
                when (b.type) {
                    DiffType.MODIFY -> add(DiffOp.EQUAL)
                    DiffType.DELETE -> add(DiffOp.DELETE)
                    DiffType.INSERT -> add(DiffOp.INSERT)
                    DiffType.EQUAL -> { /* fastDiff 不产生 EQUAL 块 */ }
                }
            }
            repeat(ln - le) { add(DiffOp.EQUAL) }
        }
        return DiffResult(blocks, mapping, ops = ops, degraded = true)
    }

    // ---- 内部 ----

    private fun computeOps(a: List<String>, b: List<String>): List<DiffOp> {
        val n = a.size
        val m = b.size
        if (n == 0 && m == 0) return emptyList()
        val max = n + m
        val offset = max
        val v = IntArray(2 * max + 1)
        val trace = mutableListOf<IntArray>()
        var x: Int
        var y: Int
        outer@ for (d in 0..max) {
            trace.add(v.copyOf())
            var k = -d
            while (k <= d) {
                x = if (k == -d || (k != d && v[k - 1 + offset] < v[k + 1 + offset])) {
                    v[k + 1 + offset]
                } else {
                    v[k - 1 + offset] + 1
                }
                y = x - k
                while (x < n && y < m && a[x] == b[y]) {
                    x++
                    y++
                }
                v[k + offset] = x
                if (x >= n && y >= m) break@outer
                k += 2
            }
        }
        val ops = mutableListOf<DiffOp>()
        var cx = n
        var cy = m
        for (d in trace.size - 1 downTo 0) {
            val vt = trace[d]
            val k = cx - cy
            val prevK = if (k == -d || (k != d && vt[k - 1 + offset] < vt[k + 1 + offset])) k + 1 else k - 1
            val prevX = vt[prevK + offset]
            val prevY = prevX - prevK
            while (cx > prevX && cy > prevY) {
                ops.add(DiffOp.EQUAL)
                cx--
                cy--
            }
            if (d > 0) {
                ops.add(if (cx == prevX) DiffOp.INSERT else DiffOp.DELETE)
            }
            cx = prevX
            cy = prevY
        }
        ops.reverse()
        return ops
    }

    private fun buildBlocks(ops: List<DiffOp>, left: List<String>, right: List<String>): List<DiffBlock> {
        val blocks = mutableListOf<DiffBlock>()
        var i = 0
        var j = 0
        var p = 0
        while (p < ops.size) {
            if (ops[p] == DiffOp.EQUAL) {
                while (p < ops.size && ops[p] == DiffOp.EQUAL) {
                    i++
                    j++
                    p++
                }
                continue
            }
            val iStart = i
            val jStart = j
            val dels = mutableListOf<Int>()
            val inss = mutableListOf<Int>()
            while (p < ops.size && ops[p] != DiffOp.EQUAL) {
                if (ops[p] == DiffOp.DELETE) {
                    dels.add(i)
                    i++
                } else {
                    inss.add(j)
                    j++
                }
                p++
            }
            val pairs = minOf(dels.size, inss.size)
            for (t in 0 until pairs) {
                val li = dels[t]
                val ri = inss[t]
                val (la, ra) = InlineDiff.compute(left[li], right[ri])
                blocks.add(
                    DiffBlock(
                        DiffType.MODIFY, li..li, ri..ri,
                        leftInline = mapOf(li to la),
                        rightInline = mapOf(ri to ra),
                    )
                )
            }
            // 组内游标即精确插入位：DELETE 行应插到「组起点 + 组内右侧行数 + 前面多余行数」，
            // 连续多行各自递增，保证依次 push 后顺序正确。INSERT 对称。
            for (t in pairs until dels.size) {
                val anchor = jStart + inss.size + (t - pairs)
                blocks.add(DiffBlock(DiffType.DELETE, dels[t]..dels[t], -1..-2, anchor = anchor))
            }
            for (t in pairs until inss.size) {
                val anchor = iStart + dels.size + (t - pairs)
                blocks.add(DiffBlock(DiffType.INSERT, -1..-2, inss[t]..inss[t], anchor = anchor))
            }
        }
        return blocks
    }

    private fun normalize(s: String): String =
        s.trim().replace(Regex("\\s+"), " ")
}
