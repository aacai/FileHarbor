package zhiqiu.app.fileharbor.ohos.http

import com.tencent.kuikly.core.module.CallbackFn
import com.tencent.kuikly.core.module.Module
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject

/**
 * 鸿蒙端原生 HTTP 客户端桥接（Kuikly Module）。
 * 本项目鸿蒙端不使用 Ktor，统一经 @ohos.net.http 发起请求。
 * ArkTS 侧在 KuiklyViewDelegate 中以同名注册。
 */
class HttpNativeModule : Module() {

    override fun moduleName(): String = MODULE_NAME

    /** 发起 HTTP 请求。
     * @param method GET/POST/PUT/DELETE/HEAD/PATCH/OPTIONS
     * @param headersJson 请求头 JSON 对象字符串
     * @param bodyBase64 请求体字节的 base64（GET/HEAD 可传空串）
     * @param timeoutMs 连接/读取超时（毫秒）
     * 回调 result["ok"] / result["statusCode"] / result["headers"] / result["base64"] / result["message"]
     */
    fun request(
        method: String,
        url: String,
        headersJson: String = "{}",
        bodyBase64: String = "",
        timeoutMs: Int = 20000,
        callback: CallbackFn,
    ) {
        asyncToNativeMethod(
            "request",
            JSONObject().apply {
                put("method", method)
                put("url", url)
                put("headers", headersJson)
                put("base64", bodyBase64)
                put("timeoutMs", timeoutMs)
            },
            callback,
        )
    }

    companion object {
        const val MODULE_NAME = "KRHttpModule"
    }
}
