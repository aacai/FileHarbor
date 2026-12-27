package zhiqiu.app.fileharbor.core.download

import zhiqiu.app.fileharbor.download.DownloadEngine
import zhiqiu.app.fileharbor.download.DownloadPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** 由各端提供平台 IO 实现（JVM + Android 共用 jvmShared 实现）。 */
expect fun createDownloadPlatform(): DownloadPlatform

/** 应用级共享下载引擎（进程内单例，跨页面保持任务与进度）。 */
object DownloadManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val platform by lazy { createDownloadPlatform() }
    val engine: DownloadEngine by lazy { DownloadEngine(platform, scope) }

    /** 确保默认下载目录存在，返回是否可用。 */
    fun ensureDefaultDir(): Boolean {
        val dir = platform.defaultDownloadDir()
        return dir.isNotEmpty() && platform.mkdirs(dir)
    }
}
