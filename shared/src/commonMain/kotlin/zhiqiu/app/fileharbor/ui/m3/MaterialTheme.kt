package zhiqiu.app.fileharbor.ui.m3

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import zhiqiu.applewidgets.kmp.theme.LocalContentColor as AwLocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkColors
import zhiqiu.applewidgets.kmp.oink.theme.OinkRadii
import zhiqiu.applewidgets.kmp.oink.theme.OinkShape
import zhiqiu.applewidgets.kmp.oink.theme.OinkTextStyles
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

/**
 * 主题兼容映射层：色板 / 字体 / 圆角全部映射到 [OinkTheme]，不含任何 Material 3 视觉。
 */
@Immutable
data class ColorScheme(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainerLowest: Color,
    val surfaceBright: Color,
    val surfaceDim: Color,
    val inverseSurface: Color,
    val inverseOnSurface: Color,
    val inversePrimary: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val outline: Color,
    val outlineVariant: Color,
    val scrim: Color,
)

@Immutable
data class Typography(
    val displayLarge: TextStyle,
    val displayMedium: TextStyle,
    val displaySmall: TextStyle,
    val headlineLarge: TextStyle,
    val headlineMedium: TextStyle,
    val headlineSmall: TextStyle,
    val titleLarge: TextStyle,
    val titleMedium: TextStyle,
    val titleSmall: TextStyle,
    val bodyLarge: TextStyle,
    val bodyMedium: TextStyle,
    val bodySmall: TextStyle,
    val labelLarge: TextStyle,
    val labelMedium: TextStyle,
    val labelSmall: TextStyle,
)

@Immutable
data class Shapes(
    val extraSmall: Shape = OinkShape(OinkRadii.r1),
    val small: Shape = OinkShape(OinkRadii.r1),
    val medium: Shape = OinkShape(OinkRadii.r2),
    val large: Shape = OinkShape(OinkRadii.r3),
    val extraLarge: Shape = OinkShape(OinkRadii.r4),
)

fun OinkColors.toColorScheme(): ColorScheme = ColorScheme(
    primary = accent,
    onPrimary = onAccent,
    primaryContainer = accentSoft,
    onPrimaryContainer = accentText,
    secondary = text2,
    onSecondary = onInverse,
    secondaryContainer = well,
    onSecondaryContainer = text,
    tertiary = accent,
    onTertiary = onAccent,
    tertiaryContainer = accentTint,
    onTertiaryContainer = accentText,
    background = bg,
    onBackground = text,
    surface = this.surface,
    onSurface = text,
    surfaceVariant = well,
    onSurfaceVariant = text2,
    surfaceContainer = card,
    surfaceContainerHigh = raised,
    surfaceContainerHighest = wellHi,
    surfaceContainerLow = this.surface,
    surfaceContainerLowest = bg,
    surfaceBright = raised,
    surfaceDim = well2,
    inverseSurface = inverse,
    inverseOnSurface = onInverse,
    inversePrimary = accentFill,
    error = danger,
    onError = Color.White,
    errorContainer = dangerSoft,
    onErrorContainer = dangerText,
    outline = line2,
    outlineVariant = line,
    scrim = this.scrim,
)

fun OinkTextStyles.toTypography(): Typography = Typography(
    displayLarge = display,
    displayMedium = h1,
    displaySmall = h2,
    headlineLarge = h2,
    headlineMedium = h3,
    headlineSmall = h4,
    titleLarge = h3,
    titleMedium = h4,
    titleSmall = label,
    bodyLarge = bodyLarge,
    bodyMedium = body,
    bodySmall = caption,
    labelLarge = label,
    labelMedium = caption,
    labelSmall = micro,
)

/** 兼容旧调用的 LocalContentColor，实际由 applewidgets-ui 提供。 */
val LocalContentColor: androidx.compose.runtime.ProvidableCompositionLocal<Color> = AwLocalContentColor

object MaterialTheme {
    val colorScheme: ColorScheme
        @Composable @ReadOnlyComposable
        get() = OinkTheme.colors.toColorScheme()

    val typography: Typography
        @Composable @ReadOnlyComposable
        get() = OinkTheme.textStyles.toTypography()

    val shapes: Shapes
        @Composable @ReadOnlyComposable
        get() = Shapes()
}
