package zhiqiu.app.fileharbor.ui.navigation

import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import zhiqiu.app.fileharbor.core.ftp.FtpServerManager
import zhiqiu.app.fileharbor.core.util.DecompilerUtils
import zhiqiu.app.fileharbor.openFileWithSystem
import zhiqiu.app.fileharbor.ui.screen.about.AboutScreenContent
import zhiqiu.app.fileharbor.ui.screen.about.LicensesScreenContent
import zhiqiu.app.fileharbor.ui.screen.ai.AiChatScreenContent
import zhiqiu.app.fileharbor.ui.screen.ai.AiSettingsScreenContent
import zhiqiu.app.fileharbor.ui.screen.apkextractor.ApkExtractorBus
import zhiqiu.app.fileharbor.ui.screen.apkextractor.ApkExtractorScreenContent
import zhiqiu.app.fileharbor.ui.screen.arscviewer.ArscViewerScreenContent
import zhiqiu.app.fileharbor.ui.screen.abcviewer.AbcViewerScreenContent
import zhiqiu.app.fileharbor.ui.screen.arscviewer.ArscViewerViewModel
import zhiqiu.app.fileharbor.ui.screen.arscviewer.ArscXmlEditorScreenContent
import zhiqiu.app.fileharbor.ui.screen.dbmanager.DbManagerScreenContent
import zhiqiu.app.fileharbor.ui.screen.download.DownloadScreenContent
import zhiqiu.app.fileharbor.ui.screen.dexviewer.DexViewerScreenContent
import zhiqiu.app.fileharbor.ui.screen.filelist.FileListRoute
import zhiqiu.app.fileharbor.ui.screen.ftp.NetworkShareScreenContent
import zhiqiu.app.fileharbor.ui.screen.imagepreview.ImagePreviewContent
import zhiqiu.app.fileharbor.ui.screen.iranalyzer.IrAnalysisScreenContent
import zhiqiu.app.fileharbor.ui.screen.lan.DeviceChatContent
import zhiqiu.app.fileharbor.ui.screen.lan.LanScreenContent
import zhiqiu.app.fileharbor.ui.screen.lan.LanSettingsScreenContent
import zhiqiu.app.fileharbor.ui.screen.qrscanner.QrScannerScreenContent
import zhiqiu.app.fileharbor.ui.screen.settings.SettingsScreenContent
import zhiqiu.app.fileharbor.ui.screen.settings.SignatureManagementScreen
import zhiqiu.app.fileharbor.ui.screen.smalinativeeditor.JavaDecompileNativeScreenContent
import zhiqiu.app.fileharbor.ui.screen.smalinativeeditor.SmaliNativeEditorScreenContent
import zhiqiu.app.fileharbor.ui.screen.soviewer.SoViewerScreenContent
import zhiqiu.app.fileharbor.ui.screen.sqliteeditor.SqliteEditorScreenContent
import zhiqiu.app.fileharbor.ui.screen.textdiff.TextDiffScreenContent
import zhiqiu.app.fileharbor.ui.screen.texteditor.TextEditorScreenContent
import zhiqiu.app.fileharbor.ui.screen.translate.TranslateScreenContent

