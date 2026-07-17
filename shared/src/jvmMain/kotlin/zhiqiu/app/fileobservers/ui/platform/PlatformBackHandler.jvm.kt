package zhiqiu.app.fileobservers.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    // Desktop：系统返回由 Key.Back / Escape 处理
}

@Composable
actual fun rememberFinishApp(): () -> Unit = remember { {} }
