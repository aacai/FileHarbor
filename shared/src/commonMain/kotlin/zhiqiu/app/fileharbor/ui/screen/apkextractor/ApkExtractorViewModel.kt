package zhiqiu.app.fileharbor.ui.screen.apkextractor
import zhiqiu.app.fileharbor.currentTimeMillis

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileharbor.InstalledAppInfo
import zhiqiu.app.fileharbor.crash.CrashReport
import zhiqiu.app.fileharbor.getInstalledApks
import zhiqiu.app.fileharbor.loadAppIcon
import java.io.File
import java.util.Collections

enum class ApkSortField { NAME, TIME }
enum class ApkSortOrder { ASCENDING, DESCENDING }
enum class AppTab { USER, SYSTEM }

/** 吸顶分组的哨兵 key，在 UI 层按当前语言解析成标题。 */
private const val SECTION_RECENT = "\u0001recent"
private const val SECTION_OLDER = "\u0001older"

data class AppSection(
    val key: String,
    val apps: List<InstalledAppInfo>
) {
    val isTimeBucket: Boolean get() = key == SECTION_RECENT || key == SECTION_OLDER
}

data class ApkExtractorState(
    val isLoading: Boolean = true,
    val sections: List<AppSection> = emptyList(),
    val visibleCount: Int = 0,
    val totalCount: Int = 0,
    val userCount: Int = 0,
    val systemCount: Int = 0,
    val sortField: ApkSortField = ApkSortField.TIME,
    val sortOrder: ApkSortOrder = ApkSortOrder.DESCENDING,
    val selectedTab: AppTab = AppTab.USER,
    val searchQuery: String = "",
    val needsPackageListPermission: Boolean = false
)

class ApkExtractorViewModel : ViewModel() {

    private val _state = MutableStateFlow(ApkExtractorState())
    val state: StateFlow<ApkExtractorState> = _state.asStateFlow()

    private val _icons = MutableStateFlow<Map<String, ImageBitmap>>(emptyMap())
    val icons: StateFlow<Map<String, ImageBitmap>> = _icons.asStateFlow()

    private var rawApps: List<InstalledAppInfo> = emptyList()
    private var isLoadingApps = false
    private var recomputeJob: Job? = null
    private val pendingIcons = Collections.synchronizedSet(mutableSetOf<String>())

