package zhiqiu.app.fileharbor

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.core.content.ContextCompat
import androidx.compose.ui.tooling.preview.Preview
import zhiqiu.app.fileharbor.ui.component.StorageAccessGate

class MainActivity : ComponentActivity() {

    companion object {
        private const val RUNTIME_PERMISSION_REQUEST_CODE = 1001
        private const val ANDROID_17_API = 37
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        initPlatformContext(this)
        requestRuntimePermissions()

        setContent {
            // 先展示授权原因，再经 SAF / 全部文件访问；不再无说明直接跳系统设置
            StorageAccessGate {
                App()
            }
        }
    }

    private fun requestRuntimePermissions() {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissions += Manifest.permission.POST_NOTIFICATIONS
        }
        if (Build.VERSION.SDK_INT >= ANDROID_17_API &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_LOCAL_NETWORK)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissions += Manifest.permission.ACCESS_LOCAL_NETWORK
        }
        if (permissions.isNotEmpty()) {
            requestPermissions(
                permissions.toTypedArray(),
                RUNTIME_PERMISSION_REQUEST_CODE
            )
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
