package zhiqiu.app.fileharbor.ohos.webdav

import com.tencent.kuikly.core.module.CallbackFn
import com.tencent.kuikly.core.module.Module
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject

/**
 * 鸿蒙端 WebDAV 客户端原生桥接（Kuikly Module）。
 * ArkTS 侧基于 ohpm 现成库 @ya520/webdav（纯 ArkTS，Basic/Digest/Bearer 认证，PROPFIND/MKCOL/GET/PUT/DELETE/COPY/MOVE），
 * 在 KuiklyViewDelegate 中以同名注册。注意这是 WebDAV 客户端，不是 WebDAV 服务端。
 */
class WebDavClientNativeModule : Module() {

    override fun moduleName(): String = MODULE_NAME

    /** 连接 WebDAV 服务。
     * @param url 服务根地址（含协议与 DAV 路径）
     * @param username 用户名
     * @param password 密码
     * @param authType 0=Basic, 1=Digest
     * 回调 result["ok"] / result["message"]
     */
    fun connect(url: String, username: String, password: String, authType: Int = 0, callback: CallbackFn) {
        asyncToNativeMethod(
            "connect",
            JSONObject().apply {
                put("url", url)
                put("username", username)
                put("password", password)
                put("authType", authType)
            },
            callback,
        )
    }

    /** 列出远端目录，回调 result["ok"] / result["items"]（href/contentType/contentLength/isFolder）/ result["message"]。 */
    fun list(remotePath: String, callback: CallbackFn) {
        asyncToNativeMethod("list", JSONObject().apply { put("remotePath", remotePath) }, callback)
    }

    /** 下载远端文件到本地路径，回调 result["ok"] / result["message"]。 */
    fun writeTo(remotePath: String, localPath: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "writeTo",
            JSONObject().apply {
                put("remotePath", remotePath)
                put("localPath", localPath)
            },
            callback,
        )
    }

    /** 上传本地文件到远端路径，回调 result["ok"] / result["message"]。 */
    fun put(remotePath: String, localPath: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "put",
            JSONObject().apply {
                put("remotePath", remotePath)
                put("localPath", localPath)
            },
            callback,
        )
    }

    /** 删除远端文件/目录，回调 result["ok"] / result["message"]。 */
    fun delete(remotePath: String, callback: CallbackFn) {
        asyncToNativeMethod("delete", JSONObject().apply { put("remotePath", remotePath) }, callback)
    }

    /** 移动远端文件/目录，回调 result["ok"] / result["message"]。 */
    fun mv(sourcePath: String, targetPath: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "mv",
            JSONObject().apply {
                put("sourcePath", sourcePath)
                put("targetPath", targetPath)
            },
            callback,
        )
    }

    /** 复制远端文件/目录，回调 result["ok"] / result["message"]。 */
    fun cp(sourcePath: String, targetPath: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "cp",
            JSONObject().apply {
                put("sourcePath", sourcePath)
                put("targetPath", targetPath)
            },
            callback,
        )
    }

    /** 创建远端目录，回调 result["ok"] / result["message"]。 */
    fun mkdir(remotePath: String, callback: CallbackFn) {
        asyncToNativeMethod("mkdir", JSONObject().apply { put("remotePath", remotePath) }, callback)
    }

    /** 释放连接，回调 result["ok"]。 */
    fun close(callback: CallbackFn) {
        asyncToNativeMethod("close", JSONObject(), callback)
    }

    companion object {
        const val MODULE_NAME = "KRWebDavModule"
    }
}
