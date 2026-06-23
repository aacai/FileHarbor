package zhiqiu.app.fileobservers.data

import java.io.File
import java.util.Properties

actual object SettingsPersistence {
    private val props = Properties()
    private val file: File by lazy {
        val dir = File(System.getProperty("user.home"), ".fileobservers")
        dir.mkdirs()
        File(dir, "settings.properties")
    }

    actual fun load(): Map<String, String> {
        if (file.exists()) {
            try {
                file.inputStream().use { props.load(it) }
            } catch (_: Exception) {
            }
        }
        val result = mutableMapOf<String, String>()
        for ((key, value) in props) {
            result[key.toString()] = value.toString()
        }
        return result
    }

    actual fun save(key: String, value: String) {
        props.setProperty(key, value)
        try {
            file.outputStream().use { props.store(it, null) }
        } catch (_: Exception) {
        }
    }
}