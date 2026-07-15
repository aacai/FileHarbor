package zhiqiu.app.fileobservers.ui.screen.filelist

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.extractApkIcon

/**
 * APK 图标仓库。
 * PackageManager 解图标非线程安全倾向明显，提取全程串行；
 * 目录展示前先 preload，避免列表先画兜底再丢更新。
 */
object ApkIconRepository {
    private val _icons = MutableStateFlow<Map<String, ImageBitmap>>(emptyMap())
    val icons: StateFlow<Map<String, ImageBitmap>> = _icons.asStateFlow()

    private val extractMutex = Mutex()

    fun get(path: String): ImageBitmap? = _icons.value[path]

    fun put(path: String, icon: ImageBitmap) {
        _icons.update { it + (path to icon) }
    }

    private suspend fun loadOne(path: String): ImageBitmap? {
        get(path)?.let { return it }
        val icon = extractMutex.withLock {
            get(path)?.let { return it }
            withContext(Dispatchers.IO) {
                runCatching { extractApkIcon(path) }.getOrNull()
            }
        }
        if (icon != null) put(path, icon)
        return icon
    }

    /** 进入目录前阻塞预取，保证首帧就能拿到已缓存的图标 */
    suspend fun preload(paths: Collection<String>) {
        val pending = paths.filter { get(it) == null }.distinct()
        if (pending.isEmpty()) return
        // 串行提取（loadOne 内 mutex），这里用顺序 for 更直观
        for (path in pending) {
            loadOne(path)
        }
    }

    /** 数量很多时：先 preload 一部分，其余后台补 */
    fun requestLoad(paths: Collection<String>, scope: CoroutineScope) {
        val pending = paths.filter { get(it) == null }.distinct()
        if (pending.isEmpty()) return
        scope.launch(Dispatchers.IO) {
            for (path in pending) {
                loadOne(path)
            }
        }
    }
}
