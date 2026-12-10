package zhiqiu.app.fileharbor.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import java.io.File
import zhiqiu.app.fileharbor.getSigningKeyDir

@Serializable
enum class KeystoreType {
    JKS,
    PK8_PEM,
    BKS
}

@Serializable
data class KeystoreInfo(
    val id: String,
    val name: String,
    val filePath: String,
    val alias: String,
    val storePassword: String,
    val keyPassword: String,
    val isDebug: Boolean = false,
    val type: KeystoreType = KeystoreType.JKS,
    val certificatePath: String? = null,
    val locked: Boolean = false,
)

class KeystoreRepository {

    companion object {
        private const val KEY_KEYSTORES = "keystores"
        private const val KEY_ACTIVE_KEYSTORE = "active_keystore"
    }

    private val json = Json { ignoreUnknownKeys = true }

    private val _keystores = MutableStateFlow<List<KeystoreInfo>>(emptyList())
    val keystores: StateFlow<List<KeystoreInfo>> = _keystores.asStateFlow()

    private val _activeKeystore = MutableStateFlow<KeystoreInfo?>(null)
    val activeKeystore: StateFlow<KeystoreInfo?> = _activeKeystore.asStateFlow()

    suspend fun loadKeystores() {
        val store = SettingsPersistence.load()
        val jsonString = store[KEY_KEYSTORES]
        val list: List<KeystoreInfo> = if (jsonString != null) {
            runCatching { json.decodeFromString<List<KeystoreInfo>>(jsonString) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        _keystores.value = list

        val activeId = store[KEY_ACTIVE_KEYSTORE]
        _activeKeystore.value = list.find { it.id == activeId }
    }

    suspend fun addKeystore(info: KeystoreInfo) {
        val current = _keystores.value.toMutableList()
        val existingIndex = current.indexOfFirst { it.id == info.id }
        if (existingIndex >= 0) {
            current[existingIndex] = info
        } else {
            current.add(info)
        }
        _keystores.value = current
        saveKeystores()
        setActiveKeystore(info.id)
    }

    suspend fun removeKeystore(id: String) {
        val removed = _keystores.value.firstOrNull { it.id == id } ?: return
        val current = _keystores.value.filterNot { it.id == id }
        _keystores.value = current
        saveKeystores()
        if (_activeKeystore.value?.id == id) {
            setActiveKeystore(null)
        }
        val directory = File(getSigningKeyDir()).canonicalFile
        for (path in listOfNotNull(removed.filePath, removed.certificatePath)) {
            val file = File(path).canonicalFile
            if (file.parentFile == directory && file.nameWithoutExtension == id) file.delete()
        }
    }

    suspend fun setActiveKeystore(id: String?) {
        val keystore = _keystores.value.find { it.id == id }
        _activeKeystore.value = keystore
        if (id != null) {
            SettingsPersistence.save(KEY_ACTIVE_KEYSTORE, id)
        } else {
            SettingsPersistence.delete(KEY_ACTIVE_KEYSTORE)
        }
    }

    private suspend fun saveKeystores() {
        val publicMetadata = _keystores.value.map { key ->
            key.copy(storePassword = "", keyPassword = "", locked = key.type != KeystoreType.PK8_PEM)
        }
        SettingsPersistence.save(KEY_KEYSTORES, json.encodeToString(publicMetadata))
    }
}
