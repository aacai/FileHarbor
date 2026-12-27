package zhiqiu.app.fileharbor.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.about_title
import fileharbor.shared.generated.resources.apk_extractor_title
import fileharbor.shared.generated.resources.drawer_ai_chat
import fileharbor.shared.generated.resources.drawer_computer
import fileharbor.shared.generated.resources.drawer_download
import fileharbor.shared.generated.resources.drawer_ftp_mounts
import fileharbor.shared.generated.resources.drawer_lan
import fileharbor.shared.generated.resources.drawer_main_func
import fileharbor.shared.generated.resources.drawer_no_ftp_mounts
import fileharbor.shared.generated.resources.db_manager_title
import fileharbor.shared.generated.resources.drawer_tools
import fileharbor.shared.generated.resources.file_manager
import fileharbor.shared.generated.resources.network_share_title
import fileharbor.shared.generated.resources.quick_text_editor_title
import fileharbor.shared.generated.resources.settings
import fileharbor.shared.generated.resources.translate_title
import fileharbor.shared.generated.resources.work_dir
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.data.SettingsRepository
import zhiqiu.app.fileharbor.data.room.FtpMountEntity
import zhiqiu.app.fileharbor.getPlatform
import zhiqiu.app.fileharbor.ui.m3.AppIcon
import zhiqiu.app.fileharbor.ui.m3.HorizontalDivider
import zhiqiu.app.fileharbor.ui.navigation.LocalThemeAnimationState
import zhiqiu.app.fileharbor.ui.screen.components.ThemeToggleButton
import zhiqiu.app.fileharbor.ui.theme.rememberTitleBarContentInset
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

@Composable
fun AppDrawer(
    settingsRepository: SettingsRepository,
    onWorkDirClick: () -> Unit,
    onComputerClick: () -> Unit = {},
    onSettingsClick: () -> Unit,
    onAboutClick: () -> Unit = {},
    onTranslateClick: () -> Unit,
    onFtpServerClick: () -> Unit,
    onAiChatClick: () -> Unit = {},
    onApkExtractorClick: () -> Unit = {},
    onTextEditorClick: () -> Unit = {},
    onLanClick: () -> Unit = {},
    onDbManagerClick: () -> Unit = {},
    onDownloadClick: () -> Unit = {},
    ftpMounts: List<FtpMountEntity> = emptyList(),
    onFtpMountClick: (FtpMountEntity) -> Unit = {},
    onFtpMountRemove: (FtpMountEntity) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val animationState = LocalThemeAnimationState.current
    val darkMode by settingsRepository.darkMode.collectAsState(initial = SettingsRepository.VALUE_FOLLOW_SYSTEM)
    val isDark = when (darkMode) {
        SettingsRepository.VALUE_DARK -> true
        SettingsRepository.VALUE_LIGHT -> false
        else -> isSystemInDarkTheme()
    }
    val isAndroid = remember { getPlatform().name.startsWith("Android") }
    val colors = OinkTheme.colors

    Column(modifier.fillMaxSize().padding(top = rememberTitleBarContentInset())) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(start = 18.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = stringResource(Res.string.file_manager),
                modifier = Modifier.weight(1f),
                style = OinkTheme.textStyles.label.copy(color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
            )
            ThemeToggleButton(isDark = isDark, onToggle = { dark, center -> animationState.startAnimation(center, dark) })
        }
        HorizontalDivider(color = colors.line)

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            item { DrawerHeading(stringResource(Res.string.drawer_main_func)) }
            item { DrawerRow(Icons.Outlined.Folder, stringResource(Res.string.work_dir), onWorkDirClick) }
            if (!isAndroid) {
                item { DrawerRow(Icons.Outlined.Computer, stringResource(Res.string.drawer_computer), onComputerClick) }
            }
            item { DrawerRow(Icons.Outlined.Edit, stringResource(Res.string.quick_text_editor_title), onTextEditorClick) }
            item { DrawerRow(Icons.Outlined.Translate, stringResource(Res.string.translate_title), onTranslateClick) }
            item { DrawerRow(Icons.Outlined.Sms, stringResource(Res.string.drawer_ai_chat), onAiChatClick) }
            if (isAndroid) {
                item { DrawerRow(Icons.Outlined.Android, stringResource(Res.string.apk_extractor_title), onApkExtractorClick) }
            }
            item { DrawerHeading(stringResource(Res.string.drawer_tools)) }
            item { DrawerRow(Icons.Outlined.Download, stringResource(Res.string.drawer_download), onDownloadClick) }
            item { DrawerRow(Icons.Outlined.Wifi, stringResource(Res.string.drawer_lan), onLanClick) }
            item { DrawerRow(Icons.Outlined.Share, stringResource(Res.string.network_share_title), onFtpServerClick) }
            item { DrawerRow(Icons.Outlined.Storage, stringResource(Res.string.db_manager_title), onDbManagerClick) }
            item { DrawerHeading(stringResource(Res.string.drawer_ftp_mounts)) }
            if (ftpMounts.isEmpty()) {
                item {
                    BasicText(
                        text = stringResource(Res.string.drawer_no_ftp_mounts),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                        style = OinkTheme.textStyles.caption.copy(color = colors.text3),
                    )
                }
            }
            items(ftpMounts, key = { it.id }) { mount ->
                DrawerRow(
                    icon = Icons.Outlined.Cloud,
                    label = mount.displayName,
                    onClick = { onFtpMountClick(mount) },
                    detail = "${mount.protocol.uppercase()} · ${mount.host}:${mount.port}",
                    onLongClick = { onFtpMountRemove(mount) },
                )
            }
        }

        HorizontalDivider(color = colors.line)
        DrawerRow(Icons.Outlined.Settings, stringResource(Res.string.settings), onSettingsClick)
        DrawerRow(Icons.Outlined.Info, stringResource(Res.string.about_title), onAboutClick)
    }
}

@Composable
private fun DrawerHeading(label: String) {
    BasicText(
        text = label,
        modifier = Modifier.padding(start = 18.dp, end = 12.dp, top = 15.dp, bottom = 5.dp),
        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2, fontWeight = FontWeight.SemiBold),
    )
}

@Composable
private fun DrawerRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    detail: String? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val colors = OinkTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val hover by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp)
            .background(if (hover || focused) colors.fill else Color.Transparent)
            .hoverable(interaction)
            .combinedClickable(
                interactionSource = interaction,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 18.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        AppIcon(icon, null, tint = colors.text2, size = 19.dp)
        Column(Modifier.weight(1f)) {
            BasicText(
                text = label,
                style = OinkTheme.textStyles.body.copy(color = colors.text),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (detail != null) {
                BasicText(detail, style = OinkTheme.textStyles.caption.copy(color = colors.text2),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
