package zhiqiu.dbviewer

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics as M
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp

@Composable
internal fun ResizeHandle(
    label: String,
    modifier: Modifier,
    showDivider: Boolean = true,
    resize: (Dp) -> Unit,
) {
    val density = LocalDensity.current
    val update by rememberUpdatedState(resize)
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(modifier.hoverable(interaction).background(if (hovered) colors.accentSoft else androidx.compose.ui.graphics.Color.Transparent)
        .semantics { contentDescription = label }
        .pointerInput(density) {
            detectHorizontalDragGestures { change, distance ->
                change.consume()
                update(with(density) { distance.toDp() })
            }
        }, contentAlignment = Alignment.Center) {
        if (showDivider || hovered)
            Spacer(Modifier.fillMaxHeight().width(M.Hairline).background(if (hovered) colors.accentText else colors.line))
    }
}
