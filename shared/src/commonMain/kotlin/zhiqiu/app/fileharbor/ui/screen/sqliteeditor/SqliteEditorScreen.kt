package zhiqiu.app.fileharbor.ui.screen.sqliteeditor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Save
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.cancel
import fileharbor.shared.generated.resources.db_begin
import fileharbor.shared.generated.resources.db_commit
import fileharbor.shared.generated.resources.db_connected
import fileharbor.shared.generated.resources.db_connecting
import fileharbor.shared.generated.resources.db_connection_failed
import fileharbor.shared.generated.resources.db_delete
import fileharbor.shared.generated.resources.db_detail_back
import fileharbor.shared.generated.resources.db_export_csv
import fileharbor.shared.generated.resources.db_filter
import fileharbor.shared.generated.resources.db_filter_placeholder
import fileharbor.shared.generated.resources.db_insert
import fileharbor.shared.generated.resources.db_no_tables_detail
import fileharbor.shared.generated.resources.db_query_history
import fileharbor.shared.generated.resources.db_rollback
import fileharbor.shared.generated.resources.db_save
import fileharbor.shared.generated.resources.db_value
import fileharbor.shared.generated.resources.db_value_placeholder
import fileharbor.shared.generated.resources.sqlite_affected
import fileharbor.shared.generated.resources.sqlite_data
import fileharbor.shared.generated.resources.sqlite_edit
import fileharbor.shared.generated.resources.sqlite_editor_title
import fileharbor.shared.generated.resources.sqlite_indexes
import fileharbor.shared.generated.resources.sqlite_no_tables
import fileharbor.shared.generated.resources.sqlite_open
import fileharbor.shared.generated.resources.sqlite_read_only
import fileharbor.shared.generated.resources.sqlite_rows
import fileharbor.shared.generated.resources.sqlite_run
import fileharbor.shared.generated.resources.sqlite_save_as
import fileharbor.shared.generated.resources.sqlite_save_failed
import fileharbor.shared.generated.resources.sqlite_save_success
import fileharbor.shared.generated.resources.sqlite_sql
import fileharbor.shared.generated.resources.sqlite_sql_hint
import fileharbor.shared.generated.resources.sqlite_structure
import fileharbor.shared.generated.resources.sqlite_tables
import fileharbor.shared.generated.resources.sqlite_triggers
import fileharbor.shared.generated.resources.sqlite_views
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zhiqiu.applewidgets.kmp.oink.overlay.OinkToastVariant
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.app.fileharbor.core.util.SqliteColumnInfo
import zhiqiu.app.fileharbor.core.util.openRemoteSession
import zhiqiu.app.fileharbor.core.util.SqliteObjectInfo
import zhiqiu.app.fileharbor.data.DbQueryHistory
import zhiqiu.app.fileharbor.core.util.SqliteQueryResult
import zhiqiu.app.fileharbor.ui.component.AppDialog
import zhiqiu.app.fileharbor.ui.component.rememberCustomToastState
import zhiqiu.app.fileharbor.ui.m3.Button
import zhiqiu.app.fileharbor.ui.m3.CircularProgressIndicator
import zhiqiu.app.fileharbor.ui.m3.HorizontalDivider
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.IconButton
import zhiqiu.app.fileharbor.ui.m3.OutlinedTextField
import zhiqiu.app.fileharbor.ui.m3.Scaffold
import zhiqiu.app.fileharbor.ui.m3.Text
import zhiqiu.app.fileharbor.ui.m3.TextButton
import zhiqiu.app.fileharbor.ui.m3.TopAppBar
import zhiqiu.app.fileharbor.ui.m3.VerticalDivider
import zhiqiu.app.fileharbor.ui.navigation.LocalDbManagerRepository
import zhiqiu.app.fileharbor.ui.screen.lan.components.rememberFilePickerLauncher
import zhiqiu.app.fileharbor.ui.util.WindowSizeClass
import zhiqiu.app.fileharbor.ui.util.rememberWindowSizeClass

private enum class SqliteTab { OBJECTS, DATA, SQL, STRUCTURE }

