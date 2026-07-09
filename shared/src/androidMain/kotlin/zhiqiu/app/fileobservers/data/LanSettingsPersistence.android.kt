package zhiqiu.app.fileobservers.data

import zhiqiu.app.fileobservers.data.room.SettingsEntity
import zhiqiu.app.fileobservers.data.room.getDatabaseBuilder

actual object LanSettingsPersistence {
    private val database by lazy {
        getDatabaseBuilder().build()
    }

    actual suspend fun load(): Map<String, String> {
        val dao = database.settingsDao()
        // 从 settings 表中加载以 "lan_" 为前缀的配置
        val entities = dao.getAll().filter { it.key.startsWith("lan_") }
        return entities.associate { it.key to it.value }
    }

    actual suspend fun save(key: String, value: String) {
        val dao = database.settingsDao()
        dao.upsert(SettingsEntity(key = key, value = value))
    }

    actual suspend fun delete(key: String) {
        database.settingsDao().delete(key)
    }
}