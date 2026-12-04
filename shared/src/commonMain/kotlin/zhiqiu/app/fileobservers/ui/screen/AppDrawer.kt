package zhiqiu.app.fileobservers.ui.screen
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.about_title
import fileobserverskm.shared.generated.resources.apk_extractor_title
import fileobserverskm.shared.generated.resources.drawer_add_ftp_mount
import fileobserverskm.shared.generated.resources.drawer_ai_chat
import fileobserverskm.shared.generated.resources.drawer_ftp_mounts
import fileobserverskm.shared.generated.resources.drawer_lan
import fileobserverskm.shared.generated.resources.drawer_main_func
import fileobserverskm.shared.generated.resources.drawer_no_ftp_mounts
import fileobserverskm.shared.generated.resources.drawer_tools
import fileobserverskm.shared.generated.resources.file_manager
import fileobserverskm.shared.generated.resources.ftp_server_title
import fileobserverskm.shared.generated.resources.quick_text_editor_title
import fileobserverskm.shared.generated.resources.settings
import fileobserverskm.shared.generated.resources.translate_title
import fileobserverskm.shared.generated.resources.work_dir
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Wifi
import zhiqiu.app.fileobservers.ui.m3.AppIcon
import zhiqiu.app.fileobservers.ui.m3.HorizontalDivider
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.data.room.FtpMountEntity
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.ui.navigation.LocalThemeAnimationState
import zhiqiu.app.fileobservers.ui.screen.components.DrawerNavigationItem
import zhiqiu.app.fileobservers.ui.screen.components.DrawerSectionHeader
import zhiqiu.app.fileobservers.ui.screen.components.FtpMountItem
import zhiqiu.app.fileobservers.ui.screen.components.ThemeToggleButton
import zhiqiu.app.fileobservers.ui.theme.rememberTitleBarContentInset