@Composable
fun SqliteEditorScreenContent(
    filePath: String,
    onBack: () -> Unit,
    connectionId: String? = null,
) {
    val repository = LocalDbManagerRepository.current
    val viewModel: SqliteEditorViewModel = viewModel { SqliteEditorViewModel(repository) }
    val state by viewModel.state.collectAsState()
    val history by repository.history.collectAsState()
    val sizeClass = rememberWindowSizeClass()
    val toast = rememberCustomToastState()
    val scope = rememberCoroutineScope()
    var sqlDraft by remember { mutableStateOf("") }
    var centerTab by remember { mutableStateOf(SqliteTab.DATA) }
    var mobileTab by remember { mutableStateOf(SqliteTab.OBJECTS) }

    val openLabel = stringResource(Res.string.sqlite_open)
    val saveLabel = stringResource(Res.string.sqlite_save_as)
    val readOnlyLabel = stringResource(Res.string.sqlite_read_only)
    val editLabel = stringResource(Res.string.sqlite_edit)
    val savedMsg = stringResource(Res.string.sqlite_save_success)
    val saveFailedMsg = stringResource(Res.string.sqlite_save_failed)
    val dataLabel = stringResource(Res.string.sqlite_data)
    val sqlLabel = stringResource(Res.string.sqlite_sql)
    val structureLabel = stringResource(Res.string.sqlite_structure)
    val objectsLabel = stringResource(Res.string.sqlite_tables)
    val runLabel = stringResource(Res.string.sqlite_run)
    val hintLabel = stringResource(Res.string.sqlite_sql_hint)
    val connectingLabel = stringResource(Res.string.db_connecting)
    val connectedLabel = stringResource(Res.string.db_connected)
    val connectionFailedLabel = stringResource(Res.string.db_connection_failed)
    val backLabel = stringResource(Res.string.db_detail_back)

    val openLauncher = rememberFilePickerLauncher { picked ->
        if (picked != null) viewModel.open(picked.path)
    }
    val saver = rememberBytesFileSaver { ok ->
        scope.launch { toast.show(if (ok) savedMsg else saveFailedMsg) }
    }

    var connecting by remember(connectionId) { mutableStateOf(connectionId != null) }
    LaunchedEffect(filePath, connectionId) {
        val connection = connectionId?.let { id ->
            repository.connections.value.firstOrNull { it.id == id }
        }
        if (connection != null) {
            connecting = true
            toast.show(connectingLabel, OinkToastVariant.Info)
            runCatching {
                val remote = openRemoteSession(
                    connection.type,
                    connection.host,
                    connection.port,
                    connection.database,
                    connection.username,
                    repository.decryptedPassword(connection),
                )
                viewModel.openSession(remote, connection.name)
            }.onFailure { throwable ->
                connecting = false
                toast.show(
                    "$connectionFailedLabel：${throwable.message ?: ""}",
                    OinkToastVariant.Danger,
                )
            }
        } else if (filePath.isNotBlank()) {
            viewModel.open(filePath)
            runCatching {
                repository.addRecentFile(filePath, java.io.File(filePath).name)
            }
        }
    }
    LaunchedEffect(state.error) {
        state.error?.let { message ->
            connecting = false
            toast.show(message, OinkToastVariant.Danger)
        }
    }
    LaunchedEffect(state.fileName, state.objects, state.error) {
        if (connectionId != null && state.error == null && !state.isLoading && state.fileName.isNotBlank()) {
            connecting = false
            toast.show(connectedLabel, OinkToastVariant.Success)
        }
    }
    DisposableEffect(Unit) { onDispose { viewModel.close() } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.fileName.ifBlank { stringResource(Res.string.sqlite_editor_title) } +
                            if (state.dirty) " *" else "",
                        style = OinkTheme.textStyles.body,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = backLabel)
                    }
                },
                actions = {
                    if (connectionId != null) {
                        TextButton(onClick = onBack) { Text(backLabel) }
                    }
                    IconButton(onClick = { openLauncher.launch() }) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = openLabel)
                    }
                    IconButton(onClick = { viewModel.setReadOnly(!state.readOnly) }) {
                        Icon(
                            if (state.readOnly) Icons.Outlined.Edit else Icons.Outlined.Lock,
                            contentDescription = if (state.readOnly) editLabel else readOnlyLabel,
                        )
                    }
                    IconButton(
                        enabled = state.sourcePath.isNotBlank(),
                        onClick = {
                            scope.launch {
                                val bytes = viewModel.exportBytes()
                                if (bytes != null) saver.save(state.fileName, bytes)
                                else toast.show(saveFailedMsg)
                            }
                        },
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = saveLabel)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = if (sizeClass == WindowSizeClass.COMPACT) 12.dp else 16.dp)
                .padding(top = 8.dp)
                .then(if (sizeClass == WindowSizeClass.COMPACT) Modifier.navigationBarsPadding() else Modifier),
        ) {
            state.error?.let { message ->
                Text(
                    text = message,
                    color = OinkTheme.colors.danger,
                    style = OinkTheme.textStyles.label,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.height(32.dp).padding(4.dp))
            }
            if (state.objects.isEmpty() && !state.isLoading && state.error == null) {
                Text(
                    text = stringResource(Res.string.sqlite_no_tables),
                    style = OinkTheme.textStyles.body,
                    color = OinkTheme.colors.text2,
                    modifier = Modifier.padding(16.dp),
                )
                Text(
                    text = stringResource(Res.string.db_no_tables_detail),
                    style = OinkTheme.textStyles.caption,
                    color = OinkTheme.colors.text2,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            when (sizeClass) {
                WindowSizeClass.EXPANDED -> {
                    Row(modifier = Modifier.fillMaxSize().weight(1f)) {
                        Box(Modifier.width(240.dp).fillMaxSize()) {
                            ObjectList(state.objects, state.selectedObject) { viewModel.selectObject(it) }
                        }
                        VerticalDivider()
                        Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                            CenterTabs(state, centerTab, { centerTab = it }, sqlDraft, { sqlDraft = it }, viewModel, runLabel, hintLabel, history, saver)
                        }
                        VerticalDivider()
                        Box(Modifier.width(300.dp).fillMaxSize()) { StructurePanel(state) }
                    }
                }
                WindowSizeClass.MEDIUM -> {
                    Row(modifier = Modifier.fillMaxSize().weight(1f)) {
                        Box(Modifier.width(200.dp).fillMaxSize()) {
                            ObjectList(state.objects, state.selectedObject) { viewModel.selectObject(it) }
                        }
                        VerticalDivider()
                        Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                            CenterTabs(state, centerTab, { centerTab = it }, sqlDraft, { sqlDraft = it }, viewModel, runLabel, hintLabel, history, saver, includeStructure = true)
                        }
                    }
                }
                WindowSizeClass.COMPACT -> {
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        listOf(SqliteTab.OBJECTS to objectsLabel, SqliteTab.DATA to dataLabel, SqliteTab.SQL to sqlLabel, SqliteTab.STRUCTURE to structureLabel)
                            .forEach { (tab, label) ->
                                TextButton(onClick = { mobileTab = tab }) {
                                    Text(label, color = if (mobileTab == tab) OinkTheme.colors.accent else OinkTheme.colors.text2)
                                }
                            }
                    }
                    when (mobileTab) {
                        SqliteTab.OBJECTS -> ObjectList(state.objects, state.selectedObject) {
                            viewModel.selectObject(it)
                            mobileTab = SqliteTab.DATA
                        }
                        SqliteTab.DATA -> DataTable(state.result, state.selectedObject, state.columns, viewModel, !state.readOnly, saver)
                        SqliteTab.SQL -> SqlPanel(sqlDraft, { sqlDraft = it }, viewModel, state.readOnly, runLabel, hintLabel, history, saver, state.columns)
                        SqliteTab.STRUCTURE -> StructurePanel(state)
                    }
                }
            }
        }
    }
}

