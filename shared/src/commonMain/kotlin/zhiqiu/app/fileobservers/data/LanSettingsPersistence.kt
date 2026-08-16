package zhiqiu.app.fileobservers.data

expect object LanSettingsPersistence {
    suspend fun load(): Map<String, String>
    suspend fun save(key: String, value: String)
    suspend fun delete(key: String)
}
