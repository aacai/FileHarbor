package zhiqiu.app.fileobservers.ui.navigation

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
import zhiqiu.app.fileobservers.core.ftp.FtpServerManager
import zhiqiu.app.fileobservers.core.util.DecompilerUtils
import zhiqiu.app.fileobservers.openFileWithSystem
import zhiqiu.app.fileobservers.ui.screen.about.AboutScreenContent
import zhiqiu.app.fileobservers.ui.screen.about.LicensesScreenContent
import zhiqiu.app.fileobservers.ui.screen.ai.AiChatScreenContent
import zhiqiu.app.fileobservers.ui.screen.ai.AiSettingsScreenContent
import zhiqiu.app.fileobservers.ui.screen.apkextractor.ApkExtractorBus
import zhiqiu.app.fileobservers.ui.screen.apkextractor.ApkExtractorScreenContent
import zhiqiu.app.fileobservers.ui.screen.arscviewer.ArscViewerScreenContent
import zhiqiu.app.fileobservers.ui.screen.arscviewer.ArscViewerViewModel
import zhiqiu.app.fileobservers.ui.screen.arscviewer.ArscXmlEditorScreenContent
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexViewerScreenContent
import zhiqiu.app.fileobservers.ui.screen.filelist.FileListRoute
import zhiqiu.app.fileobservers.ui.screen.ftp.FtpServerScreenContent
import zhiqiu.app.fileobservers.ui.screen.imagepreview.ImagePreviewContent
import zhiqiu.app.fileobservers.ui.screen.iranalyzer.IrAnalysisScreenContent
import zhiqiu.app.fileobservers.ui.screen.lan.DeviceChatContent
import zhiqiu.app.fileobservers.ui.screen.lan.LanScreenContent
import zhiqiu.app.fileobservers.ui.screen.lan.LanSettingsScreenContent
import zhiqiu.app.fileobservers.ui.screen.qrscanner.QrScannerScreenContent
import zhiqiu.app.fileobservers.ui.screen.settings.SettingsScreenContent
import zhiqiu.app.fileobservers.ui.screen.smalinativeeditor.JavaDecompileNativeScreenContent
import zhiqiu.app.fileobservers.ui.screen.smalinativeeditor.SmaliNativeEditorScreenContent
import zhiqiu.app.fileobservers.ui.screen.soviewer.SoViewerScreenContent
import zhiqiu.app.fileobservers.ui.screen.textdiff.TextDiffScreenContent
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorScreenContent
import zhiqiu.app.fileobservers.ui.screen.translate.TranslateScreenContent

