package zhiqiu.app.fileharbor.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileharbor.data.AppDataCleaner
import zhiqiu.app.fileharbor.data.SettingsRepository
import zhiqiu.app.fileharbor.util.setLanguage

class SettingsViewModel(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val darkMode: Flow<String> = settingsRepository.darkMode
    val language: Flow<String> = settingsRepository.language
    val showHiddenFiles: Flow<String> = settingsRepository.showHiddenFiles
    val hideOsJunkFiles: Flow<String> = settingsRepository.hideOsJunkFiles
    val listMotionStyle: Flow<String> = settingsRepository.listMotionStyle
    val desktopClickToSelect: Flow<String> = settingsRepository.desktopClickToSelect
    val editorFont: Flow<String> = settingsRepository.editorFont
    val decompileType: Flow<String> = settingsRepository.decompileType
    val decompileJadxMode: Flow<String> = settingsRepository.decompileJadxMode
    val autoLoadAllDex: Flow<String> = settingsRepository.autoLoadAllDex
    val apkSignV1: Flow<String> = settingsRepository.apkSignV1
    val apkSignV2: Flow<String> = settingsRepository.apkSignV2
    val apkSignV3: Flow<String> = settingsRepository.apkSignV3
    val apkAutoResign: Flow<String> = settingsRepository.apkAutoResign
    val apkExtractDir: Flow<String> = settingsRepository.apkExtractDir
    val xmlAnnotateEnabled: Flow<String> = settingsRepository.xmlAnnotateEnabled
    val apkExportAnnotate: Flow<String> = settingsRepository.apkExportAnnotate
    val xmlAnnotateMaxLines: Flow<String> = settingsRepository.xmlAnnotateMaxLines
    val xmlAnnotateExpandFiles: Flow<String> = settingsRepository.xmlAnnotateExpandFiles
    val terminalType: Flow<String> = settingsRepository.terminalType

    private var isClearingData = false

    fun setDarkMode(mode: String) {
        viewModelScope.launch { settingsRepository.setDarkMode(mode) }
    }

    fun selectLanguage(lang: String, onRecreate: () -> Unit) {
        viewModelScope.launch {
            settingsRepository.setLanguage(lang)
            val needsRecreate = setLanguage(
                when (lang) {
                    SettingsRepository.VALUE_LANG_ZH_CN -> "zh-CN"
                    SettingsRepository.VALUE_LANG_EN -> "en"
                    SettingsRepository.VALUE_FOLLOW_SYSTEM -> null
                    else -> lang
                }
            )
            if (needsRecreate) {
                onRecreate()
            }
        }
    }

    fun setShowHiddenFiles(show: Boolean) {
        viewModelScope.launch { settingsRepository.setShowHiddenFiles(show) }
    }

    fun setHideOsJunkFiles(hide: Boolean) {
        viewModelScope.launch { settingsRepository.setHideOsJunkFiles(hide) }
    }

    fun setAutoLoadAllDex(auto: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoLoadAllDex(auto) }
    }

    fun setTerminalType(type: String) {
        viewModelScope.launch { settingsRepository.setTerminalType(type) }
    }

    fun setListMotionStyle(style: String) {
        viewModelScope.launch { settingsRepository.setListMotionStyle(style) }
    }

    fun setDesktopClickToSelect(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDesktopClickToSelect(enabled) }
    }

    fun setEditorFont(fontId: String) {
        viewModelScope.launch { settingsRepository.setEditorFont(fontId) }
    }

    fun setDecompile(type: String, jadxMode: String) {
        viewModelScope.launch {
            settingsRepository.setDecompileType(type)
            settingsRepository.setDecompileJadxMode(jadxMode)
        }
    }

    fun setApkSignV1(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setApkSignV1(enabled) }
    }

    fun setApkSignV2(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setApkSignV2(enabled) }
    }

    fun setApkSignV3(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setApkSignV3(enabled) }
    }

    fun setApkAutoResign(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setApkAutoResign(enabled) }
    }

    fun setApkExtractDir(path: String) {
        viewModelScope.launch { settingsRepository.setApkExtractDir(path.trim()) }
    }

    fun setXmlAnnotateEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setXmlAnnotateEnabled(enabled) }
    }

    fun setApkExportAnnotate(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setApkExportAnnotate(enabled) }
    }

    fun setXmlAnnotateExpandFiles(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setXmlAnnotateExpandFiles(enabled) }
    }

    fun setXmlAnnotateMaxLines(value: String) {
        val lines = value.trim().toIntOrNull()?.coerceIn(1, 500) ?: 50
        viewModelScope.launch { settingsRepository.setXmlAnnotateMaxLines(lines) }
    }

    fun clearCachedData(onSuccess: () -> Unit) {
        if (isClearingData) return
        viewModelScope.launch {
            isClearingData = true
            runCatching {
                withContext(Dispatchers.IO) { AppDataCleaner.clearCachedData() }
            }.onSuccess {
                onSuccess()
            }
            isClearingData = false
        }
    }
}
