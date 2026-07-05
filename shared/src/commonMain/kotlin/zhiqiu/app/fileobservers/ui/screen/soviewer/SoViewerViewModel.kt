package zhiqiu.app.fileobservers.ui.screen.soviewer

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
import zhiqiu.app.fileobservers.core.ftp.FtpFileResolver
import zhiqiu.app.fileobservers.core.util.ElfFile
import zhiqiu.app.fileobservers.core.util.ElfParser
import java.io.File
import java.io.RandomAccessFile

data class HexRow(
    val address: Long,
    val bytes: ByteArray,
    val modified: BooleanArray
) {
    override fun equals(other: Any?): Boolean = this === other
    override fun hashCode(): Int = System.identityHashCode(this)
}

data class SoViewerState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val elfFile: ElfFile? = null,
    val filePath: String = "",
    val fileName: String = "",
    val fileSize: Long = 0,
    val activeTab: SoTab = SoTab.OVERVIEW,
    val symbolFilter: SymbolFilter = SymbolFilter.ALL,
    val searchQuery: String = "",
    val hexRows: List<HexRow> = emptyList(),
    val hexScrollTo: Long? = null,
    val hasMoreHex: Boolean = true,
    val isLoadingMoreHex: Boolean = false,
    val editingRowAddress: Long = -1,
    val editingByteIndex: Int = -1,
    val editingByteValue: String = "",
    val isModified: Boolean = false,
    val isSaving: Boolean = false
)

enum class SoTab {
    OVERVIEW,
    HEX,
    SYMBOLS,
    SECTIONS,
    DEPENDENCIES
}

enum class SymbolFilter {
    ALL,
    EXPORTED,
    IMPORTED,
    FUNCTIONS,
    OBJECTS
}

class SoViewerViewModel : ViewModel() {

    companion object {
        private const val HEX_ROW_BYTES = 16
        private const val HEX_PAGE_ROWS = 256
    }

    private val _state = MutableStateFlow(SoViewerState())
    val state: StateFlow<SoViewerState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<SoEvent>(extraBufferCapacity = 5)
    val events: SharedFlow<SoEvent> = _events.asSharedFlow()

    sealed class SoEvent {
        data class SaveResult(val message: String) : SoEvent()
    }

    private val patches = mutableMapOf<Long, Byte>()
    private var loadedFilePath: String = ""

