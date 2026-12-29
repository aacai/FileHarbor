package zhiqiu.app.fileharbor.ohos.filemanager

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
import com.tencent.kuikly.compose.ui.text.style.TextOverflow
import com.tencent.kuikly.compose.ui.unit.dp
import fileharbor.shared.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.ohos.TextField
import zhiqiu.app.fileharbor.ohos.icons.VectorGlyphs
import zhiqiu.app.fileharbor.ohos.icons.VectorIcon

/** 全局文件搜索弹窗，对齐主工程 FileSearchDialog。 */
@Composable
internal fun FileSearchDialog(
    query: String,
    onQuery: (String) -> Unit,
    caseSensitive: Boolean,
    onCaseSensitive: (Boolean) -> Unit,
    regex: Boolean,
    onRegex: (Boolean) -> Unit,
    scope: String,
    onScope: () -> Unit,
    running: Boolean,
    scanned: Int,
    results: List<FileEntry>,
    error: String,
    history: List<String>,
    onStart: (String) -> Unit,
    onStop: () -> Unit,
    onResult: (FileEntry) -> Unit,
    onHistory: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val labels = Res.string
    val corner = RoundedCornerShape(8.dp)
    var draft by remember { mutableStateOf(query) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().background(filePalette.scrim).clickable(onClick = onDismiss))
        Column(
            Modifier.padding(gutter).widthIn(max = 560.dp).fillMaxWidth()
                .background(filePalette.card, corner).padding(gutter),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(stringResource(labels.search_files), modifier = Modifier.weight(1f), style = heading)
                Box(Modifier.size(36.dp).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                    VectorIcon(VectorGlyphs.Close, filePalette.text2, Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(inset))
            TextField(draft, { draft = it }, singleLine = true, textStyle = body) {
                BasicText(stringResource(labels.search_files), style = muted)
            }
            Spacer(Modifier.height(inset))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OptionRow(MenuOption("Aa", VectorGlyphs.Edit, selected = caseSensitive) {
                    onCaseSensitive(!caseSensitive)
                }, Modifier.width(64.dp), {}, centered = true)
                Spacer(Modifier.width(4.dp))
                OptionRow(MenuOption(".*", VectorGlyphs.More, selected = regex) {
                    onRegex(!regex)
                }, Modifier.width(64.dp), {}, centered = true)
                Spacer(Modifier.width(inset))
                BasicText(
                    when {
                        running -> stringResource(labels.search_scan_progress, scanned, results.size)
                        results.isNotEmpty() -> stringResource(labels.search_results_count, results.size)
                        else -> stringResource(labels.search_no_results)
                    },
                    modifier = Modifier.weight(1f), style = muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (error.isNotEmpty()) BasicText(error, style = body.copy(color = filePalette.dangerText))
            Spacer(Modifier.height(inset))
            Row(Modifier.fillMaxWidth().clickable(onClick = onScope).padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                VectorIcon(VectorGlyphs.Folder, filePalette.accent, Modifier.size(16.dp))
                Spacer(Modifier.width(inset))
                BasicText(stringResource(labels.search_scope) + ": " + scope, modifier = Modifier.weight(1f),
                    style = muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                BasicText(stringResource(labels.search_scope_change), style = muted.copy(color = filePalette.accentText))
            }
            if (history.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                BasicText(stringResource(labels.dex_search_history), style = muted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    history.take(5).forEach { item ->
                        Box(Modifier.background(filePalette.accentSoft, corner).clickable { onHistory(item) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)) {
                            BasicText(item, style = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Spacer(Modifier.height(inset))
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 260.dp)) {
                items(results.size) { i ->
                    val entry = results[i]
                    Row(Modifier.fillMaxWidth().clickable { onResult(entry) }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        VectorIcon(VectorGlyphs.forFile(entry.name, entry.isDir),
                            if (entry.isDir) filePalette.accent else filePalette.text2, Modifier.size(20.dp))
                        Spacer(Modifier.width(inset))
                        Column(Modifier.weight(1f)) {
                            BasicText(entry.name, style = body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            BasicText(entry.path, style = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Spacer(Modifier.height(inset))
            Row(Modifier.fillMaxWidth()) {
                if (running) {
                    OptionRow(MenuOption(stringResource(labels.search_stop), VectorGlyphs.Close) { onStop() },
                        Modifier.weight(1f), {}, centered = true)
                } else {
                    OptionRow(MenuOption(stringResource(labels.cancel), VectorGlyphs.Close) {},
                        Modifier.weight(1f), onDismiss, centered = true)
                    if (draft.isNotBlank()) {
                        OptionRow(MenuOption(stringResource(labels.confirm), VectorGlyphs.Search, selected = true) {
                            onStart(draft)
                        }, Modifier.weight(1f), {}, centered = true)
                    }
                }
            }
        }
    }
}
