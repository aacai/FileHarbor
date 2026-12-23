package zhiqiu.app.fileharbor.ui.m3

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.applewidgets.kmp.oink.theme.OinkRadii
import zhiqiu.applewidgets.kmp.oink.theme.OinkShape
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.applewidgets.kmp.theme.LocalContentColor

@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    style: TextStyle = OinkTheme.textStyles.body,
) {
    val resolved = if (color == Color.Unspecified) LocalContentColor.current else color
    val merged = style.merge(
        TextStyle(
            color = resolved,
            fontSize = fontSize,
            fontWeight = fontWeight,
            fontFamily = fontFamily,
            lineHeight = lineHeight,
            letterSpacing = letterSpacing,
            textAlign = textAlign ?: TextAlign.Unspecified,
        ),
    )
    BasicText(
        text = text,
        modifier = modifier,
        style = merged.copy(color = LocalContentColor.current),
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines
    )
}

@Composable
fun Text(
    text: androidx.compose.ui.text.AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = OinkTheme.textStyles.body,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    fontFamily: FontFamily? = null,
    fontSize: TextUnit = TextUnit.Unspecified,
    lineHeight: TextUnit = TextUnit.Unspecified,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null,
) {
    val resolved = if (color == Color.Unspecified) LocalContentColor.current else color
    BasicText(
        text = text,
        modifier = modifier,
        style = style.merge(
            TextStyle(
                color = resolved,
                fontFamily = fontFamily,
                fontSize = fontSize,
                lineHeight = lineHeight,
                letterSpacing = letterSpacing,
                textAlign = textAlign ?: TextAlign.Unspecified,
            ),
        ),
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
    )
}

@Composable
fun Surface(
    modifier: Modifier = Modifier,
    shape: Shape = OinkShape(OinkRadii.r3),
    color: Color = OinkTheme.colors.surface,
    contentColor: Color = OinkTheme.colors.text,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: androidx.compose.foundation.BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val m = modifier
        .clip(shape)
        .background(color)
        .then(if (border != null) Modifier.border(border, shape) else Modifier)
        .then(
            if (onClick != null) {
                Modifier.clickable(enabled = enabled, onClick = onClick)
            } else {
                Modifier
            },
        )
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Box(modifier = m, content = { content() })
    }
}

@Composable
fun Card(
    modifier: Modifier = Modifier,
    shape: Shape = OinkShape(OinkRadii.r3),
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = colors.containerColor,
        contentColor = colors.contentColor,
    ) {
        Column(content = content)
    }
}

data class CardColors(val containerColor: Color, val contentColor: Color)
data class CardElevation(val defaultElevation: Dp = 0.dp)

object CardDefaults {
    @Composable
    fun cardColors(
        containerColor: Color = OinkTheme.colors.card,
        contentColor: Color = OinkTheme.colors.text,
    ) = CardColors(containerColor, contentColor)

    @Composable
    fun cardElevation(defaultElevation: Dp = 0.dp) = CardElevation(defaultElevation)

    @Composable
    fun elevatedCardElevation(defaultElevation: Dp = 0.dp) = CardElevation(defaultElevation)
}

@Composable
fun HorizontalDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = OinkMetrics.Hairline,
    color: Color = OinkTheme.colors.line,
) {
    Box(modifier.fillMaxWidth().height(thickness).background(color))
}

@Composable
fun VerticalDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = OinkMetrics.Hairline,
    color: Color = OinkTheme.colors.line,
) {
    Box(modifier.fillMaxHeight().width(thickness).background(color))
}

@Composable
fun CircularProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = OinkTheme.colors.accent,
    strokeWidth: Dp = 3.dp,
) {
    val transition = rememberInfiniteTransition(label = "progress")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900)),
        label = "angle",
    )
    Canvas(modifier = modifier.size(40.dp).rotate(angle)) {
        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 270f,
            useCenter = false,
            style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round),
        )
    }
}

