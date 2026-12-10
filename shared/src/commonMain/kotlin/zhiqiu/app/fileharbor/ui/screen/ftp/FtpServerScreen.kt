package zhiqiu.app.fileharbor.ui.screen.ftp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.QrCode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.cancel
import fileharbor.shared.generated.resources.confirm
import fileharbor.shared.generated.resources.copy
import fileharbor.shared.generated.resources.delete
import fileharbor.shared.generated.resources.editor_back
import fileharbor.shared.generated.resources.ftp_anonymous
import fileharbor.shared.generated.resources.ftp_auth_settings
import fileharbor.shared.generated.resources.ftp_clients
import fileharbor.shared.generated.resources.ftp_no_clients
import fileharbor.shared.generated.resources.ftp_password
import fileharbor.shared.generated.resources.ftp_port
import fileharbor.shared.generated.resources.ftp_request_battery_exemption
import fileharbor.shared.generated.resources.ftp_scan_to_connect
import fileharbor.shared.generated.resources.ftp_self_test
import fileharbor.shared.generated.resources.ftp_self_test_failed
import fileharbor.shared.generated.resources.ftp_self_test_success
import fileharbor.shared.generated.resources.ftp_self_testing
import fileharbor.shared.generated.resources.ftp_server_config
import fileharbor.shared.generated.resources.ftp_server_error
import fileharbor.shared.generated.resources.ftp_server_running
import fileharbor.shared.generated.resources.ftp_server_stopped
import fileharbor.shared.generated.resources.ftp_server_title
import fileharbor.shared.generated.resources.ftp_shared_dir
import fileharbor.shared.generated.resources.ftp_url
import fileharbor.shared.generated.resources.ftp_username
import fileharbor.shared.generated.resources.network_share_add_mount
import fileharbor.shared.generated.resources.network_share_always_on
import fileharbor.shared.generated.resources.network_share_auth_hint
import fileharbor.shared.generated.resources.network_share_auth_password
import fileharbor.shared.generated.resources.network_share_auth_username
import fileharbor.shared.generated.resources.network_share_delete_mount_confirm
import fileharbor.shared.generated.resources.network_share_edit_mount
import fileharbor.shared.generated.resources.network_share_ftp_auth_hint
import fileharbor.shared.generated.resources.network_share_hide_qr
import fileharbor.shared.generated.resources.network_share_mount_added
import fileharbor.shared.generated.resources.network_share_mount_removed
import fileharbor.shared.generated.resources.network_share_mount_updated
import fileharbor.shared.generated.resources.network_share_mounts_section
import fileharbor.shared.generated.resources.network_share_no_mounts
import fileharbor.shared.generated.resources.network_share_open_mount
import fileharbor.shared.generated.resources.network_share_open_mount_failed
import fileharbor.shared.generated.resources.network_share_read_only
import fileharbor.shared.generated.resources.network_share_service_error
import fileharbor.shared.generated.resources.network_share_share_with_lan
import fileharbor.shared.generated.resources.network_share_title
import fileharbor.shared.generated.resources.network_share_webdav_empty
import fileharbor.shared.generated.resources.network_share_webdav_hint
import fileharbor.shared.generated.resources.network_share_webdav_section
import fileharbor.shared.generated.resources.network_share_webdav_url
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.core.ftp.FtpClientInfo
import zhiqiu.app.fileharbor.core.ftp.FtpServerManager
import zhiqiu.app.fileharbor.core.ftp.isBatteryOptimizationExempted
import zhiqiu.app.fileharbor.core.ftp.requestBatteryOptimizationExemption
import zhiqiu.app.fileharbor.core.remote.RemoteFileManager
import zhiqiu.app.fileharbor.core.webdav.WebDavShareServer
import zhiqiu.app.fileharbor.data.FtpMountRepository
import zhiqiu.app.fileharbor.data.room.FtpMountEntity
import zhiqiu.app.fileharbor.getPlatform
import zhiqiu.app.fileharbor.ui.component.AppToast
import zhiqiu.app.fileharbor.ui.component.DirectoryPickerDialog
import zhiqiu.app.fileharbor.ui.component.MessageDialog
import zhiqiu.app.fileharbor.ui.component.QrCode
import zhiqiu.app.fileharbor.ui.m3.AppIcon
import zhiqiu.app.fileharbor.ui.m3.Button
import zhiqiu.app.fileharbor.ui.m3.ButtonDefaults
import zhiqiu.app.fileharbor.ui.m3.CircularProgressIndicator
import zhiqiu.app.fileharbor.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileharbor.ui.m3.HorizontalDivider
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.IconButton
import zhiqiu.app.fileharbor.ui.m3.OutlinedTextField
import zhiqiu.app.fileharbor.ui.m3.OutlinedTextFieldDefaults
import zhiqiu.app.fileharbor.ui.m3.Scaffold
import zhiqiu.app.fileharbor.ui.m3.TextButton
import zhiqiu.app.fileharbor.ui.m3.TextFieldColors
import zhiqiu.app.fileharbor.ui.m3.TopAppBar
import zhiqiu.app.fileharbor.ui.navigation.RemoteMountNavigationBus
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.switcher.PillSwitcher

