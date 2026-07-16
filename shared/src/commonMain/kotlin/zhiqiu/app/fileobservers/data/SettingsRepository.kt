package zhiqiu.app.fileobservers.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import zhiqiu.app.fileobservers.getDefaultWorkDirPath
import zhiqiu.app.fileobservers.getDefaultReceiveDir

class SettingsRepository {

    companion object {
        const val KEY_DARK_MODE = "dark_mode"
        const val KEY_LANGUAGE = "language"
        const val KEY_SHOW_HIDDEN_FILES = "show_hidden_files"
        const val KEY_DECOMPILE_TYPE = "decompile_type"
        const val KEY_DECOMPILE_JADX_MODE = "decompile_jadx_mode"
        const val KEY_USE_DESKTOP_UI = "use_desktop_ui"
        const val KEY_UI_STYLE = "ui_style"
        const val VALUE_UI_MOBILE = "mobile"
        const val VALUE_UI_DESKTOP = "desktop"
        const val VALUE_UI_FINDER = "finder"
        const val VALUE_FOLLOW_SYSTEM = "follow_system"
        const val VALUE_LIGHT = "light"
        const val VALUE_DARK = "dark"
        const val VALUE_LANG_ZH_CN = "zh_CN"
        const val VALUE_LANG_EN = "en"
        const val VALUE_TRUE = "true"
        const val VALUE_FALSE = "false"
        const val VALUE_DECOMPILE_JADX = "jadx"
        const val VALUE_JADX_MODE_AUTO = "auto"
        const val VALUE_JADX_MODE_RESTRUCTURE = "restructure"
        const val VALUE_JADX_MODE_SIMPLE = "simple"
        const val VALUE_JADX_MODE_FALLBACK = "fallback"
        const val VALUE_SMALI_ENGINE_WEBVIEW = "webview"
        const val VALUE_SMALI_ENGINE_NATIVE = "native"
        const val KEY_TRANSLATE_SOURCE_LANG = "translate_source_lang"
        const val KEY_TRANSLATE_TARGET_LANG = "translate_target_lang"
        const val VALUE_TRANSLATE_SOURCE_LANG_DEFAULT = "en"
        const val VALUE_TRANSLATE_TARGET_LANG_DEFAULT = "zh-CN"
        const val KEY_TRANSLATE_PROVIDER = "translate_provider"
        const val VALUE_TRANSLATE_PROVIDER_DEFAULT = "mymemory"
        const val KEY_WORK_DIR = "work_dir"
        const val KEY_AUTO_LOAD_ALL_DEX = "auto_load_all_dex"
        const val KEY_APK_SIGN_V1 = "apk_sign_v1"
        const val KEY_APK_SIGN_V2 = "apk_sign_v2"
        const val KEY_APK_SIGN_V3 = "apk_sign_v3"
        const val KEY_APK_EXTRACT_DIR = "apk_extract_dir"
        // LAN Settings
        const val KEY_LAN_DEVICE_NAME = "lan_device_name"
        const val KEY_LAN_PIN_ENABLED = "lan_pin_enabled"
        const val KEY_LAN_PIN = "lan_pin"
        const val KEY_LAN_LAST_MANUAL_IP = "lan_last_manual_ip"
        const val KEY_LAN_RECEIVE_DIR = "lan_receive_dir"
        const val KEY_SMALI_EDITOR_ENGINE = "smali_editor_engine"
        const val KEY_JAVA_DECOMPILE_ENGINE = "java_decompile_engine"
        const val VALUE_JAVA_ENGINE_WEBVIEW = "webview"
        const val VALUE_JAVA_ENGINE_NATIVE = "native"
    }

    private val _darkMode = MutableStateFlow(VALUE_FOLLOW_SYSTEM)
    val darkMode: Flow<String> = _darkMode.asStateFlow()

    private val _language = MutableStateFlow(VALUE_FOLLOW_SYSTEM)
    val language: Flow<String> = _language.asStateFlow()
    val languageFirst: String get() = _language.value

    private val _showHiddenFiles = MutableStateFlow(VALUE_TRUE)
    val showHiddenFiles: Flow<String> = _showHiddenFiles.asStateFlow()
    val showHiddenFilesFirst: Boolean get() = _showHiddenFiles.value == VALUE_TRUE

    private val _decompileType = MutableStateFlow(VALUE_DECOMPILE_JADX)
    val decompileType: Flow<String> = _decompileType.asStateFlow()
    val decompileTypeFirst: String get() = _decompileType.value

