package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** UndoManager 测试。验证行级增量撤销/重做栈的正确性。 */
class UndoManagerTest {

    @Test
    fun testInitialState() {
        val manager = UndoManager()
        assertFalse(manager.canUndo)
        assertFalse(manager.canRedo)
    }

    @Test
    fun testPushAndUndo() {
        val manager = UndoManager()
        manager.push(EditOp.Single(0, "old", "new"))
        assertTrue(manager.canUndo)
        assertFalse(manager.canRedo)

        val op = manager.undo() as EditOp.Single
        assertEquals("old", op.oldText)
        assertEquals("new", op.newText)
        assertFalse(manager.canUndo)
        assertTrue(manager.canRedo)
    }

    @Test
    fun testUndoEmpty() {
        val manager = UndoManager()
        assertNull(manager.undo())
    }

    @Test
    fun testRedo() {
        val manager = UndoManager()
        manager.push(EditOp.Single(0, "old", "new"))
        manager.undo()
        val op = manager.redo() as EditOp.Single
        assertEquals("new", op.newText)
        assertTrue(manager.canUndo)
        assertFalse(manager.canRedo)
    }

    @Test
    fun testRedoEmpty() {
        val manager = UndoManager()
        assertNull(manager.redo())
    }

    @Test
    fun testPushClearsRedo() {
        val manager = UndoManager()
        manager.push(EditOp.Single(0, "a", "b"))
        manager.undo()
        assertTrue(manager.canRedo)
        manager.push(EditOp.Single(0, "b", "c"))
        assertFalse(manager.canRedo)
    }

    @Test
    fun testMaxStackSize() {
        val manager = UndoManager(maxStackSize = 3)
        manager.push(EditOp.Single(0, "a0", "a1"))
        manager.push(EditOp.Single(1, "b0", "b1"))
        manager.push(EditOp.Single(2, "c0", "c1"))
        manager.push(EditOp.Single(3, "d0", "d1"))
        // 仅保留最近 3 条（行 1/2/3）
        assertEquals(3, (manager.undo() as EditOp.Single).lineIndex)
        assertEquals(2, (manager.undo() as EditOp.Single).lineIndex)
        assertEquals(1, (manager.undo() as EditOp.Single).lineIndex)
        assertNull(manager.undo())
    }

    @Test
    fun testConsecutiveSingleMerged() {
        val manager = UndoManager()
        manager.push(EditOp.Single(0, "s", "a"))
        manager.push(EditOp.Single(0, "a", "ab"))
        manager.push(EditOp.Single(0, "ab", "abc"))
        // 同行连续输入合并为一条：撤销回到最初 "s"
        val op = manager.undo() as EditOp.Single
        assertEquals("s", op.oldText)
        assertEquals("abc", op.newText)
        assertNull(manager.undo())
    }

    @Test
    fun testMultipleUndoRedo() {
        val manager = UndoManager()
        manager.push(EditOp.Single(0, "s0", "s1"))
        manager.push(EditOp.Single(1, "s1", "s2"))
        manager.push(EditOp.Single(2, "s2", "s3"))

        assertEquals(2, (manager.undo() as EditOp.Single).lineIndex)
        assertEquals(1, (manager.undo() as EditOp.Single).lineIndex)
        assertEquals(0, (manager.undo() as EditOp.Single).lineIndex)

        // redo 栈按撤销相反顺序出栈：0 -> 1 -> 2
        assertEquals(0, (manager.redo() as EditOp.Single).lineIndex)
        assertEquals(1, (manager.redo() as EditOp.Single).lineIndex)
        assertEquals(2, (manager.redo() as EditOp.Single).lineIndex)
        assertNull(manager.redo())
    }

    @Test
    fun testCancelUndoRestoresStack() {
        val manager = UndoManager()
        manager.push(EditOp.Single(0, "a", "b"))
        val op = manager.undo() as EditOp.Single
        manager.cancelUndo(op)
        assertTrue(manager.canUndo)
        assertFalse(manager.canRedo)
        assertEquals("a", (manager.undo() as EditOp.Single).oldText)
    }

    @Test
    fun testClear() {
        val manager = UndoManager()
        manager.push(EditOp.Single(0, "a", "b"))
        manager.clear()
        assertFalse(manager.canUndo)
        assertFalse(manager.canRedo)
    }
}
