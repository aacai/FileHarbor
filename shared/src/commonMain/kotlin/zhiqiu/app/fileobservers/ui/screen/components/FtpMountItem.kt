package zhiqiu.app.fileobservers.ui.screen.components
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import zhiqiu.app.fileobservers.ui.m3.AppIcon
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
import zhiqiu.app.fileobservers.data.room.FtpMountEntity

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FtpMountItem(
    mount: FtpMountEntity,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    NavigationDrawerItem(
        icon = {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(scheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalContentColor provides scheme.onSurfaceVariant) {
                    AppIcon(Icons.Outlined.Cloud, contentDescription = null, size = 18.dp)
                }
            }
        },
        label = {
            Column {
                BasicText(
                    text = mount.displayName,
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
                BasicText(
                    text = "${mount.protocol.uppercase()} · ${mount.host}:${mount.port}",
                    style = OinkTheme.textStyles.micro.copy(color = scheme.onSurfaceVariant)
                )
            }
        },
        selected = false,
        onClick = onClick,
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = Color.Transparent,
            selectedContainerColor = scheme.primary.copy(alpha = 0.12f),
            unselectedIconColor = scheme.onSurfaceVariant,
            unselectedTextColor = scheme.onSurface,
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .padding(horizontal = 4.dp, vertical = 1.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    )
}
