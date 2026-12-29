package zhiqiu.app.fileharbor.ui.screen.filelist

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import zhiqiu.app.fileharbor.ui.screen.filelist.components.PathBreadcrumb
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

@OptIn(ExperimentalTestApi::class)
class PathBreadcrumbTest {
    @Test
    fun deepPathKeepsLeafVisibleAndUsesFullPrefixes() = runComposeUiTest {
        val parent = "/data/storage/el2/base/haps/entry/files/" + "长目录".repeat(20) + "/项目"
        val width = mutableStateOf(320)
        var clicked = ""
        var copied = ""
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale = 1.5f)) {
                OinkTheme {
                    PathBreadcrumb(
                        path = "$parent/文档",
                        onSegmentClick = { clicked = it },
                        onSegmentLongPress = { copied = it },
                        modifier = Modifier.width(width.value.dp),
                        compact = width.value < 600,
                    )
                }
            }
        }
        for (size in listOf(320, 599, 600, 840)) {
            runOnIdle { width.value = size }
            onNodeWithText("文档").assertIsDisplayed()
            onNodeWithText("项目").assertIsDisplayed().performTouchInput { longClick() }
            assertEquals(parent, copied)
            assertEquals("", clicked)
            onNodeWithText("项目").performClick()
            assertEquals(parent, clicked)
            clicked = ""
            copied = ""
        }
        onNodeWithText("data").performScrollTo().performClick()
        assertEquals("/data", clicked)
    }
}
