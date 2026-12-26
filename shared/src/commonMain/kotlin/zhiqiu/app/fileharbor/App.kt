package zhiqiu.app.fileharbor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import zhiqiu.app.fileharbor.ui.m3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import zhiqiu.app.fileharbor.core.ftp.FtpServerManager
import zhiqiu.app.fileharbor.core.ftp.startFtpForegroundService
import zhiqiu.app.fileharbor.core.webdav.WebDavShareServer
import zhiqiu.app.fileharbor.data.DbManagerRepository
import zhiqiu.app.fileharbor.data.FtpMountRepository
import zhiqiu.app.fileharbor.data.KeystoreRepository
import zhiqiu.app.fileharbor.data.SettingsRepository
import zhiqiu.app.fileharbor.crash.CrashReport
import zhiqiu.app.fileharbor.crash.CrashReportDialog
import zhiqiu.app.fileharbor.crash.installCrashHandler
import zhiqiu.app.fileharbor.ui.component.AppToast
import zhiqiu.app.fileharbor.ui.component.liquidglass.AppBackdropRoot
import zhiqiu.applewidgets.kmp.oink.overlay.OinkToastHost
import zhiqiu.app.fileharbor.ui.navigation.AppNavHost
import zhiqiu.app.fileharbor.ui.navigation.LocalDbManagerRepository
import zhiqiu.app.fileharbor.ui.navigation.LocalFtpMountRepository
import zhiqiu.app.fileharbor.ui.navigation.LocalKeystoreRepository
import zhiqiu.app.fileharbor.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileharbor.ui.navigation.LocalThemeAnimationState
import zhiqiu.app.fileharbor.ui.navigation.LocaleProvider
import zhiqiu.app.fileharbor.ui.platform.OnAppResume
import zhiqiu.app.fileharbor.ui.theme.FileHarborTheme
import zhiqiu.app.fileharbor.ui.theme.ThemeAnimationState
import zhiqiu.app.fileharbor.ui.theme.rememberTitleBarContentInset

@Composable
fun App(
    databasePage: (@Composable (onExit: () -> Unit) -> Unit)? = null,
    // 默认参数每次重组都会重新求值，等于每次新建一个仓库实例，
    // 会把设置状态（显示隐藏文件、隐藏文件夹展开数量等）重置回默认值。
    // 这里用 remember 固定为同一实例，保证设置状态与持久化一致。
    settingsRepository: SettingsRepository = remember { SettingsRepository() },
    keystoreRepository: KeystoreRepository = remember { KeystoreRepository() },
    ftpMountRepository: FtpMountRepository = remember { FtpMountRepository() },
    dbManagerRepository: DbManagerRepository = remember { DbManagerRepository() },
) {
    // 必须在渲染主题相关 UI 之前完成设置加载，否则首次组合/页面重建时
    // darkMode 仍处于初始的 FOLLOW_SYSTEM，若系统此刻未上报夜间模式，
    // 文件列表会以浅色主题渲染（黑色文本），直到 loadSettings 完成后才切回。
    var settingsLoaded by remember { mutableStateOf(false) }
    remember { installCrashHandler() }
    var showCrashReport by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        showCrashReport = CrashReport.hasPending()
        runCatching { settingsRepository.loadSettings() }
        settingsLoaded = true

        // 共享服务随进程常驻：离开页面/切后台都不停止，只有进程被杀才结束。
        // 服务失败不能阻塞 UI 渲染，否则会表现为整窗白屏。
        runCatching { ftpMountRepository.load() }
        runCatching { dbManagerRepository.load() }
        runCatching { keystoreRepository.loadKeystores() }
        runCatching { WebDavShareServer.setRepository(ftpMountRepository) }
        runCatching { WebDavShareServer.ensureStarted() }
        runCatching { startFtpForegroundService() }
        runCatching { FtpServerManager.instance.ensureStarted() }
    }

    val language by settingsRepository.language.collectAsState(initial = SettingsRepository.VALUE_FOLLOW_SYSTEM)
    val coroutineScope = rememberCoroutineScope()
    val animationState =
        remember(coroutineScope, settingsRepository) {
            ThemeAnimationState(coroutineScope, settingsRepository)
        }
    val refreshShareServices: () -> Unit = remember(ftpMountRepository) {
        {
            runCatching { startFtpForegroundService() }
            runCatching { WebDavShareServer.ensureStarted() }
            runCatching { FtpServerManager.instance.ensureStarted() }
            Unit
        }
    }

    CompositionLocalProvider(
        LocalSettingsRepository provides settingsRepository,
        LocalKeystoreRepository provides keystoreRepository,
        LocalFtpMountRepository provides ftpMountRepository,
        LocalDbManagerRepository provides dbManagerRepository,
        LocalThemeAnimationState provides animationState,
    ) {
        // Locale 只更新 CompositionLocal，不拆 NavHost，避免 FileList 栈被重建
        LocaleProvider(languageCode = language) {
            FileHarborTheme(settingsRepository = settingsRepository) {
                OnAppResume(refreshShareServices)
                val topInset = rememberTitleBarContentInset()
                // 整棵 UI 进 layerBackdrop，下拉菜单 GlassSurface 才能采到真模糊（同 ClipSync）
                AppBackdropRoot(
                    modifier = Modifier.background(MaterialTheme.colorScheme.background),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(top = topInset),
                    ) {
                        if (settingsLoaded) {
                            AppNavHost(databasePage = databasePage)
                        } else {
                            Box(modifier = Modifier.fillMaxSize())
                        }
                        OinkToastHost(
                            state = AppToast.state,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (showCrashReport) {
                            CrashReportDialog(
                                onDismiss = {
                                    CrashReport.clear()
                                    showCrashReport = false
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
