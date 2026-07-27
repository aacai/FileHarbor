package zhiqiu.app.fileobservers.core.util

import org.jf.dexlib2.DexFileFactory
import org.jf.dexlib2.ReferenceType
import org.jf.dexlib2.iface.ClassDef
import org.jf.dexlib2.iface.Method
import org.jf.dexlib2.iface.instruction.Instruction
import org.jf.dexlib2.iface.instruction.OffsetInstruction
import org.jf.dexlib2.iface.instruction.OneRegisterInstruction
import org.jf.dexlib2.iface.instruction.ReferenceInstruction
import org.jf.dexlib2.iface.instruction.RegisterRangeInstruction
import org.jf.dexlib2.iface.instruction.SwitchPayload
import org.jf.dexlib2.iface.instruction.ThreeRegisterInstruction
import org.jf.dexlib2.iface.instruction.TwoRegisterInstruction
import org.jf.dexlib2.iface.instruction.formats.Instruction31t
import java.io.File
import androidx.collection.MutableScatterMap

data class IrMethodData(
    val methodName: String,
    val methodSignature: String,
    val basicBlocks: List<BasicBlock>,
    val edges: List<CfgEdge>,
    val instructionStats: Map<String, Int>,
    val totalInstructions: Int,
    val registerCount: Int
)

data class BasicBlock(
    val id: Int,
    val startOffset: Int,
    val endOffset: Int,
    val instructions: List<InstructionInfo>
)

data class InstructionInfo(
    val offset: Int,
    val opcode: String,
    val registers: String,
    val extra: String
)

data class CfgEdge(
    val from: Int,
    val to: Int,
    val type: EdgeType
)

enum class EdgeType {
    FALL_THROUGH,
    CONDITIONAL_TRUE,
    CONDITIONAL_FALSE,
    UNCONDITIONAL,
    SWITCH,
    EXCEPTION
}

data class IrClassData(
    val className: String,
    val superClass: String?,
    val interfaces: List<String>,
    val methods: List<IrMethodData>,
    val fieldReferences: List<String>,
    val methodReferences: List<String>,
    val stringReferences: List<String>
)

object IrAnalyzer {

    fun analyzeClass(dexPath: String, className: String): IrClassData {
        val dexFile = File(dexPath)
        val dex = DexFileFactory.loadDexFile(dexFile, null)
        val targetType = normalizeClassName(className)
        val classDef = dex.classes.firstOrNull { it.type == targetType }
            ?: throw IllegalArgumentException("Class not found: $className")

        return analyzeClassDef(classDef)
    }

    fun analyzeMethod(dexPath: String, className: String, methodSignature: String): IrMethodData {
        val dexFile = File(dexPath)
        val dex = DexFileFactory.loadDexFile(dexFile, null)
        val targetType = normalizeClassName(className)
        val classDef = dex.classes.firstOrNull { it.type == targetType }
            ?: throw IllegalArgumentException("Class not found: $className")

        val method = classDef.methods.firstOrNull { buildMethodSignature(it) == methodSignature }
            ?: throw IllegalArgumentException("Method not found: $methodSignature")

        return analyzeMethod(classDef, method)
    }

    private fun analyzeClassDef(classDef: ClassDef): IrClassData {
        val className = classDef.type.removePrefix("L").removeSuffix(";").replace('/', '.')
        val methodDataList = classDef.methods.map { method ->
            analyzeMethod(classDef, method)
        }

        val fieldRefs = mutableSetOf<String>()
        val methodRefs = mutableSetOf<String>()
        val stringRefs = mutableSetOf<String>()

        for (method in classDef.methods) {
            val impl = method.implementation ?: continue
            for (instruction in impl.instructions) {
                collectReferences(instruction, fieldRefs, methodRefs, stringRefs)
            }
        }

        return IrClassData(
            className = className,
            superClass = classDef.superclass?.removePrefix("L")?.removeSuffix(";")?.replace('/', '.'),
            interfaces = classDef.interfaces.map { it.removePrefix("L").removeSuffix(";").replace('/', '.') },
            methods = methodDataList,
            fieldReferences = fieldRefs.toList().sorted(),
            methodReferences = methodRefs.toList().sorted(),
            stringReferences = stringRefs.toList().sorted()
        )
    }

