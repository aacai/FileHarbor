package zhiqiu.app.fileobservers.core.util

import androidx.collection.MutableScatterMap
import org.jf.baksmali.Adaptors.ClassDefinition
import org.jf.baksmali.BaksmaliOptions
import org.jf.baksmali.formatter.BaksmaliWriter
import org.jf.dexlib2.DexFileFactory
import org.jf.dexlib2.iface.ClassDef
import org.jf.dexlib2.writer.io.FileDataStore
import org.jf.dexlib2.writer.pool.DexPool
import org.jf.smali.Smali
import org.jf.smali.SmaliOptions
import zhiqiu.app.fileobservers.currentTimeMillis
import zhiqiu.app.fileobservers.getTempDir
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.PrintStream
import java.io.StringWriter
import java.io.Serializable
import java.util.Collections
import java.util.LinkedHashMap

data class ObfuscateConfig(
    val depth: ObfuscateDepth = ObfuscateDepth.MEDIUM,
    val targetClasses: Set<String> = emptySet(),
    val targetPackages: Set<String> = emptySet(),
    val keepRules: List<ProGuardRule> = emptyList(),
    val debugMode: Boolean = false,
    val enableKeepRules: Boolean = true
)

enum class ObfuscateDepth(val level: Int) {
    LIGHT(1),
    MEDIUM(2),
    HEAVY(3)
}

enum class RuleType {
    KEEP,
    KEEP_CLASS_MEMBERS,
    KEEP_NAMES,
    DONT_OBFUSCATE,
    DONT_OPTIMIZE,
    DONT_WARN
}

data class ProGuardRule(
    val type: RuleType,
    val classPattern: String? = null,
    val extendsClass: String? = null,
    val implementsClass: String? = null,
    val isAnnotation: Boolean = false,
    val memberPatterns: List<String> = emptyList(),
    val modifier: String? = null
) {
    fun matchesClass(dotName: String): Boolean {
        if (classPattern == null) return false
        val regex = ProGuardRulesParser.patternToRegex(classPattern)
        return regex.matches(dotName)
    }

    /**
     * 检查方法是否匹配 keep 规则的成员模式
     * 支持: <init>, <methods>, <fields>, native <methods>, public static **[] values() 等
     * 也支持 * 通配符（匹配所有成员）
     */
    fun matchesMethod(methodName: String, methodDescriptor: String, accessFlags: Int): Boolean {
        if (memberPatterns.isEmpty()) return false
        return memberPatterns.any { pattern ->
            ProGuardRulesParser.matchesMemberPattern(pattern, methodName, methodDescriptor, accessFlags)
        }
    }
}

data class ObfuscateResult(
    val totalMethods: Int,
    val obfuscatedMethods: Int,
    val skippedMethods: Int,
    val targetMethods: Int = 0,
    val keptMethods: Int = 0,
    val errors: List<String>,
    val debugInfo: ObfuscationDebugInfo? = null
) : Serializable

data class ObfuscationDebugInfo(
    val obfuscatedClasses: List<String> = emptyList(),
    val skippedClasses: List<ClassSkipReason> = emptyList(),
    val keptClasses: List<String> = emptyList(),
    val ruleMatches: List<RuleMatchInfo> = emptyList(),
    val skippedMethods: List<MethodSkipInfo> = emptyList(),
    val obfuscatedMethods: List<MethodInfoDebug> = emptyList(),
    val keptMethods: List<MethodInfoDebug> = emptyList()
) : Serializable

data class ClassSkipReason(
    val className: String,
    val reason: String
) : java.io.Serializable

data class RuleMatchInfo(
    val rule: String,
    val matchedClasses: List<String> = emptyList()
) : Serializable

/** 方法调试信息（Java 风格签名） */
data class MethodInfoDebug(
    val className: String,
    val javaSignature: String,
    val reason: String = ""
) : Serializable

/** 被跳过的方法信息 */
data class MethodSkipInfo(
    val className: String,
    val javaSignature: String,
    val reason: String
) : Serializable

private data class MethodInfo(
    val name: String,
    val descriptor: String,
    val accessFlags: Int
)

private data class MethodTransformResult(
    val text: String,
    val applied: Boolean,
    val reason: String
)

private data class ScratchAllocation(
    val register: Int,
    val registerCount: Int
)

enum class MatchResult {
    OBFUSCATE,
    KEPT_BY_RULE,
    NOT_IN_TARGET
}

enum class ObfuscationPhase {
    LOADING_DEX,
    DISASSEMBLING,
    TRANSFORMING,
    WRITING_SMALI,
    ASSEMBLING_DEX,
    COMPLETED
}

data class ObfuscationProgress(
    val phase: ObfuscationPhase = ObfuscationPhase.LOADING_DEX,
    val dexName: String = "",
    val dexIndex: Int = 0,
    val totalDexCount: Int = 0,
    val currentClassName: String = "",
    val currentIndex: Int = 0,
    val totalCount: Int = 0,
    val message: String = ""
)

object ControlFlowObfuscator {

    // 全局计数器，用于生成唯一的不透明谓词标签
    private var opaquePredicateCounter = 0