@Composable
fun CircularProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = OinkTheme.colors.accent,
    strokeWidth: Dp = 3.dp,
    trackColor: Color = OinkTheme.colors.well2,
) {
    val p = progress().coerceIn(0f, 1f)
    Canvas(modifier = modifier.size(40.dp)) {
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round),
        )
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * p,
            useCenter = false,
            style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round),
        )
    }
}

@Composable
fun LinearProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = OinkTheme.colors.accent,
    trackColor: Color = OinkTheme.colors.well2,
) {
    val transition = rememberInfiniteTransition(label = "linear")
    val offset by transition.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(tween(1400)),
        label = "offset",
    )
    LinearProgressTrack(modifier, offset.coerceIn(0f, 1f), 0.35f, color, trackColor)
}

@Composable
fun LinearProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = OinkTheme.colors.accent,
    trackColor: Color = OinkTheme.colors.well2,
) {
    LinearProgressTrack(modifier, 0f, progress().coerceIn(0f, 1f), color, trackColor)
}

@Composable
private fun LinearProgressTrack(
    modifier: Modifier,
    offset: Float,
    fraction: Float,
    color: Color,
    trackColor: Color,
) {
    Canvas(modifier = modifier.fillMaxWidth().height(4.dp)) {
        drawRect(color = trackColor)
        val start = size.width * offset
        val width = size.width * fraction
        drawRect(color = color, topLeft = androidx.compose.ui.geometry.Offset(start, 0f), size = androidx.compose.ui.geometry.Size(width, size.height))
    }
}

@Composable
fun IconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    shape: Shape = CircleShape,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides if (enabled) colors.contentColor else colors.disabledContentColor) {
        Box(
            modifier = modifier
                .size(40.dp)
                .clip(shape)
                .background(if (enabled) colors.containerColor else colors.disabledContainerColor)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
            content = { content() },
        )
    }
}

@Composable
fun FilledIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.filledIconButtonColors(),
    shape: Shape = CircleShape,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides colors.contentColor) {
        Box(
            modifier = modifier
                .size(40.dp)
                .clip(shape)
                .background(if (enabled) colors.containerColor else colors.disabledContainerColor)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
            content = { content() },
        )
    }
}

@Composable
fun FilledTonalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    FilledIconButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = IconButtonDefaults.filledTonalIconButtonColors(),
        content = content,
    )
}

data class IconButtonColors(
    val containerColor: Color = Color.Transparent,
    val contentColor: Color,
    val disabledContainerColor: Color = Color.Transparent,
    val disabledContentColor: Color,
)

object IconButtonDefaults {
    @Composable
    fun iconButtonColors(
        containerColor: Color = Color.Transparent,
        contentColor: Color = OinkTheme.colors.text2,
        disabledContainerColor: Color = Color.Transparent,
        disabledContentColor: Color = OinkTheme.colors.text3,
    ) = IconButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    @Composable
    fun filledIconButtonColors(
        containerColor: Color = OinkTheme.colors.accentFill,
        contentColor: Color = OinkTheme.colors.onAccent,
        disabledContainerColor: Color = OinkTheme.colors.fill,
        disabledContentColor: Color = OinkTheme.colors.text3,
    ) = IconButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

    @Composable
    fun filledTonalIconButtonColors(
        containerColor: Color = OinkTheme.colors.fill,
        contentColor: Color = OinkTheme.colors.text,
    ) = IconButtonColors(
        containerColor = containerColor,
        contentColor = contentColor,
        disabledContainerColor = OinkTheme.colors.fill,
        disabledContentColor = OinkTheme.colors.text3,
    )
}

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    shape: Shape = OinkShape(OinkRadii.r1),
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit,
) {
    M3Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        contentPadding = contentPadding,
        containerColor = colors.containerColor,
        contentColor = colors.contentColor,
        disabledContainerColor = colors.disabledContainerColor,
        disabledContentColor = colors.disabledContentColor,
        borderColor = Color.Transparent,
        content = content,
    )
}

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    content: @Composable RowScope.() -> Unit,
) {
    M3Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        containerColor = colors.containerColor,
        contentColor = colors.contentColor,
        disabledContainerColor = colors.disabledContainerColor,
        disabledContentColor = colors.disabledContentColor,
        borderColor = Color.Transparent,
        content = content,
    )
}

