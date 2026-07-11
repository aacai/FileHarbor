package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** UndoManager 测试。 验证撤销/重做栈的正确性。 */
class UndoManagerTest {

    @Test
    fun testInitialState() {
        val manager = UndoManager()
        assertFalse(manager.canUndo)
        assertFalse(manager.canRedo)
    }

    @Test
    fun testPushState() {
        val manager = UndoManager()
        manager.pushState("state1")
        assertTrue(manager.canUndo)
        assertFalse(manager.canRedo)
    }

    @Test
    fun testUndo() {
        val manager = UndoManager()
        manager.pushState("state1")
        manager.pushState("state2")

        val result = manager.undo("current")
        assertEquals("state2", result)
        assertTrue(manager.canUndo)
        assertTrue(manager.canRedo)
    }

    @Test
    fun testUndoEmpty() {
        val manager = UndoManager()
        val result = manager.undo("current")
        assertNull(result)
    }

    @Test
    fun testRedo() {
        val manager = UndoManager()
        manager.pushState("state1")
        manager.pushState("state2")
        manager.undo("current")

        val result = manager.redo("current")
        assertEquals("current", result)
        assertTrue(manager.canUndo)
        assertFalse(manager.canRedo)
    }

    @Test
    fun testRedoEmpty() {
        val manager = UndoManager()
        val result = manager.redo("current")
        assertNull(result)
    }

    @Test
    fun testPushStateClearsRedoStack() {
        val manager = UndoManager()
        manager.pushState("state1")
        manager.pushState("state2")
        manager.undo("current")
        assertTrue(manager.canRedo)

        manager.pushState("state3")
        assertFalse(manager.canRedo)
    }

    @Test
    fun testMaxStackSize() {
        val manager = UndoManager(maxStackSize = 3)
        manager.pushState("state1")
        manager.pushState("state2")
        manager.pushState("state3")
        manager.pushState("state4")

        // 栈大小为 3，state1 被移除，保留 state2, state3, state4
        // undo 从栈顶开始返回
        assertEquals("state4", manager.undo("current"))
        assertEquals("state3", manager.undo("state4"))
        assertEquals("state2", manager.undo("state3"))
        assertNull(manager.undo("state2"))
    }

    @Test
    fun testDuplicateStateNotPushed() {
        val manager = UndoManager()
        manager.pushState("state1")
        manager.pushState("state1") // 重复状态不应该被推入

        assertEquals("state1", manager.undo("current"))
        assertNull(manager.undo("state1"))
    }

    @Test
    fun testMultipleUndoRedo() {
        val manager = UndoManager()
        manager.pushState("state1")
        manager.pushState("state2")
        manager.pushState("state3")

        assertEquals("state3", manager.undo("current"))
        assertEquals("state2", manager.undo("state3"))
        assertEquals("state1", manager.undo("state2"))

        assertEquals("state2", manager.redo("state1"))
        assertEquals("state3", manager.redo("state2"))
        assertEquals("current", manager.redo("state3"))
    }
}
