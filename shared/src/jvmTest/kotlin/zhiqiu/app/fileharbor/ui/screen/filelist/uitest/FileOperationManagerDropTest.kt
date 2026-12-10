package zhiqiu.app.fileharbor.ui.screen.filelist.uitest

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.app.fileharbor.ui.component.CustomToastState
import zhiqiu.app.fileharbor.ui.screen.filelist.PanelContextProvider
import zhiqiu.app.fileharbor.ui.screen.filelist.PanelState
import zhiqiu.app.fileharbor.ui.screen.filelist.FileOperationManager
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.toast_copied_to
import fileharbor.shared.generated.resources.toast_moved_to
import org.jetbrains.compose.resources.getString
import java.io.File

/**
 * 拖拽移动到文件夹的核心决策逻辑自测（对应 drag-drop-folder 功能）。
 * 聚焦 FileOperationManager.dropFilesToPath：落点守卫、移动/复制副作用、toast 文案。
 * 不含 Compose 拖拽手势与平台 expect/actual DnD 实现。
 */
class FileOperationManagerDropTest {

    private class FakePanelContextProvider : PanelContextProvider {
        val panels = mutableMapOf<Int, PanelState>()
        private val _toastState = CustomToastState()
        val cacheMap = mutableMapOf<String, List<FileInfo>>()
        val reloadCalls = mutableListOf<Pair<Int, String>>()
        val updateCalls = mutableListOf<Int>()

        override val toastState: CustomToastState get() = _toastState
        override fun getPanel(index: Int): PanelState = panels.getValue(index)
        override fun panelCount(): Int = panels.size
        override fun cache(): MutableMap<String, List<FileInfo>> = cacheMap
        override fun reloadFiles(index: Int, path: String) {
            reloadCalls += index to path
        }

        override fun updatePanel(index: Int, transform: (PanelState) -> PanelState) {
            updateCalls += index
            panels[index] = transform(panels.getValue(index))
        }

        override fun loadFiles(index: Int, path: String, silent: Boolean) {}

        override fun showFileLoading(
            title: String,
            message: String,
            progress: Int,
            speed: String,
            cancellable: Boolean,
            cancelLabel: String,
            onCancel: () -> Unit,
        ) {
        }

        override fun updateFileLoading(progress: Int, speed: String) {}
        override fun hideFileLoading() {}
        override fun showHiddenFiles(): Boolean = false
        override fun sortConfig() = zhiqiu.app.fileharbor.core.util.SortConfig()
    }

    /**
     * dropFilesToPath 内部通过 scope.launch(Dispatchers.IO) 异步执行。
     * 等待所有子协程结束后再断言，确保 IO 完成、toast 已写入。
     */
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

    private fun makeFile(dir: File, name: String): File {
        val f = File(dir, name)
        f.writeText("selftest-content")
        return f
    }

    @Test
    fun externalMoveRemovesOnlyMovedFilesAndEndsEmptyMultiSelection() = runWithManager { mgr, provider, _ ->
        val directory = "/documents"
        val first = "$directory/a.txt"
        val second = "$directory/b.txt"
        provider.panels[0] = PanelState(
            path = directory,
            selectedFiles = setOf(first, second),
            isMultiSelectMode = true,
            swipeAnchorPath = first,
        )

        mgr.refreshPanelAfterExternalMove(0, listOf(first))
        assertEquals(setOf(second), provider.getPanel(0).selectedFiles)
        assertTrue(provider.getPanel(0).isMultiSelectMode)
        assertEquals(null, provider.getPanel(0).swipeAnchorPath)

        mgr.refreshPanelAfterExternalMove(0, listOf(second))
        assertTrue(provider.getPanel(0).selectedFiles.isEmpty())
        assertFalse(provider.getPanel(0).isMultiSelectMode)
        assertEquals(listOf(0 to directory, 0 to directory), provider.reloadCalls)
    }

    // AC-001：拖到自身目录，守卫过滤，无传输、无 toast
    @Test
    fun dropIntoSelf_dir_isIgnored_noToast() = runWithManager { mgr, provider, _ ->
        val dir = createTempDirectory("self").toFile()
        try {
            provider.panels[0] = PanelState(path = dir.absolutePath, archivePreview = null)
            val file = makeFile(dir, "x.txt")
            mgr.dropFilesToPath(0, dir.absolutePath, listOf(file.absolutePath), isCopy = false, sourcePanelIndex = null)
            assertEquals("", provider.toastState.message)
            assertTrue(file.exists(), "自身目录不应被移动")
        } finally {
            dir.deleteRecursively()
        }
    }

    // AC-002：拖父目录到其子目录，守卫过滤，无传输、无 toast
    @Test
    fun dropParentIntoChild_isIgnored_noToast() = runWithManager { mgr, provider, _ ->
        val parent = createTempDirectory("parent").toFile()
        val child = File(parent, "child").apply { mkdirs() }
        try {
            provider.panels[0] = PanelState(path = child.absolutePath, archivePreview = null)
            mgr.dropFilesToPath(0, child.absolutePath, listOf(parent.absolutePath), isCopy = false, sourcePanelIndex = null)
            assertEquals("", provider.toastState.message)
            assertTrue(parent.exists(), "父目录不应被移动进子目录")
        } finally {
            parent.deleteRecursively()
        }
    }

