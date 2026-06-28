package zhiqiu.app.fileobservers.data

expect object SettingsPersistence {
    suspend fun load(): Map<String, String>
    suspend fun save(key: String, value: String)
}
