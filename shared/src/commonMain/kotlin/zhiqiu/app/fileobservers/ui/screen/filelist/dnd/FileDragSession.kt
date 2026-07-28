package zhiqiu.app.fileobservers.ui.screen.filelist.dnd

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 当前进行中的文件拖拽会话（应用内跨面板时携带源面板索引）。
 */
internal object FileDragSession {
    var sourcePanelIndex: Int? = null
        private set
    var paths: List<String> = emptyList()
        private set
    /** 压缩包条目已消费本次 drop，面板级 target 应忽略 */
    var dropHandled: Boolean = false
        private set
    /**
     * 当前拖拽悬停的有效落点目录（单一真相）。
     * 由 [setHovered] 写入、[clear] 清空；每个目录项据此派生自身高亮，
     * 保证任意时刻最多只有一个目录高亮，且拖拽结束时必然清空，避免多目录泄漏高亮。
     */
    var hoveredDropPath by mutableStateOf<String?>(null)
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

    fun setHovered(path: String?) {
        hoveredDropPath = path
    }

    fun setHoveredArchive(path: String?) {
        hoveredArchivePath = path
    }

    fun clear() {
        sourcePanelIndex = null
        paths = emptyList()
        dropHandled = false
        hoveredDropPath = null
        hoveredArchivePath = null
    }
}
