package zhiqiu.app.fileobservers.ui.screen.iranalyzer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.util.IrAnalyzer
import zhiqiu.app.fileobservers.core.util.IrClassData
import zhiqiu.app.fileobservers.core.util.IrMethodData

data class IrAnalysisState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val classData: IrClassData? = null,
    val selectedMethodSignature: String? = null,
    val selectedMethodData: IrMethodData? = null,
    val selectedBlockId: Int? = null,
    val activeTab: IrTab = IrTab.CFG
)

enum class IrTab {
    CFG,
    STATS,
    REFERENCES
}

class IrAnalysisViewModel : ViewModel() {

    private val _state = MutableStateFlow(IrAnalysisState())
    val state: StateFlow<IrAnalysisState> = _state.asStateFlow()

    fun loadClass(dexPath: String, className: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    IrAnalyzer.analyzeClass(dexPath, className)
                }
            }
            result.onSuccess { classData ->
                val firstMethod = classData.methods.firstOrNull {
                    it.basicBlocks.isNotEmpty()
                } ?: classData.methods.firstOrNull()

                _state.value = _state.value.copy(
                    isLoading = false,
                    classData = classData,
                    selectedMethodSignature = firstMethod?.methodSignature
                )

                firstMethod?.let { selectMethod(it) }
            }.onFailure { e ->
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = e.message ?: "Unknown error"
                )
            }
        }
    }

    fun selectMethod(method: IrMethodData) {
        _state.value = _state.value.copy(
            selectedMethodSignature = method.methodSignature,
            selectedMethodData = method,
            selectedBlockId = null
        )
    }

    fun selectBlock(blockId: Int) {
        val current = _state.value.selectedBlockId
        _state.value = _state.value.copy(
            selectedBlockId = if (current == blockId) null else blockId
        )
    }

    fun setActiveTab(tab: IrTab) {
        _state.value = _state.value.copy(activeTab = tab)
    }
}
