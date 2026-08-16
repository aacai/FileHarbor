package zhiqiu.app.fileobservers.ui.screen.filelist

import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.getTempDir
import java.io.File

internal data class ParsedPanelState(
    val index: Int,
    val path: String,
    val archivePath: String? = null,
    val innerPath: String = "",
    val originPath: String = "",
    val isReturningFromArchiveFile: Boolean = false,
)

object PanelStateManager {
    private const val ACTIVE_PREFIX = "@active="

    internal fun serializePanelState(
        index: Int,
        path: String,
        archivePreview: ArchivePreviewState?,
        isReturningFromArchiveFile: Boolean = false,
    ): String {
        if (path.isBlank() && archivePreview == null) return ""
        return if (archivePreview != null) {
            val origin = archivePreview.originPath.ifBlank {
                File(archivePreview.archivePath).parent ?: path
            }
            "$index|$origin|${archivePreview.archivePath}|${archivePreview.innerPath}|${archivePreview.originPath}|${if (isReturningFromArchiveFile) 1 else 0}"
        } else {
            if (path.isBlank()) return ""
            "$index|$path||||"
        }
    }

    internal fun serializeFullState(panelSegments: List<String>, activePanel: Int): String {
        val panelsPart = panelSegments.filter { it.isNotBlank() }.joinToString("\t")
        if (panelsPart.isBlank()) return ""
        return "$panelsPart\t$ACTIVE_PREFIX$activePanel"
    }

    internal fun parsePanelStateSegment(part: String): ParsedPanelState? {
        if (part.isBlank() || part.startsWith(ACTIVE_PREFIX)) return null
        val segments = part.split("|", limit = 6)
        if (segments.size < 2) return null
        val index = segments[0].toIntOrNull() ?: return null
        val path = segments[1]
        if (path.isBlank()) return null
        val archivePath = segments.getOrNull(2)?.takeIf { it.isNotBlank() }
        val innerPath = segments.getOrNull(3) ?: ""
        val originPath = segments.getOrNull(4) ?: ""
        val isReturningFromArchiveFile = segments.getOrNull(5)?.let { it == "1" || it.equals("true", ignoreCase = true) } ?: false
        return ParsedPanelState(index, path, archivePath, innerPath, originPath, isReturningFromArchiveFile)
    }

    internal fun parseActivePanel(state: String): Int? {
        return state.split("\t")
            .firstOrNull { it.startsWith(ACTIVE_PREFIX) }
            ?.removePrefix(ACTIVE_PREFIX)
            ?.toIntOrNull()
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