    /**
     * Build a map of instruction offset -> Instruction by accumulating codeUnits.
     * Instruction.codeOffset doesn't exist in dexlib2; we must track offsets manually.
     */
    private fun buildOffsetMap(instructions: List<Instruction>): MutableScatterMap<Int, Instruction> {
        val map = MutableScatterMap<Int, Instruction>()
        var offset = 0
        for (inst in instructions) {
            map[offset] = inst
            offset += inst.codeUnits * 2 // codeUnits is in 16-bit units, offset is in bytes
        }
        return map
    }

    /**
     * Build a map of instruction offset -> SwitchPayload for switch instructions.
     * In dexlib2, packed-switch/sparse-switch are Instruction31t (OffsetInstruction)
     * pointing to their payload. We need to resolve the payload to get switch targets.
     */
    private fun buildSwitchPayloadMap(instructions: List<Instruction>): MutableScatterMap<Int, SwitchPayload> {
        // Build offset -> instruction map first
        val offsetMap = MutableScatterMap<Int, Instruction>()
        var o = 0
        for (inst in instructions) {
            offsetMap[o] = inst
            o += inst.codeUnits * 2
        }

        val map = MutableScatterMap<Int, SwitchPayload>()
        var offset = 0
        for (inst in instructions) {
            if (inst is Instruction31t && (inst.opcode.name == "packed-switch" || inst.opcode.name == "sparse-switch")) {
                val payloadOffset = offset + inst.codeOffset
                val payload = offsetMap[payloadOffset]
                if (payload is SwitchPayload) {
                    map[offset] = payload
                }
            }
            offset += inst.codeUnits * 2
        }
        return map
    }

