package zhiqiu.app.fileharbor.ui.screen.filelist

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import zhiqiu.app.fileharbor.core.util.FileTypeUtils
import zhiqiu.app.fileharbor.core.util.extractApkIcon
import zhiqiu.app.fileharbor.core.util.extractHapIcon
import zhiqiu.app.fileharbor.core.util.extractAppBundleIcon
import zhiqiu.app.fileharbor.core.util.extractInstalledAppIcon
import zhiqiu.app.fileharbor.core.util.isAppBundleName
import zhiqiu.app.fileharbor.core.util.packageNameFromAndroidDataPath

/**
 * 应用图标仓库：APK 文件、macOS `.app` 包、Android/data/<包名> 目录统一按 path 缓存。
 * 系统图标提取（PackageManager 等）非线程安全倾向明显，全程串行；
 * 列表先展示、图标后台分批写入，按 path 订阅，避免整表重组。
 */
object AppIconRepository {
    private val iconsMap: SnapshotStateMap<String, ImageBitmap> = mutableStateMapOf()

    private val extractMutex = Mutex()
    private const val BATCH_SIZE = 8

    /** 在 Compose 中读取会订阅对应 path，仅该条目重组 */
    fun get(path: String): ImageBitmap? = iconsMap[path]

    private suspend fun extractOne(path: String): ImageBitmap? {
        get(path)?.let { return it }
        return extractMutex.withLock {
            get(path)?.let { return it }
            withContext(Dispatchers.IO) {
                runCatching {
                    val name = path.trimEnd('/').substringAfterLast('/')
                    when {
                        FileTypeUtils.isApkFile(name) -> extractApkIcon(path)
                        FileTypeUtils.isHapFile(name) -> extractHapIcon(path)
                        isAppBundleName(name) -> extractAppBundleIcon(path)
                        else -> packageNameFromAndroidDataPath(path)?.let { extractInstalledAppIcon(it) }
                    }
                }.getOrNull()
            }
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
                    withContext(Dispatchers.Main.immediate) { iconsMap.putAll(flush) }
                }
            }
            if (batch.isNotEmpty()) {
                withContext(Dispatchers.Main.immediate) { iconsMap.putAll(batch) }
            }
        }
    }
}
