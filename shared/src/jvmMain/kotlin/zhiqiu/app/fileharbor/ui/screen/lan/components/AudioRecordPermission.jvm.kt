package zhiqiu.app.fileharbor.ui.screen.lan.components

import androidx.compose.runtime.Composable

@Composable
actual fun rememberAudioRecordPermission(onResult: (Boolean) -> Unit): () -> Unit {
    return { onResult(true) }
}
