package zhiqiu.app.fileharbor.ohos.crypto

import com.tencent.kuikly.core.module.CallbackFn
import com.tencent.kuikly.core.module.Module
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject

/**
 * 鸿蒙端原生密码学能力桥接（Kuikly Module）。
 * ArkTS 侧基于 @kit.CryptoArchitectureKit（cryptoFramework），提供硬件熵源与系统加解密能力。
 * 注意：纯算法（ChaCha20-Poly1305 / SHA-256 / AES / PBKDF2）已由 crypto-core 纯 KMP 提供，
 * 本模块用于对接系统安全能力（安全随机数、TEE 摘要/对称加密），在 KuiklyViewDelegate 中同名注册。
 */
class CryptoNativeModule : Module() {

    override fun moduleName(): String = MODULE_NAME

    /** 密码学安全随机数，回调 result["ok"] / result["base64"] / result["message"]。 */
    fun randomBytes(size: Int, callback: CallbackFn) {
        asyncToNativeMethod("randomBytes", JSONObject().apply { put("size", size) }, callback)
    }

    /** SHA-256 摘要，输入/输出均为 base64；回调 result["ok"] / result["base64"] / result["message"]。 */
    fun sha256(dataBase64: String, callback: CallbackFn) {
        asyncToNativeMethod("sha256", JSONObject().apply { put("base64", dataBase64) }, callback)
    }

    /** 一次遍历文件计算 MD5 / SHA-256 / SHA-1，回调 result["ok"] / result["md5"] / result["sha256"] / result["sha1"] / result["message"]。 */
    fun hashFile(path: String, callback: CallbackFn) {
        asyncToNativeMethod("hashFile", JSONObject().apply { put("path", path) }, callback)
    }

    /** AES-256-GCM 加密，key/iv/plain 均为 base64；回调 result["ok"] / result["base64"] / result["message"]
     * （输出为 ciphertext||tag）。 */
    fun aesGcmEncrypt(keyBase64: String, ivBase64: String, plainBase64: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "aesGcmEncrypt",
            JSONObject().apply {
                put("key", keyBase64)
                put("iv", ivBase64)
                put("plain", plainBase64)
            },
            callback,
        )
    }

    /** AES-256-GCM 解密，key/iv/cipher 均为 base64；回调 result["ok"] / result["base64"] / result["message"]。 */
    fun aesGcmDecrypt(keyBase64: String, ivBase64: String, cipherBase64: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "aesGcmDecrypt",
            JSONObject().apply {
                put("key", keyBase64)
                put("iv", ivBase64)
                put("cipher", cipherBase64)
            },
            callback,
        )
    }

    companion object {
        const val MODULE_NAME = "KRCryptoModule"
    }
}
