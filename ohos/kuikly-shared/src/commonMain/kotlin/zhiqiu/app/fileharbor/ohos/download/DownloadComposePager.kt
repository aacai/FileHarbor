package zhiqiu.app.fileharbor.ohos.download

import zhiqiu.app.fileharbor.ohos.OhosTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import zhiqiu.app.fileharbor.ohos.Text
import zhiqiu.app.fileharbor.ohos.TextField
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
import zhiqiu.app.fileharbor.ohos.icons.VectorGlyphs
import zhiqiu.app.fileharbor.ohos.icons.VectorIcon

/** 下载任务进度模型（由 ArkTS 侧 listTasks/getProgress 返回）。 */
data class DownloadTaskInfo(
    val taskId: String,
    val url: String,
    val fileName: String,
    val destPath: String,
    val status: String,
    val total: Long,
    val downloaded: Long,
    val percent: Int,
    val threadCount: Int,
    val isM3u8: Boolean,
    val message: String,
)

@Page("fileharbor_download", supportInLocal = true)
class DownloadComposePager : ComposeContainer() {
    override fun createExternalModules() = super.createExternalModules().orEmpty() + mapOf(
        DownloadNativeModule.MODULE_NAME to DownloadNativeModule(),
    )


    private val tasks = mutableStateListOf<DownloadTaskInfo>()
    private var urlText by mutableStateOf("")
    private var threads by mutableStateOf(4)
    private var saveDir by mutableStateOf("")
    private var hint by mutableStateOf("支持直链多线程分块下载与 m3u8/HLS 分片合并")
    private var initialized by mutableStateOf(false)

    private fun dlModule(): DownloadNativeModule? =
        runCatching { acquireModule<DownloadNativeModule>(DownloadNativeModule.MODULE_NAME) }.getOrNull()

    override fun willInit() {
        super.willInit()
        setContent {
            LaunchedEffect(initialized) {
                if (!initialized) {
                    var retry = 0
                    while (dlModule() == null && retry < 40) {
                        kotlinx.coroutines.delay(50)
                        retry++
                    }
                    initialized = true
                    initSaveDir()
                    refreshTasks()
                }
            }
            DownloadScreen()
        }
    }

    private fun initSaveDir() {
        val raw = dlModule()?.getDefaultDir() ?: return
        saveDir = runCatching { JSONObject(raw).optString("dir") }.getOrDefault("")
    }

    private fun startDownload() {
        val url = urlText.trim()
        if (url.isEmpty()) {
            hint = "请输入下载链接"
            return
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            hint = "链接须以 http:// 或 https:// 开头"
            return
        }
        if (saveDir.isEmpty()) {
            hint = "保存目录未就绪，请稍后重试"
            return
        }
        val m = dlModule()
        if (m == null) {
            hint = "下载模块未就绪"
            return
        }
        m.start(url, saveDir, threads) { raw ->
            val ok = raw?.optBoolean("ok") ?: false
            hint = if (ok) "已创建任务：${raw?.optString("taskId")}" else (raw?.optString("message") ?: "启动失败")
            urlText = ""
            refreshTasks()
        }
    }

