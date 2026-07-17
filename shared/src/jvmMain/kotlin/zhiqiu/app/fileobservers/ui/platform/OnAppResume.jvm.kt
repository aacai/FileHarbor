package zhiqiu.app.fileobservers.ui.platform

import androidx.compose.runtime.Composable

@Composable
actual fun OnAppResume(onResume: () -> Unit) {
    // Desktop：无 Activity onResume；列表刷新由用户手动 / 窗口逻辑处理
}
