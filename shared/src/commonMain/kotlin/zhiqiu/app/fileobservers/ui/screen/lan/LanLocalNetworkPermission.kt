package zhiqiu.app.fileobservers.ui.screen.lan

import androidx.compose.runtime.Composable

/**
 * 仅 Android 17+ 需要 [android.Manifest.permission.ACCESS_LOCAL_NETWORK]；
 * 更低版本直接视为已授权。
 *
 * @param trigger 每次递增会重新检查/请求；0 表示不触发。
 */
@Composable
expect fun RequestLanLocalNetworkPermission(
    trigger: Int,
    onPermissionResult: (granted: Boolean) -> Unit,
)
