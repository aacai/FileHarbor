package zhiqiu.app.fileharbor.ohos.filemanager

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.tencent.kuikly.compose.foundation.Image
import com.tencent.kuikly.compose.foundation.background
import com.tencent.kuikly.compose.foundation.clickable
import com.tencent.kuikly.compose.coil3.rememberAsyncImagePainter
import com.tencent.kuikly.compose.foundation.layout.*
import com.tencent.kuikly.compose.foundation.lazy.LazyColumn
import com.tencent.kuikly.compose.foundation.text.BasicText
import zhiqiu.app.fileharbor.ohos.TextField
import com.tencent.kuikly.compose.foundation.shape.RoundedCornerShape
import com.tencent.kuikly.compose.ui.Alignment
import com.tencent.kuikly.compose.ui.Modifier

import com.tencent.kuikly.compose.ui.draw.clip
import com.tencent.kuikly.compose.ui.graphics.Color
import com.tencent.kuikly.compose.ui.platform.LocalDensity
import com.tencent.kuikly.compose.ui.text.TextStyle
import com.tencent.kuikly.compose.ui.text.font.FontWeight
import com.tencent.kuikly.compose.ui.text.style.TextOverflow
import com.tencent.kuikly.compose.ui.unit.dp
import com.tencent.kuikly.compose.ui.unit.sp
import fileharbor.shared.generated.resources.Res
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.ohos.icons.VectorGlyph
import zhiqiu.app.fileharbor.ohos.icons.VectorGlyphs
import zhiqiu.app.fileharbor.ohos.icons.VectorIcon
import zhiqiu.app.fileharbor.ui.screen.filelist.FileActionGrid
import zhiqiu.app.fileharbor.ohos.OhosTheme
import zhiqiu.app.fileharbor.ui.screen.filelist.DefaultRenameTemplate
import zhiqiu.app.fileharbor.ui.screen.filelist.isChildName

internal fun formatSize(size: Long): String = when {
    size < 1024 -> "$size B"
    size < 1024 * 1024 -> "${size / 1024} KB"
    size < 1024L * 1024 * 1024 -> "${size / (1024 * 1024)} MB"
    else -> "${size / (1024L * 1024 * 1024)} GB"
}

internal val filePalette get() = OhosTheme.colors
internal val sortGlyph = VectorGlyph(listOf("M3 5h14M3 10h10M3 15h6"))
internal val syncGlyph = VectorGlyph(listOf("M3 7h14l-4-4M17 13H3l4 4"))
internal val copyGlyph = VectorGlyph(listOf("M7 7h10v10H7zM3 13V3h10"))

internal sealed interface FileMenu {
    data class PreviewLoading(val name: String) : FileMenu
    data class Apk(
        val file: FileEntry,
        val info: ApkOverview? = null,
        val error: String? = null,
    ) : FileMenu
    data class SignatureDetails(val schemes: List<String>, val appName: String) : FileMenu
    data object Drawer : FileMenu
    data object More : FileMenu
    data object Sort : FileMenu
    data class CreateFolder(val parent: String) : FileMenu
    data object Theme : FileMenu
    data class Actions(val files: List<FileEntry>, val batch: Boolean, val pressed: FileEntry) : FileMenu
    data class Confirm(val request: FileRequest) : FileMenu
    data class Running(val title: String, val name: String, val index: Int, val total: Int, val stop: () -> Unit) : FileMenu
    data class Conflict(
        val name: String, val parent: String, val hasMore: Boolean,
        val canReplace: Boolean = false,
        val choose: (ConflictChoice, Boolean) -> Unit,
    ) : FileMenu
    data class Detail(val file: FileEntry) : FileMenu
    data class RegularFile(val file: FileEntry) : FileMenu
    data class CompressOptions(
        val files: List<FileEntry>,
        val defaultName: String,
        val confirm: (String, Int) -> Unit,
    ) : FileMenu
    data class ExtractPassword(val file: FileEntry, val confirm: (String?) -> Unit) : FileMenu
    data class SearchScope(
        val initialPath: String,
        val select: (String) -> Unit,
    ) : FileMenu
    data class BatchProcess(
        val paneIndex: Int,
        val otherPath: String,
        val currentPath: String,
        val start: (String, String, Boolean, Boolean) -> Unit,
    ) : FileMenu
}