    private val _decompileJadxMode = MutableStateFlow(VALUE_JADX_MODE_AUTO)
    val decompileJadxMode: Flow<String> = _decompileJadxMode.asStateFlow()
    val decompileJadxModeFirst: String get() = _decompileJadxMode.value

    private val _translateSourceLang = MutableStateFlow(VALUE_TRANSLATE_SOURCE_LANG_DEFAULT)
    val translateSourceLang: Flow<String> = _translateSourceLang.asStateFlow()
    val translateSourceLangFirst: String get() = _translateSourceLang.value

    private val _translateTargetLang = MutableStateFlow(VALUE_TRANSLATE_TARGET_LANG_DEFAULT)
    val translateTargetLang: Flow<String> = _translateTargetLang.asStateFlow()
    val translateTargetLangFirst: String get() = _translateTargetLang.value

    private val _translateProvider = MutableStateFlow(VALUE_TRANSLATE_PROVIDER_DEFAULT)
    val translateProvider: Flow<String> = _translateProvider.asStateFlow()
    val translateProviderFirst: String get() = _translateProvider.value

    private val _useDesktopUi = MutableStateFlow(VALUE_FALSE)
    val useDesktopUi: Flow<String> = _useDesktopUi.asStateFlow()
    val useDesktopUiFirst: Boolean get() = _useDesktopUi.value == VALUE_TRUE

    private val _uiStyle = MutableStateFlow(VALUE_UI_MOBILE)
    val uiStyle: Flow<String> = _uiStyle.asStateFlow()
    val uiStyleFirst: String get() = _uiStyle.value

    private val _workDir = MutableStateFlow("")
    val workDir: Flow<String> = _workDir.asStateFlow()
    val workDirFirst: String get() = _workDir.value

    private val _autoLoadAllDex = MutableStateFlow(VALUE_TRUE)
    val autoLoadAllDex: Flow<String> = _autoLoadAllDex.asStateFlow()
    val autoLoadAllDexFirst: Boolean get() = _autoLoadAllDex.value == VALUE_TRUE

    private val _apkSignV1 = MutableStateFlow(VALUE_TRUE)
    val apkSignV1: Flow<String> = _apkSignV1.asStateFlow()
    val apkSignV1First: Boolean get() = _apkSignV1.value == VALUE_TRUE

    private val _apkSignV2 = MutableStateFlow(VALUE_TRUE)
    val apkSignV2: Flow<String> = _apkSignV2.asStateFlow()
    val apkSignV2First: Boolean get() = _apkSignV2.value == VALUE_TRUE

    private val _apkSignV3 = MutableStateFlow(VALUE_TRUE)
    val apkSignV3: Flow<String> = _apkSignV3.asStateFlow()
    val apkSignV3First: Boolean get() = _apkSignV3.value == VALUE_TRUE

    private val _apkExtractDir = MutableStateFlow(getDefaultWorkDirPath())
    val apkExtractDir: Flow<String> = _apkExtractDir.asStateFlow()
    val apkExtractDirFirst: String get() = _apkExtractDir.value

    // LAN Settings
    private val _lanDeviceName = MutableStateFlow("")
    val lanDeviceName: Flow<String> = _lanDeviceName.asStateFlow()
    val lanDeviceNameFirst: String get() = _lanDeviceName.value

    private val _lanPinEnabled = MutableStateFlow(VALUE_FALSE)
    val lanPinEnabled: Flow<String> = _lanPinEnabled.asStateFlow()
    val lanPinEnabledFirst: Boolean get() = _lanPinEnabled.value == VALUE_TRUE

    private val _lanPin = MutableStateFlow("")
    val lanPin: Flow<String> = _lanPin.asStateFlow()
    val lanPinFirst: String get() = _lanPin.value

    private val _lanLastManualIp = MutableStateFlow("")
    val lanLastManualIp: Flow<String> = _lanLastManualIp.asStateFlow()
    val lanLastManualIpFirst: String get() = _lanLastManualIp.value

    private val _lanReceiveDir = MutableStateFlow(getDefaultReceiveDir())
    val lanReceiveDir: Flow<String> = _lanReceiveDir.asStateFlow()
    val lanReceiveDirFirst: String get() = _lanReceiveDir.value

    private val _smaliEditorEngine = MutableStateFlow(VALUE_SMALI_ENGINE_WEBVIEW)
    val smaliEditorEngine: Flow<String> = _smaliEditorEngine.asStateFlow()
    val smaliEditorEngineFirst: String get() = _smaliEditorEngine.value

