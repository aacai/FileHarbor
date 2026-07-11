package zhiqiu.app.fileobservers.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun LazyColumnScrollbar(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var targetIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(targetIndex) {
        targetIndex?.let {
            listState.animateScrollToItem(it)
            targetIndex = null
        }
    }

    Box(modifier = modifier) {
        content()

        val layoutInfo = listState.layoutInfo
        val totalItems = layoutInfo.totalItemsCount
        val visibleItems = layoutInfo.visibleItemsInfo.size
        if (totalItems > visibleItems && visibleItems > 0) {
            val firstVisibleItem = listState.firstVisibleItemIndex
            val firstVisibleScroll = listState.firstVisibleItemScrollOffset
            val maxScroll = (totalItems - visibleItems).coerceAtLeast(1)

            // 基于真实 item 高度和滚动偏移计算滑块位置
            val visibleItem = layoutInfo.visibleItemsInfo.firstOrNull()
            val itemHeight = visibleItem?.size?.toFloat() ?: 100f
            val totalScrollableHeight = (totalItems - visibleItems) * itemHeight
            val scrollOffset = firstVisibleItem * itemHeight + firstVisibleScroll.toFloat()
            val scrollFraction = (scrollOffset / totalScrollableHeight.coerceAtLeast(1f)).coerceIn(0f, 1f)

            val thumbHeightFraction = (visibleItems.toFloat() / totalItems.toFloat()).coerceIn(0.03f, 1f)
            val maxThumbOffsetFraction = 1f - thumbHeightFraction
            val thumbOffsetFraction = scrollFraction * maxThumbOffsetFraction

            // 外层 Box 作为热区，宽度 24dp 便于点击和拖拽
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .fillMaxHeight()
                    .width(24.dp)
                    .padding(vertical = 2.dp)
                    .scrollbarDrag({ thumbHeightFraction }, { thumbOffsetFraction }, maxScroll) { index ->
                        targetIndex = index
                    }
            ) {
                // 内层滑块为视觉元素，宽度 8dp 居中显示，保持纤细外观
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .align(Alignment.Center)
                        .fillMaxHeight(thumbHeightFraction)
                        .graphicsLayer { translationY = size.height * thumbOffsetFraction / thumbHeightFraction }
                        .background(
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                            shape = MaterialTheme.shapes.extraSmall
                        )
                )
            }
        }
    }
}

private fun Modifier.scrollbarDrag(
    thumbHeightFraction: () -> Float,
    thumbOffsetFraction: () -> Float,
    maxScroll: Int,
    onScrollTo: (Int) -> Unit
): Modifier = this.pointerInput(maxScroll) {
    awaitEachGesture {
        val trackHeightPx = size.height.toFloat()
        val thumbHeightPx = trackHeightPx * thumbHeightFraction()
        val maxThumbTravelPx = trackHeightPx - thumbHeightPx

        val down = awaitFirstDown(requireUnconsumed = false)
        val clickY = down.position.y
        val currentThumbTopPx = thumbOffsetFraction() * trackHeightPx
        val isInThumb = clickY in currentThumbTopPx..(currentThumbTopPx + thumbHeightPx)

        if (!isInThumb) {
            val targetThumbTop = (clickY - thumbHeightPx / 2f).coerceIn(0f, maxThumbTravelPx)
            val targetFraction = targetThumbTop / maxThumbTravelPx
            val targetIndex = (targetFraction * maxScroll).roundToInt()
            onScrollTo(targetIndex)
        }

        var lastY = down.position.y
        drag(down.id) { change ->
            change.consume()
            val newY = change.position.y
            val delta = newY - lastY
            lastY = newY
            val newThumbTop = if (isInThumb) {
                (currentThumbTopPx + delta).coerceIn(0f, maxThumbTravelPx)
            } else {
                (newY - thumbHeightPx / 2f).coerceIn(0f, maxThumbTravelPx)
            }
            val targetFraction = newThumbTop / maxThumbTravelPx
            val targetIndex = (targetFraction * maxScroll).roundToInt()
            onScrollTo(targetIndex)
        }
    }
}
