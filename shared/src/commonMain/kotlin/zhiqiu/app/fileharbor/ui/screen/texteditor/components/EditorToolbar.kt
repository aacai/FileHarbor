package zhiqiu.app.fileharbor.ui.screen.texteditor.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.layout.heightIn
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.app.fileharbor.ui.util.ResponsiveLayout
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.editor_back
import fileharbor.shared.generated.resources.editor_unsaved_changes
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.getPlatform
import zhiqiu.app.fileharbor.ui.m3.AppIcon
import zhiqiu.applewidgets.kmp.basic.ButtonDefaults
import zhiqiu.applewidgets.kmp.basic.ButtonStyle
import zhiqiu.applewidgets.kmp.basic.ToolbarActionDefaults
import zhiqiu.applewidgets.kmp.basic.ToolbarActionGroup
import zhiqiu.applewidgets.kmp.oink.basic.OinkButtonState
import zhiqiu.applewidgets.kmp.oink.basic.OinkToolbarAction
import zhiqiu.applewidgets.kmp.oink.basic.OinkToolbarActionDefaults
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

private val LocalNarrowToolbar = staticCompositionLocalOf { false }

@Composable
internal fun EditorToolbar(
    onBack: () -> Unit,
    title: @Composable () -> Unit,
    actions: @Composable (width: Dp) -> Unit,
) {
    val colors = OinkTheme.colors
    val desktop = remember { !getPlatform().name.startsWith("Android") }
    val separator = with(LocalDensity.current) { 1f.toDp() }
    Column(Modifier.fillMaxWidth().background(colors.card)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val width = maxWidth
            val narrow = ResponsiveLayout.isNarrowPane(width)
            CompositionLocalProvider(LocalNarrowToolbar provides narrow) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .heightIn(min = if (desktop) OinkMetrics.HeightLg else ResponsiveLayout.PhoneToolbarHeight)
                        .padding(horizontal = if (desktop) OinkMetrics.Space2 else OinkMetrics.Space1),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(OinkMetrics.Space1),
                ) {
                    EditorToolbarAction(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        label = stringResource(Res.string.editor_back),
                        onClick = onBack,
                    )
                    Box(Modifier.weight(1f)) { title() }
                    ToolbarActionGroup(spacing = if (desktop && !narrow) OinkMetrics.Space1 else 0.dp) {
                        actions(width)
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(separator).background(colors.line))
    }
}

@Composable
internal fun EditorToolbarDivider() {
    val separator = with(LocalDensity.current) { 1f.toDp() }
    Box(Modifier.padding(horizontal = 3.dp).width(separator).height(18.dp).background(OinkTheme.colors.line))
}

@Composable
internal fun EditorToolbarTitle(
    text: String,
    modified: Boolean = false,
    onClick: (() -> Unit)? = null,
    icon: ImageVector = Icons.Outlined.Description,
) {
    val colors = OinkTheme.colors
    val desktop = remember { !getPlatform().name.startsWith("Android") }
    val fileIcon = Modifier.size(28.dp).clip(RoundedCornerShape(7.dp)).background(colors.fill)
    Row(
        modifier = Modifier.clip(RoundedCornerShape(7.dp))
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!LocalNarrowToolbar.current) {
            Box(fileIcon, contentAlignment = Alignment.Center) {
                AppIcon(icon, null, tint = colors.text2, size = 16.dp)
            }
        }
        BasicText(
            text = text,
            modifier = Modifier.weight(1f, fill = false),
            style = OinkTheme.textStyles.label.copy(
                color = colors.text,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (desktop) 14.sp else ResponsiveLayout.PhoneEditorTitleSize,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (modified) {
            val unsavedLabel = stringResource(Res.string.editor_unsaved_changes)
            Canvas(Modifier.size(6.dp).semantics { contentDescription = unsavedLabel }) {
                drawCircle(colors.accent)
            }
        }
    }
}

@Composable
internal fun EditorToolbarAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    active: Boolean? = null,
    primary: Boolean = false,
    showLabel: Boolean = false,
    modifier: Modifier = Modifier,
    loadingLabel: String? = null,
) {
    val desktop = remember { !getPlatform().name.startsWith("Android") }
    val colors = OinkTheme.colors
    val actionColors = if (primary) {
        ButtonDefaults.colors(ButtonStyle.Filled).copy(
            containerColor = colors.accent,
            hoveredContainerColor = colors.accentDeep,
            contentColor = colors.onAccent,
            disabledContainerColor = colors.fill,
            disabledContentColor = colors.text3,
        )
    } else {
        ToolbarActionDefaults.colors(active == true)
    }
    OinkToolbarAction(
        onClick = onClick,
        label = label,
        icon = icon,
        modifier = modifier,
        enabled = enabled,
        selected = active,
        showLabel = showLabel,
        showTooltip = desktop,
        state = if (loadingLabel == null) OinkButtonState.Idle else OinkButtonState.Loading,
        statusLabel = loadingLabel,
        minSize = if (desktop) OinkMetrics.HeightSm else ResponsiveLayout.PhoneToolbarHeight,
        iconSize = if (desktop) OinkToolbarActionDefaults.IconSize else ResponsiveLayout.PhoneToolbarIconSize,
        colors = actionColors,
    )
}
