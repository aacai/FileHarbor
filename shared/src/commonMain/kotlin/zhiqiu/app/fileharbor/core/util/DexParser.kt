package zhiqiu.app.fileharbor.core.util

import com.googlecode.d2j.dex.Dex2jar
import com.googlecode.d2j.node.DexFileNode
import com.googlecode.d2j.reader.DexFileReader
import org.jf.baksmali.Adaptors.ClassDefinition
import org.jf.baksmali.BaksmaliOptions
import org.jf.baksmali.formatter.BaksmaliWriter
import org.jf.dexlib2.DexFileFactory
import org.jf.dexlib2.Opcodes
import org.jf.dexlib2.iface.ClassDef
import org.jf.dexlib2.writer.io.FileDataStore
import org.jf.dexlib2.writer.pool.DexPool
import org.jf.smali.Smali
import org.jf.smali.SmaliOptions
import androidx.collection.MutableScatterMap
import zhiqiu.app.fileharbor.core.structure.Tree
import zhiqiu.app.fileharbor.core.structure.TreeNode
import zhiqiu.app.fileharbor.currentTimeMillis
import zhiqiu.app.fileharbor.getTempDir
import java.io.File
import java.io.FileOutputStream
import java.io.StringWriter
import java.util.jar.JarEntry
import java.util.jar.JarOutputStream

data class DexClassInfo(
    val name: String,
    val fullName: String = "",
    val dexPath: String = "",
    val superClass: String?,
    val interfaces: List<String>,
    val access: Int,
    val fields: List<DexFieldInfo>,
    val methods: List<DexMethodInfo>
)

data class DexFieldInfo(
    val name: String,
    val type: String,
    val access: Int
)

data class DexMethodInfo(
    val name: String,
    val returnType: String,
    val parameterTypes: List<String>,
    val access: Int
)

/**
 * dex 包树节点负载：该包下的类列表，以及整棵子树预计算出的类名集合与数量。
 * 预计算避免每次重组时对子树做递归遍历。
 */
data class PackagePayload(
    val classes: MutableList<DexClassInfo> = mutableListOf(),
    var subtreeClassNames: Set<String> = emptySet(),
    var subtreeClassCount: Int = 0
)

/** dex 包树节点：基于通用树枝结构 [zhiqiu.app.fileharbor.core.structure.TreeNode]，键为包名分段，负载为 [PackagePayload]。 */
typealias DexPackageNode = TreeNode<String, PackagePayload>

/** 包节点显示名（即键）。 */
val DexPackageNode.name: String get() = key

/** 该包直接持有的类列表（不含子包）。 */
val DexPackageNode.classes: List<DexClassInfo> get() = value?.classes ?: emptyList()

/**
 * DEX 解析进度信息。phase 取值：loading / parsing / building。
 * 与 UI 字符串解耦，由调用方（ViewModel）负责本地化与百分比换算。
 */
data class DexParseProgressInfo(
    val phase: String,
    val fileName: String = "",
    val fileIndex: Int = 0,
    val totalFiles: Int = 0,
    val parsed: Int = 0,
    val total: Int = 0
)

object DexParser {

    fun parse(
        dexFiles: List<File>,
        onProgress: (DexParseProgressInfo) -> Unit
    ): List<DexClassInfo> {
        val allClasses = mutableListOf<DexClassInfo>()
        dexFiles.forEachIndexed { index, file ->
            onProgress(
                DexParseProgressInfo(
                    phase = "loading",
                    fileName = file.name,
                    fileIndex = index + 1,
                    totalFiles = dexFiles.size
                )
            )
            allClasses.addAll(
                parseSingleDex(file) { parsed, total ->
                    onProgress(
                        DexParseProgressInfo(
                            phase = "parsing",
                            fileName = file.name,
                            fileIndex = index + 1,
                            totalFiles = dexFiles.size,
                            parsed = parsed,
                            total = total
                        )
                    )
                }
            )
        }
        onProgress(DexParseProgressInfo(phase = "building"))
        // 原地排序，避免排序时同时存在新旧两份全量列表抬高峰值内存
        allClasses.sortBy { it.name }
        return allClasses
    }

    data class DexValidationResult(
        val validFiles: List<File>,
        val failedFiles: List<FailedDexFile>
    )

    data class FailedDexFile(
        val file: File,
        val reason: String
    )