    private fun analyzeMethod(classDef: ClassDef, method: Method): IrMethodData {
        val impl = method.implementation
        val methodName = method.name
        val methodSignature = buildMethodSignature(method)

        if (impl == null) {
            return IrMethodData(
                methodName = methodName,
                methodSignature = methodSignature,
                basicBlocks = emptyList(),
                edges = emptyList(),
                instructionStats = emptyMap(),
                totalInstructions = 0,
                registerCount = 0
            )
        }

        val allInstructions = impl.instructions.toList()
        val offsetMap = buildOffsetMap(allInstructions)
        val switchPayloadMap = buildSwitchPayloadMap(allInstructions)

        // Calculate all instruction offsets
        val offsets = mutableListOf<Int>()
        var cur = 0
        for (inst in allInstructions) {
            offsets.add(cur)
            cur += inst.codeUnits * 2
        }
        val lastOffset = offsets.last()
        val lastInst = allInstructions.last()
        val methodEndOffset = lastOffset + lastInst.codeUnits * 2

        // Find leaders (start of basic blocks)
        val leaders = mutableSetOf<Int>()
        leaders.add(0) // Entry block

        var offset = 0
        for (inst in allInstructions) {
            when {
                inst is OffsetInstruction && isConditionalBranch(inst) -> {
                    val targetOffset = offset + inst.codeOffset
                    if (targetOffset >= 0) leaders.add(targetOffset)
                    val nextOffset = offset + inst.codeUnits * 2
                    if (offsetMap.containsKey(nextOffset)) leaders.add(nextOffset)
                }
                inst is OffsetInstruction && isUnconditionalBranch(inst) -> {
                    val targetOffset = offset + inst.codeOffset
                    if (targetOffset >= 0) leaders.add(targetOffset)
                }
                inst is Instruction31t && (inst.opcode.name == "packed-switch" || inst.opcode.name == "sparse-switch") -> {
                    val payload = switchPayloadMap[offset]
                    if (payload != null) {
                        for (element in payload.switchElements) {
                            val targetOffset = offset + element.offset
                            if (targetOffset >= 0) leaders.add(targetOffset)
                        }
                    }
                    val nextOffset = offset + inst.codeUnits * 2
                    if (offsetMap.containsKey(nextOffset)) leaders.add(nextOffset)
                }
            }
            offset += inst.codeUnits * 2
        }

        // Add try-catch handlers as leaders
        for (tryBlock in impl.tryBlocks) {
            for (handler in tryBlock.exceptionHandlers) {
                leaders.add(handler.handlerCodeAddress)
            }
        }

        val sortedLeaders = leaders.sorted()
        val basicBlocks = mutableListOf<BasicBlock>()
        val blockIndexMap = MutableScatterMap<Int, Int>() // startOffset -> block index

        for (i in sortedLeaders.indices) {
            val startOffset = sortedLeaders[i]
            val endOffset = if (i + 1 < sortedLeaders.size) sortedLeaders[i + 1] else methodEndOffset

            val blockInstructions = mutableListOf<InstructionInfo>()
            var instOffset = startOffset
            for (inst in allInstructions) {
                val instOff = instOffset
                instOffset += inst.codeUnits * 2
                if (instOff >= startOffset && instOff < endOffset) {
                    blockInstructions.add(
                        InstructionInfo(
                            offset = instOff,
                            opcode = inst.opcode.name,
                            registers = extractRegisters(inst),
                            extra = extractExtra(inst, instOff, switchPayloadMap)
                        )
                    )
                }
            }

            if (blockInstructions.isNotEmpty()) {
                val blockId = basicBlocks.size
                basicBlocks.add(BasicBlock(
                    id = blockId,
                    startOffset = startOffset,
                    endOffset = endOffset,
                    instructions = blockInstructions
                ))
                blockIndexMap[startOffset] = blockId
            }
        }

        // Build edges
        val edges = mutableListOf<CfgEdge>()
        for (i in basicBlocks.indices) {
            val block = basicBlocks[i]
            val lastInstInfo = block.instructions.last()
            val lastInstOffset = lastInstInfo.offset

            val originalInst = offsetMap[lastInstOffset] ?: continue

            when {
                isConditionalBranch(originalInst) -> {
                    val trueTarget = lastInstOffset + (originalInst as OffsetInstruction).codeOffset
                    val falseTarget = if (i + 1 < basicBlocks.size) basicBlocks[i + 1].startOffset else -1

                    blockIndexMap[trueTarget]?.let { toIdx ->
                        edges.add(CfgEdge(i, toIdx, EdgeType.CONDITIONAL_TRUE))
                    }
                    if (falseTarget >= 0) {
                        blockIndexMap[falseTarget]?.let { toIdx ->
                            edges.add(CfgEdge(i, toIdx, EdgeType.CONDITIONAL_FALSE))
                        }
                    }
                }
                isUnconditionalBranch(originalInst) -> {
                    val target = lastInstOffset + (originalInst as OffsetInstruction).codeOffset
                    blockIndexMap[target]?.let { toIdx ->
                        edges.add(CfgEdge(i, toIdx, EdgeType.UNCONDITIONAL))
                    }
                }
                isSwitchInstruction(originalInst) -> {
                    val payload = switchPayloadMap[lastInstOffset]
                    if (payload != null) {
                        for (element in payload.switchElements) {
                            val targetOffset = lastInstOffset + element.offset
                            blockIndexMap[targetOffset]?.let { toIdx ->
                                edges.add(CfgEdge(i, toIdx, EdgeType.SWITCH))
                            }
                        }
                    }
                }
                isReturn(originalInst) -> {
                    // No outgoing edges
                }
                else -> {
                    // Fall through to next block
                    if (i + 1 < basicBlocks.size) {
                        edges.add(CfgEdge(i, i + 1, EdgeType.FALL_THROUGH))
                    }
                }
            }
        }

        // Add exception handler edges
        for (tryBlock in impl.tryBlocks) {
            for (handler in tryBlock.exceptionHandlers) {
                val handlerOffset = handler.handlerCodeAddress
                val startOffset = tryBlock.startCodeAddress
                val endOffset = startOffset + tryBlock.codeUnitCount * 2

                blockIndexMap[startOffset]?.let { fromIdx ->
                    blockIndexMap[handlerOffset]?.let { toIdx ->
                        if (edges.none { it.from == fromIdx && it.to == toIdx }) {
                            edges.add(CfgEdge(fromIdx, toIdx, EdgeType.EXCEPTION))
                        }
                    }
                }
            }
        }

        // Instruction statistics
        val stats = MutableScatterMap<String, Int>()
        for (inst in allInstructions) {
            val category = categorizeOpcode(inst.opcode.name)
            stats[category] = (stats[category] ?: 0) + 1
        }

        return IrMethodData(
            methodName = methodName,
            methodSignature = methodSignature,
            basicBlocks = basicBlocks,
            edges = edges,
            instructionStats = stats.asMap().toSortedMap(),
            totalInstructions = allInstructions.size,
            registerCount = impl.registerCount
        )
    }

    private fun normalizeClassName(className: String): String {
        val normalized = className.trim()
        return if (normalized.startsWith("L") && normalized.endsWith(";")) {
            normalized
        } else {
            "L${normalized.replace('.', '/')};"
        }
    }

    private fun buildMethodSignature(method: Method): String {
        return "${method.name}${method.parameterTypes}${method.returnType}"
    }

