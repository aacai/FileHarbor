package zhiqiu.app.fileharbor.ui.screen.filelist

/** 同栏选中两个，或双栏各选一个时，用当前长按项确定对比对象。 */
internal data class CompareAction(val left: String, val right: String) {
    val tag: String get() = "action_compare"
}

internal fun decideCompareAction(
    file: String,
    localSelected: Set<String>,
    otherSelected: Set<String>,
    fromRightPanel: Boolean = false,
): CompareAction? {
    if (file !in localSelected) return null
    return when {
        localSelected.size == 2 && otherSelected.isEmpty() -> {
            CompareAction(file, localSelected.first { it != file })
        }
        localSelected.size == 1 && otherSelected.size == 1 -> {
            val other = otherSelected.single()
            when {
                file == other -> null
                fromRightPanel -> CompareAction(other, file)
                else -> CompareAction(file, other)
            }
        }
        else -> null
    }
}