private data class MountDialogState(val mount: FtpMountEntity?, val protocol: String = "ftp")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkShareScreenContent(
    onBack: () -> Unit,
    ftpManager: FtpServerManager,
    ftpMountRepository: FtpMountRepository? = null,
) {
    val repository = remember(ftpMountRepository) { ftpMountRepository ?: FtpMountRepository() }
    val mounts by repository.mounts.collectAsState()
    var tab by rememberSaveable { mutableStateOf(ShareTab.FTP) }
    val tabStates = rememberSaveableStateHolder()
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
    val isAndroid = remember { getPlatform().name.startsWith("Android") }
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var showDirectoryPicker by remember { mutableStateOf(false) }
    var mountDialog by remember { mutableStateOf<MountDialogState?>(null) }
    var mountToDelete by remember { mutableStateOf<FtpMountEntity?>(null) }

    val mountAddedMsg = stringResource(Res.string.network_share_mount_added)
    val mountUpdatedMsg = stringResource(Res.string.network_share_mount_updated)
    val mountRemovedMsg = stringResource(Res.string.network_share_mount_removed)
    val openFailedTemplate = stringResource(Res.string.network_share_open_mount_failed)

    val textFieldShape = RoundedCornerShape(6.dp)
    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = OinkTheme.colors.accent,
        unfocusedBorderColor = OinkTheme.colors.line,
        focusedContainerColor = OinkTheme.colors.surface,
        unfocusedContainerColor = Color.Transparent,
    )

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        BasicText(
                            stringResource(Res.string.network_share_title),
                            style = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.text, fontWeight = FontWeight.SemiBold),
                        )
                    },
                    navigationIcon = {
                        ShareIconAction(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(Res.string.editor_back), onBack)
                    },
                )
                HorizontalDivider(color = OinkTheme.colors.line)
            }
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding).imePadding(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 880.dp).fillMaxWidth().padding(horizontal = 16.dp)) {
                ShareTabs(selected = tab, onSelect = { tab = it })
                tabStates.SaveableStateProvider(tab.name) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        when (tab) {
                            ShareTab.FTP -> {
                                item { FtpStatusHeader(state) }
                                errorMessage?.let { error -> item { ErrorMessageText(error) } }
                                if (isRunning) {
                                    item { ConnectionInfoCard(ftpManager, port, username, password, clipboardManager, scope) }
                                }
                                item {
                                    ServerConfigCard(
                                        port, sharedDir, anonymousEnabled, username, password, isRunning, ftpManager,
                                        onPickDirectory = { showDirectoryPicker = true },
                                        textFieldShape = textFieldShape,
                                        textFieldColors = textFieldColors,
                                    )
                                }
                                if (isRunning) {
                                    ConnectedClientsSection(clients)
                                    if (isAndroid) item { BatteryOptimizationButton() }
                                }
                                if (isAndroid) item { ShareHint(stringResource(Res.string.network_share_always_on)) }
                            }

                            ShareTab.WEBDAV -> WebDavSharesSection(
                                mounts = mounts,
                                onAdd = { mountDialog = MountDialogState(null, protocol = "webdav") },
                                onUpdate = { mount -> scope.launch { runCatching { repository.update(mount) } } },
                                clipboard = clipboardManager,
                                textFieldShape = textFieldShape,
                                textFieldColors = textFieldColors,
                            )

                            ShareTab.MOUNTS -> NetworkMountsSection(
                                mounts = mounts,
                                onAdd = { mountDialog = MountDialogState(null) },
                                onEdit = { mountDialog = MountDialogState(it) },
                                onDelete = { mountToDelete = it },
                                onOpen = { mount ->
                                    scope.launch {
                                        runCatching {
                                            withContext(Dispatchers.IO) {
                                                RemoteFileManager.testConnection(mount).getOrThrow()
                                            }
                                        }.onSuccess {
                                            val path = "${mount.protocol}://${mount.id}/${mount.rootPath.trimStart('/')}"
                                            RemoteMountNavigationBus.requestOpen(path)
                                            onBack()
                                        }.onFailure { error ->
                                            AppToast.state.show(openFailedTemplate.format(error.message.orEmpty()))
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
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
            initialProtocol = mount?.protocol ?: dialogState.protocol,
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

private enum class ShareTab { FTP, WEBDAV, MOUNTS }

@Composable
private fun ShareTabs(selected: ShareTab, onSelect: (ShareTab) -> Unit) {
    val colors = OinkTheme.colors
    Column {
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            ShareTab.entries.forEach { tab ->
                val label = when (tab) {
                    ShareTab.FTP -> "FTP"
                    ShareTab.WEBDAV -> "WebDAV"
                    ShareTab.MOUNTS -> stringResource(Res.string.network_share_mounts_section)
                }
                val active = selected == tab
                Box(
                    modifier = Modifier.weight(1f)
                        .selectable(selected = active, role = Role.Tab, onClick = { onSelect(tab) })
                        .padding(top = 15.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        BasicText(
                            text = label,
                            style = OinkTheme.textStyles.label.copy(
                                color = if (active) colors.accentText else colors.text2,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(12.dp))
                        Box(Modifier.fillMaxWidth().height(2.dp).background(if (active) colors.accent else Color.Transparent))
                    }
                }
            }
        }
        HorizontalDivider(color = colors.line)
    }
}

@Composable
private fun ShareHeading(title: String, supportingText: String? = null) {
    val colors = OinkTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BasicText(title, style = OinkTheme.textStyles.label.copy(
            color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
        ))
        if (supportingText != null) {
            BasicText(supportingText, style = OinkTheme.textStyles.caption.copy(color = colors.text2))
        }
    }
}

@Composable
private fun FtpStatusHeader(state: FtpServerManager.ServerState) {
    val colors = OinkTheme.colors
    val label = when (state) {
        FtpServerManager.ServerState.RUNNING -> stringResource(Res.string.ftp_server_running)
        FtpServerManager.ServerState.ERROR -> stringResource(Res.string.network_share_service_error)
        else -> stringResource(Res.string.ftp_server_stopped)
    }
    val statusColor = when (state) {
        FtpServerManager.ServerState.RUNNING -> colors.successText
        FtpServerManager.ServerState.ERROR -> colors.dangerText
        else -> colors.text2
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) { ShareHeading(stringResource(Res.string.ftp_server_title)) }
        Canvas(Modifier.size(7.dp)) { drawCircle(statusColor) }
        BasicText(label, style = OinkTheme.textStyles.label.copy(color = statusColor), maxLines = 1)
    }
}

private fun LazyListScope.NetworkMountsSection(
    mounts: List<FtpMountEntity>,
    onAdd: () -> Unit,
    onEdit: (FtpMountEntity) -> Unit,
    onDelete: (FtpMountEntity) -> Unit,
    onOpen: (FtpMountEntity) -> Unit,
) {
    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.weight(1f)) {
                ShareHeading(stringResource(Res.string.network_share_mounts_section))
            }
            Button(onClick = onAdd, shape = RoundedCornerShape(7.dp)) {
                AppIcon(Icons.Outlined.Add, null, size = 17.dp)
                Spacer(Modifier.width(5.dp))
                BasicText(stringResource(Res.string.network_share_add_mount),
                    style = OinkTheme.textStyles.label.copy(color = LocalContentColor.current))
            }
        }
    }
    if (mounts.isEmpty()) {
        item { ShareHint(stringResource(Res.string.network_share_no_mounts)) }
    }
    items(mounts, key = { it.id }) { mount ->
        val colors = OinkTheme.colors
        Column {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.weight(1f)
                        .clickable(onClickLabel = stringResource(Res.string.network_share_open_mount), onClick = { onOpen(mount) })
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AppIcon(Icons.Outlined.FolderOpen, null, size = 21.dp, tint = colors.text2)
                    MountIdentity(mount)
                }
                ShareIconAction(Icons.Outlined.Edit, stringResource(Res.string.network_share_edit_mount)) { onEdit(mount) }
                ShareIconAction(Icons.Outlined.DeleteOutline, stringResource(Res.string.delete)) { onDelete(mount) }
            }
            HorizontalDivider(color = colors.line)
        }
    }
}

