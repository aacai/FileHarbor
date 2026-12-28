package zhiqiu.app.fileharbor.ohos.ftpclient

import com.tencent.kuikly.core.module.CallbackFn
import com.tencent.kuikly.core.module.Module
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject

/**
 * 鸿蒙端 FTP / FTPS 客户端原生桥接（Kuikly Module）。
 * ArkTS 侧基于 ohpm 现成库 @ohos/basic-ftp（basic-ftp 的 OpenHarmony 移植），
 * 在 KuiklyViewDelegate 中以同名注册，补齐「只有 FTP 服务端、没有客户端」的缺口。
 */
class FtpClientNativeModule : Module() {

    override fun moduleName(): String = MODULE_NAME

    /** 连接并登录 FTP 服务器。
     * @param secure 是否使用 FTPS/TLS（false=明文 FTP）
     * 回调 result["ok"] / result["message"]
     */
    fun connect(
        host: String,
        port: Int,
        user: String,
        password: String,
        secure: Boolean = false,
        callback: CallbackFn,
    ) {
        asyncToNativeMethod(
            "connect",
            JSONObject().apply {
                put("host", host)
                put("port", port)
                put("user", user)
                put("password", password)
                put("secure", secure)
            },
            callback,
        )
    }

    /** 列出远端目录，回调 result["ok"] / result["items"]（name/size/isDir/modifiedAt）/ result["message"]。 */
    fun list(remotePath: String, callback: CallbackFn) {
        asyncToNativeMethod("list", JSONObject().apply { put("remotePath", remotePath) }, callback)
    }

    /** 下载远端文件到本地路径，回调 result["ok"] / result["message"]。 */
    fun downloadTo(localPath: String, remotePath: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "downloadTo",
            JSONObject().apply {
                put("localPath", localPath)
                put("remotePath", remotePath)
            },
            callback,
        )
    }

    /** 上传本地文件到远端路径，回调 result["ok"] / result["message"]。 */
    fun uploadFrom(localPath: String, remotePath: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "uploadFrom",
            JSONObject().apply {
                put("localPath", localPath)
                put("remotePath", remotePath)
            },
            callback,
        )
    }

    /** 删除远端文件，回调 result["ok"] / result["message"]。 */
    fun remove(remotePath: String, callback: CallbackFn) {
        asyncToNativeMethod("remove", JSONObject().apply { put("remotePath", remotePath) }, callback)
    }

    /** 创建远端目录，回调 result["ok"] / result["message"]。 */
    fun mkdir(remotePath: String, callback: CallbackFn) {
        asyncToNativeMethod("mkdir", JSONObject().apply { put("remotePath", remotePath) }, callback)
    }

    /** 删除远端空目录，回调 result["ok"] / result["message"]。 */
    fun removeEmptyDir(remotePath: String, callback: CallbackFn) {
        asyncToNativeMethod("removeEmptyDir", JSONObject().apply { put("remotePath", remotePath) }, callback)
    }

    /** 重命名/移动远端文件，回调 result["ok"] / result["message"]。 */
    fun rename(sourcePath: String, targetPath: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "rename",
            JSONObject().apply {
                put("sourcePath", sourcePath)
                put("targetPath", targetPath)
            },
            callback,
        )
    }

    /** 查询当前远端工作目录，回调 result["ok"] / result["path"]。 */
    fun pwd(callback: CallbackFn) {
        asyncToNativeMethod("pwd", JSONObject(), callback)
    }

    /** 关闭连接，回调 result["ok"]。 */
    fun close(callback: CallbackFn) {
        asyncToNativeMethod("close", JSONObject(), callback)
    }

    companion object {
        const val MODULE_NAME = "KRFtpClientModule"
    }
}
