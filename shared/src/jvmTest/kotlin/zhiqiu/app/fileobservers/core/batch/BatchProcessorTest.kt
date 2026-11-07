package zhiqiu.app.fileobservers.core.batch

import java.io.File
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BatchProcessorTest {

    private fun makeTemp(): File {
        val name = "batch_" + System.nanoTime() + "_" + Random.nextInt(0, 10000)
        val f = File(System.getProperty("java.io.tmpdir"), name)
        f.mkdirs()
        f.deleteOnExit()
        return f
    }

    @Test
    fun copyFlatResolvesToOutputDirAndMatchesContent() {
        val src = makeTemp()
        val out = makeTemp()
        val f1 = File(src, "a.txt").apply { writeText("hello") }
        val f2 = File(src, "b.txt").apply { writeText("world") }

        val plan = planBatch(listOf(f1, f2), out, ConflictStrategy.OVERWRITE)
        assertEquals(2, plan.items.size)
        assertTrue(plan.skipped.isEmpty())

        val summary = runBatch(plan, CopyProcessor)
        assertEquals(2, summary.succeeded)
        assertEquals(0, summary.failed)
        assertTrue(File(out, "a.txt").exists())
        assertEquals("hello", File(out, "a.txt").readText())
        assertEquals("world", File(out, "b.txt").readText())
    }

    @Test
    fun skipStrategyDoesNotOverwriteExisting() {
        val src = makeTemp(); val out = makeTemp()
        File(src, "x.txt").apply { writeText("new") }
        File(out, "x.txt").apply { writeText("old") }

        val plan = planBatch(listOf(File(src, "x.txt")), out, ConflictStrategy.SKIP)
        assertTrue(plan.items.isEmpty())
        assertEquals(1, plan.skipped.size)
        assertEquals("old", File(out, "x.txt").readText())
    }

    @Test
    fun renameStrategyAvoidsCollision() {
        val src = makeTemp(); val out = makeTemp()
        File(src, "x.txt").apply { writeText("v2") }
        File(out, "x.txt").apply { writeText("v1") }

        val plan = planBatch(listOf(File(src, "x.txt")), out, ConflictStrategy.RENAME)
        assertEquals(1, plan.items.size)
        assertEquals("x (1).txt", plan.items[0].destination.name)

        runBatch(plan, CopyProcessor)
        assertEquals("v1", File(out, "x.txt").readText())
        assertEquals("v2", File(out, "x (1).txt").readText())
    }

    @Test
    fun moveDeletesSource() {
        val src = makeTemp(); val out = makeTemp()
        val f = File(src, "m.txt").apply { writeText("data") }
        val plan = planBatch(listOf(f), out, ConflictStrategy.OVERWRITE)
        runBatch(plan, MoveProcessor)
        assertFalse(f.exists())
        assertTrue(File(out, "m.txt").exists())
        assertEquals("data", File(out, "m.txt").readText())
    }

    @Test
    fun missingSourceIsSkipped() {
        val src = makeTemp(); val out = makeTemp()
        val missing = File(src, "nope.txt")
        val plan = planBatch(listOf(missing), out, ConflictStrategy.OVERWRITE)
        assertEquals(1, plan.skipped.size)
        assertEquals(0, plan.items.size)
    }

    @Test
    fun cancelStopsEarly() {
        val src = makeTemp(); val out = makeTemp()
        val files = (1..5).map { File(src, "f$it.txt").apply { writeText("x") } }
        val plan = planBatch(files, out, ConflictStrategy.OVERWRITE)
        var count = 0
        val summary = runBatch(plan, CopyProcessor, shouldCancel = {
            count++
            count >= 3
        })
        assertEquals(2, summary.succeeded)
        assertTrue(summary.cancelled)
    }

    @Test
    fun resolveOutputDirectoryFallsBackWhenMissing() {
        val dir = resolveOutputDirectory(OutputMode.OTHER_PANEL, "/tmp/src", otherPanelDir = null, customDir = null)
        assertEquals("/tmp/src", dir.absolutePath)
        val dir2 = resolveOutputDirectory(OutputMode.CUSTOM, "/tmp/src", customDir = "/tmp/dst")
        assertEquals("/tmp/dst", dir2.absolutePath)
    }
}