@Composable
private fun MountIdentity(mount: FtpMountEntity) {
    val colors = OinkTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        BasicText(
            mount.displayName,
            style = OinkTheme.textStyles.label.copy(color = colors.text, fontWeight = FontWeight.Medium),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        BasicText(
            "${mount.protocol.uppercase()} · ${mount.host}:${mount.port} · ${mount.rootPath}",
            style = OinkTheme.textStyles.caption.copy(color = colors.text2),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun LazyListScope.WebDavSharesSection(
    mounts: List<FtpMountEntity>,
    onAdd: () -> Unit,
    onUpdate: (FtpMountEntity) -> Unit,
    clipboard: ClipboardManager,
    textFieldShape: RoundedCornerShape,
    textFieldColors: TextFieldColors,
) {
    item {
        ShareHeading(
            title = stringResource(Res.string.network_share_webdav_section),
            supportingText = stringResource(Res.string.network_share_webdav_hint),
        )
    }
    val webDavMounts = mounts.filter { it.protocol.equals("webdav", true) || it.protocol.equals("webdavs", true) }
    if (webDavMounts.isEmpty()) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ShareHint(stringResource(Res.string.network_share_webdav_empty))
                Button(onClick = onAdd, shape = RoundedCornerShape(7.dp)) {
                    BasicText(stringResource(Res.string.network_share_add_mount),
                        style = OinkTheme.textStyles.label.copy(color = LocalContentColor.current))
                }
            }
        }
    }
    items(webDavMounts, key = { it.id }) { mount ->
        val colors = OinkTheme.colors
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HorizontalDivider(color = colors.line)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { MountIdentity(mount) }
                Column(horizontalAlignment = Alignment.End) {
                    BasicText(stringResource(Res.string.network_share_share_with_lan),
                        style = OinkTheme.textStyles.caption.copy(color = colors.text2))
                    PillSwitcher(checked = mount.shareWithLan,
                        onCheckedChange = { onUpdate(mount.copy(shareWithLan = it)) })
                }
            }
            if (mount.shareWithLan) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(stringResource(Res.string.network_share_read_only), modifier = Modifier.weight(1f),
                        style = OinkTheme.textStyles.body.copy(color = colors.text))
                    PillSwitcher(checked = mount.shareReadOnly,
                        onCheckedChange = { onUpdate(mount.copy(shareReadOnly = it)) })
                }
                ShareHint(stringResource(Res.string.network_share_auth_hint))
                ShareField(
                    mount.username, { onUpdate(mount.copy(username = it)) },
                    stringResource(Res.string.network_share_auth_username), textFieldShape, textFieldColors,
                )
                ShareField(
                    mount.password, { onUpdate(mount.copy(password = it)) },
                    stringResource(Res.string.network_share_auth_password), textFieldShape, textFieldColors,
                    obscure = true,
                )
                ShareAddress(
                    label = stringResource(Res.string.network_share_webdav_url),
                    url = WebDavShareServer.shareUrl(mount.id),
                    clipboard = clipboard,
                )
            }
        }
    }
}

