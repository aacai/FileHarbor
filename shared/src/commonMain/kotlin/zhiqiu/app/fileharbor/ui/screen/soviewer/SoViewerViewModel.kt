package zhiqiu.app.fileharbor.ui.screen.soviewer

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
import zhiqiu.app.fileharbor.core.ftp.FtpFileResolver
import zhiqiu.app.fileharbor.core.util.ElfFile
import zhiqiu.app.fileharbor.core.util.ElfParser
import java.io.File
import java.io.RandomAccessFile

data class HexRow(
    val address: Long,
    val bytes: ByteArray,
    val modified: BooleanArray,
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
    /** 当前选中的绝对文件偏移；-1 表示未选中 */
    val selectedAddress: Long = -1L,
    /** 已输入的高半字节；null 表示尚未开始改当前字节 */
    val pendingNibble: Char? = null,
    val isModified: Boolean = false,
    /** 待写入的字节 patch 数量（用于顶栏/保存文案） */
    val patchCount: Int = 0,
    val isSaving: Boolean = false,
)

enum class SoTab {
    OVERVIEW,
    HEX,
    SYMBOLS,
    SECTIONS,
    DEPENDENCIES,
}

enum class SymbolFilter {
    ALL,
    EXPORTED,
    IMPORTED,
    FUNCTIONS,
    OBJECTS,
}

class SoViewerViewModel : ViewModel() {

