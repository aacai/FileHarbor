package zhiqiu.dbviewer

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.CoroutineScope
import zhiqiu.applewidgets.kmp.oink.basic.*
import zhiqiu.applewidgets.kmp.oink.form.OinkTextField
import zhiqiu.applewidgets.kmp.oink.layout.OinkDivider
import zhiqiu.applewidgets.kmp.oink.overlay.*
import zhiqiu.applewidgets.kmp.oink.theme.OinkRadii
import zhiqiu.applewidgets.kmp.oink.theme.OinkShape
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics as M

@Composable
internal fun TableTab.TablePane(source: Catalog, narrow: Boolean, sideBySide: Boolean,
                                scope: CoroutineScope, design: (DesignRequest) -> Unit) {
    val browse = request
    LaunchedEffect(revision) {
        if (page != null || failure != null) return@LaunchedEffect
        val version = revision
        try {
            val result = source.page(table, browse)
            if (version != revision) return@LaunchedEffect
            if (result.rows.isEmpty() && browse.number > 0) {
                request = browse.copy(number = browse.number - 1)
                revision++
                return@LaunchedEffect
            }
            previousFilterPage = null
            page = result
            grid.column = grid.column.coerceAtMost(result.schema.fields.lastIndex.coerceAtLeast(0))
            grid.rangeEnd = null
            grid.lastVisibleSelection = null
            grid.row = 0
            restoreKeys?.let { keys ->
                val found = result.rows.indexOfFirst { row -> result.schema.keys.map { row[it] } == keys }
                if (found >= 0) grid.row = found else status = "提交成功，原记录不在当前页或已不符合筛选条件。"
                restoreKeys = null
            }
        } catch (e: Exception) {
            if (version == revision) {
                failure = e.display()
                previousFilterPage?.let { (previous, records) ->
                    request = previous
                    page = records
                }
                previousFilterPage = null
            }
        }
    }
    val editing = editor
    val showing = inspector && editing != null
    Row(Modifier.fillMaxSize()) {
        if (!showing || sideBySide) BoxWithConstraints(Modifier.weight(1f)) {
            val compact = narrow || maxWidth < DbSizes.compact
            Column(Modifier.fillMaxSize()) { Content(source, compact, design) }
        }
        if (editing != null && showing) {
            if (sideBySide) ResizeHandle("调整记录检查器宽度", Modifier.fillMaxHeight().width(M.Space1)) {
                inspectorWidth = (inspectorWidth - it).coerceIn(DbSizes.inspectorMin, DbSizes.form)
            }
            Box(if (sideBySide) Modifier.width(inspectorWidth) else Modifier.fillMaxSize()) {
                key(editing) {
                    editing.EditRecord(source, scope, { clearEditor() }, { message ->
                        if (editing.review?.op == Operation.UPDATE && editing.original != null)
                            restoreKeys = editing.schema.keys.map { editing.original[it] }
                        clearEditor()
                        status = message
                        failure = null
                        page = null
                        revision++
                    }, collapse = { inspector = false })
                }
            }
        }
    }
    pending?.let { next ->
        Dialog(onDismissRequest = { pending = null }) {
            Column(Modifier.background(colors.surface).verticalScroll(rememberScrollState()).padding(M.Space4),
                verticalArrangement = Arrangement.spacedBy(M.Space3)) {
                OinkText("当前记录有未提交的修改", style = styles.h4)
                OinkText(title, style = styles.mono)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(M.Space2)) {
                    OinkButton("继续编辑", { pending = null })
                    OinkButton("查看更改", { pending = null; review() })
                    OinkButton("放弃并继续", { pending = null; clearEditor(); next() }, variant = OinkButtonVariant.Danger)
                }
            }
        }
    }
}

private fun TableTab.reload(next: Browse) = leaveRecord {
    previousFilterPage = page?.let {
        if (request.search != next.search || request.condition != next.condition) request to it else null
    }
    request = next
    status = null
    failure = null
    page = null
    revision++
}

internal fun TableTab.select(row: Int, column: Int, show: Boolean = false, edit: Boolean = false) {
    val data = page ?: return
    val record = data.rows.getOrNull(row) ?: return
    val field = data.schema.fields.getOrNull(column) ?: return
    val previous = editor
    val different = previous != null && (previous.original == null || grid.row != row)
    val inspecting = inspector
    fun move() {
        acceptInput()
        grid.select(row, column)
        if (show || edit || inspecting) {
            keep()
            if (editor == null) editor = Editor(data.schema, record, row in data.truncated)
            val form = editor ?: return
            inspector = show || inspecting
            if (edit && !inspector) {
                if (form.truncated || data.schema.readOnly != null || !field.editable(false) ||
                    field.type.contains("text") && record[column].orEmpty().contains('\n') || field.type.startsWith("json")) {
                    inspector = true
                } else {
                    val value = if (column in form.draft) form.draft[column] else record[column]
                    inline = InlineEdit(column, value.orEmpty())
                }
            }
        }
    }
    if (previous?.busy == true || previous?.uncertain == true || previous?.review != null || previous?.confirmingDiscard == true) {
        inspector = true
    } else if (different) leaveRecord(::move) else move()
}

