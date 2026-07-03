package zhiqiu.app.fileobservers.core.util

import zhiqiu.app.fileobservers.getTempDir
import java.io.File

object DexBackupManager {
    private val backups = mutableMapOf<String, File>()

    fun ensureBackup(dexFile: File) {
        val path = dexFile.absolutePath
        if (path in backups || !dexFile.exists()) return
        val backup = File(getTempDir(), "dex_orig_${dexFile.name}_${path.hashCode()}")
        dexFile.copyTo(backup, overwrite = true)
        backups[path] = backup
    }

    fun restore(dexPath: String): Boolean {
        val backup = backups[dexPath] ?: return false
        if (!backup.exists()) return false
        backup.copyTo(File(dexPath), overwrite = true)
        backups.remove(dexPath)?.delete()
        return true
    }

    fun clear(paths: Set<String>) {
        paths.forEach { backups.remove(it)?.delete() }
    }
}
