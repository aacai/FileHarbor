package zhiqiu.app.fileharbor.ui.screen.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import zhiqiu.app.fileharbor.ui.m3.AppIcon
import zhiqiu.app.fileharbor.ui.m3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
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

    IconButton(
        onClick = {
            val center = buttonCoordinates?.boundsInWindow()?.center
                ?: return@IconButton
            onToggle(isDark, center)
        },
        modifier = modifier.onGloballyPositioned { buttonCoordinates = it }
    ) {
        AppIcon(
            imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
            tint = OinkTheme.colors.text2,
            size = 18.dp,
            contentDescription = if (isDark) "切换到亮色模式" else "切换到暗色模式",
        )
    }
}
