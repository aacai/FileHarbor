package zhiqiu.app.fileobservers.headless

import java.io.File

/** 非 APK 工作区：仅增删查改。 */
object FileWorkspaceFacade {

    fun list(dir: String): Result<List<String>> = runCatching {
        val d = File(dir)
        require(d.isDirectory) { "不是目录: $dir" }
        d.listFiles()
            ?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
            ?.map { f -> if (f.isDirectory) "${f.name}/" else f.name }
            ?: emptyList()
    }

    fun readText(path: String, maxBytes: Int = 2_000_000): Result<String> = runCatching {
        val f = File(path)
        require(f.isFile) { "文件不存在: $path" }
        require(f.length() <= maxBytes) { "文件过大 (${f.length()} > $maxBytes)" }
        f.readText()
    }

    fun writeText(path: String, content: String): Result<Unit> = runCatching {
        val f = File(path)
        f.parentFile?.mkdirs()
        f.writeText(content)
    }

    fun createDir(path: String): Result<Unit> = runCatching {
        val f = File(path)
        if (!f.exists() && !f.mkdirs()) error("创建目录失败: $path")
    }

    fun delete(path: String): Result<Unit> = runCatching {
        val f = File(path)
        require(f.exists()) { "路径不存在: $path" }
        if (f.isDirectory) {
            require(f.deleteRecursively()) { "删除目录失败: $path" }
        } else {
            require(f.delete()) { "删除文件失败: $path" }
        }
    }

    fun exists(path: String): Boolean = File(path).exists()
}
