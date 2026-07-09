package zhiqiu.app.fileobservers.ui.screen.lan

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/** Android 17 = API 37；仅此版本及以上需要本地网络权限 */
private const val ANDROID_17_API = 37

@Composable
actual fun RequestLanLocalNetworkPermission(
    trigger: Int,
    onPermissionResult: (granted: Boolean) -> Unit,
) {
    // Android 16 及以下：不需要、也不存在该权限，直接继续
    if (Build.VERSION.SDK_INT < ANDROID_17_API) {
        LaunchedEffect(trigger) {
            if (trigger > 0) onPermissionResult(true)
        }
        return
    }

    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onPermissionResult(granted)
    }

    LaunchedEffect(trigger) {
        if (trigger <= 0) return@LaunchedEffect
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_LOCAL_NETWORK
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (granted) {
            onPermissionResult(true)
        } else {
            launcher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        }
    }
}
