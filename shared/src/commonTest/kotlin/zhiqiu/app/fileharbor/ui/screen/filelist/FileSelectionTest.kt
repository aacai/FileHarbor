package zhiqiu.app.fileharbor.ui.screen.filelist

import kotlin.test.Test
import kotlin.test.assertEquals

class FileSelectionTest {
    private val files = listOf("a", "b", "c", "d")

    @Test
    fun tapDependsOnModeAndDesktopModifiers() {
        assertEquals(FileTap.Open, fileTap(false, false))
        assertEquals(FileTap.Focus, fileTap(false, true))
        assertEquals(FileTap.Toggle, fileTap(true, false))
        assertEquals(FileTap.Toggle, fileTap(false, true, toggleModifier = true))
        assertEquals(FileTap.Range, fileTap(false, true, rangeModifier = true))
    }

    @Test
    fun longPressTargetsOnlyVisibleSelectionOrPressedItem() {
        assertEquals(listOf("d"), selectionTargets(files, emptySet(), "d") { it })
        assertEquals(listOf("a", "c"), selectionTargets(files, setOf("c", "a", "hidden"), "d") { it })
        assertEquals(emptyList(), selectionTargets(files, setOf("hidden"), "b") { it })
    }

    @Test
    fun swipeSelectThenTapToRemove() {
        val first = toggleRange(files, emptySet(), null, "a") { it }
        val range = toggleRange(files, first, "a", "c") { it }
        assertEquals(setOf("a", "b", "c"), range)
        assertEquals(setOf("a", "c"), togglePath(range, "b"))
        assertEquals(emptySet(), togglePath(first, "a"))
    }
}
