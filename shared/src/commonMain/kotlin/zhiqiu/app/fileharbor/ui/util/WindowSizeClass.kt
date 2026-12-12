package zhiqiu.app.fileharbor.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 窗口尺寸类别，用于响应式布局。
 */
enum class WindowSizeClass {
    COMPACT, // < 600dp
    MEDIUM, // 600dp - 840dp
    EXPANDED, // >= 840dp
}

/**
 * 基于 [LocalWindowInfo] 的窗口宽度判断，不依赖 material3-adaptive。
 */
@Composable
fun rememberWindowSizeClass(): WindowSizeClass {
    val containerSize = LocalWindowInfo.current.containerSize
    val widthDp = with(LocalDensity.current) { containerSize.width.toDp() }
    return windowSizeClassForWidth(widthDp)
}

internal fun windowSizeClassForWidth(width: Dp): WindowSizeClass = when {
    width >= 840.dp -> WindowSizeClass.EXPANDED
    width >= 600.dp -> WindowSizeClass.MEDIUM
    else -> WindowSizeClass.COMPACT
}
