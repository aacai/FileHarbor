package zhiqiu.dbviewer

import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun choose(mode: Int, name: String? = null): File? {
    val dialog = FileDialog(null as Frame?, if (name == null) "打开 SQL" else "保存 SQL", mode)
    try {
        dialog.file = name
        dialog.isVisible = true
        return dialog.file?.let { File(dialog.directory, it) }
    } finally { dialog.dispose() }
}

internal actual suspend fun readScript(): Script? {
    val file = choose(FileDialog.LOAD) ?: return null
    return withContext(Dispatchers.IO) {
        if (!file.extension.equals("sql", true) || file.length() > 8 * 1024 * 1024)
            throw DatabaseError("请选择 8 MiB 以内的 SQL 文件。")
        Script(file.absolutePath, file.name, Files.readString(file.toPath()))
    }
}

internal actual suspend fun writeScript(path: String?, name: String, text: String): Script? {
    val file = path?.let(::File) ?: choose(FileDialog.SAVE, name) ?: return null
    return withContext(Dispatchers.IO) {
        if (!file.extension.equals("sql", true)) throw DatabaseError("请使用 .sql 扩展名保存脚本。")
        val temp = Files.createTempFile(file.parentFile.toPath(), ".dbviewer", ".tmp")
        try {
            Files.writeString(temp, text)
            Files.move(temp, file.toPath(), StandardCopyOption.REPLACE_EXISTING)
            Script(file.absolutePath, file.name, text)
        } finally { Files.deleteIfExists(temp) }
    }
}