@Composable
fun AppDrawer(
    settingsRepository: SettingsRepository,
    onWorkDirClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAboutClick: () -> Unit = {},
    onTranslateClick: () -> Unit,
    onFtpServerClick: () -> Unit,
    onAiChatClick: () -> Unit = {},
    onApkExtractorClick: () -> Unit = {},
    onTextEditorClick: () -> Unit = {},
    onLanClick: () -> Unit = {},
    onOpenFileInNativeEditor: (String) -> Unit = {},
    ftpMounts: List<FtpMountEntity> = emptyList(),
    onAddFtpClick: () -> Unit = {},
    onFtpMountClick: (FtpMountEntity) -> Unit = {},
    onFtpMountRemove: (FtpMountEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val animationState = LocalThemeAnimationState.current
    val darkMode by settingsRepository.darkMode.collectAsState(initial = SettingsRepository.VALUE_FOLLOW_SYSTEM)
    val isSystemDark = isSystemInDarkTheme()
    val isDark = when (darkMode) {
        SettingsRepository.VALUE_DARK -> true
        SettingsRepository.VALUE_LIGHT -> false
        else -> isSystemDark
    }
    val isAndroid = remember { getPlatform().name.startsWith("Android") }
    val strFileManager = stringResource(Res.string.file_manager)
    val topInset = rememberTitleBarContentInset()
    val scheme = MaterialTheme.colorScheme

    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(top = topInset, bottom = 16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(scheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Folder,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                BasicText(
                    text = strFileManager,
                    modifier = Modifier.weight(1f),
                    style = OinkTheme.textStyles.h4.copy(fontWeight = FontWeight.SemiBold)
                )
                ThemeToggleButton(
                    isDark = isDark,
                    onToggle = { dark, center ->
                        animationState.startAnimation(center, dark)
                    }
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = scheme.outlineVariant.copy(alpha = 0.7f)
            )
        }

        // 主功能组
        item { DrawerSectionHeader(text = stringResource(Res.string.drawer_main_func)) }

        item {
            DrawerNavigationItem(
                icon = { AppIcon(Icons.Outlined.Folder, contentDescription = null, size = 18.dp) },
                label = { BasicText(
                    text = stringResource(Res.string.work_dir),
                    style = OinkTheme.textStyles.body
                ) },
                selected = false,
                onClick = onWorkDirClick
            )
        }

        item {
            DrawerNavigationItem(
                icon = { AppIcon(Icons.Outlined.Translate, contentDescription = null, size = 18.dp) },
                label = { BasicText(
                    text = stringResource(Res.string.translate_title),
                    style = OinkTheme.textStyles.body
                ) },
                selected = false,
                onClick = onTranslateClick
            )
        }

        item {
            DrawerNavigationItem(
                icon = { AppIcon(Icons.Outlined.Sms, contentDescription = null, size = 18.dp) },
                label = { BasicText(
                    text = stringResource(Res.string.drawer_ai_chat),
                    style = OinkTheme.textStyles.body
                ) },
                selected = false,
                onClick = onAiChatClick
            )
        }

        if (isAndroid) {
            item {
                DrawerNavigationItem(
                    icon = { AppIcon(Icons.Outlined.Android, contentDescription = null, size = 18.dp) },
                    label = { BasicText(
                        text = stringResource(Res.string.apk_extractor_title),
                        style = OinkTheme.textStyles.body
                    ) },
                    selected = false,
                    onClick = onApkExtractorClick
                )
            }
        }

        item {
            DrawerNavigationItem(
                icon = { AppIcon(Icons.Outlined.Edit, contentDescription = null, size = 18.dp) },
                label = { BasicText(
                    text = stringResource(Res.string.quick_text_editor_title),
                    style = OinkTheme.textStyles.body
                ) },
                selected = false,
                onClick = onTextEditorClick
            )
        }

        // 工具组
        item { DrawerSectionHeader(text = stringResource(Res.string.drawer_tools)) }

        item {
            DrawerNavigationItem(
                icon = { AppIcon(Icons.Outlined.Wifi, contentDescription = null, size = 18.dp) },
                label = { BasicText(
                    text = stringResource(Res.string.drawer_lan),
                    style = OinkTheme.textStyles.body
                ) },
                selected = false,
                onClick = onLanClick
            )
        }

        item {
            DrawerNavigationItem(
                icon = { AppIcon(Icons.Outlined.Share, contentDescription = null, size = 18.dp) },
                label = { BasicText(
                    text = stringResource(Res.string.ftp_server_title),
                    style = OinkTheme.textStyles.body
                ) },
                selected = false,
                onClick = onFtpServerClick
            )
        }

        item {
            DrawerNavigationItem(
                icon = { AppIcon(Icons.Outlined.Settings, contentDescription = null, size = 18.dp) },
                label = { BasicText(
                    text = stringResource(Res.string.settings),
                    style = OinkTheme.textStyles.body
                ) },
                selected = false,
                onClick = onSettingsClick
            )
        }

        item {
            DrawerNavigationItem(
                icon = { AppIcon(Icons.Outlined.Info, contentDescription = null, size = 18.dp) },
                label = { BasicText(
                    text = stringResource(Res.string.about_title),
                    style = OinkTheme.textStyles.body
                ) },
                selected = false,
                onClick = onAboutClick
            )
        }

        // FTP 挂载组
        item { DrawerSectionHeader(text = stringResource(Res.string.drawer_ftp_mounts)) }

        if (ftpMounts.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(scheme.surfaceContainerHigh)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    BasicText(
                        text = stringResource(Res.string.drawer_no_ftp_mounts),
                        style = OinkTheme.textStyles.caption.copy(color = scheme.onSurfaceVariant)
                    )
                }
            }
        } else {
            items(ftpMounts) { mount ->
                FtpMountItem(
                    mount = mount,
                    onClick = { onFtpMountClick(mount) },
                    onLongClick = { onFtpMountRemove(mount) }
                )
            }
        }

        item {
            val addShape = RoundedCornerShape(12.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .clip(addShape)
                    .background(scheme.primaryContainer)
                    .border(1.dp, scheme.primary.copy(alpha = 0.28f), addShape)
                    .clickable(onClick = onAddFtpClick)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(scheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    AppIcon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = scheme.primary,
                        size = 18.dp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                BasicText(
                    text = stringResource(Res.string.drawer_add_ftp_mount),
                    style = OinkTheme.textStyles.body.copy(color = scheme.primary, fontWeight = FontWeight.Medium)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
