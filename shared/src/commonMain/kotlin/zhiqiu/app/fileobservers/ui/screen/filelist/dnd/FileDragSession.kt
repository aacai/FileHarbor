package zhiqiu.app.fileobservers.ui.screen.filelist.dnd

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

    fun start(sourcePanelIndex: Int, paths: List<String>) {
        this.sourcePanelIndex = sourcePanelIndex
        this.paths = paths
        dropHandled = false
    }

    fun markDropHandled() {
        dropHandled = true
    }

    fun clear() {
        sourcePanelIndex = null
        paths = emptyList()
        dropHandled = false
    }
}
