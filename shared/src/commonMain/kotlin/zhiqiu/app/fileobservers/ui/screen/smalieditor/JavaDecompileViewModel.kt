package zhiqiu.app.fileobservers.ui.screen.smalieditor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.util.DecompilerUtils
import zhiqiu.app.fileobservers.core.util.DexParser
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel
import java.io.File

data class JavaDecompileState(
    val isDecompiling: Boolean = false,
    val error: String? = null
)

class JavaDecompileViewModel(
    val editorViewModel: TextEditorViewModel
) : ViewModel() {

    private val _state = MutableStateFlow(JavaDecompileState())
    val state: StateFlow<JavaDecompileState> = _state.asStateFlow()

    fun decompile(
        dexPath: String,
        className: String,
        type: DecompilerUtils.DecompilerType,
        jadxMode: DecompilerUtils.JadxMode
    ) {
        if (_state.value.isDecompiling) return

        viewModelScope.launch {
            _state.value = _state.value.copy(isDecompiling = true, error = null)
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val dexFile = File(dexPath)
                    when (type) {
                        DecompilerUtils.DecompilerType.JADX -> DecompilerUtils.decompileWithJadx(dexFile, className, jadxMode)
                        DecompilerUtils.DecompilerType.VINEFLOWER -> DecompilerUtils.decompileWithVineflower(dexFile, className)
                    }
                }
            }
            result.onSuccess { javaCode ->
                val simpleName = className.removePrefix("L").removeSuffix(";").substringAfterLast('/')
                editorViewModel.loadContent(javaCode, "$simpleName.java", readOnly = true)
                _state.value = _state.value.copy(isDecompiling = false)
            }.onFailure { e ->
                _state.value = _state.value.copy(
                    isDecompiling = false,
                    error = buildString {
                        appendLine(e.message ?: e::class.java.name)
                        append(e.stackTraceToString())
                    }
                )
            }
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }
}