    private fun extractRegisters(inst: Instruction): String {
        return when (inst) {
            is OneRegisterInstruction -> "v${inst.registerA}"
            is TwoRegisterInstruction -> "v${inst.registerA}, v${inst.registerB}"
            is ThreeRegisterInstruction -> "v${inst.registerA}, v${inst.registerB}, v${inst.registerC}"
            is RegisterRangeInstruction -> {
                val first = inst.startRegister
                val count = inst.registerCount
                if (count <= 1) "v$first" else "v$first..v${first + count - 1}"
            }
            else -> ""
        }
    }

    private fun extractExtra(
        inst: Instruction,
        currentOffset: Int,
        switchPayloadMap: MutableScatterMap<Int, SwitchPayload>
    ): String {
        return when {
            inst is OffsetInstruction && !isSwitchInstruction(inst) -> {
                val target = currentOffset + inst.codeOffset
                "→ 0x${target.toString(16)}"
            }
            isSwitchInstruction(inst) -> {
                val payload = switchPayloadMap[currentOffset]
                if (payload != null) {
                    val targets = payload.switchElements.map {
                        "0x${(currentOffset + it.offset).toString(16)}"
                    }
                    "switch {${targets.joinToString(", ")}}"
                } else ""
            }
            else -> ""
        }
    }

    private fun isConditionalBranch(inst: Instruction): Boolean {
        val name = inst.opcode.name
        return name.startsWith("if-") || name.startsWith("ifz-")
    }

    private fun isUnconditionalBranch(inst: Instruction): Boolean {
        val name = inst.opcode.name
        return name == "goto" || name == "goto/16" || name == "goto/32"
    }

    private fun isSwitchInstruction(inst: Instruction): Boolean {
        val name = inst.opcode.name
        return name == "packed-switch" || name == "sparse-switch"
    }

    private fun isReturn(inst: Instruction): Boolean {
        val name = inst.opcode.name
        return name.startsWith("return")
    }

    private fun categorizeOpcode(opcode: String): String {
        return when {
            opcode.startsWith("const") -> "const"
            opcode.startsWith("move") -> "move"
            opcode.startsWith("return") -> "return"
            opcode.startsWith("if-") || opcode.startsWith("ifz-") -> "if"
            opcode == "goto" || opcode == "goto/16" || opcode == "goto/32" -> "goto"
            opcode.startsWith("invoke") -> "invoke"
            opcode.startsWith("iget") || opcode.startsWith("iput") -> "instance-field"
            opcode.startsWith("sget") || opcode.startsWith("sput") -> "static-field"
            opcode.startsWith("aget") || opcode.startsWith("aput") -> "array"
            opcode.startsWith("add") || opcode.startsWith("sub") ||
            opcode.startsWith("mul") || opcode.startsWith("div") ||
            opcode.startsWith("rem") || opcode.startsWith("and") ||
            opcode.startsWith("or") || opcode.startsWith("xor") ||
            opcode.startsWith("shl") || opcode.startsWith("shr") ||
            opcode.startsWith("ushr") || opcode.startsWith("neg") ||
            opcode.startsWith("not") || opcode.startsWith("int-to") ||
            opcode.startsWith("long-to") || opcode.startsWith("float-to") ||
            opcode.startsWith("double-to") -> "arithmetic"
            opcode.startsWith("new-instance") -> "new-instance"
            opcode.startsWith("new-array") -> "new-array"
            opcode.startsWith("filled-new") -> "filled-new"
            opcode.startsWith("throw") -> "throw"
            opcode.startsWith("monitor") -> "monitor"
            opcode.startsWith("check-cast") -> "check-cast"
            opcode.startsWith("instance-of") -> "instance-of"
            opcode.startsWith("packed-switch") || opcode.startsWith("sparse-switch") -> "switch"
            opcode.startsWith("fill-array") -> "fill-array"
            else -> "other"
        }
    }

    private fun collectReferences(
        inst: Instruction,
        fieldRefs: MutableSet<String>,
        methodRefs: MutableSet<String>,
        stringRefs: MutableSet<String>
    ) {
        when (inst) {
            is ReferenceInstruction -> {
                val ref = inst.reference.toString()
                when (inst.opcode.referenceType) {
                    ReferenceType.METHOD -> methodRefs.add(ref)
                    ReferenceType.FIELD -> fieldRefs.add(ref)
                    ReferenceType.STRING -> stringRefs.add(ref)
                    ReferenceType.TYPE -> methodRefs.add(ref)
                }
            }
        }
    }
}
