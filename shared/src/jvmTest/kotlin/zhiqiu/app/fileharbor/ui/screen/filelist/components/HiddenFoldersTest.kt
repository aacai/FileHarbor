package zhiqiu.app.fileharbor.ui.screen.filelist.components

import zhiqiu.app.fileharbor.core.util.FileUtils
import zhiqiu.app.fileharbor.core.util.SortField
import zhiqiu.app.fileharbor.core.util.SortOrder
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.app.fileharbor.domain.model.HiddenKind
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** 隐藏项混排规则：不分组、不另起标题，仅用浅色与内联展开区分；排序保持目录优先 + 文件名。 */
class HiddenFoldersTest {

    private fun file(
        name: String,
        isDirectory: Boolean,
        hiddenKind: HiddenKind = HiddenKind.NONE,
    ) =
        FileInfo(
            name = name,
            path = "/work/$name",
            size = 0L,
            lastModified = 0L,
            isDirectory = isDirectory,
            mimeType = "",
            hiddenKind = hiddenKind,
        )

    @Test
    fun hiddenKindDistinguishesDotPrefixFromSystemAttribute() {
        val dotFile = file(".env", false)
        val attrFile = file("secret.txt", false, HiddenKind.OS_ATTRIBUTE)
        val dotDir = file(".git", true)
        val attrDir = file("secret", true, HiddenKind.OS_ATTRIBUTE)

        assertTrue(dotFile.isHiddenByName)
        assertFalse(dotFile.isHiddenByAttribute)
        assertTrue(attrFile.isHiddenByAttribute)
        assertFalse(attrFile.isHiddenByName)
        assertTrue(dotDir.isHiddenByName)
        assertTrue(attrDir.isHiddenByAttribute)

        assertFalse(file("..", true).isHidden)
        assertFalse(file("src", true).isHidden)
        assertFalse(file("README.md", false).isHidden)
        assertTrue(dotFile.isHidden)
        assertTrue(attrFile.isHidden)
        assertTrue(dotDir.isHidden)
        assertTrue(attrDir.isHidden)
    }

    @Test
    fun hiddenFilesAndFoldersAreMarked() {
        assertTrue(isHiddenEntry(file(".git", true)))
        assertTrue(isHiddenEntry(file(".env", false)))
        assertTrue(isHiddenEntry(file("secret.txt", false, HiddenKind.OS_ATTRIBUTE)))
        assertTrue(isHiddenEntry(file("secret", true, HiddenKind.OS_ATTRIBUTE)))
        assertFalse(isHiddenEntry(file("..", true)))
        assertFalse(isHiddenEntry(file("src", true)))
        assertFalse(isHiddenEntry(file("README.md", false)))
    }

    @Test
    fun hiddenFilesAndFoldersShareTheInlineExpander() {
        val files = listOf(
            file("..", true),
            file(".a", true),
            file(".b", true),
            file(".c", true),
            file(".d", true),
            file("Normal", true),
            file(".env", false),
            file("secret.txt", false, HiddenKind.OS_ATTRIBUTE),
            file("note.txt", false),
        )

        val firstPage = buildFileListDisplayItems(files, 3)
        assertEquals(
            listOf("..", ".a", ".b", ".c", "Normal", "note.txt"),
            firstPage.filterIsInstance<FileListDisplayItem.Entry>().map { it.file.name },
        )
        assertEquals(1, firstPage.count { it is FileListDisplayItem.ExpandHiddenEntries })

        val nextPage = buildFileListDisplayItems(files, 6)
        assertEquals(
            files.map { it.name },
            nextPage.filterIsInstance<FileListDisplayItem.Entry>().map { it.file.name },
        )
        assertEquals(0, nextPage.count { it is FileListDisplayItem.ExpandHiddenEntries })
        assertEquals(1, nextPage.count { it is FileListDisplayItem.CollapseHiddenEntries })
    }

    @Test
    fun expanderSitsBetweenShownHiddenEntriesAndNormalItems() {
        val files = listOf(
            file(".a", true),
            file(".b", true),
            file(".c", true),
            file(".d", true),
            file("Normal", true),
            file(".env", false),
            file("note.txt", false),
        )

        val items = buildFileListDisplayItems(files, 3)

        assertEquals(
            listOf(".a", ".b", ".c", "expand", "Normal", "note.txt"),
            items.map {
                when (it) {
                    is FileListDisplayItem.Entry -> it.file.name
                    FileListDisplayItem.ExpandHiddenEntries -> "expand"
                    FileListDisplayItem.CollapseHiddenEntries -> "collapse"
                }
            },
        )
    }

    @Test
    fun hiddenEntryVisibleCountDoublesAndHalves() {
        assertEquals(6, nextHiddenEntriesVisibleCount(3))
        assertEquals(12, nextHiddenEntriesVisibleCount(6))
        assertEquals(24, nextHiddenEntriesVisibleCount(12))
        assertEquals(6, nextHiddenEntriesVisibleCount(0))
        assertEquals(Int.MAX_VALUE, nextHiddenEntriesVisibleCount(Int.MAX_VALUE))

        assertEquals(3, previousHiddenEntriesVisibleCount(6))
        assertEquals(6, previousHiddenEntriesVisibleCount(12))
        assertEquals(12, previousHiddenEntriesVisibleCount(24))
        assertEquals(3, previousHiddenEntriesVisibleCount(3))
    }

    @Test
    fun hiddenKindOfReadsDotPrefixWithoutMisclassifyingPlainNames() {
        val dir = Files.createTempDirectory("fileharbor-hidden")
        val dotFile = Files.createFile(dir.resolve(".gitignore")).toFile()
        val plainFile = Files.createFile(dir.resolve("README.md")).toFile()

        assertEquals(HiddenKind.DOT_PREFIX, FileUtils.hiddenKindOf(dotFile))
        assertEquals(HiddenKind.NONE, FileUtils.hiddenKindOf(plainFile))
        assertTrue(FileUtils.scanDirectory(dir.toFile()).single { it.name == ".gitignore" }.isHidden)
        assertFalse(FileUtils.scanDirectory(dir.toFile()).single { it.name == "README.md" }.isHidden)
    }

    @Test
    fun defaultSortKeepsDirectoriesFirstThenName() {
        val hiddenDir = file(".git", true)
        val normalDir = file("src", true)
        val hiddenFile = file(".env", false)
        val attrFile = file("secret.txt", false, HiddenKind.OS_ATTRIBUTE)
        val normalFile = file("README.md", false)

        val sorted = FileUtils.sortFiles(
            listOf(normalFile, hiddenFile, attrFile, normalDir, hiddenDir),
            SortField.NAME,
            SortOrder.ASCENDING,
        )

        assertEquals(listOf(hiddenDir, normalDir, hiddenFile, normalFile, attrFile), sorted)
    }
}
