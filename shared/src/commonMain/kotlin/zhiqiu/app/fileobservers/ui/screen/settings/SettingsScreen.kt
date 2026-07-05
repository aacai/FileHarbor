package zhiqiu.app.fileobservers.ui.screen.settings

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.settings_appearance
import fileobserverskm.shared.generated.resources.settings_dark_mode
import fileobserverskm.shared.generated.resources.settings_dark_mode_dark
import fileobserverskm.shared.generated.resources.settings_dark_mode_follow_system
import fileobserverskm.shared.generated.resources.settings_dark_mode_light
import fileobserverskm.shared.generated.resources.settings_auto_load_all_dex
import fileobserverskm.shared.generated.resources.settings_auto_load_all_dex_summary
import fileobserverskm.shared.generated.resources.settings_apk
import fileobserverskm.shared.generated.resources.apk_extractor_extract_dir
import fileobserverskm.shared.generated.resources.apk_extractor_extract_dir_summary
import fileobserverskm.shared.generated.resources.apk_extractor_select_dir
import fileobserverskm.shared.generated.resources.settings_apk_sign_scheme
import fileobserverskm.shared.generated.resources.settings_apk_sign_scheme_summary
import fileobserverskm.shared.generated.resources.apk_sign_v1
import fileobserverskm.shared.generated.resources.apk_sign_v2
import fileobserverskm.shared.generated.resources.apk_sign_v3
import fileobserverskm.shared.generated.resources.settings_clear_data
import fileobserverskm.shared.generated.resources.settings_clear_data_confirm
import fileobserverskm.shared.generated.resources.settings_clear_data_success
import fileobserverskm.shared.generated.resources.settings_clear_data_summary
import fileobserverskm.shared.generated.resources.settings_data
import fileobserverskm.shared.generated.resources.settings_decompiler
import fileobserverskm.shared.generated.resources.settings_default_decompiler
import fileobserverskm.shared.generated.resources.settings_file_browser
import fileobserverskm.shared.generated.resources.settings_language
import fileobserverskm.shared.generated.resources.settings_language_chinese
import fileobserverskm.shared.generated.resources.settings_language_english
import fileobserverskm.shared.generated.resources.settings_language_follow_system
import fileobserverskm.shared.generated.resources.settings_show_hidden_files
import fileobserverskm.shared.generated.resources.settings_show_hidden_files_summary
import fileobserverskm.shared.generated.resources.settings_use_desktop_ui
import fileobserverskm.shared.generated.resources.settings_use_desktop_ui_summary
import fileobserverskm.shared.generated.resources.settings_ui_style
import fileobserverskm.shared.generated.resources.settings_ui_style_mobile
import fileobserverskm.shared.generated.resources.settings_ui_style_desktop
import fileobserverskm.shared.generated.resources.settings_ui_style_finder
import fileobserverskm.shared.generated.resources.settings_title
import fileobserverskm.shared.generated.resources.confirm
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.parent_dir
import fileobserverskm.shared.generated.resources.settings
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Shield
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.data.ApkSignSchemeConfig
import zhiqiu.app.fileobservers.data.AppDataCleaner
import zhiqiu.app.fileobservers.ui.component.ConfirmDialog
import zhiqiu.app.fileobservers.ui.component.CustomToastHost
import zhiqiu.app.fileobservers.ui.component.InputDialog
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.navigation.LocalOnRecreate
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository

class SettingsScreen : Screen {

