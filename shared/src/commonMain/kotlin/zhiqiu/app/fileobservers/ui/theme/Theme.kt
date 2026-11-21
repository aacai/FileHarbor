package zhiqiu.app.fileobservers.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.navigation.LocalThemeAnimationState
import zhiqiu.applewidgets.kmp.oink.theme.OinkAccent
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.applewidgets.kmp.oink.theme.oinkAppleColors
import zhiqiu.applewidgets.kmp.oink.theme.oinkAppleTextStyles
import zhiqiu.applewidgets.kmp.oink.theme.oinkDarkColors
import zhiqiu.applewidgets.kmp.oink.theme.oinkLightColors
import zhiqiu.applewidgets.kmp.theme.AppleWidgetsTheme
import kotlin.math.max
import kotlin.math.sqrt

@Composable
fun FileObserversTheme(
    settingsRepository: SettingsRepository,
    content: @Composable () -> Unit
) {
    val darkMode by settingsRepository.darkMode.collectAsState(initial = SettingsRepository.VALUE_FOLLOW_SYSTEM)
    val isSystemDark = isSystemInDarkTheme()
    val isDark = when (darkMode) {
        SettingsRepository.VALUE_DARK -> true
        SettingsRepository.VALUE_LIGHT -> false
        else -> isSystemDark
    }
    val animationState = LocalThemeAnimationState.current
    val oinkColors = if (isDark) oinkDarkColors(OinkAccent.Blue) else oinkLightColors(OinkAccent.Blue)
    val oldBackgroundColor = if (animationState.oldDark) {
        oinkDarkColors(OinkAccent.Blue).bg
    } else {
        oinkLightColors(OinkAccent.Blue).bg
    }

    ApplySystemBarStyle(
        isDark = isDark,
        followSystem = darkMode == SettingsRepository.VALUE_FOLLOW_SYSTEM
    )

    OinkTheme(colors = oinkColors) {
        AppleWidgetsTheme(
            colors = oinkAppleColors(OinkTheme.colors),
            textStyles = oinkAppleTextStyles(OinkTheme.textStyles),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        drawContent()
                        if (animationState.isAnimating) {
                            val origin = animationState.origin
                            val maxRadius = sqrt(
                                max(origin.x, size.width - origin.x).let { it * it } +
                                    max(origin.y, size.height - origin.y).let { it * it }
                            )
                            val radius = animationState.progress * maxRadius
                            val mask = Path().apply {
                                fillType = PathFillType.EvenOdd
                                addRect(Rect(0f, 0f, size.width, size.height))
                                addOval(
                                    Rect(
                                        origin.x - radius,
                                        origin.y - radius,
                                        origin.x + radius,
                                        origin.y + radius
                                    )
                                )
                            }
                            drawPath(path = mask, color = oldBackgroundColor)
                        }
                    }
            ) {
                content()
            }
        }
    }
}
