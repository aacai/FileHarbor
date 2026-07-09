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
    onNavigateToLan: () -> Unit = {},
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val workDir by settingsRepository.workDir.collectAsState(initial = "")
    val ftpMounts by ftpMountRepository.mounts.collectAsState()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.fillMaxWidth(0.65f).widthIn(max = 360.dp)) {
                AppDrawer(
                    settingsRepository = settingsRepository,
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
                    onLanClick = {
                        scope.launch { drawerState.close() }
                        onNavigateToLan()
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
