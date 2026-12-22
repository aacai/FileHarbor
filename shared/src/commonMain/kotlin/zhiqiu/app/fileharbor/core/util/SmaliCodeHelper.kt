package zhiqiu.app.fileharbor.core.util

import java.io.File

data class SmaliMember(
    val name: String,
    val type: SmaliMemberType,
    val line: Int,
    val descriptor: String = "",
    val declaration: String = ""
)

enum class SmaliMemberType {
    FIELD,
    METHOD
}

object SmaliCodeHelper {
    // 只匹配完整的 .line 指令行，避免误伤字符串字面量与注释中的 ".line"
    private val lineDirective = Regex(
        """^[\t ]*\.line[\t ]+[+-]?(?:0[xX][0-9a-fA-F]+|[0-9]+)[\t ]*(?:#[^\r\n]*)?(?:\r\n|\r|\n|\z)""",
        RegexOption.MULTILINE,
    )

    fun countLineDirectives(text: String): Int = lineDirective.findAll(text).count()

    fun isLineDirective(line: String): Boolean = lineDirective.matches(line)

    fun stripLineDirectives(text: String): String = lineDirective.replace(text, "")

    private val methodAccessFlags = setOf(
        "constructor",
        "bridge",
        "varargs",
        "native",
        "public",
        "private",
        "protected",
        "static",
        "final",
        "synchronized",
        "volatile",
        "strictfp",
        "synthetic",
        "abstract",
        "interface",
        "declared-synchronized",
        "enum"
    )

    fun parseMembers(content: String): List<SmaliMember> {
        return content.lines().mapIndexedNotNull { index, line ->
            parseMemberLine(line.trim(), index + 1)
        }
    }

    fun fields(members: List<SmaliMember>): List<SmaliMember> {
        return members.filter { it.type == SmaliMemberType.FIELD }
    }

    fun methods(members: List<SmaliMember>): List<SmaliMember> {
        return members.filter { it.type == SmaliMemberType.METHOD }
    }

    fun decompileMethodPseudoCode(
        dexFile: File,
        className: String,
        method: SmaliMember,
        type: DecompilerUtils.DecompilerType = DecompilerUtils.DecompilerType.JADX,
        jadxMode: DecompilerUtils.JadxMode = DecompilerUtils.JadxMode.AUTO
    ): String {
        require(method.type == SmaliMemberType.METHOD) { "Only smali methods can be mapped to Java pseudo code." }
        val javaCode = when (type) {
            DecompilerUtils.DecompilerType.JADX -> DecompilerUtils.decompileWithJadx(dexFile, className, jadxMode)
        }
        return extractJavaMethod(javaCode, method, className) ?: javaCode
    }

    fun extractJavaMethod(
        javaCode: String,
        method: SmaliMember,
        className: String = ""
    ): String? {
        if (method.type != SmaliMemberType.METHOD) return null
        val javaName = smaliMethodNameToJava(method.name, className)
        val paramCount = method.descriptor.takeIf { it.isNotBlank() }
            ?.let { countMethodParams(it) }

        val lines = javaCode.lines()
        // 方法名正则只需按本次调用编译一次，避免在逐行循环中重复编译。
        val namePattern = if (javaName.isBlank()) null else Regex("""\b${Regex.escape(javaName)}\s*\(""")
        for (index in lines.indices) {
            val line = lines[index]
            if (!looksLikeMethodLine(line, javaName, namePattern)) continue
            if (paramCount != null && countJavaParams(line) != paramCount) continue
            return readJavaBlock(lines, index)
        }
        return null
    }

    private fun parseMemberLine(trimmedLine: String, lineNumber: Int): SmaliMember? {
        return when {
            trimmedLine.startsWith(".field ") -> parseField(trimmedLine, lineNumber)
            trimmedLine.startsWith(".method ") -> parseMethod(trimmedLine, lineNumber)
            else -> null
        }
    }

    private fun parseField(trimmedLine: String, lineNumber: Int): SmaliMember {
        val declaration = trimmedLine.removePrefix(".field ").substringBefore(" = ").trim()
        val fieldToken = declaration.split("\\s+".toRegex()).lastOrNull().orEmpty()
        val name = fieldToken.substringBefore(':').ifBlank { fieldToken }
        val descriptor = fieldToken.substringAfter(':', "")
        return SmaliMember(
            name = name,
            type = SmaliMemberType.FIELD,
            line = lineNumber,
            descriptor = descriptor,
            declaration = declaration
        )
    }

    private fun parseMethod(trimmedLine: String, lineNumber: Int): SmaliMember {
        val declaration = trimmedLine.removePrefix(".method ").trim()
        val signature = declaration
            .split("\\s+".toRegex())
            .firstOrNull { token -> token.contains('(') && token.contains(')') }
            ?: declaration.split("\\s+".toRegex()).firstOrNull { it !in methodAccessFlags }.orEmpty()
        val name = signature.substringBefore('(').ifBlank { signature }
        val descriptor = signature.substringAfter(name, "")
        return SmaliMember(
            name = name,
            type = SmaliMemberType.METHOD,
            line = lineNumber,
            descriptor = descriptor,
            declaration = declaration
        )
    }

    private fun smaliMethodNameToJava(name: String, className: String): String {
        return when (name) {
            "<init>" -> className.removePrefix("L").removeSuffix(";").substringAfterLast('/').substringAfterLast('.')
            "<clinit>" -> "static"
            else -> name
        }
    }

    private fun looksLikeMethodLine(line: String, javaName: String, namePattern: Regex?): Boolean {
        val trimmed = line.trim()
        if (!trimmed.contains("(") || trimmed.startsWith("//")) return false
        if (javaName.isBlank()) return trimmed.contains("(") && !trimmed.contains("=")
        val pattern = namePattern ?: Regex("""\b${Regex.escape(javaName)}\s*\(""")
        return pattern.containsMatchIn(trimmed)
    }

    private fun countJavaParams(line: String): Int? {
        val params = line.substringAfter('(', missingDelimiterValue = "")
            .substringBefore(')', missingDelimiterValue = "")
            .trim()
        if (params.isEmpty()) return 0
        return params.split(',').count { it.trim().isNotEmpty() }
    }

    private fun countMethodParams(descriptor: String): Int {
        val params = descriptor.substringAfter('(', "").substringBefore(')', "")
        var count = 0
        var index = 0
        while (index < params.length) {
            while (index < params.length && params[index] == '[') index++
            if (index >= params.length) break
            if (params[index] == 'L') {
                index = params.indexOf(';', index).takeIf { it >= 0 }?.plus(1) ?: params.length
            } else {
                index++
            }
            count++
        }
        return count
    }

    private fun readJavaBlock(lines: List<String>, startIndex: Int): String {
        val result = mutableListOf<String>()
        var braceDepth = 0
        var seenOpenBrace = false
        for (index in startIndex until lines.size) {
            val line = lines[index]
            result.add(line)
            braceDepth += line.count { it == '{' }
            if (line.contains('{')) seenOpenBrace = true
            braceDepth -= line.count { it == '}' }
            if (seenOpenBrace && braceDepth <= 0) break
            if (!seenOpenBrace && line.trim().endsWith(";")) break
        }
        return result.joinToString("\n")
    }
}
