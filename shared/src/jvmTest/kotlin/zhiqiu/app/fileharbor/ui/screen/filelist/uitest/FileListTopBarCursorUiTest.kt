package zhiqiu.app.fileharbor.ui.screen.filelist.uitest

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.app.fileharbor.core.util.SortConfig
import zhiqiu.app.fileharbor.ui.screen.filelist.PanelState
import zhiqiu.app.fileharbor.ui.screen.filelist.components.FileListTopBar
import kotlin.test.Test

/** 顶栏进入路径编辑态时，光标必须稳定落在文本末尾。 */
class FileListTopBarCursorUiTest {

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun editPath_placesCursorAtEnd() = runComposeUiTest {
        setContent {
            OinkTheme {
                FileListTopBar(
                    panelState = PanelState(path = "/a/b/c"),
                    onMenuClick = {},
                    onSearchClick = {},
                    onSort = {},
                    sortConfig = SortConfig(),
                    onNavigatePath = {},
                    onCopyPath = {},
                    isPathEditing = true,
                )
            }
        }
        waitForIdle()

        onNodeWithText("/a/b/c").performTextInput("X")
        onNodeWithText("/a/b/cX").assertExists()
    }
}
