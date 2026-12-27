package zhiqiu.app.fileharbor.data
import zhiqiu.app.fileharbor.currentTimeMillis

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import zhiqiu.app.fileharbor.core.util.openRemoteSession
import zhiqiu.app.fileharbor.core.util.openSqliteSession
import java.util.UUID

@Serializable
data class DbConnectionEntity(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: String = "sqlite",
    val path: String = "",
    val host: String = "",
    val port: Int = 0,
    val database: String = "",
    val username: String = "",
    val password: String = "",
    val ssl: Boolean = false,
    val sshTunnel: Boolean = false,
    val options: String = "",
    val createdAt: Long = currentTimeMillis(),
    val lastUsedAt: Long = 0L,
)

@Serializable
data class DbRecentFile(
    val path: String,
    val name: String,
    val lastOpenedAt: Long,
)

@Serializable
data class DbQueryHistory(
    val id: String = UUID.randomUUID().toString(),
    val sql: String,
    val success: Boolean,
    val durationMs: Long,
    val rowCount: Int,
    val error: String? = null,
    val at: Long = currentTimeMillis(),
)

/** DB 管理的连接、最近文件与查询历史；配置落在 SettingsPersistence，密码走统一加密。 */
class DbManagerRepository {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _connections = MutableStateFlow<List<DbConnectionEntity>>(emptyList())
    val connections: StateFlow<List<DbConnectionEntity>> = _connections.asStateFlow()

    private val _recentFiles = MutableStateFlow<List<DbRecentFile>>(emptyList())
    val recentFiles: StateFlow<List<DbRecentFile>> = _recentFiles.asStateFlow()

    private val _history = MutableStateFlow<List<DbQueryHistory>>(emptyList())
    val history: StateFlow<List<DbQueryHistory>> = _history.asStateFlow()

    suspend fun load() {
        val store = SettingsPersistence.load()
        _connections.value = decodeList<DbConnectionEntity>(store[KEY_CONNECTIONS])
        _recentFiles.value = decodeList<DbRecentFile>(store[KEY_RECENT_FILES]).take(20)
        _history.value = decodeList<DbQueryHistory>(store[KEY_HISTORY]).take(100)
    }

    suspend fun addConnection(connection: DbConnectionEntity) {
        val stored = connection.copy(password = encodeCredential(connection.password))
        val next = listOf(stored) + _connections.value.filterNot { it.id == stored.id }
        persistConnections(next)
    }

    suspend fun updateConnection(connection: DbConnectionEntity) {
        val stored = connection.copy(password = encodeCredential(connection.password))
        val next = _connections.value.map { if (it.id == stored.id) stored else it }
        persistConnections(next)
    }

    suspend fun removeConnection(id: String) {
        persistConnections(_connections.value.filterNot { it.id == id })
    }

    suspend fun touchConnection(id: String) {
        persistConnections(_connections.value.map {
            if (it.id == id) it.copy(lastUsedAt = currentTimeMillis()) else it
        })
    }

    private suspend fun persistConnections(connections: List<DbConnectionEntity>) {
        val encoded = json.encodeToString<List<DbConnectionEntity>>(connections)
        SettingsPersistence.save(KEY_CONNECTIONS, encoded)
        _connections.value = connections
    }

    fun decryptedPassword(connection: DbConnectionEntity): String =
        decodeCredential(connection.password)

    /** 在 IO 线程真实建立连接并执行一次轻量查询，返回成功或带原因的失败。 */
    suspend fun testConnection(connection: DbConnectionEntity): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (connection.type == "sqlite") {
                require(connection.path.isNotBlank()) { "数据库文件路径不能为空" }
                val session = openSqliteSession(connection.path, readOnly = true)
                try {
                    session.listObjects()
                } finally {
                    session.close()
                }
            } else {
                require(connection.host.isNotBlank()) { "主机不能为空" }
                require(connection.port in 1..65535) { "端口需在 1–65535 之间" }
                val session = openRemoteSession(
                    connection.type,
                    connection.host,
                    connection.port,
                    connection.database,
                    connection.username,
                    decodeCredential(connection.password),
                )
                try {
                    session.execute("SELECT 1")
                } finally {
                    session.close()
                }
            }
            Unit
        }
    }

    suspend fun addRecentFile(path: String, name: String) {
        val entry = DbRecentFile(path, name, currentTimeMillis())
        _recentFiles.value = (listOf(entry) + _recentFiles.value.filterNot { it.path == path }).take(20)
        SettingsPersistence.save(KEY_RECENT_FILES, json.encodeToString<List<DbRecentFile>>(_recentFiles.value))
    }

    suspend fun addHistory(entry: DbQueryHistory) {
        _history.value = (listOf(entry) + _history.value).take(100)
        SettingsPersistence.save(KEY_HISTORY, json.encodeToString<List<DbQueryHistory>>(_history.value))
    }

    suspend fun clearHistory() {
        _history.value = emptyList()
        SettingsPersistence.save(KEY_HISTORY, "[]")
    }

    private inline fun <reified T> decodeList(raw: String?): List<T> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<T>>(raw) }.getOrDefault(emptyList())
    }

    companion object {
        private const val KEY_CONNECTIONS = "db_manager_connections_json"
        private const val KEY_RECENT_FILES = "db_manager_recent_files_json"
        private const val KEY_HISTORY = "db_manager_query_history_json"
    }
}
