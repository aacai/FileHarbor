package zhiqiu.app.fileharbor.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import zhiqiu.app.fileharbor.getDefaultWorkDirPath
import zhiqiu.app.fileharbor.getDefaultReceiveDir

class SettingsRepository {

    companion object {
        const val KEY_DARK_MODE = "dark_mode"
        const val KEY_LANGUAGE = "language"
        const val KEY_SHOW_HIDDEN_FILES = "show_hidden_files"
        const val KEY_HIDE_OS_JUNK_FILES = "hide_os_junk_files"
        private const val KEY_HIDE_MACOS_JUNK_FILES_LEGACY = "hide_macos_junk_files"
        /** 隐藏文件夹展开状态（仅页面内状态，不再持久化可见数量） */
        const val KEY_HIDDEN_FOLDERS_EXPANDED = "hidden_folders_expanded"
        const val KEY_DECOMPILE_TYPE = "decompile_type"
        const val KEY_DECOMPILE_JADX_MODE = "decompile_jadx_mode"
        const val KEY_USE_DESKTOP_UI = "use_desktop_ui"
        const val KEY_UI_STYLE = "ui_style"
        const val VALUE_UI_MOBILE = "mobile"
        const val VALUE_UI_DESKTOP = "desktop"
        /** 旧版访达模式，加载时会迁移为 desktop */
        private const val VALUE_UI_FINDER_LEGACY = "finder"
        /** 文件列表进/出文件夹动效：iOS 推入 / Material 3 Shared Axis Z */
        const val KEY_LIST_MOTION_STYLE = "list_motion_style"
        const val VALUE_LIST_MOTION_IOS = "ios"
        const val VALUE_LIST_MOTION_M3 = "m3"
        /** 桌面端单击选中（聚焦）而非直接打开，默认关闭 */
        const val KEY_DESKTOP_CLICK_TO_SELECT = "desktop_click_to_select"
        /** 代码编辑器字体 id（见 ComposeCodeEditor availableEditorFonts） */
        const val KEY_EDITOR_FONT = "editor_font"
        const val VALUE_EDITOR_FONT_DEFAULT = "default"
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
        /** 退出 APK ZIP 虚拟视图时自动重签名，默认开启 */
        const val KEY_APK_AUTO_RESIGN = "apk_auto_resign"
        const val KEY_APK_EXTRACT_DIR = "apk_extract_dir"
        /** 查看 APK XML 时为资源引用追加注释，默认开启 */
        const val KEY_XML_ANNOTATE_ENABLED = "xml_annotate_enabled"
        /** 反编译导出时标注资源 ID / XML 引用，默认开启 */
        const val KEY_APK_EXPORT_ANNOTATE = "apk_export_annotate"
        /** XML 引用注释内容最大行数，默认 50，超出省略中间 */
        const val KEY_XML_ANNOTATE_MAX_LINES = "xml_annotate_max_lines"
        const val VALUE_XML_ANNOTATE_MAX_LINES_DEFAULT = "50"
        /** 是否展开 drawable/shape 等 XML 文件内容到注释，默认开启 */
        const val KEY_XML_ANNOTATE_EXPAND_FILES = "xml_annotate_expand_files"
        // LAN Settings
        const val KEY_LAN_DEVICE_NAME = "lan_device_name"
        const val KEY_LAN_PIN_ENABLED = "lan_pin_enabled"
        const val KEY_LAN_PIN = "lan_pin"
        const val KEY_LAN_LAST_MANUAL_IP = "lan_last_manual_ip"
        const val KEY_LAN_RECEIVE_DIR = "lan_receive_dir"
        /** 终端类型：桌面端「在此打开终端」使用 CMD 还是 PowerShell（仅 Windows 生效） */
        const val KEY_TERMINAL_TYPE = "terminal_type"
        const val VALUE_TERMINAL_SYSTEM = "system"
        const val VALUE_TERMINAL_CMD = "cmd"
        const val VALUE_TERMINAL_POWERSHELL = "powershell"
    }

    private val _darkMode = MutableStateFlow(VALUE_FOLLOW_SYSTEM)
    val darkMode: Flow<String> = _darkMode.asStateFlow()

