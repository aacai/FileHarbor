package zhiqiu.dbviewer

import androidx.compose.runtime.*
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

internal sealed class Document(val id: Int, val db: String) {
    abstract val title: String
    open val dirty get() = false
    open val busy get() = false
    var pinned by mutableStateOf(false)
    var preview by mutableStateOf(false)
    fun keep() { preview = false }
    fun togglePin() { keep(); pinned = !pinned }
    val fullTitle get() = if (this is SqlTab) "$db / ${this.path ?: title}" else title
}

internal class DirectoryTab(id: Int, db: String, val views: Boolean?) : Document(id, db) {
    override val title = "$db / " + when (views) { true -> "视图"; false -> "表"; null -> "目录" }
    var filter by mutableStateOf("")
}

internal class TableTab(id: Int, table: Table, val view: Boolean) : Document(id, table.database) {
    var table by mutableStateOf(table)
    override val title get() = "$db / " + listOfNotNull(table.namespace, table.name).joinToString(".")
    val grid = CellSelection()
    var inspectorWidth by mutableStateOf(DbSizes.form)
    var filterColumn by mutableStateOf<String?>(null)
    var filterOperator by mutableStateOf(FilterOperator.CONTAINS)
    var previousFilterPage: Pair<Browse, Page>? = null
    val structureScroll = LazyListState()
    var selectedField by mutableStateOf<String?>(null)
    var searchOpen by mutableStateOf(false)
    var localSearch by mutableStateOf("")
    var forceGrid by mutableStateOf(false)
    var pending by mutableStateOf<(() -> Unit)?>(null)
    var columnFilter by mutableStateOf("")
    var request by mutableStateOf(Browse())
    var filter by mutableStateOf("")
    var structure by mutableStateOf(false)
    var revision by mutableIntStateOf(0)
    var page by mutableStateOf<Page?>(null)
    var failure by mutableStateOf<String?>(null)
    var status by mutableStateOf<String?>(null)
    var editor by mutableStateOf<Editor?>(null)
    var inspector by mutableStateOf(false)
    var inline by mutableStateOf<InlineEdit?>(null)
    var restoreKeys: List<String?>? = null
    fun acceptInput() {
        val cell = inline ?: return
        if (cell.changed) editor?.setValue(cell.column, cell.text)
        inline = null
    }
    fun leaveRecord(next: () -> Unit) {
        if (busy || editor?.uncertain == true) { inspector = true; return }
        acceptInput()
        if (dirty) pending = next else { clearEditor(); next() }
    }
    fun clearEditor() {
        inline = null
        editor = null
        inspector = false
    }
    fun review() {
        acceptInput()
        val edit = editor ?: return
        if (!busy && !edit.uncertain && edit.review == null && (edit.original == null || edit.draft.isNotEmpty())) {
            edit.review = Change(edit.schema, edit.original, edit.draft.toMap(),
                if (edit.original == null) Operation.INSERT else Operation.UPDATE)
        }
        inspector = true
    }
    override val dirty get() = inline?.changed == true || editor?.let { it.draft.isNotEmpty() || it.review != null || it.uncertain } == true
    override val busy get() = editor?.busy == true
}

internal class InlineEdit(val column: Int, initial: String) {
    var text by mutableStateOf(initial)
    var changed by mutableStateOf(false)
}

internal class CellSelection {
    val widths = mutableStateMapOf<String, androidx.compose.ui.unit.Dp>()
    var lastVisibleSelection: Pair<Int, Int>? = null
    var rangeEnd by mutableStateOf<Pair<Int, Int>?>(null)
    val cursor get() = rangeEnd ?: (row to column)
    fun select(row: Int, column: Int) {
        this.row = row
        this.column = column
        rangeEnd = null
    }
    var row by mutableIntStateOf(0)
    var column by mutableIntStateOf(0)
    val horizontal = ScrollState(0)
    val vertical = LazyListState()
}

internal class ObjectIndex(val session: Session, val scope: CoroutineScope) {
    var databases by mutableStateOf(session.databases)
    val tables = mutableStateMapOf<String, List<TableInfo>>()
    val errors = mutableStateMapOf<String, String>()
    private val permits = Semaphore(3)
    private val loading = mutableMapOf<String, kotlinx.coroutines.Job>()
    val expanded = mutableStateMapOf<String, Boolean>()
    val groups = mutableStateMapOf<Triple<String, String?, Boolean>, Boolean>()
    val schemas = mutableStateMapOf<Pair<String, String?>, Boolean>()
    val scroll = LazyListState()
    var filter by mutableStateOf("")
    var systems by mutableStateOf(false)

    fun load(db: String, refresh: Boolean = false) {
        if (!refresh && (db in tables || db in errors || loading[db]?.isActive == true)) return
        loading.remove(db)?.cancel()
        errors.remove(db)
        tables.remove(db)
        loading[db] = scope.launch {
            try { tables[db] = permits.withPermit { session.source.tables(db) } }
            catch (e: Exception) { errors[db] = e.display() }
        }
    }
}

