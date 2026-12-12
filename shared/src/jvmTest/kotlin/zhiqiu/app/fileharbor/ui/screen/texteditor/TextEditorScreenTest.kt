package zhiqiu.app.fileharbor.ui.screen.texteditor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import fileharbor.shared.generated.resources.editor_save
import fileharbor.shared.generated.resources.action_more
import zhiqiu.app.fileharbor.ui.screen.texteditor.components.TextEditorTopBar
import androidx.compose.foundation.text.BasicText
import kotlin.test.assertEquals
import zhiqiu.app.fileharbor.ui.component.AppDialog
import zhiqiu.app.fileharbor.ui.component.DialogPrimaryButton
import zhiqiu.app.fileharbor.ui.component.DialogTextButton
import zhiqiu.app.fileharbor.ui.component.DialogTitle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.app.fileharbor.data.SettingsRepository
import zhiqiu.app.fileharbor.ui.navigation.LocalSettingsRepository
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.editor_word_wrap
import fileharbor.shared.generated.resources.editor_back
import fileharbor.shared.generated.resources.cancel
import fileharbor.shared.generated.resources.confirm
import fileharbor.shared.generated.resources.xml_archive_auto_sign
import zhiqiu.app.fileharbor.data.KeystoreRepository
import zhiqiu.app.fileharbor.ui.navigation.LocalKeystoreRepository
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.buffer
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.codeeditor.NativeEditorViewModel

/**
 * 编辑器屏幕（宿主侧）交互测试：顶部栏行为与大文件加载覆盖层。
 * 编辑器本体交互回归见 ComposeCodeEditor 库的 NativeCodeEditorTest。
 */

@Composable
private fun TestEditorTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalSettingsRepository provides SettingsRepository()) {
        OinkTheme { content() }
    }
}

@OptIn(ExperimentalTestApi::class)
class TextEditorScreenTest {

    @Test
    fun topBar_copyIcon_removed() = runComposeUiTest {
        setContent {
            TestEditorTheme {
                TextEditorScreenContent(onBack = {}, viewModel = NativeEditorViewModel())
            }
        }
        awaitIdle()
        // AC-C1：右上角复制选中图标已移除
        onAllNodesWithContentDescription("复制选中").assertCountEquals(0)
    }

    @Test
    fun topBar_wordWrapToggle_flipsWrapMode() = runComposeUiTest {
        val viewModel = NativeEditorViewModel()
        setContent {
            TestEditorTheme {
                TextEditorScreenContent(onBack = {}, viewModel = viewModel)
            }
        }
        awaitIdle()
        assertTrue(!viewModel.state.value.isWordWrap, "默认应为非换行模式")
        val wrapLabel = getString(Res.string.editor_word_wrap)
        onAllNodesWithContentDescription(wrapLabel).assertCountEquals(1)
        onNodeWithContentDescription(wrapLabel).performClick()
        awaitIdle()
        assertTrue(viewModel.state.value.isWordWrap, "点击按钮后应开启自动换行")
        onNodeWithContentDescription(wrapLabel).performClick()
        awaitIdle()
        assertTrue(!viewModel.state.value.isWordWrap, "再次点击应关闭自动换行")
    }

    @Test
    fun archiveExitShowsUpdateSignAndCancelWithoutWriting() = runComposeUiTest {
        val file = java.io.File.createTempFile("archive-edit-ui-", ".xml").apply { writeText("<manifest/>") }
        var exited = false
        try {
            val viewModel = NativeEditorViewModel()
            setContent {
                TestEditorTheme {
                    CompositionLocalProvider(LocalKeystoreRepository provides KeystoreRepository()) {
                        TextEditorScreenContent(
                            initialFilePath = file.path, sourceApkPath = "original.apk", sourceEntryName = "AndroidManifest.xml",
                            onBack = { exited = true }, viewModel = viewModel,
                        )
                    }
                }
            }
            waitUntil(timeoutMillis = 5_000) { viewModel.state.value.content.getText() == "<manifest/>" }
            runOnIdle {
                viewModel.loadDraft(
                    draftText = "<manifest package=\"test.app\"/>",
                    filePath = file.path,
                    session = zhiqiu.codeeditor.EditorSession(),
                )
                viewModel.setSourceContext("original.apk", "AndroidManifest.xml")
            }
            waitUntil(timeoutMillis = 5_000) { viewModel.state.value.isModified }
            onNodeWithContentDescription(getString(Res.string.editor_back)).performClick()
            onAllNodesWithText(getString(Res.string.xml_archive_auto_sign)).assertCountEquals(1)
            onAllNodesWithText(getString(Res.string.confirm)).assertCountEquals(1)
            onNodeWithText(getString(Res.string.cancel)).performClick()
            waitUntil(timeoutMillis = 5_000) { exited }
            assertTrue(file.readText() == "<manifest/>")
        } finally {
            file.delete()
        }
    }