@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val settingsRepository = LocalSettingsRepository.current

    NavHost(
        navController = navController,
        startDestination = FileListRoute,
        modifier = modifier,
    ) {
        composable<FileListRoute> {
            FileListRoute(navController = navController)
        }
        composable<SettingsRoute> {
            SettingsScreenContent(
                settingsRepository = settingsRepository,
                onBack = { navController.popBackStack() },
            )
        }
        composable<AboutRoute> {
            AboutScreenContent(
                onBack = { navController.popBackStack() },
                onOpenLicenses = { navController.navigate(LicensesRoute) },
            )
        }
        composable<LicensesRoute> {
            LicensesScreenContent(onBack = { navController.popBackStack() })
        }
        composable<TranslateRoute> {
            TranslateScreenContent(
                onBack = { navController.popBackStack() },
                settingsRepository = settingsRepository,
            )
        }
        composable<FtpServerRoute> {
            FtpServerScreenContent(
                onBack = { navController.popBackStack() },
                ftpManager = FtpServerManager.instance,
            )
        }
        composable<QrScannerRoute> {
            QrScannerScreenContent(
                onBack = { navController.popBackStack() },
                onUrlScanned = { navController.popBackStack() },
            )
        }
        composable<AiChatRoute> {
            AiChatScreenContent(
                onBack = { navController.popBackStack() },
                onSettings = { navController.navigate(AiSettingsRoute) },
            )
        }
        composable<AiSettingsRoute> {
            AiSettingsScreenContent(onBack = { navController.popBackStack() })
        }
        composable<ApkExtractorRoute> {
            ApkExtractorScreenContent(
                settingsRepository = settingsRepository,
                onBack = { navController.popBackStack() },
                onViewApkAsArchive = { path ->
                    ApkExtractorBus.viewApkAsArchive.tryEmit(path)
                    navController.popBackStack()
                },
                onLocateFile = { path ->
                    ApkExtractorBus.locateFile.tryEmit(path)
                    navController.popBackStack()
                },
            )
        }
        composable<LanRoute> {
            LanScreenContent(
                onBack = { navController.popBackStack() },
                onNavigateToSettings = { navController.navigate(LanSettingsRoute) },
                onOpenDevice = { device ->
                    navController.navigate(DeviceTransferRoute.of(device))
                },
            )
        }
        composable<LanSettingsRoute> {
            LanSettingsScreenContent(
                onBack = { navController.popBackStack() },
                settingsRepository = settingsRepository,
            )
        }
        composable<DeviceTransferRoute> { entry ->
            val route = entry.toRoute<DeviceTransferRoute>()
            DeviceChatContent(
                peer = route.device(),
                onBack = { navController.popBackStack() },
                onOpenImage = { path ->
                    navController.navigate(ImagePreviewRoute.of(listOf(path), 0))
                },
                onOpenFile = { path -> openFileWithSystem(path) },
            )
        }
        composable<TextEditorRoute> { entry ->
            val route = entry.toRoute<TextEditorRoute>()
            TextEditorScreenContent(
                onBack = { navController.popBackStack() },
                initialFilePath = route.filePath.ifBlank { null },
                sourceApkPath = route.sourceApkPath.ifBlank { null },
                sourceEntryName = route.sourceEntryName.ifBlank { null },
            )
        }
        composable<ImagePreviewRoute> { entry ->
            val route = entry.toRoute<ImagePreviewRoute>()
            ImagePreviewContent(
                imagePaths = route.paths(),
                initialIndex = route.initialIndex,
                onBack = { navController.popBackStack() },
            )
        }
        composable<DexViewerRoute> { entry ->
            val route = entry.toRoute<DexViewerRoute>()
            DexViewerScreenContent(
                dexFiles = route.dexFiles(),
                archiveContext = route.archiveContext(),
                onBack = { navController.popBackStack() },
                onOpenSmaliCode = { dexPath, className ->
                    navController.navigate(SmaliEditorRoute(dexPath, className))
                },
            )
        }
        composable<SoViewerRoute> { entry ->
            val route = entry.toRoute<SoViewerRoute>()
            SoViewerScreenContent(
                soPath = route.soPath,
                onBack = { navController.popBackStack() },
            )
        }
        composable<ArscViewerRoute> { entry ->
            val route = entry.toRoute<ArscViewerRoute>()
            val vm: ArscViewerViewModel = viewModel(viewModelStoreOwner = entry) { ArscViewerViewModel() }
            ArscViewerScreenContent(
                arscPath = route.arscPath,
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onOpenXmlEditor = { type, pkgId ->
                    navController.navigate(
                        ArscXmlEditorRoute(arscPath = route.arscPath, typeId = type.id, pkgId = pkgId),
                    )
                },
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
                    onBack = { navController.popBackStack() },
                )
            }
        }
        composable<TextDiffRoute> { entry ->
            val route = entry.toRoute<TextDiffRoute>()
            TextDiffScreenContent(
                leftPath = route.leftPath,
                rightPath = route.rightPath,
                onBack = { navController.popBackStack() },
            )
        }
        composable<SmaliEditorRoute> { entry ->
            val route = entry.toRoute<SmaliEditorRoute>()
            SmaliNativeEditorScreenContent(
                dexPath = route.dexPath,
                className = route.className,
                onBack = { navController.popBackStack() },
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
                onBack = { navController.popBackStack() },
            )
        }
        composable<IrAnalysisRoute> { entry ->
            val route = entry.toRoute<IrAnalysisRoute>()
            IrAnalysisScreenContent(
                dexPath = route.dexPath,
                className = route.className,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