    @Composable
    override fun Content() {
        val settingsRepository = LocalSettingsRepository.current
        val navigator = LocalNavigator.currentOrThrow
        val onRecreate = LocalOnRecreate.current
        SettingsScreenContent(
            settingsRepository = settingsRepository,
            onBack = { navigator.pop() },
            onRecreate = onRecreate
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreenContent(
    settingsRepository: SettingsRepository,
    onBack: () -> Unit,
    onRecreate: () -> Unit = {}
) {
    val darkMode by settingsRepository.darkMode.collectAsState(initial = SettingsRepository.VALUE_FOLLOW_SYSTEM)
    val language by settingsRepository.language.collectAsState(initial = SettingsRepository.VALUE_FOLLOW_SYSTEM)
    val showHiddenFiles by settingsRepository.showHiddenFiles.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val uiStyle by settingsRepository.uiStyle.collectAsState(initial = SettingsRepository.VALUE_UI_MOBILE)
    val decompileType by settingsRepository.decompileType.collectAsState(initial = SettingsRepository.VALUE_DECOMPILE_JADX)
    val decompileJadxMode by settingsRepository.decompileJadxMode.collectAsState(initial = SettingsRepository.VALUE_JADX_MODE_AUTO)
    val autoLoadAllDex by settingsRepository.autoLoadAllDex.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val apkSignV1 by settingsRepository.apkSignV1.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val apkSignV2 by settingsRepository.apkSignV2.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val apkSignV3 by settingsRepository.apkSignV3.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val apkExtractDir by settingsRepository.apkExtractDir.collectAsState(initial = "")
    val apkSignSummary = remember(apkSignV1, apkSignV2, apkSignV3) {
        ApkSignSchemeConfig(
            v1Enabled = apkSignV1 == SettingsRepository.VALUE_TRUE,
            v2Enabled = apkSignV2 == SettingsRepository.VALUE_TRUE,
            v3Enabled = apkSignV3 == SettingsRepository.VALUE_TRUE
        ).summaryLabel()
    }
    var showClearDataConfirm by remember { mutableStateOf(false) }
    var isClearingData by remember { mutableStateOf(false) }
    val toastState = rememberCustomToastState()
    val clearDataSuccessMessage = stringResource(Res.string.settings_clear_data_success)
    val scope = rememberCoroutineScope()
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showDarkModeSheet by remember { mutableStateOf(false) }
    var showDecompileSheet by remember { mutableStateOf(false) }
    var showUiStyleSheet by remember { mutableStateOf(false) }
    var showApkExtractDirDialog by remember { mutableStateOf(false) }
    val isSystemDark = isSystemInDarkTheme()

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.parent_dir)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(Res.string.settings_appearance),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )

            SettingItem(
                icon = {
                    Icon(
                        imageVector = when (darkMode) {
                            SettingsRepository.VALUE_DARK -> Icons.Default.DarkMode
                            SettingsRepository.VALUE_LIGHT -> Icons.Default.LightMode
                            else -> if (isSystemDark) Icons.Default.DarkMode else Icons.Default.LightMode
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                title = stringResource(Res.string.settings_dark_mode),
                summary = when (darkMode) {
                    SettingsRepository.VALUE_DARK -> stringResource(Res.string.settings_dark_mode_dark)
                    SettingsRepository.VALUE_LIGHT -> stringResource(Res.string.settings_dark_mode_light)
                    else -> stringResource(Res.string.settings_dark_mode_follow_system)
                },
                onClick = { showDarkModeSheet = true }
            )

            SettingItem(
                icon = {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                title = stringResource(Res.string.settings_language),
                summary = when (language) {
                    SettingsRepository.VALUE_LANG_ZH_CN -> stringResource(Res.string.settings_language_chinese)
                    SettingsRepository.VALUE_LANG_EN -> stringResource(Res.string.settings_language_english)
                    else -> stringResource(Res.string.settings_language_follow_system)
                },
                onClick = { showLanguageSheet = true }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Text(
                text = stringResource(Res.string.settings_file_browser),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Visibility,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.settings_show_hidden_files),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = stringResource(Res.string.settings_show_hidden_files_summary),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = showHiddenFiles == SettingsRepository.VALUE_TRUE,
                    onCheckedChange = { show ->
                        scope.launch { settingsRepository.setShowHiddenFiles(show) }
                    }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Code,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.settings_auto_load_all_dex),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = stringResource(Res.string.settings_auto_load_all_dex_summary),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = autoLoadAllDex == SettingsRepository.VALUE_TRUE,
                    onCheckedChange = { auto ->
                        scope.launch { settingsRepository.setAutoLoadAllDex(auto) }
                    }
                )
            }

            SettingItem(
                icon = {
                    Icon(
                        imageVector = when (uiStyle) {
                            SettingsRepository.VALUE_UI_DESKTOP -> Icons.Default.Dashboard
                            SettingsRepository.VALUE_UI_FINDER -> Icons.Default.FolderOpen
                            else -> Icons.Default.PhoneIphone
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                title = stringResource(Res.string.settings_ui_style),
                summary = when (uiStyle) {
                    SettingsRepository.VALUE_UI_DESKTOP -> stringResource(Res.string.settings_ui_style_desktop)
                    SettingsRepository.VALUE_UI_FINDER -> stringResource(Res.string.settings_ui_style_finder)
                    else -> stringResource(Res.string.settings_ui_style_mobile)
                },
                onClick = { showUiStyleSheet = true }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Text(
                text = stringResource(Res.string.settings_apk),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )

            Text(
                text = stringResource(Res.string.settings_apk_sign_scheme_summary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            ApkSignSchemeSwitch(
                label = stringResource(Res.string.apk_sign_v1),
                checked = apkSignV1 == SettingsRepository.VALUE_TRUE,
                onCheckedChange = { enabled ->
                    scope.launch { settingsRepository.setApkSignV1(enabled) }
                }
            )
            ApkSignSchemeSwitch(
                label = stringResource(Res.string.apk_sign_v2),
                checked = apkSignV2 == SettingsRepository.VALUE_TRUE,
                onCheckedChange = { enabled ->
                    scope.launch { settingsRepository.setApkSignV2(enabled) }
                }
            )
            ApkSignSchemeSwitch(
                label = stringResource(Res.string.apk_sign_v3),
                checked = apkSignV3 == SettingsRepository.VALUE_TRUE,
                onCheckedChange = { enabled ->
                    scope.launch { settingsRepository.setApkSignV3(enabled) }
                }
            )

            Text(
                text = stringResource(Res.string.settings_apk_sign_scheme) + ": $apkSignSummary",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            SettingItem(
                icon = {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                title = stringResource(Res.string.apk_extractor_extract_dir),
                summary = apkExtractDir.ifBlank { stringResource(Res.string.apk_extractor_extract_dir_summary) },
                onClick = { showApkExtractDirDialog = true }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Text(
                text = stringResource(Res.string.settings_decompiler),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )

            SettingItem(
                icon = {
                    Icon(
                        imageVector = Icons.Default.Code,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                title = stringResource(Res.string.settings_default_decompiler),
                summary = decompileSummary(decompileType, decompileJadxMode),
                onClick = { showDecompileSheet = true }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Text(
                text = stringResource(Res.string.settings_data),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )

            SettingItem(
                icon = {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                title = stringResource(Res.string.settings_clear_data),
                summary = stringResource(Res.string.settings_clear_data_summary),
                onClick = { showClearDataConfirm = true }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        }
    }

    if (showClearDataConfirm) {
        ConfirmDialog(
            title = stringResource(Res.string.settings_clear_data),
            message = stringResource(Res.string.settings_clear_data_confirm),
            confirmLabel = stringResource(Res.string.confirm),
            isDestructive = true,
            onConfirm = {
                showClearDataConfirm = false
                if (isClearingData) return@ConfirmDialog
                scope.launch {
                    isClearingData = true
                    runCatching {
                        withContext(Dispatchers.IO) { AppDataCleaner.clearCachedData() }
                    }.onSuccess {
                        toastState.show(clearDataSuccessMessage)
                    }
                    isClearingData = false
                }
            },
            onDismiss = { showClearDataConfirm = false }
        )
    }

    if (showDarkModeSheet) {
        DarkModeBottomSheet(
            currentMode = darkMode,
            onSelect = { mode ->
                scope.launch { settingsRepository.setDarkMode(mode) }
                showDarkModeSheet = false
            },
            onDismiss = { showDarkModeSheet = false }
        )
    }

    if (showLanguageSheet) {
        LanguageBottomSheet(
            currentLang = language,
            onSelect = { lang ->
                scope.launch {
                    settingsRepository.setLanguage(lang)
                    onRecreate()
                }
                showLanguageSheet = false
            },
            onDismiss = { showLanguageSheet = false }
        )
    }

    if (showDecompileSheet) {
        DecompileBottomSheet(
            currentType = decompileType,
            currentJadxMode = decompileJadxMode,
            onSelect = { type, jadxMode ->
                scope.launch {
                    settingsRepository.setDecompileType(type)
                    settingsRepository.setDecompileJadxMode(jadxMode)
                }
                showDecompileSheet = false
            },
            onDismiss = { showDecompileSheet = false }
        )
    }

    if (showUiStyleSheet) {
        UiStyleBottomSheet(
            currentStyle = uiStyle,
            onSelect = { style ->
                scope.launch { settingsRepository.setUiStyle(style) }
                showUiStyleSheet = false
            },
            onDismiss = { showUiStyleSheet = false }
        )
    }

    if (showApkExtractDirDialog) {
        InputDialog(
            title = stringResource(Res.string.apk_extractor_select_dir),
            initialValue = apkExtractDir,
            positiveLabel = stringResource(Res.string.confirm),
            onConfirm = { path ->
                scope.launch { settingsRepository.setApkExtractDir(path.trim()) }
                showApkExtractDirDialog = false
            },
            onDismiss = { showApkExtractDirDialog = false }
        )
    }

        CustomToastHost(toastState = toastState)
    }
}

@Composable
private fun ApkSignSchemeSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Shield,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingItem(
    icon: @Composable () -> Unit,
    title: String,
    summary: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DarkModeBottomSheet(
    currentMode: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(modifier = Modifier.padding(bottom = 32.dp)) {
            BottomSheetOption(
                label = stringResource(Res.string.settings_dark_mode_follow_system),
                selected = currentMode == SettingsRepository.VALUE_FOLLOW_SYSTEM,
                onClick = { onSelect(SettingsRepository.VALUE_FOLLOW_SYSTEM) }
            )
            BottomSheetOption(
                label = stringResource(Res.string.settings_dark_mode_light),
                selected = currentMode == SettingsRepository.VALUE_LIGHT,
                onClick = { onSelect(SettingsRepository.VALUE_LIGHT) }
            )
            BottomSheetOption(
                label = stringResource(Res.string.settings_dark_mode_dark),
                selected = currentMode == SettingsRepository.VALUE_DARK,
                onClick = { onSelect(SettingsRepository.VALUE_DARK) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageBottomSheet(
    currentLang: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(modifier = Modifier.padding(bottom = 32.dp)) {
            BottomSheetOption(
                label = stringResource(Res.string.settings_language_follow_system),
                selected = currentLang == SettingsRepository.VALUE_FOLLOW_SYSTEM,
                onClick = { onSelect(SettingsRepository.VALUE_FOLLOW_SYSTEM) }
            )
            BottomSheetOption(
                label = stringResource(Res.string.settings_language_chinese),
                selected = currentLang == SettingsRepository.VALUE_LANG_ZH_CN,
                onClick = { onSelect(SettingsRepository.VALUE_LANG_ZH_CN) }
            )
            BottomSheetOption(
                label = stringResource(Res.string.settings_language_english),
                selected = currentLang == SettingsRepository.VALUE_LANG_EN,
                onClick = { onSelect(SettingsRepository.VALUE_LANG_EN) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UiStyleBottomSheet(
    currentStyle: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(modifier = Modifier.padding(bottom = 32.dp)) {
            BottomSheetOption(
                label = stringResource(Res.string.settings_ui_style_mobile),
                selected = currentStyle == SettingsRepository.VALUE_UI_MOBILE,
                onClick = { onSelect(SettingsRepository.VALUE_UI_MOBILE) }
            )
            BottomSheetOption(
                label = stringResource(Res.string.settings_ui_style_desktop),
                selected = currentStyle == SettingsRepository.VALUE_UI_DESKTOP,
                onClick = { onSelect(SettingsRepository.VALUE_UI_DESKTOP) }
            )
            BottomSheetOption(
                label = stringResource(Res.string.settings_ui_style_finder),
                selected = currentStyle == SettingsRepository.VALUE_UI_FINDER,
                onClick = { onSelect(SettingsRepository.VALUE_UI_FINDER) }
            )
        }
    }
}

@Composable
private fun BottomSheetOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun decompileSummary(type: String, jadxMode: String): String {
    return when (type) {
        else -> when (jadxMode) {
            SettingsRepository.VALUE_JADX_MODE_RESTRUCTURE -> "JADX Restructure"
            SettingsRepository.VALUE_JADX_MODE_SIMPLE -> "JADX Simple"
            SettingsRepository.VALUE_JADX_MODE_FALLBACK -> "JADX Fallback"
            else -> "JADX Auto"
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DecompileBottomSheet(
    currentType: String,
    currentJadxMode: String,
    onSelect: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(modifier = Modifier.padding(bottom = 32.dp)) {
            BottomSheetOption(
                label = "JADX Auto",
                selected = currentType == SettingsRepository.VALUE_DECOMPILE_JADX && currentJadxMode == SettingsRepository.VALUE_JADX_MODE_AUTO,
                onClick = { onSelect(SettingsRepository.VALUE_DECOMPILE_JADX, SettingsRepository.VALUE_JADX_MODE_AUTO) }
            )
            BottomSheetOption(
                label = "JADX Restructure",
                selected = currentType == SettingsRepository.VALUE_DECOMPILE_JADX && currentJadxMode == SettingsRepository.VALUE_JADX_MODE_RESTRUCTURE,
                onClick = { onSelect(SettingsRepository.VALUE_DECOMPILE_JADX, SettingsRepository.VALUE_JADX_MODE_RESTRUCTURE) }
            )
            BottomSheetOption(
                label = "JADX Simple",
                selected = currentType == SettingsRepository.VALUE_DECOMPILE_JADX && currentJadxMode == SettingsRepository.VALUE_JADX_MODE_SIMPLE,
                onClick = { onSelect(SettingsRepository.VALUE_DECOMPILE_JADX, SettingsRepository.VALUE_JADX_MODE_SIMPLE) }
            )
            BottomSheetOption(
                label = "JADX Fallback",
                selected = currentType == SettingsRepository.VALUE_DECOMPILE_JADX && currentJadxMode == SettingsRepository.VALUE_JADX_MODE_FALLBACK,
                onClick = { onSelect(SettingsRepository.VALUE_DECOMPILE_JADX, SettingsRepository.VALUE_JADX_MODE_FALLBACK) }
            )
        }
    }
}