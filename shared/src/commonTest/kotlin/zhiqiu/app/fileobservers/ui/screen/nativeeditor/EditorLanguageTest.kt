package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * EditorLanguage 测试。 验证文件扩展名到语言的映射。
 */
class EditorLanguageTest {

    @Test
    fun testKotlinExtension() {
        assertEquals(EditorLanguage.Kotlin, EditorLanguage.fromExtension("kt"))
        assertEquals(EditorLanguage.Kotlin, EditorLanguage.fromExtension("kts"))
    }

    @Test
    fun testJavaExtension() {
        assertEquals(EditorLanguage.Java, EditorLanguage.fromExtension("java"))
    }

    @Test
    fun testPythonExtension() {
        assertEquals(EditorLanguage.Python, EditorLanguage.fromExtension("py"))
    }

    @Test
    fun testJavaScriptExtension() {
        assertEquals(EditorLanguage.JavaScript, EditorLanguage.fromExtension("js"))
        assertEquals(EditorLanguage.JavaScript, EditorLanguage.fromExtension("mjs"))
        assertEquals(EditorLanguage.JavaScript, EditorLanguage.fromExtension("cjs"))
    }

    @Test
    fun testTypeScriptExtension() {
        assertEquals(EditorLanguage.TypeScript, EditorLanguage.fromExtension("ts"))
        assertEquals(EditorLanguage.TypeScript, EditorLanguage.fromExtension("tsx"))
    }

    @Test
    fun testJSONExtension() {
        assertEquals(EditorLanguage.JSON, EditorLanguage.fromExtension("json"))
    }

    @Test
    fun testXMLExtension() {
        assertEquals(EditorLanguage.XML, EditorLanguage.fromExtension("xml"))
    }

    @Test
    fun testHTMLExtension() {
        assertEquals(EditorLanguage.HTML, EditorLanguage.fromExtension("html"))
        assertEquals(EditorLanguage.HTML, EditorLanguage.fromExtension("htm"))
    }

    @Test
    fun testCSSExtension() {
        assertEquals(EditorLanguage.CSS, EditorLanguage.fromExtension("css"))
    }

    @Test
    fun testCExtension() {
        assertEquals(EditorLanguage.C, EditorLanguage.fromExtension("c"))
        assertEquals(EditorLanguage.C, EditorLanguage.fromExtension("h"))
    }

    @Test
    fun testCPlusExtension() {
        assertEquals(EditorLanguage.CPlus, EditorLanguage.fromExtension("cpp"))
        assertEquals(EditorLanguage.CPlus, EditorLanguage.fromExtension("cc"))
        assertEquals(EditorLanguage.CPlus, EditorLanguage.fromExtension("cxx"))
        assertEquals(EditorLanguage.CPlus, EditorLanguage.fromExtension("hpp"))
    }

    @Test
    fun testGoExtension() {
        assertEquals(EditorLanguage.Go, EditorLanguage.fromExtension("go"))
    }

    @Test
    fun testRustExtension() {
        assertEquals(EditorLanguage.Rust, EditorLanguage.fromExtension("rs"))
    }

    @Test
    fun testShellExtension() {
        assertEquals(EditorLanguage.Shell, EditorLanguage.fromExtension("sh"))
        assertEquals(EditorLanguage.Shell, EditorLanguage.fromExtension("bash"))
        assertEquals(EditorLanguage.Shell, EditorLanguage.fromExtension("zsh"))
    }

    @Test
    fun testSQLExtension() {
        assertEquals(EditorLanguage.SQL, EditorLanguage.fromExtension("sql"))
    }

    @Test
    fun testMarkdownExtension() {
        assertEquals(EditorLanguage.Markdown, EditorLanguage.fromExtension("md"))
        assertEquals(EditorLanguage.Markdown, EditorLanguage.fromExtension("markdown"))
    }

    @Test
    fun testPlainTextExtension() {
        assertEquals(EditorLanguage.PlainText, EditorLanguage.fromExtension("txt"))
    }

    @Test
    fun testUnknownExtension() {
        assertEquals(EditorLanguage.PlainText, EditorLanguage.fromExtension("unknown"))
        assertEquals(EditorLanguage.PlainText, EditorLanguage.fromExtension(""))
    }

    @Test
    fun testCaseInsensitive() {
        assertEquals(EditorLanguage.Kotlin, EditorLanguage.fromExtension("KT"))
        assertEquals(EditorLanguage.Java, EditorLanguage.fromExtension("JAVA"))
        assertEquals(EditorLanguage.Python, EditorLanguage.fromExtension("PY"))
    }

    @Test
    fun testWithDotPrefix() {
        assertEquals(EditorLanguage.Kotlin, EditorLanguage.fromExtension(".kt"))
        assertEquals(EditorLanguage.Java, EditorLanguage.fromExtension(".java"))
    }
}
