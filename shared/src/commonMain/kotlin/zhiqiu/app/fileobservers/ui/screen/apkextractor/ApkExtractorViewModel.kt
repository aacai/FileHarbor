package zhiqiu.app.fileobservers.ui.screen.apkextractor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.util.ApkInfo
import zhiqiu.app.fileobservers.getInstalledApks
import zhiqiu.app.fileobservers.InstalledAppInfo
import java.io.File

enum class ApkSortField { NAME, TIME }
enum class ApkSortOrder { ASCENDING, DESCENDING }
enum class AppTab { USER, SYSTEM }

data class ApkExtractorState(
    val isLoading: Boolean = true,
    val apps: List<InstalledAppInfo> = emptyList(),
    val sortField: ApkSortField = ApkSortField.TIME,
    val sortOrder: ApkSortOrder = ApkSortOrder.DESCENDING,
    val needsPackageListPermission: Boolean = false,
    val selectedTab: AppTab = AppTab.USER
)

class ApkExtractorViewModel : ViewModel() {

    private val _state = MutableStateFlow(ApkExtractorState())
    val state: StateFlow<ApkExtractorState> = _state.asStateFlow()

    private val rawApps = mutableListOf<InstalledAppInfo>()

    init {
        loadApps()
    }

    fun loadApps() {
        _state.value = _state.value.copy(isLoading = true)
        viewModelScope.launch(Dispatchers.IO) {
            val apps = runCatching { getInstalledApks() }.getOrDefault(emptyList())
            rawApps.clear()
            rawApps.addAll(apps)
            withContext(Dispatchers.Main) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    needsPackageListPermission = false
                )
                applySort()
            }
        }
    }

    fun setSortField(field: ApkSortField) {
        _state.value = _state.value.copy(sortField = field)
        applySort()
    }

    fun setSortOrder(order: ApkSortOrder) {
        _state.value = _state.value.copy(sortOrder = order)
        applySort()
    }

    fun setTab(tab: AppTab) {
        _state.value = _state.value.copy(selectedTab = tab)
        applySort()
    }

    private fun applySort() {
        val current = _state.value
        val filtered = when (current.selectedTab) {
            AppTab.USER -> rawApps.filter { !it.isSystemApp }
            AppTab.SYSTEM -> rawApps.filter { it.isSystemApp }
        }
        val sorted = when (current.sortField) {
            ApkSortField.NAME -> if (current.sortOrder == ApkSortOrder.ASCENDING) {
                filtered.sortedBy { it.appName.lowercase() }
            } else {
                filtered.sortedByDescending { it.appName.lowercase() }
            }
            ApkSortField.TIME -> if (current.sortOrder == ApkSortOrder.ASCENDING) {
                filtered.sortedBy { it.lastUpdateTime }
            } else {
                filtered.sortedByDescending { it.lastUpdateTime }
            }
        }
        _state.value = current.copy(apps = sorted)
    }

    fun loadApkInfo(apkPath: String, onLoaded: (ApkInfo?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val info = ApkInfo.loadFromFile(apkPath)
            withContext(Dispatchers.Main) { onLoaded(info) }
        }
    }

    fun extractApk(
        apkPath: String,
        extractDir: String,
        onResult: (success: Boolean, message: String) -> Unit
    ) {
        zhiqiu.app.fileobservers.crash.CrashReport.setContext("提取 APK：$apkPath")
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val source = File(apkPath)
                if (!source.exists()) {
                    return@runCatching false to "源文件不存在"
                }
                val destDir = File(extractDir).also { if (!it.exists()) it.mkdirs() }
                val appName = source.parentFile?.name ?: source.nameWithoutExtension
                val destName = "$appName.apk"
                var targetName = destName
                var index = 1
                while (File(destDir, targetName).exists()) {
                    targetName = "${source.nameWithoutExtension}_$index.apk"
                    index++
                }
                val target = File(destDir, targetName)
                source.inputStream().use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                true to target.absolutePath
            }.getOrElse { false to (it.message ?: "未知错误") }
            withContext(Dispatchers.Main) { onResult(result.first, result.second) }
        }
    }
}
