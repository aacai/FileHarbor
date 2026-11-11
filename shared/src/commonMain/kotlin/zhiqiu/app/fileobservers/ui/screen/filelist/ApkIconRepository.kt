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
import zhiqiu.app.fileobservers.extractApkIcon

/**
 * APK 图标仓库。
 * PackageManager 解图标非线程安全倾向明显，提取全程串行；
 * 列表先展示、图标后台分批写入。用 SnapshotStateMap 按 path 订阅，
 * 避免整表因 StateFlow Map 更新而重组。
 */
object ApkIconRepository {
    private val iconsMap: SnapshotStateMap<String, ImageBitmap> = mutableStateMapOf()

    private val extractMutex = Mutex()
    private const val BATCH_SIZE = 8

    /** 在 Compose 中读取会订阅对应 path，仅该条目重组 */
    fun get(path: String): ImageBitmap? = iconsMap[path]

    fun put(path: String, icon: ImageBitmap) {
        iconsMap[path] = icon
    }

    private fun putAll(batch: Map<String, ImageBitmap>) {
        if (batch.isEmpty()) return
        iconsMap.putAll(batch)
    }

    private suspend fun extractOne(path: String): ImageBitmap? {
        get(path)?.let { return it }
        return extractMutex.withLock {
            get(path)?.let { return it }
            withContext(Dispatchers.IO) {
                runCatching { extractApkIcon(path) }.getOrNull()
            }
        }
    }

    /** @deprecated 保留给少数仍想阻塞预取的调用；进目录请用 [requestLoad]。 */
    suspend fun preload(paths: Collection<String>) {
        val pending = paths.filter { get(it) == null }.distinct()
        if (pending.isEmpty()) return
        val batch = linkedMapOf<String, ImageBitmap>()
        for (path in pending) {
            extractOne(path)?.let { batch[path] = it }
            if (batch.size >= BATCH_SIZE) {
                val flush = batch.toMap()
                batch.clear()
                withContext(Dispatchers.Main.immediate) { putAll(flush) }
            }
        }
        if (batch.isNotEmpty()) {
            val flush = batch.toMap()
            withContext(Dispatchers.Main.immediate) { putAll(flush) }
        }
    }

    /** 后台串行提取，主线程按批写入 SnapshotStateMap */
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
                    withContext(Dispatchers.Main.immediate) { putAll(flush) }
                }
            }
            if (batch.isNotEmpty()) {
                val flush = batch.toMap()
                withContext(Dispatchers.Main.immediate) { putAll(flush) }
            }
        }
    }
}
