package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlin.test.Test
import kotlin.test.assertEquals

class SelectionDragTest {

    @Test
    fun preferHome_keepsLineInsidePaddedBand() {
        // home 顶 100、行高 40 → 带 [88, 152]
        assertEquals(
                3,
                preferHomeLineIfNear(
                        rawLine = 4,
                        homeLine = 3,
                        pointerYInViewport = 135f,
                        homeLineTopY = 100f,
                        lineHeightPx = 40f,
                        lastIndex = 20
                )
        )
    }

    @Test
    fun preferHome_followsRawWhenClearlyOutside() {
        assertEquals(
                5,
                preferHomeLineIfNear(
                        rawLine = 5,
                        homeLine = 3,
                        pointerYInViewport = 200f,
                        homeLineTopY = 100f,
                        lineHeightPx = 40f,
                        lastIndex = 20
                )
        )
    }

    @Test
    fun preferHome_ignoredWhenNoHome() {
        assertEquals(
                7,
                preferHomeLineIfNear(
                        rawLine = 7,
                        homeLine = -1,
                        pointerYInViewport = 0f,
                        homeLineTopY = 0f,
                        lineHeightPx = 40f,
                        lastIndex = 20
                )
        )
    }
}
