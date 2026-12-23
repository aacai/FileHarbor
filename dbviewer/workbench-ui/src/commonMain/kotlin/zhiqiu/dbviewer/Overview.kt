package zhiqiu.dbviewer

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import zhiqiu.applewidgets.kmp.oink.basic.*
import zhiqiu.applewidgets.kmp.oink.form.OinkTextField
import zhiqiu.applewidgets.kmp.oink.layout.OinkDivider
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics as M
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

@Composable
internal fun Overview(source: Catalog, db: String, open: (String) -> Unit) {
    var refresh by remember { mutableIntStateOf(0) }
    var objects by remember(refresh) { mutableStateOf<List<TableInfo>?>(null) }
    var error by remember(refresh) { mutableStateOf<String?>(null) }
    var filter by remember { mutableStateOf("") }
    LaunchedEffect(refresh) {
        try { objects = source.tables(db) }
        catch (e: Exception) { error = e.display() }
    }
    val list = objects.orEmpty()
    val matches = list.filter { it.name.contains(filter, true) || it.comment.contains(filter, true) }
    Column(Modifier.fillMaxSize().padding(M.Space4), verticalArrangement = Arrangement.spacedBy(M.Space3)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Heading(icons.Storage, db, Modifier.weight(1f))
            OinkText("${matches.size} / ${list.size} 个对象", style = styles.caption, color = colors.text2)
            Action("刷新对象", icons.Refresh) { refresh++ }
        }
        OinkTextField(filter, { filter = it }, Modifier.fillMaxWidth(), leadingIcon = icons.Search,
            placeholder = "搜索表名或注释", showClear = true)
        val state = androidx.compose.foundation.lazy.rememberLazyListState()
        Row(Modifier.fillMaxWidth().background(colors.well).padding(M.Space3)) {
            OinkText("表与视图", Modifier.weight(2f), style = styles.label)
            OinkText("引擎", Modifier.weight(1f), style = styles.label)
            OinkText("估算行数", Modifier.weight(1f), style = styles.label)
        }
        if (objects == null && error == null) OinkProgress()
        error?.let { Notice(it, true) }
        if (objects != null && matches.isEmpty()) OinkText(if (list.isEmpty()) "没有可见的表" else "没有匹配的对象")
        Box(Modifier.weight(1f)) {
            LazyColumn(state = state) {
                items(matches, key = { it.name }) { item ->
                    Row(Modifier.fillMaxWidth().clickable { open(item.name) }.padding(M.Space3),
                        verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(2f), horizontalArrangement = Arrangement.spacedBy(M.Space2)) {
                            OinkIcon(if (item.engine == "VIEW") icons.Visibility else icons.TableChart, null, tint = colors.accentText)
                            Column(Modifier.weight(1f)) {
                                OinkText(item.name, style = styles.body)
                                if (item.comment.isNotBlank()) OinkText(item.comment, color = colors.text2,
                                    style = styles.caption, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        OinkText(item.engine, Modifier.weight(1f), style = styles.caption, color = colors.text2)
                        OinkText(item.estimate?.toString() ?: "—", Modifier.weight(1f), style = styles.mono)
                    }
                    OinkDivider()
                }
            }
            OinkVerticalScrollbar(state, Modifier.align(Alignment.CenterEnd))
        }
    }
}
