package zhiqiu.app.fileobservers.ui.screen.arscviewer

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
import net.dongliu.apk.parser.parser.ResourceTableParser
import net.dongliu.apk.parser.struct.resource.ResourcePackage
import net.dongliu.apk.parser.struct.resource.ResourceTable
import net.dongliu.apk.parser.struct.resource.TypeSpec
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

data class ArscPackage(
    val id: Int,
    val name: String,
    val types: List<ArscType>
)

data class ArscType(
    val id: Int,
    val name: String,
    val entries: List<ArscEntry>
)

data class ArscEntry(
    val index: Int,
    val name: String,
    val resourceId: Int,
    val value: String,
    val isModified: Boolean = false
)

data class ArscEdit(
    val resourceId: Int,
    val originalValue: String,
    val newValue: String
)

data class ArscViewerState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val filePath: String = "",
    val fileName: String = "",
    val packages: List<ArscPackage> = emptyList(),
    val expandedPackages: Set<Int> = emptySet(),
    val expandedTypes: Set<String> = emptySet(),
    val selectedEntry: ArscEntry? = null,
    val selectedType: ArscType? = null,
    val selectedTypePkgId: Int = -1,
    val editingValue: String = "",
    val isEditing: Boolean = false,
    val isModified: Boolean = false,
    val isSaving: Boolean = false,
    val searchQuery: String = "",
    val activeTab: ArscTab = ArscTab.BROWSE,
    val isSelectionMode: Boolean = false,
    val selectedEntryIds: Set<Int> = emptySet(),
    val detailSubTab: ArscDetailSubTab = ArscDetailSubTab.TYPE_INFO,
    val previewContent: String? = null,
    val previewFilePath: String? = null,
    val previewLoading: Boolean = false,
)

enum class ArscDetailSubTab(val label: String) {
    TYPE_INFO("type-info"),
    TYPE_CONTENT("content")
}

/** 浏览 / 搜索；Detail 已去掉，点 content 直接进 XML 编辑页。 */
enum class ArscTab(val label: String) {
    BROWSE("Browse"),
    SEARCH("Search"),
}

class ArscViewerViewModel : ViewModel() {

    private val _state = MutableStateFlow(ArscViewerState())
    val state: StateFlow<ArscViewerState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<ArscEvent>(extraBufferCapacity = 5)
    val events: SharedFlow<ArscEvent> = _events.asSharedFlow()

    sealed class ArscEvent {
        data class SaveResult(val message: String) : ArscEvent()
    }

    private val edits = mutableMapOf<Int, ArscEdit>()
    private var resourceTable: ResourceTable? = null
    private var loadedFilePath: String = ""

