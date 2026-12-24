package zhiqiu.dbviewer

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import zhiqiu.applewidgets.kmp.oink.overlay.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import zhiqiu.applewidgets.kmp.oink.basic.*
import zhiqiu.applewidgets.kmp.oink.form.OinkTextField
import zhiqiu.applewidgets.kmp.oink.layout.OinkDivider
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics as M

internal enum class DesignAction(val title: String) {
    COMMENT("修改注释"), CREATE("新建表"), RENAME("重命名表"), DROP("删除表"), ADD("添加列"), ALTER("修改列"), REMOVE("删除列")
}

internal class DesignRequest(val action: DesignAction, val db: String, val schema: Schema? = null, val field: Field? = null)

private class ColumnInput(field: Field? = null, id: Boolean = false) {
    var name by mutableStateOf(field?.name ?: if (id) "id" else "")
    var type by mutableStateOf(field?.type ?: if (id) "bigint" else "text")
    var nullable by mutableStateOf(field?.nullable ?: !id)
    var identity by mutableStateOf(id)
    var key by mutableStateOf(id)
    var hasDefault by mutableStateOf(false)
    var changeDefault by mutableStateOf(false)
    var literal by mutableStateOf("")
    fun definition() = ColumnDefinition(name, type, nullable, key, identity, literal.takeIf { hasDefault && !identity })
}

private class DesignForm(val request: DesignRequest) {
    var comment by mutableStateOf(request.field?.comment ?: request.schema?.comment.orEmpty())
    var namespace by mutableStateOf(request.schema?.table?.namespace ?: "public")
    var name by mutableStateOf(request.schema?.table?.name.orEmpty())
    val columns = mutableStateListOf(ColumnInput(request.field, request.action == DesignAction.CREATE))

    fun build(): StructureEdit = with(request) {
        when (action) {
            DesignAction.COMMENT -> StructureEdit.Comment(requireNotNull(schema), field, comment)
            DesignAction.CREATE -> StructureEdit.Create(Table(db, name, namespace), columns.map { it.definition() })
            DesignAction.RENAME -> StructureEdit.Rename(requireNotNull(schema), name)
            DesignAction.DROP -> StructureEdit.Drop(requireNotNull(schema))
            DesignAction.ADD -> StructureEdit.Add(requireNotNull(schema), columns.single().definition())
            DesignAction.REMOVE -> StructureEdit.Remove(requireNotNull(schema), requireNotNull(field))
            DesignAction.ALTER -> columns.single().let { column ->
                StructureEdit.Alter(requireNotNull(schema), requireNotNull(field), column.name, column.type,
                    column.nullable, column.changeDefault, column.literal.takeIf { column.hasDefault })
            }
        }
    }
}

@Composable
private fun Input(label: String, text: String, update: (String) -> Unit) {
    OinkText(label, style = styles.label)
    OinkTextField(text, update, Modifier.fillMaxWidth())
}

private val types = listOf("text", "varchar(80)", "integer", "bigint", "smallint", "numeric(12,2)",
    "boolean", "date", "time", "timestamp", "timestamptz", "uuid", "jsonb", "json", "bytea", "real", "double precision")

@Composable
private fun ColumnInput.TypePicker() {
    var open by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("") }
    Box {
        OinkTextField(type, { type = it }, Modifier.fillMaxWidth(), placeholder = "类型", trailing = {
            Action("选择列类型", icons.ExpandMore) { filter = ""; open = true }
        })
        OinkMenu(open, { open = false }, Modifier.heightIn(max = DbSizes.form).verticalScroll(rememberScrollState())) {
            OinkTextField(filter, { filter = it }, Modifier.width(DbSizes.tabMax), placeholder = "查找类型")
            types.filter { it.contains(filter, true) }.forEach { option ->
                OinkMenuItem(option, { type = option; open = false })
            }
        }
    }
}

