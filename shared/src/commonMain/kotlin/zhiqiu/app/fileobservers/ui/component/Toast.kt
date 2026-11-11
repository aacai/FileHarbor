package zhiqiu.app.fileobservers.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay

enum class ToastPosition {
    Top, Center, Bottom
}

/**
 * 全应用唯一 Toast 状态。
 * 注意：必须与 [CustomToastHost] 共用同一实例，否则 show 了也没人画。
 */
object AppToast {
    val state = CustomToastState()
}

class CustomToastState {
    // 与旧实现一致：拆开字段，保证 Compose 能精确订阅到 visible/message 变化
    var message by mutableStateOf("")
        private set

    var visible by mutableStateOf(false)
        private set

    var position by mutableStateOf(ToastPosition.Bottom)
        private set

    var durationMillis by mutableStateOf(2000L)
        private set

    private var generation by mutableStateOf(0)

    fun show(
        message: String,
        position: ToastPosition = ToastPosition.Bottom,
        durationMillis: Long = 2000L
    ) {
        this.message = message
        this.position = position
        this.durationMillis = durationMillis
        this.generation += 1
        this.visible = true
    }

    fun dismiss() {
        visible = false
    }

    /** 供 Host 订阅自动消失 */
    internal fun observeGeneration(): Int = generation
}

/** 兼容旧调用：统一返回全局 [AppToast.state] */
@Composable
fun rememberCustomToastState(): CustomToastState = AppToast.state

/**
 * 全局 Toast 宿主。
 *
 * 用 [Popup] 叠在对话框之上（详情弹窗也是 Popup，普通 zIndex 盖不住）。
 * 同时保留一层 in-tree overlay，避免个别平台 Popup 异常时完全没反馈。
 */
@Composable
fun CustomToastHost(
    toastState: CustomToastState = AppToast.state,
    modifier: Modifier = Modifier,
) {
    val visible = toastState.visible
    val message = toastState.message
    val position = toastState.position
    val durationMillis = toastState.durationMillis
    val generation = toastState.observeGeneration()

    LaunchedEffect(visible, generation, durationMillis) {
        if (visible && durationMillis > 0) {
            delay(durationMillis)
            toastState.dismiss()
        }
    }

    val show = visible && message.isNotBlank()
    val popupAlignment =
        when (position) {
            ToastPosition.Top -> Alignment.TopCenter
            ToastPosition.Center -> Alignment.Center
            ToastPosition.Bottom -> Alignment.BottomCenter
        }

    if (show) {
        Popup(
            alignment = popupAlignment,
            properties =
                PopupProperties(
                    focusable = false,
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false,
                ),
        ) {
            ToastBubble(
                message = message,
                modifier =
                    Modifier.padding(horizontal = 48.dp).then(
                        when (position) {
                            ToastPosition.Bottom -> Modifier.padding(bottom = 80.dp)
                            ToastPosition.Top -> Modifier.padding(top = 48.dp)
                            ToastPosition.Center -> Modifier
                        },
                    ),
            )
        }
    }

    // 兜底：无 Popup 场景仍能在主树里看到
    CustomToast(
        message = message,
        visible = show,
        position = position,
        modifier = modifier,
    )
}

/**
 * 实际绘制层：主树 overlay（兜底）+ [AnimatedVisibility]。
 */
@Composable
fun CustomToast(
    message: String,
    visible: Boolean,
    position: ToastPosition = ToastPosition.Bottom,
    modifier: Modifier = Modifier,
) {
    val alignment =
        when (position) {
            ToastPosition.Top -> Alignment.TopCenter
            ToastPosition.Center -> Alignment.Center
            ToastPosition.Bottom -> Alignment.BottomCenter
        }
    val enter =
        when (position) {
            ToastPosition.Top -> slideInVertically(initialOffsetY = { -it }) + fadeIn()
            ToastPosition.Center -> fadeIn()
            ToastPosition.Bottom -> slideInVertically(initialOffsetY = { it }) + fadeIn()
        }
    val exit =
        when (position) {
            ToastPosition.Top -> slideOutVertically(targetOffsetY = { -it }) + fadeOut()
            ToastPosition.Center -> fadeOut()
            ToastPosition.Bottom -> slideOutVertically(targetOffsetY = { it }) + fadeOut()
        }

    Box(
        modifier = modifier.fillMaxSize().zIndex(100f),
        contentAlignment = alignment
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = enter,
            exit = exit,
            modifier =
                Modifier.padding(horizontal = 48.dp).then(
                    when (position) {
                        ToastPosition.Bottom -> Modifier.padding(bottom = 80.dp)
                        ToastPosition.Top -> Modifier.padding(top = 48.dp)
                        ToastPosition.Center -> Modifier
                    }
                )
        ) {
            ToastBubble(message = message)
        }
    }
}

@Composable
private fun ToastBubble(
    message: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .widthIn(max = 400.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xDD000000))
                .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            color = Color.White,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 3,
        )
    }
}
