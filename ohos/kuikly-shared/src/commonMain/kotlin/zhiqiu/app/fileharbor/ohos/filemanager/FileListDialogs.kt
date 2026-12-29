package zhiqiu.app.fileharbor.ohos.filemanager

import zhiqiu.app.fileharbor.ui.screen.filelist.isChildName
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.tencent.kuikly.compose.foundation.background
import com.tencent.kuikly.compose.foundation.clickable
import com.tencent.kuikly.compose.foundation.layout.*
import com.tencent.kuikly.compose.foundation.lazy.LazyColumn
import com.tencent.kuikly.compose.foundation.shape.RoundedCornerShape
import com.tencent.kuikly.compose.foundation.text.BasicText
import com.tencent.kuikly.compose.ui.Alignment
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.graphics.Color
import com.tencent.kuikly.compose.ui.text.style.TextOverflow
import com.tencent.kuikly.compose.ui.unit.dp
import fileharbor.shared.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.ohos.TextField
import zhiqiu.app.fileharbor.ohos.icons.VectorGlyphs
import zhiqiu.app.fileharbor.ohos.icons.VectorIcon

private val detailLabel = 96.dp
private val checkGreen = Color(0xFF4CAF50)
private val checkRed = Color(0xFFF44336)

@Composable
private fun DetailRow(label: String, value: String, copy: ((String) -> Unit)? = null, valueColor: Color? = null) {
    Row(
        Modifier.fillMaxWidth().then(if (copy != null) Modifier.clickable { copy(value) } else Modifier)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(label, modifier = Modifier.width(detailLabel), style = muted)
        BasicText(value, modifier = Modifier.weight(1f), style = body.copy(color = valueColor ?: filePalette.text),
            maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

/** 文件属性详情：路径/类型/大小/修改时间 + 校验和一次计算与期望值比对。 */
@Composable
internal fun ColumnScope.DetailContent(
    state: FileMenu.Detail,
    copy: (String) -> Unit,
    hashFile: (String, (String?, String?, String?) -> Unit) -> Unit,
    close: () -> Unit,
) {
    val file = state.file
    val labels = Res.string
    var computing by remember(file.path) { mutableStateOf(false) }
    var hashes by remember(file.path) { mutableStateOf<Triple<String, String, String>?>(null) }
    var compare by remember(file.path) { mutableStateOf<Pair<String, String>?>(null) }
    var expected by remember(file.path) { mutableStateOf("") }

    Column(Modifier.fillMaxWidth()) {
        LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 320.dp)) {
            item {
                Column {
                    DetailRow(stringResource(labels.file_detail_path), file.path, copy)
                    BasicText(stringResource(labels.file_detail_click_to_copy), style = muted)
                    DetailRow(stringResource(labels.file_detail_type),
                        if (file.isDir) stringResource(labels.type_folder) else
                            file.name.substringAfterLast('.', "").uppercase().ifEmpty { stringResource(labels.type_unknown) })
                    DetailRow(stringResource(labels.file_detail_size), formatSize(file.size))
                    if (file.modifiedLabel.isNotEmpty()) {
                        DetailRow(stringResource(labels.file_detail_modified), file.modifiedLabel)
                    }
                    Spacer(Modifier.height(inset))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(filePalette.line))
                    Spacer(Modifier.height(inset))
                    BasicText(stringResource(labels.file_detail_checksum), style = heading)
                    BasicText(stringResource(labels.file_detail_checksum_hint), style = muted)
                    if (hashes == null && !computing && !file.isDir) {
                        Spacer(Modifier.height(inset))
                        OptionRow(MenuOption(stringResource(labels.file_detail_checksum_compute), VectorGlyphs.Check) {
                            computing = true
                            hashFile(file.path) { md5, sha256, sha1 ->
                                computing = false
                                if (md5 != null && sha256 != null && sha1 != null) {
                                    hashes = Triple(md5, sha256, sha1)
                                }
                            }
                        }, Modifier.fillMaxWidth(), {}, centered = true)
                    }
                    if (computing) BasicText(stringResource(labels.file_detail_computing), style = muted)
                    hashes?.let { h ->
                        val algorithms = listOf(
                            stringResource(labels.file_detail_md5) to h.first,
                            stringResource(labels.file_detail_sha256) to h.second,
                            stringResource(labels.file_detail_sha1) to h.third,
                        )
                        algorithms.forEach { (name, value) ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                BasicText(name, modifier = Modifier.width(detailLabel), style = muted)
                                BasicText(value, modifier = Modifier.weight(1f), style = body,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                                OptionRow(MenuOption(stringResource(labels.file_detail_copy), copyGlyph) { copy(value) },
                                    Modifier.width(56.dp), {}, centered = true)
                                OptionRow(MenuOption(stringResource(labels.file_detail_checksum_compare), VectorGlyphs.Edit) {
                                    expected = ""
                                    compare = name to value
                                }, Modifier.width(56.dp), {}, centered = true)
                            }
                        }
                    }
                }
            }
        }
        compare?.let { (name, actual) ->
            Spacer(Modifier.height(inset))
            BasicText(stringResource(labels.file_detail_checksum_compare_title, name), style = heading)
            MenuInput(expected, { expected = it }, stringResource(labels.file_detail_checksum_expected))
            val status = expected.trim().ifEmpty { null }?.let { exp ->
                if (exp.equals(actual.trim(), ignoreCase = true)) stringResource(labels.file_detail_checksum_match)
                else stringResource(labels.file_detail_checksum_mismatch)
            } ?: stringResource(labels.file_detail_checksum_waiting)
            val ok = expected.trim().equals(actual.trim(), ignoreCase = true)
            BasicText(status, style = body.copy(color = if (ok) checkGreen else filePalette.text2))
            BasicText(stringResource(labels.file_detail_checksum_compare_hint), style = muted)
            Row(Modifier.fillMaxWidth()) {
                OptionRow(MenuOption(stringResource(labels.file_detail_checksum_clear), VectorGlyphs.Close) {
                    expected = ""
                }, Modifier.weight(1f), {}, centered = true)
                OptionRow(MenuOption(stringResource(labels.close), VectorGlyphs.Check) {
                    compare = null
                }, Modifier.weight(1f), {}, centered = true)
            }
        } ?: run {
            Spacer(Modifier.height(inset))
            OptionRow(MenuOption(stringResource(labels.close), VectorGlyphs.Close) {},
                Modifier.fillMaxWidth(), close, centered = true)
        }
    }
}

