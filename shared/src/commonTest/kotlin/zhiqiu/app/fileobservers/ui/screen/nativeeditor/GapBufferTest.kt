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
}
