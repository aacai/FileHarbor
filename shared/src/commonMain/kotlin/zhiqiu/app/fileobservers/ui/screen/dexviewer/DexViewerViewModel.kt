package zhiqiu.app.fileobservers.ui.screen.dexviewer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import zhiqiu.app.fileobservers.core.util.DexClassInfo
import zhiqiu.app.fileobservers.core.util.DexPackageNode
import zhiqiu.app.fileobservers.core.util.DexParser
import java.io.File

data class DexViewerState(
    val dexFiles: List<String> = emptyList(),
    val selectedDexFiles: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val packageTree: DexPackageNode? = null,
    val classes: List<DexClassInfo> = emptyList(),
    val currentTab: DexTab = DexTab.BROWSE,
    val error: String? = null,
    val isSelectionMode: Boolean = false,
    val selectedClassNames: Set<String> = emptySet()
)

enum class DexTab(val label: String) {
    BROWSE("Browse"),
    RECENT("Recent"),
    SEARCH("Search");
}

class DexViewerViewModel : ViewModel() {

    private val _state = MutableStateFlow(DexViewerState())
    val state: StateFlow<DexViewerState> = _state.asStateFlow()

    fun setDexFiles(files: List<String>) {
        _state.value = _state.value.copy(
            dexFiles = files,
            selectedDexFiles = files.toSet()
        )
    }

    fun toggleDexFileSelection(filePath: String) {
        val current = _state.value.selectedDexFiles.toMutableSet()
        if (current.contains(filePath)) {
            current.remove(filePath)
        } else {
            current.add(filePath)
        }
        _state.value = _state.value.copy(selectedDexFiles = current)
    }

    fun startParsing() {
        val selectedFiles = _state.value.selectedDexFiles
        if (selectedFiles.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            _state.value = _state.value.copy(isLoading = true, error = null)
            runCatching {
                val files = selectedFiles.map { File(it) }
                val classes = DexParser.parse(files)
                val tree = DexParser.buildPackageTree(classes)
                _state.value = _state.value.copy(
                    isLoading = false,
                    classes = classes,
                    packageTree = tree
                )
            }.onFailure {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = it.message
                )
            }
        }
    }

    fun setTab(tab: DexTab) {
        _state.value = _state.value.copy(currentTab = tab)
    }

    fun saveDecompiled() {
        // TODO: Implement save functionality
    }

    fun enterSelectionMode(initialClass: DexClassInfo) {
        _state.value = _state.value.copy(
            isSelectionMode = true,
            selectedClassNames = setOf(initialClass.fullName)
        )
    }

    fun exitSelectionMode() {
        _state.value = _state.value.copy(
            isSelectionMode = false,
            selectedClassNames = emptySet()
        )
    }

    fun toggleClassSelection(cls: DexClassInfo) {
        val current = _state.value.selectedClassNames.toMutableSet()
        if (current.contains(cls.fullName)) {
            current.remove(cls.fullName)
        } else {
            current.add(cls.fullName)
        }
        if (current.isEmpty()) {
            _state.value = _state.value.copy(isSelectionMode = false, selectedClassNames = emptySet())
        } else {
            _state.value = _state.value.copy(selectedClassNames = current)
        }
    }

    fun deleteSelectedClasses() {
        val selected = _state.value.selectedClassNames
        if (selected.isEmpty()) return

        val remainingClasses = _state.value.classes.filter { it.fullName !in selected }
        val tree = if (remainingClasses.isNotEmpty()) {
            DexParser.buildPackageTree(remainingClasses)
        } else {
            null
        }
        _state.value = _state.value.copy(
            classes = remainingClasses,
            packageTree = tree,
            isSelectionMode = false,
            selectedClassNames = emptySet()
        )
    }
}