    fun obfuscateDex(
        dexFile: File,
        outputFile: File,
        config: ObfuscateConfig,
        onProgress: (ObfuscationProgress) -> Unit = {}
    ): ObfuscateResult {
        opaquePredicateCounter = 0
        onProgress(ObfuscationProgress(phase = ObfuscationPhase.LOADING_DEX, dexName = dexFile.name))
        val dex = DexFileFactory.loadDexFile(dexFile, null)
        val errors = mutableListOf<String>()
        var totalMethods = 0
        var obfuscatedMethods = 0
        var skippedMethods = 0
        var targetMethods = 0
        var keptMethods = 0

        // 调试信息收集
        val debugObfuscatedClasses = mutableListOf<String>()
        val debugSkippedClasses = mutableListOf<ClassSkipReason>()
        val debugKeptClasses = mutableListOf<String>()
        val debugRuleMatches = mutableMapOf<String, MutableList<String>>()
        // 方法级别调试信息
        val debugSkippedMethods = mutableListOf<MethodSkipInfo>()
        val debugObfuscatedMethods = mutableListOf<MethodInfoDebug>()
        val debugKeptMethods = mutableListOf<MethodInfoDebug>()

        val allClasses = dex.classes.toList()

        // 调试模式：记录每个类的匹配结果和原因
        val targetClasses = if (config.debugMode) {
            allClasses.filter { classDef ->
                val className = classDef.type.removePrefix("L").removeSuffix(";").replace('/', '.')
                val result = shouldObfuscateClassWithReason(classDef, config)
                when (result.first) {
                    MatchResult.OBFUSCATE -> {
                        debugObfuscatedClasses.add(className)
                    }
                    MatchResult.KEPT_BY_RULE -> {
                        debugKeptClasses.add(className)
                        debugRuleMatches.getOrPut(result.second) { mutableListOf() }.add(className)
                    }
                    MatchResult.NOT_IN_TARGET -> {
                        debugSkippedClasses.add(ClassSkipReason(className, result.second))
                    }
                }
                result.first == MatchResult.OBFUSCATE
            }
        } else {
            allClasses.filter { classDef ->
                shouldObfuscateClass(classDef, config)
            }
        }

        // 统计所有方法数（包括非目标类）
        for (classDef in allClasses) {
            for (method in classDef.methods) {
                totalMethods++
            }
        }

        // 统计目标类的方法数
        for (classDef in targetClasses) {
            for (method in classDef.methods) {
                targetMethods++
            }
        }

        val totalTarget = targetClasses.size
        val tempDir = File(getTempDir(), "cfg_obf_${currentTimeMillis()}")
        tempDir.mkdirs()

        try {
            var classIndex = 0
            for (classDef in targetClasses) {
                classIndex++
                val className = classDef.type.removePrefix("L").removeSuffix(";")

                onProgress(
                    ObfuscationProgress(
                        phase = ObfuscationPhase.DISASSEMBLING,
                        dexName = dexFile.name,
                        currentClassName = className,
                        currentIndex = classIndex,
                        totalCount = totalTarget
                    )
                )

                val smaliResult = runCatching {
                    val options = BaksmaliOptions().apply {
                        apiLevel = dex.opcodes.api
                        allowOdex = true
                    }
                    val classDefinition = ClassDefinition(options, classDef)
                    val stringWriter = StringWriter()
                    val writer = BaksmaliWriter(stringWriter)
                    classDefinition.writeTo(writer)
                    writer.flush()
                    stringWriter.toString()
                }

                val smaliText = smaliResult.getOrElse {
                    errors.add("Failed to disassemble ${classDef.type}: ${it.message}")
                    null
                } ?: continue

                onProgress(
                    ObfuscationProgress(
                        phase = ObfuscationPhase.TRANSFORMING,
                        dexName = dexFile.name,
                        currentClassName = className,
                        currentIndex = classIndex,
                        totalCount = totalTarget
                    )
                )

                val classDotName = className.replace('/', '.')
                val transformedSmali = transformClassSmali(smaliText, config, classDotName) { obfuscated, skipped, kept, err,
                                                                                              skipMethods, obfMethods, keptMethodsList ->
                    obfuscatedMethods += obfuscated
                    skippedMethods += skipped
                    keptMethods += kept
                    errors.addAll(err)
                    if (config.debugMode) {
                        debugSkippedMethods.addAll(skipMethods)
                        debugObfuscatedMethods.addAll(obfMethods)
                        debugKeptMethods.addAll(keptMethodsList)
                    }
                }

                onProgress(
                    ObfuscationProgress(
                        phase = ObfuscationPhase.WRITING_SMALI,
                        dexName = dexFile.name,
                        currentClassName = className,
                        currentIndex = classIndex,
                        totalCount = totalTarget
                    )
                )

                val smaliFileName = "${classDef.type.removePrefix("L").removeSuffix(";")}.smali"
                val smaliFile = File(tempDir, smaliFileName.replace('/', File.separatorChar))
                smaliFile.parentFile?.mkdirs()
                smaliFile.writeText(transformedSmali)
            }

            onProgress(
                ObfuscationProgress(
                    phase = ObfuscationPhase.ASSEMBLING_DEX,
                    dexName = dexFile.name,
                    currentIndex = totalTarget,
                    totalCount = totalTarget
                )
            )

            val obfuscatedTypeSet = targetClasses.map { it.type }.toSet()
            outputFile.parentFile?.mkdirs()

            if (targetClasses.isNotEmpty()) {
                // 批量汇编到临时文件（不直接写 outputFile）
                val bulkOutputFile = File(tempDir, "bulk_output.dex")
                val smaliOptions = SmaliOptions().apply {
                    outputDexFile = bulkOutputFile.absolutePath
                    allowOdexOpcodes = true
                    apiLevel = dex.opcodes.api
                }

                val (bulkSuccess, stderrOutput) = captureStderr {
                    Smali.assemble(smaliOptions, tempDir.absolutePath)
                }

                val obfuscatedClassMap = MutableScatterMap<String, ClassDef>()

                if (bulkSuccess && bulkOutputFile.exists()) {
                    runCatching { DexFileFactory.loadDexFile(bulkOutputFile, null) }
                        .getOrNull()?.classes?.forEach { cls ->
                            if (cls.type in obfuscatedTypeSet) {
                                obfuscatedClassMap[cls.type] = cls
                            }
                        }
                } else {
                    // 报告批量汇编失败的详细错误
                    val errText = stderrOutput.trim()
                    if (errText.isNotEmpty()) {
                        val errorLines = errText.lines().filter { it.isNotBlank() }.take(10)
                        errors.add("Smali assembly failed for ${dexFile.name}: ${errorLines.joinToString(" | ")}")
                    } else {
                        errors.add("Smali assembly failed for ${dexFile.name}")
                    }

                    // 回退策略：逐个类单独汇编，挽救能成功的类
                    val smaliFiles = tempDir.walkTopDown()
                        .filter { it.isFile && it.name.endsWith(".smali") }
                        .toList()

                    for (smaliFile in smaliFiles) {
                        val perClassDir = File(tempDir, "per_class_${System.nanoTime()}")
                        perClassDir.mkdirs()
                        val relPath = smaliFile.relativeTo(tempDir).path
                        val destFile = java.io.File(perClassDir, relPath)
                        destFile.parentFile?.mkdirs()
                        smaliFile.copyTo(destFile, overwrite = true)

                        val perClassOutput = File(perClassDir, "output.dex")
                        val perClassOptions = SmaliOptions().apply {
                            outputDexFile = perClassOutput.absolutePath
                            allowOdexOpcodes = true
                            apiLevel = dex.opcodes.api
                        }

                        val (perSuccess, perStderr) = captureStderr {
                            Smali.assemble(perClassOptions, perClassDir.absolutePath)
                        }

                        if (perSuccess && perClassOutput.exists()) {
                            runCatching { DexFileFactory.loadDexFile(perClassOutput, null) }
                                .getOrNull()?.classes?.forEach { cls ->
                                    obfuscatedClassMap[cls.type] = cls
                                }
                        } else {
                            val className = smaliFile.nameWithoutExtension
                                .replace(File.separatorChar, '.')
                            val perErr = perStderr.trim().lines()
                                .filter { it.isNotBlank() }.take(3)
                                .joinToString(" | ").ifBlank { "unknown error" }
                            errors.add("  -> $className: $perErr")
                        }

                        perClassDir.deleteRecursively()
                    }
                }

                // 统一合并：混淆成功的类用新版本，其余用原始版本
                val dexPool = DexPool(dex.opcodes)
                for (classDef in allClasses) {
                    if (classDef.type in obfuscatedTypeSet && obfuscatedClassMap.containsKey(classDef.type)) {
                        dexPool.internClass(obfuscatedClassMap[classDef.type]!!)
                    } else {
                        dexPool.internClass(classDef)
                        if (classDef.type in obfuscatedTypeSet) {
                            for (method in classDef.methods) {
                                skippedMethods++
                            }
                        }
                    }
                }
                val dataStore = FileDataStore(outputFile)
                try {
                    dexPool.writeTo(dataStore)
                } catch (e: Exception) {
                    errors.add("Failed to merge DEX: ${e.message}")
                } finally {
                    dataStore.close()
                }
            } else {
                val dexPool = DexPool(dex.opcodes)
                for (classDef in allClasses) {
                    dexPool.internClass(classDef)
                    for (method in classDef.methods) {
                        skippedMethods++
                    }
                }
                val dataStore = FileDataStore(outputFile)
                try {
                    dexPool.writeTo(dataStore)
                } catch (e: Exception) {
                    errors.add("Failed to write DEX: ${e.message}")
                } finally {
                    dataStore.close()
                }
            }
        } finally {
            tempDir.deleteRecursively()
        }

        return ObfuscateResult(
            totalMethods = totalMethods,
            obfuscatedMethods = obfuscatedMethods,
            skippedMethods = skippedMethods,
            targetMethods = targetMethods,
            keptMethods = keptMethods,
            errors = errors,
            debugInfo = if (config.debugMode) {
                ObfuscationDebugInfo(
                    obfuscatedClasses = debugObfuscatedClasses.sorted(),
                    skippedClasses = debugSkippedClasses.sortedBy { it.className },
                    keptClasses = debugKeptClasses.sorted(),
                    ruleMatches = debugRuleMatches.map { (rule, classes) ->
                        RuleMatchInfo(rule, classes.sorted())
                    },
                    skippedMethods = debugSkippedMethods,
                    obfuscatedMethods = debugObfuscatedMethods,
                    keptMethods = debugKeptMethods
                )
            } else null
        )
    }

    fun obfuscateDexFiles(
        dexFiles: List<File>,
        outputFiles: List<File>,
        config: ObfuscateConfig,
        onProgress: (ObfuscationProgress) -> Unit = {}
    ): List<ObfuscateResult> {
        val results = mutableListOf<ObfuscateResult>()
        for ((index, pair) in dexFiles.zip(outputFiles).withIndex()) {
            val (dexFile, outputFile) = pair
            val wrappedCallback: (ObfuscationProgress) -> Unit = { p ->
                onProgress(p.copy(dexIndex = index, totalDexCount = dexFiles.size))
            }
            val result = obfuscateDex(dexFile, outputFile, config, wrappedCallback)
            results.add(result)
        }
        onProgress(ObfuscationProgress(phase = ObfuscationPhase.COMPLETED))
        return results
    }

    private fun transformClassSmali(
        smaliText: String,
        config: ObfuscateConfig,
        classDotName: String,
        stats: (obfuscated: Int, skipped: Int, kept: Int, errors: List<String>,
                skippedMethodDetails: List<MethodSkipInfo>,
                obfuscatedMethodDetails: List<MethodInfoDebug>,
                keptMethodDetails: List<MethodInfoDebug>) -> Unit
    ): String {
        val lines = smaliText.lines()
        val result = StringBuilder()
        var i = 0
        var obfuscatedCount = 0
        var skippedCount = 0
        var keptCount = 0
        val errorList = mutableListOf<String>()
        val skippedMethodsDebug = mutableListOf<MethodSkipInfo>()
        val obfuscatedMethodsDebug = mutableListOf<MethodInfoDebug>()
        val keptMethodsDebug = mutableListOf<MethodInfoDebug>()

        // 预编译当前类匹配的 keep 规则
        val applicableKeepRules = config.keepRules.filter { rule ->
            when (rule.type) {
                RuleType.KEEP, RuleType.KEEP_NAMES, RuleType.KEEP_CLASS_MEMBERS -> {
                    rule.classPattern == null || rule.matchesClass(classDotName)
                }
                else -> false
            }
        }

        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trim()

            if (trimmed.startsWith(".method")) {
                val methodBlock = mutableListOf<String>()
                methodBlock.add(line)
                i++
                while (i < lines.size && lines[i].trim() != ".end method") {
                    methodBlock.add(lines[i])
                    i++
                }
                if (i < lines.size) {
                    methodBlock.add(lines[i])
                    i++
                }

                val methodInfo = extractMethodInfo(trimmed)
                val methodName = methodInfo.name
                val javaSig = smaliToJavaSignature(methodName, methodInfo.descriptor, methodInfo.accessFlags)

                // 检查方法是否被 keep 规则保留
                val isMethodKept = isMethodKeptByRules(methodInfo, applicableKeepRules)

                if (isMethodKept) {
                    keptCount++
                    if (config.debugMode) {
                        keptMethodsDebug.add(MethodInfoDebug(classDotName, javaSig, "keep 规则保留"))
                    }
                    methodBlock.forEach { result.appendLine(it) }
                } else if (isSkippableMethod(methodName)) {
                    skippedCount++
                    if (config.debugMode) {
                        val reason = when (methodName) {
                            "<clinit>" -> "<clinit> 类初始化方法"
                            "<init>" -> "<init> 构造函数（UninitThis 类型安全）"
                            else -> "跳过"
                        }
                        skippedMethodsDebug.add(MethodSkipInfo(classDotName, javaSig, reason))
                    }
                    methodBlock.forEach { result.appendLine(it) }
                } else {
                    val hasImpl = methodBlock.any { it.trim().startsWith(".registers") || it.trim().startsWith(".locals") }
                    if (!hasImpl) {
                        skippedCount++
                        if (config.debugMode) {
                            val reason = when {
                                methodInfo.accessFlags and 0x0400 != 0 -> "abstract 方法（无方法体）"
                                methodInfo.accessFlags and 0x0100 != 0 -> "native 方法（无方法体）"
                                else -> "无方法体"
                            }
                            skippedMethodsDebug.add(MethodSkipInfo(classDotName, javaSig, reason))
                        }
                        methodBlock.forEach { result.appendLine(it) }
                    } else {
                        runCatching {
                            val transformed = transformMethodBlock(methodBlock, config)
                            result.append(transformed.text)
                            if (transformed.applied) {
                                obfuscatedCount++
                                if (config.debugMode) {
                                    obfuscatedMethodsDebug.add(MethodInfoDebug(classDotName, javaSig, transformed.reason))
                                }
                            } else {
                                skippedCount++
                                if (config.debugMode) {
                                    skippedMethodsDebug.add(MethodSkipInfo(classDotName, javaSig, transformed.reason))
                                }
                            }
                        }.onFailure {
                            errorList.add("$methodName: ${it.message}")
                            skippedCount++
                            if (config.debugMode) {
                                skippedMethodsDebug.add(MethodSkipInfo(classDotName, javaSig, "转换失败: ${it.message}"))
                            }
                            methodBlock.forEach { result.appendLine(it) }
                        }
                    }
                }
            } else {
                result.appendLine(line)
                i++
            }
        }

