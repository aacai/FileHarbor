package zhiqiu.app.fileobservers.data

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class KeystoreType {
    JKS,
    PK8_PEM
}

data class KeystoreInfo(
    val id: String,
    val name: String,
    val filePath: String,
    val alias: String,
    val storePassword: String,
    val keyPassword: String,
    val isDebug: Boolean = false,
    val type: KeystoreType = KeystoreType.JKS
)

class KeystoreRepository {

    companion object {
        private const val KEY_KEYSTORES = "keystores"
        private const val KEY_ACTIVE_KEYSTORE = "active_keystore"
    }

    private val gson = Gson()
    private val store = mutableMapOf<String, String>()

    private val _keystores = MutableStateFlow<List<KeystoreInfo>>(emptyList())
    val keystores: StateFlow<List<KeystoreInfo>> = _keystores.asStateFlow()

    private val _activeKeystore = MutableStateFlow<KeystoreInfo?>(null)
    val activeKeystore: StateFlow<KeystoreInfo?> = _activeKeystore.asStateFlow()

    suspend fun loadKeystores() {
        val json = store[KEY_KEYSTORES]
        val list: List<KeystoreInfo> = if (json != null) {
            val type = object : TypeToken<List<KeystoreInfo>>() {}.type
            runCatching { gson.fromJson<List<KeystoreInfo>>(json, type) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        _keystores.value = list

        val activeId = store[KEY_ACTIVE_KEYSTORE]
        _activeKeystore.value = if (activeId != null) list.find { it.id == activeId } else list.firstOrNull()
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
        if (_activeKeystore.value == null) {
            setActiveKeystore(info.id)
        }
    }

    suspend fun removeKeystore(id: String) {
        val current = _keystores.value.toMutableList()
        current.removeAll { it.id == id }
        _keystores.value = current
        saveKeystores()
        if (_activeKeystore.value?.id == id) {
            setActiveKeystore(current.firstOrNull()?.id)
        }
    }

    suspend fun setActiveKeystore(id: String?) {
        val keystore = _keystores.value.find { it.id == id }
        _activeKeystore.value = keystore
        if (id != null) {
            store[KEY_ACTIVE_KEYSTORE] = id
        } else {
            store.remove(KEY_ACTIVE_KEYSTORE)
        }
    }

    private fun saveKeystores() {
        val json = gson.toJson(_keystores.value)
        store[KEY_KEYSTORES] = json
    }
}