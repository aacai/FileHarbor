package zhiqiu.app.fileobservers.ui.screen.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import zhiqiu.app.fileobservers.ui.m3.LocalContentColor
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.m3.NavigationDrawerItem
import zhiqiu.app.fileobservers.ui.m3.NavigationDrawerItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun DrawerNavigationItem(
    icon: @Composable () -> Unit,
    label: @Composable () -> Unit,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val iconTint = if (selected) scheme.primary else scheme.onSurfaceVariant
    // surfaceContainerHigh(raised) 相对抽屉 card 底有可见对比；纯 alpha 叠色在暗色下几乎看不见
    val wellBg = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh

    NavigationDrawerItem(
        icon = {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(wellBg),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalContentColor provides iconTint) {
                    icon()
                }
            }
        },
        label = label,
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = Color.Transparent,
            selectedContainerColor = scheme.primary.copy(alpha = 0.12f),
            unselectedIconColor = scheme.onSurfaceVariant,
            selectedIconColor = scheme.primary,
            unselectedTextColor = scheme.onSurface,
            selectedTextColor = scheme.onSurface,
        ),
        modifier = modifier.padding(horizontal = 6.dp, vertical = 0.dp)
    )
}
