package zhiqiu.app.fileharbor.ui.screen.settings
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.settings_appearance
import fileharbor.shared.generated.resources.settings_editor
import fileharbor.shared.generated.resources.settings_editor_font
import fileharbor.shared.generated.resources.settings_editor_font_summary
import fileharbor.shared.generated.resources.settings_dark_mode
import fileharbor.shared.generated.resources.settings_dark_mode_dark
import fileharbor.shared.generated.resources.settings_dark_mode_follow_system
import fileharbor.shared.generated.resources.settings_dark_mode_light
import fileharbor.shared.generated.resources.settings_auto_load_all_dex
import fileharbor.shared.generated.resources.settings_auto_load_all_dex_summary
import fileharbor.shared.generated.resources.settings_apk
import fileharbor.shared.generated.resources.apk_extractor_extract_dir
import fileharbor.shared.generated.resources.apk_extractor_extract_dir_summary
import fileharbor.shared.generated.resources.apk_extractor_select_dir
import fileharbor.shared.generated.resources.settings_apk_auto_resign
import fileharbor.shared.generated.resources.settings_apk_auto_resign_summary
import fileharbor.shared.generated.resources.settings_apk_sign_scheme
import fileharbor.shared.generated.resources.settings_signature_manager
import fileharbor.shared.generated.resources.settings_apk_sign_scheme_summary
import fileharbor.shared.generated.resources.apk_sign_v1
import fileharbor.shared.generated.resources.apk_sign_v2
import fileharbor.shared.generated.resources.apk_sign_v3
import fileharbor.shared.generated.resources.settings_clear_data
import fileharbor.shared.generated.resources.settings_clear_data_confirm
import fileharbor.shared.generated.resources.settings_clear_data_success
import fileharbor.shared.generated.resources.settings_clear_data_summary
import fileharbor.shared.generated.resources.settings_data
import fileharbor.shared.generated.resources.settings_decompiler
import fileharbor.shared.generated.resources.settings_default_decompiler
import fileharbor.shared.generated.resources.settings_xml_annotate
import fileharbor.shared.generated.resources.settings_xml_annotate_enabled
import fileharbor.shared.generated.resources.settings_xml_annotate_enabled_summary
import fileharbor.shared.generated.resources.settings_apk_export_annotate
import fileharbor.shared.generated.resources.settings_apk_export_annotate_summary
import fileharbor.shared.generated.resources.settings_xml_annotate_max_lines
import fileharbor.shared.generated.resources.settings_xml_annotate_max_lines_summary
import fileharbor.shared.generated.resources.settings_xml_annotate_max_lines_title
import fileharbor.shared.generated.resources.settings_xml_annotate_expand_files
import fileharbor.shared.generated.resources.settings_xml_annotate_expand_files_summary
import fileharbor.shared.generated.resources.settings_file_browser
import fileharbor.shared.generated.resources.settings_language
import fileharbor.shared.generated.resources.settings_language_chinese
import fileharbor.shared.generated.resources.settings_language_english
import fileharbor.shared.generated.resources.settings_language_follow_system
import fileharbor.shared.generated.resources.settings_hide_os_junk_files
import fileharbor.shared.generated.resources.settings_hide_os_junk_files_summary
import fileharbor.shared.generated.resources.settings_show_hidden_files
import fileharbor.shared.generated.resources.settings_show_hidden_files_summary
import fileharbor.shared.generated.resources.settings_storage_access
import fileharbor.shared.generated.resources.settings_storage_access_granted
import fileharbor.shared.generated.resources.settings_storage_access_not_granted
import fileharbor.shared.generated.resources.settings_use_desktop_ui
import fileharbor.shared.generated.resources.settings_use_desktop_ui_summary
import fileharbor.shared.generated.resources.settings_list_motion
import fileharbor.shared.generated.resources.settings_list_motion_ios
import fileharbor.shared.generated.resources.settings_list_motion_m3
import fileharbor.shared.generated.resources.settings_desktop_click_to_select
import fileharbor.shared.generated.resources.settings_desktop_click_to_select_summary
import fileharbor.shared.generated.resources.settings_title
import fileharbor.shared.generated.resources.confirm
import fileharbor.shared.generated.resources.cancel
import fileharbor.shared.generated.resources.parent_dir
import fileharbor.shared.generated.resources.settings
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Visibility
import zhiqiu.app.fileharbor.ui.m3.AlertDialog
import zhiqiu.app.fileharbor.ui.m3.HorizontalDivider
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.IconButton
import zhiqiu.app.fileharbor.ui.m3.RadioButton
import zhiqiu.app.fileharbor.ui.m3.Scaffold
import zhiqiu.app.fileharbor.ui.m3.CardDefaults
import zhiqiu.app.fileharbor.ui.m3.ElevatedCard
import zhiqiu.switcher.PillSwitcher
import zhiqiu.app.fileharbor.ui.m3.TextButton
import zhiqiu.app.fileharbor.ui.m3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.TextFields
import zhiqiu.app.fileharbor.data.ApkSignSchemeConfig
import zhiqiu.app.fileharbor.ui.component.ConfirmDialog
import zhiqiu.app.fileharbor.ui.component.InputDialog
import zhiqiu.app.fileharbor.ui.component.rememberCustomToastState
import zhiqiu.app.fileharbor.ui.component.rememberStorageAccess
import zhiqiu.app.fileharbor.data.SettingsRepository
import zhiqiu.app.fileharbor.getPlatform
import zhiqiu.app.fileharbor.isWindows
import zhiqiu.app.fileharbor.ui.navigation.LocalOnRecreate
import zhiqiu.app.fileharbor.ui.navigation.LocalSettingsRepository
import zhiqiu.codeeditor.components.availableEditorFonts
import zhiqiu.codeeditor.components.editorFontDisplayName