        stats(obfuscatedCount, skippedCount, keptCount, errorList,
            skippedMethodsDebug, obfuscatedMethodsDebug, keptMethodsDebug)
        return result.toString()
    }

    private fun transformMethodBlock(methodLines: List<String>, config: ObfuscateConfig): MethodTransformResult {
        val methodHeader = methodLines.first()
        val methodFooter = methodLines.last()
        val body = methodLines.subList(1, methodLines.size - 1)

        val registersIdx = body.indexOfFirst {
            it.trim().startsWith(".registers") || it.trim().startsWith(".locals")
        }
        if (registersIdx < 0) {
            return MethodTransformResult(methodLines.joinToString("\n") + "\n", false, "缺少寄存器声明")
        }

        val beforeCode = body.subList(0, registersIdx)
        val registersLine = body[registersIdx]
        val codeSection = body.subList(registersIdx + 1, body.size)

        val hasInstructions = codeSection
            .drop(findFirstCodeLineIndex(codeSection))
            .any { isExecutableInstruction(stripComment(it)) }
        if (!hasInstructions) {
            return MethodTransformResult(methodLines.joinToString("\n") + "\n", false, "无可混淆指令")
        }

        val originalRegCount = parseRegisterCount(registersLine)
        val isStatic = methodHeader.contains(" static ")
        // 使用寄存器槽位数计算（J/D 宽类型占 2 个寄存器）
        val paramRegCount = countParamRegistersFromHeader(methodHeader) + (if (isStatic) 0 else 1)
        val totalRegCount = if (registersLine.trim().startsWith(".locals")) {
            originalRegCount + paramRegCount
        } else {
            originalRegCount
        }
        val localRegCount = (totalRegCount - paramRegCount).coerceAtLeast(0)
        val normalizedCodeSection = rewriteParameterVRegistersToPRegisters(codeSection, localRegCount, paramRegCount)
        val scratch = findAvailableLowScratchRegister(
            normalizedCodeSection,
            localRegCount,
            paramRegCount,
            totalRegCount
        )
        val workingRegCount = scratch?.registerCount ?: totalRegCount
        val branchSafeScratch = scratch?.register?.takeIf { isLowBranchRegister(it) }

        val (obfuscatedCode, newRegCount) = obfuscateCodeSection(
            normalizedCodeSection,
            config,
            workingRegCount,
            branchSafeScratch
        )
        val originalCode = normalizedCodeSection.joinToString("\n") + "\n"
        if (newRegCount == workingRegCount && obfuscatedCode == originalCode) {
            return MethodTransformResult(
                methodLines.joinToString("\n") + "\n",
                false,
                "包含 try/catch、monitor、move-exception 或寄存器上限等不安全结构"
            )
        }

        val updatedRegistersLine = if (newRegCount > 0 && newRegCount != totalRegCount) {
            "    .registers $newRegCount"
        } else {
            registersLine
        }

        val sb = StringBuilder()
        sb.appendLine(methodHeader)
        beforeCode.forEach { sb.appendLine(it) }
        sb.appendLine(updatedRegistersLine)
        sb.append(obfuscatedCode)
        sb.appendLine(methodFooter)
        return MethodTransformResult(sb.toString(), true, "${config.depth.name.lowercase()} 控制流混淆")
    }

    /**
     * 从方法描述符中计算参数个数（不含 this）。
     * 描述符格式: (Ljava/lang/String;I[I)Z
     */
    private fun countParamsFromHeader(methodHeader: String): Int {
        val tokens = methodHeader.split(Regex("\\s+"))
        val descriptor = tokens.lastOrNull { it.contains("(") } ?: return 0
        return countParamsFromDescriptor(descriptor)
    }

    private fun countParamsFromDescriptor(descriptor: String): Int {
        var count = 0
        val start = descriptor.indexOf('(')
        if (start < 0) return 0
        var i = start + 1
        while (i < descriptor.length && descriptor[i] != ')') {
            when (descriptor[i]) {
                'L' -> { while (i < descriptor.length && descriptor[i] != ';') i++; count++ }
                '[' -> { while (i < descriptor.length && descriptor[i] == '[') i++
                    if (i < descriptor.length && descriptor[i] == 'L') {
                        while (i < descriptor.length && descriptor[i] != ';') i++
                    }
                    count++ }
                else -> count++
            }
            i++
        }
        return count
    }

    /**
     * 计算参数占用的寄存器槽位数（J/D 宽类型占 2 个寄存器）
     * 参考: https://m.blog.csdn.net/jia635/article/details/38270845
     * Long 和 Double 类型是 64 位的，需要 2 个寄存器
     */
    private fun countParamRegisters(descriptor: String): Int {
        var count = 0
        val start = descriptor.indexOf('(')
        if (start < 0) return 0
        var i = start + 1
        while (i < descriptor.length && descriptor[i] != ')') {
            when (descriptor[i]) {
                'J', 'D' -> { count += 2; i++ }
                'L' -> { while (i < descriptor.length && descriptor[i] != ';') i++; count++; i++ }
                '[' -> {
                    while (i < descriptor.length && descriptor[i] == '[') i++
                    if (i < descriptor.length && descriptor[i] == 'L') {
                        while (i < descriptor.length && descriptor[i] != ';') i++
                    }
                    count++; i++
                }
                else -> { count++; i++ }
            }
        }
        return count
    }

    /**
     * 从方法头提取描述符并计算参数占用的寄存器槽位数
     */
    private fun countParamRegistersFromHeader(methodHeader: String): Int {
        val tokens = methodHeader.split(Regex("\\s+"))
        val descriptor = tokens.lastOrNull { it.contains("(") } ?: return 0
        return countParamRegisters(descriptor)
    }

    /**
     * 剥离 smali 行中的注释（# 之后的内容）
     */
    private fun stripComment(line: String): String {
        val hashIdx = line.indexOf('#')
        return if (hashIdx >= 0) line.substring(0, hashIdx).trim() else line.trim()
    }

    private fun parseRegisterCount(line: String): Int {
        val trimmed = line.trim()
        return Regex("""\.(?:registers|locals)\s+(\d+)""")
            .find(trimmed)?.groupValues?.get(1)?.toIntOrNull() ?: 0
    }

    private fun updateRegistersLine(originalLine: String, newCount: Int): String {
        val trimmed = originalLine.trim()
        return if (trimmed.startsWith(".registers")) {
            "    .registers $newCount"
        } else {
            "    .locals $newCount"
        }
    }

    private fun rewriteParameterVRegistersToPRegisters(
        codeSection: List<String>,
        localRegCount: Int,
        paramRegCount: Int
    ): List<String> {
        if (paramRegCount <= 0) return codeSection
        val registerRegex = Regex("""\bv(\d+)\b""")
        return codeSection.map { line ->
            if (line.contains('"')) return@map line
            registerRegex.replace(line) { match ->
                val reg = match.groupValues[1].toIntOrNull() ?: return@replace match.value
                if (reg in localRegCount until localRegCount + paramRegCount) {
                    "p${reg - localRegCount}"
                } else {
                    match.value
                }
            }
        }
    }

    /**
     * if-* / packed-switch 只能使用 v0-v15。
     */
    private fun isLowBranchRegister(reg: Int): Boolean = reg in 0..15

    private fun findAvailableLowScratchRegister(
        codeSection: List<String>,
        localRegCount: Int,
        paramRegCount: Int,
        totalRegCount: Int
    ): ScratchAllocation? {
        if (localRegCount < 0) return null
        val usedRegisters = collectUsedRegisters(codeSection, localRegCount, paramRegCount)
        for (reg in 0 until minOf(localRegCount, 16)) {
            if (reg !in usedRegisters && isLowBranchRegister(reg)) {
                return ScratchAllocation(reg, totalRegCount)
            }
        }
        // 仅在新增槽位仍落在 v0-v15 时扩展 .registers
        if (localRegCount < 16 && totalRegCount < 255) {
            val newReg = localRegCount
            if (newReg !in usedRegisters && isLowBranchRegister(newReg)) {
                return ScratchAllocation(newReg, totalRegCount + 1)
            }
        }
        return null
    }

    private fun collectUsedRegisters(
        lines: List<String>,
        localRegCount: Int,
        paramRegCount: Int
    ): Set<Int> {
        val result = collectUsedVRegisters(lines).toMutableSet()
        val paramRegisterRegex = Regex("""\bp(\d+)\b""")
        for (line in lines) {
            for (segment in splitOutsideQuotedStrings(line)) {
                paramRegisterRegex.findAll(segment).forEach { match ->
                    val paramIndex = match.groupValues[1].toIntOrNull() ?: return@forEach
                    result.add(localRegCount + paramIndex)
                }
            }
        }
        return result
    }

    private fun collectUsedVRegisters(lines: List<String>): Set<Int> {
        val result = mutableSetOf<Int>()
        val registerRegex = Regex("""\bv(\d+)\b""")
        for (line in lines) {
            for (segment in splitOutsideQuotedStrings(line)) {
                registerRegex.findAll(segment).forEach { match ->
                    match.groupValues[1].toIntOrNull()?.let { result.add(it) }
                }
            }
        }
        return result
    }

    private fun splitOutsideQuotedStrings(line: String): List<String> {
        val segments = mutableListOf<String>()
        val current = StringBuilder()
        var inString = false
        var escaped = false
        for (ch in line) {
            when {
                inString -> {
                    escaped = ch == '\\' && !escaped
                    if (ch == '"' && !escaped) inString = false
                    if (ch != '\\') escaped = false
                }
                ch == '"' -> {
                    segments.add(current.toString())
                    current.clear()
                    inString = true
                }
                else -> current.append(ch)
            }
        }
        if (current.isNotEmpty()) segments.add(current.toString())
        return segments
    }

    // ============================================================
    // 控制流混淆核心入口
    // ============================================================

    private data class SmaliMethodModel(
        val prefix: List<String>,
        val codeLines: List<String>,
        val payloadLines: List<String>,
        val payloadLabels: Set<String>,
        val hasTryCatch: Boolean,
        val hasMoveException: Boolean,
        val hasMonitor: Boolean,
        val hasSwitchInstruction: Boolean,
        val hasPayload: Boolean
    ) {
        val canRewriteBlocks: Boolean
            get() = !hasTryCatch && !hasMoveException && !hasMonitor && codeLines.isNotEmpty()
    }

    private data class SmaliBlock(
        val id: Int,
        val originalIndex: Int,
        val lines: List<String>,
        val primaryLabel: String,
        val fallthroughId: Int?
    )

    private data class ParsedBranch(
        val op: String,
        val operands: String,
        val targetLabel: String
    )

    private enum class TerminatorKind {
        NONE,
        CONDITIONAL,
        GOTO,
        RETURN_OR_THROW,
        SWITCH
    }

    private fun obfuscateCodeSection(
        codeSection: List<String>,
        config: ObfuscateConfig,
        registerCount: Int,
        scratchReg: Int?
    ): Pair<String, Int> {
        val model = buildMethodModel(codeSection)
        if (!model.canRewriteBlocks) {
            return codeSection.joinToString("\n") + "\n" to registerCount
        }

        return when (config.depth) {
            ObfuscateDepth.HEAVY -> {
                obfuscateHeavy(model, registerCount, scratchReg)
                    ?: obfuscateMedium(model, registerCount, scratchReg)
                    ?: obfuscateLight(model, registerCount, scratchReg)
            }
            ObfuscateDepth.MEDIUM -> {
                obfuscateMedium(model, registerCount, scratchReg)
                    ?: obfuscateLight(model, registerCount, scratchReg)
            }
            ObfuscateDepth.LIGHT -> obfuscateLight(model, registerCount, scratchReg)
        }
    }

    private fun buildMethodModel(codeSection: List<String>): SmaliMethodModel {
        val prefixEnd = findFirstCodeLineIndex(codeSection)

        val prefix = codeSection.take(prefixEnd)
        val rest = codeSection.drop(prefixEnd)
        val payloadRanges = findPayloadRanges(rest)
        val payloadIndexes = payloadRanges.flatMap { it.first..it.last }.toSet()
        val payloadLines = rest.filterIndexed { index, _ -> index in payloadIndexes }
        val codeLines = rest.filterIndexed { index, _ -> index !in payloadIndexes }
        val payloadLabels = payloadRanges.mapNotNull { range ->
            rest.getOrNull(range.first)?.trim()?.takeIf { isLabel(it) }?.removePrefix(":")
        }.toSet()

        return SmaliMethodModel(
            prefix = prefix,
            codeLines = codeLines,
            payloadLines = payloadLines,
            payloadLabels = payloadLabels,
            hasTryCatch = codeSection.any { line ->
                val trimmed = line.trim()
                trimmed.startsWith(":try_") || trimmed.startsWith(":catch_") ||
                    trimmed.startsWith(".catch")
            },
            hasMoveException = codeSection.any { stripComment(it).startsWith("move-exception") },
            hasMonitor = codeSection.any { line ->
                val stripped = stripComment(line)
                stripped.startsWith("monitor-enter") || stripped.startsWith("monitor-exit")
            },
            hasSwitchInstruction = codeLines.any { line ->
                val stripped = stripComment(line)
                stripped.startsWith("packed-switch") || stripped.startsWith("sparse-switch")
            },
            hasPayload = payloadLines.isNotEmpty()
        )
    }

    private fun findFirstCodeLineIndex(lines: List<String>): Int {
        var annotationDepth = 0
        for (i in lines.indices) {
            val trimmed = stripComment(lines[i])
            when {
                trimmed.startsWith(".annotation") || trimmed.startsWith(".subannotation") -> {
                    annotationDepth++
                    continue
                }
                trimmed.startsWith(".end annotation") || trimmed.startsWith(".end subannotation") -> {
                    if (annotationDepth > 0) annotationDepth--
                    continue
                }
                annotationDepth > 0 -> continue
                isLabel(trimmed) || isExecutableInstruction(trimmed) -> return i
            }
        }
        return lines.size
    }

    private fun findPayloadRanges(lines: List<String>): List<IntRange> {
        val ranges = mutableListOf<IntRange>()
        var i = 0
        while (i < lines.size) {
            val trimmed = lines[i].trim()
            if (isLabel(trimmed) && i + 1 < lines.size && isPayloadStart(lines[i + 1].trim())) {
                var end = i + 1
                while (end < lines.size && !isPayloadEnd(lines[end].trim())) {
                    end++
                }
                if (end < lines.size) {
                    ranges.add(i..end)
                    i = end + 1
                    continue
                }
            }
            i++
        }
        return ranges
    }

    private fun buildBasicBlocks(model: SmaliMethodModel): List<SmaliBlock> {
        val lines = model.codeLines
        if (lines.isEmpty()) return emptyList()

        val leaders = linkedSetOf(0)
        for (i in lines.indices) {
            val stripped = stripComment(lines[i])
            if (isLabel(stripped)) {
                leaders.add(i)
            }
            if (terminatorKind(stripped) != TerminatorKind.NONE && i + 1 < lines.size) {
                leaders.add(i + 1)
            }
        }

        val sortedLeaders = leaders.sorted()
        val rawBlocks = sortedLeaders.mapIndexed { index, start ->
            val endExclusive = sortedLeaders.getOrNull(index + 1) ?: lines.size
            lines.subList(start, endExclusive)
        }.filter { blockLines ->
            blockLines.any { line ->
                val stripped = stripComment(line)
                stripped.isNotEmpty() && !stripped.startsWith(".")
            }
        }

        val blocks = mutableListOf<SmaliBlock>()
        for ((index, rawBlock) in rawBlocks.withIndex()) {
            val syntheticLabel = "obf_blk_${opaquePredicateCounter}_${index}"
            val existingLabel = rawBlock.firstOrNull { isLabel(it.trim()) }
                ?.trim()
                ?.removePrefix(":")
            val primaryLabel = existingLabel ?: syntheticLabel
            val normalizedLines = if (existingLabel == null) {
                listOf("    :$syntheticLabel") + rawBlock
            } else {
                rawBlock
            }
            blocks.add(
                SmaliBlock(
                    id = index,
                    originalIndex = index,
                    lines = normalizedLines,
                    primaryLabel = primaryLabel,
                    fallthroughId = if (index + 1 < rawBlocks.size) index + 1 else null
                )
            )
        }
        opaquePredicateCounter++
        return blocks
    }

    // ============================================================
    // HEAVY: switch-dispatcher 控制流扁平化
    // ============================================================

    private fun obfuscateHeavy(
        model: SmaliMethodModel,
        registerCount: Int,
        scratchReg: Int?
    ): Pair<String, Int>? {
        if (model.hasPayload || model.hasSwitchInstruction || scratchReg == null || !isLowBranchRegister(scratchReg)) return null
        val blocks = buildBasicBlocks(model)
        if (blocks.size < 2 || blocks.size > 0x7fff) return null

        val stateReg = scratchReg
        val labelPrefix = "obf_flat_${opaquePredicateCounter++}"
        val dispatcherLabel = "${labelPrefix}_dispatch"
        val payloadLabel = "${labelPrefix}_payload"
        val blockLabels = blocks.associate { it.id to "${labelPrefix}_block_${it.id}" }
        val labelToState = buildLabelToBlockMap(blocks)

        val sb = StringBuilder()
        appendLines(sb, model.prefix)
        sb.appendLine("    const/16 v$stateReg, 0x0")
        sb.appendLine("    goto/32 :$dispatcherLabel")
        sb.appendLine("    :$dispatcherLabel")
        sb.appendLine("    packed-switch v$stateReg, :$payloadLabel")
        sb.appendLine("    goto/32 :${blockLabels[0]}")

        for (block in blocks.asReversed()) {
            sb.appendLine("    :${blockLabels[block.id]}")
            appendFlattenedBlock(sb, block, blocks, labelToState, blockLabels, stateReg, dispatcherLabel)
        }

        sb.appendLine("    :$payloadLabel")
        sb.appendLine("    .packed-switch 0x0")
        for (block in blocks) {
            sb.appendLine("        :${blockLabels[block.id]}")
        }
        sb.appendLine("    .end packed-switch")
        return sb.toString() to registerCount
    }

    private fun appendFlattenedBlock(
        sb: StringBuilder,
        block: SmaliBlock,
        blocks: List<SmaliBlock>,
        labelToState: Map<String, Int>,
        blockLabels: Map<Int, String>,
        stateReg: Int,
        dispatcherLabel: String
    ) {
        var terminated = false
        var thenCounter = 0

        for ((lineIndex, line) in block.lines.withIndex()) {
            val stripped = stripComment(line)
            val isLastExecutable = lineIndex == block.lines.indexOfLast { isExecutableInstruction(stripComment(it)) }

            if (isLabel(stripped)) {
                sb.appendLine(line)
                continue
            }

            val branch = parseConditionalBranch(stripped)
            if (branch != null && isLastExecutable) {
                val targetState = labelToState[branch.targetLabel]
                val fallthrough = block.fallthroughId
                if (targetState != null && fallthrough != null) {
                    val thenLabel = "${blockLabels[block.id]}_then_${thenCounter++}"
                    sb.appendLine("    ${branch.op} ${branch.operands}, :$thenLabel")
                    emitSetStateAndDispatch(sb, stateReg, fallthrough, dispatcherLabel)
                    sb.appendLine("    :$thenLabel")
                    emitSetStateAndDispatch(sb, stateReg, targetState, dispatcherLabel)
                    terminated = true
                    continue
                }
            }

            val gotoTarget = parseGotoTarget(stripped)
            if (gotoTarget != null && isLastExecutable) {
                val targetState = labelToState[gotoTarget]
                if (targetState != null) {
                    emitSetStateAndDispatch(sb, stateReg, targetState, dispatcherLabel)
                    terminated = true
                    continue
                }
            }

            sb.appendLine(line)
            if (isReturnOrThrow(stripped)) {
                terminated = true
            }
        }

        if (!terminated) {
            block.fallthroughId?.let { emitSetStateAndDispatch(sb, stateReg, it, dispatcherLabel) }
        }
    }

    // ============================================================
    // MEDIUM: 基本块重排 + 显式 fall-through
    // ============================================================

    private fun obfuscateMedium(
        model: SmaliMethodModel,
        registerCount: Int,
        scratchReg: Int?
    ): Pair<String, Int>? {
        val blocks = buildBasicBlocks(model)
        if (blocks.size < 2) return obfuscateLight(model, registerCount, scratchReg)

        val firstBlockLabel = blocks.first().primaryLabel
        val outputOrder = listOf(blocks.first()) + blocks.drop(1).asReversed()
        val sb = StringBuilder()

        appendLines(sb, model.prefix)
        if (isLowBranchRegister(scratchReg ?: -1)) {
            val entryLabel = "obf_med_entry_${opaquePredicateCounter++}"
            sb.appendLine("    :$entryLabel")
            emitOpaquePredicate(sb, scratchReg!!, firstBlockLabel)
        }
        for (block in outputOrder) {
            appendBlockWithExplicitFallthrough(sb, block, blocks, scratchReg)
        }
        appendLines(sb, model.payloadLines)
        return sb.toString() to registerCount
    }

    private fun appendBlockWithExplicitFallthrough(
        sb: StringBuilder,
        block: SmaliBlock,
        blocks: List<SmaliBlock>,
        scratchReg: Int?
    ) {
        appendLines(sb, block.lines)
        val lastExecutable = block.lines.lastOrNull { isExecutableInstruction(stripComment(it)) }
        when (terminatorKind(stripComment(lastExecutable.orEmpty()))) {
            TerminatorKind.NONE -> {
                block.fallthroughId?.let { sb.appendLine("    goto/32 :${blocks[it].primaryLabel}") }
            }
            TerminatorKind.CONDITIONAL, TerminatorKind.SWITCH -> {
                block.fallthroughId?.let { sb.appendLine("    goto/32 :${blocks[it].primaryLabel}") }
            }
            TerminatorKind.GOTO, TerminatorKind.RETURN_OR_THROW -> Unit
        }

        if (isLowBranchRegister(scratchReg ?: -1) && block.originalIndex % 2 == 0) {
            val skip = "obf_med_skip_${opaquePredicateCounter++}_${block.id}"
            sb.appendLine("    goto/32 :$skip")
            emitBogusCodeBlock(sb, scratchReg!!, block.id)
            sb.appendLine("    :$skip")
        }
    }

    // ============================================================
    // LIGHT: 入口不透明谓词
    // ============================================================

    private fun obfuscateLight(
        model: SmaliMethodModel,
        registerCount: Int,
        scratchReg: Int?
    ): Pair<String, Int> {
        if (!isLowBranchRegister(scratchReg ?: -1)) {
            return (model.prefix + model.codeLines + model.payloadLines).joinToString("\n") + "\n" to registerCount
        }
        val realLabel = "obf_light_real_${opaquePredicateCounter++}"
        val sb = StringBuilder()
        appendLines(sb, model.prefix)
        emitOpaquePredicate(sb, scratchReg!!, realLabel)
        sb.appendLine("    :$realLabel")
        appendLines(sb, model.codeLines)
        appendLines(sb, model.payloadLines)
        return sb.toString() to registerCount
    }

    private fun appendLines(sb: StringBuilder, lines: List<String>) {
        for (line in lines) sb.appendLine(line)
    }

    private fun buildLabelToBlockMap(blocks: List<SmaliBlock>): Map<String, Int> {
        val map = mutableMapOf<String, Int>()
        for (block in blocks) {
            map[block.primaryLabel] = block.id
            for (line in block.lines) {
                val trimmed = line.trim()
                if (isLabel(trimmed)) {
                    map[trimmed.removePrefix(":")] = block.id
                }
            }
        }
        return map
    }

    private fun emitSetStateAndDispatch(
        sb: StringBuilder,
        stateReg: Int,
        state: Int,
        dispatcherLabel: String
    ) {
        sb.appendLine("    const/16 v$stateReg, 0x${state.toString(16)}")
        sb.appendLine("    goto/32 :$dispatcherLabel")
    }

    // ============================================================
    // 不透明谓词生成器
    // 只写入新增 int 寄存器，避免污染业务寄存器的 verifier 类型状态。
    // ============================================================

    private fun emitOpaquePredicate(
        sb: StringBuilder,
        scratchReg: Int,
        targetLabel: String
    ) {
        require(isLowBranchRegister(scratchReg)) {
            "opaque predicate requires v0-v15, got v$scratchReg"
        }
        val deadLabel = "obf_dead_${opaquePredicateCounter++}"
        sb.appendLine("    const/16 v$scratchReg, 0x1")
        sb.appendLine("    if-nez v$scratchReg, :$targetLabel")
        sb.appendLine("    goto/32 :$deadLabel")
        sb.appendLine("    :$deadLabel")
        sb.appendLine("    const/16 v$scratchReg, 0x2")
        sb.appendLine("    if-eqz v$scratchReg, :$targetLabel")
        sb.appendLine("    goto/32 :$targetLabel")
    }

    private fun emitBogusCodeBlock(
        sb: StringBuilder,
        scratchReg: Int,
        uniqueId: Int
    ) {
        require(isLowBranchRegister(scratchReg)) {
            "bogus block requires v0-v15, got v$scratchReg"
        }
        val label = "obf_bogus_${opaquePredicateCounter++}_$uniqueId"
        sb.appendLine("    :$label")
        sb.appendLine("    const/16 v$scratchReg, 0x0")
        sb.appendLine("    if-nez v$scratchReg, :$label")
    }

    private fun isPayloadStart(trimmed: String): Boolean {
        return trimmed.startsWith(".packed-switch") ||
            trimmed.startsWith(".sparse-switch") ||
            trimmed.startsWith(".array-data")
    }

    private fun isPayloadEnd(trimmed: String): Boolean {
        return trimmed == ".end packed-switch" ||
            trimmed == ".end sparse-switch" ||
            trimmed == ".end array-data"
    }

    private fun isLabel(trimmed: String): Boolean {
        return trimmed.startsWith(":") && !trimmed.contains(" ")
    }

    private fun isExecutableInstruction(stripped: String): Boolean {
        if (stripped.isEmpty() || stripped.startsWith(".") || isLabel(stripped)) return false
        if (stripped.contains("=") && stripped.substringBefore("=").trim().matches(Regex("""[A-Za-z_][A-Za-z0-9_]*"""))) {
            return false
        }
        return true
    }

    private fun isReturnOrThrow(stripped: String): Boolean {
        return stripped.startsWith("return") || stripped.startsWith("throw")
    }

    private fun terminatorKind(stripped: String): TerminatorKind {
        return when {
            stripped.isBlank() || stripped.startsWith(".") || isLabel(stripped) -> TerminatorKind.NONE
            parseConditionalBranch(stripped) != null -> TerminatorKind.CONDITIONAL
            parseGotoTarget(stripped) != null -> TerminatorKind.GOTO
            isReturnOrThrow(stripped) -> TerminatorKind.RETURN_OR_THROW
            stripped.startsWith("packed-switch") || stripped.startsWith("sparse-switch") -> TerminatorKind.SWITCH
            else -> TerminatorKind.NONE
        }
    }

    private fun parseConditionalBranch(stripped: String): ParsedBranch? {
        val op = stripped.substringBefore(' ')
        val branchOps = setOf(
            "if-eq", "if-ne", "if-lt", "if-ge", "if-gt", "if-le",
            "if-eqz", "if-nez", "if-ltz", "if-gez", "if-gtz", "if-lez"
        )
        if (op !in branchOps) return null
        val target = stripped.substringAfterLast(':', missingDelimiterValue = "")
        if (target.isBlank()) return null
        val operands = stripped.substringAfter(' ', "")
            .substringBeforeLast(",")
            .trim()
        if (operands.isBlank()) return null
        return ParsedBranch(op, operands, target.trim())
    }

    private fun parseGotoTarget(stripped: String): String? {
        val op = stripped.substringBefore(' ')
        if (op != "goto" && op != "goto/16" && op != "goto/32") return null
        return stripped.substringAfter(':', missingDelimiterValue = "")
            .trim()
            .takeIf { it.isNotBlank() }
    }

    private fun extractMethodName(methodLine: String): String {
        val tokens = methodLine.split(" ", limit = 3)
        return if (tokens.size >= 3) {
            tokens[2].substringBefore("(")
        } else {
            "unknown"
        }
    }

    /**
     * 从 smali 方法头提取方法信息
     * 格式: .method public static foo(Ljava/lang/String;)V
     */
    private fun extractMethodInfo(methodLine: String): MethodInfo {
        val tokens = methodLine.split(Regex("\\s+")).toMutableList()
        if (tokens.isEmpty() || tokens[0] != ".method") {
            return MethodInfo("unknown", "", 0)
        }

        var accessFlags = 0
        var i = 1
        while (i < tokens.size) {
            when (tokens[i]) {
                "public" -> { accessFlags = accessFlags or 0x0001; i++ }
                "private" -> { accessFlags = accessFlags or 0x0002; i++ }
                "protected" -> { accessFlags = accessFlags or 0x0004; i++ }
                "static" -> { accessFlags = accessFlags or 0x0008; i++ }
                "final" -> { accessFlags = accessFlags or 0x0010; i++ }
                "synchronized" -> { accessFlags = accessFlags or 0x0020; i++ }
                "native" -> { accessFlags = accessFlags or 0x0100; i++ }
                "abstract" -> { accessFlags = accessFlags or 0x0400; i++ }
                "strictfp" -> { accessFlags = accessFlags or 0x0800; i++ }
                "varargs" -> { accessFlags = accessFlags or 0x0080; i++ }
                "synthetic" -> { accessFlags = accessFlags or 0x1000; i++ }
                "bridge" -> { accessFlags = accessFlags or 0x0040; i++ }
                "constructor" -> i++
                "declared_synchronized" -> i++
                "declared-synchronized" -> i++
                else -> break
            }
        }

        val signature = if (i < tokens.size) tokens[i] else ""
        val name = signature.substringBefore("(")
        val descriptor = if (signature.contains("(")) {
            "(" + signature.substringAfter("(")
        } else ""

        return MethodInfo(name, descriptor, accessFlags)
    }

    /**
     * 将 smali 方法签名转换为 Java 风格签名
     * 例: foo(Ljava/lang/String;I)V -> void foo(String, int)
     *     <init>()V -> <init>()
     */
    private fun smaliToJavaSignature(
        methodName: String,
        descriptor: String,
        accessFlags: Int
    ): String {
        val sb = StringBuilder()

        // 修饰符
        if (accessFlags and 0x0001 != 0) sb.append("public ")
        if (accessFlags and 0x0002 != 0) sb.append("private ")
        if (accessFlags and 0x0004 != 0) sb.append("protected ")
        if (accessFlags and 0x0008 != 0) sb.append("static ")
        if (accessFlags and 0x0010 != 0) sb.append("final ")
        if (accessFlags and 0x0400 != 0) sb.append("abstract ")
        if (accessFlags and 0x0100 != 0) sb.append("native ")

        // 解析描述符: (params)return
        val parenStart = descriptor.indexOf('(')
        val parenEnd = descriptor.lastIndexOf(')')
        if (parenStart < 0 || parenEnd < 0) {
            return "$sb$methodName()"
        }

        val paramPart = descriptor.substring(parenStart + 1, parenEnd)
        val returnPart = descriptor.substring(parenEnd + 1)

        // 返回类型
        val returnType = descriptorToJavaType(returnPart)
        if (methodName != "<init>" && methodName != "<clinit>") {
            sb.append(returnType).append(" ")
        }

        sb.append(methodName).append("(")

        // 参数列表
        val params = parseDescriptorParams(paramPart)
        sb.append(params.joinToString(", "))

        sb.append(")")
        return sb.toString()
    }

    /** 解析描述符中的参数类型列表 */
    private fun parseDescriptorParams(desc: String): List<String> {
        if (desc.isBlank()) return emptyList()
        val result = mutableListOf<String>()
        var i = 0
        while (i < desc.length) {
            val (type, next) = readOneType(desc, i)
            result.add(type)
            i = next
        }
        return result
    }

    /** 从位置 i 读取一个完整类型，返回 (Java类型名, 下一个位置) */
    private fun readOneType(desc: String, i: Int): Pair<String, Int> {
        var idx = i
        val arraySb = StringBuilder()
        while (idx < desc.length && desc[idx] == '[') {
            arraySb.append("[]")
            idx++
        }
        if (idx >= desc.length) return "?" to idx

        val base = when (desc[idx]) {
            'Z' -> { idx++; "boolean" }
            'B' -> { idx++; "byte" }
            'C' -> { idx++; "char" }
            'D' -> { idx++; "double" }
            'F' -> { idx++; "float" }
            'I' -> { idx++; "int" }
            'J' -> { idx++; "long" }
            'S' -> { idx++; "short" }
            'V' -> { idx++; "void" }
            'L' -> {
                val semi = desc.indexOf(';', idx)
                if (semi < 0) { idx++; "Object" }
                else {
                    val objType = desc.substring(idx + 1, semi).replace('/', '.')
                    idx = semi + 1
                    objType.substringAfterLast('.')
                }
            }
            else -> { idx++; "?" }
        }
        return base + arraySb.toString() to idx
    }

    /** 单个描述符转 Java 类型 */
    private fun descriptorToJavaType(desc: String): String {
        if (desc.isBlank()) return "void"
        val (type, _) = readOneType(desc, 0)
        return type
    }

    /**
     * 检查方法是否被 keep 规则保留
     */
    private fun isMethodKeptByRules(methodInfo: MethodInfo, rules: List<ProGuardRule>): Boolean {
        return rules.any { rule ->
            when (rule.type) {
                RuleType.KEEP, RuleType.KEEP_NAMES -> {
                    // -keep 保留整个类及其所有成员
                    rule.memberPatterns.isEmpty() ||
                        rule.matchesMethod(methodInfo.name, methodInfo.descriptor, methodInfo.accessFlags)
                }
                RuleType.KEEP_CLASS_MEMBERS -> {
                    // -keepclassmembers 只保留匹配的成员
                    rule.matchesMethod(methodInfo.name, methodInfo.descriptor, methodInfo.accessFlags)
                }
                else -> false
            }
        }
    }

    private fun shouldObfuscateClass(classDef: ClassDef, config: ObfuscateConfig): Boolean {
        val className = classDef.type.removePrefix("L").removeSuffix(";")
        val dotName = className.replace('/', '.')

        if (config.enableKeepRules && isKeptByRules(dotName, classDef, config.keepRules)) return false

        // 没有指定目标类和包时，默认混淆所有非 keep 的类
        if (config.targetClasses.isEmpty() && config.targetPackages.isEmpty()) return true

        // 检查是否匹配目标类（支持通配符模式）
        for (targetClass in config.targetClasses) {
            val normalized = targetClass.removePrefix("L").removeSuffix(";").replace('/', '.')
            if (dotName == normalized) return true
            if (normalized.contains("*") || normalized.contains("?")) {
                val regex = ProGuardRulesParser.patternToRegex(normalized)
                if (regex.matches(dotName)) return true
            }
            if (dotName.startsWith("$normalized$")) return true
        }

        for (pkg in config.targetPackages) {
            if (pkg.isEmpty()) {
                if (!className.contains('/')) return true
                continue
            }
            val normalizedPkg = pkg.removePrefix("L").removeSuffix(";").replace('/', '.')
            if (normalizedPkg.contains("*") || normalizedPkg.contains("?")) {
                val regex = ProGuardRulesParser.patternToRegex(normalizedPkg)
                if (regex.matches(dotName)) return true
                val lastDot = dotName.lastIndexOf('.')
                if (lastDot > 0) {
                    val classPkg = dotName.substring(0, lastDot)
                    if (regex.matches(classPkg)) return true
                }
                continue
            }
            if (dotName == normalizedPkg || dotName.startsWith("$normalizedPkg.")) return true
        }

        return false
    }

    /**
     * 带原因的类匹配检查（用于调试模式）
     * 返回: (匹配结果, 原因/规则描述)
     */
    private fun shouldObfuscateClassWithReason(classDef: ClassDef, config: ObfuscateConfig): Pair<MatchResult, String> {
        val className = classDef.type.removePrefix("L").removeSuffix(";")
        val dotName = className.replace('/', '.')

        // 检查 keep 规则（仅在启用时）
        if (config.enableKeepRules) {
            val keptRule = findKeptRule(dotName, classDef, config.keepRules)
            if (keptRule != null) {
                return MatchResult.KEPT_BY_RULE to keptRule
            }
        }

        // 没有指定目标类和包时，默认混淆所有非 keep 的类
        if (config.targetClasses.isEmpty() && config.targetPackages.isEmpty()) {
            return MatchResult.OBFUSCATE to "默认混淆"
        }

        // 检查目标类
        for (targetClass in config.targetClasses) {
            val normalized = targetClass.removePrefix("L").removeSuffix(";").replace('/', '.')
            if (dotName == normalized) return MatchResult.OBFUSCATE to "匹配目标类"
            if (normalized.contains("*") || normalized.contains("?")) {
                val regex = ProGuardRulesParser.patternToRegex(normalized)
                if (regex.matches(dotName)) return MatchResult.OBFUSCATE to "匹配目标类通配符"
            }
            if (dotName.startsWith("$normalized$")) return MatchResult.OBFUSCATE to "匹配目标类(内部类)"
        }

        // 检查目标包
        for (pkg in config.targetPackages) {
            if (pkg.isEmpty()) {
                if (!className.contains('/')) return MatchResult.OBFUSCATE to "默认包"
                continue
            }
            val normalizedPkg = pkg.removePrefix("L").removeSuffix(";").replace('/', '.')
            if (normalizedPkg.contains("*") || normalizedPkg.contains("?")) {
                val regex = ProGuardRulesParser.patternToRegex(normalizedPkg)
                if (regex.matches(dotName)) return MatchResult.OBFUSCATE to "匹配包通配符"
                val lastDot = dotName.lastIndexOf('.')
                if (lastDot > 0) {
                    val classPkg = dotName.substring(0, lastDot)
                    if (regex.matches(classPkg)) return MatchResult.OBFUSCATE to "匹配包通配符"
                }
                continue
            }
            if (dotName == normalizedPkg || dotName.startsWith("$normalizedPkg.")) {
                return MatchResult.OBFUSCATE to "匹配目标包"
            }
        }

        return MatchResult.NOT_IN_TARGET to "不在目标范围"
    }

    /**
     * 查找匹配的 keep 规则，返回规则描述
     */
    private fun findKeptRule(dotName: String, classDef: ClassDef, keepRules: List<ProGuardRule>): String? {
        for (rule in keepRules) {
            when (rule.type) {
                RuleType.KEEP, RuleType.KEEP_NAMES -> {
                    val patternMatched = rule.classPattern == null || rule.matchesClass(dotName)
                    if (!patternMatched) continue
                    val extendsOk = rule.extendsClass?.let { ext ->
                        val superName = classDef.superclass
                            ?.removePrefix("L")?.removeSuffix(";")?.replace('/', '.')
                        superName != null && ProGuardRulesParser.patternToRegex(ext).matches(superName)
                    } ?: true
                    if (!extendsOk) continue
                    val implOk = rule.implementsClass?.let { impl ->
                        val interfaces = classDef.interfaces.map {
                            it.removePrefix("L").removeSuffix(";").replace('/', '.')
                        }
                        interfaces.any { iface -> ProGuardRulesParser.patternToRegex(impl).matches(iface) }
                    } ?: true
                    if (!implOk) continue
                    val annotationOk = if (rule.isAnnotation) {
                        (classDef.accessFlags and 0x2000) != 0
                    } else true
                    if (!annotationOk) continue
                    return formatRuleDescription(rule)
                }
                RuleType.DONT_OBFUSCATE -> {
                    if (rule.classPattern == null) return formatRuleDescription(rule)
                    if (rule.matchesClass(dotName)) return formatRuleDescription(rule)
                }
                else -> {}
            }
        }
        return null
    }

    private fun formatRuleDescription(rule: ProGuardRule): String {
        val sb = StringBuilder()
        sb.append(when (rule.type) {
            RuleType.KEEP -> "-keep"
            RuleType.KEEP_NAMES -> "-keepnames"
            RuleType.KEEP_CLASS_MEMBERS -> "-keepclassmembers"
            RuleType.DONT_OBFUSCATE -> "-dontobfuscate"
            RuleType.DONT_OPTIMIZE -> "-dontoptimize"
            RuleType.DONT_WARN -> "-dontwarn"
        })
        if (rule.isAnnotation) sb.append(" @interface")
        rule.classPattern?.let { sb.append(" ").append(it) }
        rule.extendsClass?.let { sb.append(" extends ").append(it) }
        rule.implementsClass?.let { sb.append(" implements ").append(it) }
        return sb.toString()
    }

    private fun isKeptByRules(dotName: String, classDef: ClassDef, keepRules: List<ProGuardRule>): Boolean {
        return keepRules.any { rule ->
            when (rule.type) {
                RuleType.KEEP, RuleType.KEEP_NAMES -> {
                    val patternMatched = rule.classPattern == null || rule.matchesClass(dotName)
                    if (!patternMatched) false
                    else {
                        val extendsOk = rule.extendsClass?.let { ext ->
                            val superName = classDef.superclass
                                ?.removePrefix("L")?.removeSuffix(";")?.replace('/', '.')
                            superName != null && ProGuardRulesParser.patternToRegex(ext).matches(superName)
                        } ?: true
                        if (!extendsOk) false
                        else {
                            val implOk = rule.implementsClass?.let { impl ->
                                val interfaces = classDef.interfaces.map {
                                    it.removePrefix("L").removeSuffix(";").replace('/', '.')
                                }
                                interfaces.any { iface ->
                                    ProGuardRulesParser.patternToRegex(impl).matches(iface)
                                }
                            } ?: true
                            if (!implOk) false
                            else {
                                val annotationOk = if (rule.isAnnotation) {
                                    // ACC_ANNOTATION = 0x2000
                                    (classDef.accessFlags and 0x2000) != 0
                                } else true
                                annotationOk
                            }
                        }
                    }
                }
                RuleType.DONT_OBFUSCATE -> {
                    if (rule.classPattern == null) true
                    else rule.matchesClass(dotName)
                }
                else -> false
            }
        }
    }

    private fun isSkippableMethod(methodName: String): Boolean {
        // <clinit>: 类初始化方法，由 VM 调用，混淆可能破坏初始化顺序
        // <init>: 构造函数，this 寄存器在 super 调用前为 UninitThis 类型，
        //         任何插入的 const/算术指令都会破坏类型状态，导致 Dalvik 验证器
        //         和 JADX SSA 分析失败（NullPointerException in InitCodeVariables）。
        //         参考 BlackObfuscator：构造函数默认不进行控制流混淆。
        return methodName == "<clinit>" || methodName == "<init>"
    }

    private fun captureStderr(block: () -> Boolean): Pair<Boolean, String> {
        val originalErr = System.err
        val baos = ByteArrayOutputStream()
        val ps = PrintStream(baos, true, "UTF-8")
        System.setErr(ps)
        val result = try {
            block()
        } finally {
            System.setErr(originalErr)
            ps.close()
        }
        return result to baos.toString("UTF-8")
    }
}

