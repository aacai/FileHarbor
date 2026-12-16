package zhiqiu.app.fileharbor.core.util

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LocalDirectoryCopyTest {
    @Test
    fun copiesManySmallFilesAndEmptyDirectories() = runTest {
        val temp = Files.createTempDirectory("directory-copy-test").toFile()
        try {
            val source = File(temp, "source").apply { mkdir() }
            File(source, "empty").mkdir()
            val nested = File(source, "nested").apply { mkdir() }
            repeat(100) { File(nested, "$it.txt").writeText("entry $it") }
            val target = File(temp, "target").apply { mkdir() }
            val copiedBytes = AtomicLong()

            val copy = withContext(Dispatchers.IO) {
                FileUtils.copyFile(source, target, Semaphore(4)) { copiedBytes.addAndGet(it) }
            }

            assertTrue(File(copy, "empty").isDirectory)
            repeat(100) { assertEquals("entry $it", File(copy, "nested/$it.txt").readText()) }
            assertEquals(nested.listFiles()!!.sumOf(File::length), copiedBytes.get())
        } finally {
            temp.deleteRecursively()
        }
    }

    @Test
    fun overwritesOnlyFileTargetsAndPreservesSourceOnFailedMove() = runTest {
        val temp = Files.createTempDirectory("copy-conflict-test").toFile()
        try {
            val source = File(temp, "source").apply { mkdir() }
            File(source, "item.txt").writeText("new")
            val target = File(temp, "target").apply { mkdir() }
            val destination = File(target, "source").apply { mkdir() }
            val item = File(destination, "item.txt").apply { writeText("old") }
            withContext(Dispatchers.IO) {
                FileUtils.copyFile(source, target, Semaphore(4)) {}
            }
            assertEquals("new", item.readText())
            assertTrue(item.delete())
            assertTrue(item.mkdir())
            File(item, "keep.txt").writeText("keep")

            assertFailsWith<IOException> {
                withContext(Dispatchers.IO) {
                    FileUtils.moveFile(source, target, Semaphore(4)) {}
                }
            }
            assertEquals("new", File(source, "item.txt").readText())
            assertEquals("keep", File(item, "keep.txt").readText())
        } finally {
            temp.deleteRecursively()
        }
    }

    @Test
    fun moveMergesDirectoriesAndLeavesSkippedFilesAtTheSource() = runTest {
        val root = Files.createTempDirectory("move-conflicts").toFile()
        try {
            val source = File(root, "source").apply { mkdir() }
            val target = File(root, "target").apply { mkdir() }
            val merged = File(target, source.name).apply { mkdir() }
            listOf("keep.txt", "skip.txt", "replace.txt").forEach { name ->
                File(source, name).writeText("source")
                File(merged, name).writeText("destination")
            }
            File(merged, "keep (2).txt").writeText("existing sibling")

            withContext(Dispatchers.IO) {
                FileUtils.moveFile(source, target, Semaphore(4), { input, _, canReplace ->
                    assertTrue(canReplace)
                    when (input.name) {
                        "keep.txt" -> LocalConflictChoice.KEEP_BOTH
                        "skip.txt" -> LocalConflictChoice.SKIP
                        else -> LocalConflictChoice.REPLACE
                    }
                }) {}
            }

            assertEquals(setOf("skip.txt"), source.list().orEmpty().toSet())
            assertEquals("source", File(source, "skip.txt").readText())
            assertEquals("destination", File(merged, "skip.txt").readText())
            assertEquals("destination", File(merged, "keep.txt").readText())
            assertEquals("existing sibling", File(merged, "keep (2).txt").readText())
            assertEquals("source", File(merged, "keep (3).txt").readText())
            assertEquals("source", File(merged, "replace.txt").readText())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun rejectsCopyIntoSourceDirectory() = runTest {
        val temp = Files.createTempDirectory("recursive-copy-test").toFile()
        try {
            val destination = File(temp, "child").apply { mkdir() }
            assertFailsWith<IOException> {
                FileUtils.copyFile(temp, destination, Semaphore(4)) {}
            }
            assertTrue(destination.listFiles().orEmpty().isEmpty())
        } finally {
            temp.deleteRecursively()
        }
    }
}
