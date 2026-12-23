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
internal fun TableView(source: Catalog, table: Table, narrow: Boolean, browse: Browse, change: (Browse) -> Unit,
                       revision: Int, status: String?, clear: () -> Unit, edit: (Editor) -> Unit) {
    var structure by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(browse.search) }
    var refresh by remember { mutableIntStateOf(0) }
    var page by remember(browse, revision, refresh) { mutableStateOf<Page?>(null) }
    var failure by remember(browse, revision, refresh) { mutableStateOf<String?>(null) }
    LaunchedEffect(browse, revision, refresh) {
        try {
            val result = source.page(table, browse)
            if (result.rows.isEmpty() && browse.number > 0) change(browse.copy(number = browse.number - 1))
            else page = result
        } catch (e: Exception) { failure = e.display() }
    }
    val data = page
    Row(Modifier.fillMaxWidth().padding(M.Space2), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(M.Space1)) {
        Heading(icons.TableChart, table.name, Modifier.weight(1f))
        OinkButton(if (structure) "数据" else "结构", { structure = !structure }, variant = OinkButtonVariant.Ghost,
            leadingIcon = if (structure) icons.GridOn else icons.AccountTree)
        Action("刷新表", icons.Refresh) { clear(); refresh++ }
    }
    OinkDivider()
    if (!structure) Row(Modifier.fillMaxWidth().padding(M.Space2), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(M.Space1)) {
        OinkTextField(filter, { filter = it; if (it.isEmpty() && browse.search.isNotEmpty()) change(browse.copy(search = "", number = 0)) },
            Modifier.weight(1f), placeholder = "搜索记录", showClear = true)
        Action("查找记录", icons.Search) { clear(); change(browse.copy(number = 0, search = filter.trim())) }
        if (data != null && data.schema.readOnly == null) {
            OinkButton("新增", { edit(Editor(data.schema, null)) }, variant = OinkButtonVariant.Accent, leadingIcon = icons.Add)
        }
    }
    status?.let { Notice(it) }
    failure?.let { Notice(it, true) }
    if (data == null) {
        if (failure == null) OinkProgress()
        return
    }
    val schema = data.schema
    if (structure) {
        Structure(schema)
        return
    }
    schema.readOnly?.let { Notice(it) }
    Column(Modifier.fillMaxSize()) {
        Grid(data, narrow, browse, { column ->
            clear()
            change(browse.copy(sort = column, desc = browse.sort == column && !browse.desc, number = 0))
        }) { i -> edit(Editor(schema, data.rows[i], i in data.truncated)) }
        OinkDivider()
        Row(Modifier.fillMaxWidth().padding(horizontal = M.Space2), verticalAlignment = Alignment.CenterVertically) {
            OinkText("第 ${browse.number + 1} 页 · ${data.rows.size} 行" +
                if (narrow) "" else "    ${schema.fields.size} 列   /   ${schema.engine}",
                Modifier.weight(1f), style = styles.caption, color = colors.text2)
            Action("上一页", icons.ChevronLeft, browse.number > 0) { clear(); change(browse.copy(number = browse.number - 1)) }
            Action("下一页", icons.ChevronRight, data.hasNext) { clear(); change(browse.copy(number = browse.number + 1)) }
        }
    }
}

@Composable
private fun Structure(schema: Schema) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(schema.fields) { field ->
            Row(Modifier.fillMaxWidth().padding(M.Space3), horizontalArrangement = Arrangement.spacedBy(M.Space3)) {
                OinkIcon(if (field.key) icons.Key else icons.ViewColumn, null,
                    tint = if (field.key) colors.warningText else colors.text3)
                Column(Modifier.weight(1f)) {
                    OinkText(field.name, style = styles.label)
                    OinkText(field.type, style = styles.mono, color = colors.accentText)
                    OinkText(listOfNotNull(if (field.nullable) "可空" else "非空", if (field.key) "定位键" else null,
                        if (field.auto) "自增" else null, if (field.generated) "生成列" else null,
                        field.default?.let { "默认值 $it" }, field.comment.takeIf { it.isNotBlank() }).joinToString(" · "),
                        style = styles.caption, color = colors.text2)
                }
            }
            OinkDivider()
        }
    }
}