    private val _language = MutableStateFlow(VALUE_FOLLOW_SYSTEM)
    val language: Flow<String> = _language.asStateFlow()
    val languageFirst: String get() = _language.value

    private val _showHiddenFiles = MutableStateFlow(VALUE_TRUE)
    val showHiddenFiles: Flow<String> = _showHiddenFiles.asStateFlow()
    val showHiddenFilesFirst: Boolean get() = _showHiddenFiles.value == VALUE_TRUE

    private val _hideOsJunkFiles = MutableStateFlow(VALUE_TRUE)
    val hideOsJunkFiles: Flow<String> = _hideOsJunkFiles.asStateFlow()
    val hideOsJunkFilesFirst: Boolean get() = _hideOsJunkFiles.value == VALUE_TRUE

    private val _hiddenFoldersExpanded = MutableStateFlow(VALUE_FALSE)
    val hiddenFoldersExpanded: Flow<String> = _hiddenFoldersExpanded.asStateFlow()
    val hiddenFoldersExpandedFirst: Boolean get() = _hiddenFoldersExpanded.value == VALUE_TRUE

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

    private val _listMotionStyle = MutableStateFlow(VALUE_LIST_MOTION_M3)
    val listMotionStyle: Flow<String> = _listMotionStyle.asStateFlow()
    val listMotionStyleFirst: String get() = _listMotionStyle.value

    private val _desktopClickToSelect = MutableStateFlow(VALUE_FALSE)
    val desktopClickToSelect: Flow<String> = _desktopClickToSelect.asStateFlow()
    val desktopClickToSelectFirst: Boolean get() = _desktopClickToSelect.value == VALUE_TRUE

    private val _editorFont = MutableStateFlow(VALUE_EDITOR_FONT_DEFAULT)
    val editorFont: Flow<String> = _editorFont.asStateFlow()
    val editorFontFirst: String get() = _editorFont.value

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

    private val _apkAutoResign = MutableStateFlow(VALUE_TRUE)
    val apkAutoResign: Flow<String> = _apkAutoResign.asStateFlow()
    val apkAutoResignFirst: Boolean get() = _apkAutoResign.value == VALUE_TRUE

    private val _apkExtractDir = MutableStateFlow(getDefaultWorkDirPath())
    val apkExtractDir: Flow<String> = _apkExtractDir.asStateFlow()
    val apkExtractDirFirst: String get() = _apkExtractDir.value

    private val _xmlAnnotateEnabled = MutableStateFlow(VALUE_TRUE)
    val xmlAnnotateEnabled: Flow<String> = _xmlAnnotateEnabled.asStateFlow()
    val xmlAnnotateEnabledFirst: Boolean get() = _xmlAnnotateEnabled.value == VALUE_TRUE

    private val _apkExportAnnotate = MutableStateFlow(VALUE_TRUE)
    val apkExportAnnotate: Flow<String> = _apkExportAnnotate.asStateFlow()
    val apkExportAnnotateFirst: Boolean get() = _apkExportAnnotate.value == VALUE_TRUE

    private val _xmlAnnotateMaxLines = MutableStateFlow(VALUE_XML_ANNOTATE_MAX_LINES_DEFAULT)
    val xmlAnnotateMaxLines: Flow<String> = _xmlAnnotateMaxLines.asStateFlow()
    val xmlAnnotateMaxLinesFirst: Int
        get() = _xmlAnnotateMaxLines.value.toIntOrNull()?.coerceIn(1, 500)
            ?: VALUE_XML_ANNOTATE_MAX_LINES_DEFAULT.toInt()

    private val _xmlAnnotateExpandFiles = MutableStateFlow(VALUE_TRUE)
    val xmlAnnotateExpandFiles: Flow<String> = _xmlAnnotateExpandFiles.asStateFlow()
    val xmlAnnotateExpandFilesFirst: Boolean get() = _xmlAnnotateExpandFiles.value == VALUE_TRUE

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

