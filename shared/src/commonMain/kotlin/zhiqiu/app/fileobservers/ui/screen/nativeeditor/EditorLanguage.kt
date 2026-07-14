package zhiqiu.app.fileobservers.ui.screen.nativeeditor

/**
 * 编辑器支持的语言枚举。
 *
 * 每个语言关联一组文件扩展名，可通过 [fromExtension] 由扩展名推断语言；
 * 未知扩展名回退为 [PlainText]。语法高亮由对应 [SyntaxHighlighter] 实现驱动。
 */
enum class EditorLanguage(
    val extensions: List<String>,
) {
    Kotlin(listOf("kt", "kts")),
    Java(listOf("java")),
    Python(listOf("py")),
    JavaScript(listOf("js", "mjs", "cjs")),
    TypeScript(listOf("ts", "tsx")),
    JSON(listOf("json")),
    XML(listOf("xml")),
    HTML(listOf("html", "htm")),
    CSS(listOf("css")),
    C(listOf("c", "h")),
    CPlus(listOf("cpp", "cc", "cxx", "hpp")),
    Go(listOf("go")),
    Rust(listOf("rs")),
    Shell(listOf("sh", "bash", "zsh")),
    SQL(listOf("sql")),
    Markdown(listOf("md", "markdown")),
    Log(listOf("log", "logcat")),
    Ini(listOf("ini", "cfg", "conf", "prop")),
    Smali(listOf("smali")),
    PlainText(listOf("txt")),
    ;

    companion object {
        fun fromExtension(ext: String): EditorLanguage {
            val normalized = ext.lowercase().trimStart('.')
            return entries.firstOrNull { lang ->
                lang.extensions.contains(normalized)
            } ?: PlainText
        }
    }
}
