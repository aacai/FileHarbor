package zhiqiu.app.fileobservers.ui.screen.desktopfilelist.components

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.copy
import fileobserverskm.shared.generated.resources.create_new_folder
import fileobserverskm.shared.generated.resources.delete
import fileobserverskm.shared.generated.resources.invert_selection
import fileobserverskm.shared.generated.resources.move
import fileobserverskm.shared.generated.resources.refresh
import fileobserverskm.shared.generated.resources.select_all
import fileobserverskm.shared.generated.resources.up
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.ui.screen.filelist.FileActionDispatcher
import zhiqiu.app.fileobservers.ui.screen.filelist.PanelState

@Composable
fun DesktopToolbar(
    panels: List<PanelState>,
    activePanel: Int,
    dispatchers: List<FileActionDispatcher>,
    onNavigateUp: () -> Unit,
    onRefresh: () -> Unit,
    onCopySelected: () -> Unit,
    onMoveSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onSelectAll: () -> Unit,
    onInvertSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePanelState = panels.getOrElse(activePanel) { panels.first() }
    val dispatcher = dispatchers[activePanel]
    val hasSelection = activePanelState.selectedFiles.isNotEmpty()

    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateUp,
                modifier = Modifier.padding(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = stringResource(Res.string.up)
                )
            }

            IconButton(
                onClick = onRefresh,
                modifier = Modifier.padding(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(Res.string.refresh)
                )
            }

            VerticalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = 4.dp)
            )

            IconButton(
                onClick = { dispatcher.onCreateNewFolder() },
                modifier = Modifier.padding(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AddCircle,
                    contentDescription = stringResource(Res.string.create_new_folder)
                )
            }

            IconButton(
                onClick = onCopySelected,
                enabled = hasSelection,
                modifier = Modifier.padding(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = stringResource(Res.string.copy)
                )
            }

            IconButton(
                onClick = onMoveSelected,
                enabled = hasSelection,
                modifier = Modifier.padding(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DriveFileMove,
                    contentDescription = stringResource(Res.string.move)
                )
            }

            IconButton(
                onClick = onDeleteSelected,
                enabled = hasSelection,
                modifier = Modifier.padding(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(Res.string.delete)
                )
            }

            VerticalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = 4.dp)
            )

            IconButton(
                onClick = onSelectAll,
                modifier = Modifier.padding(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SelectAll,
                    contentDescription = stringResource(Res.string.select_all)
                )
            }

            IconButton(
                onClick = onInvertSelection,
                modifier = Modifier.padding(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Flip,
                    contentDescription = stringResource(Res.string.invert_selection)
                )
            }
        }
    }
}