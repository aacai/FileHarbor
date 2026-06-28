package zhiqiu.app.fileobservers.ui.screen.filelist

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DrawerState
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import zhiqiu.app.fileobservers.data.FtpMountRepository
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.screen.AppDrawer

@Composable
fun FileManagerDrawer(
    drawerState: DrawerState,
    settingsRepository: SettingsRepository,
    ftpMountRepository: FtpMountRepository,
    activePanel: Int,
    viewModel: FileManagerViewModel,
    onNavigateToSettings: () -> Unit,
    onNavigateToTranslate: () -> Unit,
    onNavigateToFtpServer: () -> Unit,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val darkMode by settingsRepository.darkMode.collectAsState(initial = SettingsRepository.VALUE_FOLLOW_SYSTEM)
    val workDir by settingsRepository.workDir.collectAsState(initial = "")
    val ftpMounts by ftpMountRepository.mounts.collectAsState()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.fillMaxWidth(0.8f).widthIn(500.dp)) {
                AppDrawer(
                    settingsRepository = settingsRepository,
                    onToggleDarkMode = {
                        val newMode = when (darkMode) {
                            SettingsRepository.VALUE_DARK -> SettingsRepository.VALUE_LIGHT
                            else -> SettingsRepository.VALUE_DARK
                        }
                        scope.launch { settingsRepository.setDarkMode(newMode) }
                    },
                    onWorkDirClick = {
                        scope.launch { drawerState.close() }
                        if (workDir.isNotBlank()) {
                            viewModel.navigateTo(activePanel, workDir)
                        }
                    },
                    onSettingsClick = {
                        scope.launch { drawerState.close() }
                        onNavigateToSettings()
                    },
                    onTranslateClick = {
                        scope.launch { drawerState.close() }
                        onNavigateToTranslate()
                    },
                    onFtpServerClick = {
                        scope.launch { drawerState.close() }
                        onNavigateToFtpServer()
                    },
                    ftpMounts = ftpMounts,
                    onAddFtpClick = {
                        viewModel.showFtpMountDialog()
                    },
                    onFtpMountClick = { mount ->
                        scope.launch {
                            drawerState.close()
                            val ftpPath = "${mount.protocol}://${mount.id}/${mount.rootPath.trimStart('/')}"
                            viewModel.navigateTo(activePanel, ftpPath)
                        }
                    },
                    onFtpMountRemove = { mount ->
                        scope.launch {
                            ftpMountRepository.remove(mount.id)
                        }
                    }
                )
            }
        }
    ) {
        content()
    }
}
