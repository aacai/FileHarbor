package zhiqiu.app.fileobservers.ui.screen.apkextractor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

@Composable
actual fun RequestInstalledAppsPermission(onPermissionResult: (granted: Boolean) -> Unit) {
    LaunchedEffect(Unit) {
        onPermissionResult(true)
    }
}
