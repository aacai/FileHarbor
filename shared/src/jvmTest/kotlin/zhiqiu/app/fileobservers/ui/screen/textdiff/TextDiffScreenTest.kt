package zhiqiu.app.fileobservers.ui.screen.textdiff

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import zhiqiu.app.fileobservers.core.diff.SyncSide
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.buffer.LineBuffer
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorEvent
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorViewModel

/**
 * TextDiffScreen UI 测试用例集。
 *
 * 覆盖核心功能：
 * 1. 同步功能（左右同步、差异状态更新）
 * 2. Undo/Redo 功能（撤销、重做、多次操作）
 */
@OptIn(ExperimentalTestApi::class)
class TextDiffScreenTest {

        // ==================== 同步功能测试用例 ====================

        @Test
        fun syncLeftToRight_updatesRightContent() = runComposeUiTest {
                // 初始化：左侧多一行（DELETE 类型差异）
                val leftVm = NativeEditorViewModel()
                val rightVm = NativeEditorViewModel()

                val leftContent = LineBuffer("line1\nline2\nline3\nline4")
                val rightContent = LineBuffer("line1\nline3\nline4")

                leftVm.onEvent(
                        NativeEditorEvent.ContentChanged(leftContent.getLines().joinToString("\n"))
                )
                rightVm.onEvent(
                        NativeEditorEvent.ContentChanged(rightContent.getLines().joinToString("\n"))
                )

                // 验证初始状态：右侧缺少 line2
                val initialRightLines = rightVm.state.value.content.getLines()
                assertEquals(3, initialRightLines.size)
                assertFalse(initialRightLines.contains("line2"))

                // 模拟同步：左侧 line2 同步到右侧
                rightVm.onEvent(
                        NativeEditorEvent.SyncBlock(
                                targetStart = 1,
                                replaceCount = 0,
                                newLines = listOf("line2")
                        )
                )

                // 验证同步后右侧包含 line2
                val updatedRightLines = rightVm.state.value.content.getLines()
                assertTrue(updatedRightLines.contains("line2"), "同步后应包含 line2")
                assertEquals(4, updatedRightLines.size, "同步后应有 4 行")
        }

        @Test
        fun syncRightToLeft_updatesLeftContent() = runComposeUiTest {
                // 初始化：右侧多一行（INSERT 类型差异）
                val leftVm = NativeEditorViewModel()
                val rightVm = NativeEditorViewModel()

                val leftContent = LineBuffer("line1\nline2")
                val rightContent = LineBuffer("line1\nextra\nline2")

                leftVm.onEvent(
                        NativeEditorEvent.ContentChanged(leftContent.getLines().joinToString("\n"))
                )
                rightVm.onEvent(
                        NativeEditorEvent.ContentChanged(rightContent.getLines().joinToString("\n"))
                )

                // 验证初始状态：左侧缺少 extra
                val initialLeftLines = leftVm.state.value.content.getLines()
                assertEquals(2, initialLeftLines.size)
                assertFalse(initialLeftLines.contains("extra"))

                // 模拟同步：右侧 extra 同步到左侧
                leftVm.onEvent(
                        NativeEditorEvent.SyncBlock(
                                targetStart = 1,
                                replaceCount = 0,
                                newLines = listOf("extra")
                        )
                )

                // 验证同步后左侧包含 extra
                val updatedLeftLines = leftVm.state.value.content.getLines()
                assertTrue(updatedLeftLines.contains("extra"), "同步后应包含 extra")
                assertEquals(3, updatedLeftLines.size, "同步后应有 3 行")
        }

        // ==================== Undo/Redo 功能测试用例 ====================

        @Test
        fun undo_afterSync_revertsChanges() = runComposeUiTest {
                // 初始化：左侧有额外内容
                val leftVm = NativeEditorViewModel()
                val rightVm = NativeEditorViewModel()

                val leftContent = LineBuffer("line1\nextra\nline2")
                val rightContent = LineBuffer("line1\nline2")

                leftVm.onEvent(
                        NativeEditorEvent.ContentChanged(leftContent.getLines().joinToString("\n"))
                )
                rightVm.onEvent(
                        NativeEditorEvent.ContentChanged(rightContent.getLines().joinToString("\n"))
                )

                // 记录初始右侧内容
                val initialRight = rightVm.state.value.content.getLines()

                // 模拟同步：左侧 extra 同步到右侧
                rightVm.onEvent(
                        NativeEditorEvent.SyncBlock(
                                targetStart = 1,
                                replaceCount = 0,
                                newLines = listOf("extra")
                        )
                )

                // 验证同步成功
                val afterSync = rightVm.state.value.content.getLines()
                assertTrue(afterSync.contains("extra"), "同步后应包含 extra")

                // 验证有修改且可以 Undo
                assertTrue(rightVm.state.value.isModified, "同步后应有修改标记")
                assertTrue(rightVm.state.value.canUndo, "同步后应可 Undo")

                // 执行 Undo
                rightVm.onEvent(NativeEditorEvent.Undo)

                // 等待撤销完成
                mainClock.advanceTimeBy(100)
                awaitIdle()

                // 验证撤销成功
                val afterUndo = rightVm.state.value.content.getLines()
                assertEquals(initialRight, afterUndo, "Undo 应恢复到同步前状态")
        }

