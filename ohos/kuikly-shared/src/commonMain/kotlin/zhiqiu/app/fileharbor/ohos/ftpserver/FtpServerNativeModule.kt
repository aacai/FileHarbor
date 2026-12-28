package zhiqiu.app.fileharbor.ohos.ftpserver

import com.tencent.kuikly.core.module.CallbackFn
import com.tencent.kuikly.core.module.Module
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject

/**
 * 鸿蒙端 FTP 文件服务原生桥接（Kuikly Module）。
 * ArkTS 侧基于 ohpm 现成库 @ohos/ftp-srv（ftp-srv 的 OpenHarmony 移植），
 * 在 KuiklyViewDelegate 中以同名注册，使鸿蒙端可作为 LAN FTP 服务器被同网段客户端访问。
 */
class FtpServerNativeModule : Module() {

    override fun moduleName(): String = MODULE_NAME

    /** 启动 FTP 文件服务。
     * @param port 命令通道监听端口（默认 2121）
     * @param pasvMin 被动模式起始端口
     * @param pasvMax 被动模式结束端口
     * @param rootDir 共享根目录
     * 回调 result["ok"] / result["port"] / result["url"] / result["message"]
     */
    fun start(port: Int, pasvMin: Int, pasvMax: Int, rootDir: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "start",
            JSONObject().apply {
                put("port", port)
                put("pasvMin", pasvMin)
                put("pasvMax", pasvMax)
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
        const val MODULE_NAME = "KRFtpServerModule"
    }
}
