package zhiqiu.app.fileobservers.ui.screen.lan.components

import androidx.compose.runtime.Composable

@Composable
actual fun rememberAudioRecordPermission(onResult: (Boolean) -> Unit): () -> Unit {
    return { onResult(true) }
}
