package zhiqiu.app.fileobservers.core.util

import jadx.api.DecompilationMode
import jadx.api.ICodeWriter
import jadx.api.JadxArgs
import jadx.api.JadxDecompiler
import jadx.api.impl.NoOpCodeCache
import jadx.api.impl.SimpleCodeWriter
import jadx.api.plugins.JadxPlugin
import jadx.api.plugins.loader.JadxPluginLoader
import jadx.core.plugins.files.IJadxFilesGetter
import jadx.plugins.input.dex.DexInputPlugin
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.function.Function
import java.util.zip.ZipFile
import net.dongliu.apk.parser.struct.resource.ResourceTable

/**
 * 整包反编译并导出 APK：
 * - Java 伪代码：抽取 APK 内全部 .dex，用 JADX（dex-input 插件）整包反编译。
 * - 资源：复用项目已有的 [AndroidResourceDecoder] 把二进制 XML（AndroidManifest.xml / res 各子目录）
 * ```
 *    解码为可读文本，其余条目（assets/、lib/、META-INF/ 等）原样拷贝；resources.arsc 额外导出解码文本。
 * ```
 * - 导出文件默认带资源 ID / 字符串值内联标注（复用 [JavaResourceAnnotator] 与 [XmlResourceAnnotator]）。
 *
 * 不引入任何新依赖（jadx-core / jadx-dex-input / apk-parser 均为已有依赖）。
 */
object ApkDecompileExporter {

    /** 进度回调接口 */
    fun interface ProgressCallback {
        fun onProgress(currentOperation: String, processedFiles: Int, totalFiles: Int)
    }

    data class ExportOptions(val annotateResources: Boolean = true)

    data class ApkExportResult(
            val success: Boolean,
            val rootDir: String = "",
            /** Java 源码目录（已统一放到 src/java），定位时优先跳转到此处 */
            val javaDir: String = "",
            val javaFiles: Int = 0,
            val resourceFiles: Int = 0,
            val annotatedJava: Int = 0,
            val annotatedXml: Int = 0,
            /** "ok" 正常；"resources_decode_failed" 资源解码失败（仅导出 Java） */
            val message: String = ""
    )