@Composable
private fun TableTab.Content(source: Catalog, compact: Boolean, design: (DesignRequest) -> Unit) {
    val data = page
    val browse = request
    val cards = compact && !forceGrid
    val schema = data?.schema
    val designable = source is StructureEditor && schema?.engine == "PostgreSQL"
    val hasRows = data?.rows?.isNotEmpty() == true
    fun switch(toStructure: Boolean) {
        if (structure == toStructure) return
        acceptInput()
        if (toStructure) keep()
        structure = toStructure
    }
    fun add() = leaveRecord {
        if (schema != null) {
            keep()
            editor = Editor(schema, null)
            inspector = true
        }
    }
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = if (compact) M.Space2 else M.Space3, vertical = M.Space1),
        horizontalArrangement = Arrangement.spacedBy(if (compact) M.Space1 else M.Space2),
        itemVerticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(M.Space1)) {
            TableViewOption("数据", icons.TableChart, !structure, !compact) { switch(false) }
            TableViewOption("结构", icons.ViewColumn, structure, !compact) { switch(true) }
        }
        if (compact) Spacer(Modifier.weight(1f))
        else Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(M.Space2)) {
            Spacer(Modifier.width(M.Hairline).height(M.Space4).background(colors.line))
            OinkText(listOfNotNull(table.database, table.namespace).joinToString(" / "),
                style = styles.caption, color = colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (!structure && schema != null) {
            if (compact) Action(if (cards) "切到网格" else "记录摘要", if (cards) icons.GridOn else icons.ViewList) {
                acceptInput(); forceGrid = !forceGrid
            }
            Action("查找当前页", icons.FindInPage) { searchOpen = !searchOpen }
            if (!cards) Action("记录检查器", icons.ViewSidebar, hasRows || editor != null) {
                if (editor != null) { acceptInput(); inspector = !inspector }
                else select(grid.row, grid.column, show = true)
            }
            if (schema.readOnly == null && !inspector) {
                if (compact) Action("新增", icons.Add, click = ::add)
                else OinkButton("新增", ::add, leadingIcon = icons.Add, variant = OinkButtonVariant.Ghost)
            }
        }
        if (!compact || structure || schema == null) Action("刷新表", icons.Refresh) { reload(browse) }
    }
    OinkDivider()
    if (!structure && schema != null && !(compact && searchOpen)) FilterBar(schema)
    if (searchOpen && !structure) SearchBar()
    status?.let { msg ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            OinkText(msg, Modifier.weight(1f).padding(start = M.Space3), style = styles.caption, color = colors.text2)
            Action("关闭消息", icons.Close) { status = null }
        }
    }
    failure?.let { Notice(it, true) }
    if (data == null) {
        if (failure == null) OinkProgress()
        return
    }
    if (structure) {
        Structure(data.schema, compact, designable) { action -> leaveRecord { design(action) } }
        return
    }
    data.schema.readOnly?.let { Notice(it) }
    Column(Modifier.fillMaxSize()) {
        Grid(data, cards, this@Content) { column ->
            reload(browse.copy(sort = column, desc = browse.sort == column && !browse.desc, number = 0))
        }
        if (dirty && !inspector) {
            val count = (editor?.draft?.size ?: 0) + if (inline?.changed == true && inline?.column !in editor?.draft.orEmpty()) 1 else 0
            FlowRow(Modifier.fillMaxWidth().background(colors.accentSoft).padding(M.Space2),
                horizontalArrangement = Arrangement.spacedBy(M.Space2), itemVerticalAlignment = Alignment.CenterVertically) {
                OinkText("1 行 · $count 处未提交", style = styles.label, color = colors.accentText)
                OinkButton("放弃", { pending = {} }, variant = OinkButtonVariant.Ghost)
                OinkButton("查看更改", { review() }, variant = OinkButtonVariant.Accent)
            }
        }
        OinkDivider()
        Row(Modifier.fillMaxWidth().padding(horizontal = M.Space2), verticalAlignment = Alignment.CenterVertically) {
            OinkText("第 ${browse.number + 1} 页 · ${data.rows.size} 行" +
                if (compact) "" else "  ·  ${data.schema.fields.size} 列",
                Modifier.weight(1f), style = styles.caption, color = colors.text2)
            if (compact) Action("刷新表", icons.Refresh) { reload(browse) }
            Action("上一页", icons.ChevronLeft, browse.number > 0) { reload(browse.copy(number = browse.number - 1)) }
            Action("下一页", icons.ChevronRight, data.hasNext) { reload(browse.copy(number = browse.number + 1)) }
        }
    }
}