    @Test
    fun longFilenameAndPrimaryActionsFitWithLargeTextAtPhoneWidths() = runComposeUiTest {
        val width = mutableStateOf(320.dp)
        val viewModel = NativeEditorViewModel()
        val filename = "very-long-android-resource-file-name-with-changes.xml"
        setContent {
            TestEditorTheme {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1.4f)) {
                    Box(Modifier.width(width.value)) {
                        TextEditorTopBar(
                            editorState = viewModel.state.value.copy(fileName = filename, isModified = true),
                            editorViewModel = viewModel,
                            onBackClick = {},
                            onSaveClick = {},
                            onOpenSearch = {},
                        )
                    }
                }
            }
        }
        val save = getString(Res.string.editor_save)
        val more = getString(Res.string.action_more)
        val wrap = getString(Res.string.editor_word_wrap)
        for (size in listOf(320.dp, 360.dp)) {
            runOnIdle { width.value = size }
            onNodeWithText(filename).assertIsDisplayed()
            onNodeWithContentDescription(save).assertIsDisplayed()
            onNodeWithContentDescription(more).assertIsDisplayed()
            onAllNodesWithContentDescription(wrap).assertCountEquals(0)
        }
        runOnIdle { width.value = 850.dp }
        onNodeWithContentDescription(wrap).assertIsDisplayed()
        onNodeWithText(filename).assertIsDisplayed()
    }

    @Test
    fun narrowDialogKeepsBothLongActionsReachable() = runComposeUiTest {
        var confirmed = false
        setContent {
            TestEditorTheme {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1.4f)) {
                    AppDialog(
                        onDismiss = {},
                        maxWidth = 320.dp,
                        title = { DialogTitle("Update archive") },
                        buttons = {
                            DialogTextButton("Cancel the archive update", onClick = {})
                            DialogPrimaryButton("Update and sign the archive", onClick = { confirmed = true })
                        },
                    ) { BasicText("The archive contains modified documents.") }
                }
            }
        }
        onNodeWithText("Cancel the archive update").assertIsDisplayed()
        onNodeWithText("Update and sign the archive").assertIsDisplayed().performClick()
        runOnIdle { assertEquals(true, confirmed) }
    }

    // ---- 大文件加载 loading 态 ----

    @Test
    fun largeFileLoad_showsLoadingOverlayUntilReady() = runComposeUiTest {
        Dispatchers.setMain(kotlinx.coroutines.test.UnconfinedTestDispatcher())
        try {
            val dir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "ncedit_load_test"
            FileSystem.SYSTEM.createDirectories(dir)
            val file = dir / "big.txt"
            // 56MB：走分块加载路径（读整文件扫描 + 全量行预取），加载窗口足够长以便观察 loading 态
            val block = buildString {
                repeat(1024) { append('a') }
                append('\n')
            }
            FileSystem.SYSTEM.write(file) {
                repeat(55_000) { writeUtf8(block) }
            }
            val path = file.toString()
            try {
                val viewModel = NativeEditorViewModel()
                setContent {
                    TestEditorTheme {
                        TextEditorScreenContent(onBack = {}, viewModel = viewModel)
                    }
                }
                awaitIdle()
                viewModel.onEvent(NativeEditorEvent.LoadFile(path))

                // 等待大文件警告出现（metadata 读取异步完成）
                var warned = false
                repeat(200) {
                    if (viewModel.state.value.showLargeFileWarning != null) {
                        warned = true
                        return@repeat
                    }
                    Thread.sleep(20)
                    awaitIdle()
                }
                assertTrue(warned, "56MB 文件应弹大文件警告")

                onNodeWithText("继续打开").performClick()
                awaitIdle()

                // 加载期间应能看到「正在加载文件…」覆盖层
                var sawLoading = false
                repeat(500) {
                    if (viewModel.state.value.isLoading) {
                        sawLoading = true
                        return@repeat
                    }
                    Thread.sleep(20)
                    awaitIdle()
                }
                assertTrue(sawLoading, "大文件加载期间应进入 loading 态")
                awaitIdle()
                onAllNodesWithText("正在加载文件…").assertCountEquals(1)

                // 加载完成后覆盖层消失、内容就绪
                var done = false
                repeat(600) {
                    if (!viewModel.state.value.isLoading) {
                        done = true
                        return@repeat
                    }
                    Thread.sleep(20)
                    awaitIdle()
                }
                assertTrue(done, "大文件加载应在超时内完成")
                awaitIdle()
                onAllNodesWithText("正在加载文件…").assertCountEquals(0)
                assertTrue(viewModel.state.value.content.lineCount > 0, "加载完成后应有内容")
            } finally {
                try {
                    FileSystem.SYSTEM.delete(file)
                    FileSystem.SYSTEM.delete(dir)
                } catch (_: Exception) {
                }
            }
        } finally {
            Dispatchers.resetMain()
        }
    }
}
