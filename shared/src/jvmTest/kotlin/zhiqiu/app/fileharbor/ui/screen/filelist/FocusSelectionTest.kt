package zhiqiu.app.fileharbor.ui.screen.filelist

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

/** 桌面单击聚焦：旧多选/锚点被清掉，仅目标项保留选中背景。 */
class FocusSelectionTest {

    @Test
    fun focusEntry_keepsOnlyClickedPath() {
        val panel = PanelState(
            path = "/work",
            selectedFiles = setOf("/work/a", "/work/b"),
            isMultiSelectMode = true,
            swipeAnchorPath = "/work/a",
            lastOpenedPath = "/work/a",
        )

        val focused = focusEntry(panel, "/work/b")

        assertEquals(setOf("/work/b"), focused.selectedFiles)
        assertFalse(focused.isMultiSelectMode)
        assertNull(focused.swipeAnchorPath)
        assertNull(focused.lastOpenedPath)
    }
}
