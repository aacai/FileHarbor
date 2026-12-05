package zhiqiu.app.fileobservers.ui.screen.lan.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.PhoneAndroid
import zhiqiu.app.fileobservers.ui.m3.CircularProgressIndicator
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.basic.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.core.util.formatHm
import zhiqiu.app.fileobservers.domain.model.DeviceType
import zhiqiu.app.fileobservers.domain.model.LanDevice
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.lan_device_connected
import fileobserverskm.shared.generated.resources.lan_device_offline
import fileobserverskm.shared.generated.resources.lan_last_seen_just_now
import fileobserverskm.shared.generated.resources.lan_last_seen_minutes_ago

@Composable
fun formatLastSeen(time: Long): String {
    val justNow = stringResource(Res.string.lan_last_seen_just_now)
    val minutesAgo = stringResource(Res.string.lan_last_seen_minutes_ago)
    val diff = System.currentTimeMillis() - time
    return when {
        diff < 60_000 -> justNow
        diff < 3_600_000 -> minutesAgo.format(diff / 60_000)
        else -> time.formatHm()
    }
}

private fun deviceTypeIcon(deviceType: DeviceType): ImageVector = when (deviceType) {
    DeviceType.PHONE -> Icons.Default.PhoneAndroid
    DeviceType.COMPUTER -> Icons.Default.Computer
    DeviceType.DESKTOP -> Icons.Default.DesktopWindows
}

@Composable
fun PairingDeviceRow(
    device: LanDevice,
    isConnecting: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isOnline = System.currentTimeMillis() - device.lastSeenTime < 30_000

    Surface(
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 1.dp,
        color = colors.surface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(LanPrimary, LanPrimaryDark))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = deviceTypeIcon(device.deviceType),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(if (isOnline) LanOnline else Color(0xFFBDBDBD))
                        .border(2.dp, colors.surface, CircleShape)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = device.deviceName,
                    style = OinkTheme.textStyles.bodyLarge.copy(fontWeight = FontWeight.Medium).copy(color = LocalContentColor.current),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                BasicText(
                    text = when {
                        isConnecting -> "正在连接…"
                        else -> buildString {
                            append(
                                if (isOnline) stringResource(Res.string.lan_device_connected)
                                else stringResource(Res.string.lan_device_offline)
                            )
                            append(" · ")
                            append(device.ipAddress)
                        }
                    },
                    style = OinkTheme.textStyles.caption.copy(color = when {
                        isConnecting -> LanPrimary
                        isOnline -> LanOnline
                        else -> colors.onSurfaceVariant
                    }),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isConnecting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = LanPrimary
                )
            } else {
                BasicText(
                    text = formatLastSeen(device.lastSeenTime),
                    style = OinkTheme.textStyles.micro.copy(color = colors.onSurfaceVariant)
                )
            }
        }
    }
}
