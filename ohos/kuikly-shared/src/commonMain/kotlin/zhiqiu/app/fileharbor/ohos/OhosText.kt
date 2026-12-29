package zhiqiu.app.fileharbor.ohos

import androidx.compose.runtime.Composable
import com.tencent.kuikly.compose.foundation.background
import com.tencent.kuikly.compose.foundation.layout.Box
import com.tencent.kuikly.compose.foundation.layout.fillMaxWidth
import com.tencent.kuikly.compose.foundation.layout.padding
import com.tencent.kuikly.compose.foundation.shape.RoundedCornerShape
import com.tencent.kuikly.compose.foundation.text.BasicText
import com.tencent.kuikly.compose.foundation.text.BasicTextField
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.graphics.Color
import com.tencent.kuikly.compose.ui.graphics.SolidColor
import com.tencent.kuikly.compose.ui.text.AnnotatedString
import com.tencent.kuikly.compose.ui.text.TextStyle
import com.tencent.kuikly.compose.ui.text.font.FontWeight
import com.tencent.kuikly.compose.ui.text.style.TextOverflow
import com.tencent.kuikly.compose.ui.unit.TextUnit
import com.tencent.kuikly.compose.ui.unit.dp
import com.tencent.kuikly.compose.ui.unit.sp

private val bodySize = 14.sp
private val inputShape = RoundedCornerShape(8.dp)
private val inputInset = 10.dp

@Composable
internal fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = OhosTheme.colors.text,
    fontSize: TextUnit = bodySize,
    fontWeight: FontWeight? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    BasicText(text, modifier, style = TextStyle(color = color, fontSize = fontSize, fontWeight = fontWeight),
        maxLines = maxLines, overflow = overflow)
}

@Composable
internal fun Text(text: AnnotatedString, color: Color, fontSize: TextUnit = bodySize, modifier: Modifier = Modifier) {
    BasicText(text, modifier, style = TextStyle(color = color, fontSize = fontSize))
}

@Composable
internal fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    textStyle: TextStyle = TextStyle(color = OhosTheme.colors.text, fontSize = bodySize),
    placeholder: (@Composable () -> Unit)? = null,
) {
    Box(modifier.background(OhosTheme.colors.well, inputShape).padding(inputInset)) {
        if (value.isEmpty()) placeholder?.invoke()
        BasicTextField(value = value, onValueChange = onValueChange, modifier = Modifier.fillMaxWidth(),
            textStyle = textStyle, cursorBrush = SolidColor(OhosTheme.colors.accent),
            singleLine = singleLine, maxLines = if (singleLine) 1 else maxLines)
    }
}
