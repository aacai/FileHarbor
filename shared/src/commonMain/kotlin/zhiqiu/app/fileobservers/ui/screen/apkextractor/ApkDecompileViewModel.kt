package zhiqiu.app.fileobservers.ui.screen.apkextractor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.util.ApkDecompileExporter
import zhiqiu.app.fileobservers.core.util.ApkDecompileExporter.ApkExportResult

data class ApkDecompileState(
    val isDecompiling: Boolean = false,
    val result: ApkExportResult? = null
)

class ApkDecompileViewModel : ViewModel() {

    private val _state = MutableStateFlow(ApkDecompileState())
    val state: StateFlow<ApkDecompileState> = _state.asStateFlow()

    fun decompile(
        apkPath: String,
        appName: String,
        baseDir: String,
        onDone: (ApkExportResult) -> Unit = {}
    ) {
        if (_state.value.isDecompiling) return
        _state.value = _state.value.copy(isDecompiling = true, result = null)
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    ApkDecompileExporter.export(apkPath, appName, baseDir)
                }
            }.getOrElse {
                ApkExportResult(success = false, message = it.message ?: it::class.java.name)
            }
            _state.value = _state.value.copy(isDecompiling = false, result = result)
            onDone(result)
        }
    }

    fun clearResult() {
        _state.value = _state.value.copy(result = null)
    }
}