@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    databasePage: (@Composable (onExit: () -> Unit) -> Unit)? = null,
) {
    val settingsRepository = LocalSettingsRepository.current

    NavHost(
        navController = navController,
        startDestination = FileListRoute,
        modifier = modifier.safeDrawingPadding(),
    ) {
        composable<FileListRoute> {
            FileListRoute(navController = navController)
        }
        composable<SettingsRoute> {
            SettingsScreenContent(
                settingsRepository = settingsRepository,
                onBack = { navController.popBackStackIfPossible() },
                onSignatureManagement = { navController.navigate(SignatureManagementRoute) },
            )
        }
        composable<SignatureManagementRoute> {
            SignatureManagementScreen(settingsRepository, onBack = { navController.popBackStackIfPossible() })
        }
        composable<AboutRoute> {
            AboutScreenContent(
                onBack = { navController.popBackStackIfPossible() },
                onOpenLicenses = { navController.navigate(LicensesRoute) },
            )
        }
        composable<LicensesRoute> {
            LicensesScreenContent(onBack = { navController.popBackStackIfPossible() })
        }
        composable<TranslateRoute> {
            TranslateScreenContent(
                onBack = { navController.popBackStackIfPossible() },
                settingsRepository = settingsRepository,
            )
        }
        composable<FtpServerRoute> {
            NetworkShareScreenContent(
                onBack = { navController.popBackStackIfPossible() },
                ftpManager = FtpServerManager.instance,
                ftpMountRepository = LocalFtpMountRepository.current,
            )
        }
        composable<QrScannerRoute> {
            QrScannerScreenContent(
                onBack = { navController.popBackStackIfPossible() },
                onUrlScanned = { navController.popBackStackIfPossible() },
            )
        }
        composable<AiChatRoute> {
            AiChatScreenContent(
                onBack = { navController.popBackStackIfPossible() },
                onSettings = { navController.navigate(AiSettingsRoute) },
            )
        }
        composable<AiSettingsRoute> {
            AiSettingsScreenContent(onBack = { navController.popBackStackIfPossible() })
        }
        composable<DownloadRoute> {
            DownloadScreenContent(onBack = { navController.popBackStackIfPossible() })
        }
        composable<ApkExtractorRoute> {
            ApkExtractorScreenContent(
                settingsRepository = settingsRepository,
                onBack = { navController.popBackStackIfPossible() },
                onViewInstallDir = { apkPath ->
                    ApkExtractorBus.viewInstallDir.tryEmit(apkPath)
                    navController.popBackStackIfPossible()
                },
                onLocateFile = { path ->
                    ApkExtractorBus.locateFile.tryEmit(path)
                    navController.popBackStackIfPossible()
                },
            )
        }
        composable<LanRoute> {
            LanScreenContent(
                onBack = { navController.popBackStackIfPossible() },
                onNavigateToSettings = { navController.navigate(LanSettingsRoute) },
                onOpenDevice = { device ->
                    navController.navigate(DeviceTransferRoute.of(device))
                },
            )
        }
        composable<LanSettingsRoute> {
            LanSettingsScreenContent(
                onBack = { navController.popBackStackIfPossible() },
                settingsRepository = settingsRepository,
            )
        }
        composable<DeviceTransferRoute> { entry ->
            val route = entry.toRoute<DeviceTransferRoute>()
            DeviceChatContent(
                peer = route.device(),
                onBack = { navController.popBackStackIfPossible() },
                onOpenImage = { path ->
                    navController.navigate(ImagePreviewRoute.of(listOf(path), 0))
                },
                onOpenFile = { path -> openFileWithSystem(path) },
            )
        }
        composable<DbManagerRoute> {
            if (databasePage != null) {
                databasePage { navController.popBackStackIfPossible() }
            } else DbManagerScreenContent(
                onBack = { navController.popBackStackIfPossible() },
                onOpenSqliteFile = { path -> navController.navigate(SqliteEditorRoute(path)) },
                onOpenConnection = { id -> navController.navigate(SqliteEditorRoute(connectionId = id)) },
            )
        }
        composable<SqliteEditorRoute> { entry ->
            val route = entry.toRoute<SqliteEditorRoute>()
            SqliteEditorScreenContent(
                filePath = route.filePath,
                connectionId = route.connectionId,
                onBack = { navController.popBackStackIfPossible() },
            )
        }
        composable<TextEditorRoute> { entry ->
            val route = entry.toRoute<TextEditorRoute>()
            TextEditorScreenContent(
                onBack = { navController.popBackStackIfPossible() },
                initialFilePath = route.filePath.ifBlank { null },
                sourceApkPath = route.sourceApkPath.ifBlank { null },
                sourceEntryName = route.sourceEntryName.ifBlank { null },
                initialSearchQuery = route.initialSearchQuery,
                initialSearchCaseSensitive = route.initialSearchCaseSensitive,
                initialSearchRegex = route.initialSearchRegex,
            )
        }
        composable<ImagePreviewRoute> { entry ->
            val route = entry.toRoute<ImagePreviewRoute>()
            ImagePreviewContent(
                imagePaths = route.paths(),
                initialIndex = route.initialIndex,
                onBack = { navController.popBackStackIfPossible() },
            )
        }
        composable<DexViewerRoute> { entry ->
            val route = entry.toRoute<DexViewerRoute>()
            DexViewerScreenContent(
                dexFiles = route.dexFiles(),
                archiveContext = route.archiveContext(),
                onBack = { navController.popBackStackIfPossible() },
                onOpenSmaliCode = { dexPath, className, stripLineInfo ->
                    navController.navigate(SmaliEditorRoute(dexPath, className, stripLineInfo))
                },
            )
        }
        composable<SoViewerRoute> { entry ->
            val route = entry.toRoute<SoViewerRoute>()
            SoViewerScreenContent(
                soPath = route.soPath,
                onBack = { navController.popBackStackIfPossible() },
            )
        }
        composable<ArscViewerRoute> { entry ->
            val route = entry.toRoute<ArscViewerRoute>()
            val vm: ArscViewerViewModel = viewModel(viewModelStoreOwner = entry) { ArscViewerViewModel() }
            ArscViewerScreenContent(
                arscPath = route.arscPath,
                viewModel = vm,
                onBack = { navController.popBackStackIfPossible() },
                onOpenXmlEditor = { type, pkgId ->
                    navController.navigate(
                        ArscXmlEditorRoute(arscPath = route.arscPath, typeId = type.id, pkgId = pkgId),
                    )
                },
            )
        }
        composable<AbcViewerRoute> { entry ->
            val route = entry.toRoute<AbcViewerRoute>()
            AbcViewerScreenContent(
                abcPath = route.abcPath,
                onBack = { navController.popBackStackIfPossible() },
            )
        }
        composable<ArscXmlEditorRoute> { entry ->
            val route = entry.toRoute<ArscXmlEditorRoute>()
            val parentEntry =
                remember(route.arscPath) {
                    navController.getBackStackEntry(ArscViewerRoute(route.arscPath))
                }
            val vm: ArscViewerViewModel = viewModel(viewModelStoreOwner = parentEntry) { ArscViewerViewModel() }
            val state by vm.state.collectAsState()
            val type =
                state.packages
                    .asSequence()
                    .flatMap { it.types.asSequence() }
                    .firstOrNull { it.id == route.typeId }
            if (type != null) {
                ArscXmlEditorScreenContent(
                    viewModel = vm,
                    type = type,
                    pkgId = route.pkgId,
                    onBack = { navController.popBackStackIfPossible() },
                )
            }
        }
        composable<TextDiffRoute> { entry ->
            val route = entry.toRoute<TextDiffRoute>()
            TextDiffScreenContent(
                leftPath = route.leftPath,
                rightPath = route.rightPath,
                onBack = { navController.popBackStackIfPossible() },
            )
        }
        composable<SmaliEditorRoute> { entry ->
            val route = entry.toRoute<SmaliEditorRoute>()
            SmaliNativeEditorScreenContent(
                dexPath = route.dexPath,
                className = route.className,
                stripLineInfo = route.stripLineInfo,
                onBack = { navController.popBackStackIfPossible() },
                onNavigateToDecompile = { type, mode ->
                    navController.navigate(
                        JavaDecompileRoute(
                            dexPath = route.dexPath,
                            className = route.className,
                            decompileType = type.name,
                            jadxMode = mode.name,
                        ),
                    )
                },
                onNavigateToIrAnalysis = {
                    navController.navigate(IrAnalysisRoute(route.dexPath, route.className))
                },
            )
        }
        composable<JavaDecompileRoute> { entry ->
            val route = entry.toRoute<JavaDecompileRoute>()
            JavaDecompileNativeScreenContent(
                dexPath = route.dexPath,
                className = route.className,
                decompileType =
                    runCatching {
                        DecompilerUtils.DecompilerType.valueOf(route.decompileType)
                    }.getOrDefault(DecompilerUtils.DecompilerType.JADX),
                jadxMode =
                    runCatching {
                        DecompilerUtils.JadxMode.valueOf(route.jadxMode)
                    }.getOrDefault(DecompilerUtils.JadxMode.AUTO),
                onBack = { navController.popBackStackIfPossible() },
            )
        }
        composable<IrAnalysisRoute> { entry ->
            val route = entry.toRoute<IrAnalysisRoute>()
            IrAnalysisScreenContent(
                dexPath = route.dexPath,
                className = route.className,
                onBack = { navController.popBackStackIfPossible() },
            )
        }
    }
}