    private val _javaDecompileEngine = MutableStateFlow(VALUE_JAVA_ENGINE_WEBVIEW)
    val javaDecompileEngine: Flow<String> = _javaDecompileEngine.asStateFlow()
    val javaDecompileEngineFirst: String get() = _javaDecompileEngine.value

    fun apkSignSchemeFirst(): ApkSignSchemeConfig = ApkSignSchemeConfig(
        v1Enabled = apkSignV1First,
        v2Enabled = apkSignV2First,
        v3Enabled = apkSignV3First
    )

    private val _languageChanged = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val languageChanged: Flow<Unit> = _languageChanged.asSharedFlow()

    suspend fun loadSettings() {
        val store = SettingsPersistence.load()
        _darkMode.value = store[KEY_DARK_MODE] ?: VALUE_FOLLOW_SYSTEM
        _language.value = store[KEY_LANGUAGE] ?: VALUE_FOLLOW_SYSTEM
        _showHiddenFiles.value = store[KEY_SHOW_HIDDEN_FILES] ?: VALUE_TRUE
        _decompileType.value = store[KEY_DECOMPILE_TYPE] ?: VALUE_DECOMPILE_JADX
        _decompileJadxMode.value = store[KEY_DECOMPILE_JADX_MODE] ?: VALUE_JADX_MODE_AUTO
        _smaliEditorEngine.value = store[KEY_SMALI_EDITOR_ENGINE] ?: VALUE_SMALI_ENGINE_WEBVIEW
        _javaDecompileEngine.value = store[KEY_JAVA_DECOMPILE_ENGINE] ?: VALUE_JAVA_ENGINE_WEBVIEW
        _translateSourceLang.value = store[KEY_TRANSLATE_SOURCE_LANG] ?: VALUE_TRANSLATE_SOURCE_LANG_DEFAULT
        _translateTargetLang.value = store[KEY_TRANSLATE_TARGET_LANG] ?: VALUE_TRANSLATE_TARGET_LANG_DEFAULT
        _translateProvider.value = store[KEY_TRANSLATE_PROVIDER] ?: VALUE_TRANSLATE_PROVIDER_DEFAULT
        _useDesktopUi.value = store[KEY_USE_DESKTOP_UI] ?: VALUE_FALSE
        // uiStyle 向后兼容：若未设置则根据旧的 useDesktopUi 推导
        _uiStyle.value = store[KEY_UI_STYLE] ?: if (store[KEY_USE_DESKTOP_UI] == VALUE_TRUE) VALUE_UI_DESKTOP else VALUE_UI_MOBILE
        _workDir.value = store[KEY_WORK_DIR] ?: getDefaultWorkDirPath()
        _autoLoadAllDex.value = store[KEY_AUTO_LOAD_ALL_DEX] ?: VALUE_TRUE
        _apkSignV1.value = store[KEY_APK_SIGN_V1] ?: VALUE_TRUE
        _apkSignV2.value = store[KEY_APK_SIGN_V2] ?: VALUE_TRUE
        _apkSignV3.value = store[KEY_APK_SIGN_V3] ?: VALUE_TRUE
        _apkExtractDir.value = store[KEY_APK_EXTRACT_DIR] ?: getDefaultWorkDirPath()

        // Load LAN settings
        val lanStore = LanSettingsPersistence.load()
        _lanDeviceName.value = lanStore[KEY_LAN_DEVICE_NAME] ?: ""
        _lanPinEnabled.value = lanStore[KEY_LAN_PIN_ENABLED] ?: VALUE_FALSE
        _lanPin.value = lanStore[KEY_LAN_PIN] ?: ""
        _lanLastManualIp.value = lanStore[KEY_LAN_LAST_MANUAL_IP] ?: ""
        _lanReceiveDir.value = lanStore[KEY_LAN_RECEIVE_DIR] ?: getDefaultReceiveDir()
    }

    suspend fun setDarkMode(mode: String) {
        _darkMode.value = mode
        SettingsPersistence.save(KEY_DARK_MODE, mode)
    }

    suspend fun setLanguage(lang: String) {
        _language.value = lang
        SettingsPersistence.save(KEY_LANGUAGE, lang)
        _languageChanged.tryEmit(Unit)
    }

    suspend fun setShowHiddenFiles(show: Boolean) {
        val value = if (show) VALUE_TRUE else VALUE_FALSE
        _showHiddenFiles.value = value
        SettingsPersistence.save(KEY_SHOW_HIDDEN_FILES, value)
    }

