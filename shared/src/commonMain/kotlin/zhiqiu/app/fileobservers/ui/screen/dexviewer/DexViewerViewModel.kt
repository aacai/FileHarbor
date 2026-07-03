package zhiqiu.app.fileobservers.ui.screen.dexviewer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.archive.ArchiveManager
import zhiqiu.app.fileobservers.core.util.ApkSigner
import zhiqiu.app.fileobservers.core.util.DexBackupManager
import zhiqiu.app.fileobservers.core.util.DexClassInfo
import zhiqiu.app.fileobservers.core.util.DexPackageNode
import zhiqiu.app.fileobservers.core.util.DexParser
import zhiqiu.app.fileobservers.currentTimeMillis
import zhiqiu.app.fileobservers.data.ApkSignSchemeConfig
import zhiqiu.app.fileobservers.data.KeystoreInfo
import java.io.File

data class DexSaveTaskState(
    val title: String,
    /** 0–100 为确定进度，-1 为不确定进度 */
    val progress: Int = 0
)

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
    val archiveContext: DexArchiveContext? = null,
    val modifiedDexFiles: Set<String> = emptySet(),
    val saveTask: DexSaveTaskState? = null,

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

    fun setArchiveContext(context: DexArchiveContext?) {
        _state.value = _state.value.copy(archiveContext = context)
    }

    fun markDexModified(dexPath: String) {
        if (dexPath !in _state.value.modifiedDexFiles) {
            _state.value = _state.value.copy(modifiedDexFiles = _state.value.modifiedDexFiles + dexPath)
        }
    }

    fun hasModifications(): Boolean = _state.value.modifiedDexFiles.isNotEmpty()

    fun saveModifications(
        signScheme: ApkSignSchemeConfig,
        keystoreInfo: KeystoreInfo?,
        updatingDexTitle: String,
        signingApkTitle: String,
        onComplete: (Boolean) -> Unit
    ) {
        val modified = _state.value.modifiedDexFiles
        if (modified.isEmpty()) {
            onComplete(true)
            return
        }
        if (!signScheme.hasAnyEnabled && _state.value.archiveContext?.archivePath?.lowercase()?.endsWith(".apk") == true) {
            onComplete(false)
            return
        }
        val archiveContext = _state.value.archiveContext
        viewModelScope.launch {
            _state.value = _state.value.copy(
                saveTask = DexSaveTaskState(title = updatingDexTitle, progress = 0)
            )
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    if (archiveContext != null) {
                        val isApk = archiveContext.archivePath.lowercase().endsWith(".apk")
                        val replacements = modified.mapNotNull { dexPath ->
                            val entryPath = archiveContext.dexEntryPaths[dexPath] ?: return@mapNotNull null
                            entryPath to File(dexPath)
                        }.toMap()
                        if (replacements.isNotEmpty()) {
                            ArchiveManager.updateZipEntries(
                                archiveFile = File(archiveContext.archivePath),
                                replacements = replacements,
                                onProgress = { zipProgress ->
                                    val mapped = if (isApk) zipProgress * 65 / 100 else zipProgress
                                    _state.value = _state.value.copy(
                                        saveTask = DexSaveTaskState(
                                            title = updatingDexTitle,
                                            progress = mapped
                                        )
                                    )
                                },
                                shouldCancel = { false }
                            )
                        }
                        if (isApk) {
                            _state.value = _state.value.copy(
                                saveTask = DexSaveTaskState(title = signingApkTitle, progress = -1)
                            )
                            signApkInPlace(
                                apkFile = File(archiveContext.archivePath),
                                signScheme = signScheme,
                                keystoreInfo = keystoreInfo
                            )
                            _state.value = _state.value.copy(
                                saveTask = DexSaveTaskState(title = signingApkTitle, progress = 100)
                            )
                        }
                    }
                }
            }
            _state.value = _state.value.copy(
                saveTask = null,
                modifiedDexFiles = if (result.isSuccess) emptySet() else modified
            )
            if (result.isSuccess) {
                DexBackupManager.clear(modified)
            }
            onComplete(result.isSuccess)
        }
    }

    fun discardModifications(onComplete: () -> Unit) {
        val modified = _state.value.modifiedDexFiles
        if (modified.isEmpty()) {
            onComplete()
            return
        }
        val archiveContext = _state.value.archiveContext
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                for (dexPath in modified) {
                    if (!DexBackupManager.restore(dexPath) && archiveContext != null) {
                        val entryPath = archiveContext.dexEntryPaths[dexPath] ?: continue
                        ArchiveManager.extractSingleEntry(
                            archiveFile = File(archiveContext.archivePath),
                            entryPath = entryPath,
                            outputFile = File(dexPath)
                        )
                    }
                }
                DexBackupManager.clear(modified)
            }
            _state.value = _state.value.copy(modifiedDexFiles = emptySet())
            onComplete()
        }
    }

    fun saveDecompiled(
        signScheme: ApkSignSchemeConfig,
        keystoreInfo: KeystoreInfo?,
        updatingDexTitle: String,
        signingApkTitle: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        saveModifications(signScheme, keystoreInfo, updatingDexTitle, signingApkTitle, onComplete)
    }

    private fun signApkInPlace(
        apkFile: File,
        signScheme: ApkSignSchemeConfig,
        keystoreInfo: KeystoreInfo?
    ) {
        val signedApk = File(apkFile.parentFile, "${apkFile.nameWithoutExtension}_sign.${apkFile.extension}")
        ApkSigner.signApk(
            inputApk = apkFile.absolutePath,
            outputApk = signedApk.absolutePath,
            keystoreInfo = keystoreInfo,
            v1SigningEnabled = signScheme.v1Enabled,
            v2SigningEnabled = signScheme.v2Enabled,
            v3SigningEnabled = signScheme.v3Enabled
        )
        val backup = File(apkFile.parentFile, "${apkFile.name}.bak")
        apkFile.renameTo(backup)
        signedApk.renameTo(apkFile)
        backup.delete()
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