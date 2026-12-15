package zhiqiu.app.fileharbor.ui.m3

import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import zhiqiu.app.fileharbor.ui.component.AppDialogSurface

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
        AppDialogSurface(
            modifier = modifier.widthIn(max = 560.dp),
            title = {
                icon?.invoke()
                title?.invoke()
            },
            actions = {
                dismissButton?.invoke()
                confirmButton()
            },
        ) {
            text?.invoke()
        }
    }
}