@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    M3Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = OinkShape(OinkRadii.r1),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        containerColor = Color.Transparent,
        contentColor = OinkTheme.colors.text,
        disabledContainerColor = Color.Transparent,
        disabledContentColor = OinkTheme.colors.text2,
        borderColor = OinkTheme.colors.line2,
        content = content,
    )
}

@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = OinkShape(OinkRadii.r1),
    content: @Composable RowScope.() -> Unit,
) {
    M3Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        containerColor = OinkTheme.colors.fill,
        contentColor = OinkTheme.colors.text,
        disabledContainerColor = OinkTheme.colors.fill,
        disabledContentColor = OinkTheme.colors.text2,
        borderColor = Color.Transparent,
        content = content,
    )
}

@Composable
private fun M3Button(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    shape: Shape,
    contentPadding: PaddingValues,
    containerColor: Color,
    contentColor: Color,
    disabledContainerColor: Color,
    disabledContentColor: Color,
    borderColor: Color,
    content: @Composable RowScope.() -> Unit,
) {
    val bg = if (enabled) containerColor else disabledContainerColor
    val fg = if (enabled) contentColor else disabledContentColor
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val actualBg = if (enabled && hovered && bg != Color.Transparent) bg.copy(alpha = 0.85f) else bg
    CompositionLocalProvider(LocalContentColor provides fg) {
        Row(
            modifier = modifier
                .clip(shape)
                .background(actualBg)
                .then(if (borderColor != Color.Transparent) Modifier.border(OinkMetrics.Hairline, borderColor, shape) else Modifier)
                .hoverable(interaction)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content,
        )
    }
}

data class ButtonColors(
    val containerColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
    val disabledContainerColor: Color = Color.Unspecified,
    val disabledContentColor: Color = Color.Unspecified,
)

object ButtonDefaults {
    @Composable
    fun buttonColors(
        containerColor: Color = OinkTheme.colors.accent,
        contentColor: Color = OinkTheme.colors.onAccent,
    ) = ButtonColors(containerColor, contentColor)

    @Composable
    fun textButtonColors(
        contentColor: Color = OinkTheme.colors.accent,
    ) = ButtonColors(contentColor = contentColor)
}

