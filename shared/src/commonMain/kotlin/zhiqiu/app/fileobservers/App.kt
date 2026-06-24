package zhiqiu.app.fileobservers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import cafe.adriel.voyager.navigator.Navigator
import zhiqiu.app.fileobservers.data.KeystoreRepository
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.navigation.LocalKeystoreRepository
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileobservers.ui.screen.desktopfilelist.DesktopFileListScreen
import zhiqiu.app.fileobservers.ui.screen.filelist.FileListScreen
import zhiqiu.app.fileobservers.ui.theme.FileObserversTheme

@Composable
fun App(
    settingsRepository: SettingsRepository = SettingsRepository(),
    keystoreRepository: KeystoreRepository = KeystoreRepository()
) {
    LaunchedEffect(Unit) {
        settingsRepository.loadSettings()
    }

    val useDesktopUi by settingsRepository.useDesktopUi.collectAsState(initial = SettingsRepository.VALUE_FALSE)

    CompositionLocalProvider(
        LocalSettingsRepository provides settingsRepository,
        LocalKeystoreRepository provides keystoreRepository
    ) {
        FileObserversTheme(settingsRepository = settingsRepository) {
            Navigator(
                if (useDesktopUi == SettingsRepository.VALUE_TRUE) {
                    DesktopFileListScreen()
                } else {
                    FileListScreen()
                }
            )
        }
    }
}