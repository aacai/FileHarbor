package zhiqiu.app.fileobservers.ui.screen.lan.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import zhiqiu.app.fileobservers.ui.m3.AlertDialog
import zhiqiu.app.fileobservers.ui.m3.OutlinedTextField
import zhiqiu.app.fileobservers.ui.m3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.lan_pin_verify_title
import fileobserverskm.shared.generated.resources.lan_pin_verify_desc
import fileobserverskm.shared.generated.resources.lan_pin_code
import fileobserverskm.shared.generated.resources.lan_pin_placeholder
import fileobserverskm.shared.generated.resources.lan_pin_error_length
import fileobserverskm.shared.generated.resources.confirm
import fileobserverskm.shared.generated.resources.cancel

/**
 * PIN 输入对话框
 *
 * @param onConfirm 确认回调，传入用户输入的 PIN
 * @param onDismiss 取消回调
 * @param errorMessage 错误信息（可选）
 * @param title 对话框标题
 */
@Composable
fun PinInputDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    errorMessage: String? = null,
    modifier: Modifier = Modifier
) {
    var pin by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            BasicText(
                text = stringResource(Res.string.lan_pin_verify_title),
                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BasicText(
                    text = stringResource(Res.string.lan_pin_verify_desc),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = pin,
                    onValueChange = { input ->
                        // 限制输入为数字且长度不超过 6 位
                        if (input.length <= 6 && input.all { it.isDigit() }) {
                            pin = input
                            showError = false
                        }
                    },
                    label = { BasicText(
                        text = stringResource(Res.string.lan_pin_code),
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    ) },
                    placeholder = { BasicText(
                        text = stringResource(Res.string.lan_pin_placeholder),
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    ) },
                    isError = showError || errorMessage != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword
                    ),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                
                // 显示错误信息
                val displayError = errorMessage ?: if (showError) stringResource(Res.string.lan_pin_error_length) else null
                if (displayError != null) {
                    BasicText(
                        text = displayError,
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.danger)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (pin.length in 4..6) {
                        onConfirm(pin)
                    } else {
                        showError = true
                    }
                }
            ) {
                BasicText(
                    text = stringResource(Res.string.confirm),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                BasicText(
                    text = stringResource(Res.string.cancel),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
            }
        }
    )
}