@Composable
fun SettingsScreenContent(
    settingsRepository: SettingsRepository,
    onBack: () -> Unit,
    onRecreate: () -> Unit = {},
    onSignatureManagement: () -> Unit = {},
) {
    val viewModel = remember(settingsRepository) { SettingsViewModel(settingsRepository) }
    val storageAccess = rememberStorageAccess()
    val darkMode by viewModel.darkMode.collectAsState(initial = SettingsRepository.VALUE_FOLLOW_SYSTEM)
    val language by viewModel.language.collectAsState(initial = SettingsRepository.VALUE_FOLLOW_SYSTEM)
    val showHiddenFiles by viewModel.showHiddenFiles.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val hideOsJunkFiles by viewModel.hideOsJunkFiles.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val terminalType by viewModel.terminalType.collectAsState(initial = SettingsRepository.VALUE_TERMINAL_SYSTEM)
    val listMotionStyle by viewModel.listMotionStyle.collectAsState(
        initial = SettingsRepository.VALUE_LIST_MOTION_M3
    )
    val desktopClickToSelect by viewModel.desktopClickToSelect.collectAsState(
        initial = SettingsRepository.VALUE_FALSE
    )
    val editorFontId by viewModel.editorFont.collectAsState(
        initial = SettingsRepository.VALUE_EDITOR_FONT_DEFAULT
    )
    val decompileType by viewModel.decompileType.collectAsState(initial = SettingsRepository.VALUE_DECOMPILE_JADX)
    val decompileJadxMode by viewModel.decompileJadxMode.collectAsState(initial = SettingsRepository.VALUE_JADX_MODE_AUTO)
    val autoLoadAllDex by viewModel.autoLoadAllDex.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val apkSignV1 by viewModel.apkSignV1.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val apkSignV2 by viewModel.apkSignV2.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val apkSignV3 by viewModel.apkSignV3.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val apkAutoResign by viewModel.apkAutoResign.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val apkExtractDir by viewModel.apkExtractDir.collectAsState(initial = "")
    val xmlAnnotateEnabled by viewModel.xmlAnnotateEnabled.collectAsState(
        initial = SettingsRepository.VALUE_TRUE
    )
    val apkExportAnnotate by viewModel.apkExportAnnotate.collectAsState(
        initial = SettingsRepository.VALUE_TRUE
    )
    val xmlAnnotateMaxLines by viewModel.xmlAnnotateMaxLines.collectAsState(
        initial = SettingsRepository.VALUE_XML_ANNOTATE_MAX_LINES_DEFAULT
    )
    val xmlAnnotateExpandFiles by viewModel.xmlAnnotateExpandFiles.collectAsState(
        initial = SettingsRepository.VALUE_TRUE
    )
    val apkSignSummary = remember(apkSignV1, apkSignV2, apkSignV3) {
        ApkSignSchemeConfig(
            v1Enabled = apkSignV1 == SettingsRepository.VALUE_TRUE,
            v2Enabled = apkSignV2 == SettingsRepository.VALUE_TRUE,
            v3Enabled = apkSignV3 == SettingsRepository.VALUE_TRUE
        ).summaryLabel()
    }
    var showClearDataConfirm by remember { mutableStateOf(false) }
    val toastState = rememberCustomToastState()
    val clearDataSuccessMessage = stringResource(Res.string.settings_clear_data_success)
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showDarkModeSheet by remember { mutableStateOf(false) }
    var showDecompileSheet by remember { mutableStateOf(false) }
    var showTerminalTypeSheet by remember { mutableStateOf(false) }
    var showListMotionSheet by remember { mutableStateOf(false) }
    var showEditorFontSheet by remember { mutableStateOf(false) }
    var showApkExtractDirDialog by remember { mutableStateOf(false) }
    var showXmlAnnotateMaxLinesDialog by remember { mutableStateOf(false) }
    val isSystemDark = isSystemInDarkTheme()

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { BasicText(
                    text = stringResource(Res.string.settings_title),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp)
        ) {
            item {
                SettingsSectionLabel(stringResource(Res.string.settings_appearance))
            }
            item {
                SettingsCard {
                    SettingItem(
                        icon = {
                            Icon(
                                imageVector = when (darkMode) {
                                    SettingsRepository.VALUE_DARK -> Icons.Default.DarkMode
                                    SettingsRepository.VALUE_LIGHT -> Icons.Default.LightMode
                                    else -> if (isSystemDark) Icons.Default.DarkMode else Icons.Default.LightMode
                                },
                                contentDescription = null,
                                tint = OinkTheme.colors.text2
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
                    GroupDivider()
                    SettingItem(
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = OinkTheme.colors.text2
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
                }
            }

            item {
                SettingsSectionLabel(stringResource(Res.string.settings_editor))
            }
            item {
                SettingsCard {
                    SettingItem(
                        icon = {
                            Icon(
                                imageVector = Icons.Default.TextFields,
                                contentDescription = null,
                                tint = OinkTheme.colors.text2
                            )
                        },
                        title = stringResource(Res.string.settings_editor_font),
                        summary = stringResource(
                            Res.string.settings_editor_font_summary,
                            editorFontDisplayName(editorFontId),
                        ),
                        onClick = { showEditorFontSheet = true }
                    )
                }
            }

            item {
                SettingsSectionLabel(stringResource(Res.string.settings_file_browser))
            }
            item {
                SettingsCard {
                    SettingItem(
                        icon = {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                tint = OinkTheme.colors.text2
                            )
                        },
                        title = stringResource(Res.string.settings_storage_access),
                        summary = stringResource(
                            if (storageAccess.hasAccess) Res.string.settings_storage_access_granted
                            else Res.string.settings_storage_access_not_granted
                        ),
                        onClick = storageAccess.requestAccess
                    )
                    GroupDivider()
                    SettingsSwitchRow(
                        icon = Icons.Default.Visibility,
                        title = stringResource(Res.string.settings_show_hidden_files),
                        summary = stringResource(Res.string.settings_show_hidden_files_summary),
                        checked = showHiddenFiles == SettingsRepository.VALUE_TRUE,
                        onCheckedChange = viewModel::setShowHiddenFiles
                    )
                    GroupDivider()
                    SettingsSwitchRow(
                        icon = Icons.Default.Visibility,
                        title = stringResource(Res.string.settings_hide_os_junk_files),
                        summary = stringResource(Res.string.settings_hide_os_junk_files_summary),
                        checked = hideOsJunkFiles == SettingsRepository.VALUE_TRUE,
                        onCheckedChange = viewModel::setHideOsJunkFiles
                    )
                    GroupDivider()
                    SettingsSwitchRow(
                        icon = Icons.Default.Code,
                        title = stringResource(Res.string.settings_auto_load_all_dex),
                        summary = stringResource(Res.string.settings_auto_load_all_dex_summary),
                        checked = autoLoadAllDex == SettingsRepository.VALUE_TRUE,
                        onCheckedChange = viewModel::setAutoLoadAllDex
                    )
                    if (getPlatform().name.startsWith("Java")) {
                        GroupDivider()
                        SettingsSwitchRow(
                            icon = Icons.Default.FolderOpen,
                            title = stringResource(Res.string.settings_desktop_click_to_select),
                            summary = stringResource(Res.string.settings_desktop_click_to_select_summary),
                            checked = desktopClickToSelect == SettingsRepository.VALUE_TRUE,
                            onCheckedChange = viewModel::setDesktopClickToSelect
                        )
                    }
                    GroupDivider()
                    if (isWindows()) {
                        SettingItem(
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Terminal,
                                    contentDescription = null,
                                    tint = OinkTheme.colors.text2
                                )
                            },
                            title = "终端类型",
                            summary = when (terminalType) {
                                SettingsRepository.VALUE_TERMINAL_CMD -> "命令提示符 (CMD)"
                                SettingsRepository.VALUE_TERMINAL_POWERSHELL -> "PowerShell"
                                else -> "跟随系统"
                            },
                            onClick = { showTerminalTypeSheet = true }
                        )
                        GroupDivider()
                    }
                    SettingItem(
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Animation,
                                contentDescription = null,
                                tint = OinkTheme.colors.text2
                            )
                        },
                        title = stringResource(Res.string.settings_list_motion),
                        summary = when (listMotionStyle) {
                            SettingsRepository.VALUE_LIST_MOTION_IOS ->
                                stringResource(Res.string.settings_list_motion_ios)
                            else -> stringResource(Res.string.settings_list_motion_m3)
                        },
                        onClick = { showListMotionSheet = true }
                    )
                }
            }

            item {
                SettingsSectionLabel(stringResource(Res.string.settings_apk))
            }
            item {
                SettingsCard {
                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_apk_auto_resign),
                        summary = stringResource(Res.string.settings_apk_auto_resign_summary),
                        checked = apkAutoResign == SettingsRepository.VALUE_TRUE,
                        onCheckedChange = viewModel::setApkAutoResign,
                        verticalPadding = 8.dp
                    )
                    GroupDivider()
                    zhiqiu.app.fileharbor.ui.m3.TextButton(onClick = onSignatureManagement) {
                        BasicText(
                            stringResource(Res.string.settings_signature_manager),
                            style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.accent),
                        )
                    }
                    GroupDivider()
                    BasicText(
                        text = stringResource(Res.string.settings_apk_sign_scheme_summary),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2, lineHeight = 20.sp)
                    )
                    GroupDivider()
                    ApkSignSchemeSwitch(
                        label = stringResource(Res.string.apk_sign_v1),
                        checked = apkSignV1 == SettingsRepository.VALUE_TRUE,
                        onCheckedChange = viewModel::setApkSignV1
                    )
                    ApkSignSchemeSwitch(
                        label = stringResource(Res.string.apk_sign_v2),
                        checked = apkSignV2 == SettingsRepository.VALUE_TRUE,
                        onCheckedChange = viewModel::setApkSignV2
                    )
                    ApkSignSchemeSwitch(
                        label = stringResource(Res.string.apk_sign_v3),
                        checked = apkSignV3 == SettingsRepository.VALUE_TRUE,
                        onCheckedChange = viewModel::setApkSignV3
                    )
                    GroupDivider()
                    BasicText(
                        text = stringResource(Res.string.settings_apk_sign_scheme) + ": $apkSignSummary",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2, lineHeight = 20.sp)
                    )
                    GroupDivider()
                    SettingItem(
                        icon = {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                tint = OinkTheme.colors.text2
                            )
                        },
                        title = stringResource(Res.string.apk_extractor_extract_dir),
                        summary = apkExtractDir.ifBlank { stringResource(Res.string.apk_extractor_extract_dir_summary) },
                        onClick = { showApkExtractDirDialog = true }
                    )
                }
            }

            item {
                SettingsSectionLabel(stringResource(Res.string.settings_decompiler))
            }
            item {
                SettingsCard {
                    SettingItem(
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = null,
                                tint = OinkTheme.colors.text2
                            )
                        },
                        title = stringResource(Res.string.settings_default_decompiler),
                        summary = decompileSummary(decompileType, decompileJadxMode),
                        onClick = { showDecompileSheet = true }
                    )
                }
            }

            item {
                SettingsSectionLabel(stringResource(Res.string.settings_xml_annotate))
            }
            item {
                SettingsCard {
                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_xml_annotate_enabled),
                        summary = stringResource(Res.string.settings_xml_annotate_enabled_summary),
                        checked = xmlAnnotateEnabled == SettingsRepository.VALUE_TRUE,
                        onCheckedChange = viewModel::setXmlAnnotateEnabled,
                        verticalPadding = 8.dp
                    )
                    GroupDivider()
                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_apk_export_annotate),
                        summary = stringResource(Res.string.settings_apk_export_annotate_summary),
                        checked = apkExportAnnotate == SettingsRepository.VALUE_TRUE,
                        onCheckedChange = viewModel::setApkExportAnnotate,
                        verticalPadding = 8.dp
                    )
                    GroupDivider()
                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_xml_annotate_expand_files),
                        summary = stringResource(Res.string.settings_xml_annotate_expand_files_summary),
                        checked = xmlAnnotateExpandFiles == SettingsRepository.VALUE_TRUE,
                        onCheckedChange = viewModel::setXmlAnnotateExpandFiles,
                        verticalPadding = 8.dp
                    )
                    GroupDivider()
                    SettingItem(
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = OinkTheme.colors.text2
                            )
                        },
                        title = stringResource(Res.string.settings_xml_annotate_max_lines),
                        summary = stringResource(
                            Res.string.settings_xml_annotate_max_lines_summary,
                            xmlAnnotateMaxLines
                        ),
                        onClick = { showXmlAnnotateMaxLinesDialog = true }
                    )
                }
            }

            item {
                SettingsSectionLabel(stringResource(Res.string.settings_data))
            }
            item {
                SettingsCard {
                    SettingItem(
                        icon = {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = null,
                                tint = OinkTheme.colors.danger
                            )
                        },
                        title = stringResource(Res.string.settings_clear_data),
                        summary = stringResource(Res.string.settings_clear_data_summary),
                        onClick = { showClearDataConfirm = true }
                    )
                }
            }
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
                viewModel.clearCachedData { toastState.show(clearDataSuccessMessage) }
            },
            onDismiss = { showClearDataConfirm = false }
        )
    }

    if (showDarkModeSheet) {
        DarkModeBottomSheet(
            currentMode = darkMode,
            onSelect = { mode ->
                viewModel.setDarkMode(mode)
                showDarkModeSheet = false
            },
            onDismiss = { showDarkModeSheet = false }
        )
    }

    if (showLanguageSheet) {
        LanguageSelectionDialog(
            currentLang = language,
            onSelect = { lang ->
                viewModel.selectLanguage(lang, onRecreate)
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
                viewModel.setDecompile(type, jadxMode)
                showDecompileSheet = false
            },
            onDismiss = { showDecompileSheet = false }
        )
    }

    if (showTerminalTypeSheet) {
        TerminalTypeBottomSheet(
            currentType = terminalType,
            onSelect = { type ->
                viewModel.setTerminalType(type)
                showTerminalTypeSheet = false
            },
            onDismiss = { showTerminalTypeSheet = false }
        )
    }

    if (showListMotionSheet) {
        ListMotionBottomSheet(
            currentStyle = listMotionStyle,
            onSelect = { style ->
                viewModel.setListMotionStyle(style)
                showListMotionSheet = false
            },
            onDismiss = { showListMotionSheet = false }
        )
    }

    if (showEditorFontSheet) {
        EditorFontBottomSheet(
            currentId = editorFontId,
            onSelect = { id ->
                viewModel.setEditorFont(id)
                showEditorFontSheet = false
            },
            onDismiss = { showEditorFontSheet = false }
        )
    }

    if (showApkExtractDirDialog) {
        InputDialog(
            title = stringResource(Res.string.apk_extractor_select_dir),
            initialValue = apkExtractDir,
            positiveLabel = stringResource(Res.string.confirm),
            onConfirm = { path ->
                viewModel.setApkExtractDir(path)
                showApkExtractDirDialog = false
            },
            onDismiss = { showApkExtractDirDialog = false }
        )
    }

    if (showXmlAnnotateMaxLinesDialog) {
        InputDialog(
            title = stringResource(Res.string.settings_xml_annotate_max_lines_title),
            initialValue = xmlAnnotateMaxLines,
            positiveLabel = stringResource(Res.string.confirm),
            onConfirm = { value ->
                viewModel.setXmlAnnotateMaxLines(value)
                showXmlAnnotateMaxLinesDialog = false
            },
            onDismiss = { showXmlAnnotateMaxLinesDialog = false }
        )
    }

    }
}