@Composable
fun Checkbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val active = enabled && onCheckedChange != null
    val color = if (checked) OinkTheme.colors.accent else OinkTheme.colors.line2
    Box(
        modifier = modifier
            .size(20.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active && checked) color else Color.Transparent)
            .border(OinkMetrics.ControlStroke, color, RoundedCornerShape(4.dp))
            .clickable(enabled = active) { onCheckedChange?.invoke(!checked) },
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            val checkColor = OinkTheme.colors.onAccent
            Canvas(modifier = Modifier.size(12.dp)) {
                drawLine(
                    color = checkColor,
                    start = androidx.compose.ui.geometry.Offset(1f, size.height * 0.5f),
                    end = androidx.compose.ui.geometry.Offset(size.width * 0.42f, size.height - 1f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = checkColor,
                    start = androidx.compose.ui.geometry.Offset(size.width * 0.42f, size.height - 1f),
                    end = androidx.compose.ui.geometry.Offset(size.width - 1f, 1f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
fun RadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val active = enabled && onClick != null
    val color = if (selected) OinkTheme.colors.accent else OinkTheme.colors.line2
    Box(
        modifier = modifier
            .size(20.dp)
            .clip(CircleShape)
            .border(OinkMetrics.ControlStroke, color, CircleShape)
            .clickable(enabled = active) { onClick?.invoke() },
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        }
    }
}

@Composable
fun OutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = OinkTheme.textStyles.body,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    placeholderText: String? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: Shape = OinkShape(OinkRadii.r1),
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    cursorColor: Color = OinkTheme.colors.accent,
    contentPadding: PaddingValues? = null,
    colors: OutlinedTextFieldColors = OutlinedTextFieldDefaults.colors(),
) {
    Column(modifier = modifier) {
        if (label != null) {
            Box(Modifier.padding(bottom = OinkMetrics.Space1)) { label() }
        }
        val borderColor = if (isError) OinkTheme.colors.danger else OinkTheme.colors.line2
        val pad = contentPadding ?: PaddingValues(horizontal = 12.dp, vertical = 10.dp)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            readOnly = readOnly,
            textStyle = textStyle.copy(color = OinkTheme.colors.text),
            singleLine = singleLine,
            maxLines = maxLines,
            minLines = minLines,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            cursorBrush = SolidColor(cursorColor),
            decorationBox = { inner ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(OinkTheme.colors.surface)
                        .border(OinkMetrics.Hairline, borderColor, shape)
                        .padding(pad),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (leadingIcon != null) {
                        Box(Modifier.padding(end = 8.dp)) { leadingIcon() }
                    }
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) {
                            if (placeholderText != null) {
                                BasicText(placeholderText, style = textStyle.copy(color = OinkTheme.colors.text2))
                            } else {
                                placeholder?.invoke()
                            }
                        }
                        inner()
                    }
                    if (trailingIcon != null) {
                        Box(Modifier.padding(start = 8.dp)) { trailingIcon() }
                    }
                }
            },
        )
        if (supportingText != null) Box(Modifier.padding(top = OinkMetrics.Space1)) { supportingText() }
    }
}

@Composable
fun OutlinedTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = OinkTheme.textStyles.body,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    placeholderText: String? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: Shape = OinkShape(OinkRadii.r1),
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    cursorColor: Color = OinkTheme.colors.accent,
    contentPadding: PaddingValues? = null,
    colors: OutlinedTextFieldColors = OutlinedTextFieldDefaults.colors(),
) {
    OutlinedTextField(
        value = value.text,
        onValueChange = { onValueChange(value.copy(text = it)) },
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        supportingText = supportingText,
        isError = isError,
        visualTransformation = visualTransformation,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        shape = shape,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        cursorColor = cursorColor,
        contentPadding = contentPadding,
        colors = colors,
    )
}

@Composable
fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = OinkTheme.textStyles.body,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: Shape = OinkShape(OinkRadii.r1),
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    cursorColor: Color = OinkTheme.colors.accent,
    contentPadding: PaddingValues? = null,
    colors: OutlinedTextFieldColors = OutlinedTextFieldDefaults.colors(),
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        supportingText = supportingText,
        isError = isError,
        visualTransformation = visualTransformation,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        shape = shape,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        cursorColor = cursorColor,
        contentPadding = contentPadding,
        colors = colors,
    )
}

@Composable
fun TextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = OinkTheme.textStyles.body,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    placeholderText: String? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: Shape = OinkShape(OinkRadii.r1),
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    cursorColor: Color = OinkTheme.colors.accent,
    contentPadding: PaddingValues? = null,
    colors: OutlinedTextFieldColors = OutlinedTextFieldDefaults.colors(),
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        label = label,
        placeholder = placeholder,
        placeholderText = placeholderText,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        supportingText = supportingText,
        isError = isError,
        visualTransformation = visualTransformation,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        shape = shape,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        cursorColor = cursorColor,
        contentPadding = contentPadding,
        colors = colors,
    )
}

