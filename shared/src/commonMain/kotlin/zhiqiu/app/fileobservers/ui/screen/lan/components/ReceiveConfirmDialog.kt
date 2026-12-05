package zhiqiu.app.fileobservers.ui.screen.lan.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import zhiqiu.app.fileobservers.ui.m3.AlertDialog
import zhiqiu.app.fileobservers.ui.m3.Icon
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
            BasicText(
                text = stringResource(Res.string.lan_receive_title),
                style = OinkTheme.textStyles.h4.copy(color = LocalContentColor.current)
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BasicText(
                    text = stringResource(Res.string.lan_receive_source_device),
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                )

                BasicText(
                    text = fileTransfer.sourceDevice.deviceName,
                    style = OinkTheme.textStyles.bodyLarge.copy(color = OinkTheme.colors.text)
                )

                Spacer(modifier = Modifier.height(8.dp))

                BasicText(
                    text = stringResource(Res.string.lan_receive_file_info),
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BasicText(
                            text = stringResource(Res.string.lan_receive_file_name),
                            style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
                        )
                        BasicText(
                            text = fileTransfer.fileName,
                            style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BasicText(
                            text = stringResource(Res.string.lan_receive_file_size),
                            style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
                        )
                        BasicText(
                            text = fileTransfer.fileSize.formatFileSize(),
                            style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text)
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
                BasicText(
                    text = stringResource(Res.string.lan_receive_accept),
                    style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.accent)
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
                BasicText(
                    text = stringResource(Res.string.lan_receive_reject),
                    style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.danger)
                )
            }
        }
    )
}
