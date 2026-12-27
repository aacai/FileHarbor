package zhiqiu.app.fileharbor.ui.screen.sqliteeditor
import zhiqiu.app.fileharbor.currentTimeMillis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileharbor.data.DbManagerRepository
import zhiqiu.app.fileharbor.data.DbQueryHistory
import zhiqiu.app.fileharbor.core.util.DbSession
import zhiqiu.app.fileharbor.core.util.SqliteColumnInfo
import zhiqiu.app.fileharbor.core.util.SqliteForeignKeyInfo
import zhiqiu.app.fileharbor.core.util.SqliteObjectInfo
import zhiqiu.app.fileharbor.core.util.SqliteQueryResult
import zhiqiu.app.fileharbor.getTempDir
import zhiqiu.app.fileharbor.core.util.openSqliteSession
import java.io.File
import java.util.UUID

data class SqliteEditorUiState(
    val fileName: String = "",
    val sourcePath: String = "",
    val objects: List<SqliteObjectInfo> = emptyList(),
    val selectedObject: String? = null,
    val columns: List<SqliteColumnInfo> = emptyList(),
    val foreignKeys: List<SqliteForeignKeyInfo> = emptyList(),
    val ddl: String = "",
    val result: SqliteQueryResult? = null,
    val error: String? = null,
    val isLoading: Boolean = false,
    val readOnly: Boolean = true,
    val dirty: Boolean = false,
    val history: List<String> = emptyList(),
)

