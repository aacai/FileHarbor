package zhiqiu.app.fileobservers.ui.screen.lan.components

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import zhiqiu.app.fileobservers.domain.model.FileInfo
import java.io.File

@Composable
actual fun rememberFilePickerLauncher(
    onFilePicked: (FileInfo?) -> Unit
): FilePickerLauncher {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) {
            onFilePicked(null)
            return@rememberLauncherForActivityResult
        }
        val cr = context.contentResolver
        val rawName = queryDisplayName(cr, uri) ?: "file_${System.currentTimeMillis()}"
        val name = rawName.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val mime = cr.getType(uri) ?: "*/*"

        val target = File(context.cacheDir, "lan_pick_${System.currentTimeMillis()}_$name")
        runCatching {
            cr.openInputStream(uri)?.use { input ->
                target.outputStream().use { out -> input.copyTo(out) }
            }
        }

        if (!target.exists() || target.length() == 0L) {
            onFilePicked(null)
            return@rememberLauncherForActivityResult
        }

        onFilePicked(
            FileInfo(
                name = name,
                path = target.absolutePath,
                size = target.length(),
                lastModified = System.currentTimeMillis(),
                isDirectory = false,
                mimeType = mime
            )
        )
    }
    return remember {
        object : FilePickerLauncher {
            override fun launch() {
                launcher.launch(arrayOf("*/*"))
            }
        }
    }
}

private fun queryDisplayName(cr: ContentResolver, uri: Uri): String? {
    var name: String? = null
    runCatching {
        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) name = c.getString(idx)
            }
        }
    }
    return name
}
