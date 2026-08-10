package zhiqiu.app.fileobservers.core.diff

/**
 * 左右行双向映射，用于双栏同步滚动与差异导航。
 * 由 diff 操作序列构建：EQUAL 行 1:1 映射；DELETE 左行映射到紧邻的下一 EQUAL 右行；
 * INSERT 右行映射到紧邻的下一 EQUAL 左行；缺失项以最近邻填充。
 */
class LineMapping private constructor(
    private val leftToRightArr: IntArray,
    private val rightToLeftArr: IntArray,
) {
    /** 左行 -> 右行（无对应返回 -1）。 */
    fun leftToRight(line: Int): Int =
        if (line in leftToRightArr.indices) leftToRightArr[line] else -1

    /** 右行 -> 左行（无对应返回 -1）。 */
    fun rightToLeft(line: Int): Int =
        if (line in rightToLeftArr.indices) rightToLeftArr[line] else -1

    companion object {
        internal fun fromOps(ops: List<DiffOp>, leftSize: Int, rightSize: Int): LineMapping {
            val l2r = IntArray(leftSize) { -1 }
            val r2l = IntArray(rightSize) { -1 }
            var i = 0
            var j = 0
            for (op in ops) {
                when (op) {
                    DiffOp.EQUAL -> {
                        l2r[i] = j
                        r2l[j] = i
                        i++
                        j++
                    }
                    DiffOp.DELETE -> {
                        l2r[i] = j
                        i++
                    }
                    DiffOp.INSERT -> {
                        r2l[j] = i
                        j++
                    }
                }
            }
            fillGaps(l2r)
            fillGaps(r2l)
            return LineMapping(l2r, r2l)
        }

        internal fun fromEqualRanges(
            leftEquals: List<IntRange>,
            rightEquals: List<IntRange>,
            leftSize: Int,
            rightSize: Int,
        ): LineMapping {
            val l2r = IntArray(leftSize) { -1 }
            val r2l = IntArray(rightSize) { -1 }
            for ((l, r) in leftEquals.zip(rightEquals)) {
                for (k in l) {
                    if (k in r) l2r[k] = r.first + (k - l.first)
                    if (r.first + (k - l.first) in r2l.indices) r2l[r.first + (k - l.first)] = k
                }
            }
            fillGaps(l2r)
            fillGaps(r2l)
            return LineMapping(l2r, r2l)
        }

        private fun fillGaps(arr: IntArray) {
            for (k in 1 until arr.size) if (arr[k] == -1) arr[k] = arr[k - 1]
            for (k in arr.size - 2 downTo 0) if (arr[k] == -1) arr[k] = arr[k + 1]
        }
    }
}
