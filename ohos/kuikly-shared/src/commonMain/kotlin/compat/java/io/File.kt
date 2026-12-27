package java.io

import com.tencent.kuikly.core.nvi.serialization.json.JSONObject
import zhiqiu.app.fileharbor.ohos.filemanager.FileManagerNativeModule

/**
 * 鸿蒙侧 java.io.File 兼容实现：让主应用 UI 的 File 调用零改动编译到 ohosArm64。
 * 通过 KRFileManagerModule 同步桥接 ArkTS 原生文件系统。
 */
class File {
    private val path: String

    constructor(pathname: String) {
        this.path = pathname
    }

    constructor(parent: String?, child: String) {
        this.path = if (parent.isNullOrEmpty()) child else "$parent/$child".replace("//", "/")
    }

    constructor(parent: File?, child: String) {
        this.path = if (parent == null) child else "${parent.path}/$child".replace("//", "/")
    }

    fun getName(): String = path.substringAfterLast('/')
    fun getPath(): String = path
    fun getAbsolutePath(): String = path
    fun getParent(): String? = path.trimEnd('/').substringBeforeLast('/').takeIf { it.isNotEmpty() && it != path }
    fun getParentFile(): File? = getParent()?.let { File(it) }
    fun getExtension(): String = getName().substringAfterLast('.', "")
    fun isAbsolute(): Boolean = path.startsWith('/')

    fun exists(): Boolean = query("exists")?.optBoolean("exists") ?: false
    fun isDirectory(): Boolean = query("isDirectory")?.optBoolean("isDirectory") ?: false
    fun isFile(): Boolean = query("isFile")?.optBoolean("isFile") ?: false
    fun length(): Long = query("length")?.optLong("length") ?: 0L
    fun lastModified(): Long = query("lastModified")?.optLong("lastModified") ?: 0L

    fun list(): Array<String>? = query("list")?.optJSONArray("names")?.let { arr ->
        Array<String>(arr.length()) { i -> arr.optString(i) ?: "" }
    }

    fun listFiles(): Array<File>? = list()?.map { File(this, it) }?.toTypedArray()

    fun mkdir(): Boolean = query("mkdir")?.optBoolean("ok") ?: false
    fun mkdirs(): Boolean = query("mkdirs")?.optBoolean("ok") ?: false
    fun delete(): Boolean = query("delete")?.optBoolean("ok") ?: false
    fun deleteOnExit() {}

    fun readText(): String = query("readText")?.optString("text").orEmpty()
    fun writeText(text: String) { query("writeText", JSONObject().apply { put("text", text) }) }

    override fun toString(): String = path
    override fun equals(other: Any?): Boolean = other is File && other.path == path
    override fun hashCode(): Int = path.hashCode()

    private fun query(op: String, extra: JSONObject? = null): JSONObject? {
        val m = activeModule() ?: return null
        val args = JSONObject().apply {
            put("op", op)
            put("path", path)
            extra?.keys()?.forEach { key -> put(key, extra.opt(key)) }
        }
        return runCatching {
            val raw = m.syncFileOp(args) ?: return@runCatching null
            JSONObject(raw)
        }.getOrNull()
    }

    companion object {
        var separator: String = "/"
        var pathSeparator: String = ":"
        private var moduleProvider: (() -> FileManagerNativeModule?)? = null

        /** 由 Pager 在初始化时注入当前 Kuikly Pager 的 Module 获取器。 */
        fun setModuleProvider(provider: () -> FileManagerNativeModule?) {
            moduleProvider = provider
        }

        private fun activeModule(): FileManagerNativeModule? = moduleProvider?.invoke()
    }
}