    companion object {
        const val HEX_ROW_BYTES = 16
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
    /** 保存补丁后是否重算 .abc 头部的 Adler-32 校验和（data[8..12]，覆盖 data[12..]）。 */
    var recalcAdler32: Boolean = false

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
                patches.clear()
                _state.value = _state.value.copy(
                    isLoading = false,
                    elfFile = elf,
                    filePath = path,
                    fileName = name,
                    fileSize = size,
                    activeTab = if (elf == null) SoTab.HEX else _state.value.activeTab,
                    selectedAddress = -1L,
                    pendingNibble = null,
                    isModified = false,
                    patchCount = 0,
                )
                loadHexPage(0)
            }.onFailure { e ->
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = e.message ?: "Unknown error",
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
                loadHexPageSync(address)
            }
            val clamped = address.coerceIn(0L, (_state.value.fileSize - 1).coerceAtLeast(0L))
            _state.value = _state.value.copy(
                activeTab = SoTab.HEX,
                hexScrollTo = clamped,
                selectedAddress = if (_state.value.fileSize > 0) clamped else -1L,
                pendingNibble = null,
            )
        }
    }

    fun loadHexPage(startAddress: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                loadHexPageSync(startAddress)
            }
        }
    }

    private fun loadHexPageSync(startAddress: Long) {
        val alignedStart = (startAddress / HEX_ROW_BYTES) * HEX_ROW_BYTES
        val (rows, hasMore) = readHexRows(alignedStart)
        _state.value = _state.value.copy(
            hexRows = rows,
            hasMoreHex = hasMore,
            isLoadingMoreHex = false,
        )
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
                        isLoadingMoreHex = false,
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
                    val modified = BooleanArray(rowLen)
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

    fun selectAddress(addr: Long) {
        val size = _state.value.fileSize
        if (size <= 0L || addr < 0L || addr >= size) return
        _state.value = _state.value.copy(
            selectedAddress = addr,
            pendingNibble = null,
        )
    }

    fun clearSelection() {
        _state.value = _state.value.copy(
            selectedAddress = -1L,
            pendingNibble = null,
        )
    }

    fun moveSelection(delta: Int) {
        val size = _state.value.fileSize
        if (size <= 0L) return
        val cur = _state.value.selectedAddress
        if (cur < 0L) {
            selectAddress(0L)
            return
        }
        val next = (cur + delta).coerceIn(0L, size - 1L)
        _state.value = _state.value.copy(
            selectedAddress = next,
            pendingNibble = null,
            hexScrollTo = if (!isAddressLoaded(next)) next else _state.value.hexScrollTo,
        )
        if (!isAddressLoaded(next)) {
            loadHexPage(next)
        }
    }

    fun typeHexDigit(c: Char) {
        val ch = c.uppercaseChar()
        if (ch !in '0'..'9' && ch !in 'A'..'F') return
        val size = _state.value.fileSize
        var addr = _state.value.selectedAddress
        if (addr < 0L) {
            if (size <= 0L) return
            addr = 0L
            _state.value = _state.value.copy(selectedAddress = addr)
        }
        if (addr >= size) return

        val pending = _state.value.pendingNibble
        if (pending == null) {
            _state.value = _state.value.copy(pendingNibble = ch)
            return
        }
        val newByte = ((pending.digitToInt(16) shl 4) or ch.digitToInt(16)).toByte()
        applyPatchAt(addr, newByte)
        val next = (addr + 1).coerceAtMost(size - 1L)
        _state.value = _state.value.copy(
            selectedAddress = next,
            pendingNibble = null,
            hexScrollTo = if (!isAddressLoaded(next)) next else null,
        )
        if (!isAddressLoaded(next)) {
            loadHexPage(next)
        }
    }

    fun backspaceNibble() {
        if (_state.value.pendingNibble != null) {
            _state.value = _state.value.copy(pendingNibble = null)
            return
        }
        moveSelection(-1)
    }

    /** 选中字节在格子里显示的文本：输入中为 `A_`，否则 `XX` */
    fun displayHexForAddress(addr: Long): String {
        val current = currentByteAt(addr) ?: return "??"
        val pending = _state.value.pendingNibble
        return if (addr == _state.value.selectedAddress && pending != null) {
            "${pending}_"
        } else {
            String.format("%02X", current.toInt() and 0xFF)
        }
    }

    fun originalByteAt(addr: Long): Byte? = readOriginalByte(addr)

    fun currentByteAt(addr: Long): Byte? {
        patches[addr]?.let { return it }
        val rowAddr = (addr / HEX_ROW_BYTES) * HEX_ROW_BYTES
        val idx = (addr - rowAddr).toInt()
        val row = _state.value.hexRows.find { it.address == rowAddr }
        if (row != null && idx in row.bytes.indices) return row.bytes[idx]
        return readOriginalByte(addr)
    }

    private fun applyPatchAt(addr: Long, newByte: Byte) {
        val original = readOriginalByte(addr) ?: newByte
        if (newByte == original) {
            patches.remove(addr)
        } else {
            patches[addr] = newByte
        }
        refreshRowContaining(addr)
        syncPatchFlags()
    }

    private fun syncPatchFlags() {
        _state.value = _state.value.copy(
            isModified = patches.isNotEmpty(),
            patchCount = patches.size,
        )
    }

    private fun refreshRowContaining(addr: Long) {
        val rowAddr = (addr / HEX_ROW_BYTES) * HEX_ROW_BYTES
        val rows = _state.value.hexRows
        val rowIndex = rows.indexOfFirst { it.address == rowAddr }
        if (rowIndex < 0) return
        val old = rows[rowIndex]
        val newBytes = old.bytes.copyOf()
        val newMod = BooleanArray(old.bytes.size)
        for (i in newBytes.indices) {
            val a = rowAddr + i
            val patched = patches[a]
            if (patched != null) {
                newBytes[i] = patched
                newMod[i] = true
            } else {
                val orig = readOriginalByte(a)
                if (orig != null) newBytes[i] = orig
                newMod[i] = false
            }
        }
        val next = rows.toMutableList()
        next[rowIndex] = HexRow(rowAddr, newBytes, newMod)
        _state.value = _state.value.copy(hexRows = next)
    }

    private fun isAddressLoaded(addr: Long): Boolean {
        val rowAddr = (addr / HEX_ROW_BYTES) * HEX_ROW_BYTES
        return _state.value.hexRows.any { it.address == rowAddr }
    }

    private fun readOriginalByte(addr: Long): Byte? {
        if (loadedFilePath.isBlank()) return null
        return runCatching {
            RandomAccessFile(File(loadedFilePath), "r").use { raf ->
                if (addr < 0L || addr >= raf.length()) return@use null
                raf.seek(addr)
                raf.readByte()
            }
        }.getOrNull()
    }

    fun undoLastPatch() {
        if (patches.isEmpty()) return
        val addr = patches.keys.last()
        patches.remove(addr)
        refreshRowContaining(addr)
        syncPatchFlags()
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
                        if (recalcAdler32 && raf.length() >= 16) {
                            val checksum = computeAbcAdler32(loadedFilePath)
                            raf.seek(8L)
                            // .abc 头 Adler-32 为小端序，逐字节写入
                            raf.writeByte(checksum and 0xFF)
                            raf.writeByte((checksum shr 8) and 0xFF)
                            raf.writeByte((checksum shr 16) and 0xFF)
                            raf.writeByte((checksum shr 24) and 0xFF)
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
                    isModified = false,
                    patchCount = 0,
                    pendingNibble = null,
                )
                val message = when {
                    uploaded -> "已保存并上传到 FTP"
                    recalcAdler32 -> "已保存字节补丁（Adler-32 已重算）"
                    else -> "Saved"
                }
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

    /** 计算 .abc 头部 Adler-32：初值 1，逐字节 (a += b) mod 65521、(b += a) mod 65521，结果 (b<<16)|a。 */
    private fun computeAbcAdler32(path: String): Int {
        var a = 1L
        var b = 0L
        val mod = 65521L
        RandomAccessFile(File(path), "r").use { raf ->
            raf.seek(12L)
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = raf.read(buf)
                if (n <= 0) break
                var i = 0
                while (i < n) {
                    a = (a + (buf[i].toInt() and 0xff)) % mod
                    b = (b + a) % mod
                    i++
                }
            }
        }
        return ((b shl 16) or a).toInt()
    }
}
