package zhiqiu.app.fileobservers.util

import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import zhiqiu.app.fileobservers.data.SettingsPersistence
import zhiqiu.app.fileobservers.data.SettingsRepository
import java.util.Locale

/**
 * Desktop 平台 LanguageHelper actual 实现
 * 使用 Locale.setDefault() + SettingsPersistence 持久化
 */

actual fun setLanguage(languageCode: String?): Boolean {
    val locale = when (languageCode) {
        "zh-CN" -> Locale.SIMPLIFIED_CHINESE
        "en" -> Locale.ENGLISH
        null, "follow-system" -> Locale.getDefault()
        else -> Locale.forLanguageTag(languageCode)
    }

    // 设置 JVM 默认 Locale
    Locale.setDefault(locale)

    GlobalScope.launch {
        val value = when (languageCode) {
            "zh-CN" -> SettingsRepository.VALUE_LANG_ZH_CN
            "en" -> SettingsRepository.VALUE_LANG_EN
            null, "follow-system" -> SettingsRepository.VALUE_FOLLOW_SYSTEM
            else -> languageCode
        }
        SettingsPersistence.save(SettingsRepository.KEY_LANGUAGE, value)
    }

    // Desktop 平台不需要 recreate
    return false
}

actual fun getCurrentLanguage(): String? {
    return runCatching {
        kotlinx.coroutines.runBlocking {
            SettingsPersistence.load()[SettingsRepository.KEY_LANGUAGE]
        }
    }.getOrNull()?.let { lang ->
        when (lang) {
            SettingsRepository.VALUE_LANG_ZH_CN -> "zh-CN"
            SettingsRepository.VALUE_LANG_EN -> "en"
            SettingsRepository.VALUE_FOLLOW_SYSTEM -> null
            else -> lang
        }
    }
}

actual fun getLanguageDisplayName(languageCode: String?): String {
    return when (languageCode) {
        "zh-CN" -> "简体中文"
        "en" -> "English"
        null, "follow-system" -> "跟随系统"
        else -> languageCode
    }
}