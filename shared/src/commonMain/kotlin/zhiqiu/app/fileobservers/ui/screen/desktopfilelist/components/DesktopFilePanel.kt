package zhiqiu.app.fileobservers.ui.screen.desktopfilelist.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import zhiqiu.app.fileobservers.ui.screen.filelist.FileActionDispatcher
import zhiqiu.app.fileobservers.ui.screen.filelist.PanelState
import zhiqiu.app.fileobservers.ui.screen.filelist.components.FilePanel

@Composable
fun DesktopFilePanel(
    panelState: PanelState,
    isActive: Boolean,
    dispatcher: FileActionDispatcher,
    modifier: Modifier = Modifier
) {
    FilePanel(
        panelState = panelState,
        isActive = isActive,
        isMultiSelectMode = panelState.isMultiSelectMode,
        dispatcher = dispatcher,
        modifier = modifier.fillMaxSize()
    )
}