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
import zhiqiu.app.fileharbor.ui.m3.HorizontalDivider
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.IconButton
import zhiqiu.app.fileharbor.ui.m3.Scaffold
import zhiqiu.app.fileharbor.ui.m3.CardDefaults
import zhiqiu.app.fileharbor.ui.m3.ElevatedCard
import zhiqiu.switcher.PillSwitcher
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
import zhiqiu.app.fileharbor.ui.component.AppDialogLayout
import zhiqiu.app.fileharbor.ui.component.ConfirmDialog
import zhiqiu.app.fileharbor.ui.component.DialogTextButton
import zhiqiu.app.fileharbor.ui.component.DialogTitle
import zhiqiu.app.fileharbor.ui.component.InputDialog
import zhiqiu.applewidgets.kmp.oink.basic.OinkRadioLabel
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.applewidgets.kmp.overlay.DialogActions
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
    var dialog by remember { mutableStateOf<SettingsDialog?>(null) }
    val toastState = rememberCustomToastState()
    val clearDataSuccessMessage = stringResource(Res.string.settings_clear_data_success)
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
                        onClick = { dialog = SettingsDialog.DarkMode }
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
                        onClick = { dialog = SettingsDialog.Language }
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
                        onClick = { dialog = SettingsDialog.EditorFont }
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
                            onClick = { dialog = SettingsDialog.TerminalType }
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
                        onClick = { dialog = SettingsDialog.ListMotion }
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
                        onClick = { dialog = SettingsDialog.ApkExtractDir }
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
                        onClick = { dialog = SettingsDialog.Decompile }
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
                        onClick = { dialog = SettingsDialog.XmlAnnotateMaxLines }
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
                        onClick = { dialog = SettingsDialog.ClearDataConfirm }
                    )
                }
            }
        }
    }

    val dismiss: () -> Unit = { dialog = null }
    when (dialog) {
        null -> Unit
        SettingsDialog.ClearDataConfirm -> ConfirmDialog(
            title = stringResource(Res.string.settings_clear_data),
            message = stringResource(Res.string.settings_clear_data_confirm),
            confirmLabel = stringResource(Res.string.confirm),
            isDestructive = true,
            onConfirm = {
                dismiss()
                viewModel.clearCachedData { toastState.show(clearDataSuccessMessage) }
            },
            onDismiss = dismiss,
        )

        SettingsDialog.DarkMode -> AppDialogLayout(
            onDismiss = dismiss,
            header = { DialogTitle(stringResource(Res.string.settings_dark_mode)) },
            actions = { CancelDialogActions(dismiss) },
            scrollContent = true,
        ) {
            RadioOptionList(
                options = listOf(
                    SettingsRepository.VALUE_FOLLOW_SYSTEM to stringResource(Res.string.settings_dark_mode_follow_system),
                    SettingsRepository.VALUE_LIGHT to stringResource(Res.string.settings_dark_mode_light),
                    SettingsRepository.VALUE_DARK to stringResource(Res.string.settings_dark_mode_dark),
                ),
                selectedId = darkMode,
                onSelect = { mode -> viewModel.setDarkMode(mode); dismiss() },
            )
        }

        SettingsDialog.Language -> AppDialogLayout(
            onDismiss = dismiss,
            header = { DialogTitle(stringResource(Res.string.settings_language)) },
            actions = { CancelDialogActions(dismiss) },
            scrollContent = true,
        ) {
            RadioOptionList(
                options = listOf(
                    SettingsRepository.VALUE_FOLLOW_SYSTEM to stringResource(Res.string.settings_language_follow_system),
                    SettingsRepository.VALUE_LANG_ZH_CN to stringResource(Res.string.settings_language_chinese),
                    SettingsRepository.VALUE_LANG_EN to stringResource(Res.string.settings_language_english),
                ),
                selectedId = language,
                onSelect = { lang -> viewModel.selectLanguage(lang, onRecreate); dismiss() },
            )
        }

        SettingsDialog.Decompile -> AppDialogLayout(
            onDismiss = dismiss,
            header = { DialogTitle(stringResource(Res.string.settings_default_decompiler)) },
            actions = { CancelDialogActions(dismiss) },
            scrollContent = true,
        ) {
            RadioOptionList(
                options = listOf(
                    SettingsRepository.VALUE_JADX_MODE_AUTO to "JADX Auto",
                    SettingsRepository.VALUE_JADX_MODE_RESTRUCTURE to "JADX Restructure",
                    SettingsRepository.VALUE_JADX_MODE_SIMPLE to "JADX Simple",
                    SettingsRepository.VALUE_JADX_MODE_FALLBACK to "JADX Fallback",
                ),
                selectedId = decompileJadxMode,
                onSelect = { jadxMode -> viewModel.setDecompile(SettingsRepository.VALUE_DECOMPILE_JADX, jadxMode); dismiss() },
            )
        }

        SettingsDialog.TerminalType -> AppDialogLayout(
            onDismiss = dismiss,
            header = { DialogTitle("终端类型") },
            actions = { CancelDialogActions(dismiss) },
            scrollContent = true,
        ) {
            RadioOptionList(
                options = listOf(
                    SettingsRepository.VALUE_TERMINAL_SYSTEM to "跟随系统",
                    SettingsRepository.VALUE_TERMINAL_CMD to "命令提示符 (CMD)",
                    SettingsRepository.VALUE_TERMINAL_POWERSHELL to "PowerShell",
                ),
                selectedId = terminalType,
                onSelect = { type -> viewModel.setTerminalType(type); dismiss() },
            )
        }

        SettingsDialog.ListMotion -> AppDialogLayout(
            onDismiss = dismiss,
            header = { DialogTitle(stringResource(Res.string.settings_list_motion)) },
            actions = { CancelDialogActions(dismiss) },
            scrollContent = true,
        ) {
            RadioOptionList(
                options = listOf(
                    SettingsRepository.VALUE_LIST_MOTION_M3 to stringResource(Res.string.settings_list_motion_m3),
                    SettingsRepository.VALUE_LIST_MOTION_IOS to stringResource(Res.string.settings_list_motion_ios),
                ),
                selectedId = listMotionStyle,
                onSelect = { style -> viewModel.setListMotionStyle(style); dismiss() },
            )
        }

        SettingsDialog.EditorFont -> {
            val fonts = remember { availableEditorFonts() }
            AppDialogLayout(
                onDismiss = dismiss,
                header = { DialogTitle(stringResource(Res.string.settings_editor_font)) },
                actions = { CancelDialogActions(dismiss) },
                scrollContent = true,
            ) {
                RadioOptionList(
                    options = fonts.map { it.id to it.displayName },
                    selectedId = editorFontId,
                    onSelect = { id -> viewModel.setEditorFont(id); dismiss() },
                )
            }
        }

        SettingsDialog.ApkExtractDir -> InputDialog(
            title = stringResource(Res.string.apk_extractor_select_dir),
            initialValue = apkExtractDir,
            positiveLabel = stringResource(Res.string.confirm),
            onConfirm = { path -> viewModel.setApkExtractDir(path); dismiss() },
            onDismiss = dismiss,
        )

        SettingsDialog.XmlAnnotateMaxLines -> InputDialog(
            title = stringResource(Res.string.settings_xml_annotate_max_lines_title),
            initialValue = xmlAnnotateMaxLines,
            positiveLabel = stringResource(Res.string.confirm),
            onConfirm = { value -> viewModel.setXmlAnnotateMaxLines(value); dismiss() },
            onDismiss = dismiss,
        )
    }

    }
}

private sealed interface SettingsDialog {
    data object ClearDataConfirm : SettingsDialog
    data object DarkMode : SettingsDialog
    data object Language : SettingsDialog
    data object Decompile : SettingsDialog
    data object TerminalType : SettingsDialog
    data object ListMotion : SettingsDialog
    data object EditorFont : SettingsDialog
    data object ApkExtractDir : SettingsDialog
    data object XmlAnnotateMaxLines : SettingsDialog
}

@Composable
private fun ColumnScope.CancelDialogActions(onDismiss: () -> Unit) {
    DialogActions {
        DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
    }
}

@Composable
private fun ColumnScope.RadioOptionList(
    options: List<Pair<String, String>>,
    selectedId: String,
    onSelect: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        options.forEach { (id, label) ->
            OinkRadioLabel(
                selected = id == selectedId,
                onClick = { onSelect(id) },
                label = label,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = OinkMetrics.Space1),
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

