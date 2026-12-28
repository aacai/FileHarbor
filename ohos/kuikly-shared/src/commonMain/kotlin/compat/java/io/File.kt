package java.io

import com.tencent.kuikly.core.nvi.serialization.json.JSONObject
import zhiqiu.app.fileharbor.ohos.filemanager.FileManagerNativeModule

/**
 * 鸿蒙侧 java.io.File 兼容实现：让主应用 UI 的 File 调用零改动编译到 ohosArm64。
 * 通过 KRFileManagerModule 同步桥接 ArkTS 原生文件系统。
 */
class File {
    private val _path: String

    constructor(pathname: String) {
        this._path = pathname
    }

    constructor(parent: String?, child: String) {
        this._path = if (parent.isNullOrEmpty()) child else "$parent/$child".replace("//", "/")
    }

    constructor(parent: File?, child: String) {
        this._path = if (parent == null) child else "${parent.path}/$child".replace("//", "/")
    }

    fun getName(): String = _path.substringAfterLast('/')
    fun getPath(): String = _path
    fun getAbsolutePath(): String = _path
    fun getParent(): String? = _path.trimEnd('/').substringBeforeLast('/').takeIf { it.isNotEmpty() && it != _path }
    fun getParentFile(): File? = getParent()?.let { File(it) }
    fun getExtension(): String = getName().substringAfterLast('.', "")
    fun isAbsolute(): Boolean = _path.startsWith('/')

    // Java 属性语法（file.absolutePath / file.name / ...）：Kotlin 对 Kotlin 类不合成属性，需显式声明
    val name: String get() = getName()
    val path: String get() = getPath()
    val absolutePath: String get() = getAbsolutePath()
    val absoluteFile: File get() = File(getAbsolutePath())
    val parent: String? get() = getParent()
    val parentFile: File? get() = getParentFile()
    val extension: String get() = getExtension()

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
    fun renameTo(dest: File): Boolean = query("rename", JSONObject().apply { put("newPath", dest.path) })?.optBoolean("ok") ?: false

    fun readText(): String = query("readText")?.optString("text").orEmpty()
    fun writeText(text: String) { query("writeText", JSONObject().apply { put("text", text) }) }
    fun readBytes(): ByteArray = query("readBytes")?.optString("base64")?.let { decodeBase64(it) } ?: ByteArray(0)
    fun writeBytes(data: ByteArray) { query("writeBytes", JSONObject().apply { put("base64", encodeBase64(data)) }) }

    fun copyTo(target: File, overwrite: Boolean = true): File {
        target.writeBytes(readBytes())
        return target
    }

    override fun toString(): String = _path
    override fun equals(other: Any?): Boolean = other is File && other._path == _path
    override fun hashCode(): Int = _path.hashCode()

    private fun query(op: String, extra: JSONObject? = null): JSONObject? {
        val m = activeModule() ?: return null
        val args = JSONObject().apply {
            put("op", op)
            put("path", _path)
            extra?.keys()?.forEach { key -> put(key, extra.opt(key)) }
        }
        return runCatching {
            val raw = m.syncFileOp(args) ?: return@runCatching null
            JSONObject(raw)
        }.getOrNull()
    }

    companion object {
        const val separator: String = "/"
        const val pathSeparator: String = ":"
        private var moduleProvider: (() -> FileManagerNativeModule?)? = null
        private var tmpSeq = 0

        fun createTempFile(prefix: String, suffix: String): File =
            File("/tmp/${prefix}${kotlin.system.getTimeMillis()}_${tmpSeq++}${suffix}")

        /** 由 Pager 在初始化时注入当前 Kuikly Pager 的 Module 获取器。 */
        fun setModuleProvider(provider: () -> FileManagerNativeModule?) {
            moduleProvider = provider
        }

        private fun activeModule(): FileManagerNativeModule? = moduleProvider?.invoke()

        private val B64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        fun encodeBase64(data: ByteArray): String = buildString {
            var i = 0
            while (i < data.size) {
                val b0 = data[i].toInt() and 0xFF
                val b1 = if (i + 1 < data.size) data[i + 1].toInt() and 0xFF else 0
                val b2 = if (i + 2 < data.size) data[i + 2].toInt() and 0xFF else 0
                append(B64[b0 shr 2])
                append(B64[((b0 and 3) shl 4) or (b1 shr 4)])
                append(if (i + 1 < data.size) B64[((b1 and 15) shl 2) or (b2 shr 6)] else '=')
                append(if (i + 2 < data.size) B64[b2 and 63] else '=')
                i += 3
            }
        }

        fun decodeBase64(s: String): ByteArray {
            val clean = s.filter { it != '=' && it != '\n' && it != '\r' }
            val out = ByteArray(clean.length * 3 / 4)
            var o = 0
            var i = 0
            while (i + 3 < clean.length) {
                val v = (B64.indexOf(clean[i]) shl 18) or (B64.indexOf(clean[i + 1]) shl 12) or
                    (B64.indexOf(clean[i + 2]) shl 6) or B64.indexOf(clean[i + 3])
                if (o < out.size) out[o++] = (v shr 16).toByte()
                if (o < out.size) out[o++] = (v shr 8).toByte()
                if (o < out.size) out[o++] = v.toByte()
                i += 4
            }
            return out.copyOf(o)
        }
    }
}
