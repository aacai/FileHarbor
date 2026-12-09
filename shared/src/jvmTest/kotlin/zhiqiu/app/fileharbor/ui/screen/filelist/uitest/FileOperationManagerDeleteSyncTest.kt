package zhiqiu.app.fileharbor.ui.screen.filelist.uitest

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.coroutines.coroutineContext
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import zhiqiu.app.fileharbor.core.util.SortConfig
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.app.fileharbor.ui.component.CustomToastState
import zhiqiu.app.fileharbor.ui.screen.filelist.FileOperationManager
import zhiqiu.app.fileharbor.ui.screen.filelist.PanelContextProvider
import zhiqiu.app.fileharbor.ui.screen.filelist.PanelState

/** 删除后双栏联动：另一侧必须 silent 刷新且保持原路径，不重建列表状态。 */
class FileOperationManagerDeleteSyncTest {

    private class FakePanelContextProvider : PanelContextProvider {
        val panels = mutableMapOf<Int, PanelState>()
        val loadCalls = mutableListOf<Triple<Int, String, Boolean>>()
        val cacheMap = mutableMapOf<String, List<FileInfo>>()
        private val _toastState = CustomToastState()

        override val toastState: CustomToastState get() = _toastState
        override fun getPanel(index: Int): PanelState = panels.getValue(index)
        override fun panelCount(): Int = 2
        override fun cache(): MutableMap<String, List<FileInfo>> = cacheMap
        override fun loadFiles(index: Int, path: String, silent: Boolean) {
            loadCalls += Triple(index, path, silent)
        }
        override fun reloadFiles(index: Int, path: String) {
            loadCalls += Triple(index, path, false)
        }
        override fun updatePanel(index: Int, transform: (PanelState) -> PanelState) {
            panels[index] = transform(panels.getValue(index))
        }
        override fun showFileLoading(
            title: String,
            message: String,
            progress: Int,
            speed: String,
            cancellable: Boolean,
            cancelLabel: String,
            onCancel: () -> Unit,
        ) = Unit
        override fun updateFileLoading(progress: Int, speed: String) = Unit
        override fun hideFileLoading() = Unit
        override fun showHiddenFiles(): Boolean = false
        override fun sortConfig(): SortConfig = SortConfig()
    }

    private suspend fun CoroutineScope.awaitChildren() {
        coroutineContext[Job]?.children?.toList()?.joinAll()
    }

    private fun runWithManager(
        block: suspend (mgr: FileOperationManager, provider: FakePanelContextProvider, scope: CoroutineScope) -> Unit,
    ) = runBlocking {
        val provider = FakePanelContextProvider()
        val scope = CoroutineScope(coroutineContext + SupervisorJob())
        val mgr = FileOperationManager(scope, provider)
        block(mgr, provider, scope)
        scope.awaitChildren()
        scope.cancel()
    }

    private fun makeFile(dir: File, name: String): File =
        File(dir, name).apply { writeText("delete-sync-test") }

    @Test
    fun singleDelete_refreshesOtherPanelSilently_andKeepsPathAndScrollKey() = runWithManager { mgr, provider, scope ->
        val dir = createTempDirectory("delete-sync-single").toFile()
        val victim = makeFile(dir, "victim.txt")
        try {
            provider.panels[0] = PanelState(path = dir.absolutePath)
            provider.panels[1] = PanelState(
                path = dir.absolutePath,
                selectedFiles = setOf(victim.absolutePath),
                isMultiSelectMode = true,
            )

            mgr.deleteFile(0, victim.absolutePath)
            scope.awaitChildren()
        } finally {
            dir.deleteRecursively()
        }

        assertFalse(victim.exists())
        assertTrue(
            Triple(1, dir.absolutePath, true) in provider.loadCalls,
            "另一侧应以 silent 方式按原路径刷新，避免重建 LazyListState",
        )
        assertEquals(dir.absolutePath, provider.panels.getValue(1).path)
        assertTrue(victim.absolutePath !in provider.panels.getValue(1).selectedFiles)
    }

    @Test
    fun batchDelete_refreshesOtherPanelSilently() = runWithManager { mgr, provider, scope ->
        val dir = createTempDirectory("delete-sync-batch").toFile()
        val first = makeFile(dir, "a.txt")
        val second = makeFile(dir, "b.txt")
        try {
            provider.panels[0] = PanelState(
                path = dir.absolutePath,
                selectedFiles = setOf(first.absolutePath, second.absolutePath),
                isMultiSelectMode = true,
            )
            provider.panels[1] = PanelState(path = dir.absolutePath)

            mgr.confirmBatchDelete(0)
            scope.awaitChildren()
        } finally {
            dir.deleteRecursively()
        }

        assertFalse(first.exists())
        assertFalse(second.exists())
        assertTrue(Triple(1, dir.absolutePath, true) in provider.loadCalls)
    }

    @Test
    fun deleteDirectory_whileOtherPanelInside_fallsBackToExistingParent() = runWithManager { mgr, provider, scope ->
        val parent = createTempDirectory("delete-sync-parent").toFile()
        val child = File(parent, "child").apply { mkdirs() }
        makeFile(child, "inside.txt")
        try {
            provider.panels[0] = PanelState(
                path = parent.absolutePath,
                selectedFiles = setOf(child.absolutePath),
                isMultiSelectMode = true,
            )
            provider.panels[1] = PanelState(path = child.absolutePath)

            mgr.confirmBatchDelete(0)
            scope.awaitChildren()
        } finally {
            parent.deleteRecursively()
        }

        assertFalse(child.exists())
        assertEquals(parent.absolutePath, provider.panels.getValue(1).path)
        assertTrue(Triple(1, parent.absolutePath, true) in provider.loadCalls)
    }
}
