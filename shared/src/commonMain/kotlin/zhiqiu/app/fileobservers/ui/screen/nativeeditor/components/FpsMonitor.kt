package zhiqiu.app.fileobservers.ui.screen.nativeeditor.components

import zhiqiu.app.fileobservers.ui.screen.nativeeditor.*

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.CancellationException

/**
 * 真实帧率监控：基于 Compose 的帧时钟（[withFrameNanos]）测量实际渲染帧间隔，
 * 而非用 delay 估算协程节拍。仅在 [enabled] 时启动，返回每秒实际渲染的帧数。
 *
 * 注意：空闲（无重组/无帧产生）时帧时钟不会推进，循环会挂起，FPS 保持上一拍的值；
 * 滚动/输入等产生连续帧时即可读到真实帧率。
 */
@Composable
fun rememberFpsMonitor(enabled: Boolean = false): State<Double> {
    val fps = remember { mutableStateOf(0.0) }
    LaunchedEffect(enabled) {
        if (!enabled) {
            fps.value = 0.0
            return@LaunchedEffect
        }
        var frameCount = 0
        var windowStart = 0L
        var started = false
        try {
            while (true) {
                val frameTime = withFrameNanos { it }
                if (!started) {
                    windowStart = frameTime
                    started = true
                    continue
                }
                frameCount++
                val elapsedMs = (frameTime - windowStart) / 1_000_000.0
                if (elapsedMs >= 1000.0) {
                    fps.value = frameCount * 1000.0 / elapsedMs
                    frameCount = 0
                    windowStart = frameTime
                }
            }
        } catch (_: CancellationException) {
            // 组合消失时正常取消，无需处理
        }
    }
    return fps
}
