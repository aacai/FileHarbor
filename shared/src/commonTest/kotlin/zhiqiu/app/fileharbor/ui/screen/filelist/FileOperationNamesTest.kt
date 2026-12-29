package zhiqiu.app.fileharbor.ui.screen.filelist

import kotlin.test.*

class FileOperationNamesTest {
    @Test fun originalOrderAndLastExtension() {
        assertEquals("report.v2_3.pdf", batchFileName("report.v2.pdf", 2, DefaultRenameTemplate))
        assertEquals(".env-1", batchFileName(".env", 0, "{S}-{Index}"))
    }

    @Test fun extensionlessFilesAndFoldersDoNotGainADot() {
        assertEquals("Nested_1", batchFileName("Nested", 0, DefaultRenameTemplate))
        assertEquals(".env_2", batchFileName(".env", 1, DefaultRenameTemplate))
        assertEquals("README.", batchFileName("README", 2, "{S}."))
    }

    @Test fun childNamesCannotEscape() {
        listOf("", "  ", ".", "..", "/abs", "../file", "a/b", "a\u0000b").forEach {
            assertFalse(isChildName(it), it)
        }
        assertTrue(isChildName("资料 1.txt"))
    }

    @Test fun keepBothKeepsExtension() {
        assertEquals("archive.tar (2).gz", numberedSibling("archive.tar.gz", false, 2))
        assertEquals("a.b (1)", numberedSibling("a.b", true, 1))
        assertEquals(".env (1)", numberedSibling(".env", false, 1))
    }

    @Test fun pathsCompareWholeSegments() {
        assertTrue(isSameOrDescendant("/a/b", "/a"))
        assertTrue(isSameOrDescendant("/a", "/a"))
        assertFalse(isSameOrDescendant("/ab", "/a"))
    }
}