data class OutlinedTextFieldColors(
    val focusedBorderColor: Color = Color.Unspecified,
    val unfocusedBorderColor: Color = Color.Unspecified,
    val errorBorderColor: Color = Color.Unspecified,
    val focusedContainerColor: Color = Color.Unspecified,
    val unfocusedContainerColor: Color = Color.Unspecified,
    val disabledContainerColor: Color = Color.Unspecified,
    val focusedTextColor: Color = Color.Unspecified,
    val unfocusedTextColor: Color = Color.Unspecified,
    val disabledTextColor: Color = Color.Unspecified,
    val cursorColor: Color = Color.Unspecified,
    val focusedLabelColor: Color = Color.Unspecified,
    val unfocusedLabelColor: Color = Color.Unspecified,
    val disabledLabelColor: Color = Color.Unspecified,
    val focusedIndicatorColor: Color = Color.Unspecified,
    val unfocusedIndicatorColor: Color = Color.Unspecified,
    val disabledIndicatorColor: Color = Color.Unspecified,
    val disabledBorderColor: Color = Color.Unspecified,
    val focusedPlaceholderColor: Color = Color.Unspecified,
    val unfocusedPlaceholderColor: Color = Color.Unspecified,
    val disabledPlaceholderColor: Color = Color.Unspecified,
    val focusedTrailingIconColor: Color = Color.Unspecified,
    val unfocusedTrailingIconColor: Color = Color.Unspecified,
    val disabledTrailingIconColor: Color = Color.Unspecified,
)

typealias TextFieldColors = OutlinedTextFieldColors

object OutlinedTextFieldDefaults {
    @Composable
    fun colors(
        focusedBorderColor: Color = OinkTheme.colors.accent,
        unfocusedBorderColor: Color = OinkTheme.colors.line2,
        errorBorderColor: Color = OinkTheme.colors.danger,
        focusedContainerColor: Color = OinkTheme.colors.surface,
        unfocusedContainerColor: Color = OinkTheme.colors.surface,
        disabledContainerColor: Color = OinkTheme.colors.surface,
        focusedTextColor: Color = OinkTheme.colors.text,
        unfocusedTextColor: Color = OinkTheme.colors.text,
        disabledTextColor: Color = OinkTheme.colors.text,
        cursorColor: Color = OinkTheme.colors.accent,
        focusedLabelColor: Color = OinkTheme.colors.accent,
        unfocusedLabelColor: Color = OinkTheme.colors.text2,
        disabledLabelColor: Color = OinkTheme.colors.text2,
        focusedIndicatorColor: Color = OinkTheme.colors.accent,
        unfocusedIndicatorColor: Color = OinkTheme.colors.line2,
        disabledIndicatorColor: Color = OinkTheme.colors.line2,
        disabledBorderColor: Color = OinkTheme.colors.line2,
        focusedPlaceholderColor: Color = OinkTheme.colors.text2,
        unfocusedPlaceholderColor: Color = OinkTheme.colors.text2,
        disabledPlaceholderColor: Color = OinkTheme.colors.text2,
        focusedTrailingIconColor: Color = OinkTheme.colors.text2,
        unfocusedTrailingIconColor: Color = OinkTheme.colors.text2,
        disabledTrailingIconColor: Color = OinkTheme.colors.text2,
    ) = OutlinedTextFieldColors(
        focusedBorderColor = focusedBorderColor,
        unfocusedBorderColor = unfocusedBorderColor,
        errorBorderColor = errorBorderColor,
        focusedContainerColor = focusedContainerColor,
        unfocusedContainerColor = unfocusedContainerColor,
        disabledContainerColor = disabledContainerColor,
        focusedTextColor = focusedTextColor,
        unfocusedTextColor = unfocusedTextColor,
        disabledTextColor = disabledTextColor,
        cursorColor = cursorColor,
        focusedLabelColor = focusedLabelColor,
        unfocusedLabelColor = unfocusedLabelColor,
        disabledLabelColor = disabledLabelColor,
        focusedIndicatorColor = focusedIndicatorColor,
        unfocusedIndicatorColor = unfocusedIndicatorColor,
        disabledIndicatorColor = disabledIndicatorColor,
        disabledBorderColor = disabledBorderColor,
        focusedPlaceholderColor = focusedPlaceholderColor,
        unfocusedPlaceholderColor = unfocusedPlaceholderColor,
        disabledPlaceholderColor = disabledPlaceholderColor,
        focusedTrailingIconColor = focusedTrailingIconColor,
        unfocusedTrailingIconColor = unfocusedTrailingIconColor,
        disabledTrailingIconColor = disabledTrailingIconColor,
    )
}

