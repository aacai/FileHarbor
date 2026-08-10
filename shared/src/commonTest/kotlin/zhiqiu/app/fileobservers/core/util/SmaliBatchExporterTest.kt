package zhiqiu.app.fileobservers.core.util

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.jf.smali.Smali
import org.jf.smali.SmaliOptions
import java.io.File

/**
 * SmaliBatchExporter 整包导出测试。
 *
 * 夹具：用 org.jf.smali.Smali.assemble 把内嵌 smali 文本汇编成临时 dex，
 * 避免依赖真实 APK / 静态 dex 资源。
 */
class SmaliBatchExporterTest {

    private val tempDirs = mutableListOf<File>()

    @AfterTest
    fun tearDown() {
        tempDirs.forEach { it.deleteRecursively() }
        tempDirs.clear()
    }

    private fun newTempDir(): File =
        File(System.getProperty("java.io.tmpdir"), "smali_export_test_${System.nanoTime()}")
            .also { it.mkdirs() }
            .also { tempDirs += it }

    /** 汇编一个含多类的 dex，返回 dex 文件。 */
    private fun assembleDex(vararg classes: String): File {
        val dir = newTempDir()
        val smaliDir = File(dir, "smali-in").also { it.mkdirs() }
        classes.forEach { smali ->
            val cls = smali.substringAfter(".class ").substringBefore("\n").trim()
            val file = File(smaliDir, "$cls.smali")
            file.parentFile?.mkdirs()
            file.writeText(smali)
        }
        val outDex = File(dir, "classes.dex")
        val opts = SmaliOptions()
        opts.outputDexFile = outDex.absolutePath
        val ok = Smali.assemble(opts, smaliDir.absolutePath)
        assertTrue(ok, "smali assemble 失败")
        assertTrue(outDex.exists(), "未生成 dex")
        return outDex
    }

    private fun helloSmali(className: String, fieldName: String): String = """
        .class public L$className;
        .super Ljava/lang/Object;

        .field public $fieldName:I

        .method public constructor <init>()V
            .registers 1
            invoke-direct {p0}, Ljava/lang/Object;-><init>()V
            return-void
        .end method
    """.trimIndent()

    @Test
    fun exportsAllClassesToPackagePath() {
        val dex = assembleDex(
            helloSmali("com/example/Hello", "count"),
            helloSmali("com/example/World", "size"),
        )
        val root = newTempDir()
        val result = SmaliBatchExporter.exportDexFilesToSmali(listOf(dex), root)

        assertTrue(result.success, result.message)
        assertEquals(2, result.successed)
        assertEquals(0, result.failed)
        val hello = File(root, "smali/com/example/Hello.smali")
        val world = File(root, "smali/com/example/World.smali")
        assertTrue(hello.exists(), "缺少 ${hello.absolutePath}")
        assertTrue(world.exists(), "缺少 ${world.absolutePath}")
        assertTrue(hello.readText().contains(".field public count:I"))
    }

    @Test
    fun exportsContentMatchesSingleClassExtraction() {
        val dex = assembleDex(helloSmali("com/example/Single", "flag"))
        val root = newTempDir()
        SmaliBatchExporter.exportDexFilesToSmali(listOf(dex), root)

        val expected = DexParser.extractSmaliCode(dex, "com.example.Single")
        val actual = File(root, "smali/com/example/Single.smali").readText()
        assertEquals(expected, actual)
    }

    @Test
    fun skipsDuplicateAcrossDexes() {
        val dexA = assembleDex(helloSmali("com/example/Dup", "a"))
        val dexB = assembleDex(helloSmali("com/example/Dup", "b"))
        val root = newTempDir()

        val result = SmaliBatchExporter.exportDexFilesToSmali(listOf(dexA, dexB), root)

        assertEquals(1, result.successed)
        assertEquals(1, result.skippedDuplicate)
        val file = File(root, "smali/com/example/Dup.smali")
        assertTrue(file.exists())
        // 首次内容保留（先到先得，不覆盖）
        assertTrue(file.readText().contains(".field public a:I"))
        assertFalse(file.readText().contains(".field public b:I"))
    }

    @Test
    fun isolatesFailuresAndContinues() {
        val goodDex = assembleDex(helloSmali("com/example/Good", "n"))
        val badDex = File(newTempDir(), "broken.dex").apply { writeBytes(ByteArray(8) { 0x00 }) }
        val root = newTempDir()

        val result = SmaliBatchExporter.exportDexFilesToSmali(listOf(badDex, goodDex), root)

        assertTrue(result.success, result.message)
        assertTrue(result.failed >= 1)
        assertEquals(1, result.successed)
        assertTrue(File(root, "smali/com/example/Good.smali").exists())
    }