    fun loadApps() {
        if (isLoadingApps) return
        isLoadingApps = true
        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val apps = runCatching { getInstalledApks() }.getOrDefault(emptyList())
            rawApps = apps
            isLoadingApps = false
            recompute(loading = false, permissionDenied = false)
        }
    }

    fun onPermissionDenied() {
        rawApps = emptyList()
        recompute(loading = false, permissionDenied = true)
    }

    fun setSortField(field: ApkSortField) {
        _state.update { it.copy(sortField = field) }
        recomputeAsync()
    }

    fun setSortOrder(order: ApkSortOrder) {
        _state.update { it.copy(sortOrder = order) }
        recomputeAsync()
    }

    fun setTab(tab: AppTab) {
        _state.update { it.copy(selectedTab = tab) }
        recomputeAsync()
    }

    fun setSearchQuery(query: String) {
        if (_state.value.searchQuery == query) return
        _state.update { it.copy(searchQuery = query) }
        recomputeAsync()
    }

    fun loadIcon(packageName: String) {
        if (_icons.value.containsKey(packageName)) return
        if (!pendingIcons.add(packageName)) return
        viewModelScope.launch(Dispatchers.IO) {
            val icon = runCatching { loadAppIcon(packageName) }.getOrNull()
            if (icon != null) {
                _icons.update { current ->
                    if (current.containsKey(packageName)) current else current + (packageName to icon)
                }
            }
            pendingIcons.remove(packageName)
        }
    }

    private fun recomputeAsync() {
        recomputeJob?.cancel()
        recomputeJob = viewModelScope.launch(Dispatchers.Default) { recompute() }
    }

    private fun recompute(loading: Boolean = false, permissionDenied: Boolean = false) {
        val current = _state.value
        val query = current.searchQuery.trim()
        val lowered = query.lowercase()

        val userApps = rawApps.filter { !it.isSystemApp }
        val systemApps = rawApps.filter { it.isSystemApp }
        val source = when (current.selectedTab) {
            AppTab.USER -> userApps
            AppTab.SYSTEM -> systemApps
        }
        val filtered = if (query.isEmpty()) {
            source
        } else {
            source.filter { app ->
                app.appName.contains(lowered, ignoreCase = true) ||
                    app.packageName.contains(lowered, ignoreCase = true)
            }
        }

        val sorted = when (current.sortField) {
            ApkSortField.NAME -> if (current.sortOrder == ApkSortOrder.ASCENDING) {
                filtered.sortedBy { it.appName.lowercase() }
            } else {
                filtered.sortedByDescending { it.appName.lowercase() }
            }
            ApkSortField.TIME -> if (current.sortOrder == ApkSortOrder.DESCENDING) {
                filtered.sortedByDescending { it.lastUpdateTime }
            } else {
                filtered.sortedBy { it.lastUpdateTime }
            }
        }

        val sections = when (current.sortField) {
            ApkSortField.NAME -> groupByName(sorted)
            ApkSortField.TIME -> groupByTime(sorted)
        }

        _state.update { latest ->
            latest.copy(
                isLoading = loading,
                needsPackageListPermission = permissionDenied,
                sections = sections,
                visibleCount = sorted.size,
                totalCount = rawApps.size,
                userCount = userApps.size,
                systemCount = systemApps.size
            )
        }
    }

    private fun groupByName(apps: List<InstalledAppInfo>): List<AppSection> {
        return apps.groupBy { app ->
            val first = app.appName.trim().firstOrNull()
            when {
                first == null -> "#"
                first.code <= 0x7F && (first.isLetterOrDigit()) -> first.uppercaseChar().toString()
                else -> first.toString()
            }
        }
            .toList()
            .sortedWith { (keyA, _), (keyB, _) ->
                val rankA = sectionRank(keyA)
                val rankB = sectionRank(keyB)
                if (rankA != rankB) rankA.compareTo(rankB) else keyA.compareTo(keyB)
            }
            .map { (key, list) -> AppSection(key, list) }
    }

    private fun sectionRank(key: String): Int = when {
        key == "#" -> 2
        key.firstOrNull()?.code?.let { it in 0..0x7F } == true -> 0
        else -> 1
    }

    private fun groupByTime(apps: List<InstalledAppInfo>): List<AppSection> {
        val threshold = currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
        val (recent, older) = apps.partition { it.lastUpdateTime >= threshold }
        return buildList {
            if (recent.isNotEmpty()) add(AppSection(SECTION_RECENT, recent))
            if (older.isNotEmpty()) add(AppSection(SECTION_OLDER, older))
        }
    }

    fun extractApk(
        app: InstalledAppInfo,
        extractDir: String,
        onResult: (success: Boolean, message: String) -> Unit
    ) {
        CrashReport.setContext("提取 APK：${app.sourceDir}")
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val source = File(app.sourceDir)
                if (!source.exists()) return@runCatching false to "源文件不存在"
                val destDir = File(extractDir).also { if (!it.exists()) it.mkdirs() }
                val baseName = buildFileName(app)
                var targetName = "$baseName.apk"
                var index = 2
                while (File(destDir, targetName).exists()) {
                    targetName = "${baseName}_$index.apk"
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

    private fun buildFileName(app: InstalledAppInfo): String {
        val name = sanitizeFileName(app.appName)
            .ifBlank { sanitizeFileName(app.packageName) }
            .ifBlank { "app" }
        val versionRaw = app.versionName.ifBlank {
            app.versionCode.takeIf { it > 0 }?.toString().orEmpty()
        }
        val version = sanitizeFileName(versionRaw)
        return if (version.isEmpty()) name else "${name}_$version"
    }

    private fun sanitizeFileName(value: String): String = value
        .replace(Regex("[\\\\/:*?\"<>|\r\n\t]"), "_")
        .trim()
        .take(80)
        .trimEnd('.', ' ')

    companion object {
        const val SECTION_RECENT_KEY = SECTION_RECENT
        const val SECTION_OLDER_KEY = SECTION_OLDER
    }
}