object TextFieldDefaults {
    @Composable
    fun colors(
        focusedContainerColor: Color = OinkTheme.colors.surface,
        unfocusedContainerColor: Color = OinkTheme.colors.surface,
        disabledContainerColor: Color = OinkTheme.colors.surface,
        focusedTextColor: Color = OinkTheme.colors.text,
        unfocusedTextColor: Color = OinkTheme.colors.text,
        disabledTextColor: Color = OinkTheme.colors.text,
        cursorColor: Color = OinkTheme.colors.accent,
        focusedIndicatorColor: Color = OinkTheme.colors.accent,
        unfocusedIndicatorColor: Color = OinkTheme.colors.line2,
        disabledIndicatorColor: Color = OinkTheme.colors.line2,
        focusedBorderColor: Color = OinkTheme.colors.accent,
        unfocusedBorderColor: Color = OinkTheme.colors.line2,
        errorBorderColor: Color = OinkTheme.colors.danger,
    ) = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = focusedContainerColor,
        unfocusedContainerColor = unfocusedContainerColor,
        disabledContainerColor = disabledContainerColor,
        focusedTextColor = focusedTextColor,
        unfocusedTextColor = unfocusedTextColor,
        disabledTextColor = disabledTextColor,
        cursorColor = cursorColor,
        focusedIndicatorColor = focusedIndicatorColor,
        unfocusedIndicatorColor = unfocusedIndicatorColor,
        disabledIndicatorColor = disabledIndicatorColor,
        focusedBorderColor = focusedBorderColor,
        unfocusedBorderColor = unfocusedBorderColor,
        errorBorderColor = errorBorderColor,
    )
}

@Composable
fun Scaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    containerColor: Color = OinkTheme.colors.bg,
    contentWindowInsets: Any? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    Column(modifier = modifier.fillMaxSize().background(containerColor)) {
        topBar()
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            content(PaddingValues(0.dp))
            Box(modifier = Modifier.fillMaxSize()) { floatingActionButton() }
        }
        bottomBar()
    }
}

@Composable
fun TopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(),
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(colors.containerColor)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.navigationIconContentColor) {
            Box(Modifier.padding(end = 4.dp)) { navigationIcon() }
        }
        Box(Modifier.weight(1f)) {
            CompositionLocalProvider(LocalContentColor provides colors.titleContentColor) {
                title()
            }
        }
        CompositionLocalProvider(LocalContentColor provides colors.actionIconContentColor) {
            Row(content = actions)
        }
    }
}

data class TopAppBarColors(
    val containerColor: Color,
    val titleContentColor: Color,
    val navigationIconContentColor: Color,
    val actionIconContentColor: Color,
)

object TopAppBarDefaults {
    @Composable
    fun topAppBarColors(
        containerColor: Color = OinkTheme.colors.surface,
        titleContentColor: Color = OinkTheme.colors.text,
        navigationIconContentColor: Color = OinkTheme.colors.text,
        actionIconContentColor: Color = OinkTheme.colors.text2,
    ) = TopAppBarColors(containerColor, titleContentColor, navigationIconContentColor, actionIconContentColor)
}

enum class DrawerValue { Closed, Open }

