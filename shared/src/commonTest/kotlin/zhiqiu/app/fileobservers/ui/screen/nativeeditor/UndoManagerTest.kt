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
        // 纯插入型（newText 比 oldText 长）同行连续输入合并为一条
        manager.push(EditOp.Single(0, "", "a"))
        manager.push(EditOp.Single(0, "a", "ab"))
        manager.push(EditOp.Single(0, "ab", "abc"))
        // 合并为一条：撤销回到最初空串
        val op = manager.undo() as EditOp.Single
        assertEquals("", op.oldText)
        assertEquals("abc", op.newText)
        assertNull(manager.undo())
    }

    @Test
    fun testConsecutiveDeletionNotMerged() {
        val manager = UndoManager()
        // 删除型（newText 比 oldText 短）不合并：每次退格独立，保证可逐步撤销且光标不乱跳
        manager.push(EditOp.Single(0, "abcd", "abc"))
        manager.push(EditOp.Single(0, "abc", "ab"))
        manager.push(EditOp.Single(0, "ab", "a"))
        // 栈深度 == 删除次数，撤销顺序逐次还原上一行
        assertEquals("ab", (manager.undo() as EditOp.Single).oldText)
        assertEquals("abc", (manager.undo() as EditOp.Single).oldText)
        assertEquals("abcd", (manager.undo() as EditOp.Single).oldText)
        assertNull(manager.undo())
    }

    @Test
    fun testInsertionThenDeletionNoMerge() {
        val manager = UndoManager()
        manager.push(EditOp.Single(0, "", "abc")) // 插入型
        manager.push(EditOp.Single(0, "abc", "ab")) // 删除型，跨类型不合并
        assertEquals("abc", (manager.undo() as EditOp.Single).oldText)
        assertEquals("", (manager.undo() as EditOp.Single).oldText)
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