class SqliteEditorViewModel(
    private val repository: DbManagerRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(SqliteEditorUiState())
    val state: StateFlow<SqliteEditorUiState> = _state.asStateFlow()

    private var session: DbSession? = null
    private var workingFile: File? = null

    fun open(path: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    session?.close()
                    val source = File(path)
                    val target = File(
                        getTempDir(),
                        "sqlite_editor_${currentTimeMillis()}_${UUID.randomUUID()}.db",
                    )
                    source.copyTo(target, overwrite = true)
                    workingFile = target
                    val opened = openSqliteSession(target.absolutePath)
                    opened.execute("PRAGMA query_only = ON")
                    session = opened
                    val objects = opened.listObjects()
                    Pair(opened, objects)
                }
            }
            result.onFailure { throwable ->
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = throwable.message ?: "无法打开数据库文件",
                )
            }.onSuccess { (opened, objects) ->
                _state.value = _state.value.copy(
                    fileName = File(path).name,
                    sourcePath = path,
                    objects = objects,
                    selectedObject = null,
                    isLoading = false,
                    readOnly = true,
                    dirty = false,
                    history = emptyList(),
                )
                objects.firstOrNull { it.type.equals("table", ignoreCase = true) }?.name?.let {
                    selectObject(it)
                }
            }
        }
    }

    /** 用已建立的远端会话打开编辑器；sourcePath 为空表示没有可另存的工作副本。 */
    fun openSession(newSession: DbSession, displayName: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    session?.close()
                    session = newSession
                    newSession.listObjects()
                }
            }
            result.onFailure { throwable ->
                _state.value = _state.value.copy(isLoading = false, error = throwable.message ?: "连接失败")
            }.onSuccess { objects ->
                _state.value = _state.value.copy(
                    fileName = displayName,
                    sourcePath = "",
                    objects = objects,
                    selectedObject = null,
                    isLoading = false,
                    readOnly = false,
                    dirty = false,
                    history = emptyList(),
                )
                objects.firstOrNull { it.type.equals("table", ignoreCase = true) }?.name?.let {
                    selectObject(it)
                }
            }
        }
    }

    fun selectObject(name: String) {
        val current = session ?: return
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val columns = current.tableInfo(name)
                    val foreignKeys = current.foreignKeys(name)
                    val ddl = _state.value.objects.firstOrNull { it.name == name }?.sql ?: ""
                    val data = current.execute("SELECT * FROM ${current.quoteIdentifier(name)} LIMIT 100")
                    Quad(columns, foreignKeys, ddl, data)
                }
            }
            result.onFailure { throwable ->
                _state.value = _state.value.copy(error = throwable.message ?: "读取表失败")
            }.onSuccess { (columns, foreignKeys, ddl, data) ->
                _state.value = _state.value.copy(
                    selectedObject = name,
                    columns = columns,
                    foreignKeys = foreignKeys,
                    ddl = ddl,
                    result = data,
                    error = null,
                )
            }
        }
    }

    fun setReadOnly(value: Boolean) {
        val current = session ?: return
        if (_state.value.sourcePath.isBlank()) {
            _state.value = _state.value.copy(readOnly = value)
            return
        }
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    current.execute("PRAGMA query_only = ${if (value) "ON" else "OFF"}")
                }
            }.onSuccess { _state.value = _state.value.copy(readOnly = value, error = null) }
                .onFailure { _state.value = _state.value.copy(error = it.message ?: "切换只读失败") }
        }
    }

    fun runSql(sql: String) {
        val current = session ?: return
        val trimmed = sql.trim()
        if (trimmed.isEmpty()) return
        val startedAt = currentTimeMillis()
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            val result = runCatching {
                withContext(Dispatchers.IO) { current.executeScript(trimmed) }
            }
            val duration = currentTimeMillis() - startedAt
            result.onFailure { throwable ->
                val message = throwable.message ?: "SQL 执行失败"
                _state.value = _state.value.copy(isLoading = false, error = message)
                runCatching {
                    repository.addHistory(
                        DbQueryHistory(
                            sql = trimmed,
                            success = false,
                            durationMs = duration,
                            rowCount = 0,
                            error = message,
                        ),
                    )
                }
            }.onSuccess { results ->
                val last = results.lastOrNull() ?: SqliteQueryResult()
                _state.value = _state.value.copy(
                    isLoading = false,
                    result = last,
                    error = null,
                    dirty = _state.value.dirty || results.any { !it.isSelect },
                    history = (listOf(trimmed) + _state.value.history).take(50),
                )
                runCatching {
                    repository.addHistory(
                        DbQueryHistory(
                            sql = trimmed,
                            success = true,
                            durationMs = duration,
                            rowCount = if (last.isSelect) last.rows.size else last.affectedRows,
                        ),
                    )
                }
                if (results.any { !it.isSelect }) {
                    _state.value.selectedObject?.let { selectObject(it) }
                }
            }
        }
    }

    fun updateCell(
        table: String,
        pkColumn: String,
        pkValue: String,
        column: String,
        newValue: String,
    ) {
        runSql(
            "UPDATE ${ident(table)} SET ${ident(column)} = ${sqlValue(newValue)} " +
                "WHERE ${ident(pkColumn)} = ${sqlValue(pkValue)}",
        )
    }

    fun insertRow(
        table: String,
        values: List<Pair<String, String>>,
    ) {
        if (values.isEmpty()) return
        val columns = values.joinToString(", ") { ident(it.first) }
        val data = values.joinToString(", ") { sqlValue(it.second) }
        runSql("INSERT INTO ${ident(table)} ($columns) VALUES ($data)")
    }

    fun deleteRow(
        table: String,
        pkColumn: String,
        pkValue: String,
    ) {
        runSql("DELETE FROM ${ident(table)} WHERE ${ident(pkColumn)} = ${sqlValue(pkValue)}")
    }

    fun beginTransaction() = transaction { beginTransaction() }

    fun commitTransaction() = transaction { commit() }

    fun rollbackTransaction() = transaction { rollback() }

    private fun transaction(action: DbSession.() -> Unit) {
        val current = session ?: return
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { current.action() } }
                .onFailure { _state.value = _state.value.copy(error = it.message ?: "事务操作失败") }
                .onSuccess {
                    _state.value.selectedObject?.let { selectObject(it) }
                }
        }
    }

    private fun ident(name: String): String = session?.quoteIdentifier(name) ?: "\"${name.replace("\"", "\"\"")}\""

    private fun sqlValue(value: String): String =
        if (value == "NULL") "NULL" else "'${value.replace("'", "''")}'"

    /** 导出工作副本字节。先关闭连接确保 WAL 落盘，随后重新打开以便继续编辑。 */
    suspend fun exportBytes(): ByteArray? = withContext(Dispatchers.IO) {
        val file = workingFile ?: return@withContext null
        val current = session
        current?.close()
        val bytes = runCatching { file.readBytes() }.getOrNull()
        val reopened = runCatching { openSqliteSession(file.absolutePath) }.getOrNull()
        if (reopened != null && _state.value.readOnly) {
            runCatching { reopened.execute("PRAGMA query_only = ON") }
        }
        session = reopened
        bytes
    }

    fun close() {
        session?.close()
        session = null
        workingFile?.delete()
        workingFile = null
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
