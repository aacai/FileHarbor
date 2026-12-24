package zhiqiu.dbviewer

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.launch
import zhiqiu.applewidgets.kmp.oink.basic.*
import zhiqiu.applewidgets.kmp.oink.form.OinkTextField
import zhiqiu.applewidgets.kmp.oink.layout.OinkDivider
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics as M


internal class Editor(val schema: Schema, val original: Values?, val truncated: Boolean = false) {
    val draft = mutableStateMapOf<Int, String?>()
    fun setValue(column: Int, value: String?) {
        if (original != null && original[column] == value) draft.remove(column) else draft[column] = value
    }
    var review by mutableStateOf<Change?>(null)
    var confirmingDiscard by mutableStateOf(false)
    var busy by mutableStateOf(false)
    var conflict by mutableStateOf<Values?>(null)
    var failure by mutableStateOf<String?>(null)
    var uncertain by mutableStateOf(false)
    var filter by mutableStateOf("")
}

@Composable
internal fun Editor.EditRecord(source: Catalog, scope: kotlinx.coroutines.CoroutineScope, close: () -> Unit, finish: (String) -> Unit, collapse: () -> Unit) {
    val before = original
    val insert = before == null
    val writable = schema.readOnly == null && !truncated
    val change = review
    val deleting = change?.op == Operation.DELETE
    val title = when {
        confirmingDiscard -> "放弃未提交的修改？"
        change != null -> "确认${change.op.label} 1 行"
        insert -> "新增记录"
        writable -> "编辑记录"
        else -> "查看记录"
    }
    Box(Modifier.fillMaxSize().background(colors.bg), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = DbSizes.editor).fillMaxSize().background(colors.surface)) {
            Row(Modifier.fillMaxWidth().padding(M.Space3), verticalAlignment = Alignment.CenterVertically) {
                Heading(when { deleting -> icons.Delete; insert -> icons.Add; else -> icons.Edit }, title, Modifier.weight(1f))
                if (!insert && change == null && !confirmingDiscard && !uncertain) Action("收起记录", icons.ViewSidebar, click = collapse)
                if (!insert && writable && !confirmingDiscard && change == null) {
                    OinkButton("删除", { review = Change(schema, before, emptyMap(), Operation.DELETE) },
                        variant = OinkButtonVariant.Danger, leadingIcon = icons.DeleteOutline)
                }
            }
            OinkText("${schema.table.database}   /   ${listOfNotNull(schema.table.namespace, schema.table.name).joinToString(".")}", Modifier.padding(horizontal = M.Space3),
                style = styles.mono, color = colors.text2)
            if (before != null && schema.keys.isNotEmpty()) OinkText(schema.keys.joinToString("   ") {
                "${schema.fields[it].name} = ${before[it]}"
            }, Modifier.padding(M.Space3), style = styles.label)
            if (truncated) Notice("记录包含超长字段，仅显示预览，禁止写入。")
            if (deleting) Notice("删除后无法在工作台撤销。请核对定位键和原始内容。", true)
            if (change == null && !confirmingDiscard && schema.fields.size > 8)
                OinkTextField(filter, { filter = it }, Modifier.fillMaxWidth().padding(M.Space2),
                    leadingIcon = icons.Search, placeholder = "查找字段", showClear = true)
            OinkDivider()
            key(change, confirmingDiscard) {
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(M.Space3),
                    verticalArrangement = Arrangement.spacedBy(M.Space3)) {
                    items(schema.fields.size) { i ->
                        val field = schema.fields[i]
                        val original = before?.get(i)
                        val present = i in draft
                        val value = if (present) draft[i] else original
                        if (change != null || confirmingDiscard) {
                            val server = conflict
                            if (deleting || present || server != null && server[i] != original) {
                                OinkText(field.name, style = styles.label)
                                if (!insert) OinkText("原值   ${displayValue(original)}", color = colors.text2)
                                if (server != null && server[i] != original)
                                    OinkText("冲突时   ${displayValue(server[i])}", color = colors.warningText)
                                if (!deleting && present) OinkText("新值   ${displayValue(value)}", color = colors.accentText)
                                OinkDivider()
                            }
                            if (i == 0 && insert && draft.isEmpty()) Notice("全部字段由数据库填入默认值。")
                        } else if (field.name.contains(filter.trim(), true)) {
                            val editable = writable && field.editable(insert)
                            Column(verticalArrangement = Arrangement.spacedBy(M.Space1)) {
                                OinkText(field.name, style = styles.label, color = if (present) colors.accentText else colors.text)
                                OinkText(field.type + when {
                                    field.auto -> " · 自增"
                                    field.generated -> " · 生成列"
                                    field.binary -> " · 十六进制只读"
                                    !field.nullable -> " · 非空"
                                    else -> ""
                                }, style = styles.caption, color = colors.text2)
                                if (editable) {
                                    fun set(v: String?) {
                                        setValue(i, v)
                                    }
                                    val multi = field.type.contains("text") || field.type == "json" || value?.contains('\n') == true
                                    OinkTextField(value.orEmpty(), { set(it) },
                                        Modifier.fillMaxWidth().then(if (multi) Modifier.heightIn(max = DbSizes.sqlHeight) else Modifier),
                                        singleLine = !multi, placeholder = when {
                                            insert && !present -> field.default?.let { "默认值 $it" } ?: "未填，使用数据库默认值"
                                            value == null -> "NULL"
                                            else -> "空字符串"
                                        })
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(M.Space1)) {
                                        if (field.nullable) OinkButton("设为 NULL", { set(null) }, variant = OinkButtonVariant.Ghost)
                                        if (value == null) OinkButton("设为空串", { set("") }, variant = OinkButtonVariant.Ghost)
                                        if (present) OinkButton("还原", { draft.remove(i) }, variant = OinkButtonVariant.Ghost,
                                            leadingIcon = icons.Undo)
                                    }
                                } else OinkText(if (insert) "自动填入" else displayValue(value), style = styles.mono)
                            }
                        }
                    }
                }
            }
            failure?.let { Notice(it, true) }
            if (busy) OinkProgress()
            OinkDivider()
            FlowRow(Modifier.fillMaxWidth().padding(M.Space2),
                horizontalArrangement = Arrangement.spacedBy(M.Space2, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(M.Space1)) {
                when {
                    uncertain -> OinkButton("返回并重新读取", { finish("请核对数据库中的实际结果。") })
                    confirmingDiscard -> {
                        OinkButton("继续编辑", { confirmingDiscard = false })
                        OinkButton("放弃修改", close, variant = OinkButtonVariant.Danger)
                    }
                    change != null -> {
                        OinkButton("返回编辑", { review = null; failure = null; conflict = null }, enabled = !busy)
                        OinkButton(if (deleting) "确认删除" else "提交更改", {
                            busy = true
                            failure = null
                            scope.launch {
                                try {
                                    source.commit(change)
                                    finish("已${change.op.label} 1 行")
                                } catch (e: Exception) {
                                    failure = e.display()
                                    conflict = (e as? DatabaseError)?.conflictingRow
                                    uncertain = (e as? DatabaseError)?.uncertain == true
                                } finally { busy = false }
                            }
                        }, enabled = !busy && conflict == null, variant = if (deleting) OinkButtonVariant.Danger else OinkButtonVariant.Accent,
                            leadingIcon = if (deleting) icons.Delete else icons.Check)
                    }
                    else -> {
                        OinkButton(if (draft.isEmpty()) "返回表格" else "取消", {
                            if (draft.isEmpty()) close() else confirmingDiscard = true
                        })
                        if (writable) OinkButton("查看更改", {
                            review = Change(schema, before, draft.toMap(), if (insert) Operation.INSERT else Operation.UPDATE)
                        }, enabled = insert || draft.isNotEmpty(), variant = OinkButtonVariant.Accent, leadingIcon = icons.Save)
                    }
                }
            }
        }
    }
}

private fun displayValue(value: String?) = when (value) {
    null -> "NULL"
    "" -> "空字符串"
    else -> value
}
