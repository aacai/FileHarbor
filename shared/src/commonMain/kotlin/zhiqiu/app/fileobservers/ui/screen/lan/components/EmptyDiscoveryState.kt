package zhiqiu.app.fileobservers.ui.screen.lan.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WifiFind
import zhiqiu.app.fileobservers.ui.m3.FilledTonalButton
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.OutlinedButton
import zhiqiu.app.fileobservers.ui.m3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanDiscoveryPhase
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.lan_device_none
import fileobserverskm.shared.generated.resources.lan_device_searching
import fileobserverskm.shared.generated.resources.lan_refresh

// Task 8: 错误类型枚举
enum class ErrorType {
    NETWORK_UNAVAILABLE,
    TIMEOUT,
    NO_DEVICE_FOUND,
    PERMISSION_DENIED,
    PORT_OCCUPIED,
    UNKNOWN
}

// Task 8: 错误信息数据类
data class ErrorInfo(
    val title: String,
    val suggestion: String,
    val detail: String,
    val type: ErrorType
)

@Composable
fun EmptyDiscoveryState(
    phase: LanDiscoveryPhase,
    statusMessage: String,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isScanning = phase == LanDiscoveryPhase.Scanning
    val isPreparing = phase == LanDiscoveryPhase.Preparing
    val isFailed = phase == LanDiscoveryPhase.Failed
    val isBusy = isScanning || isPreparing

    // Task 8: 识别常见错误类型
    val errorInfo = remember(statusMessage) {
        when {
            statusMessage.contains("网络不可用") || statusMessage.contains("未获取") ->
                ErrorInfo("网络不可用", "请检查 Wi‑Fi 连接状态", statusMessage, ErrorType.NETWORK_UNAVAILABLE)
            statusMessage.contains("超时") || statusMessage.contains("timeout", ignoreCase = true) ->
                ErrorInfo("连接超时", "对方可能未开启局域网功能，或网络延迟较高", statusMessage, ErrorType.TIMEOUT)
            statusMessage.contains("设备未响应") || statusMessage.contains("未发现设备") ->
                ErrorInfo("未发现设备", "请确认对方已开启局域网功能并连接同一 Wi‑Fi", statusMessage, ErrorType.NO_DEVICE_FOUND)
            statusMessage.contains("权限") || statusMessage.contains("permission", ignoreCase = true) ->
                ErrorInfo("权限不足", "请在系统设置中授予本地网络权限", statusMessage, ErrorType.PERMISSION_DENIED)
            statusMessage.contains("端口") || statusMessage.contains("port", ignoreCase = true) ->
                ErrorInfo("端口占用", "局域网服务端口被其他应用占用", statusMessage, ErrorType.PORT_OCCUPIED)
            statusMessage.isNotBlank() ->
                ErrorInfo("搜索失败", "请检查网络连接状态后重试", statusMessage, ErrorType.UNKNOWN)
            else ->
                ErrorInfo("搜索失败", "请检查网络连接状态后重试", "未知错误", ErrorType.UNKNOWN)
        }
    }

    Column(
        modifier = modifier.padding(horizontal = 32.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(if (isFailed) OinkTheme.colors.dangerSoft.copy(alpha = 0.3f) else LanPrimary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.WifiFind,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = if (isFailed) OinkTheme.colors.danger else LanPrimary
            )
        }
        Spacer(Modifier.height(20.dp))
        BasicText(
            text = when {
                isScanning -> stringResource(Res.string.lan_device_searching)
                isPreparing -> "正在启动局域网服务…"
                isFailed -> errorInfo.title // Task 8: 显示具体错误类型
                else -> stringResource(Res.string.lan_device_none)
            },
            style = OinkTheme.textStyles.h4.copy(fontWeight = FontWeight.SemiBold).copy(color = if (isFailed) OinkTheme.colors.danger else OinkTheme.colors.text, textAlign = TextAlign.Center)
        )
        Spacer(Modifier.height(8.dp))
        BasicText(
            text = when {
                isFailed -> errorInfo.suggestion
                statusMessage.contains("未获取") || statusMessage.contains("未就绪") ->
                    "请连接 Wi‑Fi 后点击下方「搜索」重试"
                isPreparing -> "正在绑定 Wi‑Fi 并启动 HTTP 服务…"
                isScanning -> "正在扫描同网段设备，请保持对方也打开局域网页"
                else -> "请确保对方也打开了「局域网」功能，\n并连接在同一个 Wi‑Fi 网络。"
            },
            style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2, textAlign = TextAlign.Center),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        if (isFailed) {
            Spacer(Modifier.height(6.dp))
            BasicText(
                text = "详细信息：${errorInfo.detail}",
                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2, textAlign = TextAlign.Center),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!isBusy) {
            Spacer(Modifier.height(20.dp))
            // Task 7: Failed状态显示重试按钮
            if (isFailed) {
                OutlinedButton(
                    onClick = onSearch,
                    modifier = Modifier.widthIn(min = 140.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    BasicText(
                        text = "重试",
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                }
            } else {
                FilledTonalButton(
                    onClick = onSearch,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    modifier = Modifier.widthIn(min = 140.dp)
                ) {
                    Icon(Icons.Default.WifiFind, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    BasicText(
                        text = stringResource(Res.string.lan_refresh),
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                }
            }
        }
    }
}