/** 压缩级别与鸿蒙 zlib.CompressLevel 对应。 */
@Composable
internal fun ColumnScope.CompressOptionsContent(
    state: FileMenu.CompressOptions,
    close: () -> Unit,
) {
    val labels = Res.string
    var name by remember(state) { mutableStateOf(state.defaultName) }
    var level by remember(state) { mutableStateOf(6) }
    val levels = listOf(
        stringResource(labels.archive_zip_store) to 0,
        stringResource(labels.archive_level_fastest) to 1,
        stringResource(labels.archive_level_normal) to 6,
        stringResource(labels.archive_level_maximum) to 9,
    )
    Column(Modifier.fillMaxWidth()) {
        LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 300.dp)) {
            item {
                Column {
                    BasicText(stringResource(labels.archive_format), style = muted)
                    OptionRow(MenuOption(stringResource(labels.archive_format_zip), VectorGlyphs.Archive,
                        selected = true) {}, Modifier.fillMaxWidth(), {})
                    Spacer(Modifier.height(inset))
                    MenuInput(name, { name = it }, stringResource(labels.archive_compress))
                    Spacer(Modifier.height(inset))
                    BasicText(stringResource(MenuLabels.compressionLevel), style = muted)
                    levels.forEach { (label, value) ->
                        OptionRow(MenuOption(label, if (level == value) VectorGlyphs.Check else VectorGlyphs.Archive, selected = level == value) {
                            level = value
                        }, Modifier.fillMaxWidth(), {})
                    }
                }
            }
        }
        Spacer(Modifier.height(inset))
        Row(Modifier.fillMaxWidth()) {
            OptionRow(MenuOption(stringResource(labels.cancel), VectorGlyphs.Close) {},
                Modifier.weight(1f), close, centered = true)
            if (isChildName(name.trim())) {
                OptionRow(MenuOption(stringResource(labels.confirm), VectorGlyphs.Check) {
                    state.confirm(name.trim(), level)
                }, Modifier.weight(1f), close, centered = true)
            }
        }
    }
}

/** 解压密码输入（空密码表示无密码）。 */
@Composable
internal fun ColumnScope.ExtractPasswordContent(
    state: FileMenu.ExtractPassword,
    close: () -> Unit,
) {
    val labels = Res.string
    var password by remember(state) { mutableStateOf("") }
    Column(Modifier.fillMaxWidth()) {
        MenuInput(password, { password = it }, stringResource(labels.archive_password_optional))
        Spacer(Modifier.height(inset))
        Row(Modifier.fillMaxWidth()) {
            OptionRow(MenuOption(stringResource(labels.cancel), VectorGlyphs.Close) {},
                Modifier.weight(1f), close, centered = true)
            OptionRow(MenuOption(stringResource(labels.confirm), VectorGlyphs.Check) {
                state.confirm(password.ifBlank { null })
            }, Modifier.weight(1f), close, centered = true)
        }
    }
}

