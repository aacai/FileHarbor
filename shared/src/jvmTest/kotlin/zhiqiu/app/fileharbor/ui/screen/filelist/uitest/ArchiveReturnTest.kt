package zhiqiu.app.fileharbor.ui.screen.filelist.uitest

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.createTempDirectory
import kotlin.test.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.app.fileharbor.domain.model.FileListState
import zhiqiu.app.fileharbor.ui.component.CustomToastState
import zhiqiu.app.fileharbor.ui.screen.filelist.*

class ArchiveReturnTest {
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

        override fun loadFiles(index: Int, path: String, silent: Boolean) = reloadFiles(index, path)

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


    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun returnFromFileThenGoUp() = runBlocking {
        val dir = createTempDirectory().toFile()
        Dispatchers.setMain(Dispatchers.Unconfined)
        try {
            val zip = File(dir, "sample.zip")
            ZipOutputStream(zip.outputStream()).use {
                it.putNextEntry(ZipEntry("a/b/test.txt"))
                it.write("hello".encodeToByteArray())
            }
            val provider = FakePanelContextProvider()
            val other = PanelState(path = "other")
            provider.panels[1] = other
            fun preview(inner: String) = ArchivePreviewState(zip.path, inner, dir.path,
                tempExtractDir = File(dir, "temp").path)
            provider.panels[0] = PanelState(path = zip.path + "/a/b", archivePreview = preview("a/b"))
            val manager = ArchiveTaskManager(this, provider)
            suspend fun waitForLoad() = coroutineContext[Job]!!.children.toList().joinAll()
            manager.openArchiveDirectory(0, "a/b")
            waitForLoad()
            val entry = (provider.getPanel(0).fileListState as FileListState.Success).files.single()
            var opened = false
            manager.openArchiveFile(0, entry) { opened = File(it.path).readText() == "hello" }
            waitForLoad()
            assertTrue(opened)
            val current = provider.getPanel(0).archivePreview!!
            assertEquals("a", current.navigationTarget(zip.path + "/a"))
            assertEquals("", current.navigationTarget(zip.path))
            assertNull(current.navigationTarget(zip.path + ".bak"))
            assertEquals("a", current.copy(archivePath = "C:/sample.zip").navigationTarget("C:\\sample.zip\\a"))
            manager.openArchiveDirectory(0, "a/b")
            assertTrue(manager.navigateUpInArchive(0))
            waitForLoad()
            assertEquals("a", provider.getPanel(0).archivePreview?.innerPath)
            assertTrue(manager.navigateUpInArchive(0))
            waitForLoad()
            assertEquals("", provider.getPanel(0).archivePreview?.innerPath)
            manager.openArchiveDirectory(0, "")
            assertTrue(manager.navigateUpInArchive(0))
            waitForLoad()
            assertNull(provider.getPanel(0).archivePreview)
            assertEquals(listOf(0 to dir.path), provider.reloadCalls)
            assertEquals(other, provider.getPanel(1))
        } finally {
            Dispatchers.resetMain()
            dir.deleteRecursively()
        }
    }
}