@Composable
private fun TableViewOption(
    label: String, icon: ImageVector, selected: Boolean, showIcon: Boolean, select: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val tint = if (selected) colors.text else colors.text2
    Row(
        Modifier.heightIn(min = M.HeightMd).clip(OinkShape(OinkRadii.r2))
            .background(when {
                selected -> colors.well2
                hovered -> colors.well
                else -> Color.Transparent
            })
            .hoverable(interaction)
            .selectable(selected, interactionSource = interaction, indication = null, role = Role.Tab, onClick = select)
            .padding(horizontal = M.Space2, vertical = M.Space1),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(M.Space1),
    ) {
        if (showIcon) OinkIcon(icon, null, tint = tint, size = M.Space4)
        OinkText(label, color = tint, style = styles.label.copy(
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium), maxLines = 1)
    }
}

private val FilterOperator.label get() = when (this) {
    FilterOperator.EQUALS -> "等于"
    FilterOperator.CONTAINS -> "包含"
    FilterOperator.IS_NULL -> "是 NULL"
}

@Composable
private fun TableTab.FilterBar(schema: Schema) {
    val column = schema.fields.firstOrNull { it.name == filterColumn }
    var columns by remember { mutableStateOf(false) }
    var operators by remember { mutableStateOf(false) }
    fun apply() {
        val condition = column?.let { ColumnFilter(it.name, filterOperator, filter) }
        reload(request.copy(number = 0, search = if (column == null) filter.trim() else "", condition = condition))
    }
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = M.Space3, vertical = M.Space1),
        horizontalArrangement = Arrangement.spacedBy(M.Space1), itemVerticalAlignment = Alignment.CenterVertically) {
        Box {
            OinkButton(column?.name ?: "所有列", { columns = true }, Modifier.widthIn(max = DbSizes.tabMin),
                leadingIcon = icons.ExpandMore, variant = OinkButtonVariant.Ghost)
            OinkMenu(columns, { columns = false }, Modifier.heightIn(max = DbSizes.form).verticalScroll(rememberScrollState())) {
                OinkMenuItem("所有列", { filterColumn = null; columns = false }, selected = column == null)
                schema.fields.forEach { field ->
                    OinkMenuItem(field.name, {
                        filterColumn = field.name
                        if (field.binary) filterOperator = FilterOperator.IS_NULL
                        columns = false
                    }, selected = field == column)
                }
            }
        }
        if (column != null) Box {
            OinkButton(filterOperator.label, { operators = true }, leadingIcon = icons.ExpandMore,
                variant = OinkButtonVariant.Ghost)
            OinkMenu(operators, { operators = false }) {
                FilterOperator.entries.forEach { op ->
                    OinkMenuItem(op.label, { filterOperator = op; operators = false },
                        enabled = !column.binary || op == FilterOperator.IS_NULL, selected = filterOperator == op)
                }
            }
        }
        if (column == null || filterOperator != FilterOperator.IS_NULL)
            OinkTextField(filter, { filter = it }, Modifier.widthIn(min = DbSizes.identity).weight(1f)
                .onPreviewKeyEvent {
                    if (it.type == KeyEventType.KeyDown && it.key == Key.Enter) { apply(); true } else false
                }, placeholder = "筛选值")
        OinkButton("筛选", ::apply, variant = OinkButtonVariant.Accent)
        if (request.condition != null || request.search.isNotBlank())
            Action("清除筛选", icons.Close) {
                reload(request.copy(condition = null, search = "", number = 0))
                if (request.condition == null && request.search.isBlank()) filter = ""
            }
    }
    val applied = request.condition?.let {
        if (it.operator == FilterOperator.IS_NULL) "${it.column} ${it.operator.label}"
        else "${it.column} ${it.operator.label} ${it.value.ifEmpty { "（空字符串）" }}"
    } ?: request.search
    if (applied.isNotBlank()) OinkText("已筛选 · $applied", Modifier.padding(horizontal = M.Space3),
        style = styles.caption, color = colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun TableTab.SearchBar() {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    fun search() {
        val rows = page?.rows.orEmpty()
        for (i in 1..rows.size) {
            val index = (grid.row + i) % rows.size
            val col = rows[index].indexOfFirst { it?.contains(localSearch, true) == true }
            if (col >= 0) { status = null; select(index, col); return }
        }
        status = "当前页没有匹配的记录"
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = M.Space2), verticalAlignment = Alignment.CenterVertically) {
        OinkTextField(localSearch, { localSearch = it },
            Modifier.weight(1f).focusRequester(focus).onPreviewKeyEvent {
                if (it.type == KeyEventType.KeyDown && it.key == Key.Enter) { search(); true } else false
            }, placeholder = "查找当前页", showClear = true)
        Action("下一匹配", icons.Search, click = ::search)
        Action("关闭查找", icons.Close) { searchOpen = false }
    }
}

