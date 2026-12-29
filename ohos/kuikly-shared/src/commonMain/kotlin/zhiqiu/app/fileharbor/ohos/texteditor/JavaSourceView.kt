package zhiqiu.app.fileharbor.ohos.texteditor

import com.tencent.kuikly.compose.ui.text.AnnotatedString
import com.tencent.kuikly.compose.ui.text.SpanStyle
import com.tencent.kuikly.compose.ui.text.buildAnnotatedString
import com.tencent.kuikly.compose.ui.text.withStyle
import zhiqiu.codeeditor.render.EditorTheme
import zhiqiu.codeeditor.render.tokenToColor
import com.tencent.kuikly.compose.foundation.background
import zhiqiu.app.fileharbor.ohos.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.tencent.kuikly.compose.foundation.layout.*
import com.tencent.kuikly.compose.foundation.lazy.LazyColumn
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.unit.dp
import zhiqiu.app.fileharbor.ohos.OhosTheme
import zhiqiu.codeeditor.EditorLanguage
import zhiqiu.codeeditor.highlight.*

private class JavaLines(content: String) {
    val lines = content.lines()
    private val lexer = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Java))
    private val starts = mutableListOf(lexer.initial())

    // Retain lexical state across block comments, including after a scroll jump.
    fun render(index: Int, theme: EditorTheme): AnnotatedString {
        while (starts.size <= index) {
            starts.add(lexer.tokenize(lines[starts.lastIndex], starts.last()).second)
        }
        val line = lines[index]
        val (tokens, next) = lexer.tokenize(line, starts[index])
        if (starts.size == index + 1) starts.add(next)
        return buildAnnotatedString {
            var offset = 0
            for (token in tokens) {
                if (offset < token.start) append(line, offset, token.start)
                val tint = tokenToColor(token, theme)
                withStyle(SpanStyle(color = tint)) { append(line, token.start, token.end) }
                offset = token.end
            }
            if (offset < line.length) append(line, offset, line.length)
        }
    }
}

@Composable
internal fun JavaSourceView(content: String, modifier: Modifier) {
    val document = remember(content) { JavaLines(content) }
    val theme = if (OhosTheme.colors.isDark) EditorTheme.Dark else EditorTheme.Light
    LazyColumn(modifier.background(theme.background)) {
        items(document.lines.size) { index ->
            Row(Modifier.fillMaxWidth()) {
                Text((index + 1).toString().padStart(document.lines.size.toString().length),
                    color = theme.lineNumber, modifier = Modifier.padding(horizontal = 8.dp))
                Text(remember(document, index, theme) { document.render(index, theme) },
                    color = theme.foreground, modifier = Modifier.weight(1f))
            }
        }
    }
}