@Composable
private fun ColumnInput.Fields(action: DesignAction, original: Field?) {
    val locked = original != null && (original.key || original.generated || original.auto)
    val create = action == DesignAction.CREATE
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (create && maxWidth >= DbSizes.compact && LocalDensity.current.fontScale <= 1.2f) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(M.Space2)) {
                OinkTextField(name, { name = it }, Modifier.weight(1f), placeholder = "列名")
                Box(Modifier.weight(1f)) { TypePicker() }
                OinkCheckboxLabel(key, { key = it }, "主键")
                OinkCheckboxLabel(nullable && !key && !identity, { nullable = it }, "可空", enabled = !key && !identity)
            }
        } else Column(verticalArrangement = Arrangement.spacedBy(M.Space1)) {
            Input("列名", name) { name = it }
            if (!locked) {
                OinkText("类型", style = styles.label)
                TypePicker()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(M.Space2)) {
                    if (create) OinkCheckboxLabel(key, { key = it }, "主键")
                    OinkCheckboxLabel(nullable && !key && !identity, { nullable = it }, "允许 NULL", enabled = !key && !identity)
                }
            }
        }
    }
    if (locked) {
        Notice("主键、自增或生成列仅可重命名，保留现有类型和约束。")
        return
    }
    if (original == null) OinkCheckboxLabel(identity, { identity = it }, "自增")
    if (original != null) {
        OinkText("当前默认值  ${original.default ?: "无"}", style = styles.caption)
        OinkCheckboxLabel(changeDefault, { changeDefault = it }, "修改默认值")
    }
    if (!identity && (original == null || changeDefault)) {
        OinkCheckboxLabel(hasDefault, { hasDefault = it }, "设置默认值")
        if (hasDefault) Input("字面量（无需引号，留空表示空字符串）", literal) { literal = it }
        else if (original != null) OinkText("将移除默认值", style = styles.caption, color = colors.warningText)
    }
}

@Composable
private fun DesignForm.Form() {
    val action = request.action
    var expanded by remember { mutableStateOf(columns.last()) }
    if (action == DesignAction.COMMENT) {
        OinkText("注释（留空移除）", style = styles.label)
        OinkTextField(comment, { comment = it }, Modifier.fillMaxWidth(), singleLine = false)
    }
    if (action == DesignAction.CREATE) Input("Schema", namespace) { namespace = it }
    if (action == DesignAction.CREATE || action == DesignAction.RENAME)
        Input(if (action == DesignAction.CREATE) "表名" else "新表名", name) { name = it }
    if (action == DesignAction.CREATE || action == DesignAction.ADD || action == DesignAction.ALTER) {
        columns.forEachIndexed { index, input ->
            key(input) {
                if (action == DesignAction.CREATE) {
                    OinkDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OinkText("${index + 1}   ${input.name.ifBlank { "新列" }}   ${input.type}",
                            Modifier.weight(1f).clickable { expanded = input }, style = styles.label)
                        Action("编辑第 ${index + 1} 列", icons.Edit) { expanded = input }
                        if (columns.size > 1) Action("移除第 ${index + 1} 列", icons.RemoveCircleOutline) {
                            columns.remove(input)
                            if (expanded === input) expanded = columns.last()
                        }
                    }
                }
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    if (expanded === input || maxWidth >= DbSizes.compact && LocalDensity.current.fontScale <= 1.2f)
                        Column(verticalArrangement = Arrangement.spacedBy(M.Space1)) { input.Fields(action, request.field) }
                }
            }
        }
        if (action == DesignAction.CREATE) OinkButton("再加一列", { expanded = ColumnInput(); columns.add(expanded) }, leadingIcon = icons.Add)
    }
}

