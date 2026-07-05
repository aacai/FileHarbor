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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import zhiqiu.app.fileobservers.ui.screen.texteditor.components.isDesktopPlatform

enum class ToastPosition {
    Top, Center, Bottom
}

@Composable
fun CustomToast(
    message: String,
    visible: Boolean,
    position: ToastPosition = ToastPosition.Bottom,
    durationMillis: Long = 2000L,
    onDismiss: () -> Unit = {}
) {
    LaunchedEffect(visible, durationMillis) {
        if (visible && durationMillis > 0) {
            delay(durationMillis)
            onDismiss()
        }
    }

    val alignment = when (position) {
        ToastPosition.Top -> Alignment.TopCenter
        ToastPosition.Center -> Alignment.Center
        ToastPosition.Bottom -> Alignment.BottomCenter
    }

    val enterTransition = when (position) {
        ToastPosition.Top -> slideInVertically(initialOffsetY = { -it }) + fadeIn()
        ToastPosition.Center -> fadeIn()
        ToastPosition.Bottom -> slideInVertically(initialOffsetY = { it }) + fadeIn()
    }

    val exitTransition = when (position) {
        ToastPosition.Top -> slideOutVertically(targetOffsetY = { -it }) + fadeOut()
        ToastPosition.Center -> fadeOut()
        ToastPosition.Bottom -> slideOutVertically(targetOffsetY = { it }) + fadeOut()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = alignment
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = enterTransition,
            exit = exitTransition,
            modifier = Modifier.padding(horizontal = 48.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xDD000000))
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = message,
                    color = Color.White,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 3
                )
            }
        }
    }
}

@Composable
fun rememberCustomToastState(): CustomToastState {
    val state = remember { CustomToastState() }
    return state
}

class CustomToastState {
    var message by mutableStateOf("")
        private set

    var visible by mutableStateOf(false)
        private set

    var position by mutableStateOf(ToastPosition.Bottom)
        private set

    fun show(
        message: String,
        position: ToastPosition = this.position,
        durationMillis: Long = 2000L
    ) {
        this.message = message
        this.position = position
        this.visible = true
    }

    fun dismiss() {
        this.visible = false
    }
}

@Composable
fun CustomToastHost(
    toastState: CustomToastState,
    durationMillis: Long = 2000L
) {
    if (isDesktopPlatform()) {
        DesktopPopupToast(
            message = toastState.message,
            visible = toastState.visible,
            position = toastState.position,
            durationMillis = durationMillis,
            onDismiss = { toastState.dismiss() }
        )
    } else {
        CustomToast(
            message = toastState.message,
            visible = toastState.visible,
            position = toastState.position,
            durationMillis = durationMillis,
            onDismiss = { toastState.dismiss() }
        )
    }
}

@Composable
private fun DesktopPopupToast(
    message: String,
    visible: Boolean,
    position: ToastPosition,
    durationMillis: Long,
    onDismiss: () -> Unit
) {
    LaunchedEffect(visible, durationMillis) {
        if (visible && durationMillis > 0) {
            delay(durationMillis)
            onDismiss()
        }
    }

    if (!visible || message.isBlank()) return

    val alignment = when (position) {
        ToastPosition.Top -> Alignment.TopCenter
        ToastPosition.Center -> Alignment.Center
        ToastPosition.Bottom -> Alignment.BottomCenter
    }

    Popup(
        alignment = alignment,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = false)
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 48.dp, vertical = 32.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xDD000000))
                .padding(horizontal = 24.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = message,
                color = Color.White,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                maxLines = 3
            )
        }
    }
}
