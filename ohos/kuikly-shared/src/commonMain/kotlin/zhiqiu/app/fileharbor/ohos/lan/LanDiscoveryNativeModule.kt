package zhiqiu.app.fileharbor.ohos.lan

import com.tencent.kuikly.core.module.CallbackFn
import com.tencent.kuikly.core.module.Module
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject

/**
 * 鸿蒙端局域网发现原生桥接（Kuikly Module）。
 * ArkTS 侧基于 @kit.NetworkKit 的 MulticastSocket 实现与主应用一致的 UDP 组播心跳协议
 * （224.0.0.167:53417、fileharbor-lan-1），在 KuiklyViewDelegate 中以同名注册。
 */
class LanDiscoveryNativeModule : Module() {

    override fun moduleName(): String = MODULE_NAME

    /** 设置本机公告信息，回调 result["ok"]。 */
    fun setLocalInfo(
        deviceId: String,
        alias: String,
        port: Int,
        deviceType: String = "mobile",
        protocol: String = "http",
        callback: CallbackFn,
    ) {
        asyncToNativeMethod(
            "setLocalInfo",
            JSONObject().apply {
                put("deviceId", deviceId)
                put("alias", alias)
                put("port", port)
                put("deviceType", deviceType)
                put("protocol", protocol)
            },
            callback,
        )
    }

    /** 启动组播发现与心跳公告，回调 result["ok"] / result["message"]。 */
    fun start(callback: CallbackFn) {
        asyncToNativeMethod("start", JSONObject(), callback)
    }

    /** 停止发现并释放 socket，回调 result["ok"]。 */
    fun stop(callback: CallbackFn) {
        asyncToNativeMethod("stop", JSONObject(), callback)
    }

    /** 查询当前在线设备快照，回调 result["ok"] / result["devices"]。 */
    fun getDevices(callback: CallbackFn) {
        asyncToNativeMethod("getDevices", JSONObject(), callback)
    }

    /** 查询服务状态，回调 result["running"] / result["deviceId"] / result["port"]。 */
    fun status(callback: CallbackFn) {
        asyncToNativeMethod("status", JSONObject(), callback)
    }

    companion object {
        const val MODULE_NAME = "KRLanDiscoveryModule"

        const val UDP_PORT = 53417
        const val MULTICAST_ADDRESS = "224.0.0.167"
        const val PROTOCOL_VERSION = "fileharbor-lan-1"
    }
}
