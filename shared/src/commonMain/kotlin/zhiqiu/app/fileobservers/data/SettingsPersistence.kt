package zhiqiu.app.fileobservers.data

expect object SettingsPersistence {
    fun load(): Map<String, String>
    fun save(key: String, value: String)
}