class DrawerState(initial: DrawerValue = DrawerValue.Closed) {
    var currentValue by mutableStateOf(initial)
        private set
    val isOpen: Boolean get() = currentValue == DrawerValue.Open
    val isClosed: Boolean get() = currentValue == DrawerValue.Closed
    suspend fun open() { currentValue = DrawerValue.Open }
    suspend fun close() { currentValue = DrawerValue.Closed }
}

@Composable
fun rememberDrawerState(initialValue: DrawerValue = DrawerValue.Closed): DrawerState =
    remember { DrawerState(initialValue) }

@Composable
fun ModalNavigationDrawer(
    drawerContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    drawerState: DrawerState = rememberDrawerState(),
    gesturesEnabled: Boolean = true,
    drawerShape: Shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
    drawerTonalElevation: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    Box(modifier.fillMaxSize()) {
        content()
        if (drawerState.isOpen) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(OinkTheme.colors.scrim.copy(alpha = 0.42f))
                    .clickable {
                        scope.launch { drawerState.close() }
                    },
            )
            // 圆角裁在外壳上；背景交给 ModalDrawerSheet，避免直角叠层露边
            Box(
                Modifier
                    .fillMaxHeight()
                    .widthIn(max = 320.dp)
                    .fillMaxWidth(0.82f)
                    .align(Alignment.CenterStart)
                    .clip(drawerShape)
                    .clickable(enabled = false, onClick = {}),
            ) {
                drawerContent()
            }
        }
    }
}

@Composable
fun ModalDrawerSheet(
    modifier: Modifier = Modifier,
    drawerContainerColor: Color = OinkTheme.colors.card,
    drawerShape: Shape = RoundedCornerShape(0.dp),
    drawerTonalElevation: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(drawerShape)
            .background(drawerContainerColor)
            .padding(vertical = 8.dp),
        content = content,
    )
}

@Composable
fun NavigationDrawerItem(
    label: @Composable () -> Unit,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (() -> Unit)? = null,
    colors: NavigationDrawerItemColors = NavigationDrawerItemDefaults.colors(),
    shape: Shape = RoundedCornerShape(28.dp),
) {
    val bg = if (selected) colors.selectedContainerColor else colors.unselectedContainerColor
    val textColor = if (selected) colors.selectedTextColor else colors.unselectedTextColor
    val iconColor = when {
        selected && colors.selectedIconColor != Color.Unspecified -> colors.selectedIconColor
        !selected && colors.unselectedIconColor != Color.Unspecified -> colors.unselectedIconColor
        else -> textColor
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 0.dp)
            .clip(shape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) {
            CompositionLocalProvider(LocalContentColor provides iconColor) {
                icon()
            }
        }
        CompositionLocalProvider(LocalContentColor provides textColor) {
            label()
        }
    }
}

data class NavigationDrawerItemColors(
    val selectedContainerColor: Color,
    val selectedTextColor: Color,
    val unselectedTextColor: Color,
    val unselectedContainerColor: Color = Color.Transparent,
    val selectedIconColor: Color = Color.Unspecified,
    val unselectedIconColor: Color = Color.Unspecified,
)

object NavigationDrawerItemDefaults {
    @Composable
    fun colors(
        selectedContainerColor: Color = OinkTheme.colors.fill,
        selectedTextColor: Color = OinkTheme.colors.text,
        unselectedTextColor: Color = OinkTheme.colors.text2,
        unselectedContainerColor: Color = Color.Transparent,
        selectedIconColor: Color = Color.Unspecified,
        unselectedIconColor: Color = Color.Unspecified,
    ) = NavigationDrawerItemColors(
        selectedContainerColor = selectedContainerColor,
        selectedTextColor = selectedTextColor,
        unselectedTextColor = unselectedTextColor,
        unselectedContainerColor = unselectedContainerColor,
        selectedIconColor = selectedIconColor,
        unselectedIconColor = unselectedIconColor,
    )
}

