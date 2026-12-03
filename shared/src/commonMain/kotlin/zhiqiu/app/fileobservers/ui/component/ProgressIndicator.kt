package zhiqiu.app.fileobservers.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import zhiqiu.applewidgets.kmp.oink.basic.OinkButton
import zhiqiu.applewidgets.kmp.oink.basic.OinkButtonVariant
import zhiqiu.applewidgets.kmp.oink.basic.OinkProgress
import zhiqiu.applewidgets.kmp.oink.basic.OinkProgressColors
import zhiqiu.applewidgets.kmp.oink.basic.OinkProgressDefaults
import zhiqiu.applewidgets.kmp.oink.basic.OinkText
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

/**
 * 兼容旧调用的进度条；实现统一委托给 OinkProgress。
 * @param progress 0f–1f 为确定进度；传 null 表示不确定进度。
 */
@Composable
fun MacProgressIndicator(
    progress: Float? = null,
    modifier: Modifier = Modifier,
    trackColor: Color = Color.Unspecified,
    progressColor: Color = Color.Unspecified
) {
    val defaults = OinkProgressDefaults.colors()
    OinkProgress(
        modifier = modifier,
        progress = progress,
        color = progressColor,
        colors = OinkProgressColors(
            track = if (trackColor == Color.Unspecified) defaults.track else trackColor,
            indicator = if (progressColor == Color.Unspecified) defaults.indicator else progressColor,
        ),
    )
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
                    .background(OinkTheme.colors.fill)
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
                    OinkText(
                        text = title,
                        style = OinkTheme.textStyles.body,
                        color = OinkTheme.colors.text2,
                        modifier = Modifier.weight(1f),
                    )
                    if (progress != null) {
                        Spacer(Modifier.width(12.dp))
                        OinkText(
                            text = "${progress.times(100).toInt()}%",
                            style = OinkTheme.textStyles.body,
                            color = OinkTheme.colors.accentText,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            MacProgressIndicator(progress = progress)
            if (cancellable) {
                Spacer(Modifier.height(20.dp))
                OinkButton(
                    text = cancelLabel,
                    onClick = onCancel,
                    variant = OinkButtonVariant.Ghost,
                )
            }
        }
    }
}