/** 浏览式目录选择器：列目录、可进子目录和上级目录、选择当前目录。 */
@Composable
internal fun ColumnScope.SearchScopeContent(
    state: FileMenu.SearchScope,
    listDir: (String, (List<FileEntry>) -> Unit) -> Unit,
    close: () -> Unit,
) {
    val labels = Res.string
    var current by remember(state) { mutableStateOf(state.initialPath) }
    var entries by remember(state) { mutableStateOf<List<FileEntry>>(emptyList()) }
    var loaded by remember(state) { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(current) {
        loaded = false
        listDir(current) { items ->
            entries = items.filter { it.isDir && !it.name.startsWith(".") }.sortedBy { it.name.lowercase() }
            loaded = true
        }
    }
    Column(Modifier.fillMaxWidth()) {
        BasicText(current, style = muted, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(vertical = inset))
        Box(Modifier.fillMaxWidth().height(1.dp).background(filePalette.line))
        LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 300.dp)) {
            item {
                OptionRow(MenuOption(stringResource(labels.directory_picker_go_up), VectorGlyphs.ChevronLeft) {
                    val parent = current.substringBeforeLast('/')
                    if (parent.isNotBlank() && parent != current) current = parent
                }, Modifier.fillMaxWidth(), {})
                if (loaded && entries.isEmpty()) {
                    BasicText(stringResource(labels.directory_picker_empty), style = muted,
                        modifier = Modifier.padding(inset))
                }
                entries.forEach { entry ->
                    OptionRow(MenuOption(entry.name, VectorGlyphs.Folder) { current = entry.path },
                        Modifier.fillMaxWidth(), {})
                }
            }
        }
        Spacer(Modifier.height(inset))
        Row(Modifier.fillMaxWidth()) {
            OptionRow(MenuOption(stringResource(labels.cancel), VectorGlyphs.Close) {},
                Modifier.weight(1f), close, centered = true)
            OptionRow(MenuOption(stringResource(labels.directory_picker_select_current), VectorGlyphs.Check) {
                state.select(current)
            }, Modifier.weight(1.5f), close, centered = true)
        }
    }
}

/** 批量处理：输出目标、冲突策略、复制/移动、执行。 */
@Composable
internal fun ColumnScope.BatchProcessContent(
    state: FileMenu.BatchProcess,
    close: () -> Unit,
) {
    val labels = Res.string
    var output by remember(state) { mutableStateOf("other") }
    var customDir by remember(state) { mutableStateOf("") }
    var conflict by remember(state) { mutableStateOf("rename") }
    var useMove by remember(state) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 300.dp)) {
            item {
                Column {
                    BasicText(stringResource(MenuLabels.destination), style = muted)
                    OptionRow(MenuOption(stringResource(MenuLabels.otherPane) + " · ${state.otherPath}", VectorGlyphs.Folder,
                        selected = output == "other") { output = "other" }, Modifier.fillMaxWidth(), {})
                    OptionRow(MenuOption(stringResource(MenuLabels.currentFolder) + " · ${state.currentPath}", VectorGlyphs.Folder,
                        selected = output == "current") { output = "current" }, Modifier.fillMaxWidth(), {})
                    OptionRow(MenuOption(stringResource(MenuLabels.customFolder), VectorGlyphs.Edit,
                        selected = output == "custom") { output = "custom" }, Modifier.fillMaxWidth(), {})
                    if (output == "custom") {
                        MenuInput(customDir, { customDir = it }, stringResource(MenuLabels.destination))
                    }
                    Spacer(Modifier.height(inset))
                    BasicText(stringResource(MenuLabels.conflictPolicy), style = muted)
                    listOf(
                        stringResource(labels.transfer_conflict_skip) to "skip",
                        stringResource(labels.transfer_conflict_replace) to "replace",
                        stringResource(labels.transfer_conflict_keep_both) to "rename",
                    ).forEach { (label, key) ->
                        OptionRow(MenuOption(label, VectorGlyphs.Check, selected = conflict == key) {
                            conflict = key
                        }, Modifier.fillMaxWidth(), {})
                    }
                    Spacer(Modifier.height(inset))
                    BasicText(stringResource(MenuLabels.operation), style = muted)
                    OptionRow(MenuOption(stringResource(labels.copy), copyGlyph, selected = !useMove) {
                        useMove = false
                    }, Modifier.fillMaxWidth(), {})
                    OptionRow(MenuOption(stringResource(labels.move), VectorGlyphs.Folder, selected = useMove) {
                        useMove = true
                    }, Modifier.fillMaxWidth(), {})
                }
            }
        }
        Spacer(Modifier.height(inset))
        Row(Modifier.fillMaxWidth()) {
            OptionRow(MenuOption(stringResource(labels.cancel), VectorGlyphs.Close) {},
                Modifier.weight(1f), close, centered = true)
            val target = when (output) {
                "other" -> state.otherPath
                "current" -> state.currentPath
                else -> customDir.trim()
            }
            if (target.isNotBlank()) {
                OptionRow(MenuOption(stringResource(labels.confirm), VectorGlyphs.Check) {
                    state.start(target, conflict, useMove, conflict == "replace")
                }, Modifier.weight(1f), close, centered = true)
            }
        }
    }
}
