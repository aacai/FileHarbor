package zhiqiu.app.fileharbor.ui.screen.sqliteeditor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

@Composable
actual fun rememberBytesFileSaver(onSaved: (Boolean) -> Unit): BytesFileSaver =
    remember(onSaved) {
        object : BytesFileSaver {
            override fun save(fileName: String, bytes: ByteArray) {
                val frame = Frame()
                val dialog = FileDialog(frame, "另存为", FileDialog.SAVE)
                dialog.file = fileName
                dialog.isVisible = true
                val selected = dialog.files?.firstOrNull()
                if (selected != null) {
                    runCatching { selected.writeBytes(bytes) }
                        .onSuccess { onSaved(true) }
                        .onFailure { onSaved(false) }
                } else {
                    onSaved(false)
                }
                frame.dispose()
            }
        }
    }
