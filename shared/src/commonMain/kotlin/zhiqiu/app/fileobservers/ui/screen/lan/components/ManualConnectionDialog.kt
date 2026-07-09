package zhiqiu.app.fileobservers.ui.screen.lan.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.stringResource
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.lan_manual_connect_title
import fileobserverskm.shared.generated.resources.lan_manual_connect_desc
import fileobserverskm.shared.generated.resources.lan_manual_ip_placeholder
import fileobserverskm.shared.generated.resources.lan_manual_invalid_ip
import fileobserverskm.shared.generated.resources.lan_manual_wifi_hint
import fileobserverskm.shared.generated.resources.lan_manual_connect
import fileobserverskm.shared.generated.resources.lan_manual_connecting
import fileobserverskm.shared.generated.resources.confirm
import fileobserverskm.shared.generated.resources.cancel

/**
 * 手动连接对话框
 *
 * @param onConfirm 确认回调，传入用户输入的 IP
 * @param onDismiss 取消回调
 * @param isConnecting 是否正在连接中
 */
@Composable
fun ManualConnectionDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    isConnecting: Boolean = false,
    modifier: Modifier = Modifier
) {
    var ip by remember { mutableStateOf("192.168.") }
    var showError by remember { mutableStateOf(false) }

    // IP 格式验证正则：192.168.x.x
    val ipRegex = Regex("^192\\.168\\.\\d{1,3}\\.\\d{1,3}$")
    val isValid = ipRegex.matches(ip) &&
        ip.split(".").all { segment ->
            segment.toIntOrNull()?.let { it in 0..255 } ?: false
        }

    // 使用基础 Dialog 而不是 AlertDialog，确保在 Desktop 上正确显示
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = true
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(Res.string.lan_manual_connect_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = stringResource(Res.string.lan_manual_connect_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = ip,
                    onValueChange = { input ->
                        // 限制输入为数字和点，且不超过 15 个字符（IPv4 最大长度）
                        if (input.length <= 15 && input.all { it.isDigit() || it == '.' }) {
                            ip = input
                            showError = false
                        }
                    },
                    label = { Text(stringResource(Res.string.lan_manual_ip_placeholder)) },
                    isError = showError && !isValid,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // 显示错误信息
                if (showError && !isValid) {
                    Text(
                        text = stringResource(Res.string.lan_manual_invalid_ip),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                // WiFi 提示
                Text(
                    text = stringResource(Res.string.lan_manual_wifi_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )

                // 按钮行
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    androidx.compose.foundation.layout.Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            enabled = !isConnecting
                        ) {
                            Text(stringResource(Res.string.cancel))
                        }
                        TextButton(
                            onClick = {
                                if (isValid) {
                                    onConfirm(ip)
                                } else {
                                    showError = true
                                }
                            },
                            enabled = !isConnecting
                        ) {
                            Text(
                                text = if (isConnecting) {
                                    stringResource(Res.string.lan_manual_connecting)
                                } else {
                                    stringResource(Res.string.confirm)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}