    fun loadSoFile(path: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val file = File(path)
                    val elf = runCatching { ElfParser.parse(file) }.getOrNull()
                    Triple(file.name, file.length(), elf)
                }
            }
            result.onSuccess { (name, size, elf) ->
                loadedFilePath = path
                _state.value = _state.value.copy(
                    isLoading = false,
                    elfFile = elf,
                    filePath = path,
                    fileName = name,
                    fileSize = size,
                    activeTab = if (elf == null) SoTab.HEX else _state.value.activeTab
                )
                loadHexPage(0)
            }.onFailure { e ->
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = e.message ?: "Unknown error"
                )
            }
        }
    }

    fun setActiveTab(tab: SoTab) {
        _state.value = _state.value.copy(activeTab = tab, hexScrollTo = null)
    }

    fun setSymbolFilter(filter: SymbolFilter) {
        _state.value = _state.value.copy(symbolFilter = filter)
    }

    fun setSearchQuery(query: String) {
        _state.value = _state.value.copy(searchQuery = query)
    }

    fun navigateToAddress(address: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                loadHexPage(address)
            }
            _state.value = _state.value.copy(
                activeTab = SoTab.HEX,
                hexScrollTo = address
            )
        }
    }

    fun loadHexPage(startAddress: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val alignedStart = (startAddress / HEX_ROW_BYTES) * HEX_ROW_BYTES
                val (rows, hasMore) = readHexRows(alignedStart)
                _state.value = _state.value.copy(
                    hexRows = rows,
                    hasMoreHex = hasMore,
                    isLoadingMoreHex = false
                )
            }
        }
    }

    fun loadMoreHex() {
        val currentState = _state.value
        if (currentState.isLoadingMoreHex || !currentState.hasMoreHex) return
        val lastRow = currentState.hexRows.lastOrNull() ?: return
        val nextStart = lastRow.address + lastRow.bytes.size
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoadingMoreHex = true)
            withContext(Dispatchers.IO) {
                val (newRows, hasMore) = readHexRows(nextStart)
                _state.value = if (newRows.isEmpty()) {
                    _state.value.copy(hasMoreHex = false, isLoadingMoreHex = false)
                } else {
                    _state.value.copy(
                        hexRows = _state.value.hexRows + newRows,
                        hasMoreHex = hasMore,
                        isLoadingMoreHex = false
                    )
                }
            }
        }
    }

    private fun readHexRows(startAddress: Long): Pair<List<HexRow>, Boolean> {
        val alignedStart = (startAddress / HEX_ROW_BYTES) * HEX_ROW_BYTES
        val rows = mutableListOf<HexRow>()
        var hasMore = false
        runCatching {
            RandomAccessFile(File(loadedFilePath), "r").use { raf ->
                val fileLen = raf.length()
                val maxAddr = alignedStart + HEX_PAGE_ROWS.toLong() * HEX_ROW_BYTES
                val endAddr = minOf(maxAddr, fileLen)
                hasMore = endAddr < fileLen
                for (rowAddr in alignedStart until endAddr step HEX_ROW_BYTES.toLong()) {
                    val rowLen = minOf(HEX_ROW_BYTES.toLong(), endAddr - rowAddr).toInt()
                    val bytes = ByteArray(rowLen)
                    raf.seek(rowAddr)
                    raf.readFully(bytes)
                    val modified = BooleanArray(rowLen) { j ->
                        patches.containsKey(rowAddr + j)
                    }
                    for ((offset, value) in patches) {
                        val idx = (offset - rowAddr).toInt()
                        if (idx in 0 until rowLen) {
                            bytes[idx] = value
                            modified[idx] = true
                        }
                    }
                    rows.add(HexRow(rowAddr, bytes, modified))
                }
            }
        }
        return rows to hasMore
    }

    fun startEditByte(rowAddress: Long, byteIndex: Int) {
        val row = _state.value.hexRows.find { it.address == rowAddress } ?: return
        if (byteIndex !in row.bytes.indices) return
        val currentVal = row.bytes[byteIndex]
        _state.value = _state.value.copy(
            editingRowAddress = rowAddress,
            editingByteIndex = byteIndex,
            editingByteValue = String.format("%02X", currentVal)
        )
    }

    fun commitEditByte(rowAddress: Long, byteIndex: Int, hexValue: String) {
        val value = hexValue.trim().uppercase()
        if (value.length != 2 || !value.all { it in '0'..'9' || it in 'A'..'F' }) {
            cancelEditByte()
            return
        }
        val newByte = ((value[0].digitToInt(16) shl 4) or value[1].digitToInt(16)).toByte()
        val row = _state.value.hexRows.find { it.address == rowAddress } ?: return
        if (byteIndex !in row.bytes.indices) return

        val originalByte = runCatching {
            RandomAccessFile(File(loadedFilePath), "r").use { raf ->
                raf.seek(rowAddress + byteIndex)
                raf.readByte()
            }
        }.getOrDefault(newByte)

        if (newByte == originalByte) {
            patches.remove(rowAddress + byteIndex)
        } else {
            patches[rowAddress + byteIndex] = newByte
        }

        _state.value = _state.value.copy(
            editingRowAddress = -1,
            editingByteIndex = -1,
            editingByteValue = "",
            isModified = patches.isNotEmpty()
        )
        loadHexPage(rowAddress)
    }

    fun cancelEditByte() {
        _state.value = _state.value.copy(
            editingRowAddress = -1,
            editingByteIndex = -1,
            editingByteValue = ""
        )
    }

    fun updateEditingValue(value: String) {
        val filtered = value.filter { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }.take(2)
        _state.value = _state.value.copy(editingByteValue = filtered)
    }

    fun undoLastPatch() {
        if (patches.isNotEmpty()) {
            patches.remove(patches.keys.last())
            _state.value = _state.value.copy(
                isModified = patches.isNotEmpty()
            )
            val currentStart = _state.value.hexRows.firstOrNull()?.address ?: 0L
            loadHexPage(currentStart)
        }
    }

    fun savePatches() {
        if (patches.isEmpty()) return
        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true)
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    RandomAccessFile(File(loadedFilePath), "rw").use { raf ->
                        for ((offset, byte) in patches) {
                            raf.seek(offset)
                            raf.write(byte.toInt())
                        }
                    }
                }
            }
            if (result.isSuccess) {
                val uploaded = withContext(Dispatchers.IO) {
                    FtpFileResolver.uploadBack(loadedFilePath)
                }
                patches.clear()
                _state.value = _state.value.copy(
                    isSaving = false,
                    isModified = false
                )
                val message = if (uploaded) "已保存并上传到 FTP" else "Saved"
                _events.tryEmit(SoEvent.SaveResult(message))
                val currentStart = _state.value.hexRows.firstOrNull()?.address ?: 0L
                loadHexPage(currentStart)
            } else {
                _state.value = _state.value.copy(isSaving = false)
                _events.tryEmit(SoEvent.SaveResult(result.exceptionOrNull()?.message ?: "Save failed"))
            }
        }
    }

    fun clearHexScrollTo() {
        _state.value = _state.value.copy(hexScrollTo = null)
    }
}