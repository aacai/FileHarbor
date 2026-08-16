package zhiqiu.app.fileobservers.ui.screen.textdiff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import zhiqiu.app.fileobservers.core.diff.DiffResult
import zhiqiu.app.fileobservers.core.diff.MyersDiff
import zhiqiu.app.fileobservers.core.diff.SyncSide
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorState
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.NativeEditorViewModel

data class TextDiffUiState(
    val result: DiffResult? = null,
    val diffBlockCount: Int = 0,
    val currentBlock: Int = 0,
    val unifiedView: Boolean = false,
    val ignoreWhitespace: Boolean = false,
    val computing: Boolean = false,
    val scrollTarget: Pair<Int, Int>? = null,
    val lastEditedSide: SyncSide? = null,
)

sealed interface TextDiffEvent {
    data object Recompute : TextDiffEvent
    data object NextDiff : TextDiffEvent
    data object PrevDiff : TextDiffEvent
    data object ToggleView : TextDiffEvent
    data object ToggleIgnoreWhitespace : TextDiffEvent
}

/**
 * 纯协调器：合并两侧 NativeEditorState 的 contentRevision，去抖后后台重算 diff；
 * 承载导航状态（currentBlock / scrollTarget）。编辑/保存由两侧 NativeEditorViewModel 负责。
 */
class TextDiffViewModel(
    private val leftState: StateFlow<NativeEditorState>,
    private val rightState: StateFlow<NativeEditorState>,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TextDiffUiState())
    val uiState: StateFlow<TextDiffUiState> = _uiState.asStateFlow()

    /** 记录最近被同步写入的一侧，供工具栏 Undo/Redo 定向（FR-006）。 */
    fun noteEdited(side: SyncSide) {
        _uiState.value = _uiState.value.copy(lastEditedSide = side)
    }

    init {
        viewModelScope.launch {
            combine(leftState, rightState) { l, r -> l.contentRevision to r.contentRevision }
                .debounce(300)
                .collect { recompute() }
        }
    }

    fun onEvent(event: TextDiffEvent) {
        when (event) {
            TextDiffEvent.Recompute -> viewModelScope.launch { recompute() }
            TextDiffEvent.NextDiff -> step(+1)
            TextDiffEvent.PrevDiff -> step(-1)
            TextDiffEvent.ToggleView ->
                _uiState.value = _uiState.value.copy(unifiedView = !_uiState.value.unifiedView)
            TextDiffEvent.ToggleIgnoreWhitespace -> {
                _uiState.value = _uiState.value.copy(ignoreWhitespace = !_uiState.value.ignoreWhitespace)
                viewModelScope.launch { recompute() }
            }
        }
    }

    private fun step(delta: Int) {
        val count = _uiState.value.diffBlockCount
        if (count == 0) return
        val cur = _uiState.value.currentBlock
        val next = if (cur == 0) {
            if (delta > 0) 1 else count
        } else {
            val t = cur + delta
            when {
                t > count -> 1
                t < 1 -> count
                else -> t
            }
        }
        val block = _uiState.value.result?.blocks?.getOrNull(next - 1) ?: return
        val leftLine = block.leftRange.first.coerceAtLeast(0)
        val rightLine = block.rightRange.first.coerceAtLeast(0)
        _uiState.value = _uiState.value.copy(currentBlock = next, scrollTarget = leftLine to rightLine)
    }

    private suspend fun recompute() {
        val l = leftState.value.content.getLines()
        val r = rightState.value.content.getLines()
        val ignoreWs = _uiState.value.ignoreWhitespace
        _uiState.value = _uiState.value.copy(computing = true)
        val result = withTimeoutOrNull(3000) {
            withContext(defaultDispatcher) { MyersDiff.diff(l, r, ignoreWs) }
        } ?: MyersDiff.fastDiff(l, r)
        _uiState.value = _uiState.value.copy(
            result = result,
            computing = false,
            diffBlockCount = result.blocks.size,
            currentBlock = _uiState.value.currentBlock.coerceAtMost(result.blocks.size),
        )
    }

    fun consumeScrollTarget() {
        _uiState.value = _uiState.value.copy(scrollTarget = null)
    }
}
