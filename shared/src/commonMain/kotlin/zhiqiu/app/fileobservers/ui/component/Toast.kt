package zhiqiu.app.fileobservers.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
import kotlinx.coroutines.delay

enum class ToastPosition {
    Top, Center, Bottom
}

data class ToastUi(
    val message: String = "",
    val visible: Boolean = false,
    val position: ToastPosition = ToastPosition.Bottom,
    val durationMillis: Long = 2000L,
    val generation: Int = 0,
)

/** 全应用唯一 Toast 状态，避免各页面各自 remember 导致 Host 对不上 */
object AppToast {
    val state = CustomToastState()
}

class CustomToastState {
    var ui by mutableStateOf(ToastUi())
        private set

    fun show(
        message: String,
        position: ToastPosition = ui.position,
        durationMillis: Long = 2000L
    ) {
        ui =
            ui.copy(
                message = message,
                position = position,
                durationMillis = durationMillis,
                generation = ui.generation + 1,
                visible = true,
            )
    }

    fun dismiss() {
        ui = ui.copy(visible = false)
    }
}

/** 兼容旧调用：统一返回全局 [AppToast.state] */
@Composable
fun rememberCustomToastState(): CustomToastState = AppToast.state

/**
 * 全局 Toast 宿主：挂在 [App] 根布局，用 [Popup] 浮层（不挡点击、各平台稳定）。
 */
@Composable
fun CustomToastHost(
    toastState: CustomToastState = AppToast.state,
    defaultDurationMillis: Long = 2000L,
) {
    val ui = toastState.ui
    val durationMillis =
        if (ui.durationMillis > 0) ui.durationMillis else defaultDurationMillis

    LaunchedEffect(ui.visible, ui.generation, durationMillis) {
        if (ui.visible && durationMillis > 0) {
            delay(durationMillis)
            toastState.dismiss()
        }
    }

    if (!ui.visible || ui.message.isBlank()) return

    val alignment =
        when (ui.position) {
            ToastPosition.Top -> Alignment.TopCenter
            ToastPosition.Center -> Alignment.Center
            ToastPosition.Bottom -> Alignment.BottomCenter
        }

    Popup(
        alignment = alignment,
        onDismissRequest = { toastState.dismiss() },
        properties = PopupProperties(focusable = false, dismissOnBackPress = false)
    ) {
        Box(
            modifier =
                Modifier.padding(horizontal = 48.dp).then(
                    if (ui.position == ToastPosition.Bottom) {
                        Modifier.padding(bottom = 80.dp)
                    } else if (ui.position == ToastPosition.Top) {
                        Modifier.padding(top = 48.dp)
                    } else {
                        Modifier
                    }
                )
                    .widthIn(max = 400.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xE6000000))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = ui.message,
                color = Color.White,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                maxLines = 3
            )
        }
    }
}
