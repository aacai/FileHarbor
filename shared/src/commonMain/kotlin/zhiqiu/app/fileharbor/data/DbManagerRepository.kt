package zhiqiu.app.fileharbor.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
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
    val createdAt: Long = System.currentTimeMillis(),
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
    val at: Long = System.currentTimeMillis(),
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
        val stored = connection.copy(password = encryptCredential(connection.password))
        _connections.value = listOf(stored) + _connections.value.filterNot { it.id == stored.id }
        SettingsPersistence.save(KEY_CONNECTIONS, json.encodeToString<List<DbConnectionEntity>>(_connections.value))
    }

    suspend fun updateConnection(connection: DbConnectionEntity) {
        val stored = connection.copy(password = encryptCredential(connection.password))
        _connections.value = _connections.value.map { if (it.id == stored.id) stored else it }
        SettingsPersistence.save(KEY_CONNECTIONS, json.encodeToString<List<DbConnectionEntity>>(_connections.value))
    }

    suspend fun removeConnection(id: String) {
        _connections.value = _connections.value.filterNot { it.id == id }
        SettingsPersistence.save(KEY_CONNECTIONS, json.encodeToString<List<DbConnectionEntity>>(_connections.value))
    }

    suspend fun touchConnection(id: String) {
        _connections.value = _connections.value.map {
            if (it.id == id) it.copy(lastUsedAt = System.currentTimeMillis()) else it
        }
        SettingsPersistence.save(KEY_CONNECTIONS, json.encodeToString<List<DbConnectionEntity>>(_connections.value))
    }

    fun decryptedPassword(connection: DbConnectionEntity): String =
        runCatching { decryptCredential(connection.password) }.getOrDefault("")

    suspend fun addRecentFile(path: String, name: String) {
        val entry = DbRecentFile(path, name, System.currentTimeMillis())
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