// One instance per connection. IDs are never reused, including after closing and reopening a table.
internal class Documents(val session: Session, val scope: CoroutineScope, val release: (Int) -> Unit = {}) {
    val index = ObjectIndex(session, scope)
    val tabs = mutableStateListOf<Document>()
    private val recent = mutableStateListOf<Document>()
    private var serial = 0
    private var queryNumber = 0
    val active get() = recent.firstOrNull()
    var tree by mutableStateOf(false)
    var hideRail by mutableStateOf(false)
    var jump by mutableStateOf(false)
    var listOpen by mutableStateOf(false)
    var queryPicker by mutableStateOf(false)
    private var cycle: List<Document>? = null

    fun cycleNext(reverse: Boolean) {
        val order = cycle ?: recent.toList()
        if (order.size < 2) return
        val next = (order.indexOf(active) + if (reverse) order.size - 1 else 1) % order.size
        focus(order[next])
        cycle = order
    }
    fun endCycle() { cycle = null }

    fun label(doc: Document): String = when (doc) {
        is TableTab -> TableIdentity(doc.table, doc.view).label(tabs.filterIsInstance<TableTab>().map { TableIdentity(it.table, it.view) })
        is DirectoryTab -> "目录"
        is SqlTab -> if (tabs.any { it !== doc && it.title == doc.title }) "${doc.db} · ${doc.title}" else doc.title
    }


    fun focus(doc: Document) {
        cycle = null
        if (doc !in tabs) tabs.add(doc)
        listOpen = false
        queryPicker = false
        if (doc is TableTab) {
            index.load(doc.db)
            index.expanded[doc.db] = true
            index.schemas[doc.db to doc.table.namespace] = true
            index.groups[Triple(doc.db, doc.table.namespace, doc.view)] = true
        }
        recent.remove(doc)
        recent.add(0, doc)
        tree = false
        jump = false
    }

    fun previous() { recent.getOrNull(1)?.let(::focus) }
    fun close(doc: Document) {
        cycle = null
        tabs.remove(doc)
        recent.remove(doc)
        release(doc.id)
    }
    fun directory(db: String, views: Boolean? = null) {
        index.load(db)
        index.expanded[db] = true
        val existing = tabs.filterIsInstance<DirectoryTab>().firstOrNull()
        if (existing != null && existing.db == db && existing.views == views) return focus(existing)
        if (existing != null) close(existing)
        focus(DirectoryTab(++serial, db, views))
    }

    fun open(db: String, item: TableInfo, preview: Boolean = false) {
        val table = Table(db, item.name, item.namespace)
        val view = item.engine == "VIEW"
        val existing = tabs.filterIsInstance<TableTab>().find { it.table == table && it.view == view }
        if (existing != null) {
            if (!preview || active === existing) existing.keep()
            focus(existing)
            return
        }
        val next = TableTab(++serial, table, view)
        if (preview) {
            val old = tabs.filterIsInstance<TableTab>().find { it.preview }
            if (old != null) {
                if (old.dirty || old.pinned || old.busy || old.editor != null) old.keep()
                else {
                    val position = tabs.indexOf(old)
                    close(old)
                    tabs.add(position, next)
                }
            }
            next.preview = true
        }
        focus(next)
    }
    fun structureApplied(edit: StructureEdit) {
        val target = edit.table
        index.load(target.database, refresh = true)
        val tab = tabs.filterIsInstance<TableTab>().find { it.table == target && !it.view }
        if (edit is StructureEdit.Drop) {
            if (tab != null) {
                close(tab)
            }
            directory(target.database)
            return
        }
        if (edit is StructureEdit.Create) {
            open(target.database, TableInfo(target.name, "PostgreSQL", null, "", target.namespace))
        }
        val current = (if (edit is StructureEdit.Create) active as? TableTab else tab) ?: return
        if (edit is StructureEdit.Rename) current.table = target.copy(name = edit.name)
        current.keep()
        current.selectedField = null
        current.grid.select(0, 0)
        current.page = null
        current.failure = null
        current.columnFilter = ""
        val invalidFilter = edit is StructureEdit.Remove && edit.field.name == current.request.condition?.column ||
            edit is StructureEdit.Alter && edit.field.name != edit.name && edit.field.name == current.request.condition?.column
        current.request = current.request.copy(sort = null, number = 0,
            condition = current.request.condition.takeUnless { invalidFilter })
        if (invalidFilter) current.filterColumn = null
        current.status = "已更新表结构"
        current.revision++
    }

    fun query(db: String, file: Script? = null) {
        val existing = tabs.filterIsInstance<SqlTab>().find { file != null && it.path == file.path && it.db == db }
        focus(existing ?: SqlTab(++serial, db, ++queryNumber, file))
    }
}
