package zhiqiu.app.fileharbor.ohos.texteditor

import com.tencent.kuikly.compose.ui.text.AnnotatedString
import com.tencent.kuikly.compose.ui.text.SpanStyle
import com.tencent.kuikly.compose.ui.text.buildAnnotatedString
import com.tencent.kuikly.compose.ui.text.withStyle
import com.tencent.kuikly.compose.ui.graphics.Color

/**
 * 鸿蒙端文本查看器的轻量逐行语法高亮（Kuikly AnnotatedString）。
 * 覆盖 ArkTS(.ets/.arkts) 以及常见代码语言；仅用于「高亮查看」模式，编辑仍走原生 TextField。
 */
internal object SimpleSyntaxHighlighter {
    data class Rules(
        val keywords: Set<String>,
        val types: Set<String>,
        val lineComment: String,
        val blockComment: Pair<String, String>? = "/*" to "*/",
        val stringDelims: List<String> = listOf("`", "\"", "'"),
        val annotations: Boolean = false,
    )

    private val tsKeywords = setOf(
        "break", "case", "catch", "class", "const", "continue", "debugger", "default", "delete",
        "do", "else", "enum", "export", "extends", "finally", "for", "function", "if", "import",
        "in", "instanceof", "let", "new", "of", "return", "super", "switch", "this", "throw",
        "try", "typeof", "var", "void", "while", "with", "yield", "async", "await", "true",
        "false", "null", "undefined", "from", "as", "static", "get", "set", "type", "interface",
        "namespace", "module", "declare", "abstract", "implements", "private", "protected",
        "public", "readonly", "keyof", "infer", "is", "never", "unknown", "any", "override",
    )

    private val arkTsKeywords = tsKeywords + setOf(
        "struct", "build", "aboutToAppear", "aboutToDisappear", "onPageShow", "onPageHide",
        "onBackPress", "onDidBuild", "ForEach", "If", "Else", "LazyForEach", "Repeat",
        "State", "Prop", "Link", "Provide", "Consume", "ObjectLink", "Observed", "Watch",
        "BuilderParam", "LocalStorage", "AppStorage", "Persistence", "Concurrent", "Reusable",
    )

    private val arkUiTypes = setOf(
        "Array", "Boolean", "Date", "Error", "Function", "JSON", "Map", "Math", "Number",
        "Object", "Promise", "RegExp", "Set", "String", "Symbol", "Record", "Partial",
        "Column", "Row", "Stack", "Flex", "Grid", "GridItem", "List", "ListItem", "ListItemGroup",
        "Scroll", "Swiper", "Tabs", "TabContent", "WaterFlow", "FlowItem", "RelativeContainer",
        "Text", "Button", "Image", "Span", "RichText", "Divider", "Blank", "Circle", "Rectangle",
        "Ellipse", "Path", "Polygon", "Line", "Canvas", "TextInput", "TextArea", "Search",
        "Checkbox", "Radio", "Toggle", "Slider", "Select", "Picker", "LoadingProgress", "Progress",
        "Refresh", "Web", "Video", "XComponent", "Navigation", "NavDestination", "CustomDialog",
        "Resource", "ResourceStr", "ResourceColor", "Length", "Dimension", "UIAbility", "Want",
    )

    private val arkTsRules = Rules(
        keywords = arkTsKeywords,
        types = arkUiTypes,
        lineComment = "//",
        annotations = true,
    )

    private val kotlinJavaRules = Rules(
        keywords = setOf(
            "fun", "val", "var", "class", "object", "interface", "when", "if", "else", "for",
            "while", "do", "return", "break", "continue", "in", "is", "as", "null", "true",
            "false", "this", "super", "package", "import", "private", "public", "protected",
            "internal", "abstract", "final", "open", "override", "suspend", "data", "sealed",
            "enum", "companion", "init", "constructor", "by", "const", "try", "catch", "finally",
            "throw", "typealias", "static", "extends", "implements", "new", "void", "int",
        ),
        types = setOf(
            "String", "Int", "Long", "Float", "Double", "Boolean", "Char", "Byte", "Short",
            "Any", "Unit", "List", "Map", "Set", "Array", "ArrayList", "HashMap", "Integer",
        ),
        lineComment = "//",
        annotations = true,
    )

    private val jsonRules = Rules(
        keywords = setOf("true", "false", "null"),
        types = emptySet(),
        lineComment = "",
        blockComment = null,
        stringDelims = listOf("\""),
    )

