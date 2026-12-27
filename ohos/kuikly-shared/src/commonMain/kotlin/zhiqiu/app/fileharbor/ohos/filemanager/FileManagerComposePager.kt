package zhiqiu.app.fileharbor.ohos.filemanager

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tencent.kuikly.compose.ComposeContainer
import com.tencent.kuikly.compose.foundation.background
import com.tencent.kuikly.compose.foundation.clickable
import com.tencent.kuikly.compose.foundation.layout.Arrangement
import com.tencent.kuikly.compose.foundation.layout.Box
import com.tencent.kuikly.compose.foundation.layout.Column
import com.tencent.kuikly.compose.foundation.layout.Row
import com.tencent.kuikly.compose.foundation.layout.Spacer
import com.tencent.kuikly.compose.foundation.layout.fillMaxSize
import com.tencent.kuikly.compose.foundation.layout.fillMaxWidth
import com.tencent.kuikly.compose.foundation.layout.height
import com.tencent.kuikly.compose.foundation.layout.padding
import com.tencent.kuikly.compose.foundation.layout.size
import com.tencent.kuikly.compose.foundation.layout.width
import com.tencent.kuikly.compose.foundation.lazy.LazyColumn
import com.tencent.kuikly.compose.foundation.lazy.items
import com.tencent.kuikly.compose.foundation.shape.RoundedCornerShape
import com.tencent.kuikly.compose.material3.Text
import com.tencent.kuikly.compose.setContent
import com.tencent.kuikly.compose.ui.Alignment
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.graphics.Color
import com.tencent.kuikly.compose.ui.text.font.FontWeight
import com.tencent.kuikly.compose.ui.text.style.TextOverflow
import com.tencent.kuikly.compose.ui.unit.dp
import com.tencent.kuikly.compose.ui.unit.sp
import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuikly.core.module.RouterModule
import com.tencent.kuikly.core.nvi.serialization.json.JSONArray
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject

/** 文件列表项（由 ArkTS 侧 listDirectory 返回）。 */
data class FileEntry(
    val name: String,
    val path: String,
    val isDir: Boolean,
    val size: Long,
    val modified: Long,
)

@Page("fileharbor_filemanager", supportInLocal = true)
class FileManagerComposePager : ComposeContainer() {

    private val entries = mutableStateListOf<FileEntry>()
    private var currentPath by mutableStateOf("")
    private var statusText by mutableStateOf("正在加载…")
    private var loading by mutableStateOf(true)
    private var showActionDialog by mutableStateOf(false)
    private var selectedEntry by mutableStateOf<FileEntry?>(null)
    private var renameText by mutableStateOf("")
    private var newDirText by mutableStateOf("")
    private var showNewDirDialog by mutableStateOf(false)
    private var dialogMessage by mutableStateOf("")
    private var roots by mutableStateOf<List<Pair<String, String>>>(emptyList())

    private fun module(): FileManagerNativeModule? =
        runCatching { acquireModule<FileManagerNativeModule>(FileManagerNativeModule.MODULE_NAME) }.getOrNull()

    private var initialized by mutableStateOf(false)

    override fun willInit() {
        super.willInit()
        setContent {
            androidx.compose.runtime.LaunchedEffect(initialized) {
                if (!initialized) {
                    // 等待原生 Module 注册完成（willInit 阶段可能尚未就绪）
                    var retry = 0
                    while (module() == null && retry < 40) {
                        kotlinx.coroutines.delay(50)
                        retry++
                    }
                    java.io.File.setModuleProvider { module() }
                    initialized = true
                    loadRoots()
                }
            }
            FileManagerScreen()
        }
    }

