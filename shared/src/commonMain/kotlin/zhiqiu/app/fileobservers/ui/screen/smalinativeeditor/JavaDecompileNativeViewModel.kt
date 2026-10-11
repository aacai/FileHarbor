package zhiqiu.app.fileobservers.ui.screen.smalinativeeditor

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


import java.io.File
import zhiqiu.codeeditor.EditorLanguage
import zhiqiu.codeeditor.EditorSession
import zhiqiu.codeeditor.NativeEditorViewModel

/**
 * 原生编辑器版 Java 反编译 ViewModel（对应 smalieditor 包的 [zhiqiu.app.fileobservers.ui.screen.smalieditor.JavaDecompileViewModel]）。
 *
 * 反编译与资源注释逻辑完全一致，仅把展示层从 TextEditorViewModel 换成 [NativeEditorViewModel]：
 * 通过 [NativeEditorViewModel.loadContent] 以只读方式把反编译结果载入原生编辑器。
 */
data class JavaDecompileNativeState(
    val isDecompiling: Boolean = false,
    val error: String? = null,
    val rawJavaCode: String? = null,
    val fileName: String = "",
    val annotateResources: Boolean = false
)

class JavaDecompileNativeViewModel(
    private val nativeEditorViewModel: NativeEditorViewModel
) : ViewModel() {

    private val _state = MutableStateFlow(JavaDecompileNativeState())
    val state: StateFlow<JavaDecompileNativeState> = _state.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private var apkPath: String? = null

    fun decompile(
        dexPath: String,
        className: String,
        type: DecompilerUtils.DecompilerType,
        jadxMode: DecompilerUtils.JadxMode,
        apkPath: String? = null,
        // 上次离开这个类时的浏览位置（只读生成内容，没有草稿可恢复）
        session: EditorSession? = null,
    ) {
        if (_state.value.isDecompiling) return
        this.apkPath = apkPath

        viewModelScope.launch {
            _state.value = _state.value.copy(isDecompiling = true, error = null)
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val dexFile = File(dexPath)
                    when (type) {
                        DecompilerUtils.DecompilerType.JADX ->
                            DecompilerUtils.decompileWithJadx(dexFile, className, jadxMode)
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
                applyDisplayContent(showToast = false, session = session)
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
        applyDisplayContent(showToast = true)
    }

    private fun applyDisplayContent(
        showToast: Boolean,
        session: EditorSession? = null,
    ) {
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

            nativeEditorViewModel.loadContent(
                content,
                state.fileName,
                EditorLanguage.Java,
                readOnly = true,
                session = session,
            )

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