    private fun refreshTasks() {
        val raw = dlModule()?.listTasks() ?: return
        val arr = runCatching { JSONObject(raw).optJSONArray("tasks") }.getOrNull() ?: return
        val list = mutableListOf<DownloadTaskInfo>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                DownloadTaskInfo(
                    taskId = o.optString("taskId"),
                    url = o.optString("url"),
                    fileName = o.optString("fileName"),
                    destPath = o.optString("destPath"),
                    status = o.optString("status"),
                    total = o.optLong("total"),
                    downloaded = o.optLong("downloaded"),
                    percent = o.optInt("percent"),
                    threadCount = o.optInt("threadCount"),
                    isM3u8 = o.optBoolean("isM3u8"),
                    message = o.optString("message"),
                )
            )
        }
        tasks.clear()
        tasks.addAll(list)
    }

    private fun pollProgress() {
        val m = dlModule() ?: return
        val snapshot = tasks.toList()
        for (t in snapshot) {
            if (t.status == "done" || t.status == "error" || t.status == "canceled") continue
            val raw = m.getProgress(t.taskId) ?: continue
            val o = runCatching { JSONObject(raw) }.getOrNull() ?: continue
            val idx = tasks.indexOfFirst { it.taskId == t.taskId }
            if (idx < 0) continue
            tasks[idx] = t.copy(
                status = o.optString("status", t.status),
                downloaded = o.optLong("downloaded", t.downloaded),
                total = o.optLong("total", t.total),
                percent = o.optInt("percent", t.percent),
                message = o.optString("message", t.message),
                destPath = o.optString("destPath", t.destPath),
            )
        }
    }

    @Composable
    private fun DownloadScreen() {
        LaunchedEffect(initialized) {
            if (!initialized) return@LaunchedEffect
            while (true) {
                kotlinx.coroutines.delay(400)
                pollProgress()
            }
        }
        Column(
            modifier = Modifier.fillMaxSize().background(OhosTheme.colors.bg),
        ) {
            TopBar()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(OhosTheme.colors.infoSoft)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(hint, color = OhosTheme.colors.infoText, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(6.dp))
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                item { InputCard() }
                items(tasks, key = { it.taskId }) { task -> TaskCard(task) }
                item {
                    Text(
                        "保存目录：${saveDir.ifEmpty { "未就绪" }}",
                        color = OhosTheme.colors.text3,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }

    @Composable
    private fun TopBar() {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(OhosTheme.colors.card)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VectorIcon(VectorGlyphs.Download, OhosTheme.colors.accent, Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text("下载中心", color = OhosTheme.colors.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .background(OhosTheme.colors.well, RoundedCornerShape(8.dp))
                    .clickable { refreshTasks() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text("刷新", color = OhosTheme.colors.text, fontSize = 13.sp)
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .background(OhosTheme.colors.accent, RoundedCornerShape(8.dp))
                    .clickable {
                        acquireModule<RouterModule>(RouterModule.MODULE_NAME)
                            .openPage("fileharbor_filemanager")
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    VectorIcon(VectorGlyphs.Folder, OhosTheme.colors.onAccent, Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("文件", color = OhosTheme.colors.onAccent, fontSize = 13.sp)
                }
            }
        }
    }

    @Composable
    private fun InputCard() {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(OhosTheme.colors.card)
                .padding(16.dp),
        ) {
            Text("下载链接（支持直链 / m3u8）", color = OhosTheme.colors.text2, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            TextField(
                value = urlText,
                onValueChange = { urlText = it },
                singleLine = true,
                placeholder = { Text("https://example.com/video.m3u8") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("并发线程：", color = OhosTheme.colors.text2, fontSize = 13.sp)
                for (n in listOf(1, 4, 8, 16)) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .background(
                                if (threads == n) OhosTheme.colors.accent else OhosTheme.colors.well,
                                RoundedCornerShape(8.dp),
                            )
                            .clickable { threads = n }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text("$n", color = if (threads == n) OhosTheme.colors.onAccent else OhosTheme.colors.text, fontSize = 13.sp)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(OhosTheme.colors.accent, RoundedCornerShape(10.dp))
                    .clickable { startDownload() }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("开始下载", color = OhosTheme.colors.onAccent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    @Composable
    private fun TaskCard(task: DownloadTaskInfo) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 5.dp)
                .background(OhosTheme.colors.card, RoundedCornerShape(10.dp))
                .padding(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VectorIcon(
                    VectorGlyphs.forFile(task.fileName.ifEmpty { task.url }, false),
                    OhosTheme.colors.accent,
                    Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    task.fileName.ifEmpty { task.url },
                    color = OhosTheme.colors.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                val badge = if (task.isM3u8) "m3u8" else "${task.threadCount}线程"
                Box(
                    modifier = Modifier.background(OhosTheme.colors.accentSoft, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(badge, color = OhosTheme.colors.accent, fontSize = 10.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(OhosTheme.colors.well, RoundedCornerShape(3.dp)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(task.percent / 100f)
                        .height(6.dp)
                        .background(statusColor(task.status), RoundedCornerShape(3.dp)),
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${task.percent}% · ${task.message}",
                    color = OhosTheme.colors.text2,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            if (task.status == "running" || task.status == "paused") {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (task.status == "running") {
                        SmallButton("暂停", OhosTheme.colors.well, OhosTheme.colors.text) {
                            dlModule()?.pause(task.taskId)
                            pollProgress()
                        }
                    } else {
                        SmallButton("继续", OhosTheme.colors.accentSoft, OhosTheme.colors.accent) {
                            dlModule()?.resume(task.taskId)
                            pollProgress()
                        }
                    }
                    SmallButton("取消", OhosTheme.colors.dangerSoft, OhosTheme.colors.dangerText) {
                        dlModule()?.cancel(task.taskId)
                        pollProgress()
                    }
                }
            }
            if (task.destPath.isNotEmpty() && task.status == "done") {
                Text("已保存：${task.destPath}", color = OhosTheme.colors.text3, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    @Composable
    private fun SmallButton(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
        Box(
            modifier = Modifier
                .background(bg, RoundedCornerShape(6.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
            Text(label, color = fg, fontSize = 11.sp)
        }
    }

    private fun statusColor(status: String): Color = when (status) {
        "done" -> OhosTheme.colors.success
        "error" -> OhosTheme.colors.dangerText
        "paused" -> OhosTheme.colors.warning
        "canceled" -> OhosTheme.colors.text3
        else -> OhosTheme.colors.accent
    }
}
