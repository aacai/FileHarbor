package zhiqiu.app.fileobservers.ui.screen.ftp
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.confirm
import fileobserverskm.shared.generated.resources.mount_dialog_add_title
import fileobserverskm.shared.generated.resources.mount_dialog_display_name
import fileobserverskm.shared.generated.resources.mount_dialog_edit_title
import fileobserverskm.shared.generated.resources.mount_dialog_host
import fileobserverskm.shared.generated.resources.mount_dialog_host_webdav
import fileobserverskm.shared.generated.resources.mount_dialog_password_optional
import fileobserverskm.shared.generated.resources.mount_dialog_port
import fileobserverskm.shared.generated.resources.mount_dialog_protocol
import fileobserverskm.shared.generated.resources.mount_dialog_root_path
import fileobserverskm.shared.generated.resources.mount_dialog_test
import fileobserverskm.shared.generated.resources.mount_dialog_test_failed
import fileobserverskm.shared.generated.resources.mount_dialog_test_success
import fileobserverskm.shared.generated.resources.mount_dialog_testing
import fileobserverskm.shared.generated.resources.mount_dialog_username_optional
import org.jetbrains.compose.resources.stringResource
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import zhiqiu.app.fileobservers.ui.m3.CircularProgressIndicator
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.basic.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.remote.RemoteFileManager
import zhiqiu.app.fileobservers.data.room.FtpMountEntity
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.DialogOutlinedInputField
import zhiqiu.app.fileobservers.ui.component.DialogTextButton
import zhiqiu.app.fileobservers.ui.component.DialogTitle

