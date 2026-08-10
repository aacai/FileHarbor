package zhiqiu.app.fileobservers.core.diff

/**
 * 字符级行内差异。基于 LCS 求公共片段，补集即为变更区间。
 * 相似度 = 2*LCS/(lenA+lenB)，低于 0.3 视为不相似，直接返回空（仅整行着色）。
 */
object InlineDiff {

    fun compute(a: String, b: String): Pair<List<IntRange>, List<IntRange>> {
        if (a == b) return emptyList<IntRange>() to emptyList()
        val la = a.length
        val lb = b.length
        val lcsLen = lcsLength(a, b)
        val sim = if (la + lb == 0) 1f else 2f * lcsLen / (la + lb)
        if (sim < 0.3f) return emptyList<IntRange>() to emptyList()

        val common = lcsSegments(a, b)
        val aChanged = complement(la, common.map { it.first })
        val bChanged = complement(lb, common.map { it.second })
        return aChanged to bChanged
    }

    private fun lcsLength(a: String, b: String): Int {
        val n = a.length
        val m = b.length
        if (n == 0 || m == 0) return 0
        var prev = IntArray(m + 1)
        var cur = IntArray(m + 1)
        for (i in 0 until n) {
            for (j in 0 until m) {
                cur[j + 1] = if (a[i] == b[j]) prev[j] + 1 else maxOf(cur[j], prev[j + 1])
            }
            val tmp = prev
            prev = cur
            cur = tmp
        }
        return prev[m]
    }

    private fun lcsSegments(a: String, b: String): List<Pair<IntRange, IntRange>> {
        val n = a.length
        val m = b.length
        if (n == 0 || m == 0) return emptyList()
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                dp[i][j] = if (a[i] == b[j]) dp[i + 1][j + 1] + 1 else maxOf(dp[i + 1][j], dp[i][j + 1])
            }
        }
        val segs = mutableListOf<Pair<IntRange, IntRange>>()
        var i = 0
        var j = 0
        var runA = -1
        var runB = -1
        while (i < n && j < m) {
            if (a[i] == b[j]) {
                if (runA == -1) {
                    runA = i
                    runB = j
                }
                i++
                j++
            } else {
                if (runA != -1) {
                    segs.add(runA..(i - 1) to runB..(j - 1))
                    runA = -1
                    runB = -1
                }
                if (dp[i + 1][j] >= dp[i][j + 1]) i++ else j++
            }
        }
        if (runA != -1) segs.add(runA..(i - 1) to runB..(j - 1))
        return segs
    }

    private fun complement(len: Int, common: List<IntRange>): List<IntRange> {
        if (len == 0) return emptyList()
        val sorted = common.sortedBy { it.first }
        val result = mutableListOf<IntRange>()
        var cursor = 0
        for (r in sorted) {
            val start = r.first
            if (start > cursor) result.add(cursor until start)
            cursor = maxOf(cursor, r.last + 1)
        }
        if (cursor < len) result.add(cursor until len)
        return result
    }
}