    private val _terminalType = MutableStateFlow(VALUE_TERMINAL_SYSTEM)
    val terminalType: Flow<String> = _terminalType.asStateFlow()
    val terminalTypeFirst: String get() = _terminalType.value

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
        _hideOsJunkFiles.value =
            store[KEY_HIDE_OS_JUNK_FILES] ?: store[KEY_HIDE_MACOS_JUNK_FILES_LEGACY] ?: VALUE_TRUE
        _hiddenFoldersExpanded.value = store[KEY_HIDDEN_FOLDERS_EXPANDED] ?: VALUE_FALSE
        _decompileType.value = store[KEY_DECOMPILE_TYPE] ?: VALUE_DECOMPILE_JADX
        _decompileJadxMode.value = store[KEY_DECOMPILE_JADX_MODE] ?: VALUE_JADX_MODE_AUTO
        _translateSourceLang.value = store[KEY_TRANSLATE_SOURCE_LANG] ?: VALUE_TRANSLATE_SOURCE_LANG_DEFAULT
        _translateTargetLang.value = store[KEY_TRANSLATE_TARGET_LANG] ?: VALUE_TRANSLATE_TARGET_LANG_DEFAULT
        _translateProvider.value = store[KEY_TRANSLATE_PROVIDER] ?: VALUE_TRANSLATE_PROVIDER_DEFAULT
        _useDesktopUi.value = store[KEY_USE_DESKTOP_UI] ?: VALUE_FALSE
        // uiStyle 向后兼容：若未设置则根据旧的 useDesktopUi 推导；旧访达值迁为 desktop
        val loadedUiStyle = store[KEY_UI_STYLE]
            ?: if (store[KEY_USE_DESKTOP_UI] == VALUE_TRUE) VALUE_UI_DESKTOP else VALUE_UI_MOBILE
        _uiStyle.value = if (loadedUiStyle == VALUE_UI_FINDER_LEGACY) VALUE_UI_DESKTOP else loadedUiStyle
        if (loadedUiStyle == VALUE_UI_FINDER_LEGACY) {
            SettingsPersistence.save(KEY_UI_STYLE, VALUE_UI_DESKTOP)
            _useDesktopUi.value = VALUE_TRUE
            SettingsPersistence.save(KEY_USE_DESKTOP_UI, VALUE_TRUE)
        }
        _listMotionStyle.value = store[KEY_LIST_MOTION_STYLE] ?: VALUE_LIST_MOTION_M3
        _desktopClickToSelect.value = store[KEY_DESKTOP_CLICK_TO_SELECT] ?: VALUE_FALSE
        _editorFont.value = store[KEY_EDITOR_FONT] ?: VALUE_EDITOR_FONT_DEFAULT
        _workDir.value = store[KEY_WORK_DIR] ?: getDefaultWorkDirPath()
        _autoLoadAllDex.value = store[KEY_AUTO_LOAD_ALL_DEX] ?: VALUE_TRUE
        _apkSignV1.value = store[KEY_APK_SIGN_V1] ?: VALUE_TRUE
        _apkSignV2.value = store[KEY_APK_SIGN_V2] ?: VALUE_TRUE
        _apkSignV3.value = store[KEY_APK_SIGN_V3] ?: VALUE_TRUE
        _apkAutoResign.value = store[KEY_APK_AUTO_RESIGN] ?: VALUE_TRUE
        _apkExtractDir.value = store[KEY_APK_EXTRACT_DIR] ?: getDefaultWorkDirPath()
        _xmlAnnotateEnabled.value = store[KEY_XML_ANNOTATE_ENABLED] ?: VALUE_TRUE
        _apkExportAnnotate.value = store[KEY_APK_EXPORT_ANNOTATE] ?: VALUE_TRUE
        _xmlAnnotateMaxLines.value =
            store[KEY_XML_ANNOTATE_MAX_LINES] ?: VALUE_XML_ANNOTATE_MAX_LINES_DEFAULT
        _xmlAnnotateExpandFiles.value = store[KEY_XML_ANNOTATE_EXPAND_FILES] ?: VALUE_TRUE

        // Load LAN settings
        val lanStore = LanSettingsPersistence.load()
        _lanDeviceName.value = lanStore[KEY_LAN_DEVICE_NAME] ?: ""
        _lanPinEnabled.value = lanStore[KEY_LAN_PIN_ENABLED] ?: VALUE_FALSE
        _lanPin.value = lanStore[KEY_LAN_PIN] ?: ""
        _lanLastManualIp.value = lanStore[KEY_LAN_LAST_MANUAL_IP] ?: ""
        _lanReceiveDir.value = lanStore[KEY_LAN_RECEIVE_DIR] ?: getDefaultReceiveDir()
        _terminalType.value = store[KEY_TERMINAL_TYPE] ?: VALUE_TERMINAL_SYSTEM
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

