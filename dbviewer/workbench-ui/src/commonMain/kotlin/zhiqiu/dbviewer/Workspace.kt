package zhiqiu.dbviewer

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch
import zhiqiu.applewidgets.kmp.oink.basic.*
import zhiqiu.applewidgets.kmp.oink.layout.OinkDivider
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics as M

class WorkbenchWindow {
    var title by mutableStateOf("dbviewer")
        internal set
    internal var intercept: ((() -> Unit) -> Unit)? = null
    fun close(exit: () -> Unit) { intercept?.invoke(exit) ?: exit() }
}

private class Leave(val targets: List<Document>, val proceed: () -> Unit)

@Composable
internal fun Workspace(session: Session, narrow: Boolean, width: Dp, exit: (() -> Unit)?,
                       window: WorkbenchWindow?, disconnect: () -> Unit) {
    val scope = rememberCoroutineScope()
    val holder = rememberSaveableStateHolder()
    val docs = remember(session) { Documents(session, scope) { holder.removeState(it) } }
    val doc = docs.active
    val service = session.source as? StructureEditor
    var design by remember { mutableStateOf<DesignRequest?>(null) }
    var railWidth by remember(session) { mutableStateOf(DbSizes.rail) }
    val shownRailWidth = railWidth.coerceAtMost(width - DbSizes.compact)
    val needsRoom = doc is TableTab && doc.inspector && doc.editor != null &&
        width < shownRailWidth + DbSizes.form + DbSizes.compact
    val rail = width >= DbSizes.expanded && !docs.hideRail && !needsRoom
    val focus = remember { FocusRequester() }
    var confirm by remember { mutableStateOf<Leave?>(null) }
    var warning by remember { mutableStateOf(session.warning) }
    fun guard(targets: List<Document>, action: () -> Unit) {
        if (design != null) return
        when (leaveDecision(targets.any { it.busy }, targets.any { it.dirty })) {
            LeaveDecision.WAIT -> warning = "有任务正在执行，请先停止查询或等待任务完成。"
            LeaveDecision.CONFIRM -> confirm = Leave(targets.filter { it.dirty }, action)
            LeaveDecision.LEAVE -> action()
        }
    }
    fun close(tab: Document) = guard(listOf(tab)) { docs.close(tab) }
    fun toggle() {
        if (width >= DbSizes.expanded && !needsRoom) docs.hideRail = !docs.hideRail
        else docs.tree = !docs.tree
    }
    fun openFile() {
        val target = doc?.db ?: return
        scope.launch {
            try { readScript()?.let { docs.query(target, it) } }
            catch (e: Exception) { warning = e.display() }
        }
    }
    fun newQuery() { if (doc == null) docs.queryPicker = true else docs.query(doc.db) }
    var compactSql by remember { mutableStateOf(false) }
    LaunchedEffect(doc) { if (doc !is SqlTab) focus.requestFocus() }
    SideEffect {
        window?.title = doc?.let { "${it.fullTitle}  —  dbviewer" } ?: "dbviewer"
        window?.intercept = { action -> guard(docs.tabs, action) }
    }
    DisposableEffect(docs, window) {
        onDispose {
            window?.intercept = null
            window?.title = "dbviewer"
            docs.tabs.filterIsInstance<SqlTab>().forEach { it.dispose() }
        }
    }
    Column(Modifier.fillMaxSize().background(colors.surface).onPreviewKeyEvent { event ->
        if (event.type == KeyEventType.KeyUp && event.key in listOf(Key.CtrlLeft, Key.CtrlRight, Key.MetaLeft, Key.MetaRight))
            docs.endCycle()
        if (event.type != KeyEventType.KeyDown || (!event.isCtrlPressed && !event.isMetaPressed))
            return@onPreviewKeyEvent false
        when {
            event.key == Key.K -> docs.jump = true
            event.key == Key.B -> toggle()
            event.key == Key.Tab -> docs.cycleNext(event.isShiftPressed)
            event.key == Key.W && doc != null -> close(doc)
            event.key == Key.O && doc != null -> openFile()
            event.key == Key.Q && event.isShiftPressed -> newQuery()
            event.key == Key.S && doc is SqlTab -> doc.save(scope)
            event.key == Key.S && doc is TableTab -> doc.review()
            event.key == Key.F && doc is SqlTab -> doc.openFind(compactSql)
            event.key == Key.F && doc is TableTab -> { doc.searchOpen = true }
            event.key == Key.Enter && !event.isShiftPressed && doc is SqlTab -> doc.run(session.source, scope)
            else -> return@onPreviewKeyEvent false
        }
        true
    }.focusRequester(focus).focusable()) {
        warning?.let {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Notice(it, true) }
                Action("关闭提示", icons.Close) { warning = null }
            }
        }
        Row(Modifier.weight(1f)) {
            if (rail) {
                Tree(docs, Modifier.width(shownRailWidth))
                ResizeHandle("调整对象树宽度", Modifier.fillMaxHeight().width(M.Space1)) {
                    railWidth = (shownRailWidth + it).coerceIn(DbSizes.railMin, minOf(DbSizes.railMax, width - DbSizes.compact))
                }
            }
            Column(Modifier.weight(1f)) {
                DocumentStrip(docs, ::toggle, ::newQuery, ::openFile, ::close,
                    if (exit == null) null else { { guard(docs.tabs, exit) } }) { guard(docs.tabs, disconnect) }
                OinkDivider()
                if (doc == null) {
                    if (!rail) Tree(docs, Modifier.fillMaxWidth())
                    else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(M.Space3)) {
                            Heading(icons.Storage, "选择数据库")
                            OinkButton("查找对象", { docs.jump = true }, leadingIcon = icons.Search)
                        }
                    }
                } else holder.SaveableStateProvider(doc.id) {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val compact = narrow || maxWidth < DbSizes.compact
                        when (doc) {
                            is DirectoryTab -> doc.Overview(docs.index, if (service == null) null else {
                                { design = DesignRequest(DesignAction.CREATE, doc.db) }
                            }) { docs.open(doc.db, it, preview = true) }
                            is SqlTab -> {
                                val small = compact || maxHeight < DbSizes.form
                                SideEffect { compactSql = small }
                                doc.Console(small, { doc.run(session.source, scope) },
                                    { doc.stop(scope) }, { doc.save(scope) })
                            }
                            is TableTab -> doc.TablePane(session.source, compact, maxWidth >= DbSizes.compact + DbSizes.form,
                                scope, { design = it })
                        }
                    }
                }
            }
        }
        if (!narrow) {
            OinkDivider()
            Row(Modifier.fillMaxWidth().background(colors.bg).padding(horizontal = M.Space3, vertical = M.Space1),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(M.Space2)) {
                OinkIcon(icons.Circle, "已连接", size = M.Space2, tint = colors.success)
                OinkText("${session.user}@127.0.0.1:${session.port}", style = styles.caption, color = colors.text2)
                OinkText(doc?.fullTitle.orEmpty(), Modifier.weight(1f), style = styles.caption,
                    color = colors.text2, overflow = TextOverflow.Ellipsis, maxLines = 1)
                if (doc?.preview == true) OinkText("预览 · 再点一次保留", style = styles.caption, color = colors.text2)
            }
        }
    }
    if (docs.tree && !rail && doc != null) Dialog(onDismissRequest = { docs.tree = false }) {
        Tree(docs, Modifier.widthIn(max = DbSizes.form).fillMaxWidth())
    }
    if (docs.jump || docs.listOpen || docs.queryPicker) Picker(docs, ::close)
    if (service != null) design?.let { request ->
        StructureDialog(request, service, { design = null }) { edit ->
            design = null
            docs.structureApplied(edit)
        }
    }
    confirm?.let { leave ->
        Dialog(onDismissRequest = { confirm = null }) {
            Column(Modifier.background(colors.surface).verticalScroll(rememberScrollState()).padding(M.Space4),
                verticalArrangement = Arrangement.spacedBy(M.Space2)) {
                OinkText("关闭前有未保存的更改", style = styles.h4)
                leave.targets.forEach {
                    OinkText(it.fullTitle + if (it is SqlTab) " · 文本未保存" else " · 记录未提交", style = styles.body)
                }
                FlowRow {
                    OinkButton("取消", { confirm = null })
                    OinkButton("放弃并关闭", { confirm = null; leave.proceed() }, variant = OinkButtonVariant.Danger)
                }
            }
        }
    }
}
