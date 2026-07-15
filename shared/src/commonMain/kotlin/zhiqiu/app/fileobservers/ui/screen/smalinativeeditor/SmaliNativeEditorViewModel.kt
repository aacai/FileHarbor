package zhiqiu.app.fileobservers.ui.screen.smalinativeeditor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.util.DexParser
import zhiqiu.app.fileobservers.core.util.SmaliCodeHelper
import zhiqiu.app.fileobservers.core.util.SmaliMember
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexEditSession
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.EditorLanguage
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorEvent
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorViewModel
import java.io.File

data class SmaliNativeEditorState(
    val dexPath: String = "",
    val className: String = "",
    val members: List<SmaliMember> = emptyList(),
)

/**
 * 基于原生编辑器（[NativeEditorViewModel]）的 smali 编辑视图模型。
 * 复用 dex 读写逻辑：从 dex 提取 smali 载入原生编辑器，保存时将全文写回 dex。
 */
class SmaliNativeEditorViewModel(
    val nativeViewModel: NativeEditorViewModel,
) : ViewModel() {

    private val _state = MutableStateFlow(SmaliNativeEditorState())
    val state: StateFlow<SmaliNativeEditorState> = _state.asStateFlow()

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
                nativeViewModel.loadContent(content, "$simpleName.smali", EditorLanguage.Smali, readOnly = false)
                parseMembers(content)
            }.onFailure {
                nativeViewModel.loadContent("", "error.smali", EditorLanguage.Smali, readOnly = true)
                _state.value = _state.value.copy(members = emptyList())
            }
        }
    }

    private fun parseMembers(content: String) {
        _state.value = _state.value.copy(members = SmaliCodeHelper.parseMembers(content))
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
                    val content = nativeViewModel.getText()
                    if (content.isBlank()) return@withContext false
                    DexParser.saveSmaliToDex(File(dexPath), className, content)
                    true
                }
            }
            result.onSuccess { success ->
                if (success) {
                    nativeViewModel.markAsSaved()
                    DexEditSession.notifyModified(dexPath)
                }
                onComplete(success)
            }.onFailure {
                it.printStackTrace()
                onComplete(false)
            }
        }
    }

    /** 将光标定位到指定行（0-based），原生编辑器会自动滚动到该行。 */
    fun goToLine(line: Int) {
        nativeViewModel.onEvent(NativeEditorEvent.CursorMoved(line, 0))
    }
}
