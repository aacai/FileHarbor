package zhiqiu.app.fileobservers.ui.screen

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.apk_extractor_title
import fileobserverskm.shared.generated.resources.dark_mode
import fileobserverskm.shared.generated.resources.file_manager
import fileobserverskm.shared.generated.resources.ftp_server_title
import fileobserverskm.shared.generated.resources.light_mode
import fileobserverskm.shared.generated.resources.quick_text_editor_title
import fileobserverskm.shared.generated.resources.settings
import fileobserverskm.shared.generated.resources.translate_title
import fileobserverskm.shared.generated.resources.work_dir
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.data.room.FtpMountEntity
import zhiqiu.app.fileobservers.getPlatform
import zhiqiu.app.fileobservers.ui.navigation.LocalThemeAnimationState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawer(
    settingsRepository: SettingsRepository,
    onWorkDirClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onTranslateClick: () -> Unit,
    onFtpServerClick: () -> Unit,
    onAiChatClick: () -> Unit = {},
    onApkExtractorClick: () -> Unit = {},
    onTextEditorClick: () -> Unit = {},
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
    var themeButtonCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val strFileManager = stringResource(Res.string.file_manager)
    val strSettings = stringResource(Res.string.settings)

    Column(modifier = modifier.padding(vertical = 12.dp)) {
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
            IconButton(
                onClick = {
                    val center = themeButtonCoordinates?.boundsInWindow()?.center
                        ?: return@IconButton
                    animationState.startAnimation(center, isDark)
                },
                modifier = Modifier.onGloballyPositioned { themeButtonCoordinates = it }
            ) {
                Icon(
                    imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = if (isDark) stringResource(Res.string.light_mode) else stringResource(Res.string.dark_mode),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        // 主功能组
        Text(
            text = "主功能",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
        )

        NavigationDrawerItem(
            icon = { Icon(Icons.Default.Folder, contentDescription = null) },
            label = { Text(stringResource(Res.string.work_dir)) },
            selected = false,
            onClick = onWorkDirClick,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
        )

        NavigationDrawerItem(
            icon = { Icon(Icons.Default.Translate, contentDescription = null) },
            label = { Text(stringResource(Res.string.translate_title)) },
            selected = false,
            onClick = onTranslateClick,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
        )

        NavigationDrawerItem(
            icon = { Icon(Icons.Default.SmartToy, contentDescription = null) },
            label = { Text("AI Chat") },
            selected = false,
            onClick = onAiChatClick,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
        )

        if (isAndroid) {
            NavigationDrawerItem(
                icon = { Icon(Icons.Default.Android, contentDescription = null) },
                label = { Text(stringResource(Res.string.apk_extractor_title)) },
                selected = false,
                onClick = onApkExtractorClick,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
            )
        }

        NavigationDrawerItem(
            icon = { Icon(Icons.Default.Edit, contentDescription = null) },
            label = { Text(stringResource(Res.string.quick_text_editor_title)) },
            selected = false,
            onClick = onTextEditorClick,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
        )

        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))

        // 工具组
        Text(
            text = "工具",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
        )

        NavigationDrawerItem(
            icon = { Icon(Icons.Default.Share, contentDescription = null) },
            label = { Text(stringResource(Res.string.ftp_server_title)) },
            selected = false,
            onClick = onFtpServerClick,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
        )

        NavigationDrawerItem(
            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
            label = { Text(strSettings) },
            selected = false,
            onClick = onSettingsClick,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
        )

        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))

        // FTP 挂载组
        Text(
            text = "FTP 挂载",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
        )

        if (ftpMounts.isEmpty()) {
            Text(
                text = "暂无挂载，点击下方按钮添加",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
            )
        } else {
            ftpMounts.forEach { mount ->
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Cloud, contentDescription = null) },
                    label = {
                        Column {
                            Text(
                                text = mount.displayName,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "${mount.protocol.uppercase()} · ${mount.host}:${mount.port}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    selected = false,
                    onClick = { onFtpMountClick(mount) },
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                        .combinedClickable(
                            onClick = { onFtpMountClick(mount) },
                            onLongClick = { onFtpMountRemove(mount) }
                        )
                )
            }
        }

        NavigationDrawerItem(
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            label = { Text("添加 FTP 挂载") },
            selected = false,
            onClick = onAddFtpClick,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
        )
    }
}
