package zhiqiu.app.fileobservers.core.util

import com.googlecode.d2j.dex.Dex2jar
import com.googlecode.d2j.node.DexFileNode
import com.googlecode.d2j.reader.DexFileReader
import org.jf.baksmali.Adaptors.ClassDefinition
import org.jf.baksmali.BaksmaliOptions
import org.jf.baksmali.formatter.BaksmaliWriter
import org.jf.dexlib2.DexFileFactory
import org.jf.dexlib2.writer.io.FileDataStore
import org.jf.dexlib2.writer.pool.DexPool
import org.jf.smali.Smali
import org.jf.smali.SmaliOptions
import zhiqiu.app.fileobservers.currentTimeMillis
import zhiqiu.app.fileobservers.getTempDir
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

data class DexPackageNode(
    val name: String,
    val children: MutableList<DexPackageNode> = mutableListOf(),
    val classes: MutableList<DexClassInfo> = mutableListOf()
)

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
        return allClasses.sortedBy { it.name }
    }

    data class DexValidationResult(
        val validFiles: List<File>,
        val failedFiles: List<FailedDexFile>
    )

    data class FailedDexFile(
        val file: File,
        val reason: String
    )

    fun validateDexFiles(dexFiles: List<File>): DexValidationResult {
        val valid = mutableListOf<File>()
        val failed = mutableListOf<FailedDexFile>()
        for (file in dexFiles) {
            val result = runCatching {
                val reader = DexFileReader(file)
                val fileNode = DexFileNode()
                reader.accept(fileNode, DexFileReader.SKIP_CODE or DexFileReader.SKIP_DEBUG or DexFileReader.SKIP_ANNOTATION)
            }
            result.onSuccess { valid.add(file) }
                .onFailure { failed.add(FailedDexFile(file, it.message ?: "Unknown error")) }
        }
        return DexValidationResult(valid, failed)
    }

    private fun parseSingleDex(
        file: File,
        onClassProgress: (parsed: Int, total: Int) -> Unit = { _, _ -> }
    ): List<DexClassInfo> = runCatching {
        val dex = DexFileFactory.loadDexFile(file, null)
        val classDefs = dex.classes.toList()
        val total = classDefs.size
        classDefs.mapIndexed { index, classDef ->
            if (index == 0 || index == total - 1 || (index and 0x3FF) == 0) {
                onClassProgress(index + 1, total)
            }
            DexClassInfo(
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
        }
    }.getOrElse { emptyList() }

    fun buildPackageTree(classes: List<DexClassInfo>): DexPackageNode {
        val root = DexPackageNode(name = "")
        for (cls in classes) {
            val className = cls.name
                .removePrefix("L")
                .removeSuffix(";")
                .replace('/', '.')

            val lastDot = className.lastIndexOf('.')
            if (lastDot == -1) {
                // Default package class like "a"
                root.classes.add(cls.copy(name = className, fullName = cls.name))
                continue
            }

            val packageName = className.substring(0, lastDot)
            val simpleName = className.substring(lastDot + 1)

            val parts = packageName.split('.')
            var current = root
            for (part in parts) {
                val existing = current.children.find { it.name == part }
                if (existing != null) {
                    current = existing
                } else {
                    val newNode = DexPackageNode(name = part)
                    current.children.add(newNode)
                    current = newNode
                }
            }
            current.classes.add(cls.copy(name = simpleName, fullName = cls.name))
        }
        sortPackageNode(root)
        return root
    }

    private fun sortPackageNode(node: DexPackageNode) {
        node.children.sortBy { it.name }
        node.classes.sortBy { it.name }
        for (child in node.children) {
            sortPackageNode(child)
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
     * @return smali 代码字符串
     */
    fun extractSmaliCode(dexFile: File, className: String): String {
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
                return stringWriter.toString()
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
     * 将修改后的 smali 代码保存回 DEX 文件
     * 流程：将 smali 汇编成 dex → 替换原 DEX 中对应的类
     */
    fun saveSmaliToDex(dexFile: File, className: String, smaliContent: String) {
        DexBackupManager.ensureBackup(dexFile)
        val targetName = toDexType(className).removePrefix("L").removeSuffix(";")

        // 将 smali 写入临时目录（保持包目录结构）
        val tempDir = File(getTempDir(), "smali_save_${currentTimeMillis()}")
        tempDir.mkdirs()
        val smaliFile = File(tempDir, "$targetName.smali".replace('/', File.separatorChar))
        smaliFile.parentFile?.mkdirs()
        smaliFile.writeText(smaliContent)

        // 用 smali 汇编器编译成 dex
        val outputDex = File(tempDir, "output.dex")
        val smaliOptions = SmaliOptions()
        smaliOptions.outputDexFile = outputDex.absolutePath
        val success = Smali.assemble(smaliOptions, tempDir.absolutePath)
        if (!success || !outputDex.exists()) {
            tempDir.deleteRecursively()
            throw RuntimeException("Smali assembly failed")
        }

        // 先读取原 DEX 内容到内存
        val originalDex = DexFileFactory.loadDexFile(dexFile, null)
        val assembledDex = DexFileFactory.loadDexFile(outputDex, null)
        val assembledClass = assembledDex.classes.firstOrNull()
            ?: throw RuntimeException("Assembled DEX is empty")

        // 写入临时文件，避免读写同一文件
        val tempOutput = File(tempDir, "result.dex")
        val dexPool = DexPool(originalDex.opcodes)
        for (classDef in originalDex.classes) {
            val currentName = classDef.type.removePrefix("L").removeSuffix(";")
            if (currentName == targetName) {
                dexPool.internClass(assembledClass)
            } else {
                dexPool.internClass(classDef)
            }
        }

        val dataStore = FileDataStore(tempOutput)
        try {
            dexPool.writeTo(dataStore)
        } finally {
            dataStore.close()
        }

        // 用临时文件替换原文件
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
