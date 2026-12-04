package zhiqiu.app.fileobservers.ui.screen.texteditor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okio.FileSystem
import okio.Path.Companion.toPath
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.codeeditor.NativeEditorViewModel

/**
 * 真宿主屏幕上的按键路由：TextEditorScreenContent 在编辑器外面套了一层
 * focusable + onPreviewKeyEvent（屏幕自己的快捷键），它不能把编辑器识别的按键
 * ——删除选区、在选区上键入——挡在输入层外面。这里用真屏幕走一遍。
 *
 * 四个方向键必须逐个生效：屏幕曾经一见选区就把焦点要回外层 Box，此后派发链上根本
 * 没有输入层，键选区走一步就死（这两条就是那条回归的锁）。
 */

@Composable
private fun TestEditorTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalSettingsRepository provides SettingsRepository()) {
        OinkTheme { content() }
    }
}

@OptIn(ExperimentalTestApi::class)
class TextEditorKeyRoutingTest {

    @Test
    fun boxSelectionBackspaceSurvivesTheScreenKeyHandler() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val dir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "ncedit_key_routing"
        FileSystem.SYSTEM.createDirectories(dir)
        val file = dir / "box.txt"
        FileSystem.SYSTEM.write(file) { writeUtf8("aaaa\nbbbb\ncccc\n") }
        try {
            runComposeUiTest {
                val viewModel = NativeEditorViewModel()
                setContent {
                    TestEditorTheme {
                        TextEditorScreenContent(onBack = {}, viewModel = viewModel)
                    }
                }
                awaitIdle()
                viewModel.onEvent(NativeEditorEvent.LoadFile(file.toString()))
                mainClock.advanceTimeBy(400)
                awaitIdle()
                assertEquals(
                    listOf("aaaa", "bbbb", "cccc", ""),
                    viewModel.state.value.content.getLines(),
                )

                val field = onNodeWithTag("editor-basictextfield")
                field.performClick()
                mainClock.advanceTimeBy(300)
                awaitIdle()
                viewModel.onEvent(NativeEditorEvent.CursorMoved(0, 1))
                mainClock.advanceTimeBy(300)
                awaitIdle()
                field.assertIsFocused()
                drawBox(
                    field,
                    listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionRight, Key.DirectionRight),
                ) { mainClock.advanceTimeBy(300); awaitIdle() }
                assertEquals("box:0:1-2:3", selectionLabel(viewModel), "Shift+Alt 应画出盒选区")

                field.performKeyInput { pressKey(Key.Backspace) }
                mainClock.advanceTimeBy(300)
                awaitIdle()

                assertEquals(
                    listOf("aa", "bb", "cc", ""),
                    viewModel.state.value.content.getLines(),
                    "屏幕上按 Backspace 只挖掉 1..3 那一列窗口，每行留下自己的其余字符",
                )
            }
        } finally {
            Dispatchers.resetMain()
            FileSystem.SYSTEM.delete(file)
        }
    }

    @Test
    fun boxSelectionTypingSurvivesTheScreenKeyHandler() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val dir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "ncedit_key_routing"
        FileSystem.SYSTEM.createDirectories(dir)
        val file = dir / "typed.txt"
        FileSystem.SYSTEM.write(file) { writeUtf8("aaaa\nbbbb\ncccc\n") }
        try {
            runComposeUiTest {
                val viewModel = NativeEditorViewModel()
                setContent {
                    TestEditorTheme {
                        TextEditorScreenContent(onBack = {}, viewModel = viewModel)
                    }
                }
                awaitIdle()
                viewModel.onEvent(NativeEditorEvent.LoadFile(file.toString()))
                mainClock.advanceTimeBy(400)
                awaitIdle()

                val field = onNodeWithTag("editor-basictextfield")
                field.performClick()
                mainClock.advanceTimeBy(300)
                awaitIdle()
                viewModel.onEvent(NativeEditorEvent.CursorMoved(0, 1))
                mainClock.advanceTimeBy(300)
                awaitIdle()
                drawBox(
                    field,
                    listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionRight, Key.DirectionRight),
                ) { mainClock.advanceTimeBy(300); awaitIdle() }
                assertEquals("box:0:1-2:3", selectionLabel(viewModel))

                field.performKeyInput { pressKey(Key.X) }
                mainClock.advanceTimeBy(300)
                awaitIdle()

                assertEquals(
                    listOf("axa", "bxb", "cxc", ""),
                    viewModel.state.value.content.getLines(),
                    "在盒选区上键入要整块替换掉那一列窗口",
                )
            }
        } finally {
            Dispatchers.resetMain()
            FileSystem.SYSTEM.delete(file)
        }
    }

    /**
     * 一帧一键：每个键单独走一次 performKeyInput，中间泵时钟。
     * 库侧的盒选用例就是这么发的（KeyboardStep.Box 每次一键），保持一致才可比。
     */
    private suspend fun drawBox(
        field: SemanticsNodeInteraction,
        keys: List<Key>,
        settle: suspend () -> Unit,
    ) {
        keys.forEach { key ->
            field.performKeyInput {
                withKeyDown(Key.ShiftLeft) {
                    withKeyDown(Key.AltLeft) {
                        pressKey(key)
                    }
                }
            }
            settle()
        }
    }

    private fun selectionLabel(viewModel: NativeEditorViewModel): String? =
        viewModel.state.value.selection?.let {
            val box = if (it.columnar) "box:" else ""
            "$box${it.startLine}:${it.startCol}-${it.endLine}:${it.endCol}"
        }
}
