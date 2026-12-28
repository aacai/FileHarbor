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
import com.tencent.kuikly.core.module.CallbackFn
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject
import zhiqiu.app.fileharbor.ohos.apkanalyzer.ApkAnalyzerNativeModule
import zhiqiu.app.fileharbor.ohos.archive.ArchiveNativeModule
import zhiqiu.app.fileharbor.ohos.database.DatabaseNativeModule
import zhiqiu.app.fileharbor.ohos.icons.VectorGlyphs
import zhiqiu.app.fileharbor.ohos.icons.VectorIcon
import zhiqiu.app.fileharbor.ohos.ftpserver.FtpServerNativeModule
import zhiqiu.app.fileharbor.ohos.httpserver.HttpServerNativeModule
import zhiqiu.app.fileharbor.ohos.media.MediaNativeModule
import zhiqiu.app.fileharbor.ohos.scan.ScanNativeModule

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
    private var showArchiveEntriesDialog by mutableStateOf(false)
    private var archiveEntries by mutableStateOf<List<Triple<String, Long, Long>>>(emptyList())
    private var showBookmarksDialog by mutableStateOf(false)
    private val bookmarks = mutableStateListOf<Pair<String, String>>()
    private var showHttpServerDialog by mutableStateOf(false)
    private var httpServerRunning by mutableStateOf(false)
    private var httpServerUrl by mutableStateOf("")
    private var httpServerPort by mutableStateOf(8080)
    private var ftpServerRunning by mutableStateOf(false)
    private var ftpServerUrl by mutableStateOf("")
    private var ftpServerPort by mutableStateOf(2121)
    private var showSqliteDialog by mutableStateOf(false)
    private var sqliteTables by mutableStateOf<List<String>>(emptyList())
    private var sqliteSelectedTable by mutableStateOf("")
    private var sqliteSql by mutableStateOf("")
    private var sqliteResultRows by mutableStateOf<List<List<String>>>(emptyList())
    private var sqliteResultMessage by mutableStateOf("")
    private var sqliteDbName by mutableStateOf("")
    private var sqliteSourcePath by mutableStateOf("")
    private var audioPlaying by mutableStateOf(false)
    private var showApkDialog by mutableStateOf(false)
    private var apkSummary by mutableStateOf("")
    private var apkClasses by mutableStateOf<List<String>>(emptyList())
    private var apkOutput by mutableStateOf("")
    private var apkFilePath by mutableStateOf("")
    private var apkSmaliMode by mutableStateOf(true)
    private var apkLastDescriptor by mutableStateOf("")
    private var abcFilter by mutableStateOf("")
    private var abcStatus by mutableStateOf("")
    private var abcHexMode by mutableStateOf(false)
    private var abcMethods by mutableStateOf<List<AbcMethodEntry>>(emptyList())
    private var abcMethodFilter by mutableStateOf("")
    private var abcMethodStatus by mutableStateOf("")
    private var abcHexRows by mutableStateOf<List<Pair<Long, List<Int>>>>(emptyList())
    private var abcHexStart by mutableStateOf(0L)
    private var abcHexPageRaw = ByteArray(0)
    private var abcHexSelected by mutableStateOf(-1L)
    private var abcHexPending by mutableStateOf<Char?>(null)
    private var abcHexJump by mutableStateOf("")
    private var abcHexPatchCount by mutableStateOf(0)
    private var abcHexStatus by mutableStateOf("")
    private var abcFileSize by mutableStateOf(0L)
    private val abcHexPatches = mutableMapOf<Long, Int>()
    private var showSmaliDialog by mutableStateOf(false)
    private var smaliText by mutableStateOf(
        ".class public Lcom/test/Hello;\n.super Ljava/lang/Object;\n.method public static main()V\n    .registers 1\n    const-string v0, \"Hello\"\n    return-void\n.end method\n"
    )
    private var smaliOutName by mutableStateOf("classes_out.dex")
    private var smaliResult by mutableStateOf("")

    private fun module(): FileManagerNativeModule? =
        runCatching { acquireModule<FileManagerNativeModule>(FileManagerNativeModule.MODULE_NAME) }.getOrNull()

    private fun archiveModule(): ArchiveNativeModule? =
        runCatching { acquireModule<ArchiveNativeModule>(ArchiveNativeModule.MODULE_NAME) }.getOrNull()

    private fun dbModule(): DatabaseNativeModule? =
        runCatching { acquireModule<DatabaseNativeModule>(DatabaseNativeModule.MODULE_NAME) }.getOrNull()

    private fun httpServerModule(): HttpServerNativeModule? =
        runCatching { acquireModule<HttpServerNativeModule>(HttpServerNativeModule.MODULE_NAME) }.getOrNull()

    private fun ftpServerModule(): FtpServerNativeModule? =
        runCatching { acquireModule<FtpServerNativeModule>(FtpServerNativeModule.MODULE_NAME) }.getOrNull()

    private fun scanModule(): ScanNativeModule? =
        runCatching { acquireModule<ScanNativeModule>(ScanNativeModule.MODULE_NAME) }.getOrNull()

    private fun mediaModule(): MediaNativeModule? =
        runCatching { acquireModule<MediaNativeModule>(MediaNativeModule.MODULE_NAME) }.getOrNull()

    private fun apkModule(): ApkAnalyzerNativeModule? =
        runCatching { acquireModule<ApkAnalyzerNativeModule>(ApkAnalyzerNativeModule.MODULE_NAME) }.getOrNull()

    private fun openApkAnalyzer(entry: FileEntry) {
        val m = apkModule()
        if (m == null) { dialogMessage = "APK 分析模块未就绪"; return }
        val path = entry.path
        apkFilePath = path
        apkOutput = "正在分析 ${entry.name} …"
        apkClasses = emptyList()
        showApkDialog = true
        val ext = entry.name.substringAfterLast('.', "").lowercase()
        when (ext) {
            "axml" -> m.axmlText(path) { raw ->
                apkSummary = "AXML 清单"
                apkOutput = if (raw?.optBoolean("ok") == true) raw.optString("text") else "解析失败：${raw?.optString("message")}"
            }
            "arsc" -> m.arscText(path) { raw ->
                apkSummary = "ARSC 资源表"
                apkOutput = if (raw?.optBoolean("ok") == true) raw.optString("text") else "解析失败：${raw?.optString("message")}"
            }
            "abc" -> {
                abcFilter = ""
                abcStatus = ""
                abcHexMode = false
                abcMethodFilter = ""
                abcMethods = emptyList()
                abcMethodStatus = ""
                abcHexPatches.clear()
                abcHexPatchCount = 0
                abcHexSelected = -1L
                abcHexPending = null
                abcHexJump = ""
                abcHexStatus = ""
                abcHexRows = emptyList()
                abcHexPageRaw = ByteArray(0)
                abcHexStart = 0L
                abcFileSize = java.io.File(path).length()
                m.abcInfo(path) { raw ->
                    apkSummary = if (raw?.optBoolean("ok") == true) {
                        "ABC ${raw.optString("version")} 类=${raw.optInt("classCount")} 字面量=${raw.optInt("literalArrays")}"
                    } else "ABC 概览失败"
                }
                queryAbc("")
                queryAbcMethods("")
            }
            "apk" -> m.apkInfo(path) { raw ->
                if (raw?.optBoolean("ok") == true) {
                    apkSummary = "包名=${raw.optString("package")} 版本=${raw.optString("versionName")}(${raw.optString("versionCode")}) " +
                        "签名方案=${raw.optInt("signSchemes")} DEX=${raw.optJSONArray("dex")?.length() ?: 0} 库=${raw.optJSONArray("libs")?.length() ?: 0}"
                    apkOutput = apkSummary
                } else {
                    apkSummary = "APK 分析失败"
                    apkOutput = raw?.optString("message") ?: "未知错误"
                }
            }
            else -> m.dexInfo(path) { raw ->
                if (raw?.optBoolean("ok") == true) {
                    apkSummary = "DEX 版本=${raw.optInt("version")} 类=${raw.optInt("classes")} 字段=${raw.optInt("fields")} 方法=${raw.optInt("methods")}"
                    val items = raw.optJSONArray("items")
                    val list = mutableListOf<String>()
                    if (items != null) {
                        for (i in 0 until items.length()) {
                            val o = items.optJSONObject(i) ?: continue
                            list.add(o.optString("name").orEmpty())
                        }
                    }
                    apkClasses = list
                    apkOutput = "$apkSummary\n共 ${list.size} 个类，点选类名反汇编"
                } else {
                    apkSummary = "DEX 分析失败"
                    apkOutput = raw?.optString("message") ?: "未知错误"
                }
            }
        }
    }

    private fun disasmClass(descriptor: String) {
        val m = apkModule() ?: return
        apkLastDescriptor = descriptor
        apkOutput = "正在反汇编 $descriptor …"
        val cb: CallbackFn = { raw ->
            apkOutput = if (raw?.optBoolean("ok") == true) raw.optString("text") else "反汇编失败：${raw?.optString("message")}"
        }
        if (apkSmaliMode) m.dexDisasmSmali(apkFilePath, descriptor, cb) else m.dexDisasm(apkFilePath, descriptor, cb)
    }

    private fun showArscTable() {
        val m = apkModule() ?: return
        apkOutput = "正在读取资源表 …"
        m.arscText(apkFilePath) { raw ->
            apkSummary = "ARSC 资源表"
            apkOutput = if (raw?.optBoolean("ok") == true) raw.optString("text") else "解析失败：${raw?.optString("message")}"
        }
    }

    private fun queryAbc(filter: String) {
        val m = apkModule() ?: return
        apkOutput = if (filter.isEmpty()) "正在读取方法清单 …" else "正在反汇编匹配 $filter 的方法 …"
        m.abcDisasm(apkFilePath, filter) { raw ->
            if (raw?.optBoolean("ok") == true) {
                val matched = raw.optInt("matched")
                val truncated = raw.optBoolean("truncated")
                abcStatus = if (filter.isEmpty()) {
                    "方法签名清单（最多 240 条）${if (truncated) " · 已截断" else ""}；输入关键词过滤或导出完整 .pa"
                } else {
                    "命中 $matched 个方法${if (truncated) " · 已截断" else ""}"
                }
                apkOutput = raw.optString("text")
            } else {
                apkSummary = "ABC 反汇编失败"
                apkOutput = raw?.optString("message") ?: "未知错误"
            }
        }
    }

    private fun exportAbcPa() {
        val m = apkModule() ?: return
        val base = apkFilePath.substringBeforeLast('.', apkFilePath)
        abcStatus = "正在导出完整 .pa …"
        m.abcExport(apkFilePath, "$base.pa") { raw ->
            abcStatus = if (raw?.optBoolean("ok") == true) {
                "已导出 $base.pa（${raw.optInt("bytes")} 字节）"
            } else "导出失败：${raw?.optString("message")}"
        }
    }

    private fun assembleAbcPa() {
        val m = apkModule() ?: return
        val base = apkFilePath.substringBeforeLast('.', apkFilePath)
        abcStatus = "正在从完整 .pa 回汇编 …"
        m.abcAssemble("$base.pa", "$base.rebuilt.abc") { raw ->
            abcStatus = if (raw?.optBoolean("ok") == true) {
                "已回汇编 $base.rebuilt.abc（${raw.optInt("bytes")} 字节；非字节等价，仅实验）"
            } else "回汇编失败：${raw?.optString("message")}（需先导出完整 .pa）"
        }
    }

    private fun queryAbcMethods(filter: String) {
        val m = apkModule() ?: return
        m.abcMethods(apkFilePath, filter) { raw ->
            if (raw?.optBoolean("ok") == true) {
                val arr = raw.optJSONArray("methods")
                val list = mutableListOf<AbcMethodEntry>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        list.add(
                            AbcMethodEntry(
                                name = o.optString("name"),
                                descriptor = o.optString("descriptor"),
                                codeOff = o.optLong("codeOff"),
                                codeLen = o.optLong("codeLen"),
                                insns = o.optInt("insns"),
                            )
                        )
                    }
                }
                abcMethods = list
                abcMethodStatus = "${list.size} 个方法${if (raw.optBoolean("truncated")) " · 已截断" else ""}；点选跳转字节码起始偏移"
            } else {
                abcMethodStatus = "读取方法偏移失败：${raw?.optString("message")}"
            }
        }
    }

    private fun loadAbcHexPage(start: Long) {
        val m = module()
        if (m == null) { abcHexStatus = "文件模块未就绪"; return }
        val aligned = (start.coerceAtLeast(0L) / ABC_HEX_COLS) * ABC_HEX_COLS
        val b64 = m.readChunk(apkFilePath, aligned, ABC_HEX_COLS * 96)
        if (b64 == null) { abcHexStatus = "读取 Hex 页失败"; return }
        abcHexStart = aligned
        abcHexPageRaw = java.io.File.decodeBase64(b64)
        abcFileSize = java.io.File(apkFilePath).length()
        rebuildAbcHexRows()
    }

    private fun rebuildAbcHexRows() {
        val rows = mutableListOf<Pair<Long, List<Int>>>()
        var i = 0
        while (i < abcHexPageRaw.size) {
            val rowAddr = abcHexStart + i
            val rowBytes = (0 until ABC_HEX_COLS).map { j ->
                val addr = rowAddr + j.toLong()
                abcHexPatches[addr] ?: run {
                    val b = abcHexPageRaw.getOrNull(i + j)?.toInt() ?: -1
                    if (b >= 0) b and 0xFF else -1
                }
            }
            rows.add(rowAddr to rowBytes)
            i += ABC_HEX_COLS
        }
        abcHexRows = rows
    }

    private fun jumpAbcHex(addr: Long) {
        abcHexMode = true
        abcHexSelected = addr.coerceAtLeast(0L)
        abcHexPending = null
        loadAbcHexPage(addr)
        abcHexStatus = "已定位 0x${hexAddr(addr)}"
    }

    private fun typeAbcHexDigit(ch: Char) {
        val upper = ch.uppercaseChar()
        if (upper !in '0'..'9' && upper !in 'A'..'F') return
        val addr = abcHexSelected
        if (addr < 0L || addr >= abcFileSize) return
        val pending = abcHexPending
        if (pending == null) {
            abcHexPending = upper
            return
        }
        val value = (pending.digitToInt(16) shl 4) or upper.digitToInt(16)
        val raw = runCatching { module()?.readChunk(apkFilePath, addr, 1) }.getOrNull()
        val orig = raw?.let { java.io.File.decodeBase64(it).firstOrNull()?.toInt()?.and(0xFF) }
        if (orig == value) abcHexPatches.remove(addr) else abcHexPatches[addr] = value
        abcHexPending = null
        abcHexPatchCount = abcHexPatches.size
        val next = addr + 1L
        abcHexSelected = next
        if (next < abcHexStart || next >= abcHexStart + abcHexRows.size * ABC_HEX_COLS) {
            loadAbcHexPage(next)
        } else {
            rebuildAbcHexRows()
        }
    }

    private fun saveAbcHexPatches() {
        val m = apkModule()
        if (m == null) { abcHexStatus = "APK 分析模块未就绪"; return }
        if (abcHexPatches.isEmpty()) { abcHexStatus = "无待保存补丁"; return }
        val spec = abcHexPatches.entries.sortedBy { it.key }
            .joinToString(",") { "${it.key}=${it.value}" }
        abcHexStatus = "正在写入补丁并重算 Adler-32 …"
        m.abcPatch(apkFilePath, spec, "") { raw ->
            abcHexStatus = if (raw?.optBoolean("ok") == true) {
                abcHexPatches.clear()
                abcHexPatchCount = 0
                loadAbcHexPage(abcHexStart)
                "已补丁 ${raw.optInt("patched")} 字节 · 校验和 ${raw.optString("checksum")}（字节级等价）"
            } else {
                "补丁失败：${raw?.optString("message")}"
            }
        }
    }

    private fun hex2(v: Int): String {
        val d = "0123456789ABCDEF"
        return "${d[(v shr 4) and 0xF]}${d[v and 0xF]}"
    }

    private fun hexAddr(v: Long): String {
        val d = "0123456789ABCDEF"
        return buildString {
            for (i in 7 downTo 0) append(d[((v shr (i * 4)) and 0xF).toInt()])
        }
    }

    private fun assembleSmali() {
        val m = apkModule()
        if (m == null) { smaliResult = "APK 分析模块未就绪"; return }
        val name = smaliOutName.trim().ifEmpty { "classes_out.dex" }
        val base = currentPath.ifEmpty { "/" }
        val full = if (base == "/") "/$name" else "$base/$name"
        smaliResult = "正在汇编…"
        m.smaliAssemble(smaliText, full) { raw ->
            smaliResult = if (raw?.optBoolean("ok") == true) {
                "已生成 $name（${raw.optInt("bytes")} 字节）"
            } else "汇编失败：${raw?.optString("message") ?: "未知错误"}"
        }
    }

    private fun startScan() {
        val m = scanModule()
        if (m == null) { dialogMessage = "扫码模块未就绪"; return }
        m.startScan { raw ->
            dialogMessage = if (raw?.optBoolean("ok") == true) {
                "扫码结果：${raw.optString("value")}"
            } else {
                "扫码失败：${raw?.optString("message") ?: "未知错误"}"
            }
        }
    }

    private fun imageInfo(entry: FileEntry) {
        val m = mediaModule()
        if (m == null) { dialogMessage = "媒体模块未就绪"; return }
        m.imageInfo(entry.path) { raw ->
            dialogMessage = if (raw?.optBoolean("ok") == true) {
                "${entry.name} · ${raw.optInt("width")}×${raw.optInt("height")} · format=${raw.optInt("format")}"
            } else {
                "读取图片失败：${raw?.optString("message") ?: "未知错误"}"
            }
        }
    }

    private fun toggleAudio(entry: FileEntry) {
        val m = mediaModule()
        if (m == null) { dialogMessage = "媒体模块未就绪"; return }
        if (audioPlaying) {
            m.audioStop { audioPlaying = false; dialogMessage = "已停止播放" }
        } else {
            m.audioPlay(entry.path) { raw ->
                audioPlaying = raw?.optBoolean("ok") == true
                dialogMessage = if (audioPlaying) "正在播放 ${entry.name}" else "播放失败：${raw?.optString("message") ?: "未知错误"}"
            }
        }
    }

    private fun openHttpServerDialog() {
        showHttpServerDialog = true
        httpServerModule()?.status { raw ->
            httpServerRunning = raw?.optBoolean("running") == true
            httpServerUrl = raw?.optString("url").orEmpty()
            val p = raw?.optInt("port") ?: 0
            if (p > 0) httpServerPort = p
        }
        ftpServerModule()?.status { raw ->
            ftpServerRunning = raw?.optBoolean("running") == true
            ftpServerUrl = raw?.optString("url").orEmpty()
            val p = raw?.optInt("port") ?: 0
            if (p > 0) ftpServerPort = p
        }
    }

    private fun toggleHttpServer() {
        val m = httpServerModule()
        if (m == null) { dialogMessage = "HTTP 服务模块未就绪"; return }
        if (httpServerRunning) {
            m.stop {
                httpServerRunning = false
                httpServerUrl = ""
                dialogMessage = "HTTP 文件服务已停止"
            }
        } else {
            val root = currentPath.ifEmpty { "/" }
            m.start(httpServerPort, root) { raw ->
                httpServerRunning = raw?.optBoolean("ok") == true
                httpServerUrl = raw?.optString("url").orEmpty()
                dialogMessage = if (httpServerRunning) "HTTP 文件服务已启动" else (raw?.optString("message") ?: "启动失败")
            }
        }
    }

    private fun toggleFtpServer() {
        val m = ftpServerModule()
        if (m == null) { dialogMessage = "FTP 服务模块未就绪"; return }
        if (ftpServerRunning) {
            m.stop {
                ftpServerRunning = false
                ftpServerUrl = ""
                dialogMessage = "FTP 文件服务已停止"
            }
        } else {
            val root = currentPath.ifEmpty { "/" }
            m.start(ftpServerPort, ftpServerPort + 1, ftpServerPort + 9, root) { raw ->
                ftpServerRunning = raw?.optBoolean("ok") == true
                ftpServerUrl = raw?.optString("url").orEmpty()
                dialogMessage = if (ftpServerRunning) "FTP 文件服务已启动" else (raw?.optString("message") ?: "启动失败")
            }
        }
    }

    private fun openSqliteEditor(entry: FileEntry) {
        val db = dbModule()
        if (db == null) { dialogMessage = "数据库模块未就绪"; return }
        val path = entry.path
        val name = "fh_ext_" + entry.name.substringBeforeLast('.').filter { it.isLetterOrDigit() || it == '_' }.take(40) + ".db"
        sqliteSourcePath = path
        sqliteDbName = name
        sqliteSelectedTable = ""
        sqliteSql = ""
        sqliteResultRows = emptyList()
        sqliteResultMessage = "正在导入 $name …"
        showSqliteDialog = true
        db.importFile(path, name) { raw ->
            if (raw?.optBoolean("ok") == true) {
                sqliteResultMessage = "已打开，读取表…"
                db.listTables(name) { t ->
                    val arr = t?.optJSONArray("tables")
                    val list = mutableListOf<String>()
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            list.add(arr.optString(i).orEmpty())
                        }
                    }
                    sqliteTables = list
                    sqliteResultMessage = if (list.isEmpty()) "无用户表，可在下方执行建表 SQL" else "共 ${list.size} 张表"
                }
            } else {
                sqliteResultMessage = "打开失败：${raw?.optString("message") ?: "未知错误"}"
            }
        }
    }

    private fun runSqliteSql() {
        val db = dbModule() ?: run { sqliteResultMessage = "数据库模块未就绪"; return }
        val sql = sqliteSql.trim()
        if (sql.isEmpty()) return
        val isQuery = sql.startsWith("select", ignoreCase = true) || sql.startsWith("pragma", ignoreCase = true)
        if (isQuery) {
            db.query(sqliteDbName, sql) { raw ->
                if (raw?.optBoolean("ok") == true) {
                    val cols = raw.optJSONArray("columns")
                    val rows = raw.optJSONArray("rows")
                    val parsed = mutableListOf<List<String>>()
                    if (cols != null) {
                        val header = mutableListOf<String>()
                        for (i in 0 until cols.length()) header.add(cols.optString(i).orEmpty())
                        parsed.add(header)
                    }
                    if (rows != null) {
                        for (i in 0 until rows.length()) {
                            val r = rows.optJSONArray(i) ?: continue
                            val cells = mutableListOf<String>()
                            for (j in 0 until r.length()) cells.add(r.optString(j) ?: "NULL")
                            parsed.add(cells)
                        }
                    }
                    sqliteResultRows = parsed
                    sqliteResultMessage = "查询返回 ${parsed.size.coerceAtLeast(0) - 1} 行"
                } else {
                    sqliteResultMessage = "查询失败：${raw?.optString("message") ?: "未知错误"}"
                }
            }
        } else {
            db.execute(sqliteDbName, sql) { raw ->
                sqliteResultMessage = if (raw?.optBoolean("ok") == true) {
                    db.listTables(sqliteDbName) { t ->
                        val arr = t?.optJSONArray("tables")
                        val list = mutableListOf<String>()
                        if (arr != null) {
                            for (i in 0 until arr.length()) list.add(arr.optString(i).orEmpty())
                        }
                        sqliteTables = list
                    }
                    "执行成功"
                } else "执行失败：${raw?.optString("message") ?: "未知错误"}"
            }
        }
    }

    private fun exportSqlite() {
        val db = dbModule() ?: run { sqliteResultMessage = "数据库模块未就绪"; return }
        if (sqliteSourcePath.isEmpty()) return
        db.exportFile(sqliteDbName, sqliteSourcePath) { raw ->
            sqliteResultMessage = if (raw?.optBoolean("ok") == true) "已导出到原文件" else "导出失败：${raw?.optString("message") ?: "未知错误"}"
        }
    }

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
                    zhiqiu.app.fileharbor.ohos.OhosBridge.install { name: String ->
                        runCatching { acquireModule<com.tencent.kuikly.core.module.Module>(name) }.getOrNull()
                    }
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
        } else if (entry.name.substringAfterLast('.', "").lowercase() == "zip") {
            viewArchiveEntries(entry)
        } else {
            showActionDialog = false
            acquireModule<RouterModule>(RouterModule.MODULE_NAME)
                .openPage("fileharbor_text_editor", JSONObject().apply { put("path", entry.path) })
        }
    }

    /** 用原生 @ohos.zlib 压缩选中的文件或目录为 zip（输出到当前目录）。 */
    private fun compressEntry(entry: FileEntry) {
        val archive = archiveModule()
        if (archive == null) {
            dialogMessage = "压缩模块未就绪"
            showActionDialog = false
            return
        }
        val outZip = "$currentPath/${entry.name.substringBeforeLast('.', entry.name)}.zip"
        val callback: (JSONObject?) -> Unit = { raw ->
            dialogMessage = if (raw?.optBoolean("ok") == true) {
                "已压缩到 ${outZip.substringAfterLast('/')}"
            } else {
                raw?.optString("message") ?: "压缩失败"
            }
            showActionDialog = false
            navigateTo(currentPath)
        }
        if (entry.isDir) {
            archive.compressZip(entry.path, outZip, 6, callback)
        } else {
            val paths = JSONArray().apply { put(entry.path) }.toString()
            archive.compressFiles(paths, outZip, 6, callback)
        }
    }

    /** 用原生 @ohos.zlib 解压 zip 到当前目录下的同名文件夹。 */
    private fun extractEntry(entry: FileEntry) {
        val archive = archiveModule()
        if (archive == null) {
            dialogMessage = "压缩模块未就绪"
            showActionDialog = false
            return
        }
        val outDir = "$currentPath/${entry.name.substringBeforeLast('.', entry.name)}"
        archive.extractZip(entry.path, outDir) { raw ->
            dialogMessage = if (raw?.optBoolean("ok") == true) {
                "已解压到 ${outDir.substringAfterLast('/')}"
            } else {
                raw?.optString("message") ?: "解压失败"
            }
            showActionDialog = false
            navigateTo(currentPath)
        }
    }

    /** 列出 zip 内条目并显示结果。 */
    private fun viewArchiveEntries(entry: FileEntry) {
        val archive = archiveModule()
        if (archive == null) {
            dialogMessage = "压缩模块未就绪"
            showActionDialog = false
            return
        }
        archive.listEntries(entry.path) { raw ->
            showActionDialog = false
            val arr = raw?.optJSONArray("entries")
            val list = mutableListOf<Triple<String, Long, Long>>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    list.add(
                        Triple(
                            item.optString("name"),
                            item.optLong("size"),
                            item.optLong("compressedSize"),
                        )
                    )
                }
            }
            archiveEntries = list
            showArchiveEntriesDialog = true
        }
    }

    private val bookmarkDb = "fileharbor_ohos.db"

    /** 用原生 @ohos.data.relationalStore 建书签表并读取。 */
    private fun openBookmarks() {
        val db = dbModule()
        if (db == null) {
            dialogMessage = "数据库模块未就绪"
            showBookmarksDialog = true
            return
        }
        db.open(bookmarkDb) {
            db.execute(
                bookmarkDb,
                "CREATE TABLE IF NOT EXISTS bookmarks (path TEXT PRIMARY KEY, name TEXT, created INTEGER)",
                "[]",
            ) { _ -> refreshBookmarks() }
        }
    }

    private fun refreshBookmarks() {
        val db = dbModule()
        if (db == null) return
        db.query(bookmarkDb, "SELECT path, name FROM bookmarks ORDER BY created DESC", "[]") { raw ->
            val list = mutableListOf<Pair<String, String>>()
            val rows = raw?.optJSONArray("rows")
            if (rows != null) {
                for (i in 0 until rows.length()) {
                    val row = rows.optJSONArray(i) ?: continue
                    val path = row.optString(0).orEmpty()
                    val name = row.optString(1).orEmpty()
                    if (path.isNotEmpty()) list.add(path to name)
                }
            }
            bookmarks.clear()
            bookmarks.addAll(list)
            showBookmarksDialog = true
        }
    }

    private fun addBookmark(path: String, name: String) {
        val db = dbModule() ?: run { dialogMessage = "数据库模块未就绪"; return }
        val args = JSONArray().apply {
            put(path)
            put(name)
            put(kotlin.system.getTimeMillis())
        }.toString()
        db.execute(
            bookmarkDb,
            "INSERT OR REPLACE INTO bookmarks (path, name, created) VALUES (?, ?, ?)",
            args,
        ) { raw ->
            dialogMessage = if (raw?.optBoolean("ok") == true) "已添加书签 $name" else "添加书签失败"
            refreshBookmarks()
        }
    }

    private fun removeBookmark(path: String) {
        val db = dbModule() ?: return
        val args = JSONArray().apply { put(path) }.toString()
        db.execute(bookmarkDb, "DELETE FROM bookmarks WHERE path = ?", args) { _ ->
            refreshBookmarks()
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
        if (showArchiveEntriesDialog) {
            ArchiveEntriesDialog()
        }
        if (showBookmarksDialog) {
            BookmarksDialog()
        }
        if (showHttpServerDialog) {
            HttpServerDialog()
        }
        if (showSqliteDialog) {
            SqliteEditorDialog()
        }
        if (showApkDialog) {
            ApkAnalyzerDialog()
        }
        if (showSmaliDialog) {
            SmaliAssembleDialog()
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
                    .background(FileHarborColors.Well, RoundedCornerShape(8.dp))
                    .clickable { startScan() }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                Text("扫码", color = FileHarborColors.Text1, fontSize = 13.sp)
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .background(FileHarborColors.AccentSoft, RoundedCornerShape(8.dp))
                    .clickable { openBookmarks() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text("书签", color = FileHarborColors.Accent, fontSize = 13.sp)
            }
            Spacer(Modifier.width(8.dp))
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
                    .clickable { showSmaliDialog = true; smaliResult = "" }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                Text("smali", color = FileHarborColors.Text1, fontSize = 13.sp)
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
                VectorIcon(
                    glyph = VectorGlyphs.forFile(entry.name, entry.isDir),
                    tint = if (entry.isDir) FileHarborColors.Accent else FileHarborColors.Text2,
                    modifier = Modifier.size(20.dp),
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
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .background(FileHarborColors.AccentSoft, RoundedCornerShape(8.dp))
                    .clickable { openHttpServerDialog() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    VectorIcon(VectorGlyphs.Share, FileHarborColors.Accent, Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("共享", color = FileHarborColors.Accent, fontSize = 13.sp)
                }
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
                val ext = entry.name.substringAfterLast('.', "").lowercase()
                if (!entry.isDir && (ext == "png" || ext == "jpg" || ext == "jpeg" || ext == "gif" || ext == "webp" || ext == "bmp")) {
                    DialogButton("图片信息", FileHarborColors.AccentSoft, FileHarborColors.Accent) {
                        showActionDialog = false
                        imageInfo(entry)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (!entry.isDir && (ext == "mp3" || ext == "m4a" || ext == "wav" || ext == "aac" || ext == "flac" || ext == "ogg")) {
                    DialogButton(if (audioPlaying) "停止播放" else "播放音频", FileHarborColors.AccentSoft, FileHarborColors.Accent) {
                        showActionDialog = false
                        toggleAudio(entry)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (!entry.isDir && (ext == "db" || ext == "sqlite" || ext == "sqlite3" || ext == "db3")) {
                    DialogButton("SQLite 编辑", FileHarborColors.AccentSoft, FileHarborColors.Accent) {
                        showActionDialog = false
                        openSqliteEditor(entry)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (!entry.isDir && (ext == "apk" || ext == "dex" || ext == "axml" || ext == "arsc" || ext == "abc")) {
                    DialogButton("APK/DEX 分析", FileHarborColors.AccentSoft, FileHarborColors.Accent) {
                        showActionDialog = false
                        openApkAnalyzer(entry)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (entry.isDir || ext == "zip") {
                    Row {
                        if (entry.isDir) {
                            DialogButton("压缩为 ZIP", FileHarborColors.AccentSoft, FileHarborColors.Accent) {
                                compressEntry(entry)
                            }
                        } else {
                            DialogButton("解压 ZIP", FileHarborColors.AccentSoft, FileHarborColors.Accent) {
                                extractEntry(entry)
                            }
                            Spacer(Modifier.width(8.dp))
                            DialogButton("查看条目", FileHarborColors.Well, FileHarborColors.Text1) {
                                viewArchiveEntries(entry)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                DialogButton("删除", FileHarborColors.DangerSoft, FileHarborColors.Danger) { confirmDelete() }
                Spacer(Modifier.height(8.dp))
                DialogButton("取消", FileHarborColors.Well, FileHarborColors.Text1) { showActionDialog = false }
            }
        }
    }

    @Composable
    private fun ArchiveEntriesDialog() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x66000000))
                .clickable { showArchiveEntriesDialog = false },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .background(FileHarborColors.Surface, RoundedCornerShape(14.dp))
                    .padding(20.dp)
                    .clickable(enabled = false) {},
            ) {
                Text("压缩包条目 (${archiveEntries.size})", color = FileHarborColors.Text1, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.height(260.dp)) {
                    items(archiveEntries, key = { it.first }) { (name, size, compressed) ->
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Text(name, color = FileHarborColors.Text1, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${formatSize(size)} · 压缩后 ${formatSize(compressed)}", color = FileHarborColors.Text3, fontSize = 11.sp)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                DialogButton("关闭", FileHarborColors.Well, FileHarborColors.Text1) { showArchiveEntriesDialog = false }
            }
        }
    }

    @Composable
    private fun HttpServerDialog() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x66000000))
                .clickable { showHttpServerDialog = false },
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
                Text("HTTP 文件共享", color = FileHarborColors.Text1, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("在同网段浏览器访问，支持 GET 浏览/下载、PUT 上传", color = FileHarborColors.Text3, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                if (httpServerRunning) {
                    Text("访问地址：$httpServerUrl", color = FileHarborColors.Accent, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                } else {
                    Text("端口：$httpServerPort", color = FileHarborColors.Text2, fontSize = 13.sp)
                }
                Spacer(Modifier.height(12.dp))
                Row {
                    DialogButton(
                        if (httpServerRunning) "停止 HTTP" else "启动 HTTP",
                        if (httpServerRunning) FileHarborColors.DangerSoft else FileHarborColors.Accent,
                        if (httpServerRunning) FileHarborColors.Danger else FileHarborColors.OnAccent,
                    ) { toggleHttpServer() }
                    Spacer(Modifier.width(8.dp))
                    DialogButton("关闭", FileHarborColors.Well, FileHarborColors.Text1) { showHttpServerDialog = false }
                }
                Spacer(Modifier.height(16.dp))
                Text("FTP 文件共享", color = FileHarborColors.Text1, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("基于 @ohos/ftp-srv，匿名登录，支持上传/下载/目录管理", color = FileHarborColors.Text3, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                if (ftpServerRunning) {
                    Text("访问地址：$ftpServerUrl", color = FileHarborColors.Accent, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                } else {
                    Text("端口：$ftpServerPort（被动模式 $ftpServerPort+1 ~ $ftpServerPort+9）", color = FileHarborColors.Text2, fontSize = 13.sp)
                }
                Spacer(Modifier.height(12.dp))
                DialogButton(
                    if (ftpServerRunning) "停止 FTP" else "启动 FTP",
                    if (ftpServerRunning) FileHarborColors.DangerSoft else FileHarborColors.Accent,
                    if (ftpServerRunning) FileHarborColors.Danger else FileHarborColors.OnAccent,
                ) { toggleFtpServer() }
            }
        }
    }

    @Composable
    private fun BookmarksDialog() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x66000000))
                .clickable { showBookmarksDialog = false },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .background(FileHarborColors.Surface, RoundedCornerShape(14.dp))
                    .padding(20.dp)
                    .clickable(enabled = false) {},
            ) {
                Text("书签 (${bookmarks.size})", color = FileHarborColors.Text1, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                if (bookmarks.isEmpty()) {
                    Text("暂无书签，点击下方按钮收藏当前目录", color = FileHarborColors.Text3, fontSize = 12.sp)
                }
                LazyColumn(modifier = Modifier.height(240.dp)) {
                    items(bookmarks, key = { it.first }) { (path, name) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        showBookmarksDialog = false
                                        navigateTo(path)
                                    },
                            ) {
                                Text(name, color = FileHarborColors.Text1, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(path, color = FileHarborColors.Text3, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .background(FileHarborColors.DangerSoft, RoundedCornerShape(6.dp))
                                    .clickable { removeBookmark(path) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                            ) {
                                Text("删除", color = FileHarborColors.Danger, fontSize = 11.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row {
                    DialogButton("收藏当前目录", FileHarborColors.Accent, FileHarborColors.OnAccent) {
                        if (currentPath.isNotEmpty()) {
                            addBookmark(currentPath, currentPath.substringAfterLast('/').ifEmpty { currentPath })
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    DialogButton("关闭", FileHarborColors.Well, FileHarborColors.Text1) { showBookmarksDialog = false }
                }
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
    private fun SqliteEditorDialog() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x66000000))
                .clickable { showSqliteDialog = false },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .background(FileHarborColors.Surface, RoundedCornerShape(14.dp))
                    .padding(18.dp)
                    .clickable(enabled = false) {},
            ) {
                Text("SQLite 编辑", color = FileHarborColors.Text1, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(sqliteResultMessage, color = FileHarborColors.Text3, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                if (sqliteTables.isNotEmpty()) {
                    Text("表：${sqliteTables.joinToString(", ")}", color = FileHarborColors.Text2, fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(8.dp))
                }
                com.tencent.kuikly.compose.material3.TextField(
                    value = sqliteSql,
                    onValueChange = { sqliteSql = it },
                    placeholder = { Text("SELECT * FROM 表名 / CREATE / INSERT / UPDATE …") },
                    maxLines = 3,
                )
                Spacer(Modifier.height(8.dp))
                if (sqliteResultRows.isNotEmpty()) {
                    LazyColumn(modifier = Modifier.height(180.dp).fillMaxWidth()) {
                        items(sqliteResultRows) { row ->
                            Text(
                                row.joinToString(" | "),
                                color = FileHarborColors.Text1,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row {
                    DialogButton("执行 SQL", FileHarborColors.Accent, FileHarborColors.OnAccent) { runSqliteSql() }
                    Spacer(Modifier.width(8.dp))
                    DialogButton("导出保存", FileHarborColors.AccentSoft, FileHarborColors.Accent) { exportSqlite() }
                    Spacer(Modifier.width(8.dp))
                    DialogButton("关闭", FileHarborColors.Well, FileHarborColors.Text1) { showSqliteDialog = false }
                }
            }
        }
    }

    @Composable
    private fun ApkAnalyzerDialog() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x66000000))
                .clickable { showApkDialog = false },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .background(FileHarborColors.Surface, RoundedCornerShape(14.dp))
                    .padding(18.dp)
                    .clickable(enabled = false) {},
            ) {
                val isAbc = apkFilePath.endsWith(".abc", ignoreCase = true)
                Text(
                    if (isAbc) "ABC 方舟字节码（Rust · erek-abc）" else "APK / DEX 分析（Rust · apkscope + asc-smali）",
                    color = FileHarborColors.Text1, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(apkSummary, color = FileHarborColors.Accent, fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                if (isAbc) {
                    if (abcStatus.isNotEmpty()) {
                        Text(abcStatus, color = FileHarborColors.Text2, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(6.dp))
                    }
                    Row {
                        DialogButton(
                            if (abcHexMode) "反汇编" else "Hex 补丁",
                            if (abcHexMode) FileHarborColors.AccentSoft else FileHarborColors.Well,
                            if (abcHexMode) FileHarborColors.Accent else FileHarborColors.Text1,
                            modifier = Modifier.weight(1f),
                        ) {
                            abcHexMode = !abcHexMode
                            if (abcHexMode) {
                                if (abcHexRows.isEmpty()) loadAbcHexPage(0L)
                                if (abcMethods.isEmpty()) queryAbcMethods("")
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        DialogButton("导出 .pa", FileHarborColors.AccentSoft, FileHarborColors.Accent, modifier = Modifier.weight(1f)) {
                            exportAbcPa()
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (abcHexMode) {
                        AbcHexPatchView()
                        Spacer(Modifier.height(8.dp))
                    } else {
                        com.tencent.kuikly.compose.material3.TextField(
                            value = abcFilter,
                            onValueChange = { abcFilter = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text("过滤方法名/包名，留空看方法清单") },
                        )
                        Spacer(Modifier.height(8.dp))
                        Row {
                            DialogButton("过滤", FileHarborColors.Accent, FileHarborColors.OnAccent, modifier = Modifier.weight(1f)) {
                                queryAbc(abcFilter)
                            }
                            Spacer(Modifier.width(6.dp))
                            DialogButton("方法偏移", FileHarborColors.AccentSoft, FileHarborColors.Accent, modifier = Modifier.weight(1f)) {
                                abcHexMode = true
                                if (abcHexRows.isEmpty()) loadAbcHexPage(0L)
                                queryAbcMethods(abcFilter)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (apkSmaliMode) "反汇编：smali 文本" else "反汇编：dexdump",
                        color = FileHarborColors.Text2,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f),
                    )
                    DialogButton(if (apkSmaliMode) "切 dexdump" else "切 smali", FileHarborColors.Well, FileHarborColors.Text1) {
                        apkSmaliMode = !apkSmaliMode
                        if (apkLastDescriptor.isNotEmpty()) disasmClass(apkLastDescriptor)
                    }
                }
                Spacer(Modifier.height(8.dp))
                }
                if (apkClasses.isNotEmpty()) {
                    LazyColumn(modifier = Modifier.height(140.dp).fillMaxWidth()) {
                        items(apkClasses) { cls ->
                            Text(
                                cls,
                                color = FileHarborColors.Text1,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clickable { disasmClass(cls) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                LazyColumn(modifier = Modifier.height(200.dp).fillMaxWidth()) {
                    items(apkOutput.split("\n")) { line ->
                        Text(line, color = FileHarborColors.Text2, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row {
                    DialogButton(
                        if (isAbc) "方法清单" else "资源表",
                        FileHarborColors.AccentSoft, FileHarborColors.Accent,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (isAbc) { abcFilter = ""; queryAbc("") } else showArscTable()
                    }
                    Spacer(Modifier.width(8.dp))
                    DialogButton("关闭", FileHarborColors.Well, FileHarborColors.Text1, modifier = Modifier.weight(1f)) {
                        showApkDialog = false
                    }
                }
            }
        }
    }

    @Composable
    private fun AbcHexPatchView() {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (abcHexStatus.isNotEmpty()) {
                Text(abcHexStatus, color = FileHarborColors.InfoText, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                com.tencent.kuikly.compose.material3.TextField(
                    value = abcHexJump,
                    onValueChange = { abcHexJump = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = { Text("跳转地址(hex)") },
                )
                Spacer(Modifier.width(6.dp))
                DialogButton("跳转", FileHarborColors.Well, FileHarborColors.Text1) {
                    abcHexJump.trim().toLongOrNull(16)?.let { jumpAbcHex(it) }
                }
                Spacer(Modifier.width(6.dp))
                DialogButton("保存(${abcHexPatchCount})", FileHarborColors.Accent, FileHarborColors.OnAccent) {
                    saveAbcHexPatches()
                }
            }
            Spacer(Modifier.height(6.dp))
            if (abcMethods.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    com.tencent.kuikly.compose.material3.TextField(
                        value = abcMethodFilter,
                        onValueChange = { abcMethodFilter = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text("过滤方法名/包名") },
                    )
                    Spacer(Modifier.width(6.dp))
                    DialogButton("过滤", FileHarborColors.Well, FileHarborColors.Text1) { queryAbcMethods(abcMethodFilter) }
                }
                Text(abcMethodStatus, color = FileHarborColors.Text3, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                LazyColumn(modifier = Modifier.height(100.dp).fillMaxWidth()) {
                    items(abcMethods, key = { "${it.descriptor}:${it.name}:${it.codeOff}" }) { m ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable(enabled = m.codeOff > 0L) { jumpAbcHex(m.codeOff) },
                        ) {
                            Text("${m.name} @${m.descriptor}", color = FileHarborColors.Text1, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (m.codeOff > 0L) "codeOff=0x${hexAddr(m.codeOff)} len=${m.codeLen} insns=${m.insns}" else "无字节码",
                                color = FileHarborColors.Text3, fontSize = 10.sp, maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            LazyColumn(modifier = Modifier.height(160.dp).fillMaxWidth()) {
                items(abcHexRows, key = { it.first }) { (rowAddr, bytes) ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
                        Text(hexAddr(rowAddr), color = FileHarborColors.Text3, fontSize = 10.sp, modifier = Modifier.width(56.dp))
                        for (j in bytes.indices) {
                            val addr = rowAddr + j.toLong()
                            val isSel = addr == abcHexSelected
                            val isMod = abcHexPatches.containsKey(addr)
                            val label = if (isSel && abcHexPending != null) "${abcHexPending}_" else if (bytes[j] < 0) "??" else hex2(bytes[j])
                            Box(
                                modifier = Modifier
                                    .width(26.dp)
                                    .background(
                                        if (isSel) FileHarborColors.AccentSoft
                                        else if (isMod) FileHarborColors.DangerSoft
                                        else FileHarborColors.Surface,
                                    )
                                    .clickable { abcHexSelected = addr; abcHexPending = null },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    label,
                                    color = if (isSel) FileHarborColors.Accent else if (isMod) FileHarborColors.Danger else FileHarborColors.Text1,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            listOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "A", "B", "C", "D", "E", "F", "←", "→", "⌫")
                .chunked(6)
                .forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        row.forEach { k ->
                            DialogButton(
                                k,
                                FileHarborColors.Well,
                                FileHarborColors.Text1,
                                modifier = Modifier.weight(1f).padding(vertical = 1.dp),
                            ) {
                                when (k) {
                                    "←" -> {
                                        abcHexSelected = (abcHexSelected - 1L).coerceAtLeast(0L)
                                        abcHexPending = null
                                    }
                                    "→" -> {
                                        abcHexSelected = (abcHexSelected + 1L).coerceAtMost((abcFileSize - 1L).coerceAtLeast(0L))
                                        abcHexPending = null
                                    }
                                    "⌫" -> abcHexPending = null
                                    else -> typeAbcHexDigit(k.first())
                                }
                            }
                        }
                    }
                }
        }
    }

    @Composable
    private fun SmaliAssembleDialog() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x66000000))
                .clickable { showSmaliDialog = false },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .background(FileHarborColors.Surface, RoundedCornerShape(14.dp))
                    .padding(18.dp)
                    .clickable(enabled = false) {},
            ) {
                Text("smali 汇编 → DEX（dexlib-oxide）", color = FileHarborColors.Text1, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                com.tencent.kuikly.compose.material3.TextField(
                    value = smaliText,
                    onValueChange = { smaliText = it },
                    maxLines = 8,
                )
                Spacer(Modifier.height(8.dp))
                com.tencent.kuikly.compose.material3.TextField(
                    value = smaliOutName,
                    onValueChange = { smaliOutName = it },
                    singleLine = true,
                    placeholder = { Text("输出 DEX 文件名") },
                )
                Spacer(Modifier.height(8.dp))
                Text(smaliResult, color = FileHarborColors.Accent, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(10.dp))
                Row {
                    DialogButton("汇编生成", FileHarborColors.Accent, FileHarborColors.OnAccent) { assembleSmali() }
                    Spacer(Modifier.width(8.dp))
                    DialogButton("关闭", FileHarborColors.Well, FileHarborColors.Text1) { showSmaliDialog = false }
                }
            }
        }
    }

    @Composable
    private fun DialogButton(
        label: String,
        bg: Color,
        fg: Color,
        modifier: Modifier = Modifier,
        onClick: () -> Unit,
    ) {
        Box(
            modifier = modifier
                .background(bg, RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 9.dp),
        ) {
            Text(label, color = fg, fontSize = 13.sp)
        }
    }

    private fun formatSize(size: Long): String = when {
        size < 1024 -> "$size B"
        size < 1024 * 1024 -> "${size / 1024} KB"
        size < 1024L * 1024 * 1024 -> "${size / (1024 * 1024)} MB"
        else -> "${size / (1024L * 1024 * 1024)} GB"
    }
}

private const val ABC_HEX_COLS = 8

private data class AbcMethodEntry(
    val name: String,
    val descriptor: String,
    val codeOff: Long,
    val codeLen: Long,
    val insns: Int,
)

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