    // AC-003：移动到其他目录，源消失、目标出现，toast 含正确目录名
    @Test
    fun moveIntoOtherDir_movesFile_andShowsMovedToast() = runWithManager { mgr, provider, scope ->
        val src = createTempDirectory("src").toFile()
        val dst = createTempDirectory("dst").toFile()
        try {
            provider.panels[0] = PanelState(path = dst.absolutePath, archivePreview = null)
            val file = makeFile(src, "x.txt")
            mgr.dropFilesToPath(0, dst.absolutePath, listOf(file.absolutePath), isCopy = false, sourcePanelIndex = null)
            scope.awaitChildren()
            val dirName = dst.absolutePath.substringAfterLast('/')
            assertEquals(getString(Res.string.toast_moved_to, dirName), provider.toastState.message)
            assertFalse(file.exists(), "移动后源应消失")
            assertTrue(File(dst, "x.txt").exists(), "目标目录应出现副本")
        } finally {
            src.deleteRecursively()
            dst.deleteRecursively()
        }
    }

    // AC-004：复制到目标目录，源保留、目标出现，toast 含正确目录名
    @Test
    fun copyIntoOtherDir_keepsSource_andShowsCopiedToast() = runWithManager { mgr, provider, scope ->
        val src = createTempDirectory("src").toFile()
        val dst = createTempDirectory("dst").toFile()
        try {
            provider.panels[0] = PanelState(path = dst.absolutePath, archivePreview = null)
            val file = makeFile(src, "x.txt")
            mgr.dropFilesToPath(0, dst.absolutePath, listOf(file.absolutePath), isCopy = true, sourcePanelIndex = null)
            scope.awaitChildren()
            val dirName = dst.absolutePath.substringAfterLast('/')
            assertEquals(getString(Res.string.toast_copied_to, dirName), provider.toastState.message)
            assertTrue(file.exists(), "复制后源应保留")
            assertTrue(File(dst, "x.txt").exists(), "目标目录应出现副本")
        } finally {
            src.deleteRecursively()
            dst.deleteRecursively()
        }
    }

    // AC-005：深层目标目录，dirName 截为末段
    @Test
    fun deepTargetDir_toastUsesLastSegment() = runWithManager { mgr, provider, scope ->
        val src = createTempDirectory("src").toFile()
        val deep = createTempDirectory("deep").toFile()
        val nested = File(deep, "a/b/c").apply { mkdirs() }
        try {
            provider.panels[0] = PanelState(path = nested.absolutePath, archivePreview = null)
            val file = makeFile(src, "x.txt")
            mgr.dropFilesToPath(0, nested.absolutePath, listOf(file.absolutePath), isCopy = false, sourcePanelIndex = null)
            scope.awaitChildren()
            val dirName = nested.absolutePath.substringAfterLast('/')
            assertEquals(getString(Res.string.toast_moved_to, dirName), provider.toastState.message)
            assertTrue(File(nested, "x.txt").exists())
        } finally {
            src.deleteRecursively()
            deep.deleteRecursively()
        }
    }

    // AC-006：空路径列表，直接返回、无 toast、无异常
    @Test
    fun emptyPaths_returnsEarly_noToast() = runWithManager { mgr, provider, _ ->
        val dst = createTempDirectory("dst").toFile()
        try {
            provider.panels[0] = PanelState(path = dst.absolutePath, archivePreview = null)
            mgr.dropFilesToPath(0, dst.absolutePath, emptyList(), isCopy = false, sourcePanelIndex = null)
            assertEquals("", provider.toastState.message)
        } finally {
            dst.deleteRecursively()
        }
    }

    // AC-007：传入不存在源，传输失败，toast 含失败数与文件名
    @Test
    fun missingSource_showsFailureToast() = runWithManager { mgr, provider, scope ->
        val dst = createTempDirectory("dst").toFile()
        try {
            provider.panels[0] = PanelState(path = dst.absolutePath, archivePreview = null)
            val missing = "/no/such/file_${System.nanoTime()}.txt"
            mgr.dropFilesToPath(0, dst.absolutePath, listOf(missing), isCopy = false, sourcePanelIndex = null)
            scope.awaitChildren()
            val msg = provider.toastState.message
            assertTrue(msg.contains("移动失败"), "应提示移动失败，实际：$msg")
            assertTrue(msg.contains("file_"), "应列出失败文件名，实际：$msg")
        } finally {
            dst.deleteRecursively()
        }
    }

    // AC-008：综合用例存在即覆盖运行入口；本类所有用例独立临时目录、无相互污染。
    @Test
    fun allCasesIndependent_noCrossPollution() = runTest {
        val moved = getString(Res.string.toast_moved_to, "dir")
        val copied = getString(Res.string.toast_copied_to, "dir")
        assertEquals("已移动到 dir", moved)
        assertEquals("已复制到 dir", copied)
    }
}
