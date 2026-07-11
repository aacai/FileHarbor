package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import kotlin.time.TimeSource

/**
 * 帧率监控器，用于统计滚动时的 FPS。
 *
 * @param enabled 是否启用监控
 * @return 当前 FPS 值
 */
@Composable
fun rememberFpsMonitor(enabled: Boolean = false): State<Double> {
    val fps = remember { mutableStateOf(0.0) }

    LaunchedEffect(enabled) {
        if (!enabled) {
            fps.value = 0.0
            return@LaunchedEffect
        }

        val timeSource = TimeSource.Monotonic
        var frameCount = 0
        var lastUpdate = timeSource.markNow()

        while (true) {
            frameCount++
            val elapsed = lastUpdate.elapsedNow()
            if (elapsed.inWholeMilliseconds >= 1000) {
                fps.value = frameCount * 1000.0 / elapsed.inWholeMilliseconds
                frameCount = 0
                lastUpdate = timeSource.markNow()
            }
            delay(16) // 约 60fps 采样
        }
    }

    return fps
}

/**
 * 性能指标收集器，用于记录关键性能数据。
 */
class PerformanceCollector {
    private val frameTimes = mutableListOf<Long>()
    private var lastFrameTime = TimeSource.Monotonic.markNow()

    /**
     * 记录一帧的渲染时间。
     */
    fun recordFrame() {
        val now = TimeSource.Monotonic.markNow()
        val frameTime = lastFrameTime.elapsedNow().inWholeMilliseconds
        frameTimes.add(frameTime)
        lastFrameTime = now

        // 只保留最近 60 帧的数据
        if (frameTimes.size > 60) {
            frameTimes.removeAt(0)
        }
    }

    /**
     * 计算平均帧时间（毫秒）。
     */
    fun getAverageFrameTime(): Double {
        if (frameTimes.isEmpty()) return 0.0
        return frameTimes.average()
    }

    /**
     * 计算当前 FPS。
     */
    fun getCurrentFps(): Double {
        val avgFrameTime = getAverageFrameTime()
        return if (avgFrameTime > 0) 1000.0 / avgFrameTime else 0.0
    }

    /**
     * 重置收集器。
     */
    fun reset() {
        frameTimes.clear()
        lastFrameTime = TimeSource.Monotonic.markNow()
    }
}