    suspend fun setUseDesktopUi(use: Boolean) {
        val value = if (use) VALUE_TRUE else VALUE_FALSE
        _useDesktopUi.value = value
        SettingsPersistence.save(KEY_USE_DESKTOP_UI, value)
    }

    suspend fun setUiStyle(style: String) {
        _uiStyle.value = style
        SettingsPersistence.save(KEY_UI_STYLE, style)
        // 同步旧的 useDesktopUi 标志，保持其他逻辑兼容
        _useDesktopUi.value = if (style == VALUE_UI_DESKTOP) VALUE_TRUE else VALUE_FALSE
        SettingsPersistence.save(KEY_USE_DESKTOP_UI, _useDesktopUi.value)
    }

    suspend fun setDecompileType(type: String) {
        _decompileType.value = type
        SettingsPersistence.save(KEY_DECOMPILE_TYPE, type)
    }

    suspend fun setDecompileJadxMode(mode: String) {
        _decompileJadxMode.value = mode
        SettingsPersistence.save(KEY_DECOMPILE_JADX_MODE, mode)
    }

    suspend fun setTranslateSourceLang(code: String) {
        _translateSourceLang.value = code
        SettingsPersistence.save(KEY_TRANSLATE_SOURCE_LANG, code)
    }

    suspend fun setTranslateTargetLang(code: String) {
        _translateTargetLang.value = code
        SettingsPersistence.save(KEY_TRANSLATE_TARGET_LANG, code)
    }

    suspend fun setTranslateProvider(id: String) {
        _translateProvider.value = id
        SettingsPersistence.save(KEY_TRANSLATE_PROVIDER, id)
    }

    suspend fun setWorkDir(path: String) {
        _workDir.value = path
        SettingsPersistence.save(KEY_WORK_DIR, path)
    }

    suspend fun setAutoLoadAllDex(auto: Boolean) {
        val value = if (auto) VALUE_TRUE else VALUE_FALSE
        _autoLoadAllDex.value = value
        SettingsPersistence.save(KEY_AUTO_LOAD_ALL_DEX, value)
    }

    suspend fun setApkSignV1(enabled: Boolean) {
        val value = if (enabled) VALUE_TRUE else VALUE_FALSE
        _apkSignV1.value = value
        SettingsPersistence.save(KEY_APK_SIGN_V1, value)
    }

    suspend fun setApkSignV2(enabled: Boolean) {
        val value = if (enabled) VALUE_TRUE else VALUE_FALSE
        _apkSignV2.value = value
        SettingsPersistence.save(KEY_APK_SIGN_V2, value)
    }

    suspend fun setApkSignV3(enabled: Boolean) {
        val value = if (enabled) VALUE_TRUE else VALUE_FALSE
        _apkSignV3.value = value
        SettingsPersistence.save(KEY_APK_SIGN_V3, value)
    }

    suspend fun setApkExtractDir(path: String) {
        _apkExtractDir.value = path
        SettingsPersistence.save(KEY_APK_EXTRACT_DIR, path)
    }

    // LAN Settings methods
    suspend fun setLanDeviceName(name: String) {
        _lanDeviceName.value = name
        LanSettingsPersistence.save(KEY_LAN_DEVICE_NAME, name)
    }

    fun getLanDeviceName(): String = _lanDeviceName.value

    suspend fun setLanPinEnabled(enabled: Boolean) {
        val value = if (enabled) VALUE_TRUE else VALUE_FALSE
        _lanPinEnabled.value = value
        LanSettingsPersistence.save(KEY_LAN_PIN_ENABLED, value)
    }

    suspend fun setLanPin(pin: String) {
        _lanPin.value = pin
        LanSettingsPersistence.save(KEY_LAN_PIN, pin)
    }

    suspend fun setLanLastManualIp(ip: String) {
        _lanLastManualIp.value = ip
        LanSettingsPersistence.save(KEY_LAN_LAST_MANUAL_IP, ip)
    }

    suspend fun setLanReceiveDir(dir: String) {
        _lanReceiveDir.value = dir
        LanSettingsPersistence.save(KEY_LAN_RECEIVE_DIR, dir)
    }

    suspend fun setSmaliEditorEngine(engine: String) {
        _smaliEditorEngine.value = engine
        SettingsPersistence.save(KEY_SMALI_EDITOR_ENGINE, engine)
    }

    suspend fun setJavaDecompileEngine(engine: String) {
        _javaDecompileEngine.value = engine
        SettingsPersistence.save(KEY_JAVA_DECOMPILE_ENGINE, engine)
    }
}