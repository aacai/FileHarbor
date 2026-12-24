package zhiqiu.dbviewer

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.input.*
import zhiqiu.applewidgets.kmp.oink.basic.*
import zhiqiu.applewidgets.kmp.oink.form.OinkTextField
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics as M

// Presentation only. Statement boundaries and execution rules live in workbench-core.
private val tokens = Regex("""--[^\n]*|/\*[\s\S]*?\*/|'[^']*'|"[^"]*"|\b\d+(?:\.\d+)?\b|\b(?:select|distinct|as|from|where|and|or|not|like|in|is|null|true|false|left|right|inner|outer|join|on|case|when|then|else|end|group|order|by|having|asc|desc|limit|offset|union|all|count|avg|sum|min|max)\b""", RegexOption.IGNORE_CASE)

@Composable
internal fun ColumnScope.SqlEditor(tab: SqlTab, focus: FocusRequester) = with(tab) {
    val palette = colors
    val highlight = range
    val tint = if (failed) palette.dangerSoft else palette.accentSoft
    val transform = remember(palette, highlight, tint) {
        VisualTransformation { text ->
            TransformedText(buildAnnotatedString {
                append(text)
                if (text.length <= 100_000) for (match in tokens.findAll(text.text)) {
                    val color = when (match.value.first()) {
                        '-', '/' -> palette.text3
                        '\'', '"' -> palette.successText
                        in '0'..'9' -> palette.warningText
                        else -> palette.accentText
                    }
                    addStyle(SpanStyle(color = color), match.range.first, match.range.last + 1)
                }
                if (highlight != null && highlight.end <= text.length)
                    addStyle(SpanStyle(background = tint), highlight.start, highlight.end)
            }, OffsetMapping.Identity)
        }
    }
    val search = remember { FocusRequester() }
    if (finding) {
        LaunchedEffect(findRequest) { search.requestFocus() }
        Row(Modifier.fillMaxWidth().padding(M.Space1), verticalAlignment = Alignment.CenterVertically) {
            OinkTextField(needle, { needle = it; missed = false }, Modifier.weight(1f).focusRequester(search)
                .onPreviewKeyEvent {
                    if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (it.key) {
                        Key.Enter -> find(it.isShiftPressed)
                        Key.Escape -> { finding = false; focus.requestFocus() }
                        else -> return@onPreviewKeyEvent false
                    }
                    true
                }, placeholder = "查找 SQL")
            Action("上一处", icons.KeyboardArrowUp, needle.isNotEmpty()) { find(true) }
            Action("下一处", icons.KeyboardArrowDown, needle.isNotEmpty()) { find(false) }
            Action("关闭查找", icons.Close) { finding = false; focus.requestFocus() }
        }
        if (missed) OinkText("未找到匹配项", style = styles.caption, color = palette.warningText)
    }
    var focused by remember { mutableStateOf(false) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val measure = rememberTextMeasurer()
    val style = styles.mono.copy(color = palette.text3)
    val starts = remember(value.text) {
        buildList {
            add(0)
            value.text.forEachIndexed { i, c -> if (c == '\n') add(i + 1) }
        }
    }
    val gutter = measure.measure(starts.size.toString(), style).size.width
    LaunchedEffect(selectionRequest, layout) {
        val lines = layout ?: return@LaunchedEffect
        if (selectionRequest == 0 || lines.layoutInput.text.text != value.text) return@LaunchedEffect
        val y = lines.getCursorRect(value.selection.start).top.toInt()
        scroll.scrollTo(y)
        selectionRequest = 0
    }
    BasicTextField(value, {
        // Desktop collapses the selection on blur, including when switching tabs.
        if (!focused && it.text == value.text && it.selection.collapsed && !value.selection.collapsed &&
            it.selection.start in listOf(value.selection.start, value.selection.end)) return@BasicTextField
        if (value.text != it.text) { range = null; errorOffset = null; fileStatus = null; missed = false }
        value = it
    }, Modifier.weight(1f).fillMaxWidth().focusRequester(focus).onFocusChanged { focused = it.isFocused }
        .verticalScroll(scroll).padding(M.Space3)
        .padding(start = with(androidx.compose.ui.platform.LocalDensity.current) { gutter.toDp() } + M.Space3)
        .drawBehind {
            val lines = layout ?: return@drawBehind
            if (lines.layoutInput.text.text != value.text) return@drawBehind
            val top = lines.getLineForVerticalPosition(scroll.value.toFloat())
            val bottom = lines.getLineForVerticalPosition((scroll.value + scroll.viewportSize).toFloat())
            for (line in top..bottom) {
                val index = starts.binarySearch(lines.getLineStart(line))
                if (index < 0) continue
                val number = measure.measure((index + 1).toString(), style)
                drawText(number, topLeft = Offset(-M.Space3.toPx() - number.size.width, lines.getLineTop(line)))
            }
        }, textStyle = styles.mono.copy(color = palette.text), cursorBrush = SolidColor(palette.accentText),
        onTextLayout = { layout = it }, visualTransformation = transform)
}
