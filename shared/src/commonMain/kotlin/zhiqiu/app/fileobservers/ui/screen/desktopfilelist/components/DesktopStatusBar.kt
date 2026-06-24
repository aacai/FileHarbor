package zhiqiu.app.fileobservers.ui.screen.desktopfilelist.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.domain.model.FileListState
import zhiqiu.app.fileobservers.ui.screen.filelist.PanelState

@Composable
fun DesktopStatusBar(
    panels: List<PanelState>,
    activePanel: Int,
    modifier: Modifier = Modifier
) {
    val leftPanel = panels.getOrElse(0) { PanelState() }
    val rightPanel = panels.getOrElse(1) { PanelState() }
    val activeState = panels.getOrElse(activePanel) { panels.first() }

    val leftInfo = buildPanelInfo(leftPanel)
    val rightInfo = buildPanelInfo(rightPanel)
    val activeSelectionInfo = buildSelectionInfo(activeState)

    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = activeSelectionInfo,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "L: $leftInfo  |  R: $rightInfo",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun buildPanelInfo(panelState: PanelState): String {
    return when (val state = panelState.fileListState) {
        is FileListState.Success -> {
            val fileCount = state.files.size
            val folderCount = state.files.count { it.isDirectory }
            "$fileCount files, $folderCount dirs"
        }
        is FileListState.Loading -> "Loading..."
        is FileListState.Empty -> "Empty"
        is FileListState.Error -> "Error"
    }
}

private fun buildSelectionInfo(panelState: PanelState): String {
    val selected = panelState.selectedFiles.size
    if (selected == 0) return ""
    return "$selected selected"
}