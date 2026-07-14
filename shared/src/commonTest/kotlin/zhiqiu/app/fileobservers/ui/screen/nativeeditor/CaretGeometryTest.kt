package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlin.test.Test
import kotlin.test.assertEquals

class CaretGeometryTest {
    @Test
    fun withinLayout_usesCursorRect() {
        val x =
            caretXBeforeScroll(
                column = 3,
                textLength = 10,
                layoutLength = 10,
                cursorRectLeft = { it * 10f },
                charWidth = 10f,
            )
        assertEquals(30f, x)
    }

    @Test
    fun beyondStaleLayout_extrapolatesByCharWidth() {
        // layout 仍是长度 23，光标已到 28：应在行末测量值上再外推 5 个字宽
        val x =
            caretXBeforeScroll(
                column = 28,
                textLength = 28,
                layoutLength = 23,
                cursorRectLeft = { safe ->
                    require(safe in 0..23)
                    safe * 8f
                },
                charWidth = 8f,
            )
        assertEquals(23 * 8f + 5 * 8f, x)
    }

    @Test
    fun columnClampedToTextLength() {
        val x =
            caretXBeforeScroll(
                column = 100,
                textLength = 5,
                layoutLength = 5,
                cursorRectLeft = { it * 7f },
                charWidth = 7f,
            )
        assertEquals(35f, x)
    }

    @Test
    fun emptyLayout_extrapolatesFromZero() {
        val x =
            caretXBeforeScroll(
                column = 3,
                textLength = 3,
                layoutLength = 0,
                cursorRectLeft = { safe ->
                    require(safe == 0)
                    0f
                },
                charWidth = 10f,
            )
        assertEquals(30f, x)
    }
}
