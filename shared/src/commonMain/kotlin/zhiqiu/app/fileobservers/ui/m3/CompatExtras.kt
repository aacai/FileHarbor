package zhiqiu.app.fileobservers.ui.m3

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import com.mikepenz.markdown.compose.Markdown as CoreMarkdown
import com.mikepenz.markdown.model.DefaultMarkdownColors
import com.mikepenz.markdown.model.DefaultMarkdownTypography

/** 菜单项配色，由 [MenuDefaults.itemColors] 构造。 */
data class MenuItemColors(
    val textColor: Color = Color.Unspecified,
    val leadingIconColor: Color = Color.Unspecified,
    val trailingIconColor: Color = Color.Unspecified,
    val disabledTextColor: Color = Color.Unspecified,
    val disabledLeadingIconColor: Color = Color.Unspecified,
    val disabledTrailingIconColor: Color = Color.Unspecified,
)

object MenuDefaults {
    val DropdownMenuItemContentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp)

    @Composable
    fun itemColors(
        textColor: Color = MaterialTheme.colorScheme.onSurface,
        leadingIconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        trailingIconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledTextColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        disabledLeadingIconColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        disabledTrailingIconColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
    ) = MenuItemColors(
        textColor = textColor,
        leadingIconColor = leadingIconColor,
        trailingIconColor = trailingIconColor,
        disabledTextColor = disabledTextColor,
        disabledLeadingIconColor = disabledLeadingIconColor,
        disabledTrailingIconColor = disabledTrailingIconColor,
    )
}

/** 下拉菜单：自绘 Popup 容器，避免 Material 主题依赖。 */
@Composable
fun DropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!expanded) return
    Popup(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = modifier,
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(content = content)
        }
    }
}

enum class ExposedDropdownMenuAnchorType {
    PrimaryEditable,
    PrimaryNotEditable,
    SecondaryEditable,
    SecondaryNotEditable,
}

fun Modifier.menuAnchor(
    type: ExposedDropdownMenuAnchorType = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
    enabled: Boolean = true,
): Modifier = this

@Composable
fun ExposedDropdownMenuBox(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier) {
        content()
    }
}

@Composable
fun ExposedDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) = DropdownMenu(expanded, onDismissRequest, modifier, content)

object ExposedDropdownMenuDefaults {
    @Composable
    fun TrailingIcon(expanded: Boolean) {
        Text(if (expanded) "▲" else "▼", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun rememberModalBottomSheetState(skipPartiallyExpanded: Boolean = false): Any = remember { Any() }

@Composable
fun ModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: Any = rememberModalBottomSheetState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun PrimaryScrollableTabRow(
    selectedTabIndex: Int,
    modifier: Modifier = Modifier,
    edgePadding: Dp = 0.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    divider: @Composable () -> Unit = {},
    tabs: @Composable () -> Unit,
) {
    Column(modifier = modifier.background(containerColor)) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(start = edgePadding, end = edgePadding)) {
            tabs()
        }
        divider()
    }
}

@Composable
fun Tab(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    selectedContentColor: Color = MaterialTheme.colorScheme.primary,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CompositionLocalProvider(LocalContentColor provides if (selected) selectedContentColor else unselectedContentColor) {
            icon?.invoke()
            text?.invoke()
        }
    }
}

object SegmentedButtonDefaults {
    fun itemShape(index: Int, count: Int): Shape {
        val radius = 8.dp
        return when {
            count <= 1 -> RoundedCornerShape(radius)
            index == 0 -> RoundedCornerShape(topStart = radius, bottomStart = radius)
            index == count - 1 -> RoundedCornerShape(topEnd = radius, bottomEnd = radius)
            else -> RoundedCornerShape(0.dp)
        }
    }
}

@Composable
fun SingleChoiceSegmentedButtonRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(modifier = modifier, content = content)
}

@Composable
fun SegmentedButton(
    selected: Boolean,
    onClick: () -> Unit,
    shape: Shape,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val colors = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainer to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        shape = shape,
        color = colors.first,
        contentColor = colors.second,
        onClick = onClick,
        enabled = enabled,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon?.invoke()
            label()
        }
    }
}

@Composable
fun ElevatedCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    content: @Composable ColumnScope.() -> Unit,
) = Card(modifier = modifier, shape = shape, colors = colors, elevation = elevation, content = content)

@Composable
fun AssistChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        onClick = onClick,
        enabled = enabled,
    ) {
        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            leadingIcon?.invoke()
            label()
        }
    }
}

@Composable
fun Badge(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.error,
    contentColor: Color = MaterialTheme.colorScheme.onError,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Box(modifier = Modifier.padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
fun BadgedBox(
    badge: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier.wrapContentSize()) {
        content()
        Box(modifier = Modifier.align(Alignment.TopEnd)) { badge() }
    }
}

/** 非 Material 版 Markdown：使用 renderer core 的 Default 模型 + Oink 色板/字体。 */
data class MarkdownTypographyShim(
    val h1: TextStyle,
    val h2: TextStyle,
    val h3: TextStyle,
    val text: TextStyle,
    val code: TextStyle,
    val paragraph: TextStyle,
    val quote: TextStyle,
)

@Composable
fun markdownTypography(
    h1: TextStyle,
    h2: TextStyle,
    h3: TextStyle,
    text: TextStyle,
    code: TextStyle,
    paragraph: TextStyle,
    quote: TextStyle,
): MarkdownTypographyShim = MarkdownTypographyShim(h1, h2, h3, text, code, paragraph, quote)

@Composable
fun Markdown(
    content: String,
    typography: MarkdownTypographyShim,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    val colors = MaterialTheme.colorScheme
    CoreMarkdown(
        content = content,
        modifier = modifier,
        colors = DefaultMarkdownColors(
            text = colors.onSurface,
            codeBackground = colors.surfaceVariant,
            inlineCodeBackground = colors.surfaceVariant,
            dividerColor = colors.outlineVariant,
            tableBackground = colors.surface,
        ),
        typography = DefaultMarkdownTypography(
            h1 = typography.h1,
            h2 = typography.h2,
            h3 = typography.h3,
            h4 = typography.h3,
            h5 = typography.h3,
            h6 = typography.h3,
            text = typography.text,
            code = typography.code,
            inlineCode = typography.code,
            quote = typography.quote,
            paragraph = typography.paragraph,
            ordered = typography.paragraph,
            bullet = typography.paragraph,
            list = typography.paragraph,
            textLink = TextLinkStyles(style = SpanStyle(color = colors.primary)),
            table = typography.text,
        ),
    )
}
