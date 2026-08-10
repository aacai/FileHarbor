package zhiqiu.app.fileobservers.core.diff

/**
 * 双栏对齐投影：把真实行序列（含 INSERT/DELETE）投影成「带 gap 占位」的等长显示序列， 使左右两栏按显示行号 1:1 对齐，从而解决「中间插入/删除行后下方整体错位」的问题。
 *
 * @param displayLines 显示用行文本；gap 以 null 表示（该侧无对应行）
 * @param displayToReal 显示行 -> 真实行（-1 为 gap）
 * @param realToDisplay 真实行 -> 显示行（用于把基于真实行号的同步/导航映射到显示行）
 */
data class SideProjection(
        val displayLines: List<String?>,
        val displayToReal: IntArray,
        val realToDisplay: IntArray,
)

/**
 * 基于 Myers 的 ops 构建左右两栏投影。每个 op 两侧各产生一个显示单元， 因此左右 [SideProjection.displayLines]
 * 长度相等、按索引一一对应（同一显示行即同一对齐行）。
 */
internal fun buildSideProjections(
        ops: List<DiffOp>,
        leftLines: List<String>,
        rightLines: List<String>,
): Pair<SideProjection, SideProjection> {
    val leftDisp = ArrayList<String?>()
    val leftD2R = ArrayList<Int>()
    val leftR2D = IntArray(leftLines.size) { -1 }
    val rightDisp = ArrayList<String?>()
    val rightD2R = ArrayList<Int>()
    val rightR2D = IntArray(rightLines.size) { -1 }

    var li = 0
    var ri = 0
    var disp = 0

    fun emitLeft(text: String?, real: Int) {
        leftDisp.add(text)
        leftD2R.add(real)
        if (real >= 0) leftR2D[real] = disp
    }
    fun emitRight(text: String?, real: Int) {
        rightDisp.add(text)
        rightD2R.add(real)
        if (real >= 0) rightR2D[real] = disp
    }

    var i = 0
    while (i < ops.size) {
        when (ops[i]) {
            DiffOp.EQUAL -> {
                emitLeft(leftLines[li], li)
                emitRight(rightLines[ri], ri)
                li++
                ri++
                disp++
                i++
            }
            else -> {
                var j = i
                while (j < ops.size && ops[j] != DiffOp.EQUAL) {
                    j++
                }
                val segDels = ArrayList<Int>()
                val segInss = ArrayList<Int>()
                var k = i
                while (k < j) {
                    when (ops[k]) {
                        DiffOp.DELETE -> {
                            segDels.add(li)
                            li++
                        }
                        DiffOp.INSERT -> {
                            segInss.add(ri)
                            ri++
                        }
                        else -> {}
                    }
                    k++
                }
                val pairs = minOf(segDels.size, segInss.size)
                for (t in 0 until pairs) {
                    val ld = segDels[t]
                    val ri2 = segInss[t]
                    emitLeft(leftLines[ld], ld)
                    emitRight(rightLines[ri2], ri2)
                    disp++
                }
                for (t in pairs until segDels.size) {
                    val ld = segDels[t]
                    emitLeft(leftLines[ld], ld)
                    emitRight(null, -1)
                    disp++
                }
                for (t in pairs until segInss.size) {
                    val ri2 = segInss[t]
                    emitLeft(null, -1)
                    emitRight(rightLines[ri2], ri2)
                    disp++
                }

                i = j
            }
        }
    }

    return SideProjection(leftDisp, leftD2R.toIntArray(), leftR2D) to
            SideProjection(rightDisp, rightD2R.toIntArray(), rightR2D)
}
