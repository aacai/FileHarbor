package zhiqiu.app.fileobservers.ui.screen.dexviewer

import androidx.collection.MutableScatterMap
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
import zhiqiu.app.fileobservers.core.util.DexParseProgressInfo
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

enum class DexParsePhase { IDLE, LOADING, PARSING, BUILDING, DONE }

data class DexParseProgress(
    val phase: DexParsePhase,
    val fileName: String,
    val fileIndex: Int,
    val totalFiles: Int,
    val parsed: Int,
    val total: Int,
    val percent: Int
)

enum class DexSearchType {
    CODE,
    METHOD,
    FIELD,
    INTEGER;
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
    val parseProgress: DexParseProgress? = null,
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
    val isUseRegex: Boolean = false,
    val selectedSearchPackages: Set<String> = emptySet()
)

enum class DexTab(val label: String) {
    BROWSE("Browse"),
    RECENT("Recent"),
    SEARCH("Search");
}

class DexViewerViewModel : ViewModel() {

    companion object {
        /** 解析结果缓存：以 dex 文件集合为键，避免从 smali 编辑器返回时整树重新解析（reload）。 */
        private val parseCache = MutableScatterMap<String, CachedParseResult>()

        private data class CachedParseResult(
            val classes: List<DexClassInfo>,
            val packageTree: DexPackageNode?,
            val modifiedDexFiles: Set<String>,
            val selectedSearchPackages: Set<String>,
        )

        private fun cacheKey(dexFiles: Set<String>): String = dexFiles.sorted().joinToString("|")
    }

    private val _state = MutableStateFlow(DexViewerState())
    val state: StateFlow<DexViewerState> = _state.asStateFlow()

    private var lastParsePercent = -1
    private var lastParsePhase = ""

    private fun emitParseProgress(info: DexParseProgressInfo) {
        val percent = computeParsePercent(info)
        if (percent == lastParsePercent && info.phase == lastParsePhase) return
        lastParsePercent = percent
        lastParsePhase = info.phase
        _state.value = _state.value.copy(
            parseProgress = DexParseProgress(
                phase = when (info.phase) {
                    "loading" -> DexParsePhase.LOADING
                    "parsing" -> DexParsePhase.PARSING
                    "building" -> DexParsePhase.BUILDING
                    else -> DexParsePhase.IDLE
                },
                fileName = info.fileName,
                fileIndex = info.fileIndex,
                totalFiles = info.totalFiles,
                parsed = info.parsed,
                total = info.total,
                percent = percent
            )
        )
    }

    private fun computeParsePercent(info: DexParseProgressInfo): Int {
        val filesWeight = 95
        val fileSlot = if (info.totalFiles > 0) filesWeight / info.totalFiles else filesWeight
        return when (info.phase) {
            "loading" -> (info.fileIndex - 1) * fileSlot
            "parsing" -> {
                val base = (info.fileIndex - 1) * fileSlot
                val frac = if (info.total > 0) info.parsed.toFloat() / info.total else 1f
                (base + frac * fileSlot).toInt()
            }
            "building" -> filesWeight + 3
            else -> filesWeight
        }.coerceIn(0, 100)
    }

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

    fun setSelectedSearchPackages(packages: Set<String>) {
        _state.value = _state.value.copy(selectedSearchPackages = packages)
    }

    fun setSelectedSearchTypes(types: Set<DexSearchType>) {
        _state.value = _state.value.copy(selectedSearchTypes = types)
    }

