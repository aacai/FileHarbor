package zhiqiu.app.fileharbor.ui.screen.sqliteeditor

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberBytesFileSaver(onSaved: (Boolean) -> Unit): BytesFileSaver {
    val context = LocalContext.current
    val currentOnSaved = rememberUpdatedState(onSaved)
    val pendingBytes = remember { mutableStateOf<ByteArray?>(null) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri: Uri? ->
            val bytes = pendingBytes.value
            pendingBytes.value = null
            if (uri == null || bytes == null) {
                currentOnSaved.value(false)
                return@rememberLauncherForActivityResult
            }
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("无法写入目标文件")
            }.isSuccess
            currentOnSaved.value(ok)
        }
    return remember(launcher) {
        object : BytesFileSaver {
            override fun save(fileName: String, bytes: ByteArray) {
                pendingBytes.value = bytes
                launcher.launch(fileName)
            }
        }
    }
}