@Composable
fun PullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    state: Any? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    var drag by remember { mutableStateOf(0f) }
    val scope = rememberCoroutineScope()
    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(isRefreshing) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (drag > 120f && !isRefreshing) {
                            onRefresh()
                            scope.launch {
                                kotlinx.coroutines.delay(50)
                                drag = 0f
                            }
                        } else {
                            drag = 0f
                        }
                    },
                    onVerticalDrag = { change, amount ->
                        change.consume()
                        if (amount > 0 || drag > 0) {
                            drag = (drag + amount).coerceIn(0f, 180f)
                        }
                    },
                )
            },
    ) {
        if (isRefreshing || drag > 40f) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp))
        }
        Box(Modifier.fillMaxSize(), content = content)
    }
}

@Composable
fun rememberPullToRefreshState(): Any = remember { Any() }

@Composable
fun FilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    val bg = if (selected) OinkTheme.colors.fill else OinkTheme.colors.well
    val fg = if (selected) OinkTheme.colors.text else OinkTheme.colors.text2
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            leadingIcon?.invoke()
            label()
            trailingIcon?.invoke()
        }
    }
}

@Composable
fun Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = SliderDefaults.colors(),
) {
    val fraction = if (valueRange.endInclusive <= valueRange.start) 0f
    else ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    val thumb = colors.thumbColor
    val active = colors.activeTrackColor
    val inactive = colors.inactiveTrackColor
    Canvas(
        modifier = modifier
            .height(32.dp)
            .fillMaxWidth()
            .then(
                if (enabled) Modifier.pointerInput(valueRange) {
                    fun update(x: Float) {
                        val f = (x / size.width).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + f * (valueRange.endInclusive - valueRange.start))
                    }
                    detectTapGestures(onPress = { update(it.x) }, onTap = { update(it.x) })
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, _ -> update(change.position.x) },
                        onDragEnd = { onValueChangeFinished?.invoke() },
                    )
                } else Modifier,
            ),
    ) {
        val trackH = 4.dp.toPx()
        val cy = size.height / 2f
        drawLine(inactive, androidx.compose.ui.geometry.Offset(0f, cy), androidx.compose.ui.geometry.Offset(size.width, cy), trackH, StrokeCap.Round)
        val thumbX = (size.width * fraction).coerceIn(0f, size.width)
        drawLine(active, androidx.compose.ui.geometry.Offset(0f, cy), androidx.compose.ui.geometry.Offset(thumbX, cy), trackH, StrokeCap.Round)
        drawCircle(thumb, radius = 9.dp.toPx(), center = androidx.compose.ui.geometry.Offset(thumbX, cy))
    }
}

data class SliderColors(
    val thumbColor: Color = Color.Unspecified,
    val activeTrackColor: Color = Color.Unspecified,
    val inactiveTrackColor: Color = Color.Unspecified,
)

object SliderDefaults {
    @Composable
    fun colors(
        thumbColor: Color = OinkTheme.colors.accent,
        activeTrackColor: Color = OinkTheme.colors.accent,
        inactiveTrackColor: Color = OinkTheme.colors.well,
    ) = SliderColors(thumbColor, activeTrackColor, inactiveTrackColor)
}

/** 占位：去掉 ExperimentalMaterial3Api 注解后的空 annotation */
@Retention(AnnotationRetention.SOURCE)
annotation class ExperimentalMaterial3Api

object TooltipDefaults {
    @Composable
    fun rememberTooltipPositionProvider(): Any = remember { Any() }
}

@Composable fun rememberTooltipState(): Any = remember { Any() }
@Composable
fun TooltipBox(
    positionProvider: Any,
    tooltip: @Composable () -> Unit,
    state: Any,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    content()
}

@Composable
fun DropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    contentPadding: PaddingValues = MenuDefaults.DropdownMenuItemContentPadding,
    colors: MenuItemColors = MenuDefaults.itemColors(),
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.textColor) {
            leadingIcon?.invoke()
            Box(modifier = Modifier.weight(1f)) { text() }
            trailingIcon?.invoke()
        }
    }
}