@Composable
private fun ShareField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    shape: RoundedCornerShape,
    colors: TextFieldColors,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
    obscure: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        BasicText(label, style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2))
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            shape = shape,
            colors = colors,
            enabled = enabled,
            keyboardOptions = keyboardOptions,
            visualTransformation = if (obscure) PasswordVisualTransformation() else VisualTransformation.None,
            singleLine = true,
        )
    }
}

@Composable
private fun ShareIconAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, shape = RoundedCornerShape(6.dp)) {
        AppIcon(icon, label, tint = OinkTheme.colors.text2, size = 18.dp)
    }
}

@Composable
private fun ShareHint(text: String) {
    BasicText(text, style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2))
}

@Composable
private fun ShareAddress(label: String, url: String, clipboard: ClipboardManager) {
    val colors = OinkTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().background(colors.fill).padding(start = 12.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            ShareHint(label)
            SelectionContainer {
                BasicText(url, style = OinkTheme.textStyles.body.copy(color = colors.accentText, fontFamily = FontFamily.Monospace))
            }
        }
        ShareIconAction(Icons.Outlined.ContentCopy, stringResource(Res.string.copy)) {
            clipboard.setText(AnnotatedString(url))
        }
    }
}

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
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HorizontalDivider(color = OinkTheme.colors.line)
        ShareHeading(stringResource(Res.string.ftp_server_config))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val directory: @Composable (Modifier) -> Unit = { modifier ->
                Row(modifier, verticalAlignment = Alignment.Bottom) {
                    ShareField(
                        sharedDir, ftpManager::setSharedDir, stringResource(Res.string.ftp_shared_dir),
                        textFieldShape, textFieldColors, Modifier.weight(1f), enabled = !isRunning,
                    )
                    if (!isRunning) ShareIconAction(
                        Icons.Outlined.FolderOpen, stringResource(Res.string.ftp_shared_dir), onPickDirectory,
                    )
                }
            }
            val portInput: @Composable (Modifier) -> Unit = { modifier ->
                ShareField(
                    port.toString(), { it.toIntOrNull()?.let(ftpManager::setPort) },
                    stringResource(Res.string.ftp_port), textFieldShape, textFieldColors, modifier,
                    enabled = !isRunning, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
            if (maxWidth >= 500.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    directory(Modifier.weight(1f))
                    portInput(Modifier.width(112.dp))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    directory(Modifier.fillMaxWidth())
                    portInput(Modifier.fillMaxWidth())
                }
            }
        }
        AuthSection(anonymousEnabled, username, password, isRunning, ftpManager, textFieldShape, textFieldColors)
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
    var authExpanded by rememberSaveable { mutableStateOf(false) }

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

            ShareField(
                username, ftpManager::setUsername, stringResource(Res.string.ftp_username),
                textFieldShape, textFieldColors, enabled = !isRunning,
            )
            Spacer(Modifier.height(12.dp))
            ShareField(
                password, ftpManager::setPassword, stringResource(Res.string.ftp_password),
                textFieldShape, textFieldColors, enabled = !isRunning, obscure = true,
            )
        }
    }
}
// endregion

