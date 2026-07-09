package zhiqiu.app.fileobservers.ui.screen.lan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

@Composable
actual fun RequestLanLocalNetworkPermission(
    trigger: Int,
    onPermissionResult: (granted: Boolean) -> Unit,
) {
    LaunchedEffect(trigger) {
        if (trigger > 0) onPermissionResult(true)
    }
}
