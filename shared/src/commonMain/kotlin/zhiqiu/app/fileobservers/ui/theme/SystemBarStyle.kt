package zhiqiu.app.fileobservers.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp

/**
 * 应用系统栏（状态栏 / macOS 原生标题栏）的深浅外观。
 */
@Composable
expect fun ApplySystemBarStyle(isDark: Boolean, followSystem: Boolean)

/**
 * 内容需要预留的顶部内边距。
 *
 * 在 macOS 桌面端启用「内容延伸进标题栏」后，标题栏并入客户区，
 * App 背景会画到窗口顶部（从而标题栏颜色=App 背景色），此时内容需向下偏移
 * 该内边距以避开原生红绿灯按钮。其它平台返回 0。
 */
@Composable
expect fun rememberTitleBarContentInset(): Dp
