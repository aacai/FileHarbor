package zhiqiu.app.fileobservers.ui.screen.filelist

import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.getTempDir
import java.io.File

object PanelStateManager {
    private val stateFile: File by lazy {
        File(getTempDir(), "fileobservers_panel_state.txt")
    }

    fun saveState(state: String) {
        try {
            stateFile.writeText(state)
            AppLogger.logger.i(tag = "PanelStateManager") { "State saved to ${stateFile.absolutePath}" }
        } catch (e: Exception) {
            AppLogger.logger.e(tag = "PanelStateManager") { "Failed to save state: ${e.message}" }
        }
    }

    fun loadState(): String {
        return try {
            if (stateFile.exists()) {
                val state = stateFile.readText()
                AppLogger.logger.i(tag = "PanelStateManager") { "State loaded from ${stateFile.absolutePath}: ${state.take(100)}" }
                state
            } else {
                AppLogger.logger.i(tag = "PanelStateManager") { "No state file found" }
                ""
            }
        } catch (e: Exception) {
            AppLogger.logger.e(tag = "PanelStateManager") { "Failed to load state: ${e.message}" }
            ""
        }
    }

    fun clearState() {
        try {
            if (stateFile.exists()) {
                stateFile.delete()
                AppLogger.logger.i(tag = "PanelStateManager") { "State cleared" }
            }
        } catch (e: Exception) {
            AppLogger.logger.e(tag = "PanelStateManager") { "Failed to clear state: ${e.message}" }
        }
    }
}