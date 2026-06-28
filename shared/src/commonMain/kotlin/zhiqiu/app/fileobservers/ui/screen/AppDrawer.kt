package zhiqiu.app.fileobservers.ui.screen

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.dark_mode
import fileobserverskm.shared.generated.resources.file_manager
import fileobserverskm.shared.generated.resources.ftp_server_title
import fileobserverskm.shared.generated.resources.light_mode
import fileobserverskm.shared.generated.resources.settings
import fileobserverskm.shared.generated.resources.translate_title
import fileobserverskm.shared.generated.resources.work_dir
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.data.SettingsRepository

@Composable
fun AppDrawer(
    settingsRepository: SettingsRepository,
    onToggleDarkMode: () -> Unit,
    onWorkDirClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onTranslateClick: () -> Unit,
    onFtpServerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val darkMode by settingsRepository.darkMode.collectAsState(initial = SettingsRepository.VALUE_FOLLOW_SYSTEM)
    val isDark = darkMode == SettingsRepository.VALUE_DARK
    val strFileManager = stringResource(Res.string.file_manager)
    val strSettings = stringResource(Res.string.settings)

    Column(modifier = modifier.padding(vertical = 16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strFileManager,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onToggleDarkMode) {
                Icon(
                    imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = if (isDark) stringResource(Res.string.light_mode) else stringResource(Res.string.dark_mode),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        NavigationDrawerItem(
            icon = { Icon(Icons.Default.Folder, contentDescription = null) },
            label = { Text(stringResource(Res.string.work_dir)) },
            selected = false,
            onClick = onWorkDirClick,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        NavigationDrawerItem(
            icon = { Icon(Icons.Default.Translate, contentDescription = null) },
            label = { Text(stringResource(Res.string.translate_title)) },
            selected = false,
            onClick = onTranslateClick,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        NavigationDrawerItem(
            icon = { Icon(Icons.Default.Share, contentDescription = null) },
            label = { Text(stringResource(Res.string.ftp_server_title)) },
            selected = false,
            onClick = onFtpServerClick,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        NavigationDrawerItem(
            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
            label = { Text(strSettings) },
            selected = false,
            onClick = onSettingsClick,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}