@Composable
private fun ColumnScope.Grid(page: Page, narrow: Boolean, browse: Browse? = null,
                             sort: ((String) -> Unit)? = null, open: ((Int) -> Unit)? = null) {
    val fields = page.schema.fields
    val horizontal = rememberScrollState()
    val vertical = androidx.compose.foundation.lazy.rememberLazyListState()
    val cards = narrow && open != null
    Box(Modifier.weight(1f).fillMaxWidth()) {
        Column(Modifier.fillMaxSize().then(if (cards) Modifier else Modifier.horizontalScroll(horizontal))) {
            if (!cards) Row(Modifier.background(colors.well), verticalAlignment = Alignment.CenterVertically) {
                if (open != null) Box(Modifier.width(M.HeightMd))
                fields.forEach { field ->
                    Row(Modifier.width(if (field.key) DbSizes.key else DbSizes.cell)
                        .clickable(enabled = sort != null) { sort?.invoke(field.name) }
                        .heightIn(min = M.HeightMd).padding(M.Space2), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(M.Space1)) {
                        if (field.key) OinkIcon(icons.Key, null, tint = colors.warningText, size = M.Space4)
                        OinkText(field.name, Modifier.weight(1f), style = styles.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (browse?.sort == field.name) OinkIcon(if (browse.desc) icons.ArrowDownward else icons.ArrowUpward,
                            null, tint = colors.accentText, size = M.Space4)
                    }
                }
            }
            LazyColumn(state = vertical, contentPadding = PaddingValues(bottom = M.Space3)) {
                items(page.rows.size) { i ->
                    val row = page.rows[i]
                    val rowMod = Modifier.background(if (i % 2 == 0) colors.surface else colors.bg)
                        .clickable(enabled = open != null) { open?.invoke(i) }
                    val editIcon = if (page.schema.readOnly != null || i in page.truncated) icons.Visibility else icons.Edit
                    if (cards) Row(rowMod.fillMaxWidth().padding(M.Space3), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            fields.take(3).forEachIndexed { j, field ->
                                OinkText("${field.name}   ${row[j] ?: "NULL"}", style = if (j == 0) styles.label else styles.body,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        OinkIcon(editIcon, null, tint = colors.accentText)
                    } else Row(rowMod.heightIn(min = M.HeightMd), verticalAlignment = Alignment.CenterVertically) {
                        if (open != null) Box(Modifier.width(M.HeightMd), contentAlignment = Alignment.Center) {
                            OinkIcon(editIcon, null, tint = colors.accentText, size = M.Space4)
                        }
                        fields.forEachIndexed { j, field ->
                            val value = row[j]
                            OinkText(when (value) { null -> "NULL"; "" -> "空串"; else -> value.take(180) },
                                Modifier.width(if (field.key) DbSizes.key else DbSizes.cell).padding(M.Space2),
                                color = if (value.isNullOrEmpty()) colors.text3 else colors.text,
                                style = styles.mono, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        if (!cards) OinkHorizontalScrollbar(horizontal, Modifier.align(Alignment.BottomCenter))
        OinkVerticalScrollbar(vertical, Modifier.align(Alignment.CenterEnd))
        if (page.rows.isEmpty()) OinkText("没有匹配的记录", Modifier.align(Alignment.Center), color = colors.text2)
    }
}

@Composable
internal fun Console(source: Catalog, database: String, text: String, update: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Page?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(M.Space2), verticalAlignment = Alignment.CenterVertically) {
            Heading(icons.Terminal, "SQL · $database", Modifier.weight(1f))
            OinkButton("运行", {
                busy = true
                error = null
                result = null
                scope.launch {
                    try { result = source.query(database, text) }
                    catch (e: Exception) { error = e.display() }
                    finally { busy = false }
                }
            }, enabled = !busy && text.isNotBlank(), leadingIcon = icons.PlayArrow, variant = OinkButtonVariant.Accent)
        }
        OinkTextField(text, update, Modifier.fillMaxWidth().padding(horizontal = M.Space2).height(DbSizes.sqlHeight),
            singleLine = false, textStyle = styles.mono, enabled = !busy)
        OinkText("单条 SELECT · 最多预览 $PAGE_SIZE 行 · 长字段可能截断", Modifier.padding(M.Space2),
            style = styles.caption, color = colors.text2)
        if (busy) OinkProgress()
        error?.let { Notice(it, true) }
        result?.let { Grid(it, false) }
    }
}