    fun validateDexFiles(
        dexFiles: List<File>,
        onProgress: (validated: Int, total: Int) -> Unit = { _, _ -> },
    ): DexValidationResult {
        val valid = mutableListOf<File>()
        val failed = mutableListOf<FailedDexFile>()
        for ((index, file) in dexFiles.withIndex()) {
            val result = runCatching {
                val reader = DexFileReader(file)
                val fileNode = DexFileNode()
                reader.accept(fileNode, DexFileReader.SKIP_CODE or DexFileReader.SKIP_DEBUG or DexFileReader.SKIP_ANNOTATION)
            }
            result.onSuccess { valid.add(file) }
                .onFailure { failed.add(FailedDexFile(file, it.message ?: "Unknown error")) }
            onProgress(index + 1, dexFiles.size)
        }
        return DexValidationResult(valid, failed)
    }

    private fun parseSingleDex(
        file: File,
        onClassProgress: (parsed: Int, total: Int) -> Unit = { _, _ -> }
    ): List<DexClassInfo> = runCatching {
        val dex = DexFileFactory.loadDexFile(file, null)
        // 不在堆上额外保留一份 ClassDef 引用列表；直接流式构造结果对象
        val total = dex.classes.count()
        val classes = ArrayList<DexClassInfo>(total)
        var index = 0
        dex.classes.forEach { classDef ->
            if (index == 0 || index == total - 1 || (index and 0x3FF) == 0) {
                onClassProgress(index + 1, total)
            }
            classes += DexClassInfo(
                name = classDef.type,
                dexPath = file.absolutePath,
                superClass = classDef.superclass,
                interfaces = classDef.interfaces.toList(),
                access = classDef.accessFlags,
                fields = classDef.fields.map { field ->
                    DexFieldInfo(
                        name = field.name,
                        type = field.type,
                        access = field.accessFlags
                    )
                },
                methods = classDef.methods.map { method ->
                    DexMethodInfo(
                        name = method.name,
                        returnType = method.returnType,
                        parameterTypes = method.parameterTypes.map { it },
                        access = method.accessFlags
                    )
                }
            )
            index++
        }
        classes
    }.getOrElse { emptyList() }

    fun buildPackageTree(classes: List<DexClassInfo>): DexPackageNode {
        val tree = Tree<String, PackagePayload>(TreeNode(""))
        if (tree.root.value == null) tree.root.value = PackagePayload()
        for (cls in classes) {
            val className = cls.name
                .removePrefix("L")
                .removeSuffix(";")
                .replace('/', '.')

            val lastDot = className.lastIndexOf('.')
            if (lastDot == -1) {
                // Default package class like "a"：直接挂到根，避免冗余拷贝
                tree.root.value!!.classes.add(cls)
                continue
            }

            val parts = className.substring(0, lastDot).split('.')
            val node = tree.getOrCreate(parts)
            if (node.value == null) node.value = PackagePayload()
            // 直接持有原始类，显示名在 UI 层由类型串派生（见 PackageTreeView.simpleClassName）
            node.value!!.classes.add(cls)
        }
        computeSubtreeStats(tree.root)
        sortPackageTree(tree.root)
        return tree.root
    }

    /** 后序遍历，预计算每棵子树的类名集合与数量，供选择态/批量操作 O(1) 取值。 */
    private fun computeSubtreeStats(node: DexPackageNode) {
        for (child in node.children) computeSubtreeStats(child)
        val names = LinkedHashSet<String>()
        node.value?.classes?.let { list ->
            for (c in list) {
                val name = c.fullName.ifBlank { c.name }
                if (name.isNotBlank()) names.add(name)
            }
        }
        for (child in node.children) {
            child.value?.subtreeClassNames?.let { names.addAll(it) }
        }
        node.value?.subtreeClassNames = names
        node.value?.subtreeClassCount = names.size
    }

    private fun sortPackageTree(node: DexPackageNode) {
        node.children.sortBy { it.key }
        for (child in node.children) {
            sortPackageTree(child)
        }
    }

    fun isDexFile(file: File): Boolean {
        if (!file.exists() || file.length() < 8) return false
        val ext = file.name.lowercase()
        if (ext.endsWith(".dex")) return true
        return false
    }

    fun findDexFilesInDirectory(directoryPath: String): List<File> {
        val dir = File(directoryPath)
        if (!dir.isDirectory) return emptyList()
        return dir.listFiles()?.filter { it.name.lowercase().endsWith(".dex") }?.sortedBy { it.name } ?: emptyList()
    }

    /**
     * 将 DEX 转为 class 文件目录。Android 没有 zipfs，不能直接写 JAR。
     */
    @Suppress("NewApi")
    fun convertDexToClassDir(dexFile: File, outputDir: File) {
        outputDir.mkdirs()
        Dex2jar.from(dexFile).to(outputDir.toPath())
    }

