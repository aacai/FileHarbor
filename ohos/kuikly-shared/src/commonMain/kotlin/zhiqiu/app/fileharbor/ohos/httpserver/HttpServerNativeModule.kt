package zhiqiu.app.fileharbor.ohos.httpserver

import com.tencent.kuikly.core.module.CallbackFn
import com.tencent.kuikly.core.module.Module
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject

/**
 * 鸿蒙端 HTTP 文件服务原生桥接（Kuikly Module）。
 * ArkTS 侧基于 @kit.NetworkKit 的 TCPSocketServer 监听端口、解析 HTTP 并读写 @ohos.file.fs，
 * 在 KuiklyViewDelegate 中以同名注册。使鸿蒙端可作为 LAN HTTP 文件服务器被同网段浏览器访问。
 */
class HttpServerNativeModule : Module() {

    override fun moduleName(): String = MODULE_NAME

    /** 启动 HTTP 文件服务。
     * @param port 监听端口（0 表示系统分配）
     * @param rootDir 共享根目录
     * 回调 result["ok"] / result["port"] / result["url"] / result["message"]
     */
    fun start(port: Int, rootDir: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "start",
            JSONObject().apply {
                put("port", port)
                put("rootDir", rootDir)
            },
            callback,
        )
    }

    /** 停止服务，回调 result["ok"]。 */
    fun stop(callback: CallbackFn) {
        asyncToNativeMethod("stop", JSONObject(), callback)
    }

    /** 查询当前服务状态，回调 result["running"] / result["port"] / result["url"] / result["rootDir"]。 */
    fun status(callback: CallbackFn) {
        asyncToNativeMethod("status", JSONObject(), callback)
    }

    companion object {
        const val MODULE_NAME = "KRHttpServerModule"
    }
}
