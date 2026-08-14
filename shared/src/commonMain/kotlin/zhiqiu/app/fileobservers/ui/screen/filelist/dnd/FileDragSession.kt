package zhiqiu.app.fileobservers.ui.screen.filelist.dnd

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 当前进行中的文件拖拽会话（应用内跨面板时携带源面板索引）。
 *
 * 同时是悬停高亮的单一真相：面板/访达列高亮、目录行高亮、压缩包行高亮
 * 全部从这里的可观察状态派生，而不是各 target 自持 Boolean。
 * 由此保证任意时刻最多只有一个高亮落点，且该落点就是 drop 的实际去向：
 * - 悬停目录/压缩包行时，行高亮且面板高亮被抑制（更具体的落点优先）；
 * - 悬停无效落点（拖动目录自身或其子孙）时全部不高亮，drop 会被吞掉；
 * - 悬停面板空白处时只有面板高亮，表示放入当前目录。
 */
internal object FileDragSession {
    var sourcePanelIndex: Int? = null
        private set
    var paths: List<String> = emptyList()
        private set
    /** 压缩包条目已消费本次 drop，面板级 target 应忽略 */
    var dropHandled: Boolean = false
        private set

    /** 面板/访达列级悬停目标的 key（各 drop target 写入自己的 key） */
    var hoveredPanelKey by mutableStateOf<String?>(null)
        private set
    /** 当前悬停的目录行路径；无效落点也会记录（用于抑制面板高亮） */
    var hoveredFolderPath by mutableStateOf<String?>(null)
        private set
    /** [hoveredFolderPath] 是否为有效落点（不是被拖目录自身或其子孙） */
    var hoveredFolderValid by mutableStateOf(true)
        private set
    var hoveredArchivePath by mutableStateOf<String?>(null)
        private set

    fun start(sourcePanelIndex: Int, paths: List<String>) {
        this.sourcePanelIndex = sourcePanelIndex
        this.paths = paths
        dropHandled = false
    }

    fun markDropHandled() {
        dropHandled = true
    }

    /** 面板/列是否显示“放入当前目录”高亮：自己被悬停且没有更具体的行级落点 */
    fun isPanelDropHighlighted(key: String): Boolean =
        hoveredPanelKey == key && hoveredFolderPath == null && hoveredArchivePath == null

    fun setHoveredPanel(key: String?) {
        hoveredPanelKey = key
    }

    fun setHoveredFolder(path: String?, valid: Boolean = true) {
        hoveredFolderPath = path
        hoveredFolderValid = valid
    }

    fun setHoveredArchive(path: String?) {
        hoveredArchivePath = path
    }

    /** 行离开组合（懒列表回收）时清掉指向它的悬停，避免悬停状态泄漏 */
    fun onItemDisposed(path: String) {
        if (hoveredFolderPath == path) setHoveredFolder(null)
        if (hoveredArchivePath == path) setHoveredArchive(null)
    }

    fun clear() {
        sourcePanelIndex = null
        paths = emptyList()
        dropHandled = false
        hoveredPanelKey = null
        hoveredFolderPath = null
        hoveredFolderValid = true
        hoveredArchivePath = null
    }
}
