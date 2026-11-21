package zhiqiu.app.fileobservers.ui.screen.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.IconButtonDefaults
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned

@Composable
fun ThemeToggleButton(
    isDark: Boolean,
    onToggle: (isDark: Boolean, center: Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    var buttonCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val scheme = MaterialTheme.colorScheme

    IconButton(
        onClick = {
            val center = buttonCoordinates?.boundsInWindow()?.center
                ?: return@IconButton
            onToggle(isDark, center)
        },
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = scheme.surfaceContainerHigh,
            contentColor = scheme.onSurfaceVariant,
        ),
        modifier = modifier.onGloballyPositioned { buttonCoordinates = it }
    ) {
        Icon(
            imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
            contentDescription = if (isDark) "切换到亮色模式" else "切换到暗色模式",
        )
    }
}
