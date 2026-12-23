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

internal object DbSizes {
    val compact = 600.dp
    val expanded = 840.dp
    val rail = 246.dp
    val form = 412.dp
    val login = 756.dp
    val editor = 720.dp
    val cell = 186.dp
    val key = 118.dp
    val sqlHeight = 146.dp
}

internal val colors @Composable get() = OinkTheme.colors
internal val styles @Composable get() = OinkTheme.textStyles
internal val icons = Icons.Outlined

@Composable
internal fun Action(label: String, icon: ImageVector, enabled: Boolean = true, click: () -> Unit) {
    OinkToolbarAction(click, label, icon, enabled = enabled, showTooltip = true, minSize = M.HeightMd)
}

@Composable
internal fun Heading(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(M.Space2)) {
        OinkIcon(icon, null, tint = colors.accentText)
        OinkText(text, style = styles.h4, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun Notice(text: String, error: Boolean = false) {
    Row(Modifier.fillMaxWidth().background(if (error) colors.dangerSoft else colors.infoSoft).padding(M.Space3),
        horizontalArrangement = Arrangement.spacedBy(M.Space2)) {
        val tint = if (error) colors.dangerText else colors.infoText
        OinkIcon(if (error) icons.ErrorOutline else icons.Info, null, tint = tint)
        OinkText(text, color = tint, style = styles.caption)
    }
}

internal fun Exception.display(): String {
    if (this is CancellationException) throw this
    return (this as? DatabaseError)?.message ?: "操作未完成，请检查连接和数据库权限。"
}

private class Session(val source: Catalog, val user: String, val port: Int, val databases: List<String>)

@Composable
fun DatabaseWorkbench(
    connect: (Int, String, String) -> Catalog,
    onExit: (() -> Unit)? = null,
    compact: Boolean? = null,
) {
    var session by remember { mutableStateOf<Session?>(null) }
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.bg).safeDrawingPadding().imePadding()) {
        val current = session
        val narrow = compact == true || maxWidth < DbSizes.compact
        if (current == null) Login(connect, onExit, maxWidth >= DbSizes.expanded) { session = it }
        else Workspace(current, narrow, maxWidth >= DbSizes.expanded, onExit) { session = null }
    }
}

@Composable
private fun Login(connect: (Int, String, String) -> Catalog, exit: (() -> Unit)?, wide: Boolean, open: (Session) -> Unit) {
    var port by remember { mutableStateOf("3306") }
    var user by remember { mutableStateOf("root") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val number = port.toIntOrNull()
    Column(Modifier.fillMaxSize()) {
        if (exit != null) OinkButton("文件", exit, variant = OinkButtonVariant.Ghost, leadingIcon = icons.ArrowBack)
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(M.Space4),
            contentAlignment = Alignment.Center) {
            Row(Modifier.widthIn(max = if (wide) DbSizes.login else DbSizes.form).fillMaxWidth()
                .background(colors.surface).border(M.Hairline, colors.line).height(IntrinsicSize.Min)) {
                if (wide) Column(Modifier.weight(0.9f).fillMaxHeight().background(colors.accentSoft).padding(M.Space8),
                    verticalArrangement = Arrangement.spacedBy(M.Space4)) {
                    OinkIcon(icons.Storage, null, size = M.HeightLg, tint = colors.accentText)
                    OinkText("dbviewer", style = styles.h1, color = colors.accentText)
                    OinkText("MySQL 工作台", style = styles.bodyLarge)
                    Spacer(Modifier.weight(1f))
                    Heading(icons.TableChart, "数据浏览与编辑")
                    Heading(icons.AccountTree, "表结构与字段")
                    Heading(icons.Terminal, "SQL 查询")
                }
                Column(Modifier.weight(1.1f).padding(if (wide) M.Space8 else M.Space4),
                    verticalArrangement = Arrangement.spacedBy(M.Space3)) {
                    if (!wide) Heading(icons.Storage, "dbviewer")
                    OinkText("连接本机 MySQL", style = styles.h2)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(M.Space2)) {
                        OinkIcon(icons.Computer, null, tint = colors.text2)
                        OinkText("127.0.0.1", style = styles.mono)
                    }
                    OinkText("端口", style = styles.label)
                    OinkTextField(port, { port = it }, Modifier.fillMaxWidth(), enabled = !busy)
                    OinkText("用户名", style = styles.label)
                    OinkTextField(user, { user = it }, Modifier.fillMaxWidth(), enabled = !busy, leadingIcon = icons.Person)
                    OinkText("密码", style = styles.label)
                    OinkTextField(password, { password = it }, Modifier.fillMaxWidth(), enabled = !busy,
                        leadingIcon = icons.Lock, visualTransformation = PasswordVisualTransformation())
                    error?.let { Notice(it, true) }
                    OinkButton(if (busy) "正在连接…" else "连接", {
                        busy = true
                        error = null
                        scope.launch {
                            try {
                                val source = connect(requireNotNull(number), user.trim(), password)
                                open(Session(source, user.trim(), number, source.databases()))
                                password = ""
                            } catch (e: Exception) { error = e.display() }
                            finally { busy = false }
                        }
                    }, Modifier.fillMaxWidth(), enabled = !busy && number != null && number in 1..65535 &&
                        user.isNotBlank(), variant = OinkButtonVariant.Accent, leadingIcon = icons.Power)
                    OinkText("密码仅用于当前会话", color = colors.text2, style = styles.caption)
                }
            }
        }
    }
}