    fun startParsing() {
        val selectedFiles = _state.value.selectedDexFiles
        if (selectedFiles.isEmpty()) return

        // 命中缓存：从 smali 编辑器返回时即时恢复，避免整树重新解析（reload）
        val cached = parseCache[cacheKey(selectedFiles)]
        if (cached != null) {
            _state.value = _state.value.copy(
                isLoading = false,
                error = null,
                parseProgress = null,
                classes = cached.classes,
                packageTree = cached.packageTree,
                modifiedDexFiles = cached.modifiedDexFiles,
                selectedSearchPackages = cached.selectedSearchPackages,
            )
            return
        }

        lastParsePercent = -1
        lastParsePhase = ""
        viewModelScope.launch(Dispatchers.IO) {
            _state.value = _state.value.copy(isLoading = true, error = null, parseProgress = null)
            runCatching {
                val files = selectedFiles.map { File(it) }
                val classes = DexParser.parse(files) { info ->
                    emitParseProgress(info)
                }
                val tree = DexParser.buildPackageTree(classes)
                val allPackages = mutableListOf<String>()
                collectAllSearchPackagePaths(tree, "", allPackages)
                parseCache[cacheKey(selectedFiles)] = CachedParseResult(
                    classes = classes,
                    packageTree = tree,
                    modifiedDexFiles = _state.value.modifiedDexFiles,
                    selectedSearchPackages = allPackages.toSet(),
                )
                _state.value = _state.value.copy(
                    isLoading = false,
                    parseProgress = null,
                    classes = classes,
                    packageTree = tree,
                    selectedSearchPackages = allPackages.toSet()
                )
            }.onFailure {
                _state.value = _state.value.copy(
                    isLoading = false,
                    parseProgress = null,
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
            val key = cacheKey(_state.value.selectedDexFiles)
            parseCache[key]?.let { parseCache[key] = it.copy(modifiedDexFiles = _state.value.modifiedDexFiles) }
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
                // dex 整体已重写，下次进入需重新解析以反映最新内容
                parseCache.remove(cacheKey(_state.value.selectedDexFiles))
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
            parseCache.remove(cacheKey(_state.value.selectedDexFiles))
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

        viewModelScope.launch(Dispatchers.IO) {
            val selectedPackages = _state.value.selectedSearchPackages
            val results = mutableListOf<DexSearchResult>()
            val needsSmali = DexSearchType.CODE in types || DexSearchType.INTEGER in types
            val integerTarget = if (DexSearchType.INTEGER in types) parseIntegerQuery(query) else null

            for (cls in classes) {
                val packageName = cls.fullName
                    .removePrefix("L")
                    .removeSuffix(";")
                    .replace('/', '.')
                    .substringBeforeLast('.', missingDelimiterValue = "")

                if (selectedPackages.isNotEmpty() && !isClassInSelectedSearchPackages(packageName, selectedPackages)) {
                    continue
                }

                val smali = if (needsSmali && cls.dexPath.isNotBlank()) {
                    runCatching {
                        DexParser.extractSmaliCode(File(cls.dexPath), cls.fullName.ifBlank { cls.name })
                    }.getOrNull()
                } else {
                    null
                }

                if (DexSearchType.CODE in types && smali != null) {
                    if (matches(smali, query, caseSensitive, useRegex)) {
                        results.add(DexSearchResult(cls, DexSearchType.CODE, query))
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
                if (DexSearchType.INTEGER in types && smali != null && integerTarget != null) {
                    findIntegerInSmali(smali, integerTarget)?.let { matchedLiteral ->
                        results.add(DexSearchResult(cls, DexSearchType.INTEGER, matchedLiteral))
                    }
                }
            }

            _state.value = _state.value.copy(searchResults = results)
        }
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

private fun collectAllSearchPackagePaths(node: DexPackageNode, currentPath: String, result: MutableList<String>) {
    for (child in node.children) {
        val childPath = if (currentPath.isEmpty()) child.name else "$currentPath.${child.name}"
        result.add(childPath)
        collectAllSearchPackagePaths(child, childPath, result)
    }
}

private fun isClassInSelectedSearchPackages(packageName: String, selectedPackages: Set<String>): Boolean {
    if (packageName.isBlank()) return false
    return selectedPackages.any { pkg ->
        packageName == pkg || packageName.startsWith("$pkg.")
    }
}

private fun parseIntegerQuery(query: String): Long? {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return null
    return try {
        when {
            trimmed.startsWith("-0x", ignoreCase = true) ->
                -trimmed.substring(3).toLong(16)
            trimmed.startsWith("0x", ignoreCase = true) ->
                trimmed.substring(2).toLong(16)
            trimmed.startsWith('-') ->
                trimmed.toLong()
            else ->
                trimmed.toLong()
        }
    } catch (_: Exception) {
        null
    }
}

private fun parseSmaliLiteral(literal: String): Long? {
    val value = literal.trim()
    if (value.isEmpty()) return null
    return try {
        when {
            value.startsWith("0x", ignoreCase = true) -> value.substring(2).toLong(16)
            value.endsWith('L') || value.endsWith('l') -> value.dropLast(1).toLong()
            else -> value.toLong()
        }
    } catch (_: Exception) {
        null
    }
}

private fun findIntegerInSmali(smali: String, target: Long): String? {
    for (line in smali.lines()) {
        val trimmed = line.trim()
        if (!trimmed.startsWith("const")) continue
        val valuePart = trimmed.substringAfterLast(',', missingDelimiterValue = "").trim()
        if (valuePart.isEmpty()) continue
        if (parseSmaliLiteral(valuePart) == target) {
            return valuePart
        }
    }
    return null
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