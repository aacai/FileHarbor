package zhiqiu.app.fileobservers.ui.screen.textdiff

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorEvent
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorViewModel

/**
 * 文本对比页「双侧可编辑」输入层测试（FR-002/FR-003, AC-001/AC-003）。
 *
 * 直接渲染真实输入层 [DiffLineEdit]，并按生产代码相同接线接到 [NativeEditorViewModel]
 * （LineContentChanged / EnterPressed），避免文件 IO 造成的不确定性：
 *  - AC-001：替换文本只改本侧 VM 对应行，另一侧 VM 内容不变。
 *  - AC-003：输入 '\n' 触发回车拆行（EnterPressed），本侧从 1 行拆成 2 行。
 *
 * 两侧使用独立 VM，验证「编辑只影响本侧」。
 */
@OptIn(ExperimentalTestApi::class)
class TextDiffEditableTest {

    @Composable
    private fun EditableLine(
            text: String,
            vm: NativeEditorViewModel,
            tag: String,
    ) {
        DiffLineEdit(
                line = text,
                lineIndex = 0,
                caretColor = Color.Black,
                fontSize = 14,
                onLineChange = { real, newText ->
                    vm.onEvent(NativeEditorEvent.LineContentChanged(real, newText))
                },
                onEnter = { real, col ->
                    vm.onEvent(NativeEditorEvent.EnterPressed(real, col))
                },
                onCursor = { _, _ -> },
                modifier = Modifier.testTag(tag),
        )
    }

    @Test
    fun editLeftCell_onlyUpdatesLeftVm() = runComposeUiTest {
        val leftVm = NativeEditorViewModel().apply {
            onEvent(NativeEditorEvent.ContentChanged("abc"))
        }
        val rightVm = NativeEditorViewModel().apply {
            onEvent(NativeEditorEvent.ContentChanged("xyz"))
        }
        setContent {
            MaterialTheme {
                Row {
                    EditableLine("abc", leftVm, "diff_edit_LEFT_0")
                    EditableLine("xyz", rightVm, "diff_edit_RIGHT_0")
                }
            }
        }
        awaitIdle()

        // 编辑左侧第 1 行（AC-001）
        onNodeWithTag("diff_edit_LEFT_0").performTextReplacement("abd")
        awaitIdle()

        // 左侧 VM 行内容更新，右侧 VM 内容保持不变
        assertEquals(listOf("abd"), leftVm.state.value.content.getLines())
        assertEquals(listOf("xyz"), rightVm.state.value.content.getLines())
    }

    @Test
    fun enterInLeftCell_splitsLineThroughVm_uiLevel() = runComposeUiTest {
        val leftVm = NativeEditorViewModel().apply {
            onEvent(NativeEditorEvent.ContentChanged("abc"))
        }
        val rightVm = NativeEditorViewModel().apply {
            onEvent(NativeEditorEvent.ContentChanged("xyz"))
        }
        setContent {
            MaterialTheme {
                Row {
                    EditableLine("abc", leftVm, "diff_edit_LEFT_0")
                    EditableLine("xyz", rightVm, "diff_edit_RIGHT_0")
                }
            }
        }
        awaitIdle()

        // IME 回车：向输入层写入 '\n'，应触发 onEnter 并拆行（AC-003）
        onNodeWithTag("diff_edit_LEFT_0").performTextInput("\n")
        awaitIdle()

        // 左侧从 1 行 "abc" 拆成 ["abc", ""]（光标在行尾 col=3）
        assertEquals(2, leftVm.state.value.content.lineCount, "回车应拆出新行")
        assertEquals(listOf("abc", ""), leftVm.state.value.content.getLines())

        // 右侧不受影响（AC-001）
        assertEquals(listOf("xyz"), rightVm.state.value.content.getLines())
    }

    @Test
    fun editingRightCell_doesNotAffectLeftVm() = runComposeUiTest {
        val leftVm = NativeEditorViewModel().apply {
            onEvent(NativeEditorEvent.ContentChanged("abc"))
        }
        val rightVm = NativeEditorViewModel().apply {
            onEvent(NativeEditorEvent.ContentChanged("xyz"))
        }
        setContent {
            MaterialTheme {
                Row {
                    EditableLine("abc", leftVm, "diff_edit_LEFT_0")
                    EditableLine("xyz", rightVm, "diff_edit_RIGHT_0")
                }
            }
        }
        awaitIdle()

        onNodeWithTag("diff_edit_RIGHT_0").performTextReplacement("xyw")
        awaitIdle()

        assertEquals(listOf("abc"), leftVm.state.value.content.getLines())
        assertEquals(listOf("xyw"), rightVm.state.value.content.getLines())
    }
}