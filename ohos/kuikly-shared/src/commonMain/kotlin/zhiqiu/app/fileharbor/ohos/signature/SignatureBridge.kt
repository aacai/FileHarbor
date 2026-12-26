package zhiqiu.app.fileharbor.ohos.signature

import com.tencent.kuikly.core.module.SharedPreferencesModule
import zhiqiu.app.fileharbor.signature.HapSignatureInspector
import zhiqiu.app.fileharbor.signature.SignatureDetails
import zhiqiu.app.fileharbor.signature.SignatureJson
import zhiqiu.app.fileharbor.signature.SignatureKey
import zhiqiu.app.fileharbor.signature.SignatureKeyType
import zhiqiu.app.fileharbor.signature.SignatureManager
import zhiqiu.crypto.fromBase64

/**
 * 鸿蒙端签名数据管理门面：复用纯 KMP 签名核心 SignatureManager，
 * 与 Android/Desktop 的 KeystoreRepository 共用同一套模型与 JSON 持久化格式。
 * 持久化用 Kuikly SharedPreferencesModule，文件选择/密钥校验/HAP 签名走 NAPI Module。
 */
object SignatureBridge {

    private val manager = SignatureManager()
    private val listeners = mutableListOf<() -> Unit>()
    private var prefs: SharedPreferencesModule? = null
    private var native: SignatureNativeModule? = null

    fun attach(prefs: SharedPreferencesModule, native: SignatureNativeModule) {
        this.prefs = prefs
        this.native = native
        load()
    }

    fun addListener(listener: () -> Unit) {
        listeners += listener
    }

    fun removeListener(listener: () -> Unit) {
        listeners -= listener
    }

    fun load() {
        manager.load(
            keysJson = prefs?.getString(SignatureManager.KEY_KEYSTORES)?.takeIf { it.isNotEmpty() },
            activeId = prefs?.getString(SignatureManager.KEY_ACTIVE_KEYSTORE)?.takeIf { it.isNotEmpty() },
        )
        listeners.forEach { it() }
    }

    fun list(): List<SignatureKey> = manager.list()

    fun active(): SignatureKey? = manager.active()

    fun find(id: String): SignatureKey? = manager.find(id)

    fun upsert(key: SignatureKey): SignatureKey {
        val stored = manager.upsert(key)
        persist()
        return stored
    }

    fun update(id: String, transform: (SignatureKey) -> SignatureKey): SignatureKey? {
        val updated = manager.update(id, transform)
        persist()
        return updated
    }

    fun remove(id: String): SignatureKey? {
        val removed = manager.remove(id)
        persist()
        return removed
    }

    fun select(id: String?) {
        manager.select(id)
        persist()
    }

    /** 选择 key.jks 并校验密码/别名后导入。 */
    fun pickAndImportJks(
        name: String,
        alias: String,
        storePassword: String,
        keyPassword: String,
        onResult: (Boolean, String) -> Unit,
    ) {
        val module = native
        if (module == null) {
            onResult(false, "签名原生模块未就绪")
            return
        }
        module.pickJksFile { picked ->
            val path = picked?.optString("path").orEmpty()
            if (path.isBlank()) {
                onResult(false, "未选择文件")
                return@pickJksFile
            }
            module.verifyJks(path, alias, storePassword, keyPassword) { verified ->
                if (verified?.optBoolean("ok") == true) {
                    upsert(
                        SignatureKey(
                            id = "ohos_${path.hashCode()}_${list().size}",
                            name = name.ifBlank { path.substringAfterLast('/').substringBeforeLast('.') },
                            filePath = path,
                            alias = alias,
                            storePassword = storePassword,
                            keyPassword = keyPassword,
                            type = if (path.endsWith(".bks", ignoreCase = true)) SignatureKeyType.BKS
                                   else SignatureKeyType.JKS,
                        )
                    )
                    onResult(true, "已导入签名数据")
                } else {
                    onResult(false, "密码或别名错误")
                }
            }
        }
    }

    /** 解锁：校验已导入密钥库的密码。 */
    fun unlock(id: String, storePassword: String, keyPassword: String, onResult: (Boolean, String) -> Unit) {
        val existing = find(id)
        val module = native
        if (existing == null || module == null) {
            onResult(false, "签名数据不存在")
            return
        }
        module.verifyJks(existing.filePath, existing.alias, storePassword, keyPassword) { verified ->
            if (verified?.optBoolean("ok") == true) {
                manager.unlock(id, storePassword, keyPassword)
                persist()
                onResult(true, "已解锁")
            } else {
                onResult(false, "密码或别名错误")
            }
        }
    }

    /** 使用纯 KMP 核心解析 HAP 签名块与证书详情。 */
    fun inspectHap(path: String): SignatureDetails? {
        val base64 = native?.readFileBase64(path) ?: return null
        return runCatching { HapSignatureInspector.inspect(base64.fromBase64()) }.getOrNull()
    }

    /** 使用已导入签名数据给 HAP 写入签名块（NAPI 桥接）。 */
    fun signHap(inputPath: String, outputPath: String, key: SignatureKey?, onResult: (Boolean, String) -> Unit) {
        val module = native
        if (module == null) {
            onResult(false, "签名原生模块未就绪")
            return
        }
        val keyJson = key?.let {
            SignatureJson.encode(
                mapOf(
                    "id" to it.id,
                    "name" to it.name,
                    "filePath" to it.filePath,
                    "alias" to it.alias,
                    "storePassword" to it.storePassword,
                    "keyPassword" to it.keyPassword,
                    "type" to it.type.name,
                )
            )
        }.orEmpty()
        module.signHap(inputPath, outputPath, keyJson) { result ->
            onResult(
                result?.optBoolean("ok") == true,
                result?.optString("message").orEmpty(),
            )
        }
    }

    fun exportMetadataJson(): String = manager.exportMetadataJson()

    private fun persist() {
        val p = prefs ?: return
        p.setString(SignatureManager.KEY_KEYSTORES, manager.currentKeysJson())
        val activeId = manager.currentActiveId()
        p.setString(SignatureManager.KEY_ACTIVE_KEYSTORE, activeId.orEmpty())
        listeners.forEach { it() }
    }
}
