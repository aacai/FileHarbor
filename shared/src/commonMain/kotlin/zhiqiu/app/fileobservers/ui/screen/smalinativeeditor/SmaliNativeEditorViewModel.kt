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
import zhiqiu.app.fileobservers.core.util.DexParser
import zhiqiu.app.fileobservers.core.util.DexParser.beginDexEdit
import zhiqiu.app.fileobservers.core.util.DexParser.clearDexEditContext
import zhiqiu.app.fileobservers.core.util.ResourceIdResolver
import zhiqiu.app.fileobservers.core.util.ResourceInfo
import zhiqiu.app.fileobservers.core.util.SmaliCodeHelper
import zhiqiu.app.fileobservers.core.util.SmaliMember
import zhiqiu.app.fileobservers.core.util.SmaliResourceAnnotator
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexEditSession



import java.io.File
import zhiqiu.codeeditor.EditorLanguage
import zhiqiu.codeeditor.EditorSession
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.codeeditor.NativeEditorViewModel

data class SmaliNativeEditorState(
    val dexPath: String = "",
    val className: String = "",
    val members: List<SmaliMember> = emptyList(),
    val annotateResources: Boolean = false,
    /** 是否具备资源注释能力（关联到 APK 且解析出资源）。无能力时按钮置灰。 */
    val annotateEnabled: Boolean = false,
    val apkPath: String? = null,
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

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    /** 从 dex 取出的原始 smali 文本，是保存回 dex 的唯一真相（永不含资源注释）。 */
    private var rawSmali: String = ""
    private var resMap: Map<Int, ResourceInfo> = emptyMap()

    fun loadSmaliFromDex(
        dexPath: String,
        className: String,
        // 上次离开该类时的浏览位置；生成的 smali 另有真相来源（dex 编辑缓存），不带文本草稿
        session: EditorSession? = null,
    ) {
        _state.value = _state.value.copy(dexPath = dexPath, className = className)
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val content = DexParser.extractSmaliCode(File(dexPath), className)
                    // 预加载 dex 类映射缓存，使后续保存无需全量重读/重排整包 dex
                    beginDexEdit(File(dexPath))
                    val apk = ResourceIdResolver.findApkForDex(dexPath)
                    val map = apk?.let { ResourceIdResolver.resolveFromApk(it) } ?: emptyMap()
                    Triple(content, apk, map)
                }
            }
            result.onSuccess { (content, apk, map) ->
                rawSmali = content
                resMap = map
                val canAnnotate = apk != null && map.isNotEmpty()
                _state.value = _state.value.copy(
                    apkPath = apk,
                    annotateEnabled = canAnnotate,
                    annotateResources = canAnnotate, // FR-008 满足条件默认开启
                )
                val simpleName = className.removePrefix("L").removeSuffix(";").substringAfterLast('/')
                val display = buildDisplayContent(canAnnotate)
                nativeViewModel.loadContent(
                    display,
                    "$simpleName.smali",
                    EditorLanguage.Smali,
                    readOnly = false,
                    session = session,
                )
                parseMembers(content)
            }.onFailure {
                rawSmali = ""
                resMap = emptyMap()
                nativeViewModel.loadContent("", "error.smali", EditorLanguage.Smali, readOnly = true)
                _state.value = _state.value.copy(
                    members = emptyList(),
                    annotateResources = false,
                    annotateEnabled = false,
                    apkPath = null,
                )
            }
        }
    }

    private fun parseMembers(content: String) {
        _state.value = _state.value.copy(members = SmaliCodeHelper.parseMembers(content))
    }

    private fun buildDisplayContent(annotate: Boolean): String =
        if (annotate && resMap.isNotEmpty()) {
            runCatching { SmaliResourceAnnotator.annotate(rawSmali, resMap) }.getOrDefault(rawSmali)
        } else {
            rawSmali
        }

    /** 切换资源 ID 注释开关，重算展示文本（保留 rawSmali 基线）。 */
    fun setAnnotateResources(enabled: Boolean) {
        if (_state.value.annotateResources == enabled) return
        if (!_state.value.annotateEnabled) return
        _state.value = _state.value.copy(annotateResources = enabled)
        viewModelScope.launch {
            val display = withContext(Dispatchers.IO) { buildDisplayContent(enabled) }
            val fileName = nativeViewModel.state.value.fileName
            nativeViewModel.loadContent(display, fileName, EditorLanguage.Smali, readOnly = false)
            _toastEvents.tryEmit(buildAnnotateToastMessage(enabled, display))
        }
    }

    /** 用户开始编辑后调用：注释与编辑互斥（FR-006），关闭并禁用注释开关，保留当前缓冲内容。 */
    fun onEditStarted() {
        if (!_state.value.annotateResources && !_state.value.annotateEnabled) return
        _state.value = _state.value.copy(annotateResources = false, annotateEnabled = false)
    }

    private fun buildAnnotateToastMessage(enabled: Boolean, content: String): String {
        if (!enabled) return "已关闭资源 ID 注释"
        val count = SmaliResourceAnnotator.countAnnotations(content)
        return if (count > 0) "已开启资源 ID 注释，共 $count 处" else "已开启资源 ID 注释，未找到可标注的资源"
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
                    // 保存前剥离资源注释，注释永不写回 dex（FR-005）
                    val content = SmaliResourceAnnotator.stripAnnotations(nativeViewModel.getText())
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

    /** ViewModel 销毁时释放 dex 编辑会话缓存（内存与临时目录）。 */
    override fun onCleared() {
        val dexPath = _state.value.dexPath
        if (dexPath.isNotBlank()) clearDexEditContext(dexPath)
        super.onCleared()
    }
}
