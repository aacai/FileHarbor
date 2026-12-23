package zhiqiu.app.fileharbor.ui.m3

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
) {
    Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        Column(
            modifier = modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .background(OinkTheme.colors.surface, RoundedCornerShape(16.dp))
                .padding(20.dp),
        ) {
            if (icon != null || title != null) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    icon?.invoke()
                    title?.invoke()
                }
            }
            text?.invoke()
            Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                dismissButton?.invoke()
                confirmButton()
            }
        }
    }
}
