package zhiqiu.app.fileobservers.ui.screen.ftp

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
import zhiqiu.app.fileobservers.ui.m3.Surface
import zhiqiu.app.fileobservers.ui.m3.Text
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
import zhiqiu.app.fileobservers.core.ftp.FtpClientManager
import zhiqiu.app.fileobservers.data.room.FtpMountEntity
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.DialogOutlinedInputField
import zhiqiu.app.fileobservers.ui.component.DialogTextButton
import zhiqiu.app.fileobservers.ui.component.DialogTitle

@Composable
fun AddFtpMountDialog(
    initialHost: String = "",
    initialPort: Int = 21,
    initialUsername: String = "",
    initialPassword: String = "",
    initialPath: String = "",
    onConfirm: (FtpMountEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var displayName by remember { mutableStateOf("") }
    var host by remember { mutableStateOf(initialHost) }
    var port by remember { mutableStateOf(initialPort.toString()) }
    var username by remember { mutableStateOf(initialUsername) }
    var password by remember { mutableStateOf(initialPassword) }
    var rootPath by remember { mutableStateOf(initialPath) }
    var protocolIndex by remember { mutableIntStateOf(0) }

    var isTesting by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val protocols = listOf("FTP", "SFTP")
    val protocolValues = listOf("ftp", "sftp")

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle("添加 FTP 挂载") },
        buttons = {
            DialogTextButton(label = "取消", onClick = onDismiss)
            DialogTextButton(
                label = "确定",
                onClick = {
                    val finalName = displayName.ifBlank { "${host}:${port}" }
                    val finalPort = port.toIntOrNull() ?: if (protocolIndex == 1) 22 else 21
                    val finalRoot = rootPath.ifBlank { "/" }
                    onConfirm(
                        FtpMountEntity(
                            displayName = finalName,
                            host = host,
                            port = finalPort,
                            username = username,
                            password = password,
                            rootPath = finalRoot,
                            protocol = protocolValues[protocolIndex]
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
                label = "显示名称（可选）"
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "协议",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                protocols.forEachIndexed { index, name ->
                    Surface(
                        onClick = {
                            protocolIndex = index
                            if (index == 1 && port == "21") port = "22"
                            if (index == 0 && port == "22") port = "21"
                        },
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = if (index == 0) 4.dp else 0.dp),
                        shape = MaterialTheme.shapes.small,
                        color = if (protocolIndex == index)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (protocolIndex == index)
                                MaterialTheme.colorScheme.onPrimary
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            DialogOutlinedInputField(
                value = host,
                onValueChange = { host = it },
                label = "主机地址 *"
            )

            Spacer(modifier = Modifier.height(8.dp))

            DialogOutlinedInputField(
                value = port,
                onValueChange = { port = it.filter { c -> c.isDigit() } },
                label = "端口"
            )

            Spacer(modifier = Modifier.height(8.dp))

            DialogOutlinedInputField(
                value = username,
                onValueChange = { username = it },
                label = "用户名（可选）"
            )

            Spacer(modifier = Modifier.height(8.dp))

            DialogOutlinedInputField(
                value = password,
                onValueChange = { password = it },
                label = "密码（可选）"
            )

            Spacer(modifier = Modifier.height(8.dp))

            DialogOutlinedInputField(
                value = rootPath,
                onValueChange = { rootPath = it },
                label = "根路径（默认 /）"
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = {
                        if (host.isBlank()) return@Surface
                        isTesting = true
                        testResult = null
                        scope.launch {
                            val finalPort = port.toIntOrNull() ?: if (protocolIndex == 1) 22 else 21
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
                                FtpClientManager.listFiles(mount, finalRoot)
                            }
                            testResult = result.fold(
                                onSuccess = { files -> "连接成功！共 ${files.size} 个文件/目录" },
                                onFailure = { e -> "连接失败：${e.message}" }
                            )
                            isTesting = false
                        }
                    },
                    enabled = !isTesting && host.isNotBlank(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = if (isTesting) "测试中..." else "测试连接",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                if (isTesting) {
                    Spacer(modifier = Modifier.width(8.dp))
                    CircularProgressIndicator(modifier = Modifier.height(16.dp).width(16.dp), strokeWidth = 2.dp)
                }
            }

            testResult?.let { result ->
                Spacer(modifier = Modifier.height(8.dp))
                val isError = result.startsWith("连接失败")
                Text(
                    text = result,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
