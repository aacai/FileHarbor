package zhiqiu.app.fileobservers.ui.screen.quicknote

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 跨页面共享的草稿状态。即便用户离开速记页面，再次进入时草稿内容仍然保留。
 */
object QuickNoteDraft {
    private val _text = MutableStateFlow("")
    val text: StateFlow<String> = _text.asStateFlow()

    fun updateText(value: String) { _text.value = value }
    fun clear() { _text.value = "" }
}

class QuickNoteViewModel : ViewModel() {

    val text: StateFlow<String> = QuickNoteDraft.text

    fun updateText(value: String) = QuickNoteDraft.updateText(value)

    fun clearDraft() = QuickNoteDraft.clear()

    fun saveToFile(
        directory: String,
        fileName: String,
        content: String,
        onResult: (success: Boolean, message: String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                require(fileName.isNotBlank()) { "文件名不能为空" }
                val dir = File(directory).also { if (!it.exists()) it.mkdirs() }
                require(dir.isDirectory) { "保存路径不是目录" }
                val safeName = if (fileName.contains('.')) fileName else "$fileName.txt"
                val target = File(dir, safeName)
                target.writeText(content)
                true to target.absolutePath
            }.getOrElse { false to (it.message ?: "未知错误") }
            withContext(Dispatchers.Main) { onResult(result.first, result.second) }
        }
    }
}