@Composable
private fun TableTab.Structure(schema: Schema, compact: Boolean, canDesign: Boolean, design: (DesignRequest) -> Unit) {
    val fields = schema.fields.filter {
        it.name.contains(columnFilter, true) || it.type.contains(columnFilter, true) || it.comment.contains(columnFilter, true)
    }
    val selected = fields.find { it.name == selectedField } ?: fields.firstOrNull()
    var menu by remember { mutableStateOf(false) }
    fun show(action: DesignAction, field: Field? = null) {
        menu = false
        design(DesignRequest(action, db, schema, field))
    }
    Column(Modifier.fillMaxSize()) {
        FlowRow(Modifier.fillMaxWidth().padding(M.Space2), horizontalArrangement = Arrangement.spacedBy(M.Space1),
            itemVerticalAlignment = Alignment.CenterVertically) {
            if (canDesign) {
                OinkButton("添加列", { show(DesignAction.ADD) }, variant = OinkButtonVariant.Ghost, leadingIcon = icons.Add)
                OinkButton("修改列", { show(DesignAction.ALTER, selected) }, enabled = selected != null, variant = OinkButtonVariant.Ghost)
                Box {
                    Action("表和列操作", icons.MoreHoriz) { menu = true }
                    OinkMenu(menu, { menu = false }) {
                        OinkMenuItem("列注释", { show(DesignAction.COMMENT, selected) }, enabled = selected != null)
                        OinkMenuItem("表注释", { show(DesignAction.COMMENT) })
                        OinkMenuItem("重命名表", { show(DesignAction.RENAME) })
                        OinkMenuItem("删除列", { show(DesignAction.REMOVE, selected) },
                            enabled = selected != null && schema.fields.size > 1, destructive = true)
                        OinkMenuItem("删除表", { show(DesignAction.DROP) }, destructive = true)
                    }
                }
            }
            OinkTextField(columnFilter, { columnFilter = it }, Modifier.widthIn(max = DbSizes.form).fillMaxWidth(),
                placeholder = "查找列名、类型或注释", showClear = true, leadingIcon = icons.Search)
        }
        if (schema.comment.isNotEmpty()) OinkText(schema.comment, Modifier.padding(horizontal = M.Space2),
            style = styles.caption, color = colors.text2, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (fields.isEmpty()) Notice("没有匹配的列")
        val scroll = rememberScrollState()
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val width = (DbSizes.cell * 4 + DbSizes.identity * 2).coerceAtLeast(maxWidth)
            Column(Modifier.fillMaxSize().horizontalScroll(scroll).width(width)) {
                Row(Modifier.fillMaxWidth().background(colors.well)) {
                    listOf("列名", "类型", "可空", "键", "默认值", "注释").forEachIndexed { i, name ->
                        OinkText(name, Modifier.width(if (i in 2..3) DbSizes.identity else DbSizes.cell).padding(M.Space2),
                            style = styles.label)
                    }
                }
                OinkDivider()
                LazyColumn(state = structureScroll) {
                    items(fields, key = { it.name }) { field ->
                        val values = listOf(field.name, field.type, if (field.nullable) "是" else "否",
                            if (field.key) "定位键" else "—", when {
                                field.auto -> "自增"; field.generated -> "生成列"; else -> field.default ?: "—"
                            }, field.comment)
                        Row(Modifier.fillMaxWidth().background(if (selected == field) colors.accentSoft else colors.surface)
                            .onPreviewKeyEvent {
                                if (it.key == Key.Enter && it.type == KeyEventType.KeyDown && canDesign) {
                                    show(DesignAction.ALTER, field); true
                                } else false
                            }.combinedClickable(onClick = { selectedField = field.name },
                                onDoubleClick = { if (canDesign) show(DesignAction.ALTER, field) })) {
                            values.forEachIndexed { i, text ->
                                OinkText(text, Modifier.width(if (i in 2..3) DbSizes.identity else DbSizes.cell).padding(M.Space2),
                                    style = if (i < 2) styles.mono else styles.body, color = if (i == 1) colors.accentText else colors.text)
                            }
                        }
                        OinkDivider()
                    }
                }
            }
        }
    }
}
