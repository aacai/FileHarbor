package zhiqiu.dbviewer

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.*
import androidx.compose.ui.text.input.*
import kotlinx.coroutines.*
import kotlin.time.TimeSource
import zhiqiu.applewidgets.kmp.oink.basic.*
import zhiqiu.applewidgets.kmp.oink.layout.OinkDivider
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics as M

internal data class Script(val path: String, val name: String, val text: String)
internal expect suspend fun readScript(): Script?
internal expect suspend fun writeScript(path: String?, name: String, text: String): Script?

internal enum class Output { Editor, Results, Messages }

internal class SqlTab(id: Int, db: String, private val number: Int, file: Script?) : Document(id, db) {
    private var saved by mutableStateOf(file)
    val path get() = saved?.path
    override val title get() = saved?.name ?: "查询 $number"
    private val initial = file?.text ?: "SELECT "
    var value by mutableStateOf(TextFieldValue(initial, TextRange(initial.length)))
    override val dirty get() = value.text != (saved?.text ?: initial)
    var task by mutableStateOf<QueryTask?>(null)
    var stopping by mutableStateOf(false)
    var saving by mutableStateOf(false)
    override val busy get() = task != null || saving
    var result by mutableStateOf<Page?>(null)
    var message by mutableStateOf("单条 SELECT · 最多 $PAGE_SIZE 行 · 长字段可能截断")
    var failed by mutableStateOf(false)
    var range by mutableStateOf<SqlRange?>(null)
    var output by mutableStateOf(Output.Editor)
    var fileStatus by mutableStateOf<String?>(null)
    var errorOffset by mutableStateOf<Int?>(null)
    val scroll = ScrollState(0)

    var resultSelection = CellSelection()
    var fraction by mutableStateOf(0.48f)
    var finding by mutableStateOf(false)
    var needle by mutableStateOf("")
    var missed by mutableStateOf(false)
    var findRequest by mutableStateOf(0)
    var selectionRequest by mutableStateOf(0)
    var executed by mutableStateOf<String?>(null)

    fun openFind(compact: Boolean = false) {
        if (compact) output = Output.Editor
        finding = true
        findRequest++
    }

    fun find(previous: Boolean) {
        if (needle.isEmpty()) return
        val source = value.text
        val i = if (previous) {
            source.lastIndexOf(needle, value.selection.min - 1, true).takeIf { it >= 0 }
                ?: source.lastIndexOf(needle, ignoreCase = true)
        } else {
            source.indexOf(needle, value.selection.max, true).takeIf { it >= 0 }
                ?: source.indexOf(needle, ignoreCase = true)
        }
        missed = i < 0
        if (!missed) {
            value = value.copy(selection = TextRange(i, i + needle.length))
            selectionRequest++
        }
    }

    fun save(scope: CoroutineScope) {
        if (saving) return
        val snapshot = value.text
        saving = true
        scope.launch {
            try {
                writeScript(path, "$title.sql", snapshot)?.let {
                    saved = it
                    fileStatus = "已保存 ${it.name}"
                }
            } catch (e: Exception) { fileStatus = e.display() }
            finally { saving = false }
        }
    }

    fun run(source: Catalog, scope: CoroutineScope) {
        if (task != null) return
        val snapshot = value
        executed = snapshot.text
        result = null
        resultSelection = CellSelection()
        failed = false
        errorOffset = null
        range = null
        stopping = false
        val started = TimeSource.Monotonic.markNow()
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            var offset = snapshot.selection.min
            var line = 1 + snapshot.text.take(offset).count { it == '\n' }
            try {
                val selected = selectRange(snapshot.text, snapshot.selection.start, snapshot.selection.end, dialect = source.dialect)
                range = selected
                offset = selected.start
                line = 1 + snapshot.text.take(offset).count { it == '\n' }
                val query = source.prepareQuery(db, selected.text(snapshot.text))
                task = query
                message = "执行中 · 第 $line 行"
                val page = query.execute()
                result = page
                message = (if (stopping) "停止前已返回" else "完成") + " · ${page.rows.size} 行" +
                    (if (page.hasNext) "（仅前 $PAGE_SIZE 行）" else "") + " · 长字段可能截断"
                output = Output.Results
            } catch (e: Exception) {
                val reason = e.display()
                val failure = e as? DatabaseError
                // PostgreSQL counts Unicode code points from one. Compose uses UTF-16 offsets.
                failure?.position?.let { position ->
                    var remaining = position - 1
                    val limit = range?.end ?: snapshot.text.length
                    while (remaining-- > 0 && offset < limit) {
                        val char = snapshot.text[offset++]
                        if (char == '\n') line++
                        if (char.isHighSurrogate() && offset < limit) offset++
                    }
                }
                val relative = failure?.line ?: 1
                repeat(relative - 1) {
                    val next = snapshot.text.indexOf('\n', offset)
                    if (next >= 0) { offset = next + 1; line++ }
                }
                if (snapshot.text == value.text) errorOffset = offset
                val column = offset - snapshot.text.lastIndexOf('\n', offset - 1)
                failed = true
                message = (if (stopping && failure?.interruption == null)
                    "停止结果未知 · " else "") + "第 $line 行 · 第 $column 列 · $reason"
                output = Output.Messages
            } finally {
                message += " · ${started.elapsedNow().inWholeMilliseconds} ms"
                task = null
                stopping = false
            }
        }
    }

    fun stop(scope: CoroutineScope) {
        val running = task ?: return
        if (stopping) return
        stopping = true
        message = "已请求停止，等待服务器响应…"
        scope.launch {
            try { running.stop() }
            catch (e: Exception) { if (task === running) message = "停止请求失败，等待查询结果…" }
        }
    }

    fun dispose() {
        val running = task ?: return
        CoroutineScope(Dispatchers.Default).launch { runCatching { running.stop() } }
    }
}

