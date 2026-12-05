package zhiqiu.app.fileobservers.ui.screen.lan.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Wifi
import zhiqiu.app.fileobservers.ui.m3.FilledTonalButton
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.basic.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanDiscoveryPhase
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.lan_device_searching

@Composable
fun LocalDeviceBanner(
    deviceName: String,
    localIp: String,
    phase: LanDiscoveryPhase,
    statusMessage: String,
    deviceCount: Int,
    onSearch: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isScanning = phase == LanDiscoveryPhase.Scanning
    val isPreparing = phase == LanDiscoveryPhase.Preparing
    val isFailed = phase == LanDiscoveryPhase.Failed
    val isBusy = isScanning || isPreparing

    Surface(
        shadowElevation = 2.dp,
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(LanPrimary, LanPrimaryDark))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Wifi,
                    contentDescription = null,
                    tint = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = deviceName,
                    style = OinkTheme.textStyles.h4.copy(fontWeight = FontWeight.SemiBold).copy(color = LocalContentColor.current),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                BasicText(
                    text = buildString {
                        if (localIp.isNotBlank()) append("本机 $localIp · ")
                        when {
                            statusMessage.isNotBlank() -> append(statusMessage)
                            isScanning -> append(stringResource(Res.string.lan_device_searching))
                            isPreparing -> append("正在准备…")
                            deviceCount > 0 -> append("已发现 $deviceCount 台设备，点击进入聊天")
                            else -> append("同一 Wi‑Fi 下的设备会出现在这里")
                        }
                    },
                    style = OinkTheme.textStyles.caption.copy(color = when {
                        isFailed -> colors.error
                        isScanning || isPreparing -> LanPrimary
                        else -> colors.onSurfaceVariant
                    }),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // 扫描中由下方内联进度条表示，本机卡右侧不再加转圈
            if (!isBusy) {
                Spacer(Modifier.width(12.dp))
                FilledTonalButton(
                    onClick = onSearch,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    BasicText(
                        text = "搜索",
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                }
            }
        }
    }
}