@Composable
private fun CenterTabs(
    state: SqliteEditorUiState,
    tab: SqliteTab,
    onTabChange: (SqliteTab) -> Unit,
    sqlDraft: String,
    onSqlDraftChange: (String) -> Unit,
    viewModel: SqliteEditorViewModel,
    runLabel: String,
    hintLabel: String,
    history: List<DbQueryHistory>,
    saver: BytesFileSaver,
    includeStructure: Boolean = false,
) {
    val dataLabel = stringResource(Res.string.sqlite_data)
    val sqlLabel = stringResource(Res.string.sqlite_sql)
    val structureLabel = stringResource(Res.string.sqlite_structure)
    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        TextButton(onClick = { onTabChange(SqliteTab.DATA) }) {
            Text(dataLabel, color = if (tab == SqliteTab.DATA) OinkTheme.colors.accent else OinkTheme.colors.text2)
        }
        TextButton(onClick = { onTabChange(SqliteTab.SQL) }) {
            Text(sqlLabel, color = if (tab == SqliteTab.SQL) OinkTheme.colors.accent else OinkTheme.colors.text2)
        }
        if (includeStructure) {
            TextButton(onClick = { onTabChange(SqliteTab.STRUCTURE) }) {
                Text(structureLabel, color = if (tab == SqliteTab.STRUCTURE) OinkTheme.colors.accent else OinkTheme.colors.text2)
            }
        }
    }
    HorizontalDivider()
    when (tab) {
        SqliteTab.DATA -> DataTable(state.result, state.selectedObject, state.columns, viewModel, !state.readOnly, saver)
        SqliteTab.SQL -> SqlPanel(sqlDraft, onSqlDraftChange, viewModel, state.readOnly, runLabel, hintLabel, history, saver, state.columns)
        SqliteTab.STRUCTURE -> StructurePanel(state)
        SqliteTab.OBJECTS -> Unit
    }
}

