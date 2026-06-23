package zhiqiu.app.fileobservers.ui.screen.smalieditor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.util.DexParser
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel
import java.io.File
import kotlin.coroutines.resume

data class SmaliEditorState(
    val dexPath: String = "",
    val className: String = ""
)

class SmaliEditorViewModel(
    val editorViewModel: TextEditorViewModel
) : ViewModel() {

    private val _state = MutableStateFlow(SmaliEditorState())
    val state: StateFlow<SmaliEditorState> = _state.asStateFlow()

    fun loadSmaliFromDex(dexPath: String, className: String) {
        _state.value = _state.value.copy(dexPath = dexPath, className = className)
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    DexParser.extractSmaliCode(File(dexPath), className)
                }
            }
            result.onSuccess { content ->
                val simpleName = className.removePrefix("L").removeSuffix(";").substringAfterLast('/')
                editorViewModel.loadContent(content, "$simpleName.smali", readOnly = false)
            }.onFailure {
                editorViewModel.loadContent("", "error.smali", readOnly = true)
            }
        }
    }

    fun saveSmaliToDex(onComplete: (Boolean) -> Unit) {
        val dexPath = _state.value.dexPath
        val className = _state.value.className
        if (dexPath.isBlank() || className.isBlank()) {
            onComplete(false)
            return
        }

        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val content = getEditorContentSuspend() ?: return@withContext false
                    if (content.isBlank()) return@withContext false
                    DexParser.saveSmaliToDex(File(dexPath), className, content)
                    true
                }
            }
            result.onSuccess { onComplete(it) }
                .onFailure {
                    it.printStackTrace()
                    onComplete(false)
                }
        }
    }

    private suspend fun getEditorContentSuspend(): String? {
        return suspendCancellableCoroutine { cont ->
            editorViewModel.getCurrentContent { content ->
                cont.resume(content)
            }
        }
    }
}