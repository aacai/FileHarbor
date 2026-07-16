package zhiqiu.app.fileobservers.core.util

import jadx.api.DecompilationMode
import jadx.api.ICodeWriter
import jadx.api.JadxArgs
import jadx.api.JadxDecompiler
import jadx.api.impl.NoOpCodeCache
import jadx.api.impl.SimpleCodeWriter
import jadx.api.plugins.JadxPlugin
import jadx.core.plugins.files.IJadxFilesGetter
import jadx.api.plugins.loader.JadxPluginLoader
import jadx.plugins.input.dex.DexInputPlugin
import net.dongliu.apk.parser.struct.resource.ResourceTable
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.function.Function
import java.util.zip.ZipFile

/**
 * 整包反编译并导出 APK：
 *  - Java 伪代码：抽取 APK 内全部 .dex，用 JADX（dex-input 插件）整包反编译。
 *  - 资源：复用项目已有的 [AndroidResourceDecoder] 把二进制 XML（AndroidManifest.xml / res 各子目录）
 *    解码为可读文本，其余条目（assets/、lib/、META-INF/ 等）原样拷贝；resources.arsc 额外导出解码文本。
 *  - 导出文件默认带资源 ID / 字符串值内联标注（复用 [JavaResourceAnnotator] 与 [XmlResourceAnnotator]）。
 *
 * 不引入任何新依赖（jadx-core / jadx-dex-input / apk-parser 均为已有依赖）。
 */
object ApkDecompileExporter {

    data class ExportOptions(
        val annotateResources: Boolean = true
    )

    data class ApkExportResult(
        val success: Boolean,
        val rootDir: String = "",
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
        options: ExportOptions = ExportOptions()
    ): ApkExportResult {
        val source = File(apkPath)
        if (!source.exists()) {
            return ApkExportResult(success = false, message = "源文件不存在: $apkPath")
        }
        val base = File(baseDir).also { if (!it.exists()) it.mkdirs() }
        val root = resolveOutputDir(base, safeName(appName))
        val cacheDir = root.resolve("jadx-cache").also { it.mkdirs() }

        val resMap = if (options.annotateResources) ResourceIdResolver.resolveFromApk(apkPath) else emptyMap()
        val resourceTable: ResourceTable? = runCatching { ResourceIdResolver.getResourceTable(apkPath) }.getOrNull()

        return try {
            var javaFiles = 0
            var resourceFiles = 0
            var annotatedJava = 0
            var annotatedXml = 0
            var javaOnly = false

            // 1) Java：抽取 dex → JADX 整包反编译
            try {
                val dexDir = cacheDir.resolve("dex").also { it.mkdirs() }
                extractDex(source, dexDir)
                val dexFiles = dexDir.listFiles { f -> f.extension == "dex" }?.toList().orEmpty()
                if (dexFiles.isNotEmpty()) {
                    val args = buildJadxArgs(dexFiles, root, cacheDir)
                    JadxDecompiler(args).use { jadx ->
                        jadx.load()
                        jadx.save()
                    }
                }
            } catch (e: Throwable) {
                javaOnly = true
                // 即便失败也尽量继续导出资源
            }

            // 2) 资源：解码 XML + 拷贝其余条目
            try {
                exportResources(source, root, resourceTable, cacheDir)
            } catch (e: Throwable) {
                javaOnly = true
            }

            // 3) 清理临时目录（dex / jadx 中间产物 / 临时 binxml）
            runCatching { cacheDir.deleteRecursively() }

            // 4) 统计 + 标注后处理
            if (options.annotateResources && resMap.isNotEmpty()) {
                root.walkTopDown()
                    .filter { it.isFile }
                    .forEach { file ->
                        when (file.extension) {
                            "java" -> {
                                javaFiles++
                                runCatching {
                                    val code = file.readText()
                                    val annotated = JavaResourceAnnotator.annotate(code, resMap)
                                    if (annotated != code) {
                                        file.writeText(annotated)
                                        annotatedJava += JavaResourceAnnotator.countAnnotations(annotated)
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
                    }
            } else {
                root.walkTopDown().filter { it.isFile }.forEach { file ->
                    if (file.extension == "java") javaFiles++ else resourceFiles++
                }
            }

            val success = javaFiles > 0 || resourceFiles > 0
            ApkExportResult(
                success = success,
                rootDir = root.absolutePath,
                javaFiles = javaFiles,
                resourceFiles = resourceFiles,
                annotatedJava = annotatedJava,
                annotatedXml = annotatedXml,
                message = if (success && javaOnly) "resources_decode_failed" else if (success) "ok" else (if (javaOnly) "resources_decode_failed" else "empty_output")
            )
        } catch (e: Throwable) {
            runCatching { cacheDir.deleteRecursively() }
            ApkExportResult(success = false, rootDir = root.absolutePath, message = e.message ?: e::class.java.name)
        }
    }

    // ---- JADX（仅 dex-input 插件，已确认在 classpath 上） ----
    private fun buildJadxArgs(dexFiles: List<File>, root: File, cacheDir: File): JadxArgs {
        return JadxArgs().apply {
            inputFiles = dexFiles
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
            codeWriterProvider = Function<JadxArgs, ICodeWriter> { jadxArgs -> SimpleCodeWriter(jadxArgs) }
            pluginOptions = mapOf("dex-input.verify-checksum" to "no")
            pluginLoader = SingleJadxPluginLoader(DexInputPlugin())
            filesGetter = object : IJadxFilesGetter {
                override fun getConfigDir() = cacheDir.toPath().resolve("config")
                override fun getCacheDir() = cacheDir.toPath().resolve("cache")
                override fun getTempDir() = cacheDir.toPath().resolve("temp")
            }
        }
    }

    // ---- 抽取 APK 内全部 dex ----
    private fun extractDex(apk: File, dexDir: File) {
        ZipFile(apk).use { zip ->
            var i = 0
            zip.entries().asSequence().forEach { entry ->
                if (!entry.isDirectory && entry.name.endsWith(".dex", ignoreCase = true)) {
                    val out = File(dexDir, "classes_$i.dex")
                    zip.getInputStream(entry).use { it.copyTo(out.outputStream()) }
                    i++
                }
            }
        }
    }

    // ---- 导出资源（解码 XML + 拷贝其余） ----
    private fun exportResources(apk: File, root: File, table: ResourceTable?, cacheDir: File) {
        val rootCanon = root.canonicalPath
        var binXmlIndex = 0
        ZipFile(apk).use { zip ->
            zip.entries().asSequence().forEach { entry ->
                if (entry.isDirectory) return@forEach
                val name = entry.name
                if (name.endsWith(".dex", ignoreCase = true)) return@forEach

                val outFile = File(root, name)
                val outCanon = runCatching { outFile.canonicalPath }.getOrNull() ?: return@forEach
                if (outCanon != rootCanon &&
                    !outCanon.startsWith("$rootCanon${File.separator}")
                ) return@forEach // 防 zip slip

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
            }
        }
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

    private class SingleJadxPluginLoader(
        private val plugin: JadxPlugin
    ) : JadxPluginLoader {
        override fun load(): List<JadxPlugin> = listOf(plugin)
        override fun close() = Unit
    }
}
