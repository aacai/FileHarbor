package zhiqiu.app.fileharbor.signature

/**
 * 纯 Kotlin 多平台的签名数据管理核心：导入、查看、编辑、删除、选择。
 * 只负责内存状态与 JSON 编解码，不触碰任何平台持久化 API：
 * Android / Desktop 由 KeystoreRepository 接到 Room，鸿蒙端由 Kuikly 接到 preferences/NAPI。
 */
class SignatureManager {

    private var keys: List<SignatureKey> = emptyList()
    private var activeId: String? = null
    private val listeners = mutableListOf<() -> Unit>()

    companion object {
        const val KEY_KEYSTORES = "keystores"
        const val KEY_ACTIVE_KEYSTORE = "active_keystore"
    }

    fun addListener(listener: () -> Unit) {
        listeners += listener
    }

    fun removeListener(listener: () -> Unit) {
        listeners -= listener
    }

    fun list(): List<SignatureKey> = keys

    fun active(): SignatureKey? = keys.firstOrNull { it.id == activeId }

    fun find(id: String): SignatureKey? = keys.firstOrNull { it.id == id }

    /** 从平台持久层读入的 JSON 与激活 id 恢复状态。 */
    fun load(keysJson: String?, activeId: String?) {
        keys = if (keysJson.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching { decodeKeys(keysJson) }.getOrDefault(emptyList())
        }
        this.activeId = activeId
        emitChange()
    }

    /** 序列化为平台持久层可保存的 JSON（密码已清空、JKS/BKS 标记锁定）。 */
    fun currentKeysJson(): String = SignatureJson.encode(keys.map { sanitizeForStorage(it).toMap() })

    fun currentActiveId(): String? = activeId

    /** 导入或覆盖一条签名数据；返回清洗后的持久化副本（密码不落盘、JKS/BKS 标记锁定）。 */
    fun upsert(key: SignatureKey): SignatureKey {
        val stored = sanitizeForStorage(key)
        val mutable = keys.toMutableList()
        val index = mutable.indexOfFirst { it.id == stored.id }
        if (index >= 0) mutable[index] = stored else mutable.add(stored)
        keys = mutable
        select(stored.id)
        return stored
    }

    /** 编辑已有签名数据的元信息（名称、别名、密码、证书路径等）。 */
    fun update(id: String, transform: (SignatureKey) -> SignatureKey): SignatureKey? {
        val existing = find(id) ?: return null
        val updated = sanitizeForStorage(transform(existing).copy(id = id))
        keys = keys.map { if (it.id == id) updated else it }
        emitChange()
        return updated
    }

    /** 删除一条签名数据，返回被删除项供宿主清理本地密钥文件。 */
    fun remove(id: String): SignatureKey? {
        val removed = find(id) ?: return null
        keys = keys.filterNot { it.id == id }
        if (activeId == id) select(null)
        else emitChange()
        return removed
    }

    /** 选中某个签名用于签名；传 null 表示使用内置调试默认密钥。 */
    fun select(id: String?) {
        activeId = id
        emitChange()
    }

    /** 解锁：在内存中恢复明文密码，但不写回持久层。 */
    fun unlock(id: String, storePassword: String, keyPassword: String): SignatureKey? {
        val existing = find(id) ?: return null
        val unlocked = existing.copy(
            storePassword = storePassword,
            keyPassword = keyPassword,
            locked = false,
        )
        keys = keys.map { if (it.id == id) unlocked else it }
        activeId = id
        emitChange()
        return unlocked
    }

    /** 导出所有签名数据（不含密码）为 JSON，便于备份或跨端迁移。 */
    fun exportMetadataJson(): String = SignatureJson.encode(keys.map { sanitizeForStorage(it).toMap() })

    private fun emitChange() {
        listeners.forEach { it() }
    }

    private fun sanitizeForStorage(key: SignatureKey): SignatureKey =
        key.copy(
            storePassword = "",
            keyPassword = "",
            locked = key.type != SignatureKeyType.PK8_PEM,
        )

    private fun SignatureKey.toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "name" to name,
        "filePath" to filePath,
        "alias" to alias,
        "storePassword" to storePassword,
        "keyPassword" to keyPassword,
        "isDebug" to isDebug,
        "type" to type.name,
        "certificatePath" to certificatePath,
        "locked" to locked,
    )

    private fun decodeKeys(raw: String): List<SignatureKey> {
        val items = SignatureJson.asList(SignatureJson.parse(raw)) ?: return emptyList()
        return items.mapNotNull { item ->
            val map = SignatureJson.asMap(item) ?: return@mapNotNull null
            val id = SignatureJson.asString(map["id"]) ?: return@mapNotNull null
            val keyType = runCatching {
                SignatureKeyType.valueOf(SignatureJson.asString(map["type"]) ?: "JKS")
            }.getOrDefault(SignatureKeyType.JKS)
            SignatureKey(
                id = id,
                name = SignatureJson.asString(map["name"]) ?: id,
                filePath = SignatureJson.asString(map["filePath"]).orEmpty(),
                alias = SignatureJson.asString(map["alias"]).orEmpty(),
                storePassword = "",
                keyPassword = "",
                isDebug = map["isDebug"] == true,
                type = keyType,
                certificatePath = SignatureJson.asString(map["certificatePath"]),
                locked = keyType != SignatureKeyType.PK8_PEM,
            )
        }
    }
}
