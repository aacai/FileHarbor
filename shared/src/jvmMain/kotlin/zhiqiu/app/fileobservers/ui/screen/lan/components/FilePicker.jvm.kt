package zhiqiu.app.fileobservers.ui.screen.lan.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import zhiqiu.app.fileobservers.domain.model.FileInfo
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

@Composable
actual fun rememberFilePickerLauncher(
    onFilePicked: (FileInfo?) -> Unit
): FilePickerLauncher {
    return remember {
        object : FilePickerLauncher {
            override fun launch() {
                val frame = Frame()
                val dialog = FileDialog(frame, "选择文件", FileDialog.LOAD)
                dialog.isMultipleMode = false
                dialog.isVisible = true
                val file = dialog.files?.firstOrNull()
                if (file != null && file.exists()) {
                    onFilePicked(
                        FileInfo(
                            name = file.name,
                            path = file.absolutePath,
                            size = file.length(),
                            lastModified = file.lastModified(),
                            isDirectory = file.isDirectory,
                            mimeType = "*/*"
                        )
                    )
                } else {
                    onFilePicked(null)
                }
                frame.dispose()
            }
        }
    }
}
