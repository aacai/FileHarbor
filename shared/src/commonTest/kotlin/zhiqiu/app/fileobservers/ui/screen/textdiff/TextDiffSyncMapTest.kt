package zhiqiu.app.fileobservers.ui.screen.textdiff

import zhiqiu.app.fileobservers.core.diff.BlockSyncAction
import zhiqiu.app.fileobservers.core.diff.DiffBlock
import zhiqiu.app.fileobservers.core.diff.DiffResult
import zhiqiu.app.fileobservers.core.diff.DiffType
import zhiqiu.app.fileobservers.core.diff.LineMapping
import zhiqiu.app.fileobservers.core.diff.MyersDiff
import zhiqiu.app.fileobservers.core.diff.SyncSide
import zhiqiu.app.fileobservers.core.diff.SyncTarget
import kotlinx.coroutines.flow.MutableStateFlow
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorState
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.buffer.LineBuffer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 验证整块同步动作映射：每个 diff 块收敛为至多 2 个 [BlockSyncAction]（FR-001/FR-008），
 * 且 [insertLineAt] 仍按预期插入。
 */
class TextDiffSyncMapTest {

    private fun resultOf(blocks: List<DiffBlock>): DiffResult =
        DiffResult(blocks, LineMapping.fromEqualRanges(emptyList(), emptyList(), 0, 0))

    private fun block(
        type: DiffType,
        left: IntRange,
        right: IntRange,
        anchor: Int = -1,
    ): DiffBlock = DiffBlock(type, left, right, anchor = anchor)

    @Test
    fun nullResult_noActions() {
        assertEquals(emptyList<BlockSyncAction>(), textDiffSyncActions(null))
    }

    @Test
    fun modifyBlock_twoArrowsBothDirections() {
        val result = resultOf(listOf(block(DiffType.MODIFY, 5..7, 10..12)))
        val actions = textDiffSyncActions(result)
        assertEquals(2, actions.size)
        assertEquals(
            BlockSyncAction(SyncSide.LEFT, 5..7, SyncTarget.Replace(10..12)),
            actions.first { it.arrowSide == SyncSide.LEFT },
        )
        assertEquals(
            BlockSyncAction(SyncSide.RIGHT, 10..12, SyncTarget.Replace(5..7)),
            actions.first { it.arrowSide == SyncSide.RIGHT },
        )
    }

    @Test
    fun deleteBlock_oneLeftArrowInsertToRight() {
        val result = resultOf(listOf(block(DiffType.DELETE, 3..5, IntRange.EMPTY, anchor = 8)))
        val actions = textDiffSyncActions(result)
        assertEquals(1, actions.size)
        assertEquals(
            BlockSyncAction(SyncSide.LEFT, 3..5, SyncTarget.Insert(8)),
            actions[0],
        )
    }

    @Test
    fun insertBlock_oneRightArrowInsertToLeft() {
        val result = resultOf(listOf(block(DiffType.INSERT, IntRange.EMPTY, 4..6, anchor = 2)))
        val actions = textDiffSyncActions(result)
        assertEquals(1, actions.size)
        assertEquals(
            BlockSyncAction(SyncSide.RIGHT, 4..6, SyncTarget.Insert(2)),
            actions[0],
        )
    }

    @Test
    fun equalBlock_noArrow() {
        val result = resultOf(listOf(block(DiffType.EQUAL, 0..2, 0..2)))
        assertEquals(emptyList<BlockSyncAction>(), textDiffSyncActions(result))
    }

    @Test
    fun mixedBlocks_countsAggregate() {
        val result =
            resultOf(
                listOf(
                    block(DiffType.MODIFY, 5..7, 10..12),
                    block(DiffType.DELETE, 20..21, IntRange.EMPTY, anchor = 30),
                )
            )
        val actions = textDiffSyncActions(result)
        // MODIFY 双向各 1 + DELETE 单向 1 = 3，而非逐行 5 个
        assertEquals(3, actions.size)
        assertEquals(2, actions.count { it.arrowSide == SyncSide.LEFT })
        assertEquals(1, actions.count { it.arrowSide == SyncSide.RIGHT })
    }

    @Test
    fun leftHasExtraLines_singleBlockArrowCoversAll() {
        // 左侧多了两行（索引 5、6），右侧无对应：应为单个 DELETE 块，一次性整块箭头
        val left = listOf("1", "2", "3", "4", "5", "6", "7", "8")
        val right = listOf("1", "2", "3", "4", "5", "8")
        val actions = textDiffSyncActions(MyersDiff.diff(left, right))
        val leftActions = actions.filter { it.arrowSide == SyncSide.LEFT }
        assertEquals(1, leftActions.size)
        // 该块覆盖所有左侧独有行，且目标为插入到右侧（而非逐行 2 个箭头）
        assertTrue(leftActions[0].target is SyncTarget.Insert)
        assertEquals(2, leftActions[0].srcLines.count())
    }

    @Test
    fun insertLineAt_insertsAtCorrectPosition() {
        val lines = listOf("a", "b", "c")
        val out = insertLineAt(lines, 1, "x")
        assertEquals(listOf("a", "x", "b", "c"), out)
    }

    @Test
    fun insertLineAt_clampsToBounds() {
        val lines = listOf("a", "b")
        assertEquals(listOf("a", "b", "x"), insertLineAt(lines, 99, "x"))
        assertEquals(listOf("x", "a", "b"), insertLineAt(lines, -5, "x"))
    }

    @Test
    fun noteEdited_updatesLastEditedSideForToolbarUndoRedoDirection() {
        // Diff 工具栏 Undo/Redo 定向（FR-006）：noteEdited 记录最近被写入的一侧
        val vm =
            TextDiffViewModel(
                leftState = MutableStateFlow(NativeEditorState(content = LineBuffer(""))),
                rightState = MutableStateFlow(NativeEditorState(content = LineBuffer(""))),
            )
        assertEquals(null, vm.uiState.value.lastEditedSide)
        vm.noteEdited(SyncSide.RIGHT)
        assertEquals(SyncSide.RIGHT, vm.uiState.value.lastEditedSide)
        vm.noteEdited(SyncSide.LEFT)
        assertEquals(SyncSide.LEFT, vm.uiState.value.lastEditedSide)
    }
}
