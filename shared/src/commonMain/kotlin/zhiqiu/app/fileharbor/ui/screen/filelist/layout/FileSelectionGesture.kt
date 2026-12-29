package zhiqiu.app.fileharbor.ui.screen.filelist

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import kotlin.math.abs

private const val SWIPE_DIRECTION_THRESHOLD_DP = 20f
private const val SWIPE_TRIGGER_THRESHOLD_DP = 80f
private const val SWIPE_DIRECTION_RATIO = 1.5f

internal fun Modifier.fileSelectionGesture(
    currentOnSwipeSelect: (() -> Unit)?,
    onSwipeOffsetChange: (Float) -> Unit,
): Modifier = this.pointerInput(currentOnSwipeSelect) {
    // Android 只禁用行位移动画，手势本身保留：滑动时靠背景高亮反馈，
    // 不会触发 graphicsLayer 平移导致的 HWUI prepareTree 栈溢出。
    val swipeCallback = currentOnSwipeSelect ?: return@pointerInput
    val directionThreshold = SWIPE_DIRECTION_THRESHOLD_DP.dp.toPx()
    val triggerThreshold = SWIPE_TRIGGER_THRESHOLD_DP.dp.toPx()
    val eventPass = PointerEventPass.Initial

    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = eventPass)
        // 鼠标和桌面触控板的拖动交给系统拖放；只有触屏手势可以滑选。
        if (down.type != PointerType.Touch) return@awaitEachGesture
        var totalDragX = 0f
        var totalDragY = 0f
        var isHorizontal = false
        var isVertical = false
        var currentOffset = 0f
        onSwipeOffsetChange(0f)

        do {
            val event = awaitPointerEvent(eventPass)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break

            val dx = change.positionChange().x
            val dy = change.positionChange().y
            totalDragX += abs(dx)
            totalDragY += abs(dy)

            if (!isHorizontal && !isVertical) {
                when {
                    totalDragX > directionThreshold && totalDragX > totalDragY * SWIPE_DIRECTION_RATIO -> {
                        isHorizontal = true
                    }
                    totalDragY > directionThreshold && totalDragY > totalDragX * SWIPE_DIRECTION_RATIO -> {
                        isVertical = true
                    }
                }
            }

            when {
                isHorizontal -> {
                    change.consume()
                    currentOffset += dx
                    onSwipeOffsetChange(currentOffset)
                }
                isVertical -> {
                    onSwipeOffsetChange(0f)
                    break
                }
            }
        } while (true)

        if (isHorizontal && abs(currentOffset) > triggerThreshold) {
            swipeCallback()
        }
        onSwipeOffsetChange(0f)
    }
}
