package zhiqiu.app.fileharbor.ui.screen.filelist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.welcome_toast
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.core.util.requestPrivilegedAccess
import zhiqiu.app.fileharbor.getPlatform
import zhiqiu.app.fileharbor.ui.navigation.AboutRoute
import zhiqiu.app.fileharbor.ui.navigation.AiChatRoute
import zhiqiu.app.fileharbor.ui.navigation.ApkExtractorRoute
import zhiqiu.app.fileharbor.ui.navigation.ArscViewerRoute
import zhiqiu.app.fileharbor.ui.navigation.AbcViewerRoute
import zhiqiu.app.fileharbor.ui.navigation.DbManagerRoute
import zhiqiu.app.fileharbor.ui.navigation.DownloadRoute
import zhiqiu.app.fileharbor.ui.navigation.DexViewerRoute
import zhiqiu.app.fileharbor.ui.navigation.FtpServerRoute
import zhiqiu.app.fileharbor.ui.navigation.ImagePreviewRoute
import zhiqiu.app.fileharbor.ui.navigation.LanRoute
import zhiqiu.app.fileharbor.ui.navigation.LocalFtpMountRepository
import zhiqiu.app.fileharbor.ui.navigation.LocalKeystoreRepository
import zhiqiu.app.fileharbor.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileharbor.ui.navigation.QrScannerRoute
import zhiqiu.app.fileharbor.ui.navigation.SettingsRoute
import zhiqiu.app.fileharbor.ui.navigation.SoViewerRoute
import zhiqiu.app.fileharbor.ui.navigation.SqliteEditorRoute
import zhiqiu.app.fileharbor.ui.navigation.TextDiffRoute
import zhiqiu.app.fileharbor.ui.navigation.TextEditorRoute
import zhiqiu.app.fileharbor.ui.navigation.TranslateRoute
import zhiqiu.app.fileharbor.ui.platform.OnAppResume

/** 文件列表根路由：ViewModel 挂在本 NavBackStackEntry 上，push 子页返回后仍保留。 */
@Composable
fun FileListRoute(navController: NavHostController) {
    val settingsRepository = LocalSettingsRepository.current
    val ftpMountRepository = LocalFtpMountRepository.current
    val keystoreRepository = LocalKeystoreRepository.current
    val viewModel: FileManagerViewModel =
        viewModel {
            FileManagerViewModel(
                ftpMountRepository = ftpMountRepository,
                settingsRepository = settingsRepository,
                keystoreRepository = keystoreRepository,
            )
        }

    val welcomeToast = stringResource(Res.string.welcome_toast)
    LaunchedEffect(Unit) {
        if (viewModel.consumeWelcomeToast()) {
            viewModel.toastState.show(welcomeToast)
        }
    }

    // 进入文件页时尝试申请 Shizuku 授权（仅 Android，其余平台为空实现）
    LaunchedEffect(Unit) {
        if (getPlatform().name.startsWith("Android")) {
            requestPrivilegedAccess()
        }
    }

    var skipFirstResume by remember { mutableStateOf(true) }
    OnAppResume {
        if (skipFirstResume) {
            skipFirstResume = false
        } else {
            viewModel.refreshAllPanelsOnResume()
        }
    }

    val commonNav =
        remember(navController) {
            FileListNavCallbacks(
                onNavigateToSettings = { navController.navigate(SettingsRoute) },
                onNavigateToDbManager = { navController.navigate(DbManagerRoute) },
                onNavigateToAbout = { navController.navigate(AboutRoute) },
                onNavigateToTranslate = { navController.navigate(TranslateRoute) },
                onNavigateToFtpServer = { navController.navigate(FtpServerRoute) },
                onNavigateToQrScanner = { navController.navigate(QrScannerRoute) },
                onNavigateToAiChat = { navController.navigate(AiChatRoute) },
                onNavigateToApkExtractor = { navController.navigate(ApkExtractorRoute) },
                onNavigateToTextEditor = { navController.navigate(TextEditorRoute()) },
                onNavigateToLan = { navController.navigate(LanRoute) },
                onNavigateToDownload = { navController.navigate(DownloadRoute) },
                onNavigateToNativeEditor = { filePath ->
                    navController.navigate(TextEditorRoute(filePath = filePath))
                },
                onOpenTextFile = { filePath ->
                    navController.navigate(TextEditorRoute(filePath = filePath))
                },
                onOpenTextFileWithHighlight = { filePath, query, caseSensitive, useRegex ->
                    navController.navigate(
                        TextEditorRoute(
                            filePath = filePath,
                            initialSearchQuery = query,
                            initialSearchCaseSensitive = caseSensitive,
                            initialSearchRegex = useRegex,
                        ),
                    )
                },
                onOpenAndroidXml = { filePath, apkPath, entryName ->
                    navController.navigate(
                        TextEditorRoute(
                            filePath = filePath,
                            sourceApkPath = apkPath,
                            sourceEntryName = entryName,
                        ),
                    )
                },
                onOpenImageFile = { imagePaths, initialIndex ->
                    navController.navigate(ImagePreviewRoute.of(imagePaths, initialIndex))
                },
                onOpenDexViewer = { dexFiles, archiveContext ->
                    navController.navigate(DexViewerRoute.of(dexFiles, archiveContext))
                },
                onOpenSoFile = { soPath ->
                    navController.navigate(SoViewerRoute(soPath))
                },
                onOpenArscFile = { arscPath ->
                    navController.navigate(ArscViewerRoute(arscPath))
                },
                onOpenAbcFile = { abcPath ->
                    navController.navigate(AbcViewerRoute(abcPath))
                },
                onOpenSqliteFile = { dbPath ->
                    navController.navigate(SqliteEditorRoute(dbPath))
                },
                onOpenDiff = { leftPath, rightPath ->
                    navController.navigate(TextDiffRoute(leftPath, rightPath))
                },
            )
        }

    Box(modifier = Modifier.fillMaxSize()) {
        FileListScreenContent(
            settingsRepository = settingsRepository,
            navCallbacks = commonNav,
            ftpMountRepository = ftpMountRepository,
            viewModel = viewModel,
        )
    }
}