    private fun loadRoots() {
        val m = module()
        if (m == null) {
            statusText = "文件模块未就绪"
            loading = false
            return
        }
        m.getRoots { raw ->
            val obj = raw
            val arr = obj?.optJSONArray("roots")
            val list = mutableListOf<Pair<String, String>>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    list.add(item.optString("label") to item.optString("path"))
                }
            }
            roots = list
            val first = list.firstOrNull()?.second ?: ""
            if (first.isNotEmpty()) {
                navigateTo(first)
            } else {
                statusText = "未找到可访问目录"
                loading = false
            }
        }
    }

    private fun navigateTo(path: String) {
        val m = module() ?: return
        loading = true
        statusText = "正在读取 $path"
        m.listDirectory(path) { raw ->
            val obj = raw
            val ok = obj?.optBoolean("ok") ?: false
            val arr: JSONArray? = obj?.optJSONArray("items")
            val result = mutableListOf<FileEntry>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    result.add(
                        FileEntry(
                            name = item.optString("name"),
                            path = item.optString("path"),
                            isDir = item.optBoolean("isDir"),
                            size = item.optLong("size"),
                            modified = item.optLong("modified"),
                        )
                    )
                }
            }
            entries.clear()
            if (ok) {
                currentPath = path
                entries.addAll(result.sortedWith(compareBy<FileEntry> { !it.isDir }.thenBy { it.name.lowercase() }))
                statusText = "${entries.size} 项"
            } else {
                statusText = obj?.optString("message") ?: "读取失败"
            }
            loading = false
        }
    }

    private fun goUp() {
        if (currentPath.isEmpty()) return
        val normalized = currentPath.trimEnd('/')
        val idx = normalized.lastIndexOf('/')
        val parent = if (idx <= 0) "" else normalized.substring(0, idx)
        if (parent.isEmpty()) {
            loadRoots()
        } else {
            navigateTo(parent)
        }
    }

    private fun pickDirectory() {
        module()?.pickDirectory { raw ->
            val path = raw?.optString("path").orEmpty()
            if (path.isNotEmpty()) navigateTo(path)
        }
    }

    private fun confirmDelete() {
        val entry = selectedEntry ?: return
        module()?.delete(entry.path) { raw ->
            val obj = raw
            dialogMessage = if (obj?.optBoolean("ok") == true) {
                "已删除 ${entry.name}"
            } else {
                obj?.optString("message") ?: "删除失败"
            }
            showActionDialog = false
            navigateTo(currentPath)
        }
    }

    private fun confirmRename() {
        val entry = selectedEntry ?: return
        val name = renameText.trim()
        if (name.isEmpty()) return
        module()?.rename(entry.path, name) { raw ->
            val obj = raw
            dialogMessage = if (obj?.optBoolean("ok") == true) {
                "已重命名为 $name"
            } else {
                obj?.optString("message") ?: "重命名失败"
            }
            showActionDialog = false
            navigateTo(currentPath)
        }
    }

    private fun confirmCreateDir() {
        val name = newDirText.trim()
        if (name.isEmpty()) return
        module()?.createDirectory(currentPath, name) { raw ->
            val obj = raw
            dialogMessage = if (obj?.optBoolean("ok") == true) {
                "已创建目录 $name"
            } else {
                obj?.optString("message") ?: "创建失败"
            }
            showNewDirDialog = false
            navigateTo(currentPath)
        }
    }

    private fun openEntry(entry: FileEntry) {
        if (entry.isDir) {
            navigateTo(entry.path)
        } else {
            module()?.readText(entry.path) { raw ->
                val obj = raw
                if (obj?.optBoolean("ok") == true) {
                    dialogMessage = obj.optString("text")
                    showActionDialog = false
                } else {
                    statusText = obj?.optString("message") ?: "无法读取 ${entry.name}"
                }
            }
        }
    }

    @Composable
    private fun FileManagerScreen() {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(FileHarborColors.Bg),
        ) {
            TopBar()
            PathBar()
            Spacer(Modifier.height(6.dp))
            if (dialogMessage.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FileHarborColors.InfoSoft)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        dialogMessage,
                        color = FileHarborColors.InfoText,
                        fontSize = 12.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { dialogMessage = "" },
                    )
                }
            }
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    if (roots.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                roots.forEach { (label, path) ->
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                if (currentPath.startsWith(path)) FileHarborColors.AccentSoft
                                                else FileHarborColors.Surface,
                                                RoundedCornerShape(8.dp),
                                            )
                                            .clickable { navigateTo(path) }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Text(label, color = FileHarborColors.Text1, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                    if (currentPath.isNotEmpty()) {
                        item {
                            FileRow(
                                entry = FileEntry(".. 返回上级", "", true, 0, 0),
                                onClick = { goUp() },
                                onLongClick = {},
                            )
                        }
                    }
                    items(entries, key = { it.path }) { entry ->
                        FileRow(
                            entry = entry,
                            onClick = { openEntry(entry) },
                            onLongClick = {
                                selectedEntry = entry
                                renameText = entry.name
                                showActionDialog = true
                            },
                        )
                    }
                    item {
                        Text(
                            if (loading) statusText else "$statusText · ${currentPath}",
                            color = FileHarborColors.Text3,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                }
            }
            BottomBar()
        }
        if (showActionDialog) {
            ActionDialog()
        }
        if (showNewDirDialog) {
            NewDirDialog()
        }
    }

    @Composable
    private fun TopBar() {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(FileHarborColors.Surface)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "FileHarbor",
                color = FileHarborColors.Text1,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .background(FileHarborColors.AccentSoft, RoundedCornerShape(8.dp))
                    .clickable { showNewDirDialog = true; newDirText = "" }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text("新建目录", color = FileHarborColors.Accent, fontSize = 13.sp)
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .background(FileHarborColors.Well, RoundedCornerShape(8.dp))
                    .clickable { pickDirectory() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text("打开", color = FileHarborColors.Text1, fontSize = 13.sp)
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .background(FileHarborColors.Well, RoundedCornerShape(8.dp))
                    .clickable { navigateTo(currentPath) }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text("刷新", color = FileHarborColors.Text1, fontSize = 13.sp)
            }
        }
    }

    @Composable
    private fun PathBar() {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(FileHarborColors.Surface)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                currentPath.ifEmpty { "/" },
                color = FileHarborColors.Text2,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    @Composable
    private fun FileRow(
        entry: FileEntry,
        onClick: () -> Unit,
        onLongClick: () -> Unit,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(FileHarborColors.Surface)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        if (entry.isDir) FileHarborColors.AccentSoft else FileHarborColors.Well,
                        RoundedCornerShape(8.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (entry.isDir) "▣" else fileGlyph(entry.name),
                    color = if (entry.isDir) FileHarborColors.Accent else FileHarborColors.Text2,
                    fontSize = 16.sp,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    entry.name,
                    color = FileHarborColors.Text1,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (entry.isDir) "文件夹" else formatSize(entry.size),
                    color = FileHarborColors.Text3,
                    fontSize = 11.sp,
                )
            }
            if (entry.path.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .background(FileHarborColors.Well, RoundedCornerShape(6.dp))
                        .clickable(onClick = onLongClick)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text("操作", color = FileHarborColors.Text2, fontSize = 11.sp)
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(FileHarborColors.Divider),
        )
    }

    @Composable
    private fun BottomBar() {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(FileHarborColors.Surface)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .background(FileHarborColors.Well, RoundedCornerShape(8.dp))
                    .clickable { loadRoots() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text("根目录", color = FileHarborColors.Text1, fontSize = 13.sp)
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .background(FileHarborColors.AccentSoft, RoundedCornerShape(8.dp))
                    .clickable {
                        acquireModule<RouterModule>(RouterModule.MODULE_NAME)
                            .openPage("fileharbor_download")
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text("下载", color = FileHarborColors.Accent, fontSize = 13.sp)
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .background(FileHarborColors.Accent, RoundedCornerShape(8.dp))
                    .clickable {
                        acquireModule<RouterModule>(RouterModule.MODULE_NAME)
                            .openPage("fileharbor_signature_manager")
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text("签名管理", color = FileHarborColors.OnAccent, fontSize = 13.sp)
            }
        }
    }

    @Composable
    private fun ActionDialog() {
        val entry = selectedEntry ?: return
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x66000000))
                .clickable { showActionDialog = false },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
                    .background(FileHarborColors.Surface, RoundedCornerShape(14.dp))
                    .padding(20.dp)
                    .clickable(enabled = false) {},
            ) {
                Text(entry.name, color = FileHarborColors.Text1, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                if (!entry.isDir) {
                    Text("重命名", color = FileHarborColors.Text2, fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    com.tencent.kuikly.compose.material3.TextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        singleLine = true,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row {
                        DialogButton("确定重命名", FileHarborColors.Accent, FileHarborColors.OnAccent) { confirmRename() }
                        Spacer(Modifier.width(8.dp))
                        DialogButton("读取文本", FileHarborColors.Well, FileHarborColors.Text1) {
                            showActionDialog = false
                            openEntry(entry)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                DialogButton("删除", FileHarborColors.DangerSoft, FileHarborColors.Danger) { confirmDelete() }
                Spacer(Modifier.height(8.dp))
                DialogButton("取消", FileHarborColors.Well, FileHarborColors.Text1) { showActionDialog = false }
            }
        }
    }

    @Composable
    private fun NewDirDialog() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x66000000))
                .clickable { showNewDirDialog = false },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
                    .background(FileHarborColors.Surface, RoundedCornerShape(14.dp))
                    .padding(20.dp)
                    .clickable(enabled = false) {},
            ) {
                Text("新建目录", color = FileHarborColors.Text1, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                com.tencent.kuikly.compose.material3.TextField(
                    value = newDirText,
                    onValueChange = { newDirText = it },
                    singleLine = true,
                    placeholder = { Text("目录名") },
                )
                Spacer(Modifier.height(12.dp))
                Row {
                    DialogButton("创建", FileHarborColors.Accent, FileHarborColors.OnAccent) { confirmCreateDir() }
                    Spacer(Modifier.width(8.dp))
                    DialogButton("取消", FileHarborColors.Well, FileHarborColors.Text1) { showNewDirDialog = false }
                }
            }
        }
    }

    @Composable
    private fun DialogButton(
        label: String,
        bg: Color,
        fg: Color,
        onClick: () -> Unit,
    ) {
        Box(
            modifier = Modifier
                .background(bg, RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 9.dp),
        ) {
            Text(label, color = fg, fontSize = 13.sp)
        }
    }

    private fun fileGlyph(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "txt", "md", "json", "xml", "yaml", "yml", "log", "ini", "cfg" -> "▤"
            "jpg", "jpeg", "png", "gif", "webp", "bmp", "svg" -> "▧"
            "zip", "rar", "7z", "tar", "gz" -> "▦"
            "apk", "exe", "so", "bin" -> "◆"
            "pdf" -> "▮"
            else -> "▤"
        }
    }

    private fun formatSize(size: Long): String = when {
        size < 1024 -> "$size B"
        size < 1024 * 1024 -> "${size / 1024} KB"
        size < 1024L * 1024 * 1024 -> "${size / (1024 * 1024)} MB"
        else -> "${size / (1024L * 1024 * 1024)} GB"
    }
}

private object FileHarborColors {
    val Bg = Color(0xFFF9F9FB)
    val Surface = Color(0xFFFFFFFF)
    val Well = Color(0xFFECECEF)
    val Divider = Color(0xFFE5E5EA)
    val Text1 = Color(0xFF1B1C22)
    val Text2 = Color(0xFF5F606A)
    val Text3 = Color(0xFF989AA4)
    val Accent = Color(0xFF2E7BFF)
    val OnAccent = Color(0xFFFFFFFF)
    val AccentSoft = Color(0xFFE8F1FF)
    val Danger = Color(0xFFC7283A)
    val DangerSoft = Color(0xFFFFE9EC)
    val InfoSoft = Color(0xFFE8F1FF)
    val InfoText = Color(0xFF1D5FD1)
}