@Composable
internal fun SqlTab.Console(compact: Boolean, run: () -> Unit, stop: () -> Unit, save: () -> Unit) {
    val focus = remember { FocusRequester() }
    val clipboard = LocalClipboardManager.current
    val running = task != null
    val editor = !compact || output == Output.Editor
    val panelFocus = remember { FocusRequester() }
    LaunchedEffect(editor) { if (!editor) panelFocus.requestFocus() else if (!finding) focus.requestFocus() }
    Column(Modifier.fillMaxSize().focusRequester(panelFocus).focusable()) {
        if (compact) OinkText("$db · 只读", Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            .padding(horizontal = M.Space2), style = styles.caption)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(M.Space1),
            verticalAlignment = Alignment.CenterVertically) {
            if (running) OinkButton(if (stopping) "请求停止中" else "停止", stop, enabled = !stopping, leadingIcon = icons.Stop)
            else OinkButton(if (value.selection.collapsed) "运行当前" else "运行选区", run,
                variant = OinkButtonVariant.Accent, leadingIcon = icons.PlayArrow)
            Action("查找 SQL", icons.Search) { openFind(compact) }
            Action("保存脚本 Ctrl+S", icons.Save, !saving, save)
            if (!compact) OinkText("$db · 只读", style = styles.label)
        }
        fileStatus?.let { OinkText(it, style = styles.caption) }
        var height by remember { mutableStateOf(1) }
        val split = editor && output != Output.Editor
        Column(Modifier.weight(1f).onSizeChanged { height = it.height.coerceAtLeast(1) }) {
            if (editor) Column(Modifier.weight(if (split) fraction else 1f)) { SqlEditor(this@Console, focus) }
            if (split) Box(Modifier.fillMaxWidth().height(M.Space3).background(colors.well)
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, delta ->
                        change.consume()
                        fraction = (fraction + delta / height).coerceIn(.2f, .8f)
                    }
                }, contentAlignment = Alignment.Center) {
                Spacer(Modifier.width(M.HeightLg).height(M.Hairline).background(colors.text3))
            } else OinkDivider()
            Column(if (editor && !split) Modifier else Modifier.weight(if (split) 1f - fraction else 1f)) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                    if (compact) OinkButton("编辑", { output = Output.Editor }, variant = if (output == Output.Editor) OinkButtonVariant.Soft else OinkButtonVariant.Ghost)
                    OinkButton("结果", { output = Output.Results }, enabled = result != null, variant = if (output == Output.Results) OinkButtonVariant.Soft else OinkButtonVariant.Ghost)
                    OinkButton("消息", { output = Output.Messages }, variant = if (output == Output.Messages) OinkButtonVariant.Soft else OinkButtonVariant.Ghost)
                    if (!compact && output != Output.Editor) Action("收起输出", icons.ExpandMore) { output = Output.Editor }
                    result?.let { page ->
                        Action("复制含表头的结果", icons.ContentCopy) {
                            val rows = listOf(page.schema.fields.map { it.name }) + page.rows
                            clipboard.setText(AnnotatedString(rows.joinToString("\n") { row ->
                                row.joinToString("\t") { it ?: "NULL" }
                            }))
                        }
                    }
                    errorOffset?.let { offset ->
                        Action("定位错误", icons.MyLocation) {
                            value = value.copy(selection = TextRange(offset))
                            selectionRequest++
                            output = Output.Editor
                            if (editor) focus.requestFocus()
                        }
                    }
                }
                val status = if (executed != null && executed != value.text) "对应修改前的 SQL · $message" else message
                if (output == Output.Messages) {
                    Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) { Notice(status, failed) }
                } else {
                    OinkText(status, Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(M.Space1),
                        style = styles.caption, color = if (failed) colors.dangerText else colors.text2)
                    if (output == Output.Results) result?.let { Grid(it, false, selection = resultSelection) }
                }
            }
        }
    }
}
