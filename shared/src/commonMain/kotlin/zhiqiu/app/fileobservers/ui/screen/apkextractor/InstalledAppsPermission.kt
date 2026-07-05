package zhiqiu.app.fileobservers.ui.screen.apkextractor

import androidx.compose.runtime.Composable

@Composable
expect fun RequestInstalledAppsPermission(onPermissionResult: (granted: Boolean) -> Unit)
