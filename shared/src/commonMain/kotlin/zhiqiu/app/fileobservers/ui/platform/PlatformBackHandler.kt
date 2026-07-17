package zhiqiu.app.fileobservers.ui.platform

import androidx.compose.runtime.Composable

/**
 * 拦截系统返回（Android OnBackPressed / 手势返回）。
 * Desktop 无系统返回，由按键事件自行处理，此处为空实现。
 */
@Composable
expect fun PlatformBackHandler(
    enabled: Boolean = true,
    onBack: () -> Unit,
)

/** Android 上结束 Activity；其它平台为空操作 */
@Composable
expect fun rememberFinishApp(): () -> Unit
