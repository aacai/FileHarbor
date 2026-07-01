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
import zhiqiu.app.fileobservers.currentTimeMillis
import java.io.File

enum class DexSearchType(val label: String) {
    CLASS("Class"),
    PACKAGE("Package"),
    METHOD("Method"),
    FIELD("Field");
}

data class DexSearchResult(
    val classInfo: DexClassInfo,
    val matchType: DexSearchType,
    val matchDetail: String = ""
)

data class RecentClassEntry(
    val className: String,
    val dexPath: String,
    val openTime: Long = currentTimeMillis()
) {
    companion object {
        private val _entries = mutableListOf<RecentClassEntry>()
        private val _flow = MutableStateFlow<List<RecentClassEntry>>(emptyList())

        val entriesFlow: StateFlow<List<RecentClassEntry>> = _flow.asStateFlow()

        fun addEntry(className: String, dexPath: String) {
            _entries.removeAll { it.className == className && it.dexPath == dexPath }
            _entries.add(0, RecentClassEntry(className = className, dexPath = dexPath))
            while (_entries.size > 50) _entries.removeAt(_entries.lastIndex)
            _flow.value = _entries.toList()
        }

        fun clearEntries() {
            _entries.clear()
            _flow.value = emptyList()
        }
    }
}

enum class RecentSortOrder { TIME, NAME }

data class DexViewerState(
    val dexFiles: List<String> = emptyList(),
    val selectedDexFiles: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val packageTree: DexPackageNode? = null,
    val classes: List<DexClassInfo> = emptyList(),

    val error: String? = null,
    val isSelectionMode: Boolean = false,
    val selectedClassNames: Set<String> = emptySet(),
    val searchQuery: String = "",
    val searchResults: List<DexSearchResult> = emptyList(),
    val selectedSearchTypes: Set<DexSearchType> = DexSearchType.entries.toSet(),
    val isSearchFocused: Boolean = false,
    val searchHistory: List<String> = emptyList(),
    val isCaseSensitive: Boolean = false,
    val isUseRegex: Boolean = false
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

    fun setSearchQuery(query: String) {
        _state.value = _state.value.copy(searchQuery = query)
        if (query.isBlank()) {
            _state.value = _state.value.copy(searchResults = emptyList())
        }
    }

    fun toggleSearchType(type: DexSearchType) {
        val current = _state.value.selectedSearchTypes.toMutableSet()
        if (current.contains(type)) {
            if (current.size > 1) current.remove(type)
        } else {
            current.add(type)
        }
        _state.value = _state.value.copy(selectedSearchTypes = current)
    }

    fun performSearch(
        query: String = _state.value.searchQuery,
        types: Set<DexSearchType> = _state.value.selectedSearchTypes,
        caseSensitive: Boolean = _state.value.isCaseSensitive,
        useRegex: Boolean = _state.value.isUseRegex
    ) {
        val classes = _state.value.classes
        if (query.isBlank() || classes.isEmpty() || types.isEmpty()) {
            _state.value = _state.value.copy(searchResults = emptyList())
            return
        }

        val results = mutableListOf<DexSearchResult>()

        for (cls in classes) {
            val packageName = cls.fullName
                .removePrefix("L")
                .removeSuffix(";")
                .replace('/', '.')
                .substringBeforeLast('.', missingDelimiterValue = "")

            if (DexSearchType.CLASS in types) {
                if (matches(cls.name, query, caseSensitive, useRegex) ||
                    matches(cls.fullName, query, caseSensitive, useRegex)
                ) {
                    results.add(DexSearchResult(cls, DexSearchType.CLASS, cls.fullName))
                }
            }
            if (DexSearchType.PACKAGE in types) {
                if (matches(packageName, query, caseSensitive, useRegex)) {
                    results.add(DexSearchResult(cls, DexSearchType.PACKAGE, packageName))
                }
            }
            if (DexSearchType.METHOD in types) {
                for (method in cls.methods) {
                    if (matches(method.name, query, caseSensitive, useRegex)) {
                        results.add(DexSearchResult(cls, DexSearchType.METHOD, method.name))
                    }
                }
            }
            if (DexSearchType.FIELD in types) {
                for (field in cls.fields) {
                    if (matches(field.name, query, caseSensitive, useRegex)) {
                        results.add(DexSearchResult(cls, DexSearchType.FIELD, field.name))
                    }
                }
            }
        }

        _state.value = _state.value.copy(searchResults = results)
    }

    fun setSearchFocused(focused: Boolean) {
        _state.value = _state.value.copy(isSearchFocused = focused)
    }

    fun setCaseSensitive(caseSensitive: Boolean) {
        _state.value = _state.value.copy(isCaseSensitive = caseSensitive)
    }

    fun setUseRegex(useRegex: Boolean) {
        _state.value = _state.value.copy(isUseRegex = useRegex)
    }

    fun addSearchHistory(query: String) {
        if (query.isBlank()) return
        val current = _state.value.searchHistory.toMutableList()
        current.remove(query)
        current.add(0, query)
        _state.value = _state.value.copy(searchHistory = current.take(20))
    }

    fun validateRegex(pattern: String): Boolean {
        return try {
            Regex(pattern)
            true
        } catch (e: Exception) {
            false
        }
    }
}

private fun matches(target: String, query: String, caseSensitive: Boolean, useRegex: Boolean): Boolean {
    return if (useRegex) {
        try {
            val regex = if (caseSensitive) Regex(query) else Regex("(?i)$query")
            regex.containsMatchIn(target)
        } catch (e: Exception) {
            false
        }
    } else if (caseSensitive) {
        target.contains(query)
    } else {
        target.contains(query, ignoreCase = true)
    }
}