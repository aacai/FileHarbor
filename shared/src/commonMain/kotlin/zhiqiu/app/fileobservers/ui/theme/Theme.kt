package zhiqiu.app.fileobservers.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.navigation.LocalThemeAnimationState
import kotlin.math.max
import kotlin.math.sqrt

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    secondary = SecondaryDark,
    tertiary = PrimaryDark,
    background = SurfaceDark,
    surface = SurfaceDark,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = TextPrimaryDark,
    onSurface = TextPrimaryDark
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryLight,
    secondary = SecondaryLight,
    tertiary = PrimaryLight,
    background = SurfaceLight,
    surface = SurfaceLight,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = TextPrimaryLight,
    onSurface = TextPrimaryLight
)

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
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val animationState = LocalThemeAnimationState.current

    ApplySystemBarStyle(
        isDark = isDark,
        followSystem = darkMode == SettingsRepository.VALUE_FOLLOW_SYSTEM
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography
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
                        val oldBackgroundColor = if (animationState.oldDark) DarkColorScheme.background else LightColorScheme.background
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
