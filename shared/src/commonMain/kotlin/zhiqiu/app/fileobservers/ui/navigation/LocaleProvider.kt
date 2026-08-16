package zhiqiu.app.fileobservers.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import java.util.Locale

/**
 * 当前 Locale CompositionLocal
 */
val LocalLocale = compositionLocalOf<Locale> { Locale.getDefault() }

/**
 * 当前语言代码 CompositionLocal
 */
val LocalLanguageCode = compositionLocalOf<String> { "en" }

/**
 * Locale Provider Composable
 * 提供当前 Locale 和语言代码给整个应用
 *
 * @param languageCode 当前语言代码（zh-CN, en, follow-system）
 * @param content 子组件
 */
@Composable
fun LocaleProvider(
    languageCode: String,
    content: @Composable () -> Unit
) {
    val locale = remember(languageCode) {
        when (languageCode) {
            "zh-CN" -> Locale.SIMPLIFIED_CHINESE
            "en" -> Locale.ENGLISH
            "follow-system", null -> Locale.getDefault()
            else -> Locale.forLanguageTag(languageCode)
        }
    }

    CompositionLocalProvider(
        LocalLocale provides locale,
        LocalLanguageCode provides (languageCode ?: "follow-system")
    ) {
        content()
    }
}

/**
 * 获取当前语言代码
 */
@Composable
fun currentLanguageCode(): String {
    return LocalLanguageCode.current
}

/**
 * 获取当前 Locale
 */
@Composable
fun currentLocale(): Locale {
    return LocalLocale.current
}
