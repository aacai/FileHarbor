package zhiqiu.app.fileobservers.ui.screen.filelist.uitest

import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.longClick
import zhiqiu.app.fileobservers.ui.screen.filelist.components.PathBreadcrumb
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * PathBreadcrumb 的 Compose UI 测试（与 NativeCodeEditorTest 同款 runComposeUiTest + Skiko）。
 * 验证：分段渲染、短按跳转至该段前缀路径、长按回调该段路径、Windows 路径分段。
 */
class PathBreadcrumbUiTest {

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun segmentsRenderAndClickNavigatesToSegmentPath() = runComposeUiTest {
        val clicks = mutableListOf<String>()
        setContent {
            MaterialTheme {
                PathBreadcrumb(
                    path = "/a/b/c",
                    onSegmentClick = { clicks.add(it) },
                    onSegmentLongPress = {},
                )
            }
        }

        onNodeWithText("a").assertExists()
        onNodeWithText("b").assertExists()
        onNodeWithText("c").assertExists()

        // 短按中间段 b -> 跳转至其前缀路径 /a/b（即“往上回退”到该层）
        onNodeWithText("b").performClick()
        assertEquals(listOf("/a/b"), clicks)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun longPressSegmentReportsSegmentPath() = runComposeUiTest {
        val longPressed = mutableListOf<String>()
        setContent {
            MaterialTheme {
                PathBreadcrumb(
                    path = "/a/b",
                    onSegmentClick = {},
                    onSegmentLongPress = { longPressed.add(it) },
                )
            }
        }

        onNodeWithText("a").performTouchInput { longClick() }
        assertEquals(listOf("/a"), longPressed)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun windowsPathSegmentsRender() = runComposeUiTest {
        val clicks = mutableListOf<String>()
        setContent {
            MaterialTheme {
                PathBreadcrumb(
                    path = "C:\\a\\b",
                    onSegmentClick = { clicks.add(it) },
                    onSegmentLongPress = {},
                )
            }
        }

        onNodeWithText("C:\\").assertExists()
        onNodeWithText("a").assertExists()
        onNodeWithText("b").assertExists()

        onNodeWithText("a").performClick()
        assertEquals(listOf("C:\\a"), clicks)
    }
}
