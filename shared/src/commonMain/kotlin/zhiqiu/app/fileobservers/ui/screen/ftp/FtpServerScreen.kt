package zhiqiu.app.fileobservers.ui.screen.ftp
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.ftp_anonymous
import fileobserverskm.shared.generated.resources.ftp_auth_settings
import fileobserverskm.shared.generated.resources.ftp_clients
import fileobserverskm.shared.generated.resources.ftp_connection_info
import fileobserverskm.shared.generated.resources.ftp_no_clients
import fileobserverskm.shared.generated.resources.ftp_password
import fileobserverskm.shared.generated.resources.ftp_port
import fileobserverskm.shared.generated.resources.ftp_request_battery_exemption
import fileobserverskm.shared.generated.resources.ftp_scan_to_connect
import fileobserverskm.shared.generated.resources.ftp_self_test
import fileobserverskm.shared.generated.resources.ftp_self_test_failed
import fileobserverskm.shared.generated.resources.ftp_self_test_success
import fileobserverskm.shared.generated.resources.ftp_self_testing
import fileobserverskm.shared.generated.resources.ftp_server_config
import fileobserverskm.shared.generated.resources.ftp_server_error
import fileobserverskm.shared.generated.resources.ftp_server_running
import fileobserverskm.shared.generated.resources.ftp_server_stopped
import fileobserverskm.shared.generated.resources.ftp_server_status
import fileobserverskm.shared.generated.resources.ftp_server_title
import fileobserverskm.shared.generated.resources.ftp_shared_dir
import fileobserverskm.shared.generated.resources.network_share_always_on
import fileobserverskm.shared.generated.resources.network_share_auth_hint
import fileobserverskm.shared.generated.resources.network_share_auth_password
import fileobserverskm.shared.generated.resources.network_share_auth_username
import fileobserverskm.shared.generated.resources.network_share_ftp_auth_hint
import fileobserverskm.shared.generated.resources.network_share_no_webdav_mounts
import fileobserverskm.shared.generated.resources.network_share_read_only
import fileobserverskm.shared.generated.resources.network_share_share_with_lan
import fileobserverskm.shared.generated.resources.network_share_title
import fileobserverskm.shared.generated.resources.network_share_webdav_hint
import fileobserverskm.shared.generated.resources.network_share_webdav_section
import fileobserverskm.shared.generated.resources.network_share_webdav_url
import fileobserverskm.shared.generated.resources.ftp_start
import fileobserverskm.shared.generated.resources.ftp_stop
import fileobserverskm.shared.generated.resources.ftp_url
import fileobserverskm.shared.generated.resources.ftp_username
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.confirm
import fileobserverskm.shared.generated.resources.network_share_add_mount
import fileobserverskm.shared.generated.resources.network_share_delete_mount_confirm
import fileobserverskm.shared.generated.resources.network_share_edit_mount
import fileobserverskm.shared.generated.resources.network_share_mount_added
import fileobserverskm.shared.generated.resources.network_share_mount_removed
import fileobserverskm.shared.generated.resources.network_share_mount_updated
import fileobserverskm.shared.generated.resources.network_share_mounts_hint
import fileobserverskm.shared.generated.resources.network_share_mounts_section
import fileobserverskm.shared.generated.resources.network_share_no_mounts
import fileobserverskm.shared.generated.resources.network_share_open_mount
import fileobserverskm.shared.generated.resources.network_share_open_mount_failed
import fileobserverskm.shared.generated.resources.ok
import org.jetbrains.compose.resources.stringResource

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import zhiqiu.app.fileobservers.ui.m3.Button
import zhiqiu.app.fileobservers.ui.m3.ButtonDefaults
import zhiqiu.app.fileobservers.ui.m3.Card
import zhiqiu.app.fileobservers.ui.m3.CardDefaults
import zhiqiu.app.fileobservers.ui.m3.CircularProgressIndicator
import zhiqiu.app.fileobservers.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileobservers.ui.m3.HorizontalDivider
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.OutlinedTextField
import zhiqiu.app.fileobservers.ui.m3.OutlinedTextFieldDefaults
import zhiqiu.app.fileobservers.ui.m3.Scaffold
import zhiqiu.switcher.PillSwitcher
import zhiqiu.app.fileobservers.ui.m3.TextFieldColors
import zhiqiu.app.fileobservers.ui.m3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.ftp.FtpClientInfo
import zhiqiu.app.fileobservers.core.remote.RemoteFileManager
import zhiqiu.app.fileobservers.core.ftp.FtpServerManager
import zhiqiu.app.fileobservers.core.ftp.isBatteryOptimizationExempted
import zhiqiu.app.fileobservers.core.ftp.requestBatteryOptimizationExemption
import zhiqiu.app.fileobservers.core.ftp.requestNotificationPermission
import zhiqiu.app.fileobservers.core.ftp.startFtpForegroundService
import zhiqiu.app.fileobservers.core.ftp.stopFtpForegroundService
import zhiqiu.app.fileobservers.core.webdav.WebDavShareServer
import zhiqiu.app.fileobservers.data.FtpMountRepository
import zhiqiu.app.fileobservers.ui.component.AppToast
import zhiqiu.app.fileobservers.data.room.FtpMountEntity
import zhiqiu.app.fileobservers.ui.component.DirectoryPickerDialog
import zhiqiu.app.fileobservers.ui.component.MessageDialog
import zhiqiu.app.fileobservers.ui.component.QrCode
import zhiqiu.app.fileobservers.ui.navigation.RemoteMountNavigationBus
import zhiqiu.app.fileobservers.ui.util.WindowSizeClass
import zhiqiu.app.fileobservers.ui.util.rememberWindowSizeClass

