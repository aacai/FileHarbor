package zhiqiu.app.fileharbor.ohos.filemanager

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tencent.kuikly.compose.foundation.background
import com.tencent.kuikly.compose.foundation.clickable
import com.tencent.kuikly.compose.foundation.layout.Box
import com.tencent.kuikly.compose.foundation.layout.Column
import com.tencent.kuikly.compose.foundation.layout.Row
import com.tencent.kuikly.compose.foundation.layout.Spacer
import com.tencent.kuikly.compose.foundation.layout.fillMaxSize
import com.tencent.kuikly.compose.foundation.layout.fillMaxWidth
import com.tencent.kuikly.compose.foundation.layout.height
import com.tencent.kuikly.compose.foundation.layout.padding
import com.tencent.kuikly.compose.foundation.layout.width
import com.tencent.kuikly.compose.foundation.lazy.LazyColumn
import com.tencent.kuikly.compose.foundation.lazy.items
import com.tencent.kuikly.compose.foundation.shape.RoundedCornerShape
import com.tencent.kuikly.compose.ui.Alignment
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.graphics.Color
import com.tencent.kuikly.compose.ui.text.font.FontWeight
import com.tencent.kuikly.compose.ui.text.style.TextOverflow
import com.tencent.kuikly.compose.ui.unit.dp
import com.tencent.kuikly.compose.ui.unit.sp
import com.tencent.kuikly.core.module.SharedPreferencesModule
import com.tencent.kuikly.core.nvi.serialization.json.JSONArray
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject
import zhiqiu.app.fileharbor.ohos.Text
import zhiqiu.app.fileharbor.ohos.TextField

internal data class RemoteMount(
    val id: String,
    val protocol: String,
    val host: String,
    val port: Int,
    val user: String,
    val password: String,
    val rootPath: String,
    val displayName: String,
) {
    /** 虚拟根路径，用于面板导航和持久化过滤。 */
    val basePath: String get() = "$protocol://$id/${rootPath.trim('/')}"
}

internal object RemoteMountStore {
    private const val KEY = "fileharbor.remote_mounts"

    fun load(prefs: SharedPreferencesModule?): List<RemoteMount> {
        val raw = prefs?.getString(KEY).orEmpty()
        if (raw.isBlank()) return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            RemoteMount(
                id = o.optString("id"),
                protocol = o.optString("protocol"),
                host = o.optString("host"),
                port = o.optInt("port"),
                user = o.optString("user"),
                password = o.optString("password"),
                rootPath = o.optString("rootPath"),
                displayName = o.optString("displayName"),
            )
        }
    }

    fun save(prefs: SharedPreferencesModule?, mounts: List<RemoteMount>) {
        val arr = JSONArray()
        mounts.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("protocol", m.protocol)
                put("host", m.host)
                put("port", m.port)
                put("user", m.user)
                put("password", m.password)
                put("rootPath", m.rootPath)
                put("displayName", m.displayName)
            })
        }
        prefs?.setString(KEY, arr.toString())
    }
}

/** 解析虚拟路径 "{protocol}://{id}/{remotePath}" 为挂载与远端路径。 */
internal fun resolveRemoteMount(path: String, mounts: List<RemoteMount>): Pair<RemoteMount, String>? {
    val schemeEnd = path.indexOf("://")
    if (schemeEnd < 0) return null
    val protocol = path.substring(0, schemeEnd)
    val rest = path.substring(schemeEnd + 3)
    val slash = rest.indexOf('/')
    val id = if (slash < 0) rest else rest.substring(0, slash)
    val remote = if (slash < 0) "" else rest.substring(slash + 1)
    val mount = mounts.firstOrNull { it.id == id && it.protocol == protocol } ?: return null
    return mount to remote
}

