package zhiqiu.app.fileobservers.ui.screen.smalinativeeditor.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.smali_goto_cancel
import fileobserverskm.shared.generated.resources.smali_goto_confirm
import fileobserverskm.shared.generated.resources.smali_goto_line
import fileobserverskm.shared.generated.resources.smali_goto_line_hint
import org.jetbrains.compose.resources.stringResource

@Composable
fun GotoLineDialog(
    currentLine: Int,
    totalLines: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var text by remember { mutableStateOf((currentLine + 1).toString()) }
    val maxLine = maxOf(1, totalLines)

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val line = text.toIntOrNull()?.coerceIn(1, maxLine) ?: 1
                onConfirm(line - 1)
            }) {
                Text(stringResource(Res.string.smali_goto_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.smali_goto_cancel))
            }
        },
        title = { Text(stringResource(Res.string.smali_goto_line)) },
        text = {
            Column {
                Text(stringResource(Res.string.smali_goto_line_hint, maxLine))
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.filter { c -> c.isDigit() } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                    ),
                )
            }
        },
    )
}
