package zhiqiu.app.fileobservers.ui.screen.filelist

import zhiqiu.app.fileobservers.core.util.SortConfig
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.ui.component.CustomToastState

internal interface PanelContextProvider {
    fun getPanel(index: Int): PanelState
    fun updatePanel(index: Int, transform: (PanelState) -> PanelState)
    fun panelCount(): Int
    fun loadFiles(index: Int, path: String, silent: Boolean = false)
    fun reloadFiles(index: Int, path: String)
    val toastState: CustomToastState
    fun showHiddenFiles(): Boolean
    fun sortConfig(): SortConfig
    fun cache(): MutableMap<String, List<FileInfo>>
    fun showFileLoading(
        title: String,
        message: String = "",
        progress: Int = -1,
        speed: String = "",
        cancellable: Boolean = false,
        cancelLabel: String = "",
        onCancel: () -> Unit = {}
    )
    fun updateFileLoading(progress: Int, speed: String = "")
    fun hideFileLoading()
}
