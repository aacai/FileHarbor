package zhiqiu.app.fileobservers.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.getTempDir
import zhiqiu.app.fileobservers.ui.screen.ai.AiViewModelHolder
import zhiqiu.app.fileobservers.ui.screen.dexviewer.RecentClassEntry
import zhiqiu.app.fileobservers.ui.screen.filelist.PanelStateManager
import java.io.File

object AppDataCleaner {

    private val tempDirPrefixes = listOf(
        "archive_extract_",
        "archive_preview_",
        "decoded_res_",
        "dex_preview_",
        "smali_save_",
        "cfg_obf_",
    )

    suspend fun clearCachedData() = withContext(Dispatchers.IO) {
        PanelStateManager.clearState()
        SettingsPersistence.deleteByPrefix("ai_")
        clearTempCache()
        RecentClassEntry.clearEntries()
        AiViewModelHolder.clear()
        AppLogger.logger.i(tag = "AppDataCleaner") { "Cached data cleared" }
    }

    private fun clearTempCache() {
        val tempDir = File(getTempDir())
        if (!tempDir.isDirectory) return
        tempDir.listFiles()?.forEach { file ->
            val shouldDelete = when {
                file.name == "fileobservers_panel_state.txt" -> false
                file.isDirectory && tempDirPrefixes.any { file.name.startsWith(it) } -> true
                else -> false
            }
            if (shouldDelete) {
                runCatching { file.deleteRecursively() }
            }
        }
    }
}
