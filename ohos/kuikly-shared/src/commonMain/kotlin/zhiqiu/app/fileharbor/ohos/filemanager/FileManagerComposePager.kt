package zhiqiu.app.fileharbor.ohos.filemanager

import zhiqiu.app.fileharbor.ui.screen.filelist.*
import com.tencent.kuikly.compose.BackHandler
import com.tencent.kuikly.compose.foundation.combinedClickable
import com.tencent.kuikly.compose.foundation.layout.fillMaxHeight
import com.tencent.kuikly.compose.ui.input.pointer.PointerEventPass
import com.tencent.kuikly.compose.ui.input.pointer.PointerEventType
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.tencent.kuikly.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.Composable
import com.tencent.kuikly.core.module.SharedPreferencesModule
import zhiqiu.app.fileharbor.ohos.Appearance
import zhiqiu.app.fileharbor.ohos.OhosTheme
import androidx.compose.runtime.derivedStateOf
import fileharbor.shared.generated.resources.Res
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.core.util.*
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
import com.tencent.kuikly.compose.foundation.lazy.LazyRow
import com.tencent.kuikly.compose.foundation.lazy.rememberLazyListState
import com.tencent.kuikly.compose.ui.text.TextStyle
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
import com.tencent.kuikly.core.module.CallbackFn
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject
import zhiqiu.app.fileharbor.ohos.apkanalyzer.ApkAnalyzerNativeModule
import zhiqiu.app.fileharbor.ohos.archive.ArchiveNativeModule
import zhiqiu.app.fileharbor.ohos.signature.SignatureNativeModule
import zhiqiu.app.fileharbor.ohos.signature.SignatureBridge
import zhiqiu.app.fileharbor.ohos.database.DatabaseNativeModule
import zhiqiu.app.fileharbor.ohos.icons.VectorGlyphs
import zhiqiu.app.fileharbor.ohos.icons.VectorIcon
import zhiqiu.app.fileharbor.ohos.ftpserver.FtpServerNativeModule
import zhiqiu.app.fileharbor.ohos.ftpclient.FtpClientNativeModule
import zhiqiu.app.fileharbor.ohos.webdav.WebDavClientNativeModule
import zhiqiu.app.fileharbor.ohos.httpserver.HttpServerNativeModule
import zhiqiu.app.fileharbor.ohos.media.MediaNativeModule
import zhiqiu.app.fileharbor.ohos.scan.ScanNativeModule

/** 文件列表项（普通目录由 listDirectory 返回，容器目录由 listArchiveChildren 返回）。 */
data class FileEntry(
    val name: String,
    val path: String,
    val isDir: Boolean,
    val size: Long,
    val modified: Long,
    val modifiedLabel: String = "",
)

/** 文件窗格的容器上下文：外部包路径 + 包内当前目录。 */
internal data class ContainerPath(
    val archivePath: String,
    val innerPath: String = "",
    val originPath: String = "",
) {
    val displayPath: String get() = if (innerPath.isEmpty()) archivePath else "$archivePath/$innerPath"
}

private fun formatModified(millis: Long): String {
    if (millis <= 0) return ""
    val days = millis / 86_400_000L
    var year = 1970
    var remaining = days
    while (true) {
        val leap = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)
        val length = if (leap) 366L else 365L
        if (remaining < length) break
        remaining -= length
        year++
    }
    val monthDays = intArrayOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    var month = 0
    while (month < 12) {
        var length = monthDays[month].toLong()
        if (month == 1 && year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) length = 29
        if (remaining < length) break
        remaining -= length
        month++
    }
    val seconds = (millis % 86_400_000L) / 1000
    fun pad(v: Long): String = if (v < 10) "0$v" else v.toString()
    return "$year-${pad(month + 1L)}-${pad(remaining + 1)} ${pad(seconds / 3600)}:${pad((seconds % 3600) / 60)}"
}

@Page("fileharbor_filemanager", supportInLocal = true)
class FileManagerComposePager : ComposeContainer() {
    override fun createExternalModules() = super.createExternalModules().orEmpty() + mapOf(
        FileManagerNativeModule.MODULE_NAME to FileManagerNativeModule(),
        ArchiveNativeModule.MODULE_NAME to ArchiveNativeModule(),
        SignatureNativeModule.MODULE_NAME to SignatureNativeModule(),
        DatabaseNativeModule.MODULE_NAME to DatabaseNativeModule(),
        HttpServerNativeModule.MODULE_NAME to HttpServerNativeModule(),
        FtpServerNativeModule.MODULE_NAME to FtpServerNativeModule(),
        ScanNativeModule.MODULE_NAME to ScanNativeModule(),
        MediaNativeModule.MODULE_NAME to MediaNativeModule(),
        FtpClientNativeModule.MODULE_NAME to FtpClientNativeModule(),
        WebDavClientNativeModule.MODULE_NAME to WebDavClientNativeModule(),
        ApkAnalyzerNativeModule.MODULE_NAME to ApkAnalyzerNativeModule(),
        zhiqiu.app.fileharbor.ohos.crypto.CryptoNativeModule.MODULE_NAME to
            zhiqiu.app.fileharbor.ohos.crypto.CryptoNativeModule(),
    )


    private inner class Pane {
        val entries = mutableStateListOf<FileEntry>()
        var pathDraft by mutableStateOf<String?>(null)
        var filter by mutableStateOf<String?>(null)
        var sortCaseSensitive by mutableStateOf(false)
        var sortRegex by mutableStateOf(false)
        val visible by derivedStateOf {
            val query = filter.orEmpty().trim()
            val regex = if (sortRegex && query.isNotEmpty()) runCatching { Regex(query) }.getOrNull() else null
            entries.filter { entry ->
                val match = when {
                    regex != null -> regex.containsMatchIn(entry.name)
                    query.isEmpty() -> true
                    sortCaseSensitive -> entry.name.contains(query)
                    else -> entry.name.contains(query, ignoreCase = true)
                }
                match && (showHiddenFiles || !entry.name.startsWith("."))
            }.sortedWith(fileOrdering(sortConfig, FileEntry::isDir, FileEntry::name, FileEntry::size, FileEntry::modified))
        }
        var path by mutableStateOf("")
        var container: ContainerPath? by mutableStateOf(null)
        var status by mutableStateOf("")
        var selected by mutableStateOf(emptySet<String>())
        var multi by mutableStateOf(false)
        var anchor: String? = null
        fun setSelection(paths: Set<String>, focusOnly: Boolean = false) {
            selected = paths
            multi = paths.isNotEmpty() && !focusOnly
            anchor = null
        }

        fun keepVisibleSelection() {
            val retained = selected.intersect(visible.map { it.path }.toSet())
            setSelection(retained, focusOnly = !multi)
        }
        var request = 0

        fun select(path: String, range: Boolean) {
            setSelection(if (range) toggleRange(visible, selected, anchor, path) { it.path }
                else togglePath(selected, path))
            anchor = path.takeIf { selected.isNotEmpty() }
        }

        fun clear() {
            setSelection(emptySet())
        }
    }

    private val panes = listOf(Pane(), Pane())
    private var active by mutableStateOf(0)
    private val currentPath get() = panes[active].path
    private var sortConfig by mutableStateOf(SortConfig())
    private var clickToSelect by mutableStateOf(false)
    private var showHiddenFiles by mutableStateOf(true)
    private var loadedPanelState = false
    private var menu by mutableStateOf<FileMenu?>(null)
    private var apkReturn by mutableStateOf<FileMenu.Apk?>(null)
    private var lastBack = 0L
    private var dialogMessage by mutableStateOf("")
    private var roots by mutableStateOf<List<Pair<String, String>>>(emptyList())
    private var showSearchDialog by mutableStateOf(false)
    private var searchQuery by mutableStateOf("")
    private var searchCaseSensitive by mutableStateOf(false)
    private var searchRegex by mutableStateOf(false)
    private var searchResults by mutableStateOf<List<FileEntry>>(emptyList())
    private var searchScanned by mutableStateOf(0)
    private var searchRunning by mutableStateOf(false)
    private var searchScope by mutableStateOf("")
    private var searchError by mutableStateOf("")
    private var searchHistory by mutableStateOf<List<String>>(emptyList())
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
    private var audioFile by mutableStateOf<FileEntry?>(null)
    private var showApkDialog by mutableStateOf(false)
    private var apkViewerTitle by mutableStateOf("")
    private var apkSummary by mutableStateOf("")
    private var apkClasses by mutableStateOf<List<String>>(emptyList())
    private var apkOutput by mutableStateOf("")
    private var apkFilePath by mutableStateOf("")
    private var apkSmaliMode by mutableStateOf(true)
    private var javaRequest = 0
    private var javaPending by mutableStateOf<String?>(null)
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
    private var hexFile by mutableStateOf<FileEntry?>(null)
    private var hexOffset by mutableStateOf(0L)
    private var hexStatus by mutableStateOf("")
    private var hexPageRaw = ByteArray(0)
    private var hexRows by mutableStateOf<List<Pair<Long, String>>>(emptyList())
    private var remoteMounts by mutableStateOf<List<RemoteMount>>(emptyList())
    private var showRemoteMountsDialog by mutableStateOf(false)
    private var showAddRemoteDialog by mutableStateOf(false)
    private var showCompareDialog by mutableStateOf(false)
    private var compareContent by mutableStateOf<CompareContent?>(null)
    private var compareLoading by mutableStateOf(false)
    private var compareStatus by mutableStateOf("")
    private var compareIgnoreWs by mutableStateOf(false)
    private var compareLeft by mutableStateOf<FileEntry?>(null)
    private var compareRight by mutableStateOf<FileEntry?>(null)
    private var showFeatureSheet by mutableStateOf(false)
    private var featureTitle by mutableStateOf("")
    private var featureActions by mutableStateOf<List<FeatureAction>>(emptyList())
    private var showDexSelection by mutableStateOf(false)
    private var dexSelectionFiles by mutableStateOf<List<FileEntry>>(emptyList())
    private var autoLoadAllDex by mutableStateOf(true)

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

    private fun cryptoModule(): zhiqiu.app.fileharbor.ohos.crypto.CryptoNativeModule? =
        runCatching { acquireModule<zhiqiu.app.fileharbor.ohos.crypto.CryptoNativeModule>(
            zhiqiu.app.fileharbor.ohos.crypto.CryptoNativeModule.MODULE_NAME) }.getOrNull()

    private fun ftpClientModule(): FtpClientNativeModule? =
        runCatching { acquireModule<FtpClientNativeModule>(FtpClientNativeModule.MODULE_NAME) }.getOrNull()

    private fun webDavModule(): WebDavClientNativeModule? =
        runCatching { acquireModule<WebDavClientNativeModule>(WebDavClientNativeModule.MODULE_NAME) }.getOrNull()