// region Error
@Composable
private fun ErrorMessageText(error: String) {
    BasicText(
        text = stringResource(Res.string.ftp_server_error, error),
        style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.dangerText)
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
            shape = RoundedCornerShape(7.dp),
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
) {
    var isTestingSelf by remember { mutableStateOf(false) }
    var selfTestResult by remember { mutableStateOf<SelfTestResult?>(null) }
    var showQr by rememberSaveable { mutableStateOf(false) }
    val ftpUrl = ftpManager.getFtpUrl()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ShareAddress(stringResource(Res.string.ftp_url), ftpUrl, clipboardManager)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton(onClick = { showQr = !showQr }) {
                AppIcon(Icons.Outlined.QrCode, null, tint = OinkTheme.colors.text2, size = 18.dp)
                Spacer(Modifier.width(6.dp))
                BasicText(stringResource(if (showQr) Res.string.network_share_hide_qr else Res.string.ftp_scan_to_connect),
                    style = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.text))
            }
            TextButton(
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

        if (showQr) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                QrCode(content = ftpUrl, size = 156.dp)
            }
        }
    }
}
// endregion

// region Connected clients
private fun LazyListScope.ConnectedClientsSection(clients: List<FtpClientInfo>) {
    item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            HorizontalDivider(color = OinkTheme.colors.line)
            ShareHeading(stringResource(Res.string.ftp_clients))
            if (clients.isEmpty()) ShareHint(stringResource(Res.string.ftp_no_clients))
        }
    }
    items(clients) { client ->
        val colors = OinkTheme.colors
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            AppIcon(Icons.Outlined.Computer, null, tint = colors.text2, size = 18.dp)
            BasicText(client.address, modifier = Modifier.weight(1f), style = OinkTheme.textStyles.body.copy(color = colors.text))
            ShareHint(client.username)
        }
    }
}
