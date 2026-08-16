package zhiqiu.app.fileobservers.ui.screen.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp

@Composable
fun ThemeToggleButton(
    isDark: Boolean,
    onToggle: (isDark: Boolean, center: Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    var buttonCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    IconButton(
        onClick = {
            val center = buttonCoordinates?.boundsInWindow()?.center
                ?: return@IconButton
            onToggle(isDark, center)
        },
        modifier = modifier.onGloballyPositioned { buttonCoordinates = it }
    ) {
        Icon(
            imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
            contentDescription = if (isDark) "切换到亮色模式" else "切换到暗色模式",
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
}
