package zhiqiu.app.fileobservers.ui.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 网络共享页请求文件列表打开某个远端路径；由文件列表页消费后清空。 */
object RemoteMountNavigationBus {
    private val _openPath = MutableStateFlow<String?>(null)
    val openPath: StateFlow<String?> = _openPath.asStateFlow()

    fun requestOpen(path: String) {
        _openPath.value = path
    }

    fun consume() {
        _openPath.value = null
    }
}