    suspend fun setHideOsJunkFiles(hide: Boolean) {
        val value = if (hide) VALUE_TRUE else VALUE_FALSE
        _hideOsJunkFiles.value = value
        SettingsPersistence.save(KEY_HIDE_OS_JUNK_FILES, value)
    }

    suspend fun setHiddenFoldersExpanded(expanded: Boolean) {
        val value = if (expanded) VALUE_TRUE else VALUE_FALSE
        _hiddenFoldersExpanded.value = value
        SettingsPersistence.save(KEY_HIDDEN_FOLDERS_EXPANDED, value)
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

    suspend fun setListMotionStyle(style: String) {
        _listMotionStyle.value = style
        SettingsPersistence.save(KEY_LIST_MOTION_STYLE, style)
    }

    suspend fun setDesktopClickToSelect(enabled: Boolean) {
        val value = if (enabled) VALUE_TRUE else VALUE_FALSE
        _desktopClickToSelect.value = value
        SettingsPersistence.save(KEY_DESKTOP_CLICK_TO_SELECT, value)
    }

    suspend fun setEditorFont(fontId: String) {
        val id = fontId.ifBlank { VALUE_EDITOR_FONT_DEFAULT }
        _editorFont.value = id
        SettingsPersistence.save(KEY_EDITOR_FONT, id)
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

    suspend fun setApkAutoResign(enabled: Boolean) {
        val value = if (enabled) VALUE_TRUE else VALUE_FALSE
        _apkAutoResign.value = value
        SettingsPersistence.save(KEY_APK_AUTO_RESIGN, value)
    }

    suspend fun setApkExtractDir(path: String) {
        _apkExtractDir.value = path
        SettingsPersistence.save(KEY_APK_EXTRACT_DIR, path)
    }

    suspend fun setXmlAnnotateEnabled(enabled: Boolean) {
        val value = if (enabled) VALUE_TRUE else VALUE_FALSE
        _xmlAnnotateEnabled.value = value
        SettingsPersistence.save(KEY_XML_ANNOTATE_ENABLED, value)
    }

    suspend fun setApkExportAnnotate(enabled: Boolean) {
        val value = if (enabled) VALUE_TRUE else VALUE_FALSE
        _apkExportAnnotate.value = value
        SettingsPersistence.save(KEY_APK_EXPORT_ANNOTATE, value)
    }

    suspend fun setXmlAnnotateMaxLines(lines: Int) {
        val value = lines.coerceIn(1, 500).toString()
        _xmlAnnotateMaxLines.value = value
        SettingsPersistence.save(KEY_XML_ANNOTATE_MAX_LINES, value)
    }

    suspend fun setXmlAnnotateExpandFiles(enabled: Boolean) {
        val value = if (enabled) VALUE_TRUE else VALUE_FALSE
        _xmlAnnotateExpandFiles.value = value
        SettingsPersistence.save(KEY_XML_ANNOTATE_EXPAND_FILES, value)
    }

    /** 供 XML 查看 / 导出共用的标注选项 */
    fun xmlAnnotateOptionsFirst(
        enabledOverride: Boolean? = null,
    ): zhiqiu.app.fileharbor.core.util.XmlResourceAnnotator.Options {
        return zhiqiu.app.fileharbor.core.util.XmlResourceAnnotator.Options(
            enabled = enabledOverride ?: xmlAnnotateEnabledFirst,
            maxValueLines = xmlAnnotateMaxLinesFirst,
            expandXmlFiles = xmlAnnotateExpandFilesFirst,
        )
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

    suspend fun setTerminalType(type: String) {
        val value = when (type) {
            VALUE_TERMINAL_CMD, VALUE_TERMINAL_POWERSHELL -> type
            else -> VALUE_TERMINAL_SYSTEM
        }
        _terminalType.value = value
        SettingsPersistence.save(KEY_TERMINAL_TYPE, value)
    }
}