    fun loadArscFile(path: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val file = File(path)
                    val buffer = ByteBuffer.wrap(file.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
                    val parser = ResourceTableParser(buffer)
                    parser.parse()
                    resourceTable = parser.resourceTable
                    val packages = buildPackages(parser.resourceTable)
                    Triple(file.name, path, packages)
                }
            }
            result.onSuccess { (name, filePath, packages) ->
                loadedFilePath = filePath
                _state.value = _state.value.copy(
                    isLoading = false,
                    fileName = name,
                    filePath = filePath,
                    packages = packages
                )
            }.onFailure { e ->
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = e.message ?: "Unknown error"
                )
            }
        }
    }

    private fun buildPackages(resourceTable: ResourceTable): List<ArscPackage> {
        val packages = mutableListOf<ArscPackage>()
        for (pkgId in listOf(127, 1, 2, 3, 126, 125)) {
            val pkg: ResourcePackage? = runCatching { resourceTable.getPackage(pkgId.toShort()) }.getOrNull()
            if (pkg == null) continue
            val types = mutableListOf<ArscType>()
            val typeSpecMap = pkg.typeSpecMap
            for ((typeId, typeSpec: TypeSpec) in typeSpecMap) {
                val typeName = typeSpec.name ?: "type_$typeId"
                val entries = mutableListOf<ArscEntry>()
                val resTypes = pkg.getTypes(typeId)
                if (resTypes != null && resTypes.isNotEmpty()) {
                    val type = resTypes[0]
                    val offsets = type.offsets
                    for (i in offsets.indices) {
                        if (offsets[i] == -1L) continue
                        val entry = type.getResourceEntry(i) ?: continue
                        val entryName = entry.key ?: "entry_$i"
                        val resId = (pkgId shl 24) or (typeId.toInt() shl 16) or i
                        val valueStr = runCatching { entry.toStringValue(resourceTable, Locale.getDefault()) }.getOrNull() ?: ""
                        val edit = edits[resId]
                        entries.add(ArscEntry(
                            index = i,
                            name = entryName,
                            resourceId = resId,
                            value = edit?.newValue ?: valueStr,
                            isModified = edit != null
                        ))
                    }
                }
                types.add(ArscType(id = typeId.toInt(), name = typeName, entries = entries))
            }
            packages.add(ArscPackage(id = pkgId, name = pkg.name ?: "", types = types))
        }
        return packages
    }

    fun togglePackage(pkgId: Int) {
        val current = _state.value.expandedPackages
        _state.value = _state.value.copy(
            expandedPackages = if (pkgId in current) current - pkgId else current + pkgId
        )
    }

    fun toggleType(typeKey: String) {
        val current = _state.value.expandedTypes
        _state.value = _state.value.copy(
            expandedTypes = if (typeKey in current) current - typeKey else current + typeKey
        )
    }

    fun selectEntry(entry: ArscEntry) {
        _state.value = _state.value.copy(
            selectedEntry = entry,
            isEditing = false,
            editingValue = "",
        )
    }

    /**
     * 记下当前编辑的 type（供 generate/refresh），不切换 Tab。
     * 真正编辑走 [ArscXmlEditorScreen]，不再进 Detail。
     */
    fun selectTypeForEdit(type: ArscType, pkgId: Int) {
        _state.value = _state.value.copy(
            selectedType = type,
            selectedTypePkgId = pkgId,
            selectedEntry = null,
            isEditing = false,
            editingValue = "",
            detailSubTab = ArscDetailSubTab.TYPE_CONTENT,
        )
    }

    fun selectType(type: ArscType, pkgId: Int, subTab: ArscDetailSubTab = ArscDetailSubTab.TYPE_INFO) {
        selectTypeForEdit(type, pkgId)
        _state.value = _state.value.copy(detailSubTab = subTab)
    }

    fun setDetailSubTab(tab: ArscDetailSubTab) {
        _state.value = _state.value.copy(detailSubTab = tab)
    }

    fun generateTypeInfoXml(): String {
        val type = _state.value.selectedType ?: return ""
        val sb = StringBuilder()
        sb.appendLine("<?xml version='1.0' encoding='utf-8' ?>")
        sb.appendLine("<type id=\"0x${Integer.toHexString(type.id)}\">")
        for (entry in type.entries) {
            sb.appendLine("    <entry id=\"0x${Integer.toHexString(entry.resourceId)}\" name=\"${escapeXml(entry.name)}\" />")
        }
        sb.append("</type>")
        return sb.toString()
    }

    fun generateTypeContentXml(forType: ArscType? = null): String {
        val type = forType ?: _state.value.selectedType ?: return ""
        val sb = StringBuilder()
        sb.appendLine("<?xml version='1.0' encoding='utf-8' ?>")
        sb.appendLine("<resources>")
        for (entry in type.entries) {
            val tag = type.name
            val escapedValue = escapeXml(entry.value)
            sb.appendLine("    <$tag name=\"${escapeXml(entry.name)}\">$escapedValue</$tag>")
        }
        sb.append("</resources>")
        return sb.toString()
    }

    private fun escapeXml(input: String): String {
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    private val CONTENT_XML_ENTRY_REGEX = Regex(
        """<([\w.-]+)\s+name\s*=\s*"([^"]*)"\s*>(.*?)</\1>""",
        RegexOption.DOT_MATCHES_ALL
    )

    /**
     * 从 type 内容 XML（形如 <tag name="x">value</tag>）中提取 name -> 值 映射。
     * 仅匹配完整成对的标签，残缺/乱码片段不会被匹配，解析天然安全。
     */
    private fun parseContentXmlValues(xml: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        CONTENT_XML_ENTRY_REGEX.findAll(xml).forEach { match ->
            val name = match.groupValues[2]
            val rawValue = match.groupValues[3]
            result[name] = unescapeXml(rawValue.trim())
        }
        return result
    }

    private fun unescapeXml(input: String): String {
        // 注意 &amp; 必须最后替换，否则其它实体中的 & 会被二次转义
        return input
            .replace("&apos;", "'")
            .replace("&quot;", "\"")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")
    }

    fun startEditing() {
        val entry = _state.value.selectedEntry ?: return
        _state.value = _state.value.copy(
            isEditing = true,
            editingValue = entry.value
        )
    }

    fun updateEditingValue(value: String) {
        _state.value = _state.value.copy(editingValue = value)
    }

    fun commitEdit() {
        val entry = _state.value.selectedEntry ?: return
        val newValue = _state.value.editingValue.trim()
        if (newValue == entry.value) {
            cancelEdit()
            return
        }
        edits[entry.resourceId] = ArscEdit(
            resourceId = entry.resourceId,
            originalValue = entry.value,
            newValue = newValue
        )
        _state.value = _state.value.copy(
            isEditing = false,
            isModified = true,
            editingValue = ""
        )
        refreshPackages()
    }

    fun cancelEdit() {
        _state.value = _state.value.copy(
            isEditing = false,
            editingValue = ""
        )
    }

    // region XML 整段编辑（样式可编辑）
    // 复用既有 edits 表与 saveEdits()/writeEditsToFile()，不新增二进制写逻辑。

    /**
     * 由独立编辑页（ArscXmlEditorScreen）调用：把用户编辑后的 content XML 解析为
     * name -> 值 映射，按 name 匹配回写各条目，更新 edits 表并刷新包列表与当前选中 type。
     */
    fun applyContentXmlEdit(type: ArscType, xml: String) {
        val parsed = parseContentXmlValues(xml)
        val nextEdits = edits.toMutableMap()
        for (entry in type.entries) {
            val newVal = parsed[entry.name]
            if (newVal != null && newVal != entry.value) {
                nextEdits[entry.resourceId] = ArscEdit(
                    resourceId = entry.resourceId,
                    originalValue = entry.value,
                    newValue = newVal
                )
            } else {
                // 应用后等于当前值（或未被解析到）→ 移除既有 edit，即支持回退
                nextEdits.remove(entry.resourceId)
            }
        }
        edits.clear()
        edits.putAll(nextEdits)
        _state.value = _state.value.copy(isModified = edits.isNotEmpty())
        refreshPackages()
    }

    /**
     * 编辑页返回后，用最新的包数据刷新当前选中的 type/entry，使详情页展示回写后的值。
     */
    fun refreshSelected() {
        val currentType = _state.value.selectedType ?: return
        val currentPkgId = _state.value.selectedTypePkgId
        val updatedType = _state.value.packages
            .firstOrNull { it.id == currentPkgId }
            ?.types?.firstOrNull { it.id == currentType.id }
        if (updatedType != null) {
            _state.value = _state.value.copy(selectedType = updatedType)
        }
    }
    // endregion

    fun undoLastEdit() {
        if (edits.isNotEmpty()) {
            edits.remove(edits.keys.last())
            _state.value = _state.value.copy(isModified = edits.isNotEmpty())
            refreshPackages()
        }
    }

    fun saveEdits() {
        if (edits.isEmpty()) return
        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true)
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    writeEditsToFile()
                }
            }
            if (result.isSuccess) {
                edits.clear()
                _state.value = _state.value.copy(
                    isSaving = false,
                    isModified = false
                )
                _events.tryEmit(ArscEvent.SaveResult("Saved"))
                refreshPackages()
            } else {
                _state.value = _state.value.copy(isSaving = false)
                _events.tryEmit(ArscEvent.SaveResult(result.exceptionOrNull()?.message ?: "Save failed"))
            }
        }
    }

    private fun writeEditsToFile() {
        val file = File(loadedFilePath)
        val bytes = file.readBytes()
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val parser = ResourceTableParser(buffer)
        parser.parse()

        for ((resId, edit) in edits) {
            val pkgId = (resId shr 24) and 0xFF
            val typeId = (resId shr 16) and 0xFF
            val entryIndex = resId and 0xFFFF

            val pkg = runCatching { parser.resourceTable.getPackage(pkgId.toShort()) }.getOrNull() ?: continue
            val types = pkg.getTypes(typeId.toShort())
            if (types.isNullOrEmpty()) continue
            val type = types[0]
            val entry = type.getResourceEntry(entryIndex) ?: continue

            val valueStr = edit.newValue
            val oldValueStr = edit.originalValue

            if (valueStr.startsWith("0x") || valueStr.all { it in '0'..'9' }) {
                val numValue = if (valueStr.startsWith("0x")) {
                    valueStr.removePrefix("0x").toLongOrNull(16) ?: continue
                } else {
                    valueStr.toLongOrNull() ?: continue
                }

                val resEntryOffset = findResourceEntryOffset(buffer, pkgId, typeId.toShort(), entryIndex)
                if (resEntryOffset > 0) {
                    val valueOffset = resEntryOffset + 8
                    buffer.position(valueOffset)
                    val size = buffer.short.toInt() and 0xFFFF
                    if (size == 8) {
                        buffer.position(valueOffset + 4)
                        buffer.putInt((numValue and 0xFFFFFFFFL).toInt())
                    }
                }
            } else {
                val strBytes = valueStr.toByteArray(Charsets.UTF_16LE)
                val oldStrBytes = oldValueStr.toByteArray(Charsets.UTF_16LE)
                if (strBytes.size == oldStrBytes.size) {
                    val strPoolBuffer = findStringInPool(buffer, oldValueStr)
                    if (strPoolBuffer != null) {
                        strPoolBuffer.put(strBytes)
                    }
                }
            }
        }

        file.writeBytes(bytes)
    }

    private fun findResourceEntryOffset(buffer: ByteBuffer, pkgId: Int, typeId: Short, entryIndex: Int): Int {
        return runCatching {
            var offset = 0
            while (offset < buffer.capacity() - 8) {
                buffer.position(offset)
                val chunkType = buffer.short.toInt() and 0xFFFF
                val chunkHeaderSize = buffer.short.toInt() and 0xFFFF
                val chunkSize = buffer.int

                if (chunkType == 0x0200) {
                    buffer.position(offset + 8)
                    val id = buffer.int
                    if (id and 0xFF == pkgId) {
                        var typeChunkOffset = offset + chunkSize
                        while (typeChunkOffset < buffer.capacity() - 8) {
                            buffer.position(typeChunkOffset)
                            val tcType = buffer.short.toInt() and 0xFFFF
                            val tcHeaderSize = buffer.short.toInt() and 0xFFFF
                            val tcSize = buffer.int

                            if (tcType == 0x0001) {
                                buffer.position(typeChunkOffset + 8)
                                val tid = buffer.get().toInt() and 0xFF
                                if (tid == typeId.toInt()) {
                                    buffer.position(typeChunkOffset + 12)
                                    val entryCount = buffer.int
                                    if (entryIndex < entryCount) {
                                        buffer.position(typeChunkOffset + tcHeaderSize + entryIndex * 4)
                                        val entryRelOffset = buffer.int
                                        if (entryRelOffset != -1) {
                                            return@runCatching typeChunkOffset + tcHeaderSize + entryRelOffset
                                        }
                                    }
                                }
                            }

                            if (tcSize <= 0) break
                            typeChunkOffset += tcSize
                        }
                    }
                }

                if (chunkSize <= 0) break
                offset += chunkSize
            }
            -1
        }.getOrDefault(-1)
    }

    private fun findStringInPool(buffer: ByteBuffer, targetString: String): ByteBuffer? {
        return runCatching {
            var offset = 0
            while (offset < buffer.capacity() - 8) {
                buffer.position(offset)
                val chunkType = buffer.short.toInt() and 0xFFFF
                val chunkHeaderSize = buffer.short.toInt() and 0xFFFF
                val chunkSize = buffer.int

                if (chunkType == 0x0001) {
                    buffer.position(offset + 8)
                    val stringCount = buffer.int

                    buffer.position(offset + chunkHeaderSize)
                    val offsets = IntArray(stringCount)
                    for (i in 0 until stringCount) {
                        offsets[i] = buffer.int
                    }

                    val stringsStart = offset + chunkHeaderSize + stringCount * 4
                    for (i in 0 until stringCount) {
                        val strOffset = stringsStart + offsets[i]
                        if (strOffset >= buffer.capacity()) continue
                        buffer.position(strOffset)
                        val strLen = buffer.short.toInt() and 0xFFFF
                        if (strLen > 0 && strLen < 1024) {
                            val strBytes = ByteArray(strLen * 2)
                            if (buffer.remaining() >= strBytes.size) {
                                buffer.get(strBytes)
                                val str = String(strBytes, Charsets.UTF_16LE)
                                if (str == targetString) {
                                    val newBuffer = buffer.duplicate()
                                    newBuffer.position(strOffset + 2)
                                    return@runCatching newBuffer
                                }
                            }
                        }
                    }
                }

                if (chunkSize <= 0) break
                offset += chunkSize
            }
            null
        }.getOrNull()
    }

    private fun refreshPackages() {
        val table = resourceTable ?: return
        val packages = buildPackages(table)
        _state.value = _state.value.copy(packages = packages)
    }

    fun setActiveTab(tab: ArscTab) {
        _state.value = _state.value.copy(activeTab = tab)
    }

    fun setSearchQuery(query: String) {
        _state.value = _state.value.copy(searchQuery = query)
    }

    fun getFilteredEntries(): List<ArscEntry> {
        val query = _state.value.searchQuery.trim()
        if (query.isEmpty()) return emptyList()
        return _state.value.packages.flatMap { pkg ->
            pkg.types.flatMap { type ->
                type.entries.filter { entry ->
                    entry.name.contains(query, ignoreCase = true) ||
                        entry.value.contains(query, ignoreCase = true) ||
                        "0x${Integer.toHexString(entry.resourceId)}".contains(query, ignoreCase = true)
                }
            }
        }
    }

    /** 搜索结果 / 多选：定位 entry 所属 type，用于直接打开 XML 编辑。 */
    fun findTypeContainingEntry(entry: ArscEntry): Pair<ArscType, Int>? {
        for (pkg in _state.value.packages) {
            for (type in pkg.types) {
                if (type.entries.any { it.resourceId == entry.resourceId }) {
                    return type to pkg.id
                }
            }
        }
        return null
    }

    fun findTypeForSelectedEntries(): Pair<ArscType, Int>? {
        val selectedIds = _state.value.selectedEntryIds
        if (selectedIds.isEmpty()) return null
        val first = _state.value.packages
            .flatMap { pkg -> pkg.types.flatMap { type -> type.entries.map { Triple(pkg.id, type, it) } } }
            .firstOrNull { it.third.resourceId in selectedIds }
            ?: return null
        return first.second to first.first
    }

    fun enterSelectionMode(entry: ArscEntry) {
        _state.value = _state.value.copy(
            isSelectionMode = true,
            selectedEntryIds = setOf(entry.resourceId)
        )
    }

    fun exitSelectionMode() {
        _state.value = _state.value.copy(
            isSelectionMode = false,
            selectedEntryIds = emptySet()
        )
    }

    fun toggleEntrySelection(entry: ArscEntry) {
        val current = _state.value.selectedEntryIds
        _state.value = _state.value.copy(
            selectedEntryIds = if (entry.resourceId in current) {
                current - entry.resourceId
            } else {
                current + entry.resourceId
            }
        )
    }

    @Deprecated("Detail 已移除；请用 findTypeForSelectedEntries + 打开 XML 编辑页")
    fun editSelectedEntries() {
        findTypeForSelectedEntries()?.let { (type, pkgId) ->
            selectTypeForEdit(type, pkgId)
            exitSelectionMode()
        }
    }

    fun loadPreviewFile(relativePath: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(previewLoading = true, previewFilePath = relativePath, previewContent = null)
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val arscFile = File(loadedFilePath)
                    val parentDir = arscFile.parentFile
                    val targetFile = File(parentDir, relativePath)
                    if (targetFile.exists() && targetFile.isFile) {
                        targetFile.readText(Charsets.UTF_8)
                    } else {
                        val apkFile = findApkInParentDirs(parentDir)
                        if (apkFile != null) {
                            extractFileFromApk(apkFile, relativePath)
                        } else {
                            "File not found: $relativePath"
                        }
                    }
                }
            }
            _state.value = _state.value.copy(
                previewLoading = false,
                previewContent = result.getOrNull() ?: "Failed to load: ${result.exceptionOrNull()?.message}"
            )
        }
    }

    private fun findApkInParentDirs(dir: File?): File? {
        var current = dir
        while (current != null && current.exists()) {
            val apkFiles = current.listFiles { _, name -> name.lowercase().endsWith(".apk") }
            if (!apkFiles.isNullOrEmpty()) return apkFiles[0]
            current = current.parentFile
        }
        return null
    }

    private fun extractFileFromApk(apkFile: File, entryPath: String): String {
        return runCatching {
            val zip = java.util.zip.ZipFile(apkFile)
            zip.use { z ->
                val entry = z.getEntry(entryPath)
                    ?: return@use "Entry not found in APK: $entryPath"
                z.getInputStream(entry).bufferedReader(Charsets.UTF_8).readText()
            }
        }.getOrDefault("Failed to extract from APK: ${apkFile.name}")
    }

    fun clearPreview() {
        _state.value = _state.value.copy(
            previewContent = null,
            previewFilePath = null,
            previewLoading = false
        )
    }
}