    private val xmlRules = Rules(
        keywords = emptySet(),
        types = emptySet(),
        lineComment = "",
        blockComment = "<!--" to "-->",
        stringDelims = listOf("\"", "'"),
    )

    private val shellRules = Rules(
        keywords = setOf(
            "if", "then", "else", "elif", "fi", "case", "esac", "for", "while", "until", "do",
            "done", "in", "function", "return", "exit", "local", "export", "echo", "cd", "set",
        ),
        types = emptySet(),
        lineComment = "#",
        blockComment = null,
    )

    fun rulesFor(fileName: String): Rules? {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "ets", "arkts" -> arkTsRules
            "ts", "tsx", "js", "mjs", "cjs", "jsx" -> arkTsRules.copy(annotations = true)
            "kt", "kts", "java", "scala", "groovy", "c", "h", "cpp", "cc", "hpp", "go", "rs", "swift" -> kotlinJavaRules
            "json" -> jsonRules
            "xml", "html", "htm", "plist" -> xmlRules
            "sh", "bash", "zsh" -> shellRules
            else -> null
        }
    }
}

/** 高亮配色，贴合 EditorColors。 */
private object HlColors {
    val Keyword = Color(0xFFC678DD)
    val Type = Color(0xFF61AFEF)
    val String = Color(0xFF98C379)
    val Comment = Color(0xFF7F848E)
    val Number = Color(0xFFD19A66)
    val Annotation = Color(0xFFE5C07B)
    val Function = Color(0xFFEEC48B)
}

private fun isIdentStart(c: Char) = c.isLetter() || c == '_' || c == '$'
private fun isIdentPart(c: Char) = c.isLetterOrDigit() || c == '_' || c == '$'

/** 将单行文本按规则切分为带颜色的 AnnotatedString。 */
internal fun highlightLine(
    line: String,
    rules: SimpleSyntaxHighlighter.Rules,
    baseColor: Color,
): AnnotatedString {
    val commentColor = HlColors.Comment
    return buildAnnotatedString {
        var pos = 0
        while (pos < line.length) {
            // 块注释
            val bc = rules.blockComment
            if (bc != null && line.startsWith(bc.first, pos)) {
                val end = line.indexOf(bc.second, pos + bc.first.length)
                val stop = if (end < 0) line.length else end + bc.second.length
                withStyle(SpanStyle(color = commentColor)) { append(line, pos, stop) }
                pos = stop
                continue
            }
            // 行注释
            if (rules.lineComment.isNotEmpty() && line.startsWith(rules.lineComment, pos)) {
                withStyle(SpanStyle(color = commentColor)) { append(line, pos, line.length) }
                break
            }
            // 装饰器 / 注解
            if (rules.annotations && line[pos] == '@' && pos + 1 < line.length && isIdentStart(line[pos + 1])) {
                var j = pos + 1
                while (j < line.length && (isIdentPart(line[j]) || line[j] == '.')) j++
                withStyle(SpanStyle(color = HlColors.Annotation)) { append(line, pos, j) }
                pos = j
                continue
            }
            // 字符串
            val delim = rules.stringDelims.firstOrNull { line.startsWith(it, pos) }
            if (delim != null) {
                var j = pos + delim.length
                while (j < line.length) {
                    if (line[j] == '\\') { j += 2; continue }
                    if (line.startsWith(delim, j)) { j += delim.length; break }
                    j++
                }
                withStyle(SpanStyle(color = HlColors.String)) { append(line, pos, j.coerceAtMost(line.length)) }
                pos = j.coerceAtMost(line.length)
                continue
            }
            // 数字
            if (line[pos].isDigit()) {
                var j = pos
                while (j < line.length && (line[j].isLetterOrDigit() || line[j] == '.' || line[j] == '_')) j++
                withStyle(SpanStyle(color = HlColors.Number)) { append(line, pos, j) }
                pos = j
                continue
            }
            // 标识符
            if (isIdentStart(line[pos])) {
                var j = pos + 1
                while (j < line.length && isIdentPart(line[j])) j++
                val word = line.substring(pos, j)
                val style = when {
                    word in rules.keywords -> SpanStyle(color = HlColors.Keyword)
                    word in rules.types -> SpanStyle(color = HlColors.Type)
                    j < line.length && line[j] == '(' -> SpanStyle(color = HlColors.Function)
                    else -> SpanStyle(color = baseColor)
                }
                withStyle(style) { append(word) }
                pos = j
                continue
            }
            withStyle(SpanStyle(color = baseColor)) { append(line[pos]) }
            pos++
        }
    }
}
