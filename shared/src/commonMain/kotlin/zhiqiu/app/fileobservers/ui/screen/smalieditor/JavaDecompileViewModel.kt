package zhiqiu.app.fileobservers.ui.screen.smalieditor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.util.DecompilerUtils
import zhiqiu.app.fileobservers.core.util.JavaResourceAnnotator
import zhiqiu.app.fileobservers.core.util.ResourceIdResolver
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel
import java.io.File

data class JavaDecompileState(
    val isDecompiling: Boolean = false,
    val error: String? = null,
    val rawJavaCode: String? = null,
    val fileName: String = "",
    val annotateResources: Boolean = false
)

class JavaDecompileViewModel(
    val editorViewModel: TextEditorViewModel
) : ViewModel() {

    private val _state = MutableStateFlow(JavaDecompileState())
    val state: StateFlow<JavaDecompileState> = _state.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private var apkPath: String? = null

    fun decompile(
        dexPath: String,
        className: String,
        type: DecompilerUtils.DecompilerType,
        jadxMode: DecompilerUtils.JadxMode,
        apkPath: String? = null
    ) {
        if (_state.value.isDecompiling) return
        this.apkPath = apkPath

        viewModelScope.launch {
            _state.value = _state.value.copy(isDecompiling = true, error = null)
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val dexFile = File(dexPath)
                    when (type) {
                        DecompilerUtils.DecompilerType.JADX -> DecompilerUtils.decompileWithJadx(dexFile, className, jadxMode)
                    }
                }
            }
            result.onSuccess { javaCode ->
                val simpleName = className.removePrefix("L").removeSuffix(";").substringAfterLast('/')
                val fileName = "$simpleName.java"
                _state.value = _state.value.copy(
                    isDecompiling = false,
                    rawJavaCode = javaCode,
                    fileName = fileName
                )
                applyDisplayContent(showToast = false, isInitialLoad = true)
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

    fun setAnnotateResources(enabled: Boolean) {
        if (_state.value.annotateResources == enabled) return
        _state.value = _state.value.copy(annotateResources = enabled)
        applyDisplayContent(showToast = true, isInitialLoad = false)
    }

    private fun applyDisplayContent(showToast: Boolean, isInitialLoad: Boolean) {
        val state = _state.value
        val raw = state.rawJavaCode ?: return
        if (state.fileName.isBlank()) return

        viewModelScope.launch {
            val content = if (state.annotateResources) {
                val path = apkPath
                if (path != null) {
                    withContext(Dispatchers.IO) {
                        val map = ResourceIdResolver.resolveFromApk(path)
                        JavaResourceAnnotator.annotate(raw, map)
                    }
                } else {
                    raw
                }
            } else {
                raw
            }

            if (isInitialLoad || editorViewModel.state.value.fileName.isBlank()) {
                editorViewModel.loadContent(content, state.fileName, readOnly = true)
            } else {
                editorViewModel.replaceContent(content)
            }

            if (showToast) {
                val message = buildAnnotateToastMessage(state.annotateResources, content, apkPath)
                _toastEvents.tryEmit(message)
            }
        }
    }

    private fun buildAnnotateToastMessage(
        enabled: Boolean,
        content: String,
        apkPath: String?
    ): String {
        if (!enabled) return "已关闭资源 ID 注释"
        if (apkPath == null) return "未找到 APK，无法解析资源"
        val count = JavaResourceAnnotator.countAnnotations(content)
        return if (count > 0) "已开启资源 ID 注释，共 $count 处" else "已开启资源 ID 注释，未找到可标注的资源"
    }
}