private data class MountDialogState(val mount: FtpMountEntity?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkShareScreenContent(
    onBack: () -> Unit,
    ftpManager: FtpServerManager,
    ftpMountRepository: FtpMountRepository? = null,
) {
    val repository = remember { ftpMountRepository ?: FtpMountRepository() }
    LaunchedEffect(repository) {
        runCatching { repository.load() }
    }

    val state by ftpManager.state.collectAsState()
    val port by ftpManager.port.collectAsState()
    val anonymousEnabled by ftpManager.anonymousEnabled.collectAsState()
    val username by ftpManager.username.collectAsState()
    val password by ftpManager.password.collectAsState()
    val sharedDir by ftpManager.sharedDir.collectAsState()
    val clients by ftpManager.clients.collectAsState()
    val errorMessage by ftpManager.errorMessage.collectAsState()

    val isRunning = state == FtpServerManager.ServerState.RUNNING
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var showDirectoryPicker by remember { mutableStateOf(false) }
    var mountDialog by remember { mutableStateOf<MountDialogState?>(null) }
    var mountToDelete by remember { mutableStateOf<FtpMountEntity?>(null) }
    val compact = rememberWindowSizeClass() == WindowSizeClass.COMPACT

    val mountAddedMsg = stringResource(Res.string.network_share_mount_added)
    val mountUpdatedMsg = stringResource(Res.string.network_share_mount_updated)
    val mountRemovedMsg = stringResource(Res.string.network_share_mount_removed)
    val openFailedTemplate = stringResource(Res.string.network_share_open_mount_failed)

    val textFieldShape = RoundedCornerShape(12.dp)
    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = OinkTheme.colors.accent,
        unfocusedBorderColor = OinkTheme.colors.line,
        focusedContainerColor = OinkTheme.colors.well.copy(alpha = 0.5f),
        unfocusedContainerColor = OinkTheme.colors.well.copy(alpha = 0.25f),
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { BasicText(
                    text = stringResource(Res.string.network_share_title),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = if (compact) 12.dp else 16.dp)
                .imePadding()
        ) {
            NetworkMountsSection(
                repository = repository,
                compact = compact,
                onAdd = { mountDialog = MountDialogState(null) },
                onEdit = { mountDialog = MountDialogState(it) },
                onDelete = { mountToDelete = it },
                onOpen = { mount ->
                    scope.launch {
                        runCatching {
                            val result = withContext(Dispatchers.IO) {
                                RemoteFileManager.testConnection(mount)
                            }
                            if (result.isSuccess) {
                                val remotePath =
                                    "${mount.protocol}://${mount.id}/${mount.rootPath.trimStart('/')}"
                                RemoteMountNavigationBus.requestOpen(remotePath)
                                onBack()
                            } else {
                                val reason = result.exceptionOrNull()?.message.orEmpty()
                                AppToast.state.show(openFailedTemplate.format(reason))
                            }
                        }.onFailure { e ->
                            AppToast.state.show(openFailedTemplate.format(e.message.orEmpty()))
                        }
                    }
                },
            )

            item { Spacer(modifier = Modifier.height(16.dp)) }

            item {
                WebDavShareCard(
                    repository = repository,
                    scope = scope,
                    clipboardManager = clipboardManager,
                    textFieldShape = textFieldShape,
                    textFieldColors = textFieldColors,
                    compact = compact,
                )
            }

            item { StatusCard(isRunning = isRunning) }

            item {
                ServerConfigCard(
                    port = port,
                    sharedDir = sharedDir,
                    anonymousEnabled = anonymousEnabled,
                    username = username,
                    password = password,
                    isRunning = isRunning,
                    ftpManager = ftpManager,
                    onPickDirectory = { showDirectoryPicker = true },
                    textFieldShape = textFieldShape,
                    textFieldColors = textFieldColors
                )
            }

            item { AlwaysOnServiceHint() }

            errorMessage?.let { error ->
                item { ErrorMessageText(error = error) }
            }

            if (isRunning) {
                item { BatteryOptimizationButton() }

                item {
                    ConnectionInfoCard(
                        ftpManager = ftpManager,
                        port = port,
                        username = username,
                        password = password,
                        clipboardManager = clipboardManager,
                        scope = scope,
                        textFieldShape = textFieldShape,
                        textFieldColors = textFieldColors
                    )
                }

                ConnectedClientsSection(clients = clients)
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showDirectoryPicker) {
        DirectoryPickerDialog(
            initialPath = sharedDir,
            onDismiss = { showDirectoryPicker = false },
            onConfirm = { selectedPath ->
                ftpManager.setSharedDir(selectedPath)
                showDirectoryPicker = false
            }
        )
    }

    mountDialog?.let { dialogState ->
        val mount = dialogState.mount
        AddFtpMountDialog(
            initialId = mount?.id ?: 0,
            initialDisplayName = mount?.displayName.orEmpty(),
            initialHost = mount?.host.orEmpty(),
            initialPort = mount?.port ?: 21,
            initialUsername = mount?.username.orEmpty(),
            initialPassword = mount?.password.orEmpty(),
            initialPath = mount?.rootPath ?: "/",
            initialProtocol = mount?.protocol ?: "ftp",
            initialShareWithLan = mount?.shareWithLan ?: false,
            initialShareReadOnly = mount?.shareReadOnly ?: true,
            onConfirm = { entity ->
                scope.launch {
                    val isNew = entity.id == 0L
                    runCatching {
                        if (isNew) repository.add(entity) else repository.update(entity)
                        AppToast.state.show(if (isNew) mountAddedMsg else mountUpdatedMsg)
                    }
                    mountDialog = null
                }
            },
            onDismiss = { mountDialog = null },
        )
    }

    mountToDelete?.let { mount ->
        MessageDialog(
            message = stringResource(Res.string.network_share_delete_mount_confirm, mount.displayName),
            confirmLabel = stringResource(Res.string.confirm),
            dismissLabel = stringResource(Res.string.cancel),
            destructive = true,
            onConfirm = {
                scope.launch {
                    runCatching {
                        repository.remove(mount.id)
                        AppToast.state.show(mountRemovedMsg)
                    }
                    mountToDelete = null
                }
            },
            onDismiss = { mountToDelete = null },
        )
    }
}

@Composable
fun FtpServerScreenContent(
    onBack: () -> Unit,
    ftpManager: FtpServerManager,
) = NetworkShareScreenContent(onBack = onBack, ftpManager = ftpManager)

@Composable
private fun AlwaysOnServiceHint() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = OinkTheme.colors.well.copy(alpha = 0.4f)),
    ) {
        BasicText(
            text = stringResource(Res.string.network_share_always_on),
            modifier = Modifier.padding(16.dp),
            style = OinkTheme.textStyles.caption.copy(color = LocalContentColor.current),
        )
    }
}

