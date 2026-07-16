package zhiqiu.app.fileobservers.core.util

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * 验证整包反编译会把 .java 落到 `{base}/{apkName}/src/java/`，
 * 而不是写进临时 cache 再被删掉。
 *
 * 测试 APK 可通过环境变量 APK_DECOMPILE_TEST_FILE 指定；
 * 未指定时尝试常见本机路径 / 跳过。
 */
class ApkDecompileExporterTest {

    @Test
    fun export_writesJavaUnderSrcJava() {
        val apk = resolveTestApk() ?: run {
            println("SKIP: 未找到测试 APK，设置 APK_DECOMPILE_TEST_FILE 后重跑")
            return
        }
        val outBase = File(System.getProperty("java.io.tmpdir"), "fo_decompile_test_${System.currentTimeMillis()}")
        outBase.mkdirs()
        try {
            val folderName = apk.nameWithoutExtension
            val result = ApkDecompileExporter.export(
                apkPath = apk.absolutePath,
                appName = folderName,
                baseDir = outBase.absolutePath,
                options = ApkDecompileExporter.ExportOptions(annotateResources = false),
            )
            println("export result: success=${result.success} javaFiles=${result.javaFiles} msg=${result.message} root=${result.rootDir}")
            if (result.message.startsWith("java_decompile_failed")) {
                fail("Java 反编译失败: ${result.message}")
            }
            assertTrue(result.javaFiles > 0, "期望 javaFiles>0，实际 ${result.javaFiles}")
            val javaDir = File(result.javaDir)
            assertTrue(javaDir.exists(), "javaDir 不存在: ${javaDir.absolutePath}")
            assertTrue(
                javaDir.absolutePath.replace('\\', '/').contains("/src/java"),
                "javaDir 应包含 src/java: ${javaDir.absolutePath}"
            )
            val javaCount = javaDir.walkTopDown().count { it.isFile && it.extension == "java" }
            assertTrue(javaCount > 0, "src/java 下应有 .java 文件")
            // cache 必须已清理，且不能只剩空目录误报
            val cache = File(result.rootDir, "jadx-cache")
            assertTrue(!cache.exists() || countJava(cache) == 0, "jadx-cache 不应残留 Java")
        } finally {
            outBase.deleteRecursively()
        }
    }

    private fun countJava(dir: File): Int =
        dir.walkTopDown().count { it.isFile && it.extension == "java" }

    private fun resolveTestApk(): File? {
        System.getenv("APK_DECOMPILE_TEST_FILE")?.let { File(it).takeIf { f -> f.isFile } }?.let { return it }
        val candidates = listOf(
            File("/tmp/fo_decompile_sample.apk"),
            File(System.getProperty("user.home"), "Downloads/fo_decompile_sample.apk"),
        )
        return candidates.firstOrNull { it.isFile }
    }
}