    fun export(
            apkPath: String,
            appName: String,
            baseDir: String,
            options: ExportOptions = ExportOptions(),
            progressCallback: ProgressCallback? = null
    ): ApkExportResult {
        val source = File(apkPath)
        if (!source.exists()) {
            return ApkExportResult(success = false, message = "源文件不存在: $apkPath")
        }
        // 输出目录结构：{baseDir}/{appName}/
        // - src/java/ - Java 源码（从 JADX 输出的 java/ 移动而来）
        // - resources/ - 资源文件
        // - jadx-cache/ - JADX 临时文件（反编译完成后删除）
        val base = File(baseDir).also { if (!it.exists()) it.mkdirs() }
        val root = resolveOutputDir(base, safeName(appName))
        val cacheDir = root.resolve("jadx-cache").also { it.mkdirs() }

        val resMap =
                if (options.annotateResources) ResourceIdResolver.resolveFromApk(apkPath)
                else emptyMap()
        val resourceTable: ResourceTable? =
                runCatching { ResourceIdResolver.getResourceTable(apkPath) }.getOrNull()

        return try {
            var javaFiles = 0
            var resourceFiles = 0
            var annotatedJava = 0
            var annotatedXml = 0
            var javaOnly = false

            // 1) Java：抽取 dex → JADX 整包反编译
            var dexCount = 0
            try {
                val dexDir = cacheDir.resolve("dex").also { it.mkdirs() }
                progressCallback?.onProgress("正在抽取 dex 文件...", 0, 0)
                dexCount = extractDex(source, dexDir, progressCallback)
                val dexFiles = dexDir.listFiles { f -> f.extension == "dex" }?.toList().orEmpty()
                if (dexFiles.isNotEmpty()) {
                    progressCallback?.onProgress("正在反编译 Java 代码...", 0, 0)
                    AppLogger.logger.i(tag = "ApkDecompileExporter") {
                        "开始 JADX 反编译：dexFiles=${dexFiles.size}, outDir=${root.absolutePath}"
                    }
                    val args = buildJadxArgs(dexFiles, root, cacheDir)
                    JadxDecompiler(args).use { jadx ->
                        jadx.load()
                        jadx.save()
                    }
                    // JADX 默认把源码输出到 root/java/，统一重命名为 src/java/ 便于查看。
                    moveJavaToSrc(root)
                    AppLogger.logger.i(tag = "ApkDecompileExporter") {
                        "JADX 反编译完成：javaDir=${resolveJavaDir(root).absolutePath}"
                    }
                }
            } catch (e: Throwable) {
                AppLogger.logger.e(tag = "ApkDecompileExporter") { "JADX 反编译失败：${e.message}" }
                javaOnly = true
                // 即便失败也尽量继续导出资源
            }

            // 2) 资源：解码 XML + 拷贝其余条目
            var resourceCount = 0
            try {
                progressCallback?.onProgress("正在导出资源...", 0, 0)
                resourceCount =
                        exportResources(source, root, resourceTable, cacheDir, progressCallback)
            } catch (e: Throwable) {
                javaOnly = true
            }

            // 3) 清理临时目录（dex / jadx 中间产物 / 临时 binxml）
            // 注意：cacheDir 是 {root}/jadx-cache，不会删除 {root}/src/java 中的 Java 源码
            runCatching { cacheDir.deleteRecursively() }

            // 4) 统计 + 标注后处理
            if (options.annotateResources && resMap.isNotEmpty()) {
                progressCallback?.onProgress("正在标注资源 ID...", 0, 0)
                root.walkTopDown().filter { it.isFile }.forEachIndexed { index, file ->
                    when (file.extension) {
                        "java" -> {
                            javaFiles++
                            runCatching {
                                val code = file.readText()
                                val annotated = JavaResourceAnnotator.annotate(code, resMap)
                                if (annotated != code) {
                                    file.writeText(annotated)
                                    annotatedJava +=
                                            JavaResourceAnnotator.countAnnotations(annotated)
                                }
                            }
                        }
                        "xml" -> {
                            resourceFiles++
                            runCatching {
                                val xml = file.readText()
                                val annotated = XmlResourceAnnotator.annotate(xml, resMap)
                                if (annotated != xml) {
                                    file.writeText(annotated)
                                    annotatedXml += XmlResourceAnnotator.countAnnotations(annotated)
                                }
                            }
                        }
                        else -> resourceFiles++
                    }
                    progressCallback?.onProgress("正在标注资源 ID...", index + 1, 0)
                }
            } else {
                root.walkTopDown().filter { it.isFile }.forEachIndexed { index, file ->
                    if (file.extension == "java") javaFiles++ else resourceFiles++
                    progressCallback?.onProgress("正在统计文件...", index + 1, 0)
                }
            }

            val success = javaFiles > 0 || resourceFiles > 0
            ApkExportResult(
                    success = success,
                    rootDir = root.absolutePath,
                    javaDir = resolveJavaDir(root).absolutePath,
                    javaFiles = javaFiles,
                    resourceFiles = resourceFiles,
                    annotatedJava = annotatedJava,
                    annotatedXml = annotatedXml,
                    message =
                            if (success && javaOnly) "resources_decode_failed"
                            else if (success) "ok"
                            else (if (javaOnly) "resources_decode_failed" else "empty_output")
            )
        } catch (e: Throwable) {
            runCatching { cacheDir.deleteRecursively() }
            ApkExportResult(
                    success = false,
                    rootDir = root.absolutePath,
                    message = e.message ?: e::class.java.name
            )
        }
    }

    // ---- JADX（仅 dex-input 插件，已确认在 classpath 上） ----
    private fun buildJadxArgs(dexFiles: List<File>, root: File, cacheDir: File): JadxArgs {
        return JadxArgs().apply {
            inputFiles = dexFiles
            // JADX 配置说明：
            // - setRootDir: JADX 工作目录（存放配置、缓存等），设置为 cacheDir（{root}/jadx-cache）
            // - outDir: 输出目录，设置为 root，源码将输出到 {root}/java/
            setRootDir(cacheDir)
            outDir = root
            isSkipResources = true
            isSkipSources = false
            isShowInconsistentCode = true
            isUseImports = true
            isDeobfuscationOn = false
            isIncludeDependencies = false
            isInlineAnonymousClasses = false
            isInlineMethods = false
            isMoveInnerClasses = false
            decompilationMode = DecompilationMode.AUTO
            threadsCount = maxOf(1, Runtime.getRuntime().availableProcessors() / 2)
            isDebugInfo = false
            codeCache = NoOpCodeCache()
            codeWriterProvider =
                    Function<JadxArgs, ICodeWriter> { jadxArgs -> SimpleCodeWriter(jadxArgs) }
            pluginOptions = mapOf("dex-input.verify-checksum" to "no")
            pluginLoader = SingleJadxPluginLoader(DexInputPlugin())
            filesGetter =
                    object : IJadxFilesGetter {
                        override fun getConfigDir() = cacheDir.toPath().resolve("config")
                        override fun getCacheDir() = cacheDir.toPath().resolve("cache")
                        override fun getTempDir() = cacheDir.toPath().resolve("temp")
                    }
        }
    }