private fun LazyListScope.NetworkMountsSection(
    repository: FtpMountRepository,
    compact: Boolean,
    onAdd: () -> Unit,
    onEdit: (FtpMountEntity) -> Unit,
    onDelete: (FtpMountEntity) -> Unit,
    onOpen: (FtpMountEntity) -> Unit,
) {
    item {
        val mounts by repository.mounts.collectAsState()
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = OinkTheme.colors.well.copy(alpha = 0.45f)),
        ) {
            Column(modifier = Modifier.padding(if (compact) 14.dp else 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(
                            text = stringResource(Res.string.network_share_mounts_section),
                            style = OinkTheme.textStyles.h4.copy(
                                fontSize = if (compact) 16.sp else 18.sp,
                                color = LocalContentColor.current,
                            ),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        BasicText(
                            text = stringResource(Res.string.network_share_mounts_hint),
                            style = OinkTheme.textStyles.caption.copy(
                                fontSize = if (compact) 11.sp else 12.sp,
                                color = OinkTheme.colors.text2,
                            ),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onAdd,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(),
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        BasicText(
                            text = stringResource(Res.string.network_share_add_mount),
                            style = OinkTheme.textStyles.body.copy(
                                fontSize = if (compact) 12.sp else 13.sp,
                                color = LocalContentColor.current,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (mounts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(OinkTheme.colors.surface.copy(alpha = 0.6f))
                            .padding(horizontal = 14.dp, vertical = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = stringResource(Res.string.network_share_no_mounts),
                            style = OinkTheme.textStyles.caption.copy(
                                fontSize = if (compact) 11.sp else 12.sp,
                                color = OinkTheme.colors.text2,
                            ),
                        )
                    }
                } else {
                    mounts.forEach { mount ->
                        NetworkMountRow(
                            mount = mount,
                            compact = compact,
                            onOpen = { onOpen(mount) },
                            onEdit = { onEdit(mount) },
                            onDelete = { onDelete(mount) },
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun NetworkMountRow(
    mount: FtpMountEntity,
    compact: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = OinkTheme.colors.surface.copy(alpha = 0.7f)),
    ) {
        Column(modifier = Modifier.padding(if (compact) 12.dp else 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(OinkTheme.colors.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = OinkTheme.colors.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicText(
                            text = mount.displayName,
                            style = OinkTheme.textStyles.bodyLarge.copy(
                                fontSize = if (compact) 14.sp else 16.sp,
                                color = LocalContentColor.current,
                            ),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        ProtocolBadge(mount.protocol)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    BasicText(
                        text = "${mount.host}:${mount.port} · ${mount.rootPath}",
                        style = OinkTheme.textStyles.micro.copy(
                            fontSize = if (compact) 10.sp else 11.sp,
                            color = OinkTheme.colors.text2,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onOpen,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OinkTheme.colors.well,
                    ),
                ) {
                    Icon(
                        Icons.Default.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    BasicText(
                        text = stringResource(Res.string.network_share_open_mount),
                        style = OinkTheme.textStyles.body.copy(
                            fontSize = if (compact) 12.sp else 13.sp,
                            color = OinkTheme.colors.text,
                        ),
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = stringResource(Res.string.network_share_edit_mount),
                        tint = OinkTheme.colors.text2,
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "delete",
                        tint = OinkTheme.colors.danger,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProtocolBadge(protocol: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(OinkTheme.colors.accentSoft)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        BasicText(
            text = protocol.uppercase(),
            style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.accentText),
        )
    }
}

@Composable
private fun WebDavShareCard(
    repository: FtpMountRepository,
    scope: CoroutineScope,
    clipboardManager: ClipboardManager,
    textFieldShape: RoundedCornerShape,
    textFieldColors: TextFieldColors,
    compact: Boolean,
) {
    val mounts by repository.mounts.collectAsState()
    val webDavMounts = mounts.filter {
        it.protocol.equals("webdav", true) || it.protocol.equals("webdavs", true)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = OinkTheme.colors.well.copy(alpha = 0.45f)),
    ) {
        Column(modifier = Modifier.padding(if (compact) 14.dp else 16.dp)) {
            BasicText(
                text = stringResource(Res.string.network_share_webdav_section),
                style = OinkTheme.textStyles.h4.copy(
                    fontSize = if (compact) 16.sp else 18.sp,
                    color = LocalContentColor.current,
                ),
            )
            Spacer(modifier = Modifier.height(6.dp))
            BasicText(
                text = stringResource(Res.string.network_share_webdav_hint),
                style = OinkTheme.textStyles.caption.copy(
                    fontSize = if (compact) 11.sp else 12.sp,
                    color = LocalContentColor.current,
                ),
            )
            BasicText(
                text = stringResource(Res.string.network_share_auth_hint),
                style = OinkTheme.textStyles.caption.copy(
                    fontSize = if (compact) 11.sp else 12.sp,
                    color = OinkTheme.colors.text2,
                ),
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (webDavMounts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(OinkTheme.colors.surface.copy(alpha = 0.6f))
                        .padding(horizontal = 14.dp, vertical = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = stringResource(Res.string.network_share_no_webdav_mounts),
                        style = OinkTheme.textStyles.caption.copy(
                            fontSize = if (compact) 11.sp else 12.sp,
                            color = OinkTheme.colors.text2,
                        ),
                    )
                }
            } else {
                webDavMounts.forEach { mount ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = OinkTheme.colors.surface.copy(alpha = 0.7f),
                        ),
                    ) {
                        Column(modifier = Modifier.padding(if (compact) 12.dp else 14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        BasicText(
                                            text = mount.displayName,
                                            style = OinkTheme.textStyles.bodyLarge.copy(
                                                fontSize = if (compact) 14.sp else 16.sp,
                                                color = LocalContentColor.current,
                                            ),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        ProtocolBadge(mount.protocol)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    BasicText(
                                        text = "${mount.host}:${mount.port}${mount.rootPath}",
                                        style = OinkTheme.textStyles.micro.copy(
                                            fontSize = if (compact) 10.sp else 11.sp,
                                            color = OinkTheme.colors.text2,
                                        ),
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    BasicText(
                                        text = stringResource(Res.string.network_share_share_with_lan),
                                        style = OinkTheme.textStyles.micro.copy(
                                            fontSize = if (compact) 10.sp else 11.sp,
                                            color = OinkTheme.colors.text2,
                                        ),
                                    )
                                    PillSwitcher(
                                        checked = mount.shareWithLan,
                                        onCheckedChange = { checked ->
                                            scope.launch {
                                                runCatching {
                                                    repository.update(mount.copy(shareWithLan = checked))
                                                }
                                            }
                                        },
                                    )
                                }
                            }

                            if (mount.shareWithLan) {
                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = OinkTheme.colors.line.copy(alpha = 0.5f))
                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    BasicText(
                                        text = stringResource(Res.string.network_share_read_only),
                                        modifier = Modifier.weight(1f),
                                        style = OinkTheme.textStyles.caption.copy(
                                            fontSize = if (compact) 11.sp else 12.sp,
                                            color = LocalContentColor.current,
                                        ),
                                    )
                                    PillSwitcher(
                                        checked = mount.shareReadOnly,
                                        onCheckedChange = { checked ->
                                            scope.launch {
                                                runCatching {
                                                    repository.update(mount.copy(shareReadOnly = checked))
                                                }
                                            }
                                        },
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = mount.username,
                                    onValueChange = { value ->
                                        scope.launch {
                                            runCatching { repository.update(mount.copy(username = value)) }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = textFieldShape,
                                    colors = textFieldColors,
                                    label = {
                                        BasicText(
                                            text = stringResource(Res.string.network_share_auth_username),
                                            style = OinkTheme.textStyles.body.copy(
                                                color = LocalContentColor.current,
                                            ),
                                        )
                                    },
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = mount.password,
                                    onValueChange = { value ->
                                        scope.launch {
                                            runCatching { repository.update(mount.copy(password = value)) }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = textFieldShape,
                                    colors = textFieldColors,
                                    label = {
                                        BasicText(
                                            text = stringResource(Res.string.network_share_auth_password),
                                            style = OinkTheme.textStyles.body.copy(
                                                color = LocalContentColor.current,
                                            ),
                                        )
                                    },
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                val url = WebDavShareServer.shareUrl(mount.id)
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = OinkTheme.colors.well.copy(alpha = 0.6f),
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            BasicText(
                                                text = stringResource(Res.string.network_share_webdav_url),
                                                style = OinkTheme.textStyles.micro.copy(
                                                    color = OinkTheme.colors.text2,
                                                ),
                                            )
                                            BasicText(
                                                text = url,
                                                style = OinkTheme.textStyles.body.copy(
                                                    fontSize = if (compact) 12.sp else 13.sp,
                                                    color = OinkTheme.colors.accent,
                                                ),
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                runCatching {
                                                    clipboardManager.setText(AnnotatedString(url))
                                                }
                                            },
                                        ) {
                                            Icon(
                                                Icons.Default.ContentCopy,
                                                contentDescription = "copy",
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

// region Status
@Composable
private fun StatusCard(isRunning: Boolean) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isRunning)
                OinkTheme.colors.accentSoft
            else
                OinkTheme.colors.well
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = stringResource(Res.string.ftp_server_status),
                    style = OinkTheme.textStyles.label.copy(color = LocalContentColor.current)
                )
                BasicText(
                    text = if (isRunning)
                        stringResource(Res.string.ftp_server_running)
                    else
                        stringResource(Res.string.ftp_server_stopped),
                    style = OinkTheme.textStyles.h4.copy(color = if (isRunning)
                        OinkTheme.colors.accentText
                    else
                        OinkTheme.colors.text2)
                )
            }
            Icon(
                imageVector = Icons.Filled.Circle,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = if (isRunning) Color(0xFF4CAF50) else Color(0xFF9E9E9E)
            )
        }
    }
}
// endregion

// region Server config
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServerConfigCard(
    port: Int,
    sharedDir: String,
    anonymousEnabled: Boolean,
    username: String,
    password: String,
    isRunning: Boolean,
    ftpManager: FtpServerManager,
    onPickDirectory: () -> Unit,
    textFieldShape: RoundedCornerShape,
    textFieldColors: TextFieldColors
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = OinkTheme.colors.well.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            BasicText(
                text = stringResource(Res.string.ftp_server_config),
                style = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.text2)
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = port.toString(),
                onValueChange = { it.toIntOrNull()?.let(ftpManager::setPort) },
                label = { BasicText(
                    text = stringResource(Res.string.ftp_port),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) },
                modifier = Modifier.fillMaxWidth(),
                shape = textFieldShape,
                colors = textFieldColors,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                enabled = !isRunning,
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = sharedDir,
                    onValueChange = ftpManager::setSharedDir,
                    label = { BasicText(
                        text = stringResource(Res.string.ftp_shared_dir),
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    ) },
                    modifier = Modifier.weight(1f),
                    shape = textFieldShape,
                    colors = textFieldColors,
                    enabled = !isRunning,
                    singleLine = true
                )
                if (!isRunning) {
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(onClick = onPickDirectory) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = "选择文件夹",
                            tint = OinkTheme.colors.accent
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            HorizontalDivider(color = OinkTheme.colors.line.copy(alpha = 0.5f))

            AuthSection(
                anonymousEnabled = anonymousEnabled,
                username = username,
                password = password,
                isRunning = isRunning,
                ftpManager = ftpManager,
                textFieldShape = textFieldShape,
                textFieldColors = textFieldColors
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthSection(
    anonymousEnabled: Boolean,
    username: String,
    password: String,
    isRunning: Boolean,
    ftpManager: FtpServerManager,
    textFieldShape: RoundedCornerShape,
    textFieldColors: TextFieldColors
) {
    var authExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { authExpanded = !authExpanded }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (authExpanded)
                Icons.Default.KeyboardArrowUp
            else
                Icons.Default.KeyboardArrowDown,
            contentDescription = "展开/折叠",
            tint = OinkTheme.colors.text2,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        BasicText(
            text = stringResource(Res.string.ftp_auth_settings),
            modifier = Modifier.weight(1f),
            style = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.text2)
        )
    }

    AnimatedVisibility(
        visible = authExpanded,
        enter = expandVertically(),
        exit = shrinkVertically()
    ) {
        Column {
            BasicText(
                text = stringResource(Res.string.network_share_ftp_auth_hint),
                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = stringResource(Res.string.ftp_anonymous),
                    modifier = Modifier.weight(1f),
                    style = OinkTheme.textStyles.bodyLarge.copy(color = LocalContentColor.current)
                )
                PillSwitcher(
                    checked = anonymousEnabled,
                    onCheckedChange = ftpManager::setAnonymousEnabled,
                    enabled = !isRunning
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = username,
                onValueChange = ftpManager::setUsername,
                label = { BasicText(
                    text = stringResource(Res.string.ftp_username),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) },
                modifier = Modifier.fillMaxWidth(),
                shape = textFieldShape,
                colors = textFieldColors,
                enabled = !isRunning,
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = password,
                onValueChange = ftpManager::setPassword,
                label = { BasicText(
                    text = stringResource(Res.string.ftp_password),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) },
                modifier = Modifier.fillMaxWidth(),
                shape = textFieldShape,
                colors = textFieldColors,
                enabled = !isRunning,
                singleLine = true
            )
        }
    }
}
// endregion

// region Start/Stop
@Composable
private fun StartStopButton(isRunning: Boolean, onToggle: () -> Unit) {
    Button(
        onClick = onToggle,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = if (isRunning)
            ButtonDefaults.buttonColors(containerColor = OinkTheme.colors.danger)
        else
            ButtonDefaults.buttonColors()
    ) {
        BasicText(
            text = if (isRunning)
                stringResource(Res.string.ftp_stop)
            else
                stringResource(Res.string.ftp_start),
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        )
    }
}
// endregion

// region Error
@Composable
private fun ErrorMessageText(error: String) {
    BasicText(
        text = stringResource(Res.string.ftp_server_error, error),
        modifier = Modifier.padding(top = 8.dp),
        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.danger)
    )
}
// endregion

// region Battery optimization
@Composable
private fun BatteryOptimizationButton() {
    var batteryExempted by remember { mutableStateOf(isBatteryOptimizationExempted()) }
    if (!batteryExempted) {
        Button(
            onClick = {
                requestBatteryOptimizationExemption()
                batteryExempted = isBatteryOptimizationExempted()
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = OinkTheme.colors.well
            )
        ) {
            BasicText(
                text = stringResource(Res.string.ftp_request_battery_exemption),
                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
            )
        }
    }
}
// endregion

// region Connection info
private sealed interface SelfTestResult {
    data class Success(val count: Int) : SelfTestResult
    data class Failure(val message: String) : SelfTestResult
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConnectionInfoCard(
    ftpManager: FtpServerManager,
    port: Int,
    username: String,
    password: String,
    clipboardManager: ClipboardManager,
    scope: CoroutineScope,
    textFieldShape: RoundedCornerShape,
    textFieldColors: TextFieldColors
) {
    var isTestingSelf by remember { mutableStateOf(false) }
    var selfTestResult by remember { mutableStateOf<SelfTestResult?>(null) }

    val ftpUrl = ftpManager.getFtpUrl()

    HorizontalDivider(
        modifier = Modifier.padding(top = 20.dp),
        color = OinkTheme.colors.line.copy(alpha = 0.5f)
    )
    Spacer(modifier = Modifier.height(16.dp))

    BasicText(
        text = stringResource(Res.string.ftp_connection_info),
        style = OinkTheme.textStyles.h4.copy(color = LocalContentColor.current)
    )

    Spacer(modifier = Modifier.height(8.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = OinkTheme.colors.well.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = stringResource(Res.string.ftp_url),
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                )
                BasicText(
                    text = ftpUrl,
                    style = OinkTheme.textStyles.bodyLarge.copy(color = OinkTheme.colors.accent)
                )
            }
            IconButton(onClick = {
                clipboardManager.setText(AnnotatedString(ftpUrl))
            }) {
                Icon(
                    Icons.Default.ContentCopy,
                    contentDescription = "Copy"
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    Row(verticalAlignment = Alignment.CenterVertically) {
        Button(
            onClick = {
                isTestingSelf = true
                selfTestResult = null
                scope.launch {
                    val mount = FtpMountEntity(
                        displayName = "self-test",
                        host = "127.0.0.1",
                        port = port,
                        username = username,
                        password = password,
                        rootPath = "/",
                        protocol = "ftp"
                    )
                    selfTestResult = withContext(Dispatchers.IO) {
                        RemoteFileManager.listFiles(mount, "/")
                    }.fold(
                        onSuccess = { SelfTestResult.Success(it.size) },
                        onFailure = { SelfTestResult.Failure(it.message ?: "") }
                    )
                    isTestingSelf = false
                }
            },
            enabled = !isTestingSelf,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = OinkTheme.colors.well
            )
        ) {
            BasicText(
                text = if (isTestingSelf)
                    stringResource(Res.string.ftp_self_testing)
                else
                    stringResource(Res.string.ftp_self_test),
                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text)
            )
        }

        if (isTestingSelf) {
            Spacer(modifier = Modifier.width(12.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp
            )
        }
    }

    selfTestResult?.let { result ->
        Spacer(modifier = Modifier.height(8.dp))
        val (text, isError) = when (result) {
            is SelfTestResult.Success ->
                stringResource(Res.string.ftp_self_test_success, result.count) to false
            is SelfTestResult.Failure ->
                stringResource(Res.string.ftp_self_test_failed, result.message) to true
        }
        BasicText(
            text = text,
            style = OinkTheme.textStyles.caption.copy(color = if (isError) OinkTheme.colors.danger else OinkTheme.colors.accent)
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BasicText(
            text = stringResource(Res.string.ftp_scan_to_connect),
            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
        )
        Spacer(modifier = Modifier.height(8.dp))
        QrCode(
            content = ftpUrl,
            size = 180.dp
        )
    }

    Spacer(modifier = Modifier.height(16.dp))
}
// endregion

// region Connected clients
private fun LazyListScope.ConnectedClientsSection(clients: List<FtpClientInfo>) {
    item {
        BasicText(
            text = stringResource(Res.string.ftp_clients),
            style = OinkTheme.textStyles.h4.copy(color = LocalContentColor.current)
        )
        Spacer(modifier = Modifier.height(8.dp))
    }

    if (clients.isEmpty()) {
        item {
            BasicText(
                text = stringResource(Res.string.ftp_no_clients),
                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
            )
        }
    } else {
        items(clients, key = { it.address }) { client ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    BasicText(
                        text = client.address,
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                    BasicText(
                        text = client.username,
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                    )
                }
            }
        }
    }
}
// endregion
