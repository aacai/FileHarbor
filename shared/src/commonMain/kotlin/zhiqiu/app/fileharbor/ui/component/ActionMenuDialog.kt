package zhiqiu.app.fileharbor.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.close
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.ui.util.ResponsiveLayout
import zhiqiu.app.fileharbor.ui.util.rememberWindowSizeClass
import zhiqiu.applewidgets.kmp.basic.Button
import zhiqiu.applewidgets.kmp.basic.ButtonDefaults
import zhiqiu.applewidgets.kmp.basic.ButtonStyle
import zhiqiu.applewidgets.kmp.basic.Text
import zhiqiu.applewidgets.kmp.oink.basic.OinkIcon
import zhiqiu.applewidgets.kmp.oink.basic.OinkText
import zhiqiu.applewidgets.kmp.oink.basic.OinkToolbarAction
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.applewidgets.kmp.oink.theme.OinkRadii
import zhiqiu.applewidgets.kmp.oink.theme.OinkShape
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.applewidgets.kmp.theme.LocalContentColor

private object ActionMenuDialogDefaults {
    val MaxWidth = 520.dp
    val TwoColumnContentWidth = 264.dp
    val FileIconSize = OinkMetrics.Space10
    val ActionIconSize = OinkMetrics.Space4
}

@Composable
internal fun ActionMenuDialog(
    title: String,
    actions: List<ActionItem>,
    summary: String? = null,
    icon: ImageVector? = null,
    featuredTag: String? = null,
    maxColumns: Int = 2,
    onDismiss: () -> Unit,
) {
    val size = rememberWindowSizeClass()
    AnimatedDialog(
        visible = true,
        onDismiss = onDismiss,
        guardInitialPointerUp = true,
        widthFraction = ResponsiveLayout.dialogWidthFraction(size),
        maxWidth = ActionMenuDialogDefaults.MaxWidth,
    ) { enabled ->
        ActionMenuDialogContent(
            title = title,
            summary = summary,
            icon = icon,
            actions = actions,
            featuredTag = featuredTag,
            maxColumns = maxColumns,
            interactionEnabled = enabled,
            onDismiss = onDismiss,
        )
    }
}

@Composable
internal fun ActionMenuDialogContent(
    title: String,
    summary: String?,
    icon: ImageVector?,
    actions: List<ActionItem>,
    featuredTag: String?,
    interactionEnabled: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    maxColumns: Int = 2,
) {
    val colors = OinkTheme.colors
    val orderedActions = actions.sortedBy(ActionItem::destructive)
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val padding = ResponsiveLayout.dialogPadding(maxWidth, maxHeight)
        val availableWidth = (maxWidth - padding * 2) / LocalDensity.current.fontScale
        val columns = (availableWidth / (ActionMenuDialogDefaults.TwoColumnContentWidth / 2))
            .toInt().coerceIn(1, maxColumns.coerceAtLeast(1))
        AppDialogSurface(
            header = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(OinkMetrics.Space3),
                ) {
                    if (icon != null) {
                        Box(
                            modifier = Modifier.size(ActionMenuDialogDefaults.FileIconSize)
                                .background(colors.accentSoft, OinkShape(OinkRadii.r2)),
                            contentAlignment = Alignment.Center,
                        ) {
                            OinkIcon(icon, null, tint = colors.accentText)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        OinkText(
                            text = title,
                            style = OinkTheme.textStyles.label,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (summary != null) {
                            OinkText(text = summary, color = colors.text2, style = OinkTheme.textStyles.caption)
                        }
                    }
                    OinkToolbarAction(
                        onClick = onDismiss,
                        label = stringResource(Res.string.close),
                        icon = Icons.Default.Close,
                        enabled = interactionEnabled,
                        minSize = OinkMetrics.HeightMd,
                    )
                }
            },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(OinkMetrics.Space1),
            ) {
                orderedActions.chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(OinkMetrics.Space2)) {
                        row.forEach { action ->
                            ActionMenuItem(
                                action = action,
                                interactionEnabled = interactionEnabled,
                                modifier = Modifier.weight(1f),
                                featured = featuredTag != null && action.testTag == featuredTag,
                            )
                        }
                        if (row.size < columns) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionMenuItem(
    action: ActionItem,
    interactionEnabled: Boolean,
    modifier: Modifier = Modifier,
    featured: Boolean = false,
) {
    val colors = OinkTheme.colors
    val style = if (featured) ButtonStyle.Tinted else ButtonStyle.Plain
    val base = ButtonDefaults.colors(style)
    val buttonColors = if (featured) {
        base.copy(
            containerColor = colors.accentSoft,
            hoveredContainerColor = colors.accentTint,
            contentColor = colors.accentText,
        )
    } else {
        base.copy(contentColor = colors.text, hoveredContainerColor = colors.fillHover)
    }
    Button(
        onClick = action.onClick,
        modifier = if (action.testTag == null) modifier else modifier.testTag(action.testTag),
        enabled = interactionEnabled && action.enabled,
        style = style,
        colors = buttonColors,
        shape = OinkShape(OinkRadii.r2),
        minHeight = OinkMetrics.HeightMd,
        insideMargin = PaddingValues(horizontal = OinkMetrics.Space2, vertical = OinkMetrics.Space1),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(OinkMetrics.Space2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OinkIcon(action.icon, null, tint = LocalContentColor.current, size = ActionMenuDialogDefaults.ActionIconSize)
            Text(text = action.label, style = OinkTheme.textStyles.caption)
        }
    }
}
