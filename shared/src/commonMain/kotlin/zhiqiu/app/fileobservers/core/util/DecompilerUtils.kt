package zhiqiu.app.fileobservers.core.util

import jadx.api.DecompilationMode
import jadx.api.ICodeWriter
import jadx.api.JadxArgs
import jadx.api.JadxDecompiler
import jadx.api.JavaClass
import jadx.api.impl.NoOpCodeCache
import jadx.api.impl.SimpleCodeWriter
import jadx.api.plugins.JadxPlugin
import jadx.api.plugins.loader.JadxPluginLoader
import jadx.core.plugins.files.IJadxFilesGetter
import jadx.plugins.input.dex.DexInputPlugin
import zhiqiu.app.fileobservers.currentTimeMillis
import zhiqiu.app.fileobservers.getTempDir
import java.io.File
import java.nio.file.Path
import java.util.function.Function

object DecompilerUtils {

    enum class JadxMode(val label: String) {
        AUTO("Auto"),
        RESTRUCTURE("Restructure"),
        SIMPLE("Simple"),
        FALLBACK("Fallback")
    }

    enum class DecompilerType(val label: String) {
        JADX("JADX")
    }

    fun decompileWithJadx(dexFile: File, className: String, mode: JadxMode): String {
        require(dexFile.exists()) { "Dex file not found: ${dexFile.absolutePath}" }

        val targetName = normalizeClassName(className)
        val tempDir = createTempDir("jadx_tmp", dexFile.parentFile)
        val singleClassDex = tempDir.resolve("single-class.dex")

        return try {
            DexParser.extractClassDex(dexFile, className, singleClassDex)

            val args = JadxArgs().apply {
                inputFiles = listOf(singleClassDex)
                setRootDir(tempDir.resolve("root"))
                outDir = tempDir.resolve("out")
                isSkipResources = true
                isSkipSources = false
                isShowInconsistentCode = true
                isUseImports = true
                isDeobfuscationOn = false
                isIncludeDependencies = false
                isInlineAnonymousClasses = false
                isInlineMethods = false
                isMoveInnerClasses = false
                classFilter = java.util.function.Predicate { name ->
                    val normalized = normalizeClassName(name)
                    normalized == targetName || normalized.startsWith("$targetName$")
                }
                decompilationMode = when (mode) {
                    JadxMode.AUTO -> DecompilationMode.AUTO
                    JadxMode.RESTRUCTURE -> DecompilationMode.RESTRUCTURE
                    JadxMode.SIMPLE -> DecompilationMode.SIMPLE
                    JadxMode.FALLBACK -> DecompilationMode.FALLBACK
                }
                threadsCount = 1
                isDebugInfo = false
                codeCache = NoOpCodeCache()
                codeWriterProvider = Function<JadxArgs, ICodeWriter> { jadxArgs ->
                    SimpleCodeWriter(jadxArgs)
                }
                pluginOptions = mapOf("dex-input.verify-checksum" to "no")
                pluginLoader = SingleJadxPluginLoader(DexInputPlugin())
                filesGetter = object : IJadxFilesGetter {
                    override fun getConfigDir(): Path = tempDir.toPath().resolve("config")
                    override fun getCacheDir(): Path = tempDir.toPath().resolve("cache")
                    override fun getTempDir(): Path = tempDir.toPath().resolve("temp")
                }
            }

            JadxDecompiler(args).use { jadx ->
                jadx.load()
                if (jadx.classes.isEmpty()) {
                    throw IllegalStateException("JADX did not load any class from ${dexFile.name}")
                }
                val cls = findTargetClass(jadx, targetName)
                    ?: throw IllegalArgumentException("Class not found in ${dexFile.name}: $targetName")
                cls.decompile()
                cls.code.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("JADX returned empty code for: $targetName")
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun findTargetClass(jadx: JadxDecompiler, targetName: String): JavaClass? {
        return jadx.searchJavaClassByOrigFullName(targetName)
            ?: jadx.searchJavaClassByAliasFullName(targetName)
            ?: jadx.classes.firstOrNull {
                normalizeClassName(it.fullName) == targetName || normalizeClassName(it.rawName) == targetName
            }
    }

    private class SingleJadxPluginLoader(
        private val plugin: JadxPlugin
    ) : JadxPluginLoader {
        override fun load(): List<JadxPlugin> = listOf(plugin)
        override fun close() = Unit
    }

    private fun normalizeClassName(className: String): String {
        return className.removePrefix("L").removeSuffix(";").replace('/', '.')
    }

    private fun createTempDir(prefix: String, fallbackDir: File? = null): File {
        val baseDir = File(getTempDir()).takeIf { it.exists() && it.canWrite() }
            ?: fallbackDir?.takeIf { it.exists() && it.canWrite() }
            ?: File(".")
        return File(baseDir, "${prefix}_${currentTimeMillis()}").also {
            check(it.mkdirs()) { "Failed to create temp dir: ${it.absolutePath}" }
        }
    }
}
