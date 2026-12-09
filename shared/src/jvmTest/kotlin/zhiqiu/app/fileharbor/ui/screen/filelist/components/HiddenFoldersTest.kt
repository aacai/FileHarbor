package zhiqiu.app.fileharbor.ui.screen.filelist.components

import zhiqiu.app.fileharbor.core.util.FileUtils
import zhiqiu.app.fileharbor.core.util.SortField
import zhiqiu.app.fileharbor.core.util.SortOrder
import zhiqiu.app.fileharbor.domain.model.FileInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** 隐藏项混排规则：不分组、不另起标题，仅用浅色区分；排序保持目录优先 + 文件名。 */
class HiddenFoldersTest {

    private fun file(name: String, isDirectory: Boolean) =
        FileInfo(
            name = name,
            path = "/work/$name",
            size = 0L,
            lastModified = 0L,
            isDirectory = isDirectory,
            mimeType = "",
        )

    @Test
    fun hiddenFilesAndFoldersAreMarked() {
        assertTrue(isHiddenEntry(file(".git", true)))
        assertTrue(isHiddenEntry(file(".env", false)))
        assertFalse(isHiddenEntry(file("..", true)))
        assertFalse(isHiddenEntry(file("src", true)))
        assertFalse(isHiddenEntry(file("README.md", false)))
    }

    @Test
    fun inlineExpanderAppearsAfterFirstThreeHiddenFolders() {
        val files = listOf(
            file("..", true),
            file(".a", true),
            file(".b", true),
            file(".c", true),
            file(".d", true),
            file(".e", true),
            file("Normal", true),
            file(".env", false),
            file("note.txt", false),
        )

        val firstPage = buildFileListDisplayItems(files, 3)
        assertEquals(
            listOf("..", ".a", ".b", ".c", "Normal", ".env", "note.txt"),
            firstPage.filterIsInstance<FileListDisplayItem.Entry>().map { it.file.name },
        )
        assertEquals(1, firstPage.count { it is FileListDisplayItem.ExpandHiddenFolders })

        val nextPage = buildFileListDisplayItems(files, 6)
        assertEquals(
            files.map { it.name },
            nextPage.filterIsInstance<FileListDisplayItem.Entry>().map { it.file.name },
        )
        assertEquals(0, nextPage.count { it is FileListDisplayItem.ExpandHiddenFolders })
        assertEquals(1, nextPage.count { it is FileListDisplayItem.CollapseHiddenFolders })
    }

    @Test
    fun expanderSitsBetweenShownHiddenFoldersAndNormalItems() {
        val files = listOf(
            file(".a", true),
            file(".b", true),
            file(".c", true),
            file(".d", true),
            file("Normal", true),
            file("note.txt", false),
        )

        val items = buildFileListDisplayItems(files, 3)

        assertEquals(
            listOf(".a", ".b", ".c", "expand", "Normal", "note.txt"),
            items.map {
                when (it) {
                    is FileListDisplayItem.Entry -> it.file.name
                    FileListDisplayItem.ExpandHiddenFolders -> "expand"
                    FileListDisplayItem.CollapseHiddenFolders -> "collapse"
                }
            },
        )
    }

    @Test
    fun hiddenFolderVisibleCountDoublesAndHalves() {
        assertEquals(6, nextHiddenFoldersVisibleCount(3))
        assertEquals(12, nextHiddenFoldersVisibleCount(6))
        assertEquals(24, nextHiddenFoldersVisibleCount(12))
        assertEquals(6, nextHiddenFoldersVisibleCount(0))
        assertEquals(Int.MAX_VALUE, nextHiddenFoldersVisibleCount(Int.MAX_VALUE))

        assertEquals(3, previousHiddenFoldersVisibleCount(6))
        assertEquals(6, previousHiddenFoldersVisibleCount(12))
        assertEquals(12, previousHiddenFoldersVisibleCount(24))
        assertEquals(3, previousHiddenFoldersVisibleCount(3))
    }

    @Test
    fun defaultSortKeepsDirectoriesFirstThenName() {
        val hiddenDir = file(".git", true)
        val normalDir = file("src", true)
        val hiddenFile = file(".env", false)
        val normalFile = file("README.md", false)

        val sorted = FileUtils.sortFiles(
            listOf(normalFile, hiddenFile, normalDir, hiddenDir),
            SortField.NAME,
            SortOrder.ASCENDING,
        )

        assertEquals(listOf(hiddenDir, normalDir, hiddenFile, normalFile), sorted)
    }
}
