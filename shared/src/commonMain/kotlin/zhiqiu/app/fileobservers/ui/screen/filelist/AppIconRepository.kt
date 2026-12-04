package zhiqiu.app.fileobservers.ui.screen.filelist

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.extractAppBundleIcon
import zhiqiu.app.fileobservers.extractInstalledAppIcon
import zhiqiu.app.fileobservers.isAppBundleName
import zhiqiu.app.fileobservers.packageNameFromAndroidDataPath

/**
 * 目录应用图标仓库：为 `.app` 包和 Android/data/<包名> 目录提取图标，
 * 按 path 订阅，后台串行提取、主线程分批写入，避免阻塞列表。
 */
object AppIconRepository {
    private val iconsMap: SnapshotStateMap<String, ImageBitmap> = mutableStateMapOf()
    private val extractMutex = Mutex()
    private const val BATCH_SIZE = 8

    fun get(path: String): ImageBitmap? = iconsMap[path]

    private suspend fun extractOne(path: String): ImageBitmap? {
        get(path)?.let { return it }
        return extractMutex.withLock {
            get(path)?.let { return it }
            withContext(Dispatchers.IO) {
                runCatching {
                    val name = path.trimEnd('/').substringAfterLast('/')
                    when {
                        isAppBundleName(name) -> extractAppBundleIcon(path)
                        else -> packageNameFromAndroidDataPath(path)?.let { extractInstalledAppIcon(it) }
                    }
                }.getOrNull()
            }
        }
    }

    fun requestLoad(paths: Collection<String>, scope: CoroutineScope) {
        val pending = paths.filter { get(it) == null }.distinct()
        if (pending.isEmpty()) return
        scope.launch(Dispatchers.IO) {
            val batch = linkedMapOf<String, ImageBitmap>()
            for (path in pending) {
                extractOne(path)?.let { batch[path] = it }
                if (batch.size >= BATCH_SIZE) {
                    val flush = batch.toMap()
                    batch.clear()
                    withContext(Dispatchers.Main.immediate) { iconsMap.putAll(flush) }
                }
            }
            if (batch.isNotEmpty()) {
                withContext(Dispatchers.Main.immediate) { iconsMap.putAll(batch) }
            }
        }
    }
}
