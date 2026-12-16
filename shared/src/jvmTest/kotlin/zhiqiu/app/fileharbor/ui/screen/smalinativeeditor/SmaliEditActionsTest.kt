package zhiqiu.app.fileharbor.ui.screen.smalinativeeditor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import zhiqiu.app.fileharbor.ui.screen.smalinativeeditor.components.removeLineDirectives
import zhiqiu.codeeditor.EditorLanguage
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.codeeditor.NativeEditorViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class SmaliEditActionsTest {
    @Test
    fun removesDirectivesAndUndoesInOneStep() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val editor = NativeEditorViewModel(defaultDispatcher = dispatcher, ioDispatcher = dispatcher)
            val before = "    .line 12\n    const-string v0, \".line 34\"\n    # .line 56\n\t.line 0x20 # debug\n    return-void\n"
            val after = "    const-string v0, \".line 34\"\n    # .line 56\n    return-void\n"
            editor.loadContent(before, "Example.smali", EditorLanguage.Smali)
            advanceUntilIdle()
            editor.onEvent(NativeEditorEvent.CursorMoved(4, 4))

            removeLineDirectives(editor)

            assertEquals(after, editor.getText())
            assertEquals(2, editor.cursor.line)
            assertTrue(editor.state.value.isModified)
            editor.onEvent(NativeEditorEvent.Undo)
            assertEquals(before, editor.getText())
        } finally {
            advanceUntilIdle()
            Dispatchers.resetMain()
        }
    }
}
