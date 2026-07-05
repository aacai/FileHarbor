package zhiqiu.app.fileobservers.ui.screen.apkextractor

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.apk_extractor_empty
import fileobserverskm.shared.generated.resources.apk_extractor_extract_failed
import fileobserverskm.shared.generated.resources.apk_extractor_extracting
import fileobserverskm.shared.generated.resources.apk_extractor_locate
import fileobserverskm.shared.generated.resources.apk_extractor_permission_required
import fileobserverskm.shared.generated.resources.apk_extractor_sort_ascending
import fileobserverskm.shared.generated.resources.apk_extractor_sort_by_name
import fileobserverskm.shared.generated.resources.apk_extractor_sort_by_time
import fileobserverskm.shared.generated.resources.apk_extractor_sort_descending
import fileobserverskm.shared.generated.resources.apk_extractor_title
import fileobserverskm.shared.generated.resources.close
import fileobserverskm.shared.generated.resources.parent_dir
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import zhiqiu.app.fileobservers.InstalledAppInfo
import zhiqiu.app.fileobservers.core.util.ApkInfo
import zhiqiu.app.fileobservers.core.util.formatDateTime
import zhiqiu.app.fileobservers.core.util.formatFileSize
import zhiqiu.app.fileobservers.ui.component.ApkInfoDialog
import zhiqiu.app.fileobservers.ui.component.CustomToastHost
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import java.io.File

class ApkExtractorScreen : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val settingsRepository = LocalSettingsRepository.current
        ApkExtractorScreenContent(
            settingsRepository = settingsRepository,
            onBack = { navigator.pop() },
            onViewApkAsArchive = { apkPath ->
                ApkExtractorBus.viewApkAsArchive.tryEmit(apkPath)
                navigator.pop()
            },
            onLocateFile = { filePath ->
                ApkExtractorBus.locateFile.tryEmit(filePath)
                navigator.pop()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApkExtractorScreenContent(
    settingsRepository: zhiqiu.app.fileobservers.data.SettingsRepository,
    onBack: () -> Unit,
    onViewApkAsArchive: (String) -> Unit,
    onLocateFile: (String) -> Unit
) {
    val viewModel = remember { ApkExtractorViewModel() }
    val state by viewModel.state.collectAsState()
    val extractDir by settingsRepository.apkExtractDir.collectAsState(initial = "")
    val toastState = rememberCustomToastState()
    var showMenu by remember { mutableStateOf(false) }
    var selectedApkInfo by remember { mutableStateOf<ApkInfo?>(null) }
    var isExtracting by remember { mutableStateOf(false) }
    var extractedFilePath by remember { mutableStateOf<String?>(null) }

    val failedTemplate = stringResource(Res.string.apk_extractor_extract_failed)
    val extractingText = stringResource(Res.string.apk_extractor_extracting)

    fun onAppClick(app: InstalledAppInfo) {
        val quickInfo = ApkInfo(
            appName = app.appName,
            packageName = app.packageName,
            versionName = app.versionName,
            versionCode = app.versionCode,
            icon = app.icon,
            targetSdkVersion = 0,
            minSdkVersion = null,
            fileSize = app.fileSize,
            filePath = app.sourceDir
        )
        selectedApkInfo = quickInfo
        viewModel.loadApkInfo(app.sourceDir) { info ->
            if (info != null) selectedApkInfo = info
        }
    }

    RequestInstalledAppsPermission { granted ->
        if (granted) viewModel.loadApps()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.apk_extractor_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.parent_dir)
                        )
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.apk_extractor_sort_by_name)) },
                                onClick = {
                                    viewModel.setSortField(ApkSortField.NAME)
                                    showMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.apk_extractor_sort_by_time)) },
                                onClick = {
                                    viewModel.setSortField(ApkSortField.TIME)
                                    showMenu = false
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.apk_extractor_sort_ascending)) },
                                onClick = {
                                    viewModel.setSortOrder(ApkSortOrder.ASCENDING)
                                    showMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.apk_extractor_sort_descending)) },
                                onClick = {
                                    viewModel.setSortOrder(ApkSortOrder.DESCENDING)
                                    showMenu = false
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when {
                state.isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                state.needsPackageListPermission -> {
                    Text(
                        text = stringResource(Res.string.apk_extractor_permission_required),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp)
                    )
                }
                state.apps.isEmpty() -> {
                    Text(
                        text = stringResource(Res.string.apk_extractor_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = state.selectedTab == AppTab.USER,
                                onClick = { viewModel.setTab(AppTab.USER) },
                                label = { Text("用户应用") }
                            )
                            FilterChip(
                                selected = state.selectedTab == AppTab.SYSTEM,
                                onClick = { viewModel.setTab(AppTab.SYSTEM) },
                                label = { Text("系统应用") }
                            )
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            items(state.apps, key = { it.packageName }) { app ->
                                AppRow(
                                    app = app,
                                    onClick = { onAppClick(app) }
                                )
                            }
                        }
                    }
                }
            }

            extractedFilePath?.let { path ->
                ExtractionResultCard(
                    filePath = path,
                    onLocate = { onLocateFile(path) },
                    onClose = { extractedFilePath = null },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                )
            }

            CustomToastHost(toastState = toastState)
        }
    }

    selectedApkInfo?.let { info ->
        ApkInfoDialog(
            apkInfo = info,
            onFeatures = null,
            onView = {
                val path = info.filePath
                selectedApkInfo = null
                onViewApkAsArchive(path)
            },
            onExtract = {
                if (!isExtracting) {
                    isExtracting = true
                    toastState.show(extractingText)
                    val dir = extractDir.ifBlank { settingsRepository.apkExtractDirFirst }
                    viewModel.extractApk(info.filePath, dir) { success, message ->
                        isExtracting = false
                        if (success) {
                            extractedFilePath = message
                            selectedApkInfo = null
                        } else {
                            toastState.show(failedTemplate.format(message))
                        }
                    }
                }
            },
            onDismiss = { selectedApkInfo = null }
        )
    }
}

@Composable
private fun ExtractionResultCard(
    filePath: String,
    onLocate: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val file = remember(filePath) { File(filePath) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        tonalElevation = 6.dp,
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = file.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = file.parent ?: filePath,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(Res.string.close),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Spacer(modifier = Modifier.size(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                FilledTonalButton(onClick = onLocate) {
                    Text(stringResource(Res.string.apk_extractor_locate))
                }
            }
        }
    }
}

@Composable
private fun AppRow(
    app: InstalledAppInfo,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            app.icon?.let { bitmap ->
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } ?: Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Android,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "v${app.versionName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (app.fileSize > 0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "·",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = app.fileSize.formatFileSize(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