@Composable
private fun ApkSignSchemeSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    SettingsSwitchRow(
        title = label,
        checked = checked,
        onCheckedChange = onCheckedChange,
        verticalPadding = 10.dp,
        modifier = Modifier.padding(start = 16.dp)
    )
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
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(modifier = Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BasicText(
                text = title,
                style = OinkTheme.textStyles.bodyLarge.copy(color = OinkTheme.colors.text)
            )
            BasicText(
                text = summary,
                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2, lineHeight = 20.sp)
            )
        }
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    BasicText(
        text = text,
        modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 28.dp, bottom = 10.dp),
        style = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.text2, fontWeight = FontWeight.Medium)
    )
}

@Composable
private fun SettingsCard(
    content: @Composable ColumnScope.() -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun GroupDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 56.dp, end = 16.dp),
        color = OinkTheme.colors.line.copy(alpha = 0.5f)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    summary: String = "",
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector? = null,
    verticalPadding: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = OinkTheme.colors.text2
            )
            Spacer(modifier = Modifier.width(16.dp))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BasicText(
                text = title,
                style = OinkTheme.textStyles.bodyLarge.copy(color = OinkTheme.colors.text)
            )
            if (summary.isNotEmpty()) {
                BasicText(
                    text = summary,
                    style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2, lineHeight = 20.sp)
                )
            }
        }
        PillSwitcher(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun DarkModeBottomSheet(
    currentMode: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { BasicText(
            text = stringResource(Res.string.settings_dark_mode),
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        ) },
        text = {
            Column {
                LanguageDialogOption(
                    text = stringResource(Res.string.settings_dark_mode_follow_system),
                    selected = currentMode == SettingsRepository.VALUE_FOLLOW_SYSTEM,
                    onClick = { onSelect(SettingsRepository.VALUE_FOLLOW_SYSTEM) }
                )
                LanguageDialogOption(
                    text = stringResource(Res.string.settings_dark_mode_light),
                    selected = currentMode == SettingsRepository.VALUE_LIGHT,
                    onClick = { onSelect(SettingsRepository.VALUE_LIGHT) }
                )
                LanguageDialogOption(
                    text = stringResource(Res.string.settings_dark_mode_dark),
                    selected = currentMode == SettingsRepository.VALUE_DARK,
                    onClick = { onSelect(SettingsRepository.VALUE_DARK) }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                BasicText(
                    text = stringResource(Res.string.cancel),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
            }
        }
    )
}

@Composable
private fun LanguageSelectionDialog(
    currentLang: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { BasicText(
            text = stringResource(Res.string.settings_language),
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        ) },
        text = {
            Column {
                LanguageDialogOption(
                    text = stringResource(Res.string.settings_language_follow_system),
                    selected = currentLang == SettingsRepository.VALUE_FOLLOW_SYSTEM,
                    onClick = { onSelect(SettingsRepository.VALUE_FOLLOW_SYSTEM) }
                )
                LanguageDialogOption(
                    text = stringResource(Res.string.settings_language_chinese),
                    selected = currentLang == SettingsRepository.VALUE_LANG_ZH_CN,
                    onClick = { onSelect(SettingsRepository.VALUE_LANG_ZH_CN) }
                )
                LanguageDialogOption(
                    text = stringResource(Res.string.settings_language_english),
                    selected = currentLang == SettingsRepository.VALUE_LANG_EN,
                    onClick = { onSelect(SettingsRepository.VALUE_LANG_EN) }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                BasicText(
                    text = stringResource(Res.string.cancel),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
            }
        }
    )
}

@Composable
private fun LanguageDialogOption(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null // null because Row handles the click
        )
        Spacer(modifier = Modifier.width(16.dp))
        BasicText(
            text = text,
            style = OinkTheme.textStyles.bodyLarge.copy(color = LocalContentColor.current)
        )
    }
}

@Composable
private fun TerminalTypeBottomSheet(
    currentType: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { BasicText(
            text = "终端类型",
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        ) },
        text = {
            Column {
                LanguageDialogOption(
                    text = "跟随系统",
                    selected = currentType == SettingsRepository.VALUE_TERMINAL_SYSTEM,
                    onClick = { onSelect(SettingsRepository.VALUE_TERMINAL_SYSTEM) }
                )
                LanguageDialogOption(
                    text = "命令提示符 (CMD)",
                    selected = currentType == SettingsRepository.VALUE_TERMINAL_CMD,
                    onClick = { onSelect(SettingsRepository.VALUE_TERMINAL_CMD) }
                )
                LanguageDialogOption(
                    text = "PowerShell",
                    selected = currentType == SettingsRepository.VALUE_TERMINAL_POWERSHELL,
                    onClick = { onSelect(SettingsRepository.VALUE_TERMINAL_POWERSHELL) }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                BasicText(
                    text = stringResource(Res.string.cancel),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
            }
        }
    )
}

@Composable
private fun ListMotionBottomSheet(
    currentStyle: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { BasicText(
            text = stringResource(Res.string.settings_list_motion),
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        ) },
        text = {
            Column {
                LanguageDialogOption(
                    text = stringResource(Res.string.settings_list_motion_m3),
                    selected = currentStyle == SettingsRepository.VALUE_LIST_MOTION_M3,
                    onClick = { onSelect(SettingsRepository.VALUE_LIST_MOTION_M3) }
                )
                LanguageDialogOption(
                    text = stringResource(Res.string.settings_list_motion_ios),
                    selected = currentStyle == SettingsRepository.VALUE_LIST_MOTION_IOS,
                    onClick = { onSelect(SettingsRepository.VALUE_LIST_MOTION_IOS) }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                BasicText(
                    text = stringResource(Res.string.cancel),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
            }
        }
    )
}

@Composable
private fun EditorFontBottomSheet(
    currentId: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val fonts = remember { availableEditorFonts() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { BasicText(
            text = stringResource(Res.string.settings_editor_font),
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        ) },
        text = {
            Column {
                fonts.forEach { option ->
                    LanguageDialogOption(
                        text = option.displayName,
                        selected = currentId == option.id,
                        onClick = { onSelect(option.id) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                BasicText(
                    text = stringResource(Res.string.cancel),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
            }
        }
    )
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

@Composable
private fun DecompileBottomSheet(
    currentType: String,
    currentJadxMode: String,
    onSelect: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { BasicText(
            text = stringResource(Res.string.settings_default_decompiler),
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        ) },
        text = {
            Column {
                LanguageDialogOption(
                    text = "JADX Auto",
                    selected = currentType == SettingsRepository.VALUE_DECOMPILE_JADX && currentJadxMode == SettingsRepository.VALUE_JADX_MODE_AUTO,
                    onClick = { onSelect(SettingsRepository.VALUE_DECOMPILE_JADX, SettingsRepository.VALUE_JADX_MODE_AUTO) }
                )
                LanguageDialogOption(
                    text = "JADX Restructure",
                    selected = currentType == SettingsRepository.VALUE_DECOMPILE_JADX && currentJadxMode == SettingsRepository.VALUE_JADX_MODE_RESTRUCTURE,
                    onClick = { onSelect(SettingsRepository.VALUE_DECOMPILE_JADX, SettingsRepository.VALUE_JADX_MODE_RESTRUCTURE) }
                )
                LanguageDialogOption(
                    text = "JADX Simple",
                    selected = currentType == SettingsRepository.VALUE_DECOMPILE_JADX && currentJadxMode == SettingsRepository.VALUE_JADX_MODE_SIMPLE,
                    onClick = { onSelect(SettingsRepository.VALUE_DECOMPILE_JADX, SettingsRepository.VALUE_JADX_MODE_SIMPLE) }
                )
                LanguageDialogOption(
                    text = "JADX Fallback",
                    selected = currentType == SettingsRepository.VALUE_DECOMPILE_JADX && currentJadxMode == SettingsRepository.VALUE_JADX_MODE_FALLBACK,
                    onClick = { onSelect(SettingsRepository.VALUE_DECOMPILE_JADX, SettingsRepository.VALUE_JADX_MODE_FALLBACK) }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                BasicText(
                    text = stringResource(Res.string.cancel),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
            }
        }
    )
}
