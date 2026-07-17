package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class EditorInputRegressionTest {

    @Test
    fun setLineClearsCacheSoGetLinesSeesEdit() {
        val buffer = LineBuffer("hello\nworld")
        val before = buffer.getLines()
        assertEquals("hello", before[0])
        buffer.setLine(0, "hello!")
        val after = buffer.getLines()
        assertEquals("hello!", after[0])
        assertEquals("world", after[1])
    }

    @Test
    fun lineContentChangedBumpsContentRevisionAndPersistsText() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val vm = NativeEditorViewModel()
            vm.loadContent("abc\ndef", "t.smali", EditorLanguage.Smali, readOnly = false)
            testScheduler.advanceUntilIdle()
            val rev0 = vm.state.value.contentRevision
            vm.onEvent(NativeEditorEvent.LineContentChanged(0, "abcd"))
            testScheduler.advanceUntilIdle()
            assertEquals("abcd", vm.state.value.content.getLine(0))
            assertTrue(vm.state.value.contentRevision > rev0)
            assertEquals("abcd", vm.state.value.content.getLines()[0])
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun enterInMiddleDoesNotCorruptLaterLines() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            // 行数接近默认 gap 容量，中间回车会触发「左移 gap 且源/目标重叠」路径
            val text = (0 until 20).joinToString("\n") { "line-$it-xxxxxxxx" }
            val vm = NativeEditorViewModel()
            vm.loadContent(text, "t.txt", EditorLanguage.PlainText, readOnly = false)
            testScheduler.advanceUntilIdle()
            vm.onEvent(NativeEditorEvent.EnterPressed(3, 6))
            testScheduler.advanceUntilIdle()
            assertEquals(null, vm.state.value.error)
            // "line-3-xxxxxxxx" 在列 6 断开 → "line-3" + "-xxxxxxxx"
            assertEquals("line-3", vm.state.value.content.getLine(3))
            assertEquals("-xxxxxxxx", vm.state.value.content.getLine(4))
            assertEquals("line-4-xxxxxxxx", vm.state.value.content.getLine(5))
            assertEquals(21, vm.state.value.content.lineCount)
            for (i in 0 until vm.state.value.content.lineCount) {
                vm.state.value.content.getLine(i)
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun foldToggleDoesNotBlockSubsequentLineEdit() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val smali = """
                .method public foo()V
                    return-void
                .end method
                .method public bar()V
                    return-void
                .end method
            """.trimIndent()
            val vm = NativeEditorViewModel()
            vm.loadContent(smali, "t.smali", EditorLanguage.Smali, readOnly = false)
            testScheduler.advanceUntilIdle()
            val methodStart = vm.state.value.foldRegions.firstOrNull()?.startLine
            assertTrue(methodStart != null, "expected smali method fold region")
            vm.onEvent(NativeEditorEvent.ToggleFold(methodStart!!))
            testScheduler.advanceUntilIdle()
            val editLine = methodStart
            val old = vm.state.value.content.getLine(editLine)
            vm.onEvent(NativeEditorEvent.LineContentChanged(editLine, "$old //x"))
            testScheduler.advanceUntilIdle()
            assertEquals("$old //x", vm.state.value.content.getLine(editLine))
            assertTrue(vm.state.value.contentRevision >= 1)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