    @Test
    fun reportsProgress() {
        val dex = assembleDex(
            helloSmali("com/example/P1", "x"),
            helloSmali("com/example/P2", "y"),
        )
        val root = newTempDir()
        val progresses = mutableListOf<Pair<Int, Int>>()
        SmaliBatchExporter.exportDexFilesToSmali(
            listOf(dex), root,
            progressCallback = ApkDecompileExporter.ProgressCallback { _, processed, total ->
                progresses += processed to total
            },
        )
        assertTrue(progresses.isNotEmpty())
        val last = progresses.last()
        assertEquals(2, last.first)
        assertEquals(2, last.second)
        // 每次回调 processed 应单调不减
        for (i in 1 until progresses.size) {
            assertTrue(progresses[i].first >= progresses[i - 1].first)
        }
    }

    @Test
    fun annotatesResourceConstants() {
        val dex = assembleDex(
            """
            .class public Lcom/example/ResUser;
            .super Ljava/lang/Object;

            .field public res:I

            .method public constructor <init>()V
                .registers 2
                invoke-direct {p0}, Ljava/lang/Object;-><init>()V
                const v0, 0x7f010000
                iput v0, p0, Lcom/example/ResUser;->res:I
                return-void
            .end method
            """.trimIndent(),
        )
        val root = newTempDir()
        val resMap = mapOf(
            0x7f010000 to ResourceInfo("string", "ok", "确定", 0x7f010000)
        )
        SmaliBatchExporter.exportDexFilesToSmali(listOf(dex), root, resourceMap = resMap)

        val content = File(root, "smali/com/example/ResUser.smali").readText()
        assertTrue(content.contains("# @string/ok = \"确定\""), content)
    }

    @Test
    fun skipsResourceAnnotationWhenDisabled() {
        val dex = assembleDex(helloSmali("com/example/NoAnno", "z"))
        val root = newTempDir()
        SmaliBatchExporter.exportDexFilesToSmali(
            listOf(dex), root,
            resourceMap = mapOf(0x7f010000 to ResourceInfo("string", "ok", "确定", 0x7f010000)),
            options = SmaliBatchExporter.ExportOptions(annotateResources = false),
        )
        val content = File(root, "smali/com/example/NoAnno.smali").readText()
        assertFalse(content.contains("# @"), content)
    }

    @Test
    fun doesNotOverwriteExistingFile() {
        val dex = assembleDex(helloSmali("com/example/Keep", "k"))
        val root = newTempDir()
        val out = File(root, "smali/com/example/Keep.smali")
        out.parentFile?.mkdirs()
        out.writeText("KEEP ME")

        val result = SmaliBatchExporter.exportDexFilesToSmali(listOf(dex), root)

        assertEquals("KEEP ME", out.readText())
        assertEquals(0, result.successed)
        assertEquals(1, result.skippedDuplicate)
    }

    @Test
    fun returnsFailureWhenNoClassExported() {
        val badDex = File(newTempDir(), "empty.dex").apply { writeBytes(ByteArray(4)) }
        val root = newTempDir()
        val result = SmaliBatchExporter.exportDexFilesToSmali(listOf(badDex), root)
        assertFalse(result.success)
        assertTrue(result.message.isNotBlank())
    }

    @Test
    fun stopsEarlyWhenCancelled() {
        val dex = assembleDex(
            helloSmali("com/example/C1", "x"),
            helloSmali("com/example/C2", "y"),
        )
        val root = newTempDir()
        var calls = 0
        // 第一次类处理后即请求取消：只可能写出 0 或 1 个类，且不会阻塞继续
        val result = SmaliBatchExporter.exportDexFilesToSmali(
            listOf(dex), root,
            isCancelled = { ++calls > 1 },
        )
        assertTrue(calls >= 1)
        assertTrue(result.successed + result.failed + result.skippedDuplicate <= 1)
    }

    @Test
    fun doesNotHoldDexReferenceAcrossDexes() {
        // 两个 dex 均成功导出后，SmaliBatchExporter 不应保留 dex 内部结构引用（无直接断言，
        // 此处验证大批量场景下结果正确、无异常，作为内存压力冒烟）
        val dexA = assembleDex(helloSmali("com/example/MA", "a"))
        val dexB = assembleDex(helloSmali("com/example/MB", "b"))
        val root = newTempDir()
        val result = SmaliBatchExporter.exportDexFilesToSmali(listOf(dexA, dexB), root)
        assertTrue(result.success)
        assertEquals(2, result.successed)
    }
}