@Composable
private fun ObjectList(
    objects: List<SqliteObjectInfo>,
    selected: String?,
    onSelect: (String) -> Unit,
) {
    val tablesLabel = stringResource(Res.string.sqlite_tables)
    val viewsLabel = stringResource(Res.string.sqlite_views)
    val indexesLabel = stringResource(Res.string.sqlite_indexes)
    val triggersLabel = stringResource(Res.string.sqlite_triggers)
    val groups = listOf(
        "table" to tablesLabel,
        "view" to viewsLabel,
        "index" to indexesLabel,
        "trigger" to triggersLabel,
    )
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        groups.forEach { (type, label) ->
            val items = objects.filter { it.type.equals(type, ignoreCase = true) }
            item {
                Text(
                    text = "$label (${items.size})",
                    style = OinkTheme.textStyles.label,
                    color = OinkTheme.colors.text2,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
            items(items) { obj ->
                val active = obj.name == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(obj.name) }
                        .background(if (active) OinkTheme.colors.accent.copy(alpha = 0.12f) else Color.Transparent)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = obj.name,
                        style = OinkTheme.textStyles.body,
                        color = if (active) OinkTheme.colors.accent else OinkTheme.colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun DataTable(
    result: SqliteQueryResult?,
    tableName: String?,
    columns: List<SqliteColumnInfo>,
    viewModel: SqliteEditorViewModel,
    canWrite: Boolean,
    saver: BytesFileSaver,
) {
    var filter by remember { mutableStateOf("") }
    var sortIndex by remember { mutableStateOf<Int?>(null) }
    var sortAsc by remember { mutableStateOf(true) }
    var page by remember { mutableStateOf(0) }
    var selectedRow by remember { mutableStateOf<Int?>(null) }
    var editCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var editValue by remember { mutableStateOf("") }
    var showInsert by remember { mutableStateOf(false) }
    var insertValues by remember { mutableStateOf(emptyMap<String, String>()) }

    if (result == null) {
        Text(stringResource(Res.string.sqlite_sql_hint), color = OinkTheme.colors.text2, style = OinkTheme.textStyles.label)
        return
    }
    if (!result.isSelect) {
        Text(
            text = stringResource(Res.string.sqlite_affected, result.affectedRows),
            style = OinkTheme.textStyles.body,
            color = OinkTheme.colors.accent,
            modifier = Modifier.padding(12.dp),
        )
        return
    }
    if (result.rows.isEmpty()) {
        Text(stringResource(Res.string.sqlite_no_tables), style = OinkTheme.textStyles.body, color = OinkTheme.colors.text2)
        return
    }

    val indexed = result.rows.mapIndexed { index, row -> index to row }
    val filtered = if (filter.isBlank()) {
        indexed
    } else {
        indexed.filter { (_, row) -> row.any { cell -> cell.contains(filter, ignoreCase = true) } }
    }
    var sorted = sortIndex?.let { index ->
        filtered.sortedBy { (_, row) -> row.getOrNull(index) ?: "" }
    } ?: filtered
    if (!sortAsc) sorted = sorted.reversed()
    val pageSize = 100
    val pageCount = (sorted.size + pageSize - 1) / pageSize
    val safePage = page.coerceIn(0, maxOf(0, pageCount - 1))
    val pageRows = sorted.drop(safePage * pageSize).take(pageSize)
    val pkColumn = columns.firstOrNull { it.primaryKey }?.name ?: "rowid"
    val pkIndex = result.columns.indexOf(pkColumn)

    fun primaryKeyOf(rowIndex: Int): String =
        result.rows.getOrNull(rowIndex)?.getOrNull(pkIndex) ?: "NULL"

    val scroll = rememberScrollState()
    Column(modifier = Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
            OutlinedTextField(
                value = filter,
                onValueChange = { filter = it; page = 0 },
                placeholderText = stringResource(Res.string.db_filter_placeholder),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(6.dp))
            IconButton(enabled = canWrite && tableName != null, onClick = {
                insertValues = columns.associate { it.name to "" }
                showInsert = true
            }) { Icon(Icons.Outlined.Add, contentDescription = stringResource(Res.string.db_insert)) }
            IconButton(enabled = canWrite && tableName != null && selectedRow != null, onClick = {
                val row = selectedRow ?: return@IconButton
                viewModel.deleteRow(tableName!!, pkColumn, primaryKeyOf(row))
                selectedRow = null
            }) { Icon(Icons.Default.Delete, contentDescription = stringResource(Res.string.db_delete)) }
            TextButton(onClick = {
                val csv = buildString {
                    append(result.columns.joinToString(",") { csvCell(it) }).append('\n')
                    result.rows.forEach { row -> append(row.joinToString(",") { csvCell(it) }).append('\n') }
                }
                saver.save("${tableName ?: "result"}.csv", csv.toByteArray())
            }) { Text(stringResource(Res.string.db_export_csv)) }
        }
        Row(modifier = Modifier.horizontalScroll(scroll).background(OinkTheme.colors.card)) {
            result.columns.forEachIndexed { index, column ->
                Text(
                    text = if (sortIndex == index) "$column ${if (sortAsc) "↑" else "↓"}" else column,
                    style = OinkTheme.textStyles.label,
                    color = if (sortIndex == index) OinkTheme.colors.accent else OinkTheme.colors.text,
                    modifier = Modifier
                        .width(160.dp)
                        .clickable {
                            sortAsc = if (sortIndex == index) !sortAsc else true
                            sortIndex = index
                        }
                        .padding(10.dp),
                )
            }
        }
        HorizontalDivider()
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth().horizontalScroll(scroll)) {
            items(pageRows) { (rowIndex, row) ->
                val active = rowIndex == selectedRow
                Row(
                    modifier = Modifier
                        .background(if (active) OinkTheme.colors.accent.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable { selectedRow = rowIndex },
                ) {
                    row.forEachIndexed { colIndex, cell ->
                        Text(
                            text = cell,
                            style = OinkTheme.textStyles.caption,
                            color = if (cell == "NULL" || cell.startsWith("<BLOB")) OinkTheme.colors.text2 else OinkTheme.colors.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .width(160.dp)
                                .clickable(enabled = canWrite && tableName != null) {
                                    editCell = rowIndex to colIndex
                                    editValue = if (cell == "NULL") "" else cell
                                }
                                .padding(10.dp),
                        )
                    }
                }
                HorizontalDivider()
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
            TextButton(onClick = { page = (safePage - 1).coerceAtLeast(0) }) { Text("‹") }
            Text("${safePage + 1}/${maxOf(1, pageCount)}", style = OinkTheme.textStyles.caption)
            TextButton(onClick = { page = (safePage + 1).coerceAtMost(maxOf(0, pageCount - 1)) }) { Text("›") }
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(Res.string.sqlite_rows, sorted.size) + (tableName?.let { " · $it" } ?: ""),
                style = OinkTheme.textStyles.caption,
                color = OinkTheme.colors.text2,
            )
        }
    }

    val editing = editCell
    if (editing != null && tableName != null) {
        AppDialog(
            onDismiss = { editCell = null },
            title = { Text("${result.columns[editing.second]} · ${stringResource(Res.string.db_value)}", style = OinkTheme.textStyles.body) },
            buttons = {
                TextButton(onClick = { editCell = null }) { Text(stringResource(Res.string.cancel)) }
                Button(onClick = {
                    viewModel.updateCell(
                        tableName,
                        pkColumn,
                        primaryKeyOf(editing.first),
                        result.columns[editing.second],
                        editValue,
                    )
                    editCell = null
                }) { Text(stringResource(Res.string.db_save)) }
            },
        ) {
            OutlinedTextField(
                value = editValue,
                onValueChange = { editValue = it },
                placeholderText = stringResource(Res.string.db_value_placeholder),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showInsert && tableName != null) {
        AppDialog(
            onDismiss = { showInsert = false },
            title = { Text(stringResource(Res.string.db_insert), style = OinkTheme.textStyles.body) },
            buttons = {
                TextButton(onClick = { showInsert = false }) { Text(stringResource(Res.string.cancel)) }
                Button(onClick = {
                    viewModel.insertRow(tableName, columns.map { it.name to (insertValues[it.name] ?: "") })
                    showInsert = false
                }) { Text(stringResource(Res.string.db_save)) }
            },
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                columns.forEach { column ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = column.name,
                            style = OinkTheme.textStyles.label,
                            color = OinkTheme.colors.text2,
                            modifier = Modifier.width(96.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        OutlinedTextField(
                            value = insertValues[column.name] ?: "",
                            onValueChange = { insertValues = insertValues + (column.name to it) },
                            placeholderText = stringResource(Res.string.db_value_placeholder),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}

private fun csvCell(value: String): String =
    if (value.contains(',') || value.contains('"') || value.contains('\n')) {
        "\"${value.replace("\"", "\"\"")}\""
    } else {
        value
    }

@Composable
private fun SqlPanel(
    draft: String,
    onDraftChange: (String) -> Unit,
    viewModel: SqliteEditorViewModel,
    readOnly: Boolean,
    runLabel: String,
    hintLabel: String,
    history: List<DbQueryHistory>,
    saver: BytesFileSaver,
    columns: List<SqliteColumnInfo>,
) {
    Column(modifier = Modifier.fillMaxSize().imePadding().padding(vertical = 8.dp)) {
        OutlinedTextField(
            value = draft,
            onValueChange = onDraftChange,
            modifier = Modifier.fillMaxWidth().height(140.dp),
            placeholderText = hintLabel,
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { viewModel.runSql(draft) }) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(runLabel)
            }
            Spacer(Modifier.width(6.dp))
            TextButton(onClick = { viewModel.beginTransaction() }) { Text(stringResource(Res.string.db_begin)) }
            TextButton(onClick = { viewModel.commitTransaction() }) { Text(stringResource(Res.string.db_commit)) }
            TextButton(onClick = { viewModel.rollbackTransaction() }) { Text(stringResource(Res.string.db_rollback)) }
        }
        if (readOnly) {
            Text(
                text = stringResource(Res.string.sqlite_read_only),
                style = OinkTheme.textStyles.caption,
                color = OinkTheme.colors.text2,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        HorizontalDivider()
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            DataTable(viewModel.state.value.result, null, columns, viewModel, !readOnly, saver)
        }
        if (history.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.db_query_history),
                style = OinkTheme.textStyles.label,
                color = OinkTheme.colors.text2,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
            )
            Column(modifier = Modifier.height(120.dp).verticalScroll(rememberScrollState())) {
                history.take(20).forEach { entry ->
                    TextButton(onClick = { onDraftChange(entry.sql) }) {
                        Text(
                            text = entry.sql,
                            style = OinkTheme.textStyles.caption,
                            color = if (entry.success) OinkTheme.colors.text else OinkTheme.colors.danger,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StructurePanel(state: SqliteEditorUiState) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = state.selectedObject ?: stringResource(Res.string.sqlite_structure),
            style = OinkTheme.textStyles.bodyLarge,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        state.columns.forEach { column ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(text = column.name, style = OinkTheme.textStyles.body, modifier = Modifier.weight(1f))
                Text(
                    text = buildString {
                        append(column.type)
                        if (column.primaryKey) append(" · PK")
                        if (column.notNull) append(" · NOT NULL")
                    },
                    style = OinkTheme.textStyles.caption,
                    color = OinkTheme.colors.text2,
                )
            }
            HorizontalDivider()
        }
        if (state.foreignKeys.isNotEmpty()) {
            Text(
                text = "FK",
                style = OinkTheme.textStyles.label,
                color = OinkTheme.colors.text2,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
            )
            state.foreignKeys.forEach { fk ->
                Text(
                    text = "${fk.from} → ${fk.table}.${fk.to}",
                    style = OinkTheme.textStyles.caption,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }
        if (state.ddl.isNotBlank()) {
            Text(
                text = "DDL",
                style = OinkTheme.textStyles.label,
                color = OinkTheme.colors.text2,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
            )
            Text(text = state.ddl, style = OinkTheme.textStyles.caption, color = OinkTheme.colors.text2)
        }
    }
}
