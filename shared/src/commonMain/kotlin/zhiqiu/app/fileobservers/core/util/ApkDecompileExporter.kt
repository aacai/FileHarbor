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
import zhiqiu.app.fileobservers.getPlatform

/**
 * 整包反编译并导出 APK：
 * - Java：抽取全部 .dex，用 JADX（dex-input）反编译到 `{root}/src/java/`
 * - 资源：解码二进制 XML / 拷贝其余条目
 *
 * 注意：切勿把 Java 输出目录设在临时 cache 下，否则清理 cache 会把源码一起删掉。
 */
object ApkDecompileExporter {

    fun interface ProgressCallback {
        fun onProgress(currentOperation: String, processedFiles: Int, totalFiles: Int)
    }

    data class ExportOptions(
        val annotateResources: Boolean = true,
        val xmlAnnotateOptions: XmlResourceAnnotator.Options = XmlResourceAnnotator.Options.DEFAULT,
    )

    data class ApkExportResult(
            val success: Boolean,
            val rootDir: String = "",
            /** Java 源码目录（src/java），定位时优先跳转到此处 */
            val javaDir: String = "",
            val javaFiles: Int = 0,
            val resourceFiles: Int = 0,
            val annotatedJava: Int = 0,
            val annotatedXml: Int = 0,
            /** "ok"；"java_decompile_failed: ..."；"resources_decode_failed"；"empty_output" */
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
        // 输出：{baseDir}/{appName}/src/java 、 resources/ 、（临时）jadx-cache/
        val base = File(baseDir).also { if (!it.exists()) it.mkdirs() }
        val folderName = safeName(appName.ifBlank { source.nameWithoutExtension })
        val root = resolveOutputDir(base, folderName)
        val cacheDir = root.resolve("jadx-cache").also { it.mkdirs() }
        val javaOutDir = root.resolve("src${File.separator}java").also { it.mkdirs() }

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
            var javaDecompileFailed = false
            var javaDecompileError: String? = null

            // 1) Java：抽取 dex → JADX（反编译写出时直接标注，不再二次读盘）
            try {
                val dexDir = cacheDir.resolve("dex").also { it.mkdirs() }
                progressCallback?.onProgress("正在抽取 dex 文件...", 0, 0)
                val dexCount = extractDex(source, dexDir, progressCallback)
                val dexFiles =
                        dexDir
                                .listFiles { f -> f.extension.equals("dex", true) }
                                ?.toList()
                                .orEmpty()
                AppLogger.logger.i(tag = "ApkDecompileExporter") {
                    "抽取 dex 完成：count=$dexCount files=${dexFiles.map { it.name }}"
                }
                if (dexFiles.isEmpty()) {
                    throw IllegalStateException("APK 中未找到 dex 文件")
                }
                progressCallback?.onProgress("正在反编译 Java 代码...", 0, 0)
                val (written, annotatedFromDex) =
                    decompileDexToJava(dexFiles, root, cacheDir, javaOutDir, resMap, progressCallback)
                javaFiles = written
                annotatedJava += annotatedFromDex
                AppLogger.logger.i(tag = "ApkDecompileExporter") {
                    "Java 输出：$written 个文件 -> ${javaOutDir.absolutePath}"
                }
                if (written == 0) {
                    throw IllegalStateException("JADX 未输出任何 Java 文件")
                }
            } catch (e: Throwable) {
                javaDecompileFailed = true
                javaDecompileError = e.message ?: e::class.java.name
                AppLogger.logger.e(tag = "ApkDecompileExporter") {
                    "JADX 反编译失败：$javaDecompileError\n${e.stackTraceToString()}"
                }
            }

            // 2) 资源（导出时直接标注 xml，不再二次读盘）
            try {
                progressCallback?.onProgress("正在导出资源...", 0, 0)
                val (resCount, annotatedFromRes) =
                    exportResources(source, root, resourceTable, resMap, apkPath, options, cacheDir, progressCallback)
                resourceFiles = resCount
                annotatedXml += annotatedFromRes
            } catch (e: Throwable) {
                javaOnly = true
                AppLogger.logger.w(tag = "ApkDecompileExporter") { "资源导出失败：${e.message}" }
            }

            // 3) 清理临时目录前，再抢救一次可能落错位置的 Java（并标注）
            annotatedJava += rescueJavaInto(javaOutDir, root, cacheDir, resMap)
            runCatching { cacheDir.deleteRecursively() }

            // 4) 以最终落盘的 java 数为准
            javaFiles = countJavaFiles(javaOutDir).takeIf { it > 0 } ?: javaFiles

            val success = javaFiles > 0 || resourceFiles > 0
            val resultMsg =
                    when {
                        javaDecompileFailed ->
                                "java_decompile_failed: ${javaDecompileError ?: "unknown"}"
                        success && javaOnly -> "resources_decode_failed"
                        success -> "ok"
                        else -> "empty_output"
                    }
            ApkExportResult(
                    success = success,
                    rootDir = root.absolutePath,
                    javaDir = resolveJavaDir(root).absolutePath,
                    javaFiles = javaFiles,
                    resourceFiles = resourceFiles,
                    annotatedJava = annotatedJava,
                    annotatedXml = annotatedXml,
                    message = resultMsg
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

    /** 加载 dex 后按类反编译写出（带进度）。 不用 jadx.save()：在 Android 上会长时间无进度回调，看起来像卡在 0。 */
    private fun decompileDexToJava(
            dexFiles: List<File>,
            root: File,
            cacheDir: File,
            javaOutDir: File,
            resMap: Map<Int, ResourceInfo>,
            progressCallback: ProgressCallback?
    ): Pair<Int, Int> {
        progressCallback?.onProgress("正在加载类信息...", 0, 0)
        val args = buildJadxArgs(dexFiles, root, cacheDir, javaOutDir)
        JadxDecompiler(args).use { jadx ->
            jadx.load()
            val classCount = jadx.classes.size
            AppLogger.logger.i(tag = "ApkDecompileExporter") { "JADX 加载 classes=$classCount" }
            if (classCount == 0) {
                throw IllegalStateException("JADX 未加载到任何类")
            }
            progressCallback?.onProgress("正在反编译 Java 代码...", 0, classCount)
            val (written, annotatedFromWrite) = writeClassesManually(jadx, javaOutDir, resMap, progressCallback)
            if (written == 0) {
                val rescued = rescueJavaInto(javaOutDir, root, cacheDir, resMap)
                val finalWritten = countJavaFiles(javaOutDir)
                if (finalWritten == 0) {
                    throw IllegalStateException("JADX 未输出任何 Java 文件到 ${javaOutDir.absolutePath}")
                }
                return finalWritten to rescued
            }
            progressCallback?.onProgress("正在反编译 Java 代码...", classCount, classCount)
            return written to annotatedFromWrite
        }
    }

    private fun writeClassesManually(
            jadx: JadxDecompiler,
            javaOutDir: File,
            resMap: Map<Int, ResourceInfo>,
            progressCallback: ProgressCallback?
    ): Pair<Int, Int> {
        javaOutDir.mkdirs()
        var written = 0
        var annotatedJava = 0
        val classes = jadx.classes
        val total = classes.size
        classes.forEachIndexed { index, cls ->
            runCatching {
                // getCode() 内部只反编译一次（NoOpCodeCache 不缓存，若先调用 decompile() 再取 code 会反编译两次 → 双倍分配/GC）
                val code = cls.code
                if (code.isBlank()) return@runCatching
                val relative = cls.fullName.replace('.', '/') + ".java"
                val out = File(javaOutDir, relative)
                out.parentFile?.mkdirs()
                if (resMap.isNotEmpty()) {
                    val annotated = JavaResourceAnnotator.annotate(code, resMap)
                    if (annotated != code) {
                        out.writeText(annotated)
                        annotatedJava += JavaResourceAnnotator.countAnnotations(annotated)
                    } else {
                        out.writeText(code)
                    }
                } else {
                    out.writeText(code)
                }
                written++
            }
                    .onFailure { e ->
                        AppLogger.logger.d(tag = "ApkDecompileExporter") {
                            "写出失败 ${cls.fullName}: ${e.message}"
                        }
                    }
            // 每个类写出后立即释放其反编译产物与方法中间态，避免全部类源码常驻内存导致频繁 GC / OOM
            runCatching { cls.unload() }
            // 每 5 个类或最后一个更新一次进度，避免刷爆 UI
            if ((index + 1) % 5 == 0 || index + 1 == total) {
                progressCallback?.onProgress("正在反编译 Java 代码...", index + 1, total)
            }
        }
        return written to annotatedJava
    }

    /** 把可能落在 sources/java/cache 下的 .java 合并进 src/java，并标注重命名的文件 */
    private fun rescueJavaInto(target: File, root: File, cacheDir: File, resMap: Map<Int, ResourceInfo>): Int {
        target.mkdirs()
        var annotatedJava = 0
        val candidates =
                listOf(
                        root.resolve("sources"),
                        root.resolve("java"),
                        cacheDir.resolve("sources"),
                        cacheDir.resolve("java"),
                        File(cacheDir, "sources")
                )
        for (src in candidates) {
            if (!src.exists() || !src.isDirectory) continue
            if (src.canonicalPath == target.canonicalPath) continue
            if (countJavaFiles(src) == 0) continue
            AppLogger.logger.i(tag = "ApkDecompileExporter") {
                "从 ${src.absolutePath} 抢救 Java -> ${target.absolutePath}"
            }
            src.walkTopDown().filter { it.isFile && it.extension == "java" }.forEach { file ->
                val rel = runCatching { file.relativeTo(src).path }.getOrElse { file.name }
                val dest = File(target, rel)
                dest.parentFile?.mkdirs()
                if (!dest.exists()) {
                    runCatching { FileUtils.copyFileContent(file, dest) }
                }
                if (dest.exists() && resMap.isNotEmpty()) {
                    runCatching {
                        val code = dest.readText()
                        val annotated = JavaResourceAnnotator.annotate(code, resMap)
                        if (annotated != code) {
                            dest.writeText(annotated)
                            annotatedJava += JavaResourceAnnotator.countAnnotations(annotated)
                        }
                    }
                }
            }
        }
        return annotatedJava
    }

    private fun buildJadxArgs(
            dexFiles: List<File>,
            root: File,
            cacheDir: File,
            javaOutDir: File
    ): JadxArgs {
        return JadxArgs()
                .apply {
                    inputFiles = dexFiles
                    // 不要用 setRootDir(cacheDir)：它会把 outDirSrc 指到 cache/sources，随后删 cache 会吃掉 Java
                    outDir = root
                    outDirSrc = javaOutDir
                    outDirRes = cacheDir.resolve("res-unused").also { it.mkdirs() }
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
                    // Android 上多线程 jadx 容易卡死/极慢；桌面可并行
                    threadsCount =
                            if (getPlatform().name.startsWith("Android")) 1
                            else maxOf(1, Runtime.getRuntime().availableProcessors() / 2)
                    isDebugInfo = false
                    codeCache = NoOpCodeCache()
                    codeWriterProvider =
                            Function<JadxArgs, ICodeWriter> { jadxArgs ->
                                SimpleCodeWriter(jadxArgs)
                            }
                    pluginOptions = mapOf("dex-input.verify-checksum" to "no")
                    pluginLoader = SingleJadxPluginLoader(DexInputPlugin())
                    filesGetter =
                            object : IJadxFilesGetter {
                                override fun getConfigDir() = cacheDir.toPath().resolve("config")
                                override fun getCacheDir() = cacheDir.toPath().resolve("cache")
                                override fun getTempDir() = cacheDir.toPath().resolve("temp")
                            }
                }
                .also { args ->
                    AppLogger.logger.i(tag = "ApkDecompileExporter") {
                        "JADX 配置 outDirSrc=${args.outDirSrc.absolutePath} outDir=${args.outDir.absolutePath}"
                    }
                }
    }

    private fun extractDex(apk: File, dexDir: File, progressCallback: ProgressCallback?): Int {
        var count = 0
        ZipFile(apk).use { zip ->
            val total = runCatching { zip.size() }.getOrDefault(0).coerceAtLeast(0)
            zip.entries()
                    .asSequence()
                    .filter {
                        !it.isDirectory && it.name.endsWith(".dex", ignoreCase = true)
                    }
                    .forEachIndexed { index, entry ->
                        val out = File(dexDir, "classes_$index.dex")
                        zip.getInputStream(entry).use { input ->
                            out.outputStream().use { input.copyTo(it) }
                        }
                        count++
                        progressCallback?.onProgress("正在抽取 dex 文件...", index + 1, total)
                    }
        }
        return count
    }

    private fun exportResources(
            apk: File,
            root: File,
            table: ResourceTable?,
            resMap: Map<Int, ResourceInfo>,
            apkPath: String,
            options: ExportOptions,
            cacheDir: File,
            progressCallback: ProgressCallback?
    ): Pair<Int, Int> {
        val rootCanon = root.canonicalPath
        var binXmlIndex = 0
        var count = 0
        var annotatedXml = 0
        ZipFile(apk).use { zip ->
            val total = runCatching { zip.size() }.getOrDefault(0).coerceAtLeast(0)
            zip.entries()
                    .asSequence()
                    .filter {
                        !it.isDirectory && !it.name.endsWith(".dex", ignoreCase = true)
                    }
                    .forEachIndexed { index, entry ->
                val name = entry.name
                val outFile = File(root, name)
                val outCanon =
                        runCatching { outFile.canonicalPath }.getOrNull() ?: return@forEachIndexed
                if (outCanon != rootCanon && !outCanon.startsWith("$rootCanon${File.separator}"))
                        return@forEachIndexed

                outFile.parentFile?.mkdirs()
                val isArsc = name == "resources.arsc"
                val isBinXml = peekBinaryXmlMagic(zip, entry)
                when {
                    isArsc -> {
                        val bytes = zip.getInputStream(entry).use { it.readBytes() }
                        outFile.writeBytes(bytes)
                        runCatching {
                            val decoded = AndroidResourceDecoder.decodeArsc(outFile)
                            File(root, "resources.txt").writeText(decoded)
                        }
                    }
                    isBinXml -> {
                        val bytes = zip.getInputStream(entry).use { it.readBytes() }
                        val tmp = File(cacheDir, "binxml_${binXmlIndex++}.xml")
                        tmp.writeBytes(bytes)
                        val decoded = AndroidResourceDecoder.decodeBinaryXml(tmp, table)
                        tmp.delete()
                        val finalContent =
                            if (resMap.isNotEmpty() && options.annotateResources) {
                                val xmlOpts = options.xmlAnnotateOptions.copy(
                                    enabled = options.annotateResources && options.xmlAnnotateOptions.enabled
                                )
                                val annotated = XmlResourceAnnotator.annotate(
                                    xml = decoded, resourceMap = resMap, apkPath = apkPath,
                                    options = xmlOpts, resourceTable = table,
                                )
                                if (annotated != decoded) {
                                    annotatedXml += XmlResourceAnnotator.countAnnotations(annotated)
                                    annotated
                                } else decoded
                            } else decoded
                        outFile.writeText(finalContent)
                    }
                    // 大文件（assets/、lib/ 等）直接流式拷贝，避免一次性读入内存造成 GC 压力
                    else ->
                            zip.getInputStream(entry).use { input ->
                                outFile.outputStream().use { input.copyTo(it) }
                            }
                }
                count++
                progressCallback?.onProgress("正在导出资源...", index + 1, total)
            }
        }
        return count to annotatedXml
    }

    private fun isBinaryXmlBytes(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        val magic = ByteBuffer.wrap(bytes.copyOf(4)).order(ByteOrder.LITTLE_ENDIAN).int
        return magic == 0x00080003
    }

    /** 窥探 zip 条目前 4 字节，判断是否为二进制 XML（resources.arsc 之外的 .xml 资源）。 */
    private fun peekBinaryXmlMagic(zip: ZipFile, entry: java.util.zip.ZipEntry): Boolean {
        if (entry.isDirectory) return false
        if (!entry.name.lowercase().endsWith(".xml")) return false
        return runCatching {
                    zip.getInputStream(entry).buffered().use { input ->
                        val bytes = ByteArray(4)
                        if (input.read(bytes) < 4) false
                        else ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).int == 0x00080003
                    }
                }
                .getOrDefault(false)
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

    /** 独立入口：整包导出 smali（不动 [export] 主流程）。 */
    fun exportSmali(
        apkPath: String,
        baseDir: String,
        resourceMap: Map<Int, ResourceInfo> = emptyMap(),
        options: SmaliBatchExporter.ExportOptions = SmaliBatchExporter.ExportOptions(),
        progressCallback: ProgressCallback? = null,
        isCancelled: () -> Boolean = { false },
    ): SmaliBatchExporter.ExportResult {
        val source = File(apkPath)
        if (!source.exists()) {
            return SmaliBatchExporter.ExportResult(success = false, message = "源文件不存在: $apkPath")
        }
        val base = File(baseDir).also { if (!it.exists()) it.mkdirs() }
        val folderName = safeName(File(apkPath).nameWithoutExtension)
        val root = resolveOutputDir(base, folderName)
        val cacheDir = root.resolve("jadx-cache").also { it.mkdirs() }
        val dexDir = cacheDir.resolve("dex").also { it.mkdirs() }
        return try {
            progressCallback?.onProgress("正在抽取 dex 文件...", 0, 0)
            extractDex(source, dexDir, progressCallback)
            val dexFiles =
                    dexDir
                            .listFiles { f -> f.extension.equals("dex", true) }
                            ?.toList()
                            .orEmpty()
            if (dexFiles.isEmpty()) {
                throw IllegalStateException("APK 中未找到 dex 文件")
            }
            SmaliBatchExporter.exportDexFilesToSmali(
                dexFiles = dexFiles,
                root = root,
                resourceMap = resourceMap,
                options = options,
                progressCallback = progressCallback,
                isCancelled = isCancelled,
            )
        } catch (e: Throwable) {
            SmaliBatchExporter.ExportResult(success = false, message = e.message ?: e::class.java.name)
        } finally {
            runCatching { cacheDir.deleteRecursively() }
        }
    }

    private fun countJavaFiles(dir: File): Int {
        if (!dir.exists() || !dir.isDirectory) return 0
        var count = 0
        dir.walkTopDown().forEach { file -> if (file.isFile && file.extension == "java") count++ }
        return count
    }

    private fun resolveJavaDir(root: File): File {
        val srcJava = root.resolve("src${File.separator}java")
        if (srcJava.exists() && srcJava.isDirectory) return srcJava
        val sources = root.resolve("sources")
        if (sources.exists() && sources.isDirectory) return sources
        val java = root.resolve("java")
        if (java.exists() && java.isDirectory) return java
        return root
    }

    private class SingleJadxPluginLoader(private val plugin: JadxPlugin) : JadxPluginLoader {
        override fun load(): List<JadxPlugin> = listOf(plugin)
        override fun close() = Unit
    }
}
