package zhiqiu.app.fileobservers.core.diff

/** 同步箭头所在的一侧。 */
enum class SyncSide {
    LEFT,
    RIGHT,
}

/** 整块同步时在对侧执行的操作。 */
sealed class SyncTarget {
    /** 覆盖对侧 [range]（inclusive）的真实行；源/目标行数可不等，由 splice 按区间替换。 */
    data class Replace(val range: IntRange) : SyncTarget()

    /** 在对侧 [atLine] 处插入（DELETE/INSERT 块的单向推送）。 */
    data class Insert(val atLine: Int) : SyncTarget()
}

/**
 * 一个 diff 块对应的单次同步动作（替代逐行动作，FR-001/FR-008）。
 * 每个 block 收敛为至多 2 个 [BlockSyncAction]，箭头落在源侧块首行，点击整块一次推送。
 */
data class BlockSyncAction(
    val arrowSide: SyncSide,
    val srcLines: IntRange,
    val target: SyncTarget,
)
