package zhiqiu.app.fileobservers.ui.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.m3.Text
import zhiqiu.app.fileobservers.ui.m3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private fun macBlue(isDark: Boolean): Color = if (isDark) Color(0xFF0A84FF) else Color(0xFF007AFF)
private fun macTrack(isDark: Boolean): Color = if (isDark) Color(0xFF3A3A3C) else Color(0xFFE5E5EA)

/**
 * macOS 风格进度条。
 * @param progress 0f–1f 为确定进度；传 null 表示不确定进度（滑动动画）。
 */
@Composable
fun MacProgressIndicator(
    progress: Float? = null,
    modifier: Modifier = Modifier,
    trackColor: Color = Color.Unspecified,
    progressColor: Color = Color.Unspecified
) {
    val isDark = isSystemInDarkTheme()
    val track = if (trackColor == Color.Unspecified) macTrack(isDark) else trackColor
    val fill = if (progressColor == Color.Unspecified) macBlue(isDark) else progressColor
    val gradient = Brush.verticalGradient(
        colors = listOf(fill.copy(alpha = 0.92f), fill)
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50))
            .background(track)
    ) {
        if (progress != null) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(50))
                    .background(gradient)
            )
        } else {
            val transition = rememberInfiniteTransition(label = "progress")
            val x by transition.animateFloat(
                0f, 1f,
                infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart)
            )
            val seg = maxWidth * 0.4f
            val offsetX = -seg + (maxWidth + seg) * x
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(seg)
                    .offset(x = offsetX)
                    .clip(RoundedCornerShape(50))
                    .background(gradient)
            )
        }
    }
}

/**
 * 居中加载进度覆盖层：单行标题（可选）+ 百分比（可选）+ macOS 风格进度条。
 * 适合整页加载场景，统一布局风格。
 *
 * @param showCard true 时显示半透明遮罩 + 居中卡片（对话框样式），用于需要
 *                 明确模态反馈的场景（如反编译）；false 时仅居中内容、背景透明。
 */
@Composable
fun ProgressOverlay(
    title: String? = null,
    progress: Float? = null,
    showCard: Boolean = false,
    cancellable: Boolean = false,
    cancelLabel: String = "Cancel",
    onCancel: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val blue = macBlue(isDark)

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (showCard) {
                    // 模态遮罩：消费空白区域点击，阻止事件穿透到下层主界面
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                } else {
                    Modifier
                }
            )
            .background(if (showCard) Color.Black.copy(alpha = 0.45f) else Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = if (showCard) {
                Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth(0.82f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(24.dp)
            } else {
                Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth(0.82f)
            },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (title != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (progress != null) {
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "${progress.times(100).toInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = blue
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            MacProgressIndicator(progress = progress)
            if (cancellable) {
                Spacer(Modifier.height(20.dp))
                TextButton(onClick = onCancel) {
                    Text(cancelLabel)
                }
            }
        }
    }
}
