package zhiqiu.app.fileobservers.ui.theme

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Composable
actual fun ApplySystemBarStyle(isDark: Boolean, followSystem: Boolean) {
    val context = LocalContext.current
    val activity = context as? Activity ?: return
    SideEffect {
        val window = activity.window
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            val backgroundColor = if (isDark) {
                android.graphics.Color.BLACK
            } else {
                android.graphics.Color.WHITE
            }
            window.statusBarColor = backgroundColor
            window.navigationBarColor = backgroundColor
        }
    }
}

@Composable
actual fun rememberTitleBarContentInset(): Dp = 0.dp
