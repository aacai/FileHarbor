package zhiqiu.app.fileobservers.ui.screen.lan.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import zhiqiu.app.fileobservers.ui.m3.AlertDialog
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.m3.Text
import zhiqiu.app.fileobservers.ui.m3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.core.util.formatFileSize
import zhiqiu.app.fileobservers.domain.model.FileTransfer
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.lan_receive_title
import fileobserverskm.shared.generated.resources.lan_receive_source_device
import fileobserverskm.shared.generated.resources.lan_receive_file_info
import fileobserverskm.shared.generated.resources.lan_receive_file_name
import fileobserverskm.shared.generated.resources.lan_receive_file_size
import fileobserverskm.shared.generated.resources.lan_receive_accept
import fileobserverskm.shared.generated.resources.lan_receive_reject

/**
 * 接收文件确认对话框
 *
 * @param fileTransfer 文件传输信息
 * @param onAccept 接收回调
 * @param onReject 拒绝回调
 * @param onDismiss 关闭回调
 */
@Composable
fun ReceiveConfirmDialog(
    fileTransfer: FileTransfer,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(Res.string.lan_receive_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(Res.string.lan_receive_source_device),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = fileTransfer.sourceDevice.deviceName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(Res.string.lan_receive_file_info),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(Res.string.lan_receive_file_name),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = fileTransfer.fileName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(Res.string.lan_receive_file_size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = fileTransfer.fileSize.formatFileSize(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onAccept()
                    onDismiss()
                }
            ) {
                Text(
                    text = stringResource(Res.string.lan_receive_accept),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onReject()
                    onDismiss()
                }
            ) {
                Text(
                    text = stringResource(Res.string.lan_receive_reject),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    )
}
