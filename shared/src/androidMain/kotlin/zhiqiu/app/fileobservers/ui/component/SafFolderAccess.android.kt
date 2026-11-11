package zhiqiu.app.fileobservers.ui.component

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Composable
actual fun RememberSafFolderPicker(
    onResult: (request: SafFolderRequest, treeUri: String?) -> Unit,
): (SafFolderRequest) -> Unit {
    var pending by remember { mutableStateOf<SafFolderRequest?>(null) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
            val req = pending
            pending = null
            if (req != null) {
                onResult(req, uri?.toString())
            }
        }
    return remember(launcher) {
        { request: SafFolderRequest ->
            pending = request
            val initial = request.initialUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
            launcher.launch(initial)
        }
    }
}
