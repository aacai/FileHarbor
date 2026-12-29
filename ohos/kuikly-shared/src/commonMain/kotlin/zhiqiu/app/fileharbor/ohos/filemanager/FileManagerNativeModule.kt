package zhiqiu.app.fileharbor.ohos.filemanager

import com.tencent.kuikly.core.module.CallbackFn
import com.tencent.kuikly.core.module.Module
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject

/**
 * 鸿蒙端文件管理原生能力桥接（Kuikly Module）。
 * Native 侧在 KuiklyViewDelegate.getCustomRenderModuleCreatorRegisterMap() 中以同名注册。
 */
class FileManagerNativeModule : Module() {

    override fun moduleName(): String = MODULE_NAME

    fun operate(op: String, source: String, parent: String, name: String, callback: CallbackFn, overwrite: Boolean = false) {
        asyncToNativeMethod("operate", JSONObject().apply {
            put("op", op)
            put("source", source)
            put("parent", parent)
            put("name", name)
            put("overwrite", overwrite)
        }, callback)
    }

    fun copyPath(path: String, callback: CallbackFn) {
        asyncToNativeMethod("copyPath", JSONObject().apply { put("path", path) }, callback)
    }

    /** 返回应用可访问的根目录（沙箱 filesDir），以及外部存储目录候选。 */
    fun getRoots(callback: CallbackFn) {
        asyncToNativeMethod("getRoots", JSONObject(), callback)
    }

    /** 列举目录内容，回调 result["items"]（JSON 数组，每项含 name/path/isDir/size/modified）。 */
    fun listDirectory(path: String, callback: CallbackFn) {
        asyncToNativeMethod("listDirectory", JSONObject().apply { put("path", path) }, callback)
    }

    /** 打开系统目录选择器，回调 result["path"]。 */
    fun pickDirectory(callback: CallbackFn) {
        asyncToNativeMethod("pickDirectory", JSONObject(), callback)
    }

    /** 创建目录，回调 result["ok"] / result["message"]。 */
    fun createDirectory(parent: String, name: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "createDirectory",
            JSONObject().apply {
                put("parent", parent)
                put("name", name)
            },
            callback,
        )
    }

    fun watchAppearance(callback: CallbackFn) {
        asyncToNativeMethod("watchAppearance", JSONObject(), callback)
    }

    /** 读取文本文件，回调 result["text"] / result["message"]。 */
    fun readText(path: String, callback: CallbackFn) {
        asyncToNativeMethod("readText", JSONObject().apply { put("path", path) }, callback)
    }

    /** 写入文本文件，回调 result["ok"] / result["message"]。 */
    fun writeText(path: String, text: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "writeText",
            JSONObject().apply {
                put("path", path)
                put("text", text)
            },
            callback,
        )
    }

    /** 从指定偏移读取一段字节，返回 base64（用于大文件 Hex 分页浏览）。 */
    fun readChunk(path: String, offset: Long, length: Int): String? =
        syncToNativeMethod(
            "syncFileOp",
            JSONObject().apply {
                put("op", "readChunk")
                put("path", path)
                put("offset", offset)
                put("length", length)
            },
            null,
        )?.let { JSONObject(it).optString("base64") }

    /** 同步文件操作，供 java.io.File 兼容层调用。 */
    fun syncFileOp(args: JSONObject): String? =
        syncToNativeMethod("syncFileOp", args, null)

    companion object {
        const val MODULE_NAME = "KRFileManagerModule"
    }
}
