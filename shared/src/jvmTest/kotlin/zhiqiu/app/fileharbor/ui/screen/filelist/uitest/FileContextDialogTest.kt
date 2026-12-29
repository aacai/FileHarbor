package zhiqiu.app.fileharbor.ui.screen.filelist.uitest

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import zhiqiu.app.fileharbor.ui.component.ActionItem
import zhiqiu.app.fileharbor.ui.component.AppDialogSurface
import zhiqiu.app.fileharbor.ui.component.DialogTextButton
import zhiqiu.app.fileharbor.ui.component.DialogTitle
import zhiqiu.app.fileharbor.ui.component.DialogButtonRow
import zhiqiu.applewidgets.kmp.oink.basic.OinkText
import zhiqiu.app.fileharbor.ui.component.ActionMenuDialogContent
import zhiqiu.applewidgets.kmp.oink.theme.OinkAccent
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

@OptIn(ExperimentalTestApi::class)
class FileContextDialogTest {
    @Test
    fun compareAndDeleteStayReachableByScrollingAtLargeTextSize() = runComposeUiTest {
        var invoked = ""
        setContent {
            OinkTheme(darkTheme = false) {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1.4f)) {
                    Box(Modifier.size(width = 320.dp, height = 320.dp)) {
                        ActionMenuDialogContent(
                            title = "AndroidManifest-with-a-very-long-name.xml",
                            summary = "24.8 KB",
                            icon = Icons.Default.Description,
                            actions = exampleActions { invoked = it },
                            featuredTag = "compare",
                            interactionEnabled = true,
                            onDismiss = {},
                        )
                    }
                }
            }
        }
        onNodeWithTag("compare").assertIsDisplayed().performClick()
        runOnIdle { assertEquals("文本对比", invoked) }
        onNodeWithTag("delete").performScrollTo().assertIsDisplayed().performClick()
        runOnIdle { assertEquals("删除", invoked) }
    }

    @Test
    fun compareAndDeleteUseTheSameGridAsTheirNeighbors() = runComposeUiTest {
        setContent {
            OinkTheme(darkTheme = true) {
                Box(Modifier.width(338.dp)) {
                    ActionMenuDialogContent(
                        title = "AndroidManifest.xml",
                        summary = "24.8 KB",
                        icon = Icons.Default.Description,
                        actions = exampleActions {},
                        featuredTag = "compare",
                        interactionEnabled = true,
                        onDismiss = {},
                    )
                }
            }
        }
        val compare = onNodeWithTag("compare").fetchSemanticsNode().boundsInRoot
        val compress = onNodeWithTag("compress").fetchSemanticsNode().boundsInRoot
        assertEquals(compress.width, compare.width, absoluteTolerance = 1f)
        assertEquals(compress.top, compare.top)

        val delete = onNodeWithTag("delete").fetchSemanticsNode().boundsInRoot
        val copyPath = onNodeWithTag("copyPath").fetchSemanticsNode().boundsInRoot
        assertEquals(copyPath.width, delete.width, absoluteTolerance = 1f)
        assertEquals(copyPath.top, delete.top)
    }

    @Test
    fun renderDarkDialogPreviewsWhenRequested() {
        val output = System.getenv("FILEHARBOR_DIALOG_PREVIEW_DIR")?.let(::File) ?: return
        output.mkdirs()
        renderPreview(output.resolve("file-context-phone-dark.png"), width = 360, height = 580) {
            ActionMenuDialogContent(
                title = "AndroidManifest.xml",
                summary = "24.8 KB",
                icon = Icons.Default.Description,
                actions = exampleActions {},
                featuredTag = "compare",
                interactionEnabled = true,
                onDismiss = {},
                modifier = Modifier.width(338.dp),
            )
        }
        renderPreview(output.resolve("delete-confirm-dark.png"), width = 360, height = 380) {
            AppDialogSurface(
                header = {
                    DialogTitle("删除文件")
                    OinkText(text = "AndroidManifest.xml", color = OinkTheme.colors.text2)
                },
                modifier = Modifier.width(338.dp),
                actions = {
                    DialogButtonRow {
                        DialogTextButton(label = "取消", onClick = {})
                        DialogTextButton(label = "删除", onClick = {}, isDestructive = true)
                    }
                },
            ) {
                OinkText(text = "确定删除这个文件吗？", color = OinkTheme.colors.text2)
            }
        }
    }

    private fun renderPreview(
        output: File,
        width: Int,
        height: Int,
        content: @Composable () -> Unit,
    ) {
        val scene = ImageComposeScene(width * 2, height * 2, Density(2f), Dispatchers.Unconfined) {
            OinkTheme(darkTheme = true, accent = OinkAccent.Blue) {
                Box(
                    modifier = Modifier.size(width.dp, height.dp)
                        .background(OinkTheme.colors.bg).background(OinkTheme.colors.scrim),
                    contentAlignment = Alignment.Center,
                ) { content() }
            }
        }
        try {
            repeat(3) { scene.render(it * 16_000_000L).close() }
            scene.render(100_000_000L).use { image ->
                checkNotNull(image.encodeToData()).use { output.writeBytes(it.bytes) }
            }
        } finally {
            scene.close()
        }
    }

    private fun exampleActions(onAction: (String) -> Unit) = listOf(
        ActionItem(Icons.Default.SwapHoriz, "文本对比", testTag = "compare") { onAction("文本对比") },
        ActionItem(Icons.Default.Archive, "压缩", testTag = "compress") { onAction("压缩") },
        ActionItem(Icons.Default.Edit, "重命名") { onAction("重命名") },
        ActionItem(Icons.Default.ContentCopy, "复制") { onAction("复制") },
        ActionItem(Icons.Default.DriveFileMove, "移动") { onAction("移动") },
        ActionItem(Icons.Default.Info, "文件详情") { onAction("文件详情") },
        ActionItem(Icons.Default.ContentCopy, "复制当前路径", testTag = "copyPath") { onAction("复制当前路径") },
        ActionItem(Icons.Default.Delete, "删除", testTag = "delete", destructive = true) { onAction("删除") },
    )
}