internal object MenuLabels {
    val operationSummary = StringResource("%1\$s · %2\$d/%3\$d", "%1\$s · 已完成 %2\$d/%3\$d 项")
    val invalidDestination = StringResource("Choose a different destination folder", "请在另一窗格选择有效的目标文件夹")
    val stopAfter = StringResource("Stop after this item", "完成当前项后停止")
    val stopping = StringResource("Stopping…", "正在停止…")
    val destination = StringResource("Destination", "目标目录")
    val invert = StringResource("Invert selection", "反选")
    val bookmarks = StringResource("Bookmarks", "书签")
    val signature = StringResource("Signatures", "签名管理")
    val scan = StringResource("Scan QR code", "扫码")
    val smali = StringResource("Smali", "Smali")
    val photo = StringResource("Image info", "图片信息")
    val stop = StringResource("Stop playback", "停止播放")
    val play = StringResource("Play audio", "播放音频")
    val sqlite = StringResource("SQLite editor", "SQLite 编辑")
    val apk = StringResource("APK/DEX analysis", "APK/DEX 分析")
    val filter = StringResource("Filter this folder", "筛选当前目录")
    val create = StringResource("New folder", "新建文件夹")
    val otherPane = StringResource("Other panel", "对侧面板目录")
    val currentFolder = StringResource("Current folder", "当前目录")
    val customFolder = StringResource("Custom folder", "自定义目录")
    val conflictPolicy = StringResource("Conflict policy", "冲突策略")
    val operation = StringResource("Operation", "操作")
    val compressionLevel = StringResource("Compression level", "压缩级别")
    val batchProcess = StringResource("Batch process", "批量处理")
}

internal data class MenuOption(
    val label: String,
    val glyph: VectorGlyph,
    val destructive: Boolean = false,
    val selected: Boolean = false,
    val disabledReason: String? = null,
    val invoke: () -> Unit,
)

internal val gutter = 12.dp
internal val inset = 8.dp
private val target = 44.dp
private val icon = 20.dp
internal val body get() = TextStyle(color = filePalette.text, fontSize = 14.sp)
internal val heading get() = body.copy(fontWeight = FontWeight.SemiBold)
internal val muted get() = body.copy(color = filePalette.text2, fontSize = 12.sp)
private val corner = RoundedCornerShape(8.dp)
private val maxPaper = 520.dp
private val drawerWidth = 288.dp
private val minColumn = 132.dp

@Composable
internal fun ToolIcon(glyph: VectorGlyph, onClick: () -> Unit) {
    Box(Modifier.size(target).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        VectorIcon(glyph, filePalette.text, Modifier.size(icon))
    }
}

