package zhiqiu.app.fileharbor.ui.component

import androidx.compose.runtime.Composable

@Composable
actual fun StorageAccessGate(content: @Composable () -> Unit) {
    content()
}
