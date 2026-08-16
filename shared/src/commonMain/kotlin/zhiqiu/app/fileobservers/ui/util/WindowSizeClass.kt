package zhiqiu.app.fileobservers.ui.util

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable

/**
 * 窗口尺寸类别
 * 用于响应式布局设计
 */
enum class WindowSizeClass {
    COMPACT,    // < 600dp，通常为手机竖屏
    MEDIUM,     // 600dp - 840dp，通常为平板竖屏或大屏手机
    EXPANDED    // >= 840dp，通常为平板横屏或桌面
}

/**
 * 获取当前窗口尺寸类别
 * 使用 Material3 adaptive API 检测窗口宽度
 */
@Composable
fun rememberWindowSizeClass(): WindowSizeClass {
    val windowAdaptiveInfo = currentWindowAdaptiveInfo()
    val windowSizeClass = windowAdaptiveInfo.windowSizeClass

    return when {
        windowSizeClass.isWidthAtLeastBreakpoint(840) -> WindowSizeClass.EXPANDED
        windowSizeClass.isWidthAtLeastBreakpoint(600) -> WindowSizeClass.MEDIUM
        else -> WindowSizeClass.COMPACT
    }
}
