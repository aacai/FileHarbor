package zhiqiu.app.fileobservers.data

actual object SettingsPersistence {
    private val store = mutableMapOf<String, String>()

    actual fun load(): Map<String, String> = store.toMap()

    actual fun save(key: String, value: String) {
        store[key] = value
    }
}