@Composable
fun AddFtpMountDialog(
    initialId: Long = 0,
    initialDisplayName: String = "",
    initialHost: String = "",
    initialPort: Int = 21,
    initialUsername: String = "",
    initialPassword: String = "",
    initialPath: String = "",
    initialProtocol: String = "ftp",
    initialShareWithLan: Boolean = false,
    initialShareReadOnly: Boolean = true,
    onConfirm: (FtpMountEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var displayName by remember { mutableStateOf(initialDisplayName) }
    var host by remember { mutableStateOf(initialHost) }
    var port by remember { mutableStateOf(initialPort.toString()) }
    var username by remember { mutableStateOf(initialUsername) }
    var password by remember { mutableStateOf(initialPassword) }
    var rootPath by remember { mutableStateOf(initialPath) }
    val protocols = listOf("FTP", "SFTP", "WebDAV", "WebDAVs")
    val protocolValues = listOf("ftp", "sftp", "webdav", "webdavs")
    var protocolIndex by remember {
        mutableIntStateOf(protocolValues.indexOf(initialProtocol).takeIf { it >= 0 } ?: 0)
    }
    val isWebDav = protocolValues[protocolIndex].startsWith("webdav")
    val defaultPort = when (protocolIndex) {
        1 -> 22
        2 -> 80
        3 -> 443
        else -> 21
    }

    var isTesting by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var testFailed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val testSuccessMsg = stringResource(Res.string.mount_dialog_test_success)
    val testFailedTemplate = stringResource(Res.string.mount_dialog_test_failed)

    AppDialog(
        onDismiss = onDismiss,
        title = {
            DialogTitle(
                stringResource(
                    if (initialId == 0L)
                        Res.string.mount_dialog_add_title
                    else
                        Res.string.mount_dialog_edit_title
                )
            )
        },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
            DialogTextButton(
                label = stringResource(Res.string.confirm),
                onClick = {
                    val finalName = displayName.ifBlank { if (isWebDav) host else "${host}:${port}" }
                    val finalPort = port.toIntOrNull() ?: defaultPort
                    val finalRoot = rootPath.ifBlank { "/" }
                    onConfirm(
                        FtpMountEntity(
                            id = initialId,
                            displayName = finalName,
                            host = host,
                            port = finalPort,
                            username = username,
                            password = password,
                            rootPath = finalRoot,
                            protocol = protocolValues[protocolIndex],
                            shareWithLan = initialShareWithLan,
                            shareReadOnly = initialShareReadOnly
                        )
                    )
                },
                enabled = host.isNotBlank() && !isTesting
            )
        }
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            DialogOutlinedInputField(
                value = displayName,
                onValueChange = { displayName = it },
                label = stringResource(Res.string.mount_dialog_display_name)
            )

            Spacer(modifier = Modifier.height(8.dp))

            BasicText(
                text = stringResource(Res.string.mount_dialog_protocol),
                modifier = Modifier.padding(bottom = 4.dp),
                style = OinkTheme.textStyles.caption.copy(color = LocalContentColor.current)
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                protocols.forEachIndexed { index, name ->
                    Surface(
                        onClick = {
                            protocolIndex = index
                            port = when (index) {
                                1 -> "22"
                                2 -> "80"
                                3 -> "443"
                                else -> "21"
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = if (index < protocols.lastIndex) 4.dp else 0.dp),
                        shape = MaterialTheme.shapes.small,
                        color = if (protocolIndex == index)
                            OinkTheme.colors.accent
                        else
                            OinkTheme.colors.well
                    ) {
                        BasicText(
                            text = name,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            style = OinkTheme.textStyles.body.copy(color = if (protocolIndex == index)
                                OinkTheme.colors.onAccent
                            else
                                OinkTheme.colors.text2)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            DialogOutlinedInputField(
                value = host,
                onValueChange = { host = it },
                label = stringResource(
                    if (isWebDav)
                        Res.string.mount_dialog_host_webdav
                    else
                        Res.string.mount_dialog_host
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            DialogOutlinedInputField(
                value = port,
                onValueChange = { port = it.filter { c -> c.isDigit() } },
                label = stringResource(Res.string.mount_dialog_port)
            )

            Spacer(modifier = Modifier.height(8.dp))

            DialogOutlinedInputField(
                value = username,
                onValueChange = { username = it },
                label = stringResource(Res.string.mount_dialog_username_optional)
            )

            Spacer(modifier = Modifier.height(8.dp))

            DialogOutlinedInputField(
                value = password,
                onValueChange = { password = it },
                label = stringResource(Res.string.mount_dialog_password_optional)
            )

            Spacer(modifier = Modifier.height(8.dp))

            DialogOutlinedInputField(
                value = rootPath,
                onValueChange = { rootPath = it },
                label = stringResource(Res.string.mount_dialog_root_path)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = {
                        if (host.isBlank()) return@Surface
                        isTesting = true
                        testResult = null
                        testFailed = false
                        scope.launch {
                            runCatching {
                                val finalPort = port.toIntOrNull() ?: defaultPort
                                val finalRoot = rootPath.ifBlank { "/" }
                                val mount = FtpMountEntity(
                                    displayName = "test",
                                    host = host,
                                    port = finalPort,
                                    username = username,
                                    password = password,
                                    rootPath = finalRoot,
                                    protocol = protocolValues[protocolIndex]
                                )
                                val result = withContext(Dispatchers.IO) {
                                    RemoteFileManager.testConnection(mount)
                                }
                                testFailed = result.isFailure
                                testResult = result.fold(
                                    onSuccess = { testSuccessMsg },
                                    onFailure = { e ->
                                        testFailedTemplate.format(e.message.orEmpty())
                                    },
                                )
                            }.onFailure { e ->
                                testFailed = true
                                testResult = testFailedTemplate.format(e.message.orEmpty())
                            }
                            isTesting = false
                        }
                    },
                    enabled = !isTesting && host.isNotBlank(),
                    shape = MaterialTheme.shapes.small,
                    color = OinkTheme.colors.well
                ) {
                    BasicText(
                        text = stringResource(
                            if (isTesting)
                                Res.string.mount_dialog_testing
                            else
                                Res.string.mount_dialog_test
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text)
                    )
                }

                if (isTesting) {
                    Spacer(modifier = Modifier.width(8.dp))
                    CircularProgressIndicator(modifier = Modifier.height(16.dp).width(16.dp), strokeWidth = 2.dp)
                }
            }

            testResult?.let { result ->
                Spacer(modifier = Modifier.height(8.dp))
                val isError = testFailed
                BasicText(
                    text = result,
                    style = OinkTheme.textStyles.caption.copy(color = if (isError) OinkTheme.colors.danger else OinkTheme.colors.accent)
                )
            }
        }
    }
}
