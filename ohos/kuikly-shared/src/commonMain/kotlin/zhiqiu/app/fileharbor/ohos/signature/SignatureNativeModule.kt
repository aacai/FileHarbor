package zhiqiu.app.fileharbor.ohos.signature

import com.tencent.kuikly.core.module.CallbackFn
import com.tencent.kuikly.core.module.Module
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject

/**
 * 鸿蒙端签名原生能力桥接（Kuikly Module）。
 * Native 侧在 KuiklyViewDelegate.getCustomRenderModuleCreatorRegisterMap() 中以同名注册。
 */
class SignatureNativeModule : Module() {

    override fun moduleName(): String = MODULE_NAME

    /** 打开系统文件选择器挑选 .jks / .keystore / .p12 / .pfx，回调 result["path"]。 */
    fun pickJksFile(callback: CallbackFn) {
        asyncToNativeMethod("pickJksFile", JSONObject(), callback)
    }

    /** 校验密钥库密码与别名，回调 result["ok"]。 */
    fun verifyJks(
        filePath: String,
        alias: String,
        storePassword: String,
        keyPassword: String,
        callback: CallbackFn,
    ) {
        asyncToNativeMethod(
            "verifyJks",
            JSONObject().apply {
                put("filePath", filePath)
                put("alias", alias)
                put("storePassword", storePassword)
                put("keyPassword", keyPassword)
            },
            callback,
        )
    }

    /** 同步读取文件字节并以 Base64 返回，供纯 KMP 核心解析 HAP 签名块。 */
    fun readFileBase64(path: String): String? = runCatching {
        val raw = syncToNativeMethod("readFileBase64", JSONObject().apply { put("path", path) }, null)
        JSONObject(raw).optString("base64").takeIf { it.isNotEmpty() }
    }.getOrNull()

    fun packageJob(method: String, input: String, key: String = "", member: String = "",
                   replacement: String = "", callback: CallbackFn) {
        asyncToNativeMethod(method, JSONObject().apply {
            put("inputPath", input)
            put("key", key)
            put("member", member)
            put("replacement", replacement)
        }, callback)
    }

    companion object {
        const val MODULE_NAME = "KRSignatureModule"
    }
}
