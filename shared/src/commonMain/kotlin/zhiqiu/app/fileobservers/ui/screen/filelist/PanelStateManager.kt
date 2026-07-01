package zhiqiu.app.fileobservers.ui.screen.filelist

import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.getTempDir
import java.io.File

internal data class ParsedPanelState(
    val index: Int,
    val path: String,
)

object PanelStateManager {
    /** 持久化路径：压缩包/APK 预览时只记录其所在目录，不记录包内路径 */
    internal fun serializePanelState(index: Int, path: String, archivePreview: ArchivePreviewState?): String {
        if (path.isBlank() && archivePreview == null) return ""
        val persistPath = when {
            archivePreview != null -> archivePreview.originPath.ifBlank {
                File(archivePreview.archivePath).parent ?: path
            }
            else -> path
        }
        if (persistPath.isBlank()) return ""
        return "$index|$persistPath"
    }

    internal fun parsePanelStateSegment(part: String): ParsedPanelState? {
        if (part.isBlank()) return null
        val segments = part.split("|", limit = 2)
        if (segments.size < 2) return null
        val index = segments[0].toIntOrNull() ?: return null
        val path = segments[1]
        if (path.isBlank()) return null
        return ParsedPanelState(index, path)
    }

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