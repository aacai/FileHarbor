package zhiqiu.app.fileharbor.ui.screen.sqliteeditor

import androidx.compose.runtime.Composable

interface BytesFileSaver {
    fun save(fileName: String, bytes: ByteArray)
}

/** 跨平台「另存为」：Android 走 SAF CREATE_DOCUMENT，桌面走系统保存对话框。 */
@Composable
expect fun rememberBytesFileSaver(onSaved: (Boolean) -> Unit): BytesFileSaver
