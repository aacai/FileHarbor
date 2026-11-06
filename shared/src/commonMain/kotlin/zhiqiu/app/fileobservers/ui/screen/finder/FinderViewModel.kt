package zhiqiu.app.fileobservers.ui.screen.finder

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import zhiqiu.app.fileobservers.ui.screen.filelist.FileManagerViewModel

/**
 * 访达模式 UI 状态：视图模式 + 前进/后退 + 分栏路径。
 * 必须是 [ViewModel]：导航 push 子页时 composition 会卸掉，
 * [androidx.compose.runtime.remember] 会丢栈；ViewModel 与 FileListScreen 同寿。
 * 文件操作仍复用 [FileManagerViewModel]（panel 0）。
 */
class FinderViewModel : ViewModel() {

    enum class ViewMode { LIST, COLUMN }

    var viewMode by mutableStateOf(ViewMode.LIST)

    /** 分栏视图各列路径；与后退栈一样不能放在 remember 里。 */
    var columnPaths by mutableStateOf(listOf<String>())
        private set

    private val backStack = mutableListOf<String>()
    private val forwardStack = mutableListOf<String>()

    var canGoBack by mutableStateOf(false)
        private set
    var canGoForward by mutableStateOf(false)
        private set

    fun replaceColumnPaths(paths: List<String>) {
        columnPaths = paths
    }

    fun resetColumnsTo(path: String) {
        if (path.isBlank()) return
        columnPaths = listOf(path)
    }

    /** 首次有有效 path 时初始化分栏根；已有列则不覆盖（避免返回后冲掉多列）。 */
    fun ensureColumnRoot(path: String) {
        if (path.isBlank()) return
        if (columnPaths.isEmpty()) columnPaths = listOf(path)
    }

    /** 在导航到新路径前调用，把当前路径压入后退栈 */
    fun recordNavigation(currentPath: String) {
        if (currentPath.isBlank()) return
        backStack.add(currentPath)
        forwardStack.clear()
        updateFlags()
    }

    fun goBack(currentPath: String): String? {
        if (backStack.isEmpty()) return null
        forwardStack.add(currentPath)
        val target = backStack.removeAt(backStack.lastIndex)
        updateFlags()
        return target
    }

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
