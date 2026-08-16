package zhiqiu.app.fileobservers.ui.screen.finder

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import zhiqiu.app.fileobservers.ui.screen.filelist.FileManagerViewModel

/**
 * 访达模式 UI 状态：视图模式 + 前进/后退导航历史
 * 文件操作逻辑复用 [FileManagerViewModel]（使用 panel 0）
 */
class FinderViewModel {

    enum class ViewMode { LIST, COLUMN }

    var viewMode by mutableStateOf(ViewMode.LIST)

    private val backStack = mutableListOf<String>()
    private val forwardStack = mutableListOf<String>()

    var canGoBack by mutableStateOf(false)
        private set
    var canGoForward by mutableStateOf(false)
        private set

    /**
     * 在导航到新路径前调用，把当前路径压入后退栈
     */
    fun recordNavigation(currentPath: String) {
        backStack.add(currentPath)
        forwardStack.clear()
        updateFlags()
    }

    /**
     * 后退：返回上一个路径。返回目标路径，由调用方执行导航。
     * 返回 null 表示无法后退
     */
    fun goBack(currentPath: String): String? {
        if (backStack.isEmpty()) return null
        forwardStack.add(currentPath)
        val target = backStack.removeAt(backStack.lastIndex)
        updateFlags()
        return target
    }

    /**
     * 前进：返回下一个路径。返回目标路径，由调用方执行导航。
     * 返回 null 表示无法前进
     */
    fun goForward(currentPath: String): String? {
        if (forwardStack.isEmpty()) return null
        backStack.add(currentPath)
        val target = forwardStack.removeAt(forwardStack.lastIndex)
        updateFlags()
        return target
    }

    private fun updateFlags() {
        canGoBack = backStack.isNotEmpty()
        canGoForward = forwardStack.isNotEmpty()
    }
}