    /** 连接并浏览 FTP/FTPS/WebDAV 远端目录（虚拟路径 {protocol}://{id}/{remotePath}）。 */
    private fun openRemotePath(mount: RemoteMount, remote: String, pane: Pane = panes[active]) {
        val token = ++pane.request
        val cleanRemote = remote.trim('/')
        pane.status = "正在连接 ${mount.displayName}"
        fun onList(raw: JSONObject?) {
            if (token != pane.request) return
            if (raw?.optBoolean("ok") != true) {
                pane.status = raw?.optString("message") ?: "读取远端目录失败"
                return
            }
            val arr = raw.optJSONArray("items")
            val result = mutableListOf<FileEntry>()
            if (arr != null) for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("name")
                if (name.isBlank()) continue
                val childRemote = if (cleanRemote.isEmpty()) name else "$cleanRemote/$name"
                val modified = o.optLong("modified").let { if (it > 0) it else o.optLong("lastModified") }
                result.add(
                    FileEntry(
                        name = name,
                        path = "${mount.protocol}://${mount.id}/$childRemote",
                        isDir = o.optBoolean("isDir"),
                        size = o.optLong("size"),
                        modified = modified,
                        modifiedLabel = formatModified(modified),
                    )
                )
            }
            pane.clear()
            pane.container = null
            pane.pathDraft = null
            pane.filter = null
            pane.entries.clear()
            pane.path = "${mount.protocol}://${mount.id}/$cleanRemote".trimEnd('/')
            pane.entries.addAll(result)
            pane.status = ""
        }
        fun onConnected(ok: Boolean) {
            if (token != pane.request) return
            if (!ok) {
                pane.status = "远程连接失败：${mount.displayName}"
                return
            }
            if (mount.protocol == "webdav") webDavModule()?.list(cleanRemote, ::onList) ?: onList(null)
            else ftpClientModule()?.list(cleanRemote, ::onList) ?: onList(null)
        }
        if (mount.protocol == "webdav") {
            webDavModule()?.connect(mount.host, mount.user, mount.password) { onConnected(it?.optBoolean("ok") == true) }
                ?: onConnected(false)
        } else {
            ftpClientModule()?.connect(mount.host, mount.port, mount.user, mount.password, mount.protocol == "ftps") {
                onConnected(it?.optBoolean("ok") == true)
            } ?: onConnected(false)
        }
    }

    private fun openMount(mount: RemoteMount, pane: Pane = panes[active]) {
        active = panes.indexOf(pane).coerceAtLeast(0)
        openRemotePath(mount, mount.rootPath, pane)
    }

    /** 远端真实路径 = 虚拟路径去掉 {protocol}://{id}/ 前缀。 */
    private fun realRemotePath(virtualPath: String): String {
        val slash = virtualPath.indexOf("://")
        if (slash < 0) return virtualPath
        val rest = virtualPath.substring(slash + 3)
        val next = rest.indexOf('/')
        return if (next < 0) "" else rest.substring(next + 1)
    }

    private fun transferLocalToRemote(files: List<FileEntry>, mount: RemoteMount, remoteDir: String) {
        if (files.isEmpty()) return
        val cursor = 0
        fun step(index: Int) {
            if (index >= files.size) {
                dialogMessage = "已上传 ${files.size} 项到 ${mount.displayName}"
                refreshPane(panes[1 - active])
                return
            }
            val local = files[index]
            val name = realRemotePath(local.path).substringAfterLast('/').ifEmpty { local.name }
            val target = if (remoteDir.isBlank()) name else "${remoteDir.trim('/')}/$name"
            val done: (JSONObject?) -> Unit = { raw ->
                if (raw?.optBoolean("ok") == true) step(index + 1)
                else {
                    dialogMessage = "上传 ${local.name} 失败：${raw?.optString("message") ?: "未知错误"}"
                    refreshPane(panes[1 - active])
                }
            }
            if (mount.protocol == "webdav") webDavModule()?.put(target, local.path, done) ?: done(null)
            else ftpClientModule()?.uploadFrom(local.path, target, done) ?: done(null)
        }
        dialogMessage = "正在上传 ${files.size} 项…"
        step(cursor)
    }

    private fun transferRemoteToLocal(files: List<FileEntry>, mount: RemoteMount, localPane: Pane) {
        if (files.isEmpty()) return
        val localDir = localPane.path
        if (localDir.isBlank() || localPane.container != null) {
            dialogMessage = "请先在对侧选择一个本地目录"
            return
        }
        fun step(index: Int) {
            if (index >= files.size) {
                dialogMessage = "已下载 ${files.size} 项到本地"
                refreshPane(localPane)
                return
            }
            val remote = files[index]
            val remotePath = realRemotePath(remote.path)
            val localTarget = "$localDir/${remote.name}"
            val done: (JSONObject?) -> Unit = { raw ->
                if (raw?.optBoolean("ok") == true) step(index + 1)
                else {
                    dialogMessage = "下载 ${remote.name} 失败：${raw?.optString("message") ?: "未知错误"}"
                    refreshPane(localPane)
                }
            }
            if (mount.protocol == "webdav") webDavModule()?.writeTo(remotePath, localTarget, done) ?: done(null)
            else ftpClientModule()?.downloadTo(localTarget, remotePath, done) ?: done(null)
        }
        dialogMessage = "正在下载 ${files.size} 项…"
        step(0)
    }

    private fun openApk(entry: FileEntry) {
        val loading = FileMenu.Apk(entry)
        menu = loading
        val analyzer = apkModule()
        if (analyzer == null) {
            menu = loading.copy(error = getString(Res.string.toast_apk_info_failed_detail, getString(Res.string.type_unknown)))
            return
        }
        analyzer.apkInfo(entry.path) { raw ->
            if (menu !== loading) return@apkInfo
            if (raw?.optBoolean("ok") != true || raw.optString("package").isBlank()) {
                val reason = raw?.optString("message").orEmpty().ifBlank { getString(Res.string.type_unknown) }
                menu = loading.copy(error = getString(Res.string.toast_apk_info_failed_detail, reason))
                return@apkInfo
            }
            val libs = raw.optJSONArray("libs")
            val version = raw.optString("versionName")
            val code = raw.optString("versionCode")
            // apkscope Signing::schemes 返回 APK 签名块的 bit set，不含 JAR 签名。
            val bits = raw.optInt("signSchemes")
            val schemes = listOf("V2", "V3", "V3.1", "V3.2").filterIndexed { i, _ -> bits and (1 shl i) != 0 }
            val abis = (0 until (libs?.length() ?: 0))
                .mapNotNull { libs?.optString(it) }
                .filter { it.startsWith("lib/") && it.endsWith(".so") }
                .map { it.removePrefix("lib/").substringBefore('/', "") }
                .filter { it.isNotEmpty() }.distinct().sorted().joinToString()
            val dexArr = raw.optJSONArray("dex")
            val dexFiles = List(dexArr?.length() ?: 0) { dexArr?.optString(it).orEmpty() }.filter { it.isNotBlank() }
            val versionCode = code.toLongOrNull() ?: 0L
            val info = ApkOverview(
                packageName = raw.optString("package"),
                versionName = version,
                versionCode = versionCode,
                schemes = schemes,
                dexCount = dexFiles.size,
                dexFiles = dexFiles,
                libraryCount = libs?.length() ?: 0,
                architectures = abis,
                hasResources = raw.optBoolean("hasResources"),
                appName = raw.optString("appName"),
                minSdk = raw.optInt("minSdk", -1),
                targetSdk = raw.optInt("targetSdk", -1),
                permissions = raw.optInt("permissions", -1),
                apkSize = entry.size,
            )
            val ready = loading.copy(info = info)
            menu = ready
            val iconEntry = raw.optString("iconEntry")
            if (iconEntry.isNotBlank()) loadApkIcon(entry.path, iconEntry, ready, info)
        }
    }

    private fun loadApkIcon(apkPath: String, iconEntry: String, ready: FileMenu.Apk, info: ApkOverview) {
        val analyzer = apkModule() ?: return
        val fm = module() ?: return
        analyzer.extractMember(apkPath, iconEntry) { extracted ->
            if (menu !== ready || extracted?.optBoolean("ok") != true) return@extractMember
            val tempPath = extracted.optString("path")
            val base64 = runCatching { buildString {
                // Keep all but the last base64 block divisible by three bytes.
                val block = 192 * 1024
                for (i in 0..10) {
                    val part = fm.readChunk(tempPath, i.toLong() * block, block) ?: error("icon read")
                    append(part)
                    if (part.length < block / 3 * 4 || part.endsWith("=")) break
                }
            } }.getOrNull()
            val current = menu as? FileMenu.Apk ?: return@extractMember
            if (current.info !== info || base64.isNullOrBlank()) return@extractMember
            val mime = when (iconEntry.substringAfterLast('.', "").lowercase()) {
                "webp" -> "webp"
                "jpg", "jpeg" -> "jpeg"
                else -> "png"
            }
            menu = current.copy(info = info.copy(iconDataUri = "data:image/$mime;base64,$base64"))
        }
    }

    private fun browseApk(state: FileMenu.Apk) {
        menu = null
        openContainer(state.file.path)
    }

    private fun openApkAnalyzer(entry: FileEntry) {
        val m = apkModule()
        if (m == null) { dialogMessage = "APK 分析模块未就绪"; return }
        val path = entry.path
        apkLastDescriptor = ""
        apkViewerTitle = entry.name
        apkSummary = getString(Res.string.loading)
        apkFilePath = path
        apkOutput = "正在分析 ${entry.name} …"
        apkClasses = emptyList()
        showApkDialog = true
        val ext = entry.name.substringAfterLast('.', "").lowercase()
        when (ext) {
            "xml", "axml" -> m.axmlText(path) { raw ->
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
                    apkOutput = "共 ${list.size} 个类，点选类名反汇编"
                } else {
                    apkSummary = "DEX 分析失败"
                    apkOutput = raw?.optString("message") ?: "未知错误"
                }
            }
        }
    }

    private fun closeAnalyzer() {
        javaRequest++
        javaPending = null
        showApkDialog = false
    }

    private fun viewJava(descriptor: String) {
        if (javaPending != null) return
        val analyzer = apkModule() ?: return
        val request = ++javaRequest
        javaPending = descriptor
        analyzer.dexJava(apkFilePath, descriptor) { raw ->
            if (request != javaRequest || !showApkDialog) return@dexJava
            javaPending = null
            val path = raw?.optString("path").orEmpty()
            if (raw?.optBoolean("ok") == true && path.isNotBlank()) {
                openTextEditor(path, descriptor.removePrefix("L").removeSuffix(";").substringAfterLast('/') + ".java")
            } else {
                apkOutput = getString(Res.string.java_decompile_failed_detail,
                    raw?.optString("message") ?: getString(Res.string.type_unknown))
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

    private fun openAudioPlayer(entry: FileEntry) {
        if (mediaModule() == null) { dialogMessage = "媒体模块未就绪"; return }
        menu = null
        audioFile = entry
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
            androidx.compose.runtime.LaunchedEffect(Unit) {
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
                    OhosTheme.load(preferences())
                    loadPanelState()
                    watchAppearance()
                    initialized = true
                    loadRoots()
                    if (preferences()?.getString("fileharbor.welcomed") != "1") {
                        if (dialogMessage.isEmpty()) dialogMessage = getString(Res.string.welcome_toast)
                        preferences()?.setString("fileharbor.welcomed", "1")
                    }
                }
            }
            FileManagerScreen()
        }
    }

    private fun watchAppearance() {
        module()?.watchAppearance { result ->
            if (result != null) {
                OhosTheme.systemDark = result.optBoolean("dark")
                watchAppearance()
            }
        }
    }

    private fun loadRoots() {
        val pane = panes[active]
        val m = module()
        if (m == null) {
            pane.status = "文件模块未就绪"
            return
        }
        m.getRoots { raw ->
            OhosTheme.systemDark = raw?.optBoolean("dark") == true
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
                if (pane.path.isEmpty() && pane.container == null) navigateTo(first, pane)
                panes.filter { it !== pane && it.path.isEmpty() && it.container == null }
                    .forEach { navigateTo(first, it) }
                if (panes.all { it.path.isEmpty() }) pane.status = "未找到可访问目录"
            } else if (pane.path.isEmpty()) {
                pane.status = "未找到可访问目录"
            }
        }
    }

    /** 在文件窗格中打开 zip/apk 容器的某一层目录，复用普通文件列表与导航。 */
    private fun openContainer(
        archivePath: String,
        innerPath: String = "",
        pane: Pane = panes[active],
        originPath: String = if (pane.container != null) pane.container!!.originPath else pane.path,
    ) {
        val archive = archiveModule()
        if (archive == null) {
            pane.status = "压缩模块未就绪"
            return
        }
        val container = ContainerPath(archivePath, innerPath.trim('/'), originPath)
        val token = ++pane.request
        pane.status = "正在读取 ${container.displayPath}"
        archive.listArchiveChildren(archivePath, container.innerPath) { raw ->
            if (token != pane.request) return@listArchiveChildren
            if (raw?.optBoolean("ok") != true) {
                pane.status = raw?.optString("message") ?: "读取包内目录失败"
                return@listArchiveChildren
            }
            val arr = raw.optJSONArray("entries")
            val result = mutableListOf<FileEntry>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val modified = item.optLong("modified")
                    result.add(
                        FileEntry(
                            name = item.optString("name"),
                            path = item.optString("path"),
                            isDir = item.optBoolean("isDir"),
                            size = item.optLong("size"),
                            modified = modified,
                            modifiedLabel = formatModified(modified),
                        )
                    )
                }
            }
            pane.clear()
            pane.container = container
            pane.pathDraft = null
            if (pane.path != container.displayPath) pane.filter = null
            pane.entries.clear()
            pane.path = container.displayPath
            pane.entries.addAll(result)
            pane.status = ""
            savePanelState()
        }
    }

    private fun exitContainer(pane: Pane) {
        val origin = pane.container?.originPath.orEmpty()
        pane.container = null
        if (origin.isEmpty()) loadRoots() else navigateTo(origin, pane)
    }

    private fun refreshPane(pane: Pane) {
        val container = pane.container
        if (container != null) openContainer(container.archivePath, container.innerPath, pane, container.originPath)
        else navigateTo(pane.path, pane)
    }

    private fun navigateTo(path: String, pane: Pane = panes[active]) {
        val resolvedRemote = resolveRemoteMount(path, remoteMounts)
        if (resolvedRemote != null) {
            openRemotePath(resolvedRemote.first, resolvedRemote.second, pane)
            return
        }
        val container = pane.container
        if (container != null) {
            val normalized = path.replace('\\', '/').trimEnd('/')
            val archive = container.archivePath.trimEnd('/')
            when {
                normalized == archive -> openContainer(archive, "", pane, container.originPath)
                normalized.startsWith("$archive/") ->
                    openContainer(archive, normalized.removePrefix("$archive/").trim('/'), pane, container.originPath)
                normalized == container.originPath -> exitContainer(pane)
                normalized == pane.path -> openContainer(archive, container.innerPath, pane, container.originPath)
                else -> {
                    pane.container = null
                    navigateTo(normalized, pane)
                }
            }
            return
        }
        val m = module() ?: return
        pane.status = "正在读取 $path"
        val token = ++pane.request
        m.listDirectory(path) { raw ->
            if (token != pane.request) return@listDirectory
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
                            modifiedLabel = item.optString("modifiedLabel"),
                        )
                    )
                }
            }
            if (ok) {
                pane.clear()
                pane.pathDraft = null
                if (pane.path != path) pane.filter = null
                pane.entries.clear()
                pane.path = path
                pane.entries.addAll(result)
                pane.status = ""
                savePanelState()
            } else {
                pane.status = obj?.optString("message") ?: "读取失败"
            }
        }
    }

    private fun copyPath(path: String) {
        module()?.copyPath(path) { result ->
            dialogMessage = if (result?.optBoolean("ok") == true) {
                Res.string.copied_path_to_clipboard.resolve()
            } else {
                Res.string.transfer_copy_failed.resolve()
            }
        }
    }

    private fun copyField(value: String) {
        module()?.copyPath(value) { result ->
            dialogMessage = if (result?.optBoolean("ok") == true) {
                Res.string.copied_to_clipboard.resolve()
            } else {
                Res.string.transfer_copy_failed.resolve()
            }
        }
    }

    private fun hashFile(path: String, onResult: (String?, String?, String?) -> Unit) {
        val crypto = cryptoModule()
        if (crypto == null) {
            dialogMessage = getString(Res.string.file_detail_permission_failed)
            onResult(null, null, null)
            return
        }
        crypto.hashFile(path) { result ->
            if (result?.optBoolean("ok") == true) {
                onResult(result.optString("md5"), result.optString("sha256"), result.optString("sha1"))
            } else {
                dialogMessage = result?.optString("message") ?: getString(Res.string.file_detail_permission_failed)
                onResult(null, null, null)
            }
        }
    }

    private fun listDirForPicker(path: String, onResult: (List<FileEntry>) -> Unit) {
        module()?.listDirectory(path) { result ->
            if (result?.optBoolean("ok") == true) {
                val arr = result.optJSONArray("items")
                val items = List(arr?.length() ?: 0) { i ->
                    val obj = arr?.optJSONObject(i)
                    FileEntry(
                        name = obj?.optString("name").orEmpty(),
                        path = obj?.optString("path").orEmpty(),
                        isDir = obj?.optBoolean("isDir") == true,
                        size = obj?.optLong("size") ?: 0L,
                        modified = obj?.optLong("modified") ?: 0L,
                        modifiedLabel = obj?.optString("modifiedLabel").orEmpty(),
                    )
                }
                onResult(items)
            } else {
                dialogMessage = result?.optString("message").orEmpty()
                onResult(emptyList())
            }
        }
    }

    private fun openSignature(details: FileMenu.SignatureDetails) {
        apkReturn = menu as? FileMenu.Apk
        menu = details
    }

    private fun closeSignature() {
        menu = apkReturn
        apkReturn = null
    }

    private fun goUp() {
        val pane = panes[active]
        val container = pane.container
        if (container != null) {
            val inner = container.innerPath
            if (inner.isEmpty()) exitContainer(pane)
            else openContainer(container.archivePath, inner.substringBeforeLast('/', ""), pane, container.originPath)
            return
        }
        val remote = resolveRemoteMount(pane.path, remoteMounts)
        if (remote != null) {
            val (mount, current) = remote
            val root = mount.rootPath.trim('/')
            val clean = current.trim('/')
            if (clean == root) {
                pane.path = ""
                pane.entries.clear()
                loadRoots()
            } else {
                val parent = clean.substringBeforeLast('/')
                openRemotePath(mount, if (parent.isEmpty() || parent == root) root else parent, pane)
            }
            return
        }
        if (pane.path.isEmpty() || roots.any { it.second == pane.path }) return
        val normalized = pane.path.trimEnd('/')
        val idx = normalized.lastIndexOf('/')
        val parent = if (idx <= 0) "" else normalized.substring(0, idx)
        if (parent.isEmpty()) {
            loadRoots()
        } else {
            navigateTo(parent)
        }
    }

    private fun pickDirectory() {
        val pane = panes[active]
        module()?.pickDirectory { raw ->
            val path = raw?.optString("path").orEmpty()
            if (path.isNotEmpty()) {
                if (roots.none { it.second == path }) roots = roots + (path.substringAfterLast('/') to path)
                navigateTo(path, pane)
            }
        }
    }

    private fun preferences() = acquireModule<SharedPreferencesModule>(SharedPreferencesModule.MODULE_NAME)

    private fun loadPanelState() {
        val prefs = preferences() ?: return
        val savedSort = prefs.getString("fileharbor.sort") ?: ""
        val parts = savedSort.split('|')
        if (parts.size == 2) {
            val field = SortField.entries.firstOrNull { it.name == parts[0] }
            val order = SortOrder.entries.firstOrNull { it.name == parts[1] }
            if (field != null && order != null) sortConfig = SortConfig(field, order)
        }
        clickToSelect = prefs.getString("desktop_click_to_select") == "1"
        showHiddenFiles = prefs.getString("fileharbor.hidden") != "0"
        autoLoadAllDex = prefs.getString("fileharbor.autoLoadAllDex") != "0"
        val historyRaw = prefs.getString("fileharbor.search_history") ?: ""
        val historyArr = runCatching { JSONArray(historyRaw) }.getOrNull()
        searchHistory = if (historyArr != null) {
            (0 until historyArr.length()).mapNotNull { historyArr.optString(it)?.takeIf { s -> s.isNotBlank() } }.take(20)
        } else emptyList()
        remoteMounts = RemoteMountStore.load(prefs)
        val savedPaths = prefs.getString("fileharbor.panes") ?: ""
        val paths = savedPaths.split('\u001f')
        panes.forEachIndexed { index, pane ->
            val path = paths.getOrNull(index).orEmpty()
            if (path.isNotEmpty() && isDirectory(path)) navigateTo(path, pane)
        }
        loadedPanelState = true
    }

    private fun savePanelState() {
        val prefs = preferences() ?: return
        prefs.setString("fileharbor.sort", "${sortConfig.field.name}|${sortConfig.order.name}")
        prefs.setString("desktop_click_to_select", if (clickToSelect) "1" else "0")
        prefs.setString("fileharbor.hidden", if (showHiddenFiles) "1" else "0")
        prefs.setString("fileharbor.autoLoadAllDex", if (autoLoadAllDex) "1" else "0")
        val paths = panes.map { pane ->
            val container = pane.container
            // 停在压缩包/APK 虚拟视图时只持久化该包所在目录，FTP 路径不持久化
            when {
                container != null -> container.originPath
                isRemotePath(pane.path) -> ""
                else -> pane.path
            }
        }
        prefs.setString("fileharbor.panes", paths.joinToString("\u001f"))
    }

    private fun isDirectory(path: String): Boolean {
        if (path.isBlank() || isRemotePath(path)) return false
        val raw = module()?.syncFileOp(JSONObject().apply {
            put("op", "isDirectory")
            put("path", path)
        }) ?: return false
        return runCatching { JSONObject(raw).optBoolean("isDirectory") }.getOrDefault(false)
    }

    private fun isRemotePath(path: String): Boolean =
        path.startsWith("ftp://") || path.startsWith("ftps://") ||
            path.startsWith("webdav://") || path.startsWith("http://") || path.startsWith("https://")

    private fun showActions(pane: Pane, entry: FileEntry) {
        val batch = pane.selected.isNotEmpty()
        val targets = selectionTargets(pane.visible, pane.selected, entry, FileEntry::path)
        if (targets.isNotEmpty()) menu = FileMenu.Actions(targets, batch, entry)
    }

    private fun dismissMenu() {
        when (val state = menu) {
            is FileMenu.SignatureDetails -> closeSignature()
            is FileMenu.Apk -> menu = null
            is FileMenu.Running -> Unit
            is FileMenu.Conflict -> state.choose(ConflictChoice.Cancel, false)
            else -> menu = null
        }
    }

    private fun prepareOperation(action: FileMenu.Actions, operation: Operation) {
        val crossPane = operation == Operation.Move || operation == Operation.Copy
        val parent = if (crossPane) panes[1 - active].path else action.files.first().path.substringBeforeLast('/')
        fun prepare(destination: String) {
            menu = FileMenu.Confirm(FileRequest(operation, action.files, destination, action.batch))
        }
        if (crossPane && parent.isBlank()) {
            module()?.pickDirectory { result ->
                result?.optString("path")?.takeIf { it.isNotEmpty() }?.let(::prepare)
            }
        } else prepare(parent)
    }

    private fun executeOperation(request: FileRequest, template: String, initialPolicy: ConflictChoice? = null) {
        val native = module() ?: return
        if (!request.valid(template)) return
        dialogMessage = ""
        FileOperationQueue(
            native, request, template, { menu = it }, initialPolicy = initialPolicy,
            complete = { changes, message ->
                menu = null
                dialogMessage = message
                panes.forEach { pane ->
                    val change = changes.firstOrNull { isSameOrDescendant(pane.path, it.old) }
                    when {
                        change != null -> {
                            val redirected = change.new?.plus(pane.path.removePrefix(change.old)) ?: request.source
                            navigateTo(redirected, pane)
                        }
                        pane.path == request.source || pane.path == request.destination -> navigateTo(pane.path, pane)
                    }
                }
            },
        ).next()
    }

    private fun openBatchProcess() {
        val pane = panes[active]
        menu = FileMenu.BatchProcess(active, panes[1 - active].path, pane.path, ::startBatchProcess)
    }

    private fun startBatchProcess(target: String, conflict: String, useMove: Boolean, replace: Boolean) {
        val pane = panes[active]
        val files = pane.entries.filter { it.path in pane.selected }
        if (files.isEmpty()) return
        val operation = if (useMove) Operation.Move else Operation.Copy
        val policy = when (conflict) {
            "skip" -> ConflictChoice.Skip
            "replace" -> ConflictChoice.Replace
            else -> ConflictChoice.KeepBoth
        }
        executeOperation(FileRequest(operation, files, target, batch = true), "", initialPolicy = policy)
    }

    private fun confirmCreateDir(parent: String, name: String) {
        if (!isChildName(name)) return
        module()?.createDirectory(parent, name) { raw ->
            val obj = raw
            dialogMessage = if (obj?.optBoolean("ok") == true) {
                "已创建目录 $name"
            } else {
                obj?.optString("message") ?: "创建失败"
            }
            panes.filter { it.path == parent }.forEach { navigateTo(parent, it) }
        }
    }

    /** 与规格 openResolvedFile 一致的顺序敏感分发链，勿调整分支顺序。 */
    private fun openEntry(entry: FileEntry) {
        val pane = panes[active]
        val container = pane.container
        if (container != null) {
            if (entry.isDir) openContainer(container.archivePath, entry.path, pane, container.originPath)
            else previewContainerFile(container, entry)
            return
        }
        if (entry.isDir) {
            navigateTo(entry.path, pane)
            return
        }
        val ext = entry.name.substringAfterLast('.', "").lowercase()
        when {
            // 1. APK → 详情对话框
            ext == "apk" -> openApk(entry)
            ext == "hap" || ext == "hsp" -> openContainer(entry.path, "", pane, pane.path)
            // 2. 可预览压缩包 → 包内预览（zip 在面板内逐层浏览；其它容器走解压选项）
            ext in archivePreviewExtensions -> {
                if (ext == "zip") openContainer(entry.path, "", pane, pane.path)
                else menu = FileMenu.ExtractPassword(entry) { password -> extractEntry(entry, password) }
            }
            // 3. JKS/Keystore/BKS → 密钥库导入（签名管理）
            ext in keystoreExtensions -> {
                dialogMessage = "密钥库文件，请在签名管理中导入：${entry.name}"
                acquireModule<RouterModule>(RouterModule.MODULE_NAME)
                    .openPage("fileharbor_signature_manager", JSONObject().apply { put("importPath", entry.path) })
            }
            // 4. 音频 → 播放器
            ext in audioExtensions -> openAudioPlayer(entry)
            // 5. 视频 → 平台视频播放
            ext in videoExtensions -> dialogMessage = "视频文件：${entry.name}（请使用系统播放器打开）"
            // 6. 图片 → 图片预览/信息
            ext in imageExtensions -> imageInfo(entry)
            // 7. ARSC → 资源表查看
            ext == "arsc" || ext == "axml" || ext == "abc" -> openApkAnalyzer(entry)
            // 8. XML → 二进制 XML 解码后当文本打开
            ext == "xml" || ext == "htm" || ext == "html" -> openTextEditor(entry.path)
            // 9. DEX → DEX 动作
            ext == "dex" -> showDexActions(entry)
            // 10. SO / 二进制 → 十六进制或文本/音频三选
            ext == "so" || ext == "bin" || ext == "class" || ext == "dex" -> menu = FileMenu.RegularFile(entry)
            // 11. 可编辑文本 → 文本编辑器
            ext in editableTextExtensions -> openTextEditor(entry.path)
            // 12. 其它 → 文本/十六进制/音频
            else -> menu = FileMenu.RegularFile(entry)
        }
    }

    private val archivePreviewExtensions = setOf("zip", "jar", "war", "ear", "apk")
    private val keystoreExtensions = setOf("jks", "keystore", "bks", "p12", "pfx", "pk8")
    private val audioExtensions = setOf("mp3", "m4a", "wav", "aac", "flac", "ogg")
    private val videoExtensions = setOf("mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "3gp", "m4v")
    private val imageExtensions = setOf("png", "jpg", "jpeg", "gif", "webp", "bmp", "heic")
    private val editableTextExtensions = setOf(
        "txt", "xml", "json", "md", "csv", "log", "ini", "conf", "yaml", "yml", "toml", "gradle",
        "properties", "html", "htm", "css", "js", "ts", "kt", "java", "smali", "py", "c", "cpp",
        "h", "sh", "bat", "ps1", "sql",
    )

    private fun openTextEditor(path: String, previewName: String = "") {
        acquireModule<RouterModule>(RouterModule.MODULE_NAME)
            .openPage("fileharbor_text_editor", JSONObject().apply {
                put("path", path)
                put("previewName", previewName)
            })
    }

    private fun startCompare(left: FileEntry, right: FileEntry) {
        compareLeft = left
        compareRight = right
        compareLoading = true
        compareStatus = "正在读取 ${left.name} 与 ${right.name} …"
        compareContent = null
        showCompareDialog = true
        val native = module()
        if (native == null) {
            compareLoading = false
            compareStatus = "文件模块未就绪"
            return
        }
        native.readText(left.path) { l ->
            native.readText(right.path) { r ->
                compareLoading = false
                val lt = l?.optString("text")
                val rt = r?.optString("text")
                if (l?.optBoolean("ok") == true && r?.optBoolean("ok") == true && lt != null && rt != null) {
                    compareContent = buildCompareRows(left.name, right.name, lt, rt, compareIgnoreWs)
                } else {
                    compareStatus = "读取失败：${l?.optString("message") ?: r?.optString("message") ?: "未知错误"}"
                }
            }
        }
    }

    private fun reloadCompare() {
        val l = compareLeft ?: return
        val r = compareRight ?: return
        startCompare(l, r)
    }

    private fun openFeatureSheet(title: String, actions: List<FeatureAction>) {
        featureTitle = title
        featureActions = actions
        showFeatureSheet = true
    }

    private fun signPackage(entry: FileEntry) {
        val key = SignatureBridge.active()
        if (key == null || key.locked) {
            acquireModule<RouterModule>(RouterModule.MODULE_NAME).openPage("fileharbor_signature_manager")
            return
        }
        if (!entry.name.endsWith(".apk", true)) {
            packageJob("signHap", entry.path, SignatureBridge.keyJson(key))
            return
        }
        openFeatureSheet(getString(Res.string.apk_sign_title) + " · " + entry.name, listOf(
            FeatureAction(getString(Res.string.apk_sign_action), key.name + " · " + key.alias, VectorGlyphs.Lock) {
                if (SignatureBridge.active() == key) packageJob("signHap", entry.path, SignatureBridge.keyJson(key))
            },
        ))
    }

    private var processingPackage = false

    private fun packageJob(method: String, input: String, key: String = "", member: String = "", replacement: String = "") {
        if (processingPackage) return
        val pane = panes[active]
        val request = pane.request
        val native = acquireModule<SignatureNativeModule>(SignatureNativeModule.MODULE_NAME)
        processingPackage = true
        dialogMessage = getString(Res.string.loading)
        native.packageJob(method, input, key, member, replacement) { raw ->
            processingPackage = false
            val path = raw?.optString("path").orEmpty()
            if (raw?.optBoolean("ok") != true || path.isBlank()) {
                dialogMessage = raw?.optString("message") ?: getString(Res.string.type_unknown)
            } else if (method == "smali") {
                dialogMessage = ""
                if (pane.request == request && pane === panes[active] && menu == null) {
                    openTextEditor(path, input.substringAfterLast('/').substringBeforeLast('.') + ".java")
                }
            } else {
                panes.filter { it.container == null && it.path == path.substringBeforeLast('/') }.forEach { refreshPane(it) }
                dialogMessage = path.substringAfterLast('/')
            }
        }
    }

    private fun showApkFeatures(state: FileMenu.Apk) {
        val entry = state.file
        val info = state.info ?: return
        menu = null
        fun inspect(name: String) {
            previewContainerFile(ContainerPath(entry.path), FileEntry(name, name, false, 0, 0))
        }
        val viewers = buildList {
            add(FeatureAction("AndroidManifest.xml", "AXML", VectorGlyphs.File) { inspect("AndroidManifest.xml") })
            if (info.hasResources) add(FeatureAction(getString(Res.string.arsc_viewer_title), "resources.arsc", VectorGlyphs.File) {
                inspect("resources.arsc")
            })
            if (info.dexFiles.isNotEmpty()) add(FeatureAction(getString(Res.string.dex_viewer_title), "DEX · ${info.dexFiles.size}", VectorGlyphs.Android) {
                openFeatureSheet(entry.name, info.dexFiles.map { name ->
                    FeatureAction(name, "DEX", VectorGlyphs.Android) { inspect(name) }
                })
            })
        }
        openFeatureSheet(getString(Res.string.apk_features) + " · " + entry.name, viewers + listOf(
            FeatureAction("DEX 合并", "查看包内全部 DEX 与类清单；回写合并请使用桌面端", VectorGlyphs.Android) {
                dexMergeFromApk(entry)
            },
            FeatureAction("整包控制流混淆", "依赖 JVM 逆向工具链，需桌面端完成", VectorGlyphs.Settings) {
                dialogMessage = "控制流混淆依赖 JVM 工具链（smali/dexlib2），请使用桌面端"
            },
            FeatureAction(getString(Res.string.apk_sign_title), entry.name, VectorGlyphs.Lock) { signPackage(entry) },
        ))
    }

    /** DEX 动作四项，与桌面 DexActionDialog 对齐；查看行为受 autoLoadAllDex 控制。 */
    private fun showDexActions(entry: FileEntry) {
        openFeatureSheet("DEX 操作 · ${entry.name}", listOf(
            FeatureAction("查看", if (autoLoadAllDex) "自动聚合同目录全部 DEX" else "手动选择 DEX 文件", VectorGlyphs.File) {
                viewDexAction(entry)
            },
            FeatureAction("转 JAR", "dex2jar 依赖 JVM 工具链，需桌面端完成", VectorGlyphs.Android) {
                dialogMessage = "DEX 转 JAR 依赖 dex2jar（JVM），请使用桌面端"
            },
            FeatureAction("合并", "合并同目录 DEX；回写合并请使用桌面端", VectorGlyphs.Archive) {
                dexMergeFromApk(entry)
            },
            FeatureAction("控制流混淆", "依赖 JVM 逆向工具链，需桌面端完成", VectorGlyphs.Settings) {
                dialogMessage = "控制流混淆依赖 JVM 工具链，请使用桌面端"
            },
        ))
    }

    private fun viewDexAction(entry: FileEntry) {
        val dir = entry.path.substringBeforeLast('/')
        val siblings = panes[active].entries.filter {
            !it.isDir && it.path.substringBeforeLast('/') == dir &&
                it.name.substringAfterLast('.', "").lowercase() == "dex"
        }
        if (!autoLoadAllDex) {
            dexSelectionFiles = siblings.ifEmpty { listOf(entry) }
            showDexSelection = true
            return
        }
        openApkAnalyzer(entry)
        if (siblings.size > 1) {
            dialogMessage = "已自动聚合同目录 ${siblings.size} 个 DEX，当前查看 ${entry.name}"
        }
    }

    private fun dexMergeFromApk(entry: FileEntry) {
        val analyzer = apkModule()
        if (analyzer == null) { dialogMessage = "APK 分析模块未就绪"; return }
        fun reportInfo() {
            analyzer.dexInfo(entry.path) { info ->
                dialogMessage = if (info?.optBoolean("ok") == true) {
                    "${entry.name} · ${info.optInt("classes")} 个类 / ${info.optInt("methods")} 个方法；DEX 合并回写请使用桌面端"
                } else "DEX 分析失败：${info?.optString("message") ?: "未知错误"}"
            }
        }
        if (entry.name.endsWith(".apk", true) || entry.name.endsWith(".hap", true)) {
            analyzer.apkInfo(entry.path) { raw ->
                val count = raw?.optJSONArray("dex")?.length() ?: 1
                analyzer.dexInfo(entry.path) { info ->
                    dialogMessage = "包内 $count 个 DEX · ${info?.optInt("classes") ?: 0} 个类；DEX 合并回写请使用桌面端"
                }
            }
        } else reportInfo()
    }

    private val previewableExtensions = setOf(
        "txt", "xml", "json", "md", "properties", "ini", "yaml", "yml", "html", "htm",
        "css", "js", "ts", "kt", "java", "smali", "log", "csv", "gradle", "toml", "conf",
        "axml", "arsc", "dex", "abc",
    )

    /** 包内文件按需提取到应用临时目录再预览，不把全部文件内容一次性加载进 UI。 */
    private fun previewContainerFile(container: ContainerPath, entry: FileEntry) {
        val analyzer = apkModule()
        if (analyzer == null) {
            dialogMessage = "APK 分析模块未就绪"
            return
        }
        val ext = entry.name.substringAfterLast('.', "").lowercase()
        if (ext !in previewableExtensions) {
            dialogMessage = getString(Res.string.unsupported_preview_type)
            return
        }
        val source = panes[active]
        val request = source.request
        val loading = FileMenu.PreviewLoading(entry.name)
        menu = loading
        analyzer.extractMember(container.archivePath, entry.path) { raw ->
            if (menu !== loading) return@extractMember
            menu = null
            if (source.request != request) return@extractMember
            val path = raw?.optString("path").orEmpty()
            if (raw?.optBoolean("ok") != true || path.isEmpty()) {
                dialogMessage = raw?.optString("message") ?: getString(Res.string.archive_extract_file_failed, entry.name)
                return@extractMember
            }
            if (entry.name == "AndroidManifest.xml" || ext == "dex" || ext == "axml" || ext == "arsc" || ext == "abc") {
                openApkAnalyzer(FileEntry(name = entry.name, path = path, isDir = false, size = entry.size, modified = entry.modified))
            } else {
                openTextEditor(path, entry.name)
            }
        }
    }

    private fun extractContainerEntry(container: ContainerPath, entry: FileEntry) {
        val analyzer = apkModule()
        if (analyzer == null) {
            dialogMessage = "APK 分析模块未就绪"
            return
        }
        val other = panes[1 - active]
        val destination = other.path.takeIf { other.container == null && it.isNotBlank() && !isRemotePath(it) }
            ?: container.originPath
        val source = panes[active]
        analyzer.extractMember(container.archivePath, entry.path) { raw ->
            if (source.container !== container || menu != null) return@extractMember
            val path = raw?.optString("path").orEmpty()
            if (raw?.optBoolean("ok") == true && path.isNotEmpty()) {
                menu = FileMenu.Confirm(FileRequest(Operation.Copy, listOf(entry.copy(path = path)), destination, false))
            } else {
                dialogMessage = raw?.optString("message") ?: getString(Res.string.archive_extract_file_failed, entry.name)
            }
        }
    }

    /** 用原生 @ohos.zlib 压缩选中的文件或目录（输出到当前目录）。 */
    private fun compressEntries(files: List<FileEntry>, name: String, level: Int) {
        val archive = archiveModule()
        if (archive == null) {
            dialogMessage = "压缩模块未就绪"
            return
        }
        val pane = panes[active]
        val source = pane.path
        val outZip = "$source/$name"
        if (!isChildName(name) || pane.entries.any { it.path == outZip }) {
            dialogMessage = getString(Res.string.transfer_conflict_message)
            return
        }
        val callback: (JSONObject?) -> Unit = { raw ->
            dialogMessage = if (raw?.optBoolean("ok") == true) {
                "已压缩到 ${outZip.substringAfterLast('/')}"
            } else {
                raw?.optString("message") ?: "压缩失败"
            }
            if (raw?.optBoolean("ok") == true) {
                panes.filter { it.path == source }.forEach { refreshPane(it) }
            }
        }
        if (files.size == 1 && files.first().isDir) {
            archive.compressZip(files.first().path, outZip, level, callback)
        } else {
            val paths = JSONArray().apply { files.forEach { put(it.path) } }.toString()
            archive.compressFiles(paths, outZip, level, callback)
        }
    }

    /** 用原生 @ohos.zlib 解压 zip 到当前目录下的同名文件夹。 */
    private fun extractEntry(entry: FileEntry, password: String? = null) {
        val archive = archiveModule()
        if (archive == null) {
            dialogMessage = "压缩模块未就绪"
            return
        }
        if (password != null) {
            dialogMessage = getString(Res.string.archive_password_required)
            return
        }
        val outDir = "$currentPath/${entry.name.substringBeforeLast('.', entry.name)}"
        archive.extractZip(entry.path, outDir) { raw ->
            dialogMessage = if (raw?.optBoolean("ok") == true) {
                "已解压到 ${outDir.substringAfterLast('/')}"
            } else {
                raw?.optString("message") ?: "解压失败"
            }
            navigateTo(currentPath)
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

    private fun openSearch() {
        showSearchDialog = true
        if (searchScope.isBlank()) searchScope = currentPath
        searchError = ""
    }

    private fun showScopeMenu() {
        val initial = searchScope.ifBlank { currentPath }
        menu = FileMenu.SearchScope(initial) { path ->
            searchScope = path
            searchError = ""
            showSearchDialog = true
        }
        showSearchDialog = false
    }

    private fun startSearch(rawQuery: String) {
        val query = rawQuery.trim()
        if (query.isEmpty()) return
        val regex = runCatching {
            if (!searchRegex) null
            else if (searchCaseSensitive) Regex(query)
            else Regex(query, RegexOption.IGNORE_CASE)
        }.getOrElse { searchError = getString(Res.string.editor_regex_invalid); return }
        searchHistory = (listOf(query) + searchHistory.filter { it != query }).take(20)
        preferences()?.setString("fileharbor.search_history",
            JSONArray().apply { searchHistory.forEach { put(it) } }.toString())
        searchResults = emptyList()
        searchScanned = 0
        searchError = ""
        searchRunning = true
        val root = searchScope.ifBlank { currentPath }
        val matcher: (String) -> Boolean = { name ->
            regex?.containsMatchIn(name) ?: name.contains(query, ignoreCase = !searchCaseSensitive)
        }
        val container = panes[active].container
        if (container != null && (root == container.archivePath || root.startsWith(container.archivePath + "/"))) {
            val pendingArchive = ArrayDeque<String>()
            pendingArchive.add(root.removePrefix(container.archivePath).trim('/'))
            var batchesArchive = 0
            fun pumpArchive() {
                if (!searchRunning || pendingArchive.isEmpty() || batchesArchive >= 400) {
                    searchRunning = false
                    return
                }
                val inner = pendingArchive.removeFirst()
                batchesArchive++
                archiveModule()?.listArchiveChildren(container.archivePath, inner) { raw ->
                    if (!searchRunning) return@listArchiveChildren
                    val arr = raw?.optJSONArray("entries")
                    val items = mutableListOf<FileEntry>()
                    if (arr != null) for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val modified = item.optLong("modified")
                        items.add(
                            FileEntry(
                                name = item.optString("name"),
                                path = item.optString("path"),
                                isDir = item.optBoolean("isDir"),
                                size = item.optLong("size"),
                                modified = modified,
                                modifiedLabel = formatModified(modified),
                            )
                        )
                    }
                    searchScanned += items.size
                    val found = items.filter { matcher(it.name) }
                    if (found.isNotEmpty()) searchResults = (searchResults + found).take(500)
                    items.filter { it.isDir }.forEach {
                        pendingArchive.addLast(it.path.removePrefix(container.archivePath).trim('/'))
                    }
                    if (pendingArchive.isNotEmpty()) pumpArchive() else searchRunning = false
                }
            }
            pumpArchive()
            return
        }
        val pending = ArrayDeque<String>()
        pending.add(root)
        var batches = 0
        fun pump() {
            if (!searchRunning || pending.isEmpty() || batches >= 400) {
                searchRunning = false
                return
            }
            val dir = pending.removeFirst()
            batches++
            listDirForPicker(dir) { items ->
                searchScanned += items.size
                val found = items.filterNot { it.name.startsWith(".") }.filter { matcher(it.name) }
                if (found.isNotEmpty()) searchResults = (searchResults + found).take(500)
                items.filter { it.isDir && !it.name.startsWith(".") }.forEach { pending.addLast(it.path) }
                if (pending.isNotEmpty()) pump() else searchRunning = false
            }
        }
        pump()
    }

    private fun onSearchResult(entry: FileEntry) {
        showSearchDialog = false
        val targetPane = panes[active]
        val parent = entry.path.substringBeforeLast('/')
        if (targetPane.container == null && parent.isNotEmpty()) {
            navigateTo(parent, targetPane)
        } else {
            dialogMessage = entry.path
        }
    }

    private fun handlePanelBack() {
        val pane = panes[active]
        val now = kotlin.system.getTimeMillis()
        val decision = decideBackAction(false, pane.selected.isNotEmpty(),
            currentPath.isNotEmpty() && roots.none { it.second == currentPath }, lastBack, now)
        lastBack = if (decision == BackDecision.ShowExitToast) now else 0L
        when (decision) {
            BackDecision.ClearSelection -> pane.clear()
            BackDecision.NavigateUp -> goUp()
            BackDecision.ShowExitToast -> dialogMessage = "再按一次返回退出"
            BackDecision.FinishApp -> acquireModule<RouterModule>(RouterModule.MODULE_NAME).closePage()
            else -> Unit
        }
    }

    @Composable
    private fun FileManagerScreen() {
        val paneInset = 8.dp
        BackHandler {
            when {
                showDexSelection -> showDexSelection = false
                showFeatureSheet -> showFeatureSheet = false
                showCompareDialog -> showCompareDialog = false
                showAddRemoteDialog -> showAddRemoteDialog = false
                showRemoteMountsDialog -> showRemoteMountsDialog = false
                hexFile != null -> hexFile = null
                audioFile != null -> audioFile = null
                showSearchDialog -> showSearchDialog = false
                showSmaliDialog -> showSmaliDialog = false
                showApkDialog -> closeAnalyzer()
                showSqliteDialog -> showSqliteDialog = false
                showHttpServerDialog -> showHttpServerDialog = false
                showBookmarksDialog -> showBookmarksDialog = false
                menu != null -> dismissMenu()
                panes[active].pathDraft != null -> panes[active].pathDraft = null
                panes[active].filter != null -> panes[active].filter = null
                else -> handlePanelBack()
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(filePalette.bg),
        ) {
            FileToolbar()
            if (dialogMessage.isNotEmpty()) {
                androidx.compose.runtime.LaunchedEffect(dialogMessage) {
                    kotlinx.coroutines.delay(3200)
                    dialogMessage = ""
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(filePalette.infoSoft)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        dialogMessage,
                        color = filePalette.infoText,
                        fontSize = 12.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { dialogMessage = "" },
                    )
                }
            }
            FilePaneLayout(
                count = panes.size,
                divider = filePalette.line,
                modifier = Modifier.fillMaxWidth().weight(1f),
                bottomBar = { SelectionBar() },
            ) { index, panelModifier ->
                val pane = panes[index]
                Row(panelModifier.fillMaxHeight().pointerInput(index) {
                    awaitPointerEventScope {
                        while (true) {
                            if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) active = index
                        }
                    }
                }) {
                    Box(Modifier.fillMaxHeight().width(2.dp).background(
                        if (active == index) filePalette.accent.copy(alpha = 0.55f) else Color.Transparent
                    ))
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        val visible = pane.visible
                        if (pane.path.isNotEmpty() && roots.none { it.second == pane.path }) {
                            FileRow(FileEntry("..", "", true, 0, 0), false, null, { active = index; goUp() }, {})
                        }
                        if (pane.status.isNotEmpty() || visible.isEmpty()) {
                            Box(Modifier.fillMaxWidth().padding(paneInset), contentAlignment = Alignment.Center) {
                                Text(pane.status.ifEmpty {
                                    stringResource(if (pane.filter.isNullOrBlank()) Res.string.empty_dir else Res.string.search_no_results)
                                }, color = filePalette.text3, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(visible, key = { it.path }) { entry ->
                                FileRow(
                                    entry = entry,
                                    selected = entry.path in pane.selected,
                                    onClick = {
                                        active = index
                                        when (fileTap(pane.multi, clickToSelect && !pane.multi)) {
                                            FileTap.Open -> openEntry(entry)
                                            FileTap.Focus -> pane.setSelection(setOf(entry.path), focusOnly = true)
                                            FileTap.Toggle, FileTap.Range -> pane.select(entry.path, false)
                                        }
                                    },
                                    onDoubleClick = if (clickToSelect && !pane.multi) ({
                                        active = index
                                        openEntry(entry)
                                    }) else null,
                                    onSwipe = { active = index; pane.select(entry.path, true) },
                                    onLongClick = {
                                        active = index
                                        showActions(pane, entry)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
        menu?.let { FileOverlay(it) }
        audioFile?.let { file -> mediaModule()?.let { m -> AudioPlayerDialog(file, m) { audioFile = null } } }
        if (showSearchDialog) {
            FileSearchDialog(
                query = searchQuery, onQuery = { searchQuery = it },
                caseSensitive = searchCaseSensitive, onCaseSensitive = { searchCaseSensitive = it },
                regex = searchRegex, onRegex = { searchRegex = it },
                scope = searchScope, onScope = { showScopeMenu() },
                running = searchRunning, scanned = searchScanned,
                results = searchResults, error = searchError, history = searchHistory,
                onStart = { startSearch(it) }, onStop = { searchRunning = false },
                onResult = { entry -> onSearchResult(entry) },
                onHistory = { searchQuery = it }, onDismiss = { showSearchDialog = false },
            )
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
        if (hexFile != null) {
            HexViewerDialog()
        }
        if (showRemoteMountsDialog) {
            RemoteMountsDialog(
                mounts = remoteMounts,
                onOpen = { mount ->
                    showRemoteMountsDialog = false
                    openMount(mount)
                },
                onRemove = { mount ->
                    remoteMounts = remoteMounts.filter { it.id != mount.id }
                    RemoteMountStore.save(preferences(), remoteMounts)
                    dialogMessage = "已移除挂载 ${mount.displayName}"
                },
                onAdd = { showAddRemoteDialog = true },
                onDismiss = { showRemoteMountsDialog = false },
            )
        }
        if (showAddRemoteDialog) {
            AddRemoteMountDialog(
                onConfirm = { mount ->
                    remoteMounts = remoteMounts + mount
                    RemoteMountStore.save(preferences(), remoteMounts)
                    showAddRemoteDialog = false
                    showRemoteMountsDialog = false
                    openMount(mount)
                },
                onDismiss = { showAddRemoteDialog = false },
            )
        }
        if (showCompareDialog) {
            TextCompareDialog(
                content = compareContent,
                loading = compareLoading,
                status = compareStatus,
                ignoreWhitespace = compareIgnoreWs,
                onIgnoreWhitespace = { compareIgnoreWs = it; reloadCompare() },
                onDismiss = { showCompareDialog = false },
            )
        }
        if (showFeatureSheet) {
            FeatureActionSheet(
                title = featureTitle,
                actions = featureActions,
                onDismiss = { showFeatureSheet = false },
            )
        }
        if (showDexSelection) {
            DexSelectionSheet(
                files = dexSelectionFiles,
                onConfirm = { picked ->
                    showDexSelection = false
                    if (picked.isEmpty()) dialogMessage = "未选择 DEX 文件"
                    else openApkAnalyzer(picked.first())
                },
                onDismiss = { showDexSelection = false },
            )
        }
    }

    @Composable
    private fun SelectionBar() {
        val pane = panes[active]
        Box(Modifier.fillMaxWidth().height(1.dp).background(filePalette.line))
        FileSelectionBar(
            selectedCount = pane.selected.size,
            modifier = Modifier.fillMaxWidth().background(filePalette.card).padding(horizontal = gutter),
            count = { count ->
                Text(stringResource(Res.string.selected_count, count), color = filePalette.text2)
            },
            cancel = { ToolIcon(VectorGlyphs.Close) { pane.clear() } },
            sync = {
                Row(Modifier.clickable {
                    val container = pane.container
                    if (container != null) {
                        openContainer(container.archivePath, container.innerPath, panes[1 - active], container.originPath)
                    } else if (currentPath.isNotEmpty()) {
                        navigateTo(currentPath, panes[1 - active])
                    }
                }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    VectorIcon(syncGlyph, filePalette.accent, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(Res.string.sync_directory), color = filePalette.accent)
                }
            },
        )
    }

    @Composable
    private fun FileToolbar() {
        val pane = panes[active]
        Row(Modifier.fillMaxWidth().background(filePalette.card), verticalAlignment = Alignment.CenterVertically) {
            val draft = pane.pathDraft
            if (draft != null) {
                ToolIcon(VectorGlyphs.Close) { pane.pathDraft = null }
                Box(Modifier.weight(1f)) {
                    MenuInput(draft, { pane.pathDraft = it }, stringResource(Res.string.file_path_input))
                }
                ToolIcon(VectorGlyphs.Check) {
                    val path = pane.pathDraft.orEmpty().trim()
                    pane.pathDraft = null
                    if (path.isNotBlank()) navigateTo(path, pane)
                }
                return@Row
            }
            ToolIcon(VectorGlyphs.Menu) { menu = FileMenu.Drawer }
            ToolIcon(VectorGlyphs.ChevronLeft) { goUp() }
            Box(Modifier.weight(1f)) {
                val filter = pane.filter
                if (filter == null) PathBar() else MenuInput(filter, {
                    pane.clear()
                    pane.filter = it
                }, stringResource(MenuLabels.filter))
            }
            if (pane.filter != null) {
                ToolIcon(VectorGlyphs.Close) { pane.filter = null }
            } else {
                if (pagerData.pageViewWidth >= 600f && pane.container == null) {
                    ToolIcon(VectorGlyphs.Edit) { pane.pathDraft = pane.path }
                }
                ToolIcon(VectorGlyphs.Search) { openSearch() }
                if (pagerData.pageViewWidth >= 600f) ToolIcon(sortGlyph) { menu = FileMenu.Sort }
                ToolIcon(VectorGlyphs.Plus) {
                    if (pane.container == null && pane.path.isNotEmpty()) menu = FileMenu.CreateFolder(pane.path)
                }
                ToolIcon(VectorGlyphs.More) { menu = FileMenu.More }
            }
        }
    }

    @Composable
    private fun FileOverlay(state: FileMenu) {
        val pane = panes[active]
        val labels = Res.string
        val title = when (state) {
            is FileMenu.PreviewLoading -> state.name
            is FileMenu.Apk -> stringResource(labels.apk_details_title)
            is FileMenu.SignatureDetails -> stringResource(labels.apk_signature_details_title)
            FileMenu.Drawer -> "FileHarbor"
            FileMenu.More -> stringResource(labels.more)
            FileMenu.Sort -> stringResource(labels.sort)
            is FileMenu.CreateFolder -> stringResource(MenuLabels.create)
            FileMenu.Theme -> stringResource(labels.settings_dark_mode)
            is FileMenu.Actions -> if (state.batch) stringResource(labels.selected_count, state.files.size) else state.files.first().name
            is FileMenu.Confirm -> if (state.request.batch && state.request.operation == Operation.Rename)
                stringResource(labels.batch_rename) else stringResource(state.request.operation.label)
            is FileMenu.Running -> "${state.title}  ${state.index}/${state.total}"
            is FileMenu.Conflict -> stringResource(labels.transfer_conflict_title)
            is FileMenu.Detail -> state.file.name
            is FileMenu.RegularFile -> state.file.name
            is FileMenu.CompressOptions -> stringResource(labels.archive_compress)
            is FileMenu.ExtractPassword -> stringResource(labels.archive_extract)
            is FileMenu.SearchScope -> stringResource(labels.search_scope_picker_title)
            is FileMenu.BatchProcess -> stringResource(MenuLabels.batchProcess)
        }
        val options = when (state) {
            FileMenu.Drawer -> roots.map { (label, path) ->
                MenuOption(label, VectorGlyphs.Folder, selected = pane.path == path) { navigateTo(path) }
            } + listOf(
                MenuOption(stringResource(labels.storage_access_choose_folder), VectorGlyphs.Folder) { pickDirectory() },
                MenuOption(stringResource(MenuLabels.bookmarks), VectorGlyphs.Bookmark) { openBookmarks() },
                MenuOption(stringResource(labels.drawer_ftp_mounts), VectorGlyphs.Share) { showRemoteMountsDialog = true },
                MenuOption(stringResource(labels.drawer_download), VectorGlyphs.Download) {
                    acquireModule<RouterModule>(RouterModule.MODULE_NAME).openPage("fileharbor_download")
                },
                MenuOption(stringResource(labels.network_share_title), VectorGlyphs.Share) { openHttpServerDialog() },
                MenuOption(stringResource(MenuLabels.signature), VectorGlyphs.Lock) {
                    acquireModule<RouterModule>(RouterModule.MODULE_NAME).openPage("fileharbor_signature_manager")
                },
                MenuOption(stringResource(labels.settings_dark_mode), VectorGlyphs.Settings) { menu = FileMenu.Theme },
                MenuOption(stringResource(labels.quick_text_editor_title), VectorGlyphs.Edit) {
                    acquireModule<RouterModule>(RouterModule.MODULE_NAME).openPage("fileharbor_text_editor")
                },
                MenuOption(stringResource(MenuLabels.scan), VectorGlyphs.Search) { startScan() },
                MenuOption(stringResource(MenuLabels.smali), VectorGlyphs.File) { showSmaliDialog = true; smaliResult = "" },
                MenuOption(stringResource(labels.about_title), VectorGlyphs.File) {
                    dialogMessage = "FileHarbor OHOS · ${getString(labels.about_app)}"
                },
            )
            FileMenu.Theme -> Appearance.entries.map { mode ->
                MenuOption(stringResource(mode.label), if (OhosTheme.appearance == mode) VectorGlyphs.Check else VectorGlyphs.Settings, selected = OhosTheme.appearance == mode) {
                    OhosTheme.choose(mode, preferences())
                }
            }
            FileMenu.More -> listOfNotNull(
                MenuOption(stringResource(labels.select_all), VectorGlyphs.Check) {
                    pane.setSelection(pane.visible.map { it.path }.toSet())
                },
                MenuOption(stringResource(MenuLabels.invert), VectorGlyphs.Check) {
                    pane.setSelection(pane.visible.map { it.path }.toSet() - pane.selected)
                },
                MenuOption(stringResource(labels.file_path_input), VectorGlyphs.Edit) {
                    if (pane.container == null) pane.pathDraft = pane.path
                    else dialogMessage = getString(Res.string.copy_current_path) + ": " + pane.path
                },
                MenuOption(stringResource(labels.sort), sortGlyph) { menu = FileMenu.Sort },
                MenuOption(stringResource(labels.settings_desktop_click_to_select), VectorGlyphs.Settings,
                    selected = clickToSelect) {
                    clickToSelect = !clickToSelect
                    panes.forEach { it.clear() }
                    savePanelState()
                },
                MenuOption(stringResource(labels.settings_show_hidden_files), VectorGlyphs.File,
                    selected = showHiddenFiles) {
                    showHiddenFiles = !showHiddenFiles
                    panes.forEach { it.keepVisibleSelection() }
                    savePanelState()
                },
                MenuOption(stringResource(labels.settings_auto_load_all_dex), VectorGlyphs.Android,
                    selected = autoLoadAllDex) {
                    autoLoadAllDex = !autoLoadAllDex
                    savePanelState()
                },
                MenuOption(stringResource(labels.dex_search_case_sensitive), VectorGlyphs.Search,
                    selected = pane.sortCaseSensitive) {
                    pane.sortCaseSensitive = !pane.sortCaseSensitive
                },
                MenuOption(stringResource(labels.dex_search_regex), VectorGlyphs.Search,
                    selected = pane.sortRegex) {
                    pane.sortRegex = !pane.sortRegex
                },
                MenuOption(stringResource(labels.download_center_refresh), syncGlyph) { refreshPane(pane) },
                MenuOption(stringResource(labels.copy_absolute_path), copyGlyph) { copyPath(pane.path) },
                MenuOption(stringResource(MenuLabels.bookmarks), VectorGlyphs.Bookmark) { openBookmarks() },
                if (pane.selected.isNotEmpty() && pane.container == null && !isRemotePath(pane.path)) {
                    MenuOption(stringResource(MenuLabels.batchProcess), syncGlyph) { openBatchProcess() }
                } else null,
            )
            FileMenu.Sort -> listOf(
                SortField.NAME to labels.sort_by_name, SortField.SIZE to labels.sort_by_size,
                SortField.LAST_MODIFIED to labels.sort_by_time,
            ).map { (field, resource) ->
                val selected = sortConfig.field == field
                val descending = sortConfig.order == SortOrder.DESCENDING
                val arrow = if (!selected) "" else if (descending) " ↓" else " ↑"
                MenuOption(stringResource(resource) + arrow, if (selected) VectorGlyphs.Check else sortGlyph,
                    selected = selected) {
                    // 全局排序流：同字段切换升降序，重排两个面板
                    sortConfig = SortConfig(field, if (selected && !descending) SortOrder.DESCENDING else SortOrder.ASCENDING)
                    panes.forEach { it.anchor = null }
                    savePanelState()
                }
            }
            is FileMenu.Actions -> fileOptions(state)
            is FileMenu.RegularFile -> regularFileOptions(state.file)
            else -> emptyList()
        }
        val summary = when (state) {
            is FileMenu.Actions -> if (state.batch) null else state.files.first().let {
                if (it.isDir) stringResource(labels.type_folder) else formatSize(it.size)
            }
            is FileMenu.Confirm -> if (state.request.batch) stringResource(labels.selected_count, state.request.files.size)
                else state.request.files.first().name
            is FileMenu.Conflict -> stringResource(labels.transfer_conflict_message)
            else -> null
        }
        FileMenuSurface(state, title, summary, options, ::dismissMenu, ::executeOperation, ::confirmCreateDir,
            ::browseApk, ::showApkFeatures, ::copyField, ::openSignature, ::closeSignature,
            ::hashFile, ::listDirForPicker)
    }

    @Composable
    private fun fileOptions(action: FileMenu.Actions): List<MenuOption> {
        val pane = panes[active]
        val container = pane.container
        val entry = action.pressed
        val labels = Res.string
        val currentRemote = resolveRemoteMount(pane.path, remoteMounts)
        if (currentRemote != null) {
            val (mount, _) = currentRemote
            return buildList {
                add(MenuOption(if (action.batch) "批量下载到本地" else "下载到本地", VectorGlyphs.Download) {
                    transferRemoteToLocal(action.files, mount, panes[1 - active])
                })
                if (!action.batch) {
                    add(MenuOption(stringResource(labels.copy_absolute_path), copyGlyph) { copyPath(entry.path) })
                }
                add(MenuOption(stringResource(labels.download_center_refresh), syncGlyph) { refreshPane(pane) })
            }
        }
        if (container != null) {
            val unsupported = stringResource(labels.unsupported_archive_operation)
            return buildList {
                if (!action.batch) {
                    add(MenuOption(stringResource(labels.archive_preview), VectorGlyphs.File) {
                        if (entry.isDir) openContainer(container.archivePath, entry.path, pane, container.originPath)
                        else previewContainerFile(container, entry)
                    })
                    if (!entry.isDir) {
                        if (container.archivePath.substringAfterLast('.').lowercase() in setOf("hap", "hsp")) {
                            val other = panes[1 - active]
                            val source = other.entries.singleOrNull { it.path == other.selected.singleOrNull() && !it.isDir }
                            if (source != null && other.container == null && !isRemotePath(source.path)) {
                                add(MenuOption(stringResource(labels.transfer_conflict_replace) + " · " + source.name, VectorGlyphs.Edit) {
                                    packageJob("replace", container.archivePath, member = entry.path, replacement = source.path)
                                })
                            }
                        }
                        add(MenuOption(stringResource(labels.archive_extract), VectorGlyphs.Archive) {
                            extractContainerEntry(container, entry)
                        })
                    }
                    add(MenuOption(stringResource(labels.copy_absolute_path), copyGlyph) {
                        copyPath("${container.archivePath}/${entry.path}")
                    })
                }
                add(MenuOption(stringResource(labels.rename), VectorGlyphs.Edit, disabledReason = unsupported) {
                    dialogMessage = unsupported
                })
                add(MenuOption(stringResource(labels.move), VectorGlyphs.Folder, disabledReason = unsupported) {
                    dialogMessage = unsupported
                })
                add(MenuOption(stringResource(labels.delete), VectorGlyphs.Trash,
                    destructive = true, disabledReason = unsupported) {
                    dialogMessage = unsupported
                })
            }
        }
        val options = mutableListOf<MenuOption>()
        val otherPane = panes[1 - active]
        val localTarget = otherPane.container == null && !isRemotePath(otherPane.path)
        val comparison = decideCompareAction(entry.path, pane.selected, otherPane.selected, active == 1)
        if (comparison != null && (otherPane.selected.isEmpty() || localTarget)) {
            fun textFile(path: String) = (action.files + otherPane.entries).firstOrNull {
                it.path == path && !it.isDir && it.name.substringAfterLast('.', "").lowercase() in editableTextExtensions
            }
            val left = textFile(comparison.left)
            val right = textFile(comparison.right)
            if (left != null && right != null) {
                options += MenuOption(stringResource(labels.diff_compare), VectorGlyphs.File, selected = true) {
                    startCompare(left, right)
                }
            }
        }
        options += MenuOption(stringResource(labels.archive_compress), VectorGlyphs.Archive) {
            val base = if (action.files.size == 1) action.files.first().name
                else pane.path.substringAfterLast('/').ifBlank { action.files.first().name }
            menu = FileMenu.CompressOptions(action.files, "$base.zip") { name, level ->
                compressEntries(action.files, name, level)
            }
        }
        val archive = action.files.singleOrNull()?.takeIf {
            !it.isDir && it.name.substringAfterLast('.', "").lowercase() in setOf("zip", "apk", "jar", "hap", "hsp")
        }
        if (archive != null) {
            if (!action.batch) options += MenuOption(stringResource(labels.archive_preview), VectorGlyphs.Archive) {
                openContainer(archive.path, "", pane, pane.path)
            }
            options += MenuOption(stringResource(labels.archive_extract), VectorGlyphs.Archive) {
                menu = FileMenu.ExtractPassword(archive) { password -> extractEntry(archive, password) }
            }
        }
        options += MenuOption(stringResource(if (action.batch) labels.batch_rename else labels.rename), VectorGlyphs.Edit) {
            prepareOperation(action, Operation.Rename)
        }
        if (localTarget) {
            options += MenuOption(stringResource(labels.copy), copyGlyph) { prepareOperation(action, Operation.Copy) }
            options += MenuOption(stringResource(labels.move), VectorGlyphs.Folder) { prepareOperation(action, Operation.Move) }
        }
        val otherRemote = resolveRemoteMount(panes[1 - active].path, remoteMounts)
        if (otherRemote != null) {
            options += MenuOption("上传到 ${otherRemote.first.displayName}", VectorGlyphs.Share) {
                transferLocalToRemote(action.files, otherRemote.first, realRemotePath(panes[1 - active].path))
            }
        }
        options += MenuOption(stringResource(labels.details), VectorGlyphs.File) { menu = FileMenu.Detail(entry) }
        options += MenuOption(stringResource(labels.delete), VectorGlyphs.Trash, destructive = true) {
            prepareOperation(action, Operation.Delete)
        }
        if (action.batch) return options
        options += MenuOption(stringResource(labels.copy_current_path), copyGlyph) { copyPath(entry.path) }
        if (!entry.isDir) {
            when (entry.name.substringAfterLast('.', "").lowercase()) {
                "apk", "hap", "hsp" -> {
                    if (entry.name.endsWith(".apk", true)) options += MenuOption(stringResource(labels.apk_details_title), VectorGlyphs.Android) { openApk(entry) }
                    val title = if (entry.name.endsWith(".apk", true)) labels.apk_sign_title else labels.hap_quick_sign
                    options += MenuOption(stringResource(title), VectorGlyphs.Lock) { signPackage(entry) }
                }
                "smali" -> options += MenuOption(stringResource(labels.editor_java_decompile), VectorGlyphs.File) {
                    packageJob("smali", entry.path)
                }
                "png", "jpg", "jpeg", "gif", "webp", "bmp" ->
                    options += MenuOption(stringResource(MenuLabels.photo), VectorGlyphs.Image) { imageInfo(entry) }
                "mp3", "m4a", "wav", "aac", "flac", "ogg" ->
                    options += MenuOption(stringResource(if (audioPlaying) MenuLabels.stop else MenuLabels.play), VectorGlyphs.Play) {
                        if (audioPlaying) toggleAudio(entry) else openAudioPlayer(entry)
                    }
                "db", "sqlite", "sqlite3", "db3" ->
                    options += MenuOption(stringResource(MenuLabels.sqlite), VectorGlyphs.Apps) { openSqliteEditor(entry) }
                "dex" ->
                    options += MenuOption(stringResource(MenuLabels.apk), VectorGlyphs.Android) { showDexActions(entry) }
                "axml", "arsc", "abc" ->
                    options += MenuOption(stringResource(MenuLabels.apk), VectorGlyphs.Android) { openApkAnalyzer(entry) }
            }
        }
        return options
    }

    @Composable
    private fun regularFileOptions(entry: FileEntry): List<MenuOption> {
        val ext = entry.name.substringAfterLast('.', "").lowercase()
        return buildList {
            add(MenuOption("文本方式打开", VectorGlyphs.File) { openTextEditor(entry.path) })
            add(MenuOption("十六进制查看", VectorGlyphs.File) { openHexViewer(entry) })
            if (ext in audioExtensions) {
                add(MenuOption(stringResource(if (audioPlaying) MenuLabels.stop else MenuLabels.play), VectorGlyphs.Play) {
                    if (audioPlaying) toggleAudio(entry) else openAudioPlayer(entry)
                })
            }
        }
    }

    private fun openHexViewer(entry: FileEntry) {
        hexFile = entry
        hexOffset = 0L
        loadHexPage(0L)
    }

    private fun loadHexPage(offset: Long) {
        val path = hexFile?.path.orEmpty()
        val b64 = module()?.readChunk(path, offset.coerceAtLeast(0L), HEX_PAGE_SIZE)
        if (b64 == null) {
            hexStatus = "读取字节失败"
            return
        }
        hexOffset = offset.coerceAtLeast(0L)
        hexPageRaw = runCatching { java.io.File.decodeBase64(b64) }.getOrDefault(ByteArray(0))
        hexRows = hexPageRaw.toList().chunked(16).mapIndexed { index, row ->
            (hexOffset + index * 16L) to row.joinToString(" ") { hex2(it.toInt() and 0xFF) }
        }
        hexStatus = "偏移 0x${hexOffset.toString(16).uppercase()} · ${hexPageRaw.size} 字节"
    }

    @Composable
    private fun HexViewerDialog() {
        val entry = hexFile ?: return
        Box(
            Modifier.fillMaxSize().background(filePalette.scrim).clickable { hexFile = null },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier.padding(20.dp).fillMaxWidth()
                    .background(filePalette.card, RoundedCornerShape(14.dp)).padding(18.dp)
                    .clickable(enabled = false) {},
            ) {
                Text("十六进制 · ${entry.name}", color = filePalette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(hexStatus, color = filePalette.text3, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.height(240.dp).fillMaxWidth()) {
                    items(hexRows, key = { it.first }) { (addr, line) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
                            Text(addr.toString(16).uppercase().padStart(8, '0'), color = filePalette.text3,
                                fontSize = 10.sp, modifier = Modifier.width(62.dp))
                            Text(line, color = filePalette.text, fontSize = 10.sp, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row {
                    DialogButton("上一页", filePalette.well, filePalette.text) {
                        loadHexPage((hexOffset - HEX_PAGE_SIZE).coerceAtLeast(0L))
                    }
                    Spacer(Modifier.width(8.dp))
                    DialogButton("下一页", filePalette.accentSoft, filePalette.accentText) {
                        if (hexPageRaw.size >= HEX_PAGE_SIZE) loadHexPage(hexOffset + HEX_PAGE_SIZE)
                        else dialogMessage = "已到文件末尾"
                    }
                    Spacer(Modifier.weight(1f))
                    DialogButton("关闭", filePalette.well, filePalette.text) { hexFile = null }
                }
            }
        }
    }

    @Composable
    @OptIn(com.tencent.kuikly.compose.foundation.ExperimentalFoundationApi::class)
    private fun PathBar() {
        val pane = panes[active]
        val path = pane.path
        val compact = pagerData.pageViewWidth < 600f
        val segments = androidx.compose.runtime.remember(path) { splitPathForBreadcrumb(path) }
        val state = rememberLazyListState()
        androidx.compose.runtime.LaunchedEffect(active, path, pagerData.pageViewWidth) {
            if (segments.isNotEmpty()) state.scrollToItem(segments.lastIndex)
        }
        LazyRow(Modifier.fillMaxWidth(), state = state, verticalAlignment = Alignment.CenterVertically) {
            items(segments, key = { it.path }) { segment ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (segment != segments.first()) {
                        Box(Modifier.padding(horizontal = 2.dp)) {
                            VectorIcon(VectorGlyphs.ChevronRight, filePalette.text2.copy(alpha = 0.55f),
                                Modifier.size(if (compact) 14.dp else 16.dp))
                        }
                    }
                    BreadcrumbChip(
                        segment, segment == segments.last(), compact, filePalette, TextStyle(),
                        onSegmentClick = { navigateTo(it, pane) },
                        onSegmentLongPress = { copyPath(it) },
                    )
                }
            }
        }
    }

    @Composable
    @OptIn(com.tencent.kuikly.compose.foundation.ExperimentalFoundationApi::class)
    private fun FileRow(
        entry: FileEntry,
        selected: Boolean,
        onSwipe: (() -> Unit)?,
        onClick: () -> Unit,
        onLongClick: () -> Unit,
        onDoubleClick: (() -> Unit)? = null,
    ) {
        val latestSwipe by rememberUpdatedState(onSwipe)
        val swipe = androidx.compose.runtime.remember(entry.path) { { latestSwipe?.invoke(); Unit } }
        var sliding by androidx.compose.runtime.remember(entry.path) { mutableStateOf(false) }
        FileRowLayout(
            name = entry.name,
            metadata = if (entry.isDir) entry.modifiedLabel else
                listOf(entry.modifiedLabel, formatSize(entry.size)).filter { it.isNotEmpty() }.joinToString("  "),
            nameStyle = TextStyle(color = filePalette.text, fontSize = 15.sp),
            metadataStyle = TextStyle(color = filePalette.text3, fontSize = 11.sp),
            dense = false,
            gap = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .background(when {
                    selected -> filePalette.accentSoft
                    sliding -> filePalette.accentSoft.copy(alpha = 0.35f)
                    else -> filePalette.card
                })
                .fileSelectionGesture(if (onSwipe == null) null else swipe) { sliding = it != 0f }
                .combinedClickable(onClick = onClick, onLongClick = onLongClick, onDoubleClick = onDoubleClick)
                .padding(8.dp),
        ) { iconModifier ->
            VectorIcon(
                glyph = VectorGlyphs.forFile(entry.name, entry.isDir),
                tint = if (entry.isDir) filePalette.accent else filePalette.text2,
                modifier = iconModifier,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(filePalette.line),
        )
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
                    .background(filePalette.card, RoundedCornerShape(14.dp))
                    .padding(20.dp)
                    .clickable(enabled = false) {},
            ) {
                Text("HTTP 文件共享", color = filePalette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("在同网段浏览器访问，支持 GET 浏览/下载、PUT 上传", color = filePalette.text3, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                if (httpServerRunning) {
                    Text("访问地址：$httpServerUrl", color = filePalette.accent, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                } else {
                    Text("端口：$httpServerPort", color = filePalette.text2, fontSize = 13.sp)
                }
                Spacer(Modifier.height(12.dp))
                Row {
                    DialogButton(
                        if (httpServerRunning) "停止 HTTP" else "启动 HTTP",
                        if (httpServerRunning) filePalette.dangerSoft else filePalette.accent,
                        if (httpServerRunning) filePalette.dangerText else filePalette.onAccent,
                    ) { toggleHttpServer() }
                    Spacer(Modifier.width(8.dp))
                    DialogButton("关闭", filePalette.well, filePalette.text) { showHttpServerDialog = false }
                }
                Spacer(Modifier.height(16.dp))
                Text("FTP 文件共享", color = filePalette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("基于 @ohos/ftp-srv，匿名登录，支持上传/下载/目录管理", color = filePalette.text3, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                if (ftpServerRunning) {
                    Text("访问地址：$ftpServerUrl", color = filePalette.accent, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                } else {
                    Text("端口：$ftpServerPort（被动模式 $ftpServerPort+1 ~ $ftpServerPort+9）", color = filePalette.text2, fontSize = 13.sp)
                }
                Spacer(Modifier.height(12.dp))
                DialogButton(
                    if (ftpServerRunning) "停止 FTP" else "启动 FTP",
                    if (ftpServerRunning) filePalette.dangerSoft else filePalette.accent,
                    if (ftpServerRunning) filePalette.dangerText else filePalette.onAccent,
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
                    .background(filePalette.card, RoundedCornerShape(14.dp))
                    .padding(20.dp)
                    .clickable(enabled = false) {},
            ) {
                Text("书签 (${bookmarks.size})", color = filePalette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                if (bookmarks.isEmpty()) {
                    Text("暂无书签，点击下方按钮收藏当前目录", color = filePalette.text3, fontSize = 12.sp)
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
                                Text(name, color = filePalette.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(path, color = filePalette.text3, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .background(filePalette.dangerSoft, RoundedCornerShape(6.dp))
                                    .clickable { removeBookmark(path) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                            ) {
                                Text("删除", color = filePalette.dangerText, fontSize = 11.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row {
                    DialogButton("收藏当前目录", filePalette.accent, filePalette.onAccent) {
                        if (currentPath.isNotEmpty()) {
                            addBookmark(currentPath, currentPath.substringAfterLast('/').ifEmpty { currentPath })
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    DialogButton("关闭", filePalette.well, filePalette.text) { showBookmarksDialog = false }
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
                    .background(filePalette.card, RoundedCornerShape(14.dp))
                    .padding(18.dp)
                    .clickable(enabled = false) {},
            ) {
                Text("SQLite 编辑", color = filePalette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(sqliteResultMessage, color = filePalette.text3, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                if (sqliteTables.isNotEmpty()) {
                    Text("表：${sqliteTables.joinToString(", ")}", color = filePalette.text2, fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(8.dp))
                }
                TextField(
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
                                color = filePalette.text,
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
                    DialogButton("执行 SQL", filePalette.accent, filePalette.onAccent) { runSqliteSql() }
                    Spacer(Modifier.width(8.dp))
                    DialogButton("导出保存", filePalette.accentSoft, filePalette.accent) { exportSqlite() }
                    Spacer(Modifier.width(8.dp))
                    DialogButton("关闭", filePalette.well, filePalette.text) { showSqliteDialog = false }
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
                .clickable { closeAnalyzer() },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .background(filePalette.card, RoundedCornerShape(14.dp))
                    .padding(18.dp)
                    .clickable(enabled = false) {},
            ) {
                val isAbc = apkFilePath.endsWith(".abc", ignoreCase = true)
                Text(
                    if (isAbc) "ABC 方舟字节码" else apkViewerTitle,
                    color = filePalette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(apkSummary, color = filePalette.accent, fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                if (isAbc) {
                    if (abcStatus.isNotEmpty()) {
                        Text(abcStatus, color = filePalette.text2, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(6.dp))
                    }
                    Row {
                        DialogButton(
                            if (abcHexMode) "反汇编" else "Hex 补丁",
                            if (abcHexMode) filePalette.accentSoft else filePalette.well,
                            if (abcHexMode) filePalette.accent else filePalette.text,
                            modifier = Modifier.weight(1f),
                        ) {
                            abcHexMode = !abcHexMode
                            if (abcHexMode) {
                                if (abcHexRows.isEmpty()) loadAbcHexPage(0L)
                                if (abcMethods.isEmpty()) queryAbcMethods("")
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        DialogButton("导出 .pa", filePalette.accentSoft, filePalette.accent, modifier = Modifier.weight(1f)) {
                            exportAbcPa()
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (abcHexMode) {
                        AbcHexPatchView()
                        Spacer(Modifier.height(8.dp))
                    } else {
                        TextField(
                            value = abcFilter,
                            onValueChange = { abcFilter = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text("过滤方法名/包名，留空看方法清单") },
                        )
                        Spacer(Modifier.height(8.dp))
                        Row {
                            DialogButton("过滤", filePalette.accent, filePalette.onAccent, modifier = Modifier.weight(1f)) {
                                queryAbc(abcFilter)
                            }
                            Spacer(Modifier.width(6.dp))
                            DialogButton("方法偏移", filePalette.accentSoft, filePalette.accent, modifier = Modifier.weight(1f)) {
                                abcHexMode = true
                                if (abcHexRows.isEmpty()) loadAbcHexPage(0L)
                                queryAbcMethods(abcFilter)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                } else if (apkClasses.isNotEmpty()) {
                    var query by remember(apkFilePath) { mutableStateOf("") }
                    val matches = remember(apkClasses, query) {
                        val needle = query.trim().replace('.', '/')
                        if (needle.isEmpty()) apkClasses else apkClasses.filter { it.contains(needle, ignoreCase = true) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextField(query, { query = it }, Modifier.weight(1f), singleLine = true,
                            placeholder = { Text(stringResource(Res.string.search), color = filePalette.text2) })
                        Spacer(Modifier.width(inset))
                        DialogButton(if (apkSmaliMode) "切 dexdump" else "切 smali", filePalette.well, filePalette.text) {
                            apkSmaliMode = !apkSmaliMode
                            if (apkLastDescriptor.isNotEmpty()) disasmClass(apkLastDescriptor)
                        }
                    }
                    Spacer(Modifier.height(inset))
                    LazyColumn(modifier = Modifier.height(140.dp).fillMaxWidth()) {
                        items(matches) { cls ->
                            Row(Modifier.fillMaxWidth().padding(vertical = inset / 2), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    cls, color = filePalette.text, fontSize = body.fontSize,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).clickable { disasmClass(cls) }.padding(vertical = inset),
                                )
                                DialogButton(
                                    stringResource(if (javaPending == cls) Res.string.dex_decompiling else Res.string.editor_java_decompile),
                                    filePalette.accentSoft, filePalette.accent,
                                ) { viewJava(cls) }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                LazyColumn(modifier = Modifier.weight(1f, fill = false).fillMaxWidth()) {
                    items(apkOutput.split("\n")) { line ->
                        Text(line, color = filePalette.text2, fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row {
                    if (isAbc) {
                        DialogButton("方法清单", filePalette.accentSoft, filePalette.accent, modifier = Modifier.weight(1f)) {
                            abcFilter = ""
                            queryAbc("")
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    DialogButton("关闭", filePalette.well, filePalette.text, modifier = Modifier.weight(1f)) {
                        closeAnalyzer()
                    }
                }
            }
        }
    }

    @Composable
    private fun AbcHexPatchView() {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (abcHexStatus.isNotEmpty()) {
                Text(abcHexStatus, color = filePalette.infoText, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextField(
                    value = abcHexJump,
                    onValueChange = { abcHexJump = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = { Text("跳转地址(hex)") },
                )
                Spacer(Modifier.width(6.dp))
                DialogButton("跳转", filePalette.well, filePalette.text) {
                    abcHexJump.trim().toLongOrNull(16)?.let { jumpAbcHex(it) }
                }
                Spacer(Modifier.width(6.dp))
                DialogButton("保存(${abcHexPatchCount})", filePalette.accent, filePalette.onAccent) {
                    saveAbcHexPatches()
                }
            }
            Spacer(Modifier.height(6.dp))
            if (abcMethods.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextField(
                        value = abcMethodFilter,
                        onValueChange = { abcMethodFilter = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text("过滤方法名/包名") },
                    )
                    Spacer(Modifier.width(6.dp))
                    DialogButton("过滤", filePalette.well, filePalette.text) { queryAbcMethods(abcMethodFilter) }
                }
                Text(abcMethodStatus, color = filePalette.text3, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                LazyColumn(modifier = Modifier.height(100.dp).fillMaxWidth()) {
                    items(abcMethods, key = { "${it.descriptor}:${it.name}:${it.codeOff}" }) { m ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable(enabled = m.codeOff > 0L) { jumpAbcHex(m.codeOff) },
                        ) {
                            Text("${m.name} @${m.descriptor}", color = filePalette.text, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (m.codeOff > 0L) "codeOff=0x${hexAddr(m.codeOff)} len=${m.codeLen} insns=${m.insns}" else "无字节码",
                                color = filePalette.text3, fontSize = 10.sp, maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            LazyColumn(modifier = Modifier.height(160.dp).fillMaxWidth()) {
                items(abcHexRows, key = { it.first }) { (rowAddr, bytes) ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
                        Text(hexAddr(rowAddr), color = filePalette.text3, fontSize = 10.sp, modifier = Modifier.width(56.dp))
                        for (j in bytes.indices) {
                            val addr = rowAddr + j.toLong()
                            val isSel = addr == abcHexSelected
                            val isMod = abcHexPatches.containsKey(addr)
                            val label = if (isSel && abcHexPending != null) "${abcHexPending}_" else if (bytes[j] < 0) "??" else hex2(bytes[j])
                            Box(
                                modifier = Modifier
                                    .width(26.dp)
                                    .background(
                                        if (isSel) filePalette.accentSoft
                                        else if (isMod) filePalette.dangerSoft
                                        else filePalette.card,
                                    )
                                    .clickable { abcHexSelected = addr; abcHexPending = null },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    label,
                                    color = if (isSel) filePalette.accent else if (isMod) filePalette.dangerText else filePalette.text,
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
                                filePalette.well,
                                filePalette.text,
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
                    .background(filePalette.card, RoundedCornerShape(14.dp))
                    .padding(18.dp)
                    .clickable(enabled = false) {},
            ) {
                Text("smali 汇编 → DEX（dexlib-oxide）", color = filePalette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = smaliText,
                    onValueChange = { smaliText = it },
                    maxLines = 8,
                )
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = smaliOutName,
                    onValueChange = { smaliOutName = it },
                    singleLine = true,
                    placeholder = { Text("输出 DEX 文件名") },
                )
                Spacer(Modifier.height(8.dp))
                Text(smaliResult, color = filePalette.accent, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(10.dp))
                Row {
                    DialogButton("汇编生成", filePalette.accent, filePalette.onAccent) { assembleSmali() }
                    Spacer(Modifier.width(8.dp))
                    DialogButton("关闭", filePalette.well, filePalette.text) { showSmaliDialog = false }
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
            contentAlignment = Alignment.Center,
            modifier = modifier
                .background(bg, RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 9.dp),
        ) {
            Text(label, color = fg, fontSize = 13.sp)
        }
    }

}

private const val ABC_HEX_COLS = 8
private const val HEX_PAGE_SIZE = 4096

private data class AbcMethodEntry(
    val name: String,
    val descriptor: String,
    val codeOff: Long,
    val codeLen: Long,
    val insns: Int,
)