@Composable
internal fun MenuInput(value: String, onChange: (String) -> Unit, hint: String) {
    TextField(value, onChange, singleLine = true, textStyle = body) {
        BasicText(hint, style = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun OptionRow(option: MenuOption, modifier: Modifier, close: () -> Unit, centered: Boolean = false) {
    val color = when {
        option.disabledReason != null -> filePalette.text3
        option.destructive -> filePalette.dangerText
        option.selected -> filePalette.accentText
        else -> filePalette.text
    }
    Box(
        modifier.background(if (option.selected) filePalette.accentSoft else filePalette.card, corner)
            .clickable(enabled = option.disabledReason == null) { close(); option.invoke() }.heightIn(min = target).padding(inset),
        contentAlignment = if (centered) Alignment.Center else Alignment.CenterStart,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            VectorIcon(option.glyph, color, Modifier.size(icon))
            Spacer(Modifier.width(inset))
            BasicText(option.label, modifier = Modifier.weight(1f, fill = false), style = body.copy(color = color),
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun FileMenuSurface(
    menu: FileMenu,
    title: String,
    summary: String?,
    options: List<MenuOption>,
    close: () -> Unit,
    execute: (FileRequest, String) -> Unit,
    createFolder: (String, String) -> Unit,
    browseApk: (FileMenu.Apk) -> Unit,
    analyzeApk: (FileMenu.Apk) -> Unit = {},
    copyField: (String) -> Unit = {},
    openSignature: (FileMenu.SignatureDetails) -> Unit = {},
    dismissSignature: () -> Unit = {},
    hashFile: (String, (String?, String?, String?) -> Unit) -> Unit = { _, cb -> cb(null, null, null) },
    listDir: (String, (List<FileEntry>) -> Unit) -> Unit = { _, cb -> cb(emptyList()) },
) {
    val drawer = menu == FileMenu.Drawer
    val popup = menu == FileMenu.More || menu == FileMenu.Sort
    val alignment = when {
        drawer -> Alignment.CenterStart
        popup -> Alignment.TopEnd
        else -> Alignment.Center
    }
    Box(Modifier.fillMaxSize(), contentAlignment = alignment) {
        Box(Modifier.fillMaxSize().background(filePalette.scrim).clickable(onClick = close))
        val frame = when {
            drawer -> Modifier.width(drawerWidth).fillMaxHeight()
            popup -> Modifier.padding(top = target, end = inset).width(drawerWidth)
            else -> Modifier.padding(gutter).widthIn(max = maxPaper).fillMaxWidth()
        }
        Column(frame.background(filePalette.card, if (drawer) RoundedCornerShape(0.dp) else corner)
            .padding(gutter)) {
            Row(Modifier.fillMaxWidth().padding(bottom = inset), verticalAlignment = Alignment.CenterVertically) {
                if (menu is FileMenu.Actions) {
                    val file = menu.files.first()
                    Box(Modifier.size(target).background(filePalette.accentSoft, corner), contentAlignment = Alignment.Center) {
                        VectorIcon(if (menu.batch) VectorGlyphs.Check else VectorGlyphs.forFile(file.name, file.isDir),
                            filePalette.accent, Modifier.size(target - inset * 2))
                    }
                    Spacer(Modifier.width(gutter))
                }
                Column(Modifier.weight(1f)) {
                    BasicText(title, style = heading, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (!summary.isNullOrEmpty()) BasicText(summary, style = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (menu !is FileMenu.Running) ToolIcon(VectorGlyphs.Close, close)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(filePalette.line))
            when (menu) {
                is FileMenu.PreviewLoading -> BasicText(stringResource(Res.string.archive_extracting), style = body)
                is FileMenu.Apk -> ApkContent(menu, browseApk, analyzeApk, copyField, openSignature)
                is FileMenu.SignatureDetails -> SignatureDetailsContent(menu, copyField, dismissSignature)
                is FileMenu.CreateFolder -> {
                    var name by remember(menu.parent) { mutableStateOf("") }
                    MenuInput(name, { name = it }, stringResource(MenuLabels.create))
                    Row(Modifier.fillMaxWidth()) {
                        OptionRow(MenuOption(stringResource(Res.string.cancel), VectorGlyphs.Close) {}, Modifier.weight(1f), close, centered = true)
                        if (isChildName(name.trim())) {
                            OptionRow(MenuOption(stringResource(Res.string.confirm), VectorGlyphs.Check) {
                                createFolder(menu.parent, name.trim())
                            }, Modifier.weight(1f), close, centered = true)
                        }
                    }
                }
                is FileMenu.Confirm -> ConfirmOperation(menu.request, close, execute)
                is FileMenu.Conflict -> ConflictOptions(menu)
                is FileMenu.Detail -> DetailContent(menu, copyField, hashFile, close)
                is FileMenu.CompressOptions -> CompressOptionsContent(menu, close)
                is FileMenu.ExtractPassword -> ExtractPasswordContent(menu, close)
                is FileMenu.SearchScope -> SearchScopeContent(menu, listDir, close)
                is FileMenu.BatchProcess -> BatchProcessContent(menu, close)
                is FileMenu.Running -> {
                    var stopping by remember(menu.stop) { mutableStateOf(false) }
                    BasicText(menu.name, style = body, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = gutter))
                    OptionRow(MenuOption(stringResource(if (stopping) MenuLabels.stopping else MenuLabels.stopAfter),
                        VectorGlyphs.Close) { stopping = true; menu.stop() }, Modifier.fillMaxWidth(), {})
                }
                is FileMenu.Actions -> BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val columns = (maxWidth / minColumn / LocalDensity.current.fontScale).toInt().coerceIn(1, 2)
                    LazyColumn(Modifier.fillMaxWidth()) {
                        item {
                            Column(Modifier.fillMaxWidth().padding(top = inset)) {
                                FileActionGrid(options, columns, inset, MenuOption::destructive) { action, cell ->
                                    OptionRow(action, cell, close)
                                }
                            }
                        }
                    }
                }
                else -> LazyColumn(Modifier.fillMaxWidth()) {
                    items(options.size) { OptionRow(options[it], Modifier.fillMaxWidth(), close) }
                }
            }
        }
    }
}

@Composable
private fun ConfirmOperation(request: FileRequest, close: () -> Unit, execute: (FileRequest, String) -> Unit) {
    val files = request.files
    val first = files.first()
    val labels = Res.string
    val deleting = request.operation == Operation.Delete
    val renaming = request.operation == Operation.Rename
    var draft by remember(request) { mutableStateOf(if (request.batch) DefaultRenameTemplate else first.name) }
    val valid = remember(request, draft) { request.valid(draft.trim()) }
    Column(Modifier.fillMaxWidth()) {
        LazyColumn(Modifier.weight(1f, fill = false).fillMaxWidth()) {
            item {
                Column(Modifier.padding(vertical = gutter)) {
                    when {
                        renaming -> {
                            MenuInput(draft, { draft = it }, stringResource(labels.rename))
                            if (request.batch) {
                                BasicText(stringResource(labels.batch_rename_hint), style = muted)
                                files.take(5).forEachIndexed { index, file ->
                                    BasicText(file.name + " → " + request.nameAt(index, draft.trim()),
                                        style = body, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                if (files.size > 5) BasicText(stringResource(labels.batch_rename_more, files.size - 5), style = muted)
                            }
                        }
                        deleting -> {
                            BasicText(if (request.batch) stringResource(labels.delete_selected_confirm, files.size)
                                else stringResource(labels.delete_confirm, first.name), style = body)
                            if (request.batch && files.none { it.isDir }) {
                                BasicText(stringResource(labels.delete_selected_size, formatSize(files.sumOf { it.size })),
                                    style = muted)
                            }
                        }
                        else -> {
                            BasicText(stringResource(MenuLabels.destination), style = muted)
                            BasicText(request.destination, style = body)
                            if (!valid) BasicText(stringResource(MenuLabels.invalidDestination), style = body.copy(color = filePalette.dangerText))
                        }
                    }
                    if (!renaming && request.batch) {
                        files.take(5).forEach { BasicText(it.name, style = muted, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        if (files.size > 5) BasicText(stringResource(labels.batch_rename_more, files.size - 5), style = muted)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            OptionRow(MenuOption(stringResource(labels.cancel), VectorGlyphs.Close) {}, Modifier.weight(1f), close, centered = true)
            if (valid) {
                OptionRow(MenuOption(stringResource(if (renaming) labels.confirm else request.operation.label),
                    if (deleting) VectorGlyphs.Trash else VectorGlyphs.Check, destructive = deleting) {
                    execute(request, draft.trim())
                }, Modifier.weight(1f), close, centered = true)
            }
        }
    }
}

@Composable
private fun ConflictOptions(conflict: FileMenu.Conflict) {
    var remaining by remember(conflict) { mutableStateOf(false) }
    val labels = Res.string
    LazyColumn(Modifier.fillMaxWidth()) {
        item {
            Column {
                BasicText(conflict.parent + "/" + conflict.name, style = body, maxLines = 3, overflow = TextOverflow.Ellipsis)
                if (conflict.hasMore) {
                    OptionRow(MenuOption(stringResource(labels.transfer_conflict_apply_remaining),
                        if (remaining) VectorGlyphs.Check else VectorGlyphs.File, selected = remaining) { remaining = !remaining }, Modifier.fillMaxWidth(), {})
                }
                if (conflict.canReplace) {
                    OptionRow(MenuOption(stringResource(labels.transfer_conflict_replace), syncGlyph,
                        destructive = true) {
                        conflict.choose(ConflictChoice.Replace, remaining)
                    }, Modifier.fillMaxWidth(), {})
                }
                OptionRow(MenuOption(stringResource(labels.transfer_conflict_keep_both), copyGlyph) {
                    conflict.choose(ConflictChoice.KeepBoth, remaining)
                }, Modifier.fillMaxWidth(), {})
                OptionRow(MenuOption(stringResource(labels.transfer_conflict_skip), VectorGlyphs.ChevronRight) {
                    conflict.choose(ConflictChoice.Skip, remaining)
                }, Modifier.fillMaxWidth(), {})
                OptionRow(MenuOption(stringResource(labels.cancel), VectorGlyphs.Close) {
                    conflict.choose(ConflictChoice.Cancel, false)
                }, Modifier.fillMaxWidth(), {})
            }
        }
    }
}

internal data class ApkOverview(
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val schemes: List<String>,
    val dexCount: Int,
    val libraryCount: Int,
    val hasResources: Boolean = false,
    val architectures: String = "",
    val appName: String = "",
    val minSdk: Int = -1,
    val targetSdk: Int = -1,
    val permissions: Int = -1,
    val apkSize: Long = 0L,
    val dexFiles: List<String> = emptyList(),
    val iconDataUri: String? = null,
)

private sealed interface RowItem {
    data class Text(val label: String, val value: String) : RowItem
    data object Signature : RowItem
}

private val labelColumn = 72.dp
private val signedGreen = Color(0xFF4CAF50)
private val signedRed = Color(0xFFF44336)

@Composable
private fun CopyableItem(label: String, value: String, copy: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { copy(value) }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(label, modifier = Modifier.width(labelColumn), style = muted)
        BasicText(value, modifier = Modifier.weight(1f), style = body, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ColumnScope.ApkContent(
    state: FileMenu.Apk,
    browse: (FileMenu.Apk) -> Unit,
    analyze: (FileMenu.Apk) -> Unit,
    copy: (String) -> Unit,
    openSignature: (FileMenu.SignatureDetails) -> Unit,
) {
    val info = state.info
    val labels = Res.string
    if (state.error != null || info == null) {
        Box(Modifier.fillMaxWidth().padding(gutter), contentAlignment = Alignment.Center) {
            BasicText(state.error ?: stringResource(labels.apk_loading_info), style = body)
        }
        return
    }
    var copied by remember(state.file.path) { mutableStateOf(false) }
    val onCopy: (String) -> Unit = { value -> copy(value); copied = true }
    Row(verticalAlignment = Alignment.CenterVertically) {
        val uri = info.iconDataUri
        if (uri != null) {
            Image(
                painter = rememberAsyncImagePainter(uri),
                contentDescription = null,
                modifier = Modifier.size(48.dp).clip(corner),
            )
            Spacer(Modifier.width(16.dp))
        } else {
            Box(Modifier.size(48.dp).background(filePalette.accentSoft, corner), contentAlignment = Alignment.Center) {
                VectorIcon(VectorGlyphs.forFile(state.file.name, false), filePalette.accent, Modifier.size(32.dp))
            }
            Spacer(Modifier.width(16.dp))
        }
        BasicText(info.appName.ifBlank { state.file.name }, modifier = Modifier.weight(1f),
            style = heading, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (copied) {
            Spacer(Modifier.width(inset))
            BasicText(stringResource(labels.copied_to_clipboard), style = muted)
        }
    }
    Spacer(Modifier.height(12.dp))
    val unknown = stringResource(labels.type_unknown)
    val versionText = when {
        info.versionName.isNotBlank() && info.versionCode > 0 -> "${info.versionName} (${info.versionCode})"
        info.versionName.isNotBlank() -> info.versionName
        info.versionCode > 0 -> info.versionCode.toString()
        else -> unknown
    }
    val beforeSignature = listOf(
        stringResource(labels.apk_size) to formatSize(if (info.apkSize > 0) info.apkSize else state.file.size),
        stringResource(labels.apk_package) to info.packageName,
        stringResource(labels.apk_version) to versionText,
        stringResource(labels.apk_target_sdk) to (info.targetSdk.takeIf { it > 0 }?.toString() ?: unknown),
        stringResource(labels.apk_min_sdk) to (info.minSdk.takeIf { it > 0 }?.toString() ?: unknown),
    ).filter { it.second.isNotBlank() }
    val afterSignature = listOf(
        stringResource(labels.apk_permissions).takeIf { info.permissions > 0 } to
            (info.permissions.takeIf { it > 0 }?.toString() ?: ""),
        stringResource(labels.architectures).takeIf { info.architectures.isNotBlank() } to info.architectures,
        "DEX" to buildString {
            append(info.dexCount)
            if (info.dexFiles.isNotEmpty()) {
                append(" · ")
                append(info.dexFiles.take(4).joinToString())
                if (info.dexFiles.size > 4) append(" …")
            }
        },
        stringResource(labels.native_libraries) to info.libraryCount.toString(),
    ).filter { it.first != null && it.second.isNotBlank() }.map { it.first!! to it.second }
    val signed = info.schemes.isNotEmpty()
    val rows = beforeSignature.map { RowItem.Text(it.first, it.second) } +
        RowItem.Signature + afterSignature.map { RowItem.Text(it.first, it.second) }

    LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 280.dp)) {
        items(rows.size) { index ->
            when (val row = rows[index]) {
                is RowItem.Text -> CopyableItem(row.label, row.value, onCopy)
                RowItem.Signature -> Row(
                    Modifier.fillMaxWidth().then(if (signed) Modifier.clickable {
                        openSignature(FileMenu.SignatureDetails(info.schemes, info.appName.ifBlank { state.file.name }))
                    } else Modifier).padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(stringResource(labels.apk_signature_status), modifier = Modifier.width(labelColumn), style = muted)
                    Box(Modifier.size(8.dp).background(if (signed) signedGreen else signedRed, RoundedCornerShape(50)))
                    Spacer(Modifier.width(6.dp))
                    BasicText(
                        if (signed) info.schemes.joinToString(" / ") else stringResource(labels.apk_signature_unsigned),
                        style = body.copy(color = if (signed) signedGreen else signedRed),
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth()) {
        OptionRow(MenuOption(stringResource(labels.apk_features), VectorGlyphs.Android) {
            analyze(state)
        }, Modifier.weight(1f), {}, centered = true)
        Spacer(Modifier.width(8.dp))
        OptionRow(MenuOption(stringResource(labels.apk_view), VectorGlyphs.Archive, selected = true) {
            browse(state)
        }, Modifier.weight(1f), {}, centered = true)
    }
}

@Composable
private fun ColumnScope.SignatureDetailsContent(
    state: FileMenu.SignatureDetails,
    copy: (String) -> Unit,
    close: () -> Unit,
) {
    val labels = Res.string
    LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 280.dp)) {
        item {
            CopyableItem(stringResource(labels.apk_signature_scheme), state.schemes.joinToString(), copy)
        }
    }
    Spacer(Modifier.height(12.dp))
    OptionRow(MenuOption(stringResource(labels.close), VectorGlyphs.Close) {}, Modifier.fillMaxWidth(), close, centered = true)
}
