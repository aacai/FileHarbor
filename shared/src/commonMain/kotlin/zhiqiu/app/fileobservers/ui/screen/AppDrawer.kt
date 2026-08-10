package zhiqiu.app.fileobservers.ui.screen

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

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.data.room.FtpMountEntity
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.ui.navigation.LocalThemeAnimationState
import zhiqiu.app.fileobservers.ui.screen.components.DrawerNavigationItem
import zhiqiu.app.fileobservers.ui.screen.components.DrawerSectionHeader
import zhiqiu.app.fileobservers.ui.screen.components.FtpMountItem
import zhiqiu.app.fileobservers.ui.screen.components.ThemeToggleButton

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

    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(vertical = 12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strFileManager,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                ThemeToggleButton(
                    isDark = isDark,
                    onToggle = { dark, center ->
                        animationState.startAnimation(center, dark)
                    }
                )
            }
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        }

        // 主功能组
        item { DrawerSectionHeader(text = stringResource(Res.string.drawer_main_func)) }

        item {
            DrawerNavigationItem(
                icon = { Icon(Icons.Default.Folder, contentDescription = null) },
                label = { Text(stringResource(Res.string.work_dir)) },
                selected = false,
                onClick = onWorkDirClick
            )
        }

        item {
            DrawerNavigationItem(
                icon = { Icon(Icons.Default.Translate, contentDescription = null) },
                label = { Text(stringResource(Res.string.translate_title)) },
                selected = false,
                onClick = onTranslateClick
            )
        }

        item {
            DrawerNavigationItem(
                icon = { Icon(Icons.Default.SmartToy, contentDescription = null) },
                label = { Text(stringResource(Res.string.drawer_ai_chat)) },
                selected = false,
                onClick = onAiChatClick
            )
        }

        if (isAndroid) {
            item {
                DrawerNavigationItem(
                    icon = { Icon(Icons.Default.Android, contentDescription = null) },
                    label = { Text(stringResource(Res.string.apk_extractor_title)) },
                    selected = false,
                    onClick = onApkExtractorClick
                )
            }
        }

        item {
            DrawerNavigationItem(
                icon = { Icon(Icons.Default.Edit, contentDescription = null) },
                label = { Text(stringResource(Res.string.quick_text_editor_title)) },
                selected = false,
                onClick = onTextEditorClick
            )
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }

        // 工具组
        item { DrawerSectionHeader(text = stringResource(Res.string.drawer_tools)) }

        item {
            DrawerNavigationItem(
                icon = { Icon(Icons.Default.Wifi, contentDescription = null) },
                label = { Text(stringResource(Res.string.drawer_lan)) },
                selected = false,
                onClick = onLanClick
            )
        }

        item {
            DrawerNavigationItem(
                icon = { Icon(Icons.Default.Share, contentDescription = null) },
                label = { Text(stringResource(Res.string.ftp_server_title)) },
                selected = false,
                onClick = onFtpServerClick
            )
        }

        item {
            DrawerNavigationItem(
                icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                label = { Text(stringResource(Res.string.settings)) },
                selected = false,
                onClick = onSettingsClick
            )
        }

        item {
            DrawerNavigationItem(
                icon = { Icon(Icons.Default.Info, contentDescription = null) },
                label = { Text(stringResource(Res.string.about_title)) },
                selected = false,
                onClick = onAboutClick
            )
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }

        // FTP 挂载组
        item { DrawerSectionHeader(text = stringResource(Res.string.drawer_ftp_mounts)) }

        if (ftpMounts.isEmpty()) {
            item {
                Text(
                    text = stringResource(Res.string.drawer_no_ftp_mounts),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                )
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
            DrawerNavigationItem(
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                label = { Text(stringResource(Res.string.drawer_add_ftp_mount)) },
                selected = false,
                onClick = onAddFtpClick
            )
        }
    }
}
