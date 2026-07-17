package zhiqiu.app.fileobservers.ui.platform

import androidx.compose.runtime.Composable

/**
 * App 从后台回到前台时回调（Android Activity ON_RESUME）。
 * Desktop 无对应生命周期，为空实现。
 */
@Composable
expect fun OnAppResume(onResume: () -> Unit)
