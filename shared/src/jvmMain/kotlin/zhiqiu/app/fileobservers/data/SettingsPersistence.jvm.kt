package zhiqiu.app.fileobservers.data

import zhiqiu.app.fileobservers.data.room.SettingsEntity
import zhiqiu.app.fileobservers.data.room.getDatabaseBuilder

actual object SettingsPersistence {
    private val database by lazy {
        getDatabaseBuilder().build()
    }

    actual suspend fun load(): Map<String, String> {
        val dao = database.settingsDao()
        val entities = dao.getAll()
        return entities.associate { it.key to it.value }
    }

    actual suspend fun save(key: String, value: String) {
        val dao = database.settingsDao()
        dao.upsert(SettingsEntity(key = key, value = value))
    }

    actual suspend fun delete(key: String) {
        database.settingsDao().delete(key)
    }

    actual suspend fun deleteByPrefix(prefix: String) {
        database.settingsDao().deleteByPrefix(prefix)
    }
}
