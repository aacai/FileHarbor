package zhiqiu.app.fileobservers.ui.screen.textdiff

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import zhiqiu.app.fileobservers.core.diff.BlockSyncAction
import zhiqiu.app.fileobservers.core.diff.DiffType
import zhiqiu.app.fileobservers.core.diff.MyersDiff
import zhiqiu.app.fileobservers.core.diff.SyncSide
import zhiqiu.app.fileobservers.core.diff.SyncTarget
import zhiqiu.app.fileobservers.core.diff.buildSideProjections
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.buffer.LineBuffer
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorEvent
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorViewModel

@OptIn(ExperimentalTestApi::class)
class TextDiffUIAlignTest {

        @Test
        fun modifyRow_bothSidesHaveContentOnSameDisplayLine_TR2_2() = runComposeUiTest {
                val leftVm = NativeEditorViewModel()
                val rightVm = NativeEditorViewModel()

                val leftContent = LineBuffer("A\n文件操作辅助类 v1\nC")
                val rightContent = LineBuffer("A\n文件操作辅助类 v2\nC")

                leftVm.onEvent(
                        NativeEditorEvent.ContentChanged(leftContent.getLines().joinToString("\n"))
                )
                rightVm.onEvent(
                        NativeEditorEvent.ContentChanged(rightContent.getLines().joinToString("\n"))
                )

                val diffVm = TextDiffViewModel(leftVm.state, rightVm.state)

                mainClock.advanceTimeBy(500)
                awaitIdle()

                val leftLines = leftVm.state.value.content.getLines()
                val rightLines = rightVm.state.value.content.getLines()
                val diffResult = MyersDiff.diff(leftLines, rightLines)

                val (leftProj, rightProj) =
                        buildSideProjections(diffResult.ops, leftLines, rightLines)

                assertEquals(leftProj.displayLines.size, rightProj.displayLines.size)
                assertEquals(3, leftProj.displayLines.size)

                assertNotNull(leftProj.displayLines[1], "MODIFY 行左侧不应为 null/gap")
                assertNotNull(rightProj.displayLines[1], "MODIFY 行右侧不应为 null/gap")
                assertEquals("文件操作辅助类 v1", leftProj.displayLines[1])
                assertEquals("文件操作辅助类 v2", rightProj.displayLines[1])

                assertEquals(
                        leftProj.realToDisplay[1],
                        rightProj.realToDisplay[1],
                        "MODIFY 行左右真实行应映射到同一显示行"
                )
        }

        @Test
        fun syncModifyLeftToRight_modifyBlockDisappears_TR2_3() = runComposeUiTest {
                val leftVm = NativeEditorViewModel()
                val rightVm = NativeEditorViewModel()

                val leftContent = LineBuffer("A\n文件操作辅助类 v1\nC")
                val rightContent = LineBuffer("A\n文件操作辅助类 v2\nC")

                leftVm.onEvent(
                        NativeEditorEvent.ContentChanged(leftContent.getLines().joinToString("\n"))
                )
                rightVm.onEvent(
                        NativeEditorEvent.ContentChanged(rightContent.getLines().joinToString("\n"))
                )

                val diffVm = TextDiffViewModel(leftVm.state, rightVm.state)

                mainClock.advanceTimeBy(500)
                awaitIdle()

                val initialLeft = leftVm.state.value.content.getLines()
                val initialRight = rightVm.state.value.content.getLines()
                val initialBlocks = MyersDiff.diff(initialLeft, initialRight).blocks
                val initialModifyCount = initialBlocks.count { it.type == DiffType.MODIFY }
                assertEquals(1, initialModifyCount, "初始应有 1 个 MODIFY 块")

                val syncAction =
                        BlockSyncAction(
                                arrowSide = SyncSide.LEFT,
                                srcLines = 1..1,
                                target = SyncTarget.Replace(1..1)
                        )
                val syncEvent = buildSyncBlock(leftVm, syncAction)
                rightVm.onEvent(syncEvent)
                diffVm.noteEdited(SyncSide.RIGHT)

                mainClock.advanceTimeBy(800)
                awaitIdle()

                val afterSyncLeft = leftVm.state.value.content.getLines()
                val afterSyncRight = rightVm.state.value.content.getLines()
                val afterSyncBlocks = MyersDiff.diff(afterSyncLeft, afterSyncRight).blocks
                val modifyCountAfter = afterSyncBlocks.count { it.type == DiffType.MODIFY }
                assertEquals(0, modifyCountAfter, "同步后 MODIFY 块数量应为 0")
        }

        @Test
        fun undo_afterSyncModify_restoresModifyBlock() = runComposeUiTest {
                val leftVm = NativeEditorViewModel()
                val rightVm = NativeEditorViewModel()

                val leftContent = LineBuffer("A\n文件操作辅助类 v1\nC")
                val rightContent = LineBuffer("A\n文件操作辅助类 v2\nC")

                leftVm.onEvent(
                        NativeEditorEvent.ContentChanged(leftContent.getLines().joinToString("\n"))
                )
                rightVm.onEvent(
                        NativeEditorEvent.ContentChanged(rightContent.getLines().joinToString("\n"))
                )

                val diffVm = TextDiffViewModel(leftVm.state, rightVm.state)

                mainClock.advanceTimeBy(500)
                awaitIdle()

                val syncAction =
                        BlockSyncAction(
                                arrowSide = SyncSide.LEFT,
                                srcLines = 1..1,
                                target = SyncTarget.Replace(1..1)
                        )
                val syncEvent = buildSyncBlock(leftVm, syncAction)
                rightVm.onEvent(syncEvent)
                diffVm.noteEdited(SyncSide.RIGHT)

                mainClock.advanceTimeBy(800)
                awaitIdle()

                val afterSyncLeft = leftVm.state.value.content.getLines()
                val afterSyncRight = rightVm.state.value.content.getLines()
                val afterSyncBlocks = MyersDiff.diff(afterSyncLeft, afterSyncRight).blocks
                assertEquals(0, afterSyncBlocks.count { it.type == DiffType.MODIFY })

                rightVm.onEvent(NativeEditorEvent.Undo)
                mainClock.advanceTimeBy(500)
                awaitIdle()

                val afterUndoLeft = leftVm.state.value.content.getLines()
                val afterUndoRight = rightVm.state.value.content.getLines()
                val afterUndoBlocks = MyersDiff.diff(afterUndoLeft, afterUndoRight).blocks
                val modifyCountAfterUndo = afterUndoBlocks.count { it.type == DiffType.MODIFY }
                assertEquals(1, modifyCountAfterUndo, "Undo 后应恢复 1 个 MODIFY 块")
        }

        private fun buildSyncBlock(
                vm: NativeEditorViewModel,
                action: BlockSyncAction,
        ): NativeEditorEvent.SyncBlock {
                val srcLines = vm.state.value.content.getLines()
                val texts =
                        srcLines.subList(
                                        action.srcLines.first,
                                        (action.srcLines.last + 1).coerceAtMost(srcLines.size)
                                )
                                .toList()
                val (start, replaceCount) =
                        when (val t = action.target) {
                                is SyncTarget.Replace -> t.range.first to t.range.count()
                                is SyncTarget.Insert -> t.atLine to 0
                        }
                return NativeEditorEvent.SyncBlock(start, replaceCount, texts)
        }
}