@Composable
internal fun StructureDialog(request: DesignRequest, service: StructureEditor, dismiss: () -> Unit,
                             applied: (StructureEdit) -> Unit) {
    val form = remember(request) { DesignForm(request) }
    val destructive = request.action == DesignAction.DROP || request.action == DesignAction.REMOVE
    var plan by remember { mutableStateOf(if (destructive) form.build() else null) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmation by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var uncertain by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val preview = plan
    var dependencyInfo by remember(request) { mutableStateOf("尚未检查依赖") }
    LaunchedEffect(request) {
        if (destructive) {
            dependencyInfo = try {
                val refs = service.dependencies(requireNotNull(request.schema), request.field)
                if (refs.isEmpty()) "目录未列出直接依赖，最终以数据库检查为准。"
                else "直接依赖（最多显示 20 项）\n" + refs.take(20).joinToString("\n")
            } catch (e: Exception) { "依赖检查未完成 · ${e.display()}" }
        }
    }
    var discard by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = { if (!busy) { if (destructive || uncertain) dismiss() else discard = true } }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.widthIn(max = DbSizes.editor).fillMaxWidth().safeDrawingPadding().imePadding()
            .background(colors.surface).border(M.Hairline, colors.line)) {
            val padding = if (maxWidth < DbSizes.compact) M.Space3 else M.Space5
            Column(Modifier.fillMaxWidth().verticalScroll(key(preview) { rememberScrollState() }).padding(padding),
                verticalArrangement = Arrangement.spacedBy(M.Space2)) {
                OinkText(request.action.title + if (preview != null) " · SQL 预览" else "", style = styles.h3)
                val table = request.schema?.table
                OinkText(listOfNotNull(request.db, table?.namespace, table?.name, request.field?.name).joinToString("  /  "),
                    style = styles.mono, color = colors.accentText)
                OinkDivider()
                if (preview == null) form.Form()
                else {
                    val sql = remember(preview) { runCatching { service.preview(preview).joinToString(";\n", postfix = ";") } }
                    if (sql.isSuccess) SelectionContainer {
                        OinkText(sql.getOrThrow(), Modifier.fillMaxWidth().background(colors.well).padding(M.Space3), style = styles.mono)
                    } else Notice((sql.exceptionOrNull() as? DatabaseError)?.message ?: "无法生成预览。", true)
                    if (destructive) {
                        Notice(if (request.action == DesignAction.DROP) "将删除整张表、全部记录和表内索引，提交后无法撤销。"
                            else "将删除该列的全部数据及相关表内索引和约束，提交后无法撤销。", true)
                        Notice(dependencyInfo)
                        Input("输入 ${preview.confirmName} 确认删除", confirmation) { confirmation = it }
                    } else if (preview is StructureEdit.Alter) {
                        Notice("修改类型可能重写表。转换失败或已有数据违反非空约束时，整次修改回滚。")
                    }
                    if (busy) OinkProgress()
                    error?.let { Notice(it, true) }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(M.Space2)) {
                        OinkButton("取消", { if (destructive || uncertain) dismiss() else discard = true }, enabled = !busy)
                        if (!destructive && !uncertain) OinkButton("返回修改", { plan = null; error = null }, enabled = !busy)
                        if (!uncertain) OinkButton(if (destructive) "确认${request.action.title}" else "执行变更", {
                            busy = true
                            error = null
                            val confirmed = confirmation
                            scope.launch {
                                try {
                                    service.applyStructure(preview, confirmed)
                                } catch (e: Exception) {
                                    error = e.display()
                                    uncertain = (e as? DatabaseError)?.uncertain == true
                                    busy = false
                                    return@launch
                                }
                                applied(preview)
                            }
                        }, enabled = sql.isSuccess && !busy && (!destructive || confirmation == preview.confirmName),
                            variant = if (destructive) OinkButtonVariant.Danger else OinkButtonVariant.Accent)
                    }
                }
                if (preview == null) {
                    error?.let { Notice(it, true) }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(M.Space2)) {
                        OinkButton("取消", { discard = true })
                        OinkButton("预览 SQL", {
                            try {
                                val edit = form.build()
                                service.preview(edit)
                                error = null
                                plan = edit
                            } catch (e: Exception) { error = e.display() }
                        }, variant = OinkButtonVariant.Accent)
                    }
                }
            }
        }
    }
    if (discard) Dialog(onDismissRequest = { discard = false }) {
        Column(Modifier.background(colors.surface).padding(M.Space4)) {
            OinkText("放弃未执行的结构修改？", style = styles.h4)
            FlowRow {
                OinkButton("继续编辑", { discard = false })
                OinkButton("放弃修改", dismiss, variant = OinkButtonVariant.Danger)
            }
        }
    }
}