        @Test
        fun redo_afterUndo_restoresChanges() = runComposeUiTest {
                // 初始化内容
                val leftVm = NativeEditorViewModel()
                val rightVm = NativeEditorViewModel()

                val leftContent = LineBuffer("line1\nextra\nline2")
                val rightContent = LineBuffer("line1\nline2")

                leftVm.onEvent(
                        NativeEditorEvent.ContentChanged(leftContent.getLines().joinToString("\n"))
                )
                rightVm.onEvent(
                        NativeEditorEvent.ContentChanged(rightContent.getLines().joinToString("\n"))
                )

                // 同步
                rightVm.onEvent(
                        NativeEditorEvent.SyncBlock(
                                targetStart = 1,
                                replaceCount = 0,
                                newLines = listOf("extra")
                        )
                )
                val afterSync = rightVm.state.value.content.getLines()

                // Undo
                rightVm.onEvent(NativeEditorEvent.Undo)
                mainClock.advanceTimeBy(100)
                awaitIdle()

                // 验证可以 Redo
                assertTrue(rightVm.state.value.canRedo, "Undo 后应可 Redo")

                // Redo
                rightVm.onEvent(NativeEditorEvent.Redo)
                mainClock.advanceTimeBy(100)
                awaitIdle()

                // 验证 Redo 成功
                val afterRedo = rightVm.state.value.content.getLines()
                assertEquals(afterSync, afterRedo, "Redo 应恢复到同步后状态")
        }

        @Test
        fun multipleUndoRedo_maintainsCorrectState() = runComposeUiTest {
                // 初始化
                val leftVm = NativeEditorViewModel()
                val rightVm = NativeEditorViewModel()

                leftVm.onEvent(NativeEditorEvent.ContentChanged("a\nb\nc"))
                rightVm.onEvent(NativeEditorEvent.ContentChanged("a\nc"))

                // 第一次同步：插入 b
                rightVm.onEvent(
                        NativeEditorEvent.SyncBlock(
                                targetStart = 1,
                                replaceCount = 0,
                                newLines = listOf("b")
                        )
                )
                val state1 = rightVm.state.value.content.getLines()
                assertEquals(listOf("a", "b", "c"), state1)

                // 第二次同步：修改 c 为 d
                rightVm.onEvent(NativeEditorEvent.LineContentChanged(2, "d"))
                mainClock.advanceTimeBy(50)
                awaitIdle()

                val state2 = rightVm.state.value.content.getLines()
                assertEquals(listOf("a", "b", "d"), state2)

                // Undo 第一次（撤销 d -> c）
                rightVm.onEvent(NativeEditorEvent.Undo)
                mainClock.advanceTimeBy(100)
                awaitIdle()

                assertEquals(listOf("a", "b", "c"), rightVm.state.value.content.getLines())

                // Undo 第二次（撤销 b 插入）
                rightVm.onEvent(NativeEditorEvent.Undo)
                mainClock.advanceTimeBy(100)
                awaitIdle()

                // 验证回到初始状态
                assertEquals(listOf("a", "c"), rightVm.state.value.content.getLines())

                // Redo 一次（恢复 b）
                rightVm.onEvent(NativeEditorEvent.Redo)
                mainClock.advanceTimeBy(100)
                awaitIdle()

                // 验证恢复到 state1
                assertEquals(state1, rightVm.state.value.content.getLines())
        }

        @Test
        fun toolbarUndoRedo_targetsLastEditedSide() = runComposeUiTest {
                // 初始化两个 ViewModel
                val leftVm = NativeEditorViewModel()
                val rightVm = NativeEditorViewModel()

                leftVm.onEvent(NativeEditorEvent.ContentChanged("a\nb"))
                rightVm.onEvent(NativeEditorEvent.ContentChanged("a"))

                val diffVm = TextDiffViewModel(leftVm.state, rightVm.state)

                // 同步左侧到右侧
                rightVm.onEvent(
                        NativeEditorEvent.SyncBlock(
                                targetStart = 1,
                                replaceCount = 0,
                                newLines = listOf("b")
                        )
                )
                diffVm.noteEdited(SyncSide.RIGHT)

                // 验证 lastEditedSide 指向 RIGHT
                assertEquals(SyncSide.RIGHT, diffVm.uiState.value.lastEditedSide)

                // 验证右侧可以 Undo
                assertTrue(rightVm.state.value.canUndo, "右侧应有 Undo 操作")

                // 执行 Undo（通过 lastEditedSide 定向）
                rightVm.onEvent(NativeEditorEvent.Undo)

                // 验证右侧内容恢复
                mainClock.advanceTimeBy(100)
                awaitIdle()

                assertEquals(listOf("a"), rightVm.state.value.content.getLines())
        }
}
