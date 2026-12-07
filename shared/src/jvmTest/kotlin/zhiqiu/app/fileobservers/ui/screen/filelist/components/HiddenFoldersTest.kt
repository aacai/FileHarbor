package zhiqiu.app.fileobservers.ui.screen.filelist.components

import zhiqiu.app.fileobservers.domain.model.FileInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 隐藏文件夹区块的分组规则回归：只收起隐藏目录，隐藏文件仍留在主列表。 */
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
    fun onlyHiddenDirectoriesAreGrouped() {
        val normalDir = file("src", true)
        val hiddenDir = file(".git", true)
        val hiddenFile = file(".env", false)
        val normalFile = file("README.md", false)

        val (normal, hidden) = partitionHiddenFolders(listOf(normalDir, hiddenDir, hiddenFile, normalFile))

        assertEquals(listOf(normalDir, hiddenFile, normalFile), normal)
        assertEquals(listOf(hiddenDir), hidden)
    }

    @Test
    fun emptyAndNoHiddenStayUnchanged() {
        val empty = partitionHiddenFolders(emptyList())
        assertTrue(empty.first.isEmpty())
        assertTrue(empty.second.isEmpty())

        val files = listOf(file("a", true), file("b.txt", false))
        val (normal, hidden) = partitionHiddenFolders(files)
        assertEquals(files, normal)
        assertTrue(hidden.isEmpty())
    }
}
