package zhiqiu.app.fileharbor.ui.screen.texteditor.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.layout.heightIn
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.app.fileharbor.ui.util.ResponsiveLayout
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import zhiqiu.applewidgets.kmp.oink.basic.OinkSpinner
import zhiqiu.applewidgets.kmp.oink.overlay.OinkTooltip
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
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (desktop && !narrow) OinkMetrics.Space1 else 0.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) { actions(width) }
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
    active: Boolean = false,
    primary: Boolean = false,
    showLabel: Boolean = false,
    modifier: Modifier = Modifier,
    loadingLabel: String? = null,
) {
    val colors = OinkTheme.colors
    val desktop = remember { !getPlatform().name.startsWith("Android") }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val highlighted = hovered || focused
    val interactive = enabled && loadingLabel == null
    val accessibleLabel = loadingLabel ?: label
    val background = when {
        enabled && primary -> if (highlighted) colors.accentDeep else colors.accent
        enabled && active -> colors.accentSoft
        enabled && highlighted -> colors.fillHover
        primary -> colors.fill
        else -> Color.Transparent
    }
    val tint = when {
        !enabled -> colors.text3
        primary -> colors.onAccent
        active -> colors.accentText
        else -> colors.text2
    }
    val button: @Composable () -> Unit = {
        Box(
            modifier = modifier.widthIn(min = if (desktop) OinkMetrics.HeightSm else ResponsiveLayout.PhoneToolbarHeight)
                .heightIn(min = if (desktop) 34.dp else ResponsiveLayout.PhoneToolbarHeight)
                .hoverable(interaction, enabled = interactive)
                .clip(RoundedCornerShape(7.dp))
                .clickable(
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    enabled = interactive,
                    role = Role.Button,
                    onClickLabel = accessibleLabel,
                    onClick = onClick,
                )
                .semantics { contentDescription = accessibleLabel },
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.heightIn(min = if (desktop) 30.dp else ResponsiveLayout.PhoneToolbarActionVisualHeight)
                    .widthIn(min = 30.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(background)
                    .padding(horizontal = if (showLabel) OinkMetrics.Space2 else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val iconSize = if (desktop) 18.dp else 16.dp
                Box(Modifier.size(iconSize), contentAlignment = Alignment.Center) {
                    if (loadingLabel != null) {
                        OinkSpinner(size = 14.dp, color = tint, strokeWidth = 2.dp)
                    } else {
                        AppIcon(icon, null, tint = tint, size = iconSize)
                    }
                }
                if (showLabel) {
                    BasicText(
                        label,
                        style = OinkTheme.textStyles.label.copy(color = tint, fontSize = 12.sp),
                        maxLines = 1,
                    )
                }
            }
        }
    }
    if (desktop && !showLabel) OinkTooltip(tooltip = accessibleLabel, content = button) else button()
}
