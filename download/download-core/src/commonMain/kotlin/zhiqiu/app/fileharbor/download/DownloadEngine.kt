package zhiqiu.app.fileharbor.download

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * 纯 KMP 的下载调度核心（多线程分块 + m3u8/HLS 分片并发合并）。
 * 仅依赖 [DownloadPlatform] 提供的原子 IO 能力，主应用（JVM/Android）与鸿蒙端共用同一套解析、
 * 分块/分片调度、进度聚合与状态机逻辑；平台差异全部收敛在 [DownloadPlatform] 实现中。
 */
class DownloadEngine(
    private val platform: DownloadPlatform,
    private val scope: CoroutineScope,
) {
    private val tasks = LinkedHashMap<String, InternalTask>()
    private var seq = 0

    private class InternalTask(val info: DownloadTaskInfo) {
        var job: Job? = null
        var cancelRequested = false
        var pauseRequested = false
        var partsDone = 0
        var partsTotal = 0
    }

    val defaultDir: String get() = platform.defaultDownloadDir()

    fun listTasks(): List<DownloadTaskInfo> =
        tasks.values.map { it.info.copy() }

    fun getProgress(taskId: String): DownloadTaskInfo? =
        tasks[taskId]?.info?.copy()

    fun start(url: String, destDir: String, threads: Int): DownloadTaskInfo {
        val cleanUrl = url.trim()
        val cleanDir = destDir.trim()
        require(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
            "链接须以 http:// 或 https:// 开头"
        }
        require(cleanDir.isNotEmpty()) { "保存目录未就绪" }
        val clampedThreads = threads.coerceIn(1, 16)
        val isM3u8 = cleanUrl.substringBefore('?').endsWith(".m3u8", ignoreCase = true)
        val taskId = "dl_${++seq}"
        val task = InternalTask(
            DownloadTaskInfo(
                taskId = taskId,
                url = cleanUrl,
                fileName = guessFileName(cleanUrl, isM3u8),
                status = DownloadStatus.Running,
                threadCount = clampedThreads,
                isM3u8 = isM3u8,
                message = "准备中",
            ),
        )
        tasks[taskId] = task
        task.job = scope.launch {
            if (isM3u8) runM3u8(task, cleanUrl, cleanDir)
            else runPlain(task, cleanUrl, cleanDir, clampedThreads)
        }
        return task.info.copy()
    }

    fun pause(taskId: String): Boolean {
        val task = tasks[taskId] ?: return false
        if (task.info.status == DownloadStatus.Running) {
            task.pauseRequested = true
            setStatus(task, DownloadStatus.Paused, "已暂停")
        }
        return true
    }

    fun resume(taskId: String): Boolean {
        val task = tasks[taskId] ?: return false
        if (task.info.status == DownloadStatus.Paused) {
            task.pauseRequested = false
            setStatus(task, DownloadStatus.Running, "续传中")
            val url = task.info.url
            val dest = task.info.destPath.substringBeforeLast('/')
            val threads = task.info.threadCount
            task.job = scope.launch {
                if (task.info.isM3u8) runM3u8(task, url, dest)
                else runPlain(task, url, dest, threads)
            }
        }
        return true
    }

    fun cancel(taskId: String): Boolean {
        val task = tasks[taskId] ?: return false
        task.cancelRequested = true
        task.pauseRequested = false
        task.job?.cancel()
        setStatus(task, DownloadStatus.Canceled, "已取消")
        return true
    }

    private fun setStatus(task: InternalTask, status: DownloadStatus, message: String) {
        task.info.status = status
        task.info.message = message
    }

    private fun joinPath(dir: String, name: String): String =
        if (dir.endsWith('/')) "$dir$name" else "$dir/$name"

    private fun isStopped(task: InternalTask): Boolean = task.cancelRequested || task.pauseRequested

    /** 普通文件多线程分块下载（HTTP Range + 随机写）。 */
    private suspend fun runPlain(task: InternalTask, url: String, destDir: String, threads: Int) {
        val info = task.info
        try {
            info.message = "探测文件大小"
            val total = platform.probeLength(url)
            val destPath = joinPath(destDir, info.fileName)
            info.destPath = destPath
            info.total = total
            if (isStopped(task)) return

            if (total <= 0L || threads <= 1) {
                runSingleStream(task, url, destPath)
                return
            }

            if (!platform.createOrTruncate(destPath, total)) {
                throw IllegalStateException("无法创建目标文件")
            }
            val chunkSize = (total + threads - 1) / threads
            val ranges = (0 until threads).mapNotNull { i ->
                val start = i * chunkSize
                val end = minOf(total - 1, start + chunkSize - 1)
                if (start <= end) start to end else null
            }
            task.partsTotal = ranges.size
            info.threadCount = ranges.size
            info.message = "${ranges.size} 线程下载中"

            val written = coroutineScope {
                ranges.map { (start, end) ->
                    async {
                        if (isStopped(task)) return@async 0L
                        val data = platform.fetchRange(url, start, end)
                        if (isStopped(task)) return@async 0L
                        if (!platform.writeAt(destPath, start, data)) {
                            throw IllegalStateException("写入文件失败")
                        }
                        data.size.toLong()
                    }
                }.awaitAll()
            }
            if (isStopped(task)) return
            task.partsDone = written.count { it > 0 }
            info.downloaded += written.sum()
            info.percent = if (info.total > 0) {
                minOf(100, (info.downloaded * 100 / info.total).toInt())
            } else 100
            if (info.downloaded >= total) {
                info.status = DownloadStatus.Done
                info.percent = 100
                info.message = "下载完成"
            } else {
                info.status = DownloadStatus.Error
                info.message = "数据不完整（${info.downloaded}/$total）"
            }
        } catch (e: Exception) {
            if (task.cancelRequested) return
            info.status = DownloadStatus.Error
            info.message = e.message ?: e::class.simpleName ?: "下载失败"
        }
    }

    private suspend fun runSingleStream(task: InternalTask, url: String, destPath: String) {
        val info = task.info
        val data = platform.fetchAll(url)
        if (task.cancelRequested) return
        if (!platform.createOrTruncate(destPath, 0L) || !platform.writeAt(destPath, 0L, data)) {
            throw IllegalStateException("写入文件失败")
        }
        info.downloaded = data.size.toLong()
        info.total = data.size.toLong()
        info.percent = 100
        info.status = DownloadStatus.Done
        info.message = "下载完成"
    }

    /** m3u8/HLS 下载：master 选最高码率，解析分片，并发下载到 .parts，按序合并。 */
    private suspend fun runM3u8(task: InternalTask, url: String, destDir: String) {
        val info = task.info
        try {
            info.message = "解析播放列表"
            var text = platform.fetchText(url)
            if (isStopped(task)) return
            var baseUrl = url
            var playlist = M3u8Parser.parse(text, baseUrl)
            if (playlist.isMaster) {
                val best = playlist.variants.firstOrNull()
                    ?: throw IllegalStateException("未找到可用码率流")
                text = platform.fetchText(best.url)
                if (isStopped(task)) return
                baseUrl = best.url
                info.url = best.url
                playlist = M3u8Parser.parse(text, baseUrl)
            }
            val media = playlist.media ?: throw IllegalStateException("无法解析媒体播放列表")
            if (media.encrypted) throw IllegalStateException("暂不支持加密的 m3u8 (AES-128)")
            if (media.segments.isEmpty()) throw IllegalStateException("播放列表无分片")

            val destPath = joinPath(destDir, info.fileName)
            val tmpDir = "$destPath.parts"
            info.destPath = destPath
            info.total = media.segments.size.toLong()
            info.downloaded = 0L
            info.percent = 0
            task.partsTotal = media.segments.size
            info.message = "下载 ${media.segments.size} 个分片 (${info.threadCount} 并发)"

            platform.mkdirs(tmpDir)
            val concurrency = info.threadCount.coerceAtMost(media.segments.size)
            val cursorLock = Mutex()
            var cursor = 0
            coroutineScope {
                (0 until concurrency).map {
                    async {
                        while (true) {
                            if (isStopped(task)) return@async
                            val idx = cursorLock.withLock {
                                if (cursor >= media.segments.size) return@async
                                cursor++
                            }
                            val seg = media.segments[idx]
                            val partPath = joinPath(tmpDir, "${seg.sequence}.ts")
                            val bytes = platform.fetchAll(seg.url)
                            if (isStopped(task)) return@async
                            platform.createOrTruncate(partPath, 0L)
                            platform.writeAt(partPath, 0L, bytes)
                            task.partsDone++
                            cursorLock.withLock {
                                info.downloaded++
                                info.percent = minOf(99, (info.downloaded * 100 / media.segments.size).toInt())
                            }
                        }
                    }
                }.awaitAll()
            }
            if (isStopped(task)) return

            info.message = "合并分片"
            if (!platform.createOrTruncate(destPath, 0L)) {
                throw IllegalStateException("无法创建目标文件")
            }
            for (seg in media.segments) {
                val bytes = platform.readBytes(joinPath(tmpDir, "${seg.sequence}.ts"))
                    ?: throw IllegalStateException("分片 ${seg.sequence} 丢失")
                if (!platform.appendBytes(destPath, bytes)) {
                    throw IllegalStateException("合并分片失败")
                }
            }
            platform.deleteRecursive(tmpDir)
            info.percent = 100
            info.status = DownloadStatus.Done
            info.message = "完成 (${media.segments.size} 分片)"
        } catch (e: Exception) {
            if (task.cancelRequested) return
            info.status = DownloadStatus.Error
            info.message = e.message ?: e::class.simpleName ?: "下载失败"
        }
    }

    private fun guessFileName(url: String, isM3u8: Boolean): String {
        val clean = url.substringBefore('?')
        val last = clean.substringAfterLast('/')
        return if (isM3u8) {
            val base = last.removeSuffix(".m3u8").removeSuffix(".M3U8")
            "${base.ifEmpty { "playlist" }}.ts"
        } else {
            last.ifEmpty { "download_${seq}" }
        }
    }

}
