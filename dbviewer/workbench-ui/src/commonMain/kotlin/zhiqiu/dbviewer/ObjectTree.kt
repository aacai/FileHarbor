package zhiqiu.dbviewer

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch
import zhiqiu.applewidgets.kmp.oink.basic.*
import zhiqiu.applewidgets.kmp.oink.form.OinkTextField
import zhiqiu.applewidgets.kmp.oink.overlay.OinkTooltip
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics as M

private val systemDatabases = setOf("mysql", "sys", "performance_schema", "information_schema")

@Composable
internal fun Tree(docs: Documents, modifier: Modifier) {
    val index = docs.index
    val pg = docs.session.source.dialect == SqlDialect.POSTGRESQL
    val active = docs.active as? TableTab
    var error by remember { mutableStateOf<String?>(null) }
    val term = index.filter.trim()
    val searching = term.isNotEmpty()
    LaunchedEffect(searching) { if (searching) index.databases.forEach { index.load(it) } }
    Column(modifier.fillMaxHeight().background(colors.bg).padding(horizontal = M.Space2)) {
        Row(Modifier.heightIn(min = M.HeightMd), verticalAlignment = Alignment.CenterVertically) {
            OinkIcon(icons.Storage, null, tint = colors.accentText, size = M.Space4)
            OinkText(if (pg) "本机 PostgreSQL" else "本机 MySQL", Modifier.weight(1f).padding(start = M.Space2),
                style = styles.label)
            Action("刷新目录", icons.Refresh) {
                index.scope.launch {
                    try {
                        error = null
                        index.databases = index.session.source.databases()
                        index.databases.filter { index.expanded[it] == true || it in index.tables }
                            .forEach { index.load(it, refresh = true) }
                    } catch (e: Exception) { error = e.display() }
                }
            }
            if (docs.tree && docs.active != null) Action("收起目录", icons.Close) { docs.tree = false }
        }
        OinkTextField(index.filter, { index.filter = it }, Modifier.fillMaxWidth().padding(vertical = M.Space2),
            leadingIcon = icons.Search, placeholder = "查找对象", showClear = true)
        error?.let { Notice(it, true) }
        Box(Modifier.weight(1f)) {
            LazyColumn(state = index.scroll) {
                val systems = index.databases.filter { !pg && it.lowercase() in systemDatabases }
                for (db in index.databases - systems.toSet() + systems) {
                    if (db == systems.firstOrNull()) item {
                        Branch("系统库", index.systems, { index.systems = !index.systems })
                    }
                    if (db in systems && !index.systems && !searching) continue
                    val expanded = searching || index.expanded[db] == true
                    val list = index.tables[db]?.filter { !searching || db.contains(term, true) ||
                        it.displayName.contains(term, true) || it.comment.contains(term, true) }
                    if (searching && list?.isEmpty() == true && !db.contains(term, true)) continue
                    item(key = db) {
                        Branch(db, expanded, { index.expanded[db] = !expanded; if (!expanded) index.load(db) },
                            { docs.directory(db) })
                    }
                    if (!expanded) continue
                    if (list == null) {
                        item { index.errors[db]?.let { Notice(it, true) } ?: OinkProgress() }
                        continue
                    }
                    if (list.isEmpty()) item { OinkText("没有可见对象", Modifier.padding(M.Space2), style = styles.caption, color = colors.text2) }
                    val schemas = list.groupBy { it.namespace }
                    for ((namespace, objects) in schemas) {
                        val separate = namespace != null && schemas.size > 1
                        if (separate) {
                            val key = db to namespace
                            val shown = searching || index.schemas[key] == true
                            item { Branch(namespace.orEmpty(), shown, { index.schemas[key] = !shown }) }
                            if (!shown) continue
                        }
                        for (view in listOf(false, true)) {
                            val group = Triple(db, namespace, view)
                            val shown = searching || index.groups[group] == true
                            val entries = objects.filter { (it.engine == "VIEW") == view }
                            if (entries.isEmpty()) continue
                            val prefix = if (!separate && namespace != null) "$namespace · " else ""
                            item {
                                Box(Modifier.padding(start = M.Space2)) {
                                    Branch(prefix + (if (view) "视图" else "表") + "  ${entries.size}", shown,
                                        { index.groups[group] = !shown })
                                }
                            }
                            if (shown) items(entries) { entry ->
                                val selected = active?.table == Table(db, entry.name, namespace) && active.view == view
                                OinkTooltip("$db / ${entry.displayName}") {
                                    Row(Modifier.fillMaxWidth().background(if (selected) colors.accentSoft else colors.bg)
                                        .onPreviewKeyEvent {
                                            if (it.type == KeyEventType.KeyDown && it.key == Key.Enter) {
                                                docs.open(db, entry); true
                                            } else false
                                        }.clickable { docs.open(db, entry, preview = true) }
                                        .heightIn(min = M.ItemHeight).padding(start = M.HeightSm, end = M.Space1),
                                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(M.Space2)) {
                                        OinkIcon(if (view) icons.Visibility else icons.TableChart, null, size = M.Space4,
                                            tint = if (selected) colors.accentText else colors.text2)
                                        OinkText(entry.name, style = styles.body, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                            color = if (selected) colors.accentText else colors.text)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            OinkVerticalScrollbar(index.scroll, Modifier.align(Alignment.CenterEnd))
        }
    }
}

@Composable
private fun Branch(name: String, expanded: Boolean, toggle: () -> Unit, open: () -> Unit = toggle) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        OinkToolbarAction(toggle, if (expanded) "折叠 $name" else "展开 $name",
            if (expanded) icons.ExpandMore else icons.ChevronRight, minSize = M.HeightSm)
        Box(Modifier.weight(1f).clickable(onClick = open).heightIn(min = M.ItemHeight), contentAlignment = Alignment.CenterStart) {
            OinkText(name, style = styles.label, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun Picker(docs: Documents, close: (Document) -> Unit) {
    val index = docs.index
    var text by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val terms = text.trim().split(Regex("\\s+"))
    val dbs = index.databases.sortedByDescending { it == docs.active?.db }
    val list = docs.listOpen
    val query = docs.queryPicker
    fun dismiss() { docs.jump = false; docs.listOpen = false; docs.queryPicker = false }
    LaunchedEffect(text.isNotBlank()) {
        if (docs.jump && text.isNotBlank()) dbs.forEach { index.load(it) }
    }
    val documents = docs.tabs.filter { !query && terms.all { term -> it.fullTitle.contains(term, true) } }
    val matches = if (list || query || text.isBlank()) emptyList() else dbs.flatMap { db ->
        index.tables[db].orEmpty().filter { item ->
            terms.all { "$db.${item.displayName}".contains(it, true) }
        }.map { db to it }
    }
    val databases = dbs.filter { !list && it.contains(text.trim(), true) }
    fun choose(db: String) { if (query) docs.query(db) else docs.directory(db) }
    Dialog(onDismissRequest = ::dismiss) {
        LaunchedEffect(Unit) { focus.requestFocus() }
        Column(Modifier.widthIn(max = DbSizes.editor).fillMaxWidth().heightIn(max = DbSizes.form)
            .background(colors.surface).padding(M.Space3)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OinkTextField(text, { text = it }, Modifier.weight(1f).focusRequester(focus).onPreviewKeyEvent {
                    if (it.key == Key.Enter && it.type == KeyEventType.KeyDown) {
                        when {
                            documents.isNotEmpty() -> docs.focus(documents.first())
                            matches.isNotEmpty() -> docs.open(matches.first().first, matches.first().second)
                            databases.isNotEmpty() -> choose(databases.first())
                        }
                        true
                    } else false
                }, placeholder = when { list -> "搜索已打开的标签"; query -> "选择查询目标库"; else -> "输入库名或表名，回车打开" })
                Action("关闭搜索", icons.Close, click = ::dismiss)
            }
            LazyColumn {
                items(documents, key = { it.id }) { doc ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OinkIcon(doc.symbol, null, size = M.Space4, tint = if (doc == docs.active) colors.accentText else colors.text2)
                        OinkText(doc.fullTitle + if (doc.dirty) " · 未保存" else "",
                            Modifier.weight(1f).clickable { docs.focus(doc) }.padding(M.Space3))
                        Action(if (doc.pinned) "取消固定" else "固定标签", icons.PushPin) { doc.togglePin() }
                        Action("关闭 ${doc.title}", icons.Close) { dismiss(); close(doc) }
                    }
                }
                items(matches) { (db, item) ->
                    OinkText("$db / ${item.displayName}", Modifier.fillMaxWidth().clickable { docs.open(db, item) }.padding(M.Space3))
                }
                items(databases) { db ->
                    OinkText("数据库 / $db", Modifier.fillMaxWidth().clickable { choose(db) }.padding(M.Space3))
                }
                if (docs.jump) items(index.errors.keys.toList()) { db -> Notice("$db  ${index.errors[db]}", true) }
            }
        }
    }
}