@Composable
internal fun RemoteMountsDialog(
    mounts: List<RemoteMount>,
    onOpen: (RemoteMount) -> Unit,
    onRemove: (RemoteMount) -> Unit,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = filePalette
    Box(
        Modifier.fillMaxSize().background(Color(0x66000000)).clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(20.dp).fillMaxWidth()
                .background(palette.card, RoundedCornerShape(14.dp)).padding(18.dp)
                .clickable(enabled = false) {},
        ) {
            Text("远程挂载", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            if (mounts.isEmpty()) {
                Text("暂无挂载，点击下方添加 FTP / WebDAV 服务", color = palette.text3, fontSize = 12.sp)
            }
            LazyColumn(Modifier.height(220.dp).fillMaxWidth()) {
                items(mounts, key = { it.id }) { mount ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clickable { onOpen(mount) }) {
                            Text(mount.displayName, color = palette.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${mount.protocol.uppercase()} · ${mount.host}:${mount.port}${mount.rootPath}",
                                color = palette.text3, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.background(palette.dangerSoft, RoundedCornerShape(6.dp))
                            .clickable { onRemove(mount) }.padding(horizontal = 8.dp, vertical = 5.dp)) {
                            Text("移除", color = palette.dangerText, fontSize = 11.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row {
                RemoteDialogButton("添加挂载", palette.accent, palette.onAccent) { onAdd() }
                Spacer(Modifier.width(8.dp))
                RemoteDialogButton("关闭", palette.well, palette.text) { onDismiss() }
            }
        }
    }
}

@Composable
internal fun AddRemoteMountDialog(
    onConfirm: (RemoteMount) -> Unit,
    onDismiss: () -> Unit,
) {
    var protocol by mutableStateOf("ftp")
    var host by mutableStateOf("")
    var port by mutableStateOf("21")
    var user by mutableStateOf("anonymous")
    var password by mutableStateOf("")
    var rootPath by mutableStateOf("/")
    var displayName by mutableStateOf("")
    val palette = filePalette
    Box(
        Modifier.fillMaxSize().background(Color(0x66000000)).clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(20.dp).fillMaxWidth()
                .background(palette.card, RoundedCornerShape(14.dp)).padding(18.dp)
                .clickable(enabled = false) {},
        ) {
            Text("添加远程挂载", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Row {
                listOf("ftp", "ftps", "webdav").forEach { p ->
                    Box(Modifier.weight(1f).padding(end = 4.dp)
                        .background(if (protocol == p) palette.accentSoft else palette.well, RoundedCornerShape(8.dp))
                        .clickable { protocol = p; port = if (protocol == "webdav") "80" else "21" }
                        .padding(vertical = 8.dp)) {
                        Text(p.uppercase(), color = if (protocol == p) palette.accentText else palette.text,
                            fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            TextField(host, { host = it }, singleLine = true, placeholder = { Text(if (protocol == "webdav") "服务地址(如 http://host/dav)" else "主机地址") })
            Spacer(Modifier.height(8.dp))
            if (protocol != "webdav") {
                TextField(port, { port = it }, singleLine = true, placeholder = { Text("端口") })
                Spacer(Modifier.height(8.dp))
            }
            TextField(user, { user = it }, singleLine = true, placeholder = { Text("用户名") })
            Spacer(Modifier.height(8.dp))
            TextField(password, { password = it }, singleLine = true, placeholder = { Text("密码") })
            Spacer(Modifier.height(8.dp))
            if (protocol != "webdav") {
                TextField(rootPath, { rootPath = it }, singleLine = true, placeholder = { Text("远端根路径") })
                Spacer(Modifier.height(8.dp))
            }
            TextField(displayName, { displayName = it }, singleLine = true, placeholder = { Text("显示名称(可选)") })
            Spacer(Modifier.height(12.dp))
            Row {
                RemoteDialogButton("保存并连接", palette.accent, palette.onAccent) {
                    val cleanHost = host.trim()
                    if (cleanHost.isBlank()) return@RemoteDialogButton
                    val label = displayName.trim().ifEmpty { cleanHost }
                    onConfirm(
                        RemoteMount(
                            id = kotlin.system.getTimeMillis().toString(),
                            protocol = protocol,
                            host = cleanHost,
                            port = port.toIntOrNull() ?: if (protocol == "webdav") 80 else 21,
                            user = user,
                            password = password,
                            rootPath = if (protocol == "webdav") "" else rootPath.ifEmpty { "/" },
                            displayName = label,
                        )
                    )
                }
                Spacer(Modifier.width(8.dp))
                RemoteDialogButton("取消", palette.well, palette.text) { onDismiss() }
            }
        }
    }
}

@Composable
private fun RemoteDialogButton(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(Modifier.background(bg, RoundedCornerShape(8.dp)).clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 9.dp)) {
        Text(label, color = fg, fontSize = 13.sp)
    }
}
