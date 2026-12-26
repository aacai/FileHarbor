package zhiqiu.app.fileharbor.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import zhiqiu.app.fileharbor.core.util.ApkSigner
import zhiqiu.app.fileharbor.getSigningKeyDir
import zhiqiu.app.fileharbor.signature.SignatureKey
import zhiqiu.app.fileharbor.signature.SignatureKeyType
import zhiqiu.app.fileharbor.signature.SignatureManager
import java.io.File

/** 统一签名数据模型来自纯 KMP 签名核心，Android / Desktop / 鸿蒙端共用同一套定义。 */
typealias KeystoreInfo = SignatureKey
typealias KeystoreType = SignatureKeyType

class KeystoreRepository {

    private val manager = SignatureManager()
    private var loaded = false

    private val _keystores = MutableStateFlow<List<KeystoreInfo>>(emptyList())
    val keystores: StateFlow<List<KeystoreInfo>> = _keystores.asStateFlow()

    private val _activeKeystore = MutableStateFlow<KeystoreInfo?>(null)
    val activeKeystore: StateFlow<KeystoreInfo?> = _activeKeystore.asStateFlow()

    /** 应用启动时加载已导入的签名数据；也可在首次读写时惰性加载。 */
    suspend fun loadKeystores() {
        if (loaded) return
        val store = SettingsPersistence.load()
        manager.load(
            keysJson = store[SignatureManager.KEY_KEYSTORES],
            activeId = store[SignatureManager.KEY_ACTIVE_KEYSTORE],
        )
        loaded = true
        syncFlows()
    }

    suspend fun addKeystore(info: KeystoreInfo) {
        ensureLoaded()
        manager.upsert(info)
        syncAndPersist()
    }

    /** 编辑已有签名数据的元信息（名称 / 别名 / 密码 / 证书路径）。 */
    suspend fun updateKeystore(id: String, transform: (KeystoreInfo) -> KeystoreInfo): KeystoreInfo? {
        ensureLoaded()
        val updated = manager.update(id, transform)
        syncAndPersist()
        return updated
    }

    /**
     * 解锁已有 JKS/BKS 密钥：用输入的密码通过 ApkSigner 校验后，
     * 以同一 id 覆盖内存中的条目（明文密码仅驻留内存，不落盘）。
     */
    suspend fun unlockKeystore(
        id: String,
        storePassword: String,
        keyPassword: String,
    ): KeystoreInfo? {
        ensureLoaded()
        val existing = manager.find(id) ?: return null
        val verified = ApkSigner.importKeystore(
            sourcePath = existing.filePath,
            id = id,
            name = existing.name,
            alias = existing.alias,
            storePassword = storePassword,
            keyPassword = keyPassword,
        ) ?: return null
        manager.unlock(id, storePassword, keyPassword)
        syncFlows()
        return verified.copy(id = id, name = existing.name, locked = false)
    }

    suspend fun removeKeystore(id: String) {
        ensureLoaded()
        val removed = manager.remove(id) ?: return
        syncAndPersist()
        val directory = File(getSigningKeyDir()).canonicalFile
        for (path in listOfNotNull(removed.filePath, removed.certificatePath)) {
            val file = File(path).canonicalFile
            if (file.parentFile == directory && file.nameWithoutExtension == id) file.delete()
        }
    }

    suspend fun setActiveKeystore(id: String?) {
        ensureLoaded()
        manager.select(id)
        syncAndPersist()
    }

    private suspend fun ensureLoaded() {
        if (!loaded) loadKeystores()
    }

    private fun syncFlows() {
        _keystores.value = manager.list()
        _activeKeystore.value = manager.active()
    }

    private suspend fun syncAndPersist() {
        syncFlows()
        SettingsPersistence.save(SignatureManager.KEY_KEYSTORES, manager.currentKeysJson())
        val activeId = manager.currentActiveId()
        if (activeId != null) {
            SettingsPersistence.save(SignatureManager.KEY_ACTIVE_KEYSTORE, activeId)
        } else {
            SettingsPersistence.delete(SignatureManager.KEY_ACTIVE_KEYSTORE)
        }
    }
}
