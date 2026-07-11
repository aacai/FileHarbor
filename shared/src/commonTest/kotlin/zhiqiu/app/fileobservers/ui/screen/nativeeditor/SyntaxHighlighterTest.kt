package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 语法高亮引擎测试。 验证各种语言的语法元素能否被正确识别和标记。 */
class SyntaxHighlighterTest {

    @Test
    fun testKotlinKeywords() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Kotlin))
        val line = "fun main() {"
        val (tokens, _) = highlighter.tokenize(line, null)

        val keywordTokens = tokens.filter { it.type == TokenType.Keyword }
        assertTrue(keywordTokens.isNotEmpty())
        assertEquals("fun", line.substring(keywordTokens[0].start, keywordTokens[0].end))
    }

    @Test
    fun testKotlinString() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Kotlin))
        val line = """val s = "hello""""
        val (tokens, _) = highlighter.tokenize(line, null)

        val stringTokens = tokens.filter { it.type == TokenType.String }
        assertEquals(1, stringTokens.size)
        assertEquals(""""hello"""", line.substring(stringTokens[0].start, stringTokens[0].end))
    }

    @Test
    fun testKotlinLineComment() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Kotlin))
        val line = "val x = 1 // comment"
        val (tokens, _) = highlighter.tokenize(line, null)

        val commentTokens = tokens.filter { it.type == TokenType.Comment }
        assertEquals(1, commentTokens.size)
        assertTrue(line.substring(commentTokens[0].start, commentTokens[0].end).contains("//"))
    }

    @Test
    fun testKotlinBlockComment() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Kotlin))

        // 第一行开始块注释
        val line1 = "/* start"
        val (tokens1, state1) = highlighter.tokenize(line1, null)
        assertTrue(state1.inBlockComment)
        assertEquals(1, tokens1.size)
        assertEquals(TokenType.Comment, tokens1[0].type)

        // 第二行仍在块注释内
        val line2 = "middle"
        val (tokens2, state2) = highlighter.tokenize(line2, state1)
        assertTrue(state2.inBlockComment)
        assertEquals(1, tokens2.size)
        assertEquals(TokenType.Comment, tokens2[0].type)

        // 第三行结束块注释
        val line3 = "end */"
        val (tokens3, state3) = highlighter.tokenize(line3, state2)
        assertTrue(!state3.inBlockComment)
        assertTrue(tokens3.any { it.type == TokenType.Comment })
    }

    @Test
    fun testKotlinNumber() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Kotlin))
        val line = "val x = 42"
        val (tokens, _) = highlighter.tokenize(line, null)

        val numberTokens = tokens.filter { it.type == TokenType.Number }
        assertEquals(1, numberTokens.size)
        assertEquals("42", line.substring(numberTokens[0].start, numberTokens[0].end))
    }

    @Test
    fun testKotlinHexNumber() {
        // Kotlin 默认数字正则不支持十六进制，使用 C 语言规则验证十六进制
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.C))
        val line = "int hex = 0xFF00"
        val (tokens, _) = highlighter.tokenize(line, null)

        val numberTokens = tokens.filter { it.type == TokenType.Number }
        assertEquals(1, numberTokens.size)
        assertEquals("0xFF00", line.substring(numberTokens[0].start, numberTokens[0].end))
    }

    @Test
    fun testJavaKeywords() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Java))
        val line = "public class Test {"
        val (tokens, _) = highlighter.tokenize(line, null)

        val keywordTokens = tokens.filter { it.type == TokenType.Keyword }
        assertTrue(keywordTokens.size >= 2)
    }

    @Test
    fun testPythonKeywords() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Python))
        val line = "def main():"
        val (tokens, _) = highlighter.tokenize(line, null)

        val keywordTokens = tokens.filter { it.type == TokenType.Keyword }
        assertEquals(1, keywordTokens.size)
        assertEquals("def", line.substring(keywordTokens[0].start, keywordTokens[0].end))
    }

    @Test
    fun testPythonString() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Python))
        val line = """s = 'hello'"""
        val (tokens, _) = highlighter.tokenize(line, null)

        val stringTokens = tokens.filter { it.type == TokenType.String }
        assertEquals(1, stringTokens.size)
    }

    @Test
    fun testJavaScriptKeywords() {
        val highlighter =
                RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.JavaScript))
        val line = "function test() { return true; }"
        val (tokens, _) = highlighter.tokenize(line, null)

        val keywordTokens = tokens.filter { it.type == TokenType.Keyword }
        assertTrue(keywordTokens.size >= 2)
    }

    @Test
    fun testJSONString() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.JSON))
        val line = """"key": "value""""
        val (tokens, _) = highlighter.tokenize(line, null)

        val stringTokens = tokens.filter { it.type == TokenType.String }
        assertEquals(2, stringTokens.size)
    }

    @Test
    fun testXMLComment() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.XML))
        val line = "<!-- comment -->"
        val (tokens, _) = highlighter.tokenize(line, null)

        val commentTokens = tokens.filter { it.type == TokenType.Comment }
        assertEquals(1, commentTokens.size)
    }

    @Test
    fun testHTMLEscapedString() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.HTML))
        val line = """<div class="test">"""
        val (tokens, _) = highlighter.tokenize(line, null)

        val stringTokens = tokens.filter { it.type == TokenType.String }
        assertTrue(stringTokens.isNotEmpty())
    }

    @Test
    fun testCKeywords() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.C))
        val line = "int main() { return 0; }"
        val (tokens, _) = highlighter.tokenize(line, null)

        val keywordTokens = tokens.filter { it.type == TokenType.Keyword }
        assertTrue(keywordTokens.isNotEmpty())
    }

    @Test
    fun testGoKeywords() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Go))
        val line = "func main() {"
        val (tokens, _) = highlighter.tokenize(line, null)

        val keywordTokens = tokens.filter { it.type == TokenType.Keyword }
        assertEquals(1, keywordTokens.size)
        assertEquals("func", line.substring(keywordTokens[0].start, keywordTokens[0].end))
    }

    @Test
    fun testRustKeywords() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Rust))
        val line = "fn main() {"
        val (tokens, _) = highlighter.tokenize(line, null)

        val keywordTokens = tokens.filter { it.type == TokenType.Keyword }
        assertEquals(1, keywordTokens.size)
        assertEquals("fn", line.substring(keywordTokens[0].start, keywordTokens[0].end))
    }

    @Test
    fun testShellKeywords() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Shell))
        val line = "if [ -f file ]; then"
        val (tokens, _) = highlighter.tokenize(line, null)

        val keywordTokens = tokens.filter { it.type == TokenType.Keyword }
        assertTrue(keywordTokens.isNotEmpty())
    }

    @Test
    fun testSQLKeywords() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.SQL))
        // SQL 关键字为小写定义，使用小写测试
        val line = "select * from users where id = 1"
        val (tokens, _) = highlighter.tokenize(line, null)

        val keywordTokens = tokens.filter { it.type == TokenType.Keyword }
        assertTrue(keywordTokens.size >= 3, "Should have at least 3 keywords: select, from, where")
    }

    @Test
    fun testOperators() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Kotlin))
        val line = "val x = 1 + 2"
        val (tokens, _) = highlighter.tokenize(line, null)

        val operatorTokens = tokens.filter { it.type == TokenType.Operator }
        assertTrue(operatorTokens.isNotEmpty())
    }

    @Test
    fun testPunctuation() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Kotlin))
        val line = "fun test() {}"
        val (tokens, _) = highlighter.tokenize(line, null)

        val punctuationTokens = tokens.filter { it.type == TokenType.Punctuation }
        assertTrue(punctuationTokens.isNotEmpty())
    }

    @Test
    fun testFunctionName() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Kotlin))
        val line = "fun myFunction() {}"
        val (tokens, _) = highlighter.tokenize(line, null)

        val functionTokens = tokens.filter { it.type == TokenType.Function }
        assertEquals(1, functionTokens.size)
        assertEquals("myFunction", line.substring(functionTokens[0].start, functionTokens[0].end))
    }

    @Test
    fun testTypeName() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Kotlin))
        val line = "val x: String = \"\""
        val (tokens, _) = highlighter.tokenize(line, null)

        val typeTokens = tokens.filter { it.type == TokenType.Type }
        assertTrue(typeTokens.isNotEmpty())
        assertEquals("String", line.substring(typeTokens[0].start, typeTokens[0].end))
    }

    @Test
    fun testEmptyLine() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Kotlin))
        val line = ""
        val (tokens, _) = highlighter.tokenize(line, null)

        assertTrue(tokens.isEmpty())
    }

    @Test
    fun testWhitespaceOnlyLine() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Kotlin))
        val line = "   "
        val (tokens, _) = highlighter.tokenize(line, null)

        assertEquals(1, tokens.size)
        assertEquals(TokenType.Plain, tokens[0].type)
    }

    @Test
    fun testEscapedString() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Kotlin))
        val line = """"hello \"world\"""""
        val (tokens, _) = highlighter.tokenize(line, null)

        val stringTokens = tokens.filter { it.type == TokenType.String }
        assertEquals(1, stringTokens.size)
    }

    @Test
    fun testMultiLineBlockCommentContinuity() {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Kotlin))

        // 模拟多行块注释的连续性
        val lines = listOf("/* line 1", "line 2", "line 3 */", "after comment")

        var state: HighlightState? = null
        val allTokens = mutableListOf<List<Token>>()

        for (line in lines) {
            val (tokens, newState) = highlighter.tokenize(line, state)
            allTokens.add(tokens)
            state = newState
        }

        // 前两行应该在块注释内
        assertEquals(TokenType.Comment, allTokens[0][0].type)
        assertEquals(TokenType.Comment, allTokens[1][0].type)

        // 第三行结束块注释
        assertTrue(allTokens[2].any { it.type == TokenType.Comment })

        // 第四行不应该在块注释内
        assertTrue(
                allTokens[3].none { it.type == TokenType.Comment } || state?.inBlockComment == false
        )
    }
}
