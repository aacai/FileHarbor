package zhiqiu.app.fileharbor.core.util

import kotlin.test.Test
import kotlin.test.assertEquals

class FileOrderingTest {
    private data class Entry(val name: String, val directory: Boolean, val size: Long, val modified: Long)
    private val entries = listOf(
        Entry("a", false, 40, 10), Entry("z", true, 0, 0),
        Entry("A", false, 10, 20), Entry("b", false, 20, 30),
    )

    private fun names(field: SortField, order: SortOrder) = entries.sortedWith(
        fileOrdering(SortConfig(field, order), Entry::directory, Entry::name, Entry::size, Entry::modified)
    ).map { it.name }

    @Test
    fun namesUseCaseSensitiveTieBreak() {
        assertEquals(listOf("z", "A", "a", "b"), names(SortField.NAME, SortOrder.ASCENDING))
        assertEquals(listOf("z", "b", "a", "A"), names(SortField.NAME, SortOrder.DESCENDING))
    }

    @Test
    fun descendingNumericFieldsKeepFoldersFirst() {
        assertEquals(listOf("z", "a", "b", "A"), names(SortField.SIZE, SortOrder.DESCENDING))
        assertEquals(listOf("z", "b", "A", "a"), names(SortField.LAST_MODIFIED, SortOrder.DESCENDING))
    }
}