object ProGuardRulesParser {

    private val RULE_PATTERN = Regex(
        "^\\s*(-(?:keep|keepclassmembers|keepnames|dontobfuscate|dontoptimize|dontwarn))" +
        "(?:\\s+(class|interface|enum))?" +
        "(?:\\s+([\\w.*?]+(?:\\s+extends\\s+[\\w.*?]+)?))?" +
        "(?:\\s*\\{([^}]*)\\})?\\s*$"
    )

    fun parse(text: String): List<ProGuardRule> {
        val rules = mutableListOf<ProGuardRule>()
        val lines = text.lines()
        var i = 0
        while (i < lines.size) {
            val trimmed = lines[i].trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                i++
                continue
            }

            // 检查是否是多行规则（以 - 开头但 { 没有在同一行闭合）
            if (trimmed.startsWith("-")) {
                val hasOpenBrace = trimmed.contains("{")
                val hasCloseBrace = trimmed.contains("}")

                if (hasOpenBrace && !hasCloseBrace) {
                    // 多行规则：合并直到找到 }
                    val sb = StringBuilder(trimmed)
                    i++
                    while (i < lines.size) {
                        sb.append(" ").append(lines[i].trim())
                        if (lines[i].contains("}")) {
                            i++
                            break
                        }
                        i++
                    }
                    parseLine(sb.toString())?.let { rules.add(it) }
                } else {
                    // 单行规则
                    parseLine(trimmed)?.let { rules.add(it) }
                    i++
                }
            } else {
                i++
            }
        }
        return rules
    }

    private val MODIFIERS = setOf(
        "public", "private", "protected", "static", "final", "abstract",
        "synchronized", "native", "strictfp", "transient", "volatile"
    )

    // keep 选项的修饰符（逗号分隔），如 -keep,allowshrinking
    private val KEEP_MODIFIERS = setOf(
        "allowshrinking", "allowoptimization", "allowobfuscation",
        "includedescriptorclasses", "includecode", "allowinvoking"
    )

    private fun parseLine(line: String): ProGuardRule? {
        // 先处理 keep 修饰符：-keep,allowshrinking class * { ... }
        // 将逗号分隔的修饰符合并处理
        val normalizedLine = line.replace(Regex("^(-\\w+),([\\w,]+)"), { mr ->
            // 把 -keep,allowshrinking 变成 -keep （修饰符暂不处理，不影响匹配）
            mr.groupValues[1]
        })

        val lower = normalizedLine.lowercase()

        val type = when {
            lower.startsWith("-keepclasseswithmembers") -> RuleType.KEEP_CLASS_MEMBERS
            lower.startsWith("-keepclassmembernames") -> RuleType.KEEP_CLASS_MEMBERS
            lower.startsWith("-keepclassmembers") -> RuleType.KEEP_CLASS_MEMBERS
            lower.startsWith("-keepnames") -> RuleType.KEEP_NAMES
            lower.startsWith("-keep ") || lower.startsWith("-keep\t") -> RuleType.KEEP
            lower.startsWith("-keep") -> RuleType.KEEP
            lower.startsWith("-dontobfuscate") -> RuleType.DONT_OBFUSCATE
            lower.startsWith("-dontoptimize") -> RuleType.DONT_OPTIMIZE
            lower.startsWith("-dontwarn") -> RuleType.DONT_WARN
            else -> return null
        }

        if (type == RuleType.DONT_OBFUSCATE || type == RuleType.DONT_OPTIMIZE || type == RuleType.DONT_WARN) {
            val bodyStart = normalizedLine.indexOf('{')
            val headerPart = if (bodyStart >= 0) normalizedLine.substring(0, bodyStart).trim() else normalizedLine.trim()
            val tokens = headerPart.split(Regex("\\s+")).toMutableList()
            tokens.removeAt(0)
            val filtered = tokens.filter { it !in MODIFIERS && it !in listOf("class", "interface", "enum") }
            val classPattern = filtered.joinToString(" ").ifBlank { null }
            return ProGuardRule(type = type, classPattern = classPattern)
        }

        val bodyStart = normalizedLine.indexOf('{')
        val bodyEnd = normalizedLine.lastIndexOf('}')

        val headerPart = if (bodyStart >= 0) normalizedLine.substring(0, bodyStart).trim() else normalizedLine.trim()
        val memberPart = if (bodyStart >= 0 && bodyEnd > bodyStart) {
            normalizedLine.substring(bodyStart + 1, bodyEnd).trim()
        } else ""

        val tokens = headerPart.split(Regex("\\s+")).toMutableList()
        tokens.removeAt(0) // Remove -keep / -keepclassmembers / -keepnames

        var isAnnotation = false
        val annotationTypes = mutableListOf<String>()

        // 处理前导的 @annotation 修饰符（可能有多个）
        while (tokens.isNotEmpty() && tokens[0].startsWith("@")) {
            val annToken = tokens.removeAt(0)
            if (annToken == "@interface") {
                isAnnotation = true
            } else {
                // @Keep, @android.annotation.* 等
                annotationTypes.add(annToken.removePrefix("@"))
            }
        }

        // 跳过修饰符（包括 ! 否定形式，如 !public）
        while (tokens.isNotEmpty() && (tokens[0] in MODIFIERS || tokens[0].startsWith("!"))) {
            tokens.removeAt(0)
        }

        // 处理 @interface（可能在修饰符之后）
        if (tokens.isNotEmpty() && tokens[0] == "@interface") {
            tokens.removeAt(0)
            isAnnotation = true
        }

        // 跳过 class/interface/enum 关键字
        if (tokens.isNotEmpty() && tokens[0] in listOf("class", "interface", "enum")) {
            tokens.removeAt(0)
        }

        var classPattern: String? = null
        var extendsClass: String? = null
        var implementsClass: String? = null

        if (tokens.isNotEmpty()) {
            val extendsIdx = tokens.indexOfFirst { it.equals("extends", ignoreCase = true) }
            val implementsIdx = tokens.indexOfFirst { it.equals("implements", ignoreCase = true) }

            when {
                extendsIdx >= 0 && implementsIdx >= 0 -> {
                    val extEnd = if (extendsIdx < implementsIdx) implementsIdx else tokens.size
                    val implStart = implementsIdx + 1
                    classPattern = tokens.subList(0, extendsIdx).joinToString(" ").ifBlank { "*" }
                    extendsClass = if (extendsIdx + 1 < extEnd) tokens.subList(extendsIdx + 1, extEnd).joinToString(" ") else null
                    implementsClass = if (implStart < tokens.size) tokens.subList(implStart, tokens.size).joinToString(" ") else null
                }
                extendsIdx >= 0 -> {
                    classPattern = tokens.subList(0, extendsIdx).joinToString(" ").ifBlank { "*" }
                    extendsClass = if (extendsIdx + 1 < tokens.size) tokens.subList(extendsIdx + 1, tokens.size).joinToString(" ") else null
                }
                implementsIdx >= 0 -> {
                    classPattern = tokens.subList(0, implementsIdx).joinToString(" ").ifBlank { "*" }
                    implementsClass = if (implementsIdx + 1 < tokens.size) tokens.subList(implementsIdx + 1, tokens.size).joinToString(" ") else null
                }
                else -> {
                    classPattern = tokens.joinToString(" ").ifBlank { null }
                }
            }
        }

        val members = if (memberPart.isNotEmpty()) {
            memberPart.split(";").map { it.trim() }.filter { it.isNotEmpty() }
        } else emptyList()

        return ProGuardRule(
            type = type,
            classPattern = classPattern,
            extendsClass = extendsClass,
            implementsClass = implementsClass,
            isAnnotation = isAnnotation,
            memberPatterns = members
        )
    }

    // 模式转正则的结果做有限缓存（LRU，上限 512），避免大 DEX 混淆时对每个类重复编译同一规则的
    // 通配符正则（targetClasses / targetPackages / keep 规则等命中后会随类数放大）。
    private val patternRegexCache = Collections.synchronizedMap(
        object : LinkedHashMap<String, Regex>(64, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Regex>): Boolean = size > 512
        }
    )

    fun patternToRegex(pattern: String): Regex {
        return patternRegexCache.getOrPut(pattern) { compilePatternToRegex(pattern) }
    }

    private fun compilePatternToRegex(pattern: String): Regex {
        val sb = StringBuilder()
        var i = 0
        while (i < pattern.length) {
            when {
                pattern[i] == '*' && i + 1 < pattern.length && pattern[i + 1] == '*' -> {
                    sb.append(".*")
                    i += 2
                }
                pattern[i] == '*' -> {
                    sb.append("[^.]*")
                    i++
                }
                pattern[i] == '?' -> {
                    sb.append(".")
                    i++
                }
                ".()[]{}^\$|+\\".contains(pattern[i]) -> {
                    sb.append("\\").append(pattern[i])
                    i++
                }
                else -> {
                    sb.append(pattern[i])
                    i++
                }
            }
        }
        return Regex(sb.toString())
    }

    // Android 访问标志位
    private const val ACC_PUBLIC = 0x0001
    private const val ACC_PRIVATE = 0x0002
    private const val ACC_PROTECTED = 0x0004
    private const val ACC_STATIC = 0x0008
    private const val ACC_FINAL = 0x0010
    private const val ACC_NATIVE = 0x0100
    private const val ACC_ABSTRACT = 0x0400

    /**
     * 检查成员模式是否匹配方法
     * 支持的 ProGuard 成员模式:
     * - <init> / <methods> / <fields> / <constructors>
     * - native <methods>
     * - public static **[] values()
     * - public static ** valueOf(java.lang.String)
     */
    fun matchesMemberPattern(
        pattern: String,
        methodName: String,
        methodDescriptor: String,
        accessFlags: Int
    ): Boolean {
        val trimmed = pattern.trim()

        // * 通配符匹配所有成员（包括方法）
        if (trimmed == "*" || trimmed == "**") return true

        // 通配符：匹配所有方法
        if (trimmed == "<methods>") return true

        // 构造函数
        if (trimmed == "<init>" || trimmed == "<constructors>") {
            return methodName == "<init>"
        }

        // 字段 - 不匹配方法
        if (trimmed == "<fields>") return false

        // 解析带修饰符的模式: "native <methods>" / "public static ** valueOf(...)"
        val tokens = trimmed.split(Regex("\\s+")).toMutableList()
        var requiredAccess = 0
        var hasNative = false

        // 提取修饰符
        val iterator = tokens.iterator()
        while (iterator.hasNext()) {
            val token = iterator.next()
            when (token) {
                "public" -> { requiredAccess = requiredAccess or ACC_PUBLIC; iterator.remove() }
                "private" -> { requiredAccess = requiredAccess or ACC_PRIVATE; iterator.remove() }
                "protected" -> { requiredAccess = requiredAccess or ACC_PROTECTED; iterator.remove() }
                "static" -> { requiredAccess = requiredAccess or ACC_STATIC; iterator.remove() }
                "final" -> { requiredAccess = requiredAccess or ACC_FINAL; iterator.remove() }
                "native" -> { hasNative = true; iterator.remove() }
                "abstract" -> { requiredAccess = requiredAccess or ACC_ABSTRACT; iterator.remove() }
                "synchronized", "strictfp", "transient", "volatile" -> iterator.remove()
                else -> break
            }
        }

        // 检查 native 修饰符
        if (hasNative && (accessFlags and ACC_NATIVE) == 0) return false

        // 检查访问标志
        if (requiredAccess != 0 && (accessFlags and requiredAccess) != requiredAccess) {
            return false
        }

        val remaining = tokens.joinToString(" ").trim()
        if (remaining.isEmpty()) return true

        // 处理 "<methods>" 带修饰符的情况，如 "public <methods>"
        if (remaining == "<methods>" || remaining == "*" || remaining == "**") return true
        if (remaining == "<init>" || remaining == "<constructors>") {
            return methodName == "<init>"
        }

        // 解析方法签名: returnType methodName(params)
        // 例如: "**[] values()" / "** valueOf(java.lang.String)"
        val parenIdx = remaining.indexOf('(')
        if (parenIdx < 0) {
            // 没有括号，可能是字段模式，不匹配方法
            return false
        }

        val beforeParen = remaining.substring(0, parenIdx).trim()
        val closeParen = remaining.lastIndexOf(')')
        val paramPart = if (closeParen > parenIdx) {
            remaining.substring(parenIdx + 1, closeParen)
        } else ""

        // beforeParen 格式: "returnType methodName" 或 "methodName"
        val lastSpace = beforeParen.lastIndexOf(' ')
        val methodNamePattern = if (lastSpace >= 0) beforeParen.substring(lastSpace + 1) else beforeParen

        // 匹配方法名（支持通配符，如 values, valueOf, onClick*）
        val methodNameRegex = patternToRegex(methodNamePattern)
        if (!methodNameRegex.matches(methodName)) return false

        // 匹配参数数量
        // ProGuard 模式中的参数: "java.lang.String" = 1个, "***" = 1个, "" = 0个
        val patternParamCount = if (paramPart.isBlank()) 0 else paramPart.split(',').size
        // 实际方法描述符中的参数数量
        val actualParamCount = countDescriptorParams(methodDescriptor)

        // 如果模式参数是 ***（匹配任意参数），或者参数数量匹配
        return patternParamCount == actualParamCount || paramPart.contains("***")
    }

    /**
     * 从方法描述符计算参数数量
     * 描述符格式: (Ljava/lang/String;I)V
     * 基本类型: Z B C D F I J S V
     * 对象类型: L...;
     * 数组类型: [
     */
    private fun countDescriptorParams(descriptor: String): Int {
        if (descriptor.isBlank()) return 0
        val start = descriptor.indexOf('(')
        val end = descriptor.indexOf(')')
        if (start < 0 || end < 0 || end <= start) return 0
        val params = descriptor.substring(start + 1, end)
        if (params.isBlank()) return 0

        var count = 0
        var i = 0
        while (i < params.length) {
            // 跳过数组维度
            while (i < params.length && params[i] == '[') i++
            if (i >= params.length) break
            when (params[i]) {
                'L' -> {
                    // 对象类型 L...;
                    val semi = params.indexOf(';', i)
                    if (semi < 0) break
                    i = semi + 1
                }
                'Z', 'B', 'C', 'D', 'F', 'I', 'J', 'S' -> i++
                else -> i++
            }
            count++
        }
        return count
    }

    val DEFAULT_RULES: String = """
# ===== Default ProGuard Keep Rules =====
# Keep Android entry points
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Service
-keep public class * extends android.app.Application
-keep public class * extends android.app.BroadcastReceiver
-keep public class * extends android.app.ContentProvider
-keep public class * extends android.view.View
-keep public class * extends android.app.backup.BackupAgentHelper
-keep public class * extends android.preference.Preference
-keep public class * extends android.app.Fragment
-keep public class * extends androidx.fragment.app.Fragment

# Keep enum values() and valueOf()
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Parcelable creators
-keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable${'$'}Creator CREATOR;
}

# Keep native methods
-keepclassmembers class * {
    native <methods>;
}

# Keep R and R${'$'}* resource classes
-keep class **.R { *; }
-keep class **.R${'$'}* { *; }

# Keep Serializable
-keepclassmembers class * implements Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.InputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# Keep annotation classes
-keep public @interface *

# Keep View constructors (required for inflation)
-keepclassmembers class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

# Keep Activity lifecycle methods
-keepclassmembers class * extends android.app.Activity {
    public void onCreate(android.os.Bundle);
    public void onResume();
    public void onPause();
    public void onDestroy();
}

# Keep onClick handlers
-keepclassmembers class * {
    public void onClick*(android.view.View);
}

# Keep setter methods for animations
-keepclassmembers class * {
    public void set*(***);
}
""".trimIndent()
}