    // ---- 抽取 APK 内全部 dex ----
    private fun extractDex(apk: File, dexDir: File, progressCallback: ProgressCallback?): Int {
        var count = 0
        ZipFile(apk).use { zip ->
            val entries =
                    zip.entries()
                            .asSequence()
                            .filter {
                                !it.isDirectory && it.name.endsWith(".dex", ignoreCase = true)
                            }
                            .toList()
            val total = entries.size
            entries.forEachIndexed { index, entry ->
                val out = File(dexDir, "classes_$index.dex")
                zip.getInputStream(entry).use { it.copyTo(out.outputStream()) }
                count++
                progressCallback?.onProgress("正在抽取 dex 文件...", index + 1, total)
            }
        }
        return count
    }

    // ---- 导出资源（解码 XML + 拷贝其余） ----
    private fun exportResources(
            apk: File,
            root: File,
            table: ResourceTable?,
            cacheDir: File,
            progressCallback: ProgressCallback?
    ): Int {
        val rootCanon = root.canonicalPath
        var binXmlIndex = 0
        var count = 0
        ZipFile(apk).use { zip ->
            val entries =
                    zip.entries()
                            .asSequence()
                            .filter {
                                !it.isDirectory && !it.name.endsWith(".dex", ignoreCase = true)
                            }
                            .toList()
            val total = entries.size
            entries.forEachIndexed { index, entry ->
                val name = entry.name
                val outFile = File(root, name)
                val outCanon =
                        runCatching { outFile.canonicalPath }.getOrNull() ?: return@forEachIndexed
                if (outCanon != rootCanon && !outCanon.startsWith("$rootCanon${File.separator}"))
                        return@forEachIndexed // 防 zip slip

                outFile.parentFile?.mkdirs()

                val bytes = zip.getInputStream(entry).use { it.readBytes() }
                when {
                    name == "resources.arsc" -> {
                        outFile.writeBytes(bytes)
                        runCatching {
                            val decoded = AndroidResourceDecoder.decodeArsc(outFile)
                            File(root, "resources.txt").writeText(decoded)
                        }
                    }
                    isBinaryXmlBytes(bytes) -> {
                        val tmp = File(cacheDir, "binxml_${binXmlIndex++}.xml")
                        tmp.writeBytes(bytes)
                        val decoded = AndroidResourceDecoder.decodeBinaryXml(tmp, table)
                        tmp.delete()
                        outFile.writeText(decoded)
                    }
                    else -> outFile.writeBytes(bytes)
                }
                count++
                progressCallback?.onProgress("正在导出资源...", index + 1, total)
            }
        }
        return count
    }

    private fun isBinaryXmlBytes(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        val magic = ByteBuffer.wrap(bytes.copyOf(4)).order(ByteOrder.LITTLE_ENDIAN).int
        return magic == 0x00080003 // RES_XML_TYPE
    }

    private fun safeName(name: String): String {
        val cleaned = name.trim().replace(Regex("[/\\\\<>:\"|?*]"), "_").trim('_')
        return cleaned.ifBlank { "app" }.take(64)
    }

    private fun resolveOutputDir(base: File, name: String): File {
        var dir = File(base, name)
        var index = 1
        while (dir.exists()) {
            dir = File(base, "${name}_$index")
            index++
        }
        dir.mkdirs()
        return dir
    }

    /** JADX 默认把 Java 源码输出到 [root]/java/，统一移动到 [root]/src/java/， 使反编译产物结构清晰、便于定位查看。 */
    private fun moveJavaToSrc(root: File) {
        val javaDir = root.resolve("java")
        if (!javaDir.exists() || !javaDir.isDirectory) return
        val target = File(root, "src${File.separator}java").also { it.parentFile.mkdirs() }
        if (target.exists()) return
        val renamed = runCatching { javaDir.renameTo(target) }.getOrDefault(false)
        if (!renamed) {
            // 跨文件系统或 rename 失败时降级为拷贝后删除
            javaDir.copyRecursively(target, overwrite = true)
            javaDir.deleteRecursively()
        }
    }

    /** 返回 Java 源码目录：优先 src/java，其次旧的 java，最后回退到 root。 */
    private fun resolveJavaDir(root: File): File {
        val srcJava = root.resolve("src${File.separator}java")
        if (srcJava.exists() && srcJava.isDirectory) return srcJava
        val java = root.resolve("java")
        if (java.exists() && java.isDirectory) return java
        return root
    }

    private class SingleJadxPluginLoader(private val plugin: JadxPlugin) : JadxPluginLoader {
        override fun load(): List<JadxPlugin> = listOf(plugin)
        override fun close() = Unit
    }
}
