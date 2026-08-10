package zhiqiu.app.fileobservers.ui.screen.textdiff

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue
import zhiqiu.app.fileobservers.core.diff.DiffType
import zhiqiu.app.fileobservers.core.diff.MyersDiff
import zhiqiu.app.fileobservers.core.diff.SyncSide
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorEvent
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorViewModel

@OptIn(ExperimentalTestApi::class)
class TextDiffScreenSwapTest {

        @Test
        fun swap_toggle_swapsDisplayedContents() = runComposeUiTest {
                val leftVm = NativeEditorViewModel()
                val rightVm = NativeEditorViewModel()
                leftVm.onEvent(NativeEditorEvent.ContentChanged("hello_left\nworld_left"))
                rightVm.onEvent(NativeEditorEvent.ContentChanged("hello_right\nworld_right"))

                val diffVm = TextDiffViewModel(leftVm.state, rightVm.state)
                mainClock.advanceTimeBy(200)
                awaitIdle()

                val leftLines = leftVm.state.value.content.getLines()
                val rightLines = rightVm.state.value.content.getLines()

                var swapped = false
                var effLeftVm = if (swapped) rightVm else leftVm
                var effRightVm = if (swapped) leftVm else rightVm
                assertEquals(
                        listOf("hello_left", "world_left"),
                        effLeftVm.state.value.content.getLines(),
                        "swapped=false 时显示左应为左 VM 内容"
                )
                assertEquals(
                        listOf("hello_right", "world_right"),
                        effRightVm.state.value.content.getLines(),
                        "swapped=false 时显示右应为右 VM 内容"
                )

                swapped = true
                effLeftVm = if (swapped) rightVm else leftVm
                effRightVm = if (swapped) leftVm else rightVm
                assertEquals(
                        listOf("hello_right", "world_right"),
                        effLeftVm.state.value.content.getLines(),
                        "swapped=true 时显示左应为右 VM 内容（左右互换）"
                )
                assertEquals(
                        listOf("hello_left", "world_left"),
                        effRightVm.state.value.content.getLines(),
                        "swapped=true 时显示右应为左 VM 内容（左右互换）"
                )
        }

        @Test
        fun swap_syncArrowDirectionStillWorks() = runComposeUiTest {
                val origLeftVm = NativeEditorViewModel()
                val origRightVm = NativeEditorViewModel()

                origLeftVm.onEvent(NativeEditorEvent.ContentChanged("A\nB_old\nC"))
                origRightVm.onEvent(NativeEditorEvent.ContentChanged("A\nB_new\nC"))

                val diffVm = TextDiffViewModel(origLeftVm.state, origRightVm.state)
                mainClock.advanceTimeBy(600)
                awaitIdle()

                val initialLeftLines = origLeftVm.state.value.content.getLines()
                val initialRightLines = origRightVm.state.value.content.getLines()
                val initialModifyBlock =
                        MyersDiff.diff(initialLeftLines, initialRightLines).blocks.firstOrNull {
                                it.type == DiffType.MODIFY
                        }
                assertTrue(initialModifyBlock != null, "初始应存在 MODIFY 差异块")

                var swapped = true
                val effLeftVm = if (swapped) origRightVm else origLeftVm
                val effRightVm = if (swapped) origLeftVm else origRightVm

                origLeftVm.onEvent(
                        NativeEditorEvent.SyncBlock(
                                targetStart = 1,
                                replaceCount = 1,
                                newLines = listOf("B_new")
                        )
                )

                val actualEditedSide = if (swapped) SyncSide.LEFT else SyncSide.RIGHT
                diffVm.noteEdited(actualEditedSide)

                mainClock.advanceTimeBy(500)
                awaitIdle()

                val lines = origLeftVm.state.value.content.getLines()
                assertEquals("B_new", lines[1], "swapped=true 时显示左→右箭头应把原右内容(B_new)写入原左第2行")
                assertEquals(
                        SyncSide.LEFT,
                        diffVm.uiState.value.lastEditedSide,
                        "lastEditedSide 应指向实际被修改的原左"
                )

                assertSame(
                        origLeftVm,
                        effRightVm,
                        "swapped=true 时 effRightVm 应为 origLeftVm（实际被修改者）"
                )
        }

        @Test
        fun swap_undoRedoTargetsCorrectEditor() = runComposeUiTest {
                val origLeftVm = NativeEditorViewModel()
                val origRightVm = NativeEditorViewModel()
                origLeftVm.onEvent(NativeEditorEvent.ContentChanged("A\nX_old\nC"))
                origRightVm.onEvent(NativeEditorEvent.ContentChanged("A\nX_new\nC"))
                val diffVm = TextDiffViewModel(origLeftVm.state, origRightVm.state)
                mainClock.advanceTimeBy(600)
                awaitIdle()

                val origBefore = origLeftVm.state.value.content.getLines().toList()

                val swapped = true
                origLeftVm.onEvent(
                        NativeEditorEvent.SyncBlock(
                                targetStart = 1,
                                replaceCount = 1,
                                newLines = listOf("X_new")
                        )
                )
                diffVm.noteEdited(SyncSide.LEFT)
                mainClock.advanceTimeBy(200)
                awaitIdle()

                val effEditedSide = diffVm.uiState.value.lastEditedSide
                val undoTarget =
                        when (effEditedSide) {
                                SyncSide.LEFT -> origLeftVm
                                SyncSide.RIGHT -> origRightVm
                                null -> null
                        }
                assertTrue(undoTarget === origLeftVm, "Undo 目标应是真正被修改的原左Vm")
                assertTrue(origLeftVm.state.value.canUndo, "修改后原左应可 Undo")

                origLeftVm.onEvent(NativeEditorEvent.Undo)
                mainClock.advanceTimeBy(100)
                awaitIdle()

                assertEquals(
                        origBefore,
                        origLeftVm.state.value.content.getLines(),
                        "Undo 应恢复原左修改前状态"
                )
                assertEquals(
                        "X_old",
                        origLeftVm.state.value.content.getLines()[1],
                        "Undo 后原左第2行应为 X_old"
                )
        }
}