@Composable
private fun Workspace(session: Session, narrow: Boolean, wide: Boolean, exit: (() -> Unit)?, disconnect: () -> Unit) {
    var db by remember { mutableStateOf<String?>(null) }
    var table by remember(db) { mutableStateOf<String?>(null) }
    var browse by remember(db, table) { mutableStateOf(Browse()) }
    var sql by remember(db) { mutableStateOf(false) }
    var sqlText by remember(db) { mutableStateOf("SELECT ") }
    var showNav by remember { mutableStateOf(true) }
    var revision by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Editor?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    val database = db
    val name = table
    val editor = editing
    if (editor != null) {
        EditRecord(session.source, editor, { editing = null }, { message ->
            editing = null
            status = message
            revision++
        })
        return
    }
    val hasContent = name != null || sql
    val rail = !hasContent || (showNav && wide)
    Column(Modifier.fillMaxSize().background(colors.surface)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = M.Space2, vertical = M.Space1),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(M.Space1)) {
            if (exit != null) Action("返回文件", icons.ArrowBack, click = exit)
            if (hasContent) Action("对象目录", icons.Menu) {
                if (wide) showNav = !showNav else { table = null; sql = false }
            }
            if (!narrow) Heading(icons.Storage, "dbviewer", Modifier.padding(horizontal = M.Space2))
            OinkIcon(icons.Circle, null, tint = colors.success, size = M.Space2)
            OinkText(if (narrow) database ?: "MySQL" else "${session.user}@127.0.0.1:${session.port}" +
                (database?.let { "   /   $it" } ?: ""), Modifier.weight(1f), style = styles.label,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (wide && name != null) Action("查看库目录", icons.GridView) { table = null; sql = false; status = null }
            if (database != null) OinkButton(if (sql) "返回" else "SQL", { sql = !sql; status = null },
                leadingIcon = if (sql) icons.TableChart else icons.Terminal)
            Action("断开连接", icons.PowerSettingsNew, click = disconnect)
        }
        OinkDivider()
        Row(Modifier.weight(1f)) {
            val overview = wide && !hasContent && database != null
            if (rail) Directory(session, if (overview) null else database, if (overview) database else name,
                if (wide) Modifier.width(DbSizes.rail) else Modifier.fillMaxWidth(),
                { db = it; sql = false; status = null }, { table = it; sql = false; status = null; showNav = true })
            if (rail && wide) Box(Modifier.fillMaxHeight().width(M.Hairline).background(colors.line))
            if (wide || hasContent) Column(Modifier.weight(1f).fillMaxHeight()) {
                when {
                    database != null && sql -> Console(session.source, database, sqlText, { sqlText = it })
                    database != null && name != null -> key(database, name) {
                        TableView(session.source, Table(database, name), narrow, browse, { browse = it }, revision, status,
                            { status = null }, { editing = it })
                    }
                    database != null -> key(database) { Overview(session.source, database) { table = it; showNav = true } }
                    else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(M.Space8),
                        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        OinkIcon(icons.Storage, null,
                            tint = colors.accentText, size = M.Space16)
                        Spacer(Modifier.height(M.Space4))
                        OinkText("选择数据库", style = styles.h2)
                        OinkText("从左侧打开数据库，查看表和视图",
                            color = colors.text2, style = styles.body)
                    }
                }
            }
        }
    }
}

@Composable
private fun Directory(session: Session, database: String?, selected: String?, modifier: Modifier,
                      chooseDb: (String?) -> Unit, chooseTable: (String) -> Unit) {
    var filter by remember(database) { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }
    var list by remember(database) { mutableStateOf(if (database == null) session.databases else emptyList()) }
    var error by remember(database) { mutableStateOf<String?>(null) }
    var loading by remember(database) { mutableStateOf(database != null) }
    LaunchedEffect(database, refresh) {
        if (database == null && refresh == 0) return@LaunchedEffect
        error = null
        loading = true
        try { list = if (database == null) session.source.databases() else session.source.tables(database).map { it.name } }
        catch (e: Exception) { error = e.display() }
        finally { loading = false }
    }
    val matches = list.filter { it.contains(filter.trim(), true) }
    Column(modifier.fillMaxHeight().background(colors.bg).padding(M.Space2),
        verticalArrangement = Arrangement.spacedBy(M.Space2)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (database != null) Action("切换数据库", icons.ArrowBack) { chooseDb(null) }
            OinkText(if (database == null) "数据库  ${matches.size}" else "表与视图  ${matches.size}",
                Modifier.weight(1f).padding(start = M.Space2), style = styles.label)
            Action("刷新目录", icons.Refresh) { refresh++ }
        }
        OinkTextField(filter, { filter = it }, Modifier.fillMaxWidth(), placeholder = "搜索名称",
            leadingIcon = icons.Search, showClear = true)
        if (loading) OinkProgress()
        error?.let { Notice(it, true) }
        if (!loading && error == null && matches.isEmpty()) OinkText("没有匹配的对象", style = styles.caption)
        LazyColumn {
            items(matches, key = { it }) { item ->
                val active = item == selected
                Row(Modifier.fillMaxWidth().background(if (active) colors.accentSoft else colors.bg)
                    .clickable { if (database == null) chooseDb(item) else chooseTable(item) }
                    .heightIn(min = M.HeightMd).padding(M.Space2), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(M.Space2)) {
                    OinkIcon(if (database == null) icons.Storage else icons.TableChart, null,
                        tint = if (active || database == null) colors.accentText else colors.text2)
                    OinkText(item, Modifier.weight(1f), color = if (active) colors.accentText else colors.text,
                        style = styles.body, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (database == null) OinkIcon(icons.ChevronRight, null, tint = colors.text3)
                }
            }
        }
    }
}
