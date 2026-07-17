package zhiqiu.app.fileobservers.ui.screen.apkextractor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.util.ApkDecompileExporter
import zhiqiu.app.fileobservers.core.util.ApkDecompileExporter.ApkExportResult

data class ApkDecompileState(
        val isDecompiling: Boolean = false,
        val result: ApkExportResult? = null,
        val currentOperation: String = "",
        val processedFiles: Int = 0,
        val totalFiles: Int = 0
)

class ApkDecompileViewModel : ViewModel() {

    private val _state = MutableStateFlow(ApkDecompileState())
    val state: StateFlow<ApkDecompileState> = _state.asStateFlow()

    private var job: Job? = null

    fun decompile(
            apkPath: String,
            appName: String,
            baseDir: String,
            options: ApkDecompileExporter.ExportOptions = ApkDecompileExporter.ExportOptions(),
            onDone: (ApkExportResult) -> Unit = {}
    ) {
        if (_state.value.isDecompiling) return
        _state.update {
            it.copy(
                    isDecompiling = true,
                    result = null,
                    currentOperation = "",
                    processedFiles = 0,
                    totalFiles = 0
            )
        }
        val progressCallback =
                ApkDecompileExporter.ProgressCallback { currentOperation, processedFiles, totalFiles
                    ->
                    _state.update {
                        it.copy(
                                currentOperation = currentOperation,
                                processedFiles = processedFiles,
                                totalFiles = totalFiles
                        )
                    }
                }
        job =
                viewModelScope.launch {
                    val result =
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    ApkDecompileExporter.export(
                                            apkPath,
                                            appName,
                                            baseDir,
                                            options = options,
                                            progressCallback = progressCallback
                                    )
                                }
                            }
                                    .getOrElse {
                                        ApkExportResult(
                                                success = false,
                                                message = it.message ?: it::class.java.name
                                        )
                                    }
                    if (!isActive) return@launch // 已取消，丢弃结果，不再弹结果卡片
                    _state.update {
                        it.copy(
                                isDecompiling = false,
                                result = result,
                                currentOperation = "",
                                processedFiles = 0,
                                totalFiles = 0
                        )
                    }
                    onDone(result)
                }
    }

    /** 软取消：立即关闭进度对话框并把标记置回；底层 IO 任务跑完其结果会被丢弃。 */
    fun cancel() {
        job?.cancel()
        job = null
        _state.update {
            it.copy(
                    isDecompiling = false,
                    result = null,
                    currentOperation = "",
                    processedFiles = 0,
                    totalFiles = 0
            )
        }
    }

    fun clearResult() {
        _state.value = _state.value.copy(result = null)
    }
}
