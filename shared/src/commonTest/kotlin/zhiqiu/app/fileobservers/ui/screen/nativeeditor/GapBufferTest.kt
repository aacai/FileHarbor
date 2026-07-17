package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlin.test.Test
import kotlin.test.assertEquals

class GapBufferTest {
    @Test
    fun deleteMiddleLine_keepsRemainingLinesReadable() {
        val buf = GapBuffer()
        buf.insertLine(0, "line1")
        buf.insertLine(1, "mid")
        buf.insertLine(2, "line2")

        buf.deleteLine(1)

        assertEquals(2, buf.size)
        assertEquals("line1", buf.getLine(0))
        assertEquals("line2", buf.getLine(1))
        assertEquals(listOf("line1", "line2"), buf.getLines())
    }

    @Test
    fun insertDeleteRoundTrip_matchesLineBufferEnterUndo() {
        val buf = GapBuffer()
        buf.insertLine(0, "line1")
        buf.insertLine(1, "line2")
        buf.setLine(0, "lin")
        buf.insertLine(1, "e1")

        assertEquals(listOf("lin", "e1", "line2"), buf.getLines())

        buf.setLine(0, "line1")
        buf.deleteLine(1)

        assertEquals(2, buf.size)
        assertEquals("line1", buf.getLine(0))
        assertEquals("line2", buf.getLine(1))
    }

    @Test
    fun insertInMiddleWithSmallGap_doesNotCorruptRightSide() {
        // 默认容量 32：先塞满左侧 20 行（gap 仅剩 12），再在中间插行，
        // moveCount(16) > gapSize(12) 会触发源/目标重叠；正向拷贝会把右侧写成 null。
        val buf = GapBuffer()
        repeat(20) { i ->
            buf.insertLine(i, "line-$i-xxxxxxxx")
        }
        buf.setLine(3, "line-")
        buf.insertLine(4, "3-xxxxxxxx")

        assertEquals(21, buf.size)
        assertEquals("line-", buf.getLine(3))
        assertEquals("3-xxxxxxxx", buf.getLine(4))
        assertEquals("line-4-xxxxxxxx", buf.getLine(5))
        assertEquals("line-19-xxxxxxxx", buf.getLine(20))
        assertEquals(21, buf.getLines().size)
    }
}
