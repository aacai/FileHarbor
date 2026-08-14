package zhiqiu.app.fileobservers.ui.screen.filelist

/**
 * 文本对比入口的纯决策逻辑（不依赖本地化资源，便于跨平台单元测试）。
 *
 * 仅两种场景返回对比动作：
 *  - 本面板有且仅有 2 个文件被选中
 *  - 左右面板各恰好 1 个文件被选中
 *
 * 此文件只承载「对比按钮是否显示」的纯决策，严禁与 UI 渲染逻辑耦合；
 * 相关测试见 commonTest 的 CompareActionLogicTest 与 uitest 的 CompareActionUiTest。
 *
 * @param file 当前长按的文件路径（须在本地选中集合内）
 * @param localSelected 本面板已选中的文件集合
 * @param otherSelected 对面面板已选中的文件集合
 */
internal data class CompareAction(val left: String, val right: String) {
    val tag: String get() = "action_compare"
}

internal fun decideCompareAction(
    file: String,
    localSelected: Set<String>,
    otherSelected: Set<String>,
): CompareAction? {
    if (file !in localSelected) return null
    return when {
        localSelected.size == 2 && otherSelected.isEmpty() -> {
            CompareAction(file, localSelected.first { it != file })
        }
        localSelected.size == 1 && otherSelected.size == 1 -> {
            CompareAction(file, otherSelected.first())
        }
        else -> null
    }
}
