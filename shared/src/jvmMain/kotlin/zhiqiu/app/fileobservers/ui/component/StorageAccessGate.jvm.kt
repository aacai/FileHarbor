package zhiqiu.app.fileobservers.ui.component

import androidx.compose.runtime.Composable

@Composable
actual fun StorageAccessGate(content: @Composable () -> Unit) {
    content()
}