    /**
     * 将 DEX 转为 JAR。Android 上先转 class 目录，再用 JarOutputStream 打包。
     */
    @Suppress("NewApi")
    fun convertToJar(dexFile: File, outputFile: File) {
        val tempDir = File(
            outputFile.parentFile ?: dexFile.parentFile,
            "dex2jar_${currentTimeMillis()}"
        )
        try {
            convertDexToClassDir(dexFile, tempDir)
            packDirToJar(tempDir, outputFile)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun packDirToJar(sourceDir: File, jarFile: File) {
        jarFile.parentFile?.mkdirs()
        JarOutputStream(FileOutputStream(jarFile)).use { jarOut ->
            sourceDir.walkTopDown()
                .filter { it.isFile }
                .forEach { file ->
                    val entryName = file.relativeTo(sourceDir).invariantSeparatorsPath
                    jarOut.putNextEntry(JarEntry(entryName))
                    file.inputStream().use { input -> input.copyTo(jarOut) }
                    jarOut.closeEntry()
                }
        }
    }

    fun extractClassDex(dexFile: File, className: String, outputFile: File) {
        val dex = DexFileFactory.loadDexFile(dexFile, null)
        val targetType = toDexType(className)
        val classDef = dex.classes.firstOrNull { it.type == targetType }
            ?: throw IllegalArgumentException("Class not found: $targetType")

        outputFile.parentFile?.mkdirs()
        val dexPool = DexPool(dex.opcodes)
        dexPool.internClass(classDef)
        val dataStore = FileDataStore(outputFile)
        try {
            dexPool.writeTo(dataStore)
        } finally {
            dataStore.close()
        }
    }

    /**
     * 从 DEX 文件中提取指定类的 smali 代码
     * @param dexFile DEX 文件
     * @param className 类全名（如 Lcom/example/MainActivity;）
     * @param stripLineInfo 是否移除 .line 行号调试指令
     * @return smali 代码字符串
     */
    fun extractSmaliCode(dexFile: File, className: String, stripLineInfo: Boolean = false): String {
        val dex = DexFileFactory.loadDexFile(dexFile, null)
        val targetName = toDexType(className).removePrefix("L").removeSuffix(";")

        for (classDef in dex.classes) {
            val currentName = classDef.type.removePrefix("L").removeSuffix(";")
            if (currentName == targetName) {
                val options = BaksmaliOptions()
                val classDefinition = ClassDefinition(options, classDef)
                val stringWriter = StringWriter()
                val writer = BaksmaliWriter(stringWriter)
                classDefinition.writeTo(writer)
                writer.flush()
                val smali = stringWriter.toString()
                return if (stripLineInfo) SmaliCodeHelper.stripLineDirectives(smali) else smali
            }
        }
        return "// Class not found: $className"
    }

    private fun toDexType(className: String): String {
        val normalized = className.trim()
        return if (normalized.startsWith("L") && normalized.endsWith(";")) {
            normalized
        } else {
            "L${normalized.replace('.', '/')};"
        }
    }

/**
 * 编辑会话缓存：按 dex 绝对路径缓存已加载的类映射与临时目录，
 * 避免每次保存都全量重读并重排整包 dex（O(n)），仅替换被修改的那一个类。
 */
private data class DexEditCache(
    val opcodes: Opcodes,
    /** 类名（去 L...; 前缀）到 ClassDef 的映射，编辑过程中被原地修改 */
    val classMap: MutableScatterMap<String, ClassDef>,
    val tempDir: File
)

private val dexEditCache = MutableScatterMap<String, DexEditCache>()

/**
 * 开始一个 dex 编辑会话：预加载类映射并复用同一临时目录。
 * 应在打开 smali 编辑器时调用一次，结束（退出编辑器）时调用 [clearDexEditContext]。
 */
fun beginDexEdit(dexFile: File) {
    loadDexClassMap(dexFile)
}

/**
 * 释放 dex 编辑会话占用的内存与临时目录。
 */
fun clearDexEditContext(dexPath: String) {
    val key = File(dexPath).absolutePath
    dexEditCache.remove(key)?.let { it.tempDir.deleteRecursively() }
}

/**
 * 将 dex 的类加载进缓存（绝对路径为键，重复调用直接复用）。
 */
private fun loadDexClassMap(dexFile: File): DexEditCache {
    val key = dexFile.absolutePath
    dexEditCache[key]?.let { return it }
    val dex = DexFileFactory.loadDexFile(dexFile, null)
    val map = MutableScatterMap<String, ClassDef>()
    for (classDef in dex.classes) {
        map[classDef.type.removePrefix("L").removeSuffix(";")] = classDef
    }
    val tempDir = File(getTempDir(), "smali_save_${currentTimeMillis()}_${key.hashCode()}")
    tempDir.mkdirs()
    val cache = DexEditCache(dex.opcodes, map, tempDir)
    dexEditCache[key] = cache
    return cache
}

/**
 * 将修改后的 smali 代码保存回 DEX 文件。
 * 流程：将 smali 汇编成 dex → 仅替换缓存中对应的类 → 重写整包 dex。
 * 通过 [loadDexClassMap] 的会话缓存，省去每次保存的全量重读与重排。
 */
@Synchronized
fun saveSmaliToDex(dexFile: File, className: String, smaliContent: String) {
    val targetType = toDexType(className)
    val targetName = targetType.removePrefix("L").removeSuffix(";")
    val cache = loadDexClassMap(dexFile)
    check(cache.classMap.containsKey(targetName)) { "DEX 中找不到类 $targetType" }
    val saveDir = java.nio.file.Files.createTempDirectory(dexFile.absoluteFile.parentFile.toPath(), ".smali-save-").toFile()
    try {
        val smaliFile = File(saveDir, "input.smali").apply { writeText(smaliContent) }
        val assembledFile = File(saveDir, "assembled.dex")
        val options = SmaliOptions().apply {
            outputDexFile = assembledFile.absolutePath
            if (cache.opcodes.api > 0) apiLevel = cache.opcodes.api
        }
        check(Smali.assemble(options, smaliFile.absolutePath) && assembledFile.isFile) {
            "Smali 汇编失败，请检查指令、寄存器及字面量是否合法"
        }
        val assembled = DexFileFactory.loadDexFile(assembledFile, cache.opcodes).classes
        AndroidRecompileGuard.requireSmaliClass(targetType, assembled.map { it.type }.toSet())
        val replacement = assembled.single()

        val tempOutput = File(saveDir, "result.dex")
        val pool = DexPool(cache.opcodes)
        cache.classMap.forEach { key, classDef ->
            pool.internClass(if (key == targetName) replacement else classDef)
        }
        val store = FileDataStore(tempOutput)
        try {
            pool.writeTo(store)
        } finally {
            store.close()
        }
        check(DexFileFactory.loadDexFile(tempOutput, cache.opcodes).classes.any { it.type == targetType }) {
            "回编译后的 DEX 缺少类 $targetType"
        }
        DexBackupManager.ensureBackup(dexFile)
        AndroidRecompileGuard.replaceFile(tempOutput.toPath(), dexFile.toPath())
        cache.classMap[targetName] = replacement
    } finally {
        saveDir.deleteRecursively()
    }
}

    /**
     * 从 DEX 中删除指定类并写回文件。
     * @param dexFile DEX 文件
     * @param classNames 类全名集合（支持 `Lcom/foo/Bar;` 或 `com.foo.Bar`）
     */
    fun removeClassesFromDex(dexFile: File, classNames: Set<String>) {
        if (classNames.isEmpty()) return
        DexBackupManager.ensureBackup(dexFile)
        val targets = classNames.map { toDexType(it).removePrefix("L").removeSuffix(";") }.toSet()
        val originalDex = DexFileFactory.loadDexFile(dexFile, null)
        val tempDir = File(getTempDir(), "dex_remove_${currentTimeMillis()}")
        tempDir.mkdirs()
        val tempOutput = File(tempDir, "result.dex")
        val dexPool = DexPool(originalDex.opcodes)
        var removed = 0
        for (classDef in originalDex.classes) {
            val currentName = classDef.type.removePrefix("L").removeSuffix(";")
            if (currentName in targets) {
                removed++
            } else {
                dexPool.internClass(classDef)
            }
        }
        if (removed == 0) {
            tempDir.deleteRecursively()
            return
        }
        val dataStore = FileDataStore(tempOutput)
        try {
            dexPool.writeTo(dataStore)
        } finally {
            dataStore.close()
        }
        dexFile.delete()
        tempOutput.copyTo(dexFile)
        tempDir.deleteRecursively()
    }

    /**
     * 合并多个 DEX 文件为一个
     * @param dexFiles 要合并的 DEX 文件列表
     * @param outputFile 输出文件
     */
    fun mergeDexFiles(dexFiles: List<File>, outputFile: File) {
        require(dexFiles.isNotEmpty()) { "No DEX files to merge" }
        val allClasses = mutableListOf<org.jf.dexlib2.iface.ClassDef>()
        var opcodes: org.jf.dexlib2.Opcodes? = null
        for (file in dexFiles) {
            val dex = DexFileFactory.loadDexFile(file, null)
            if (opcodes == null) opcodes = dex.opcodes
            allClasses.addAll(dex.classes)
        }
        outputFile.parentFile?.mkdirs()
        val dexPool = DexPool(opcodes!!)
        for (classDef in allClasses) {
            dexPool.internClass(classDef)
        }
        val dataStore = FileDataStore(outputFile)
        try {
            dexPool.writeTo(dataStore)
        } finally {
            dataStore.close()
        }
    }
}
