package zhiqiu.app.fileharbor.ui.screen.filelist.uitest

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.app.fileharbor.ui.screen.filelist.components.FileItem
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

@OptIn(ExperimentalTestApi::class)
class FileItemGestureTest {
    @Test
    fun mouseDragDoesNotSelectFiles() = checkSwipeSelection(usingTouch = false)

    @Test
    fun touchSwipesInBothDirectionsSelectFiles() = checkSwipeSelection(usingTouch = true)

    private fun checkSwipeSelection(usingTouch: Boolean) = runComposeUiTest {
        var selections = 0
        setContent {
            OinkTheme {
                Box(Modifier.width(340.dp)) {
                    FileItem(
                        fileInfo = FileInfo("note.txt", "/notes/note.txt", 1, 0, false, "text/plain"),
                        isSelected = false,
                        onClick = {},
                        onLongClick = {},
                        onSwipeSelect = { selections++ },
                        modifier = Modifier.testTag("file"),
                        selectionBackground = Color.Transparent,
                    )
                }
            }
        }
        val file = onNodeWithTag("file")
        if (usingTouch) {
            file.performTouchInput {
                swipe(Offset(width * 0.15f, center.y), Offset(width * 0.85f, center.y))
                swipe(Offset(width * 0.85f, center.y), Offset(width * 0.15f, center.y))
            }
        } else {
            file.performMouseInput {
                moveTo(Offset(width * 0.15f, center.y))
                press()
                moveTo(Offset(width * 0.85f, center.y))
                release()
            }
        }
        awaitIdle()
        assertEquals(if (usingTouch) 2 else 0, selections)
    }
}
