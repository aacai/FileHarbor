package zhiqiu.app.fileharbor.ui.screen.textdiff

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.action_more
import fileharbor.shared.generated.resources.diff_side_by_side
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertFalse
import org.jetbrains.compose.resources.getString
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

@OptIn(ExperimentalTestApi::class)
class TextDiffWorkspaceUiTest {

    @Test
    fun narrowWindowStartsUnifiedAndJumpsToARightOnlyInsertion() = runComposeUiTest {
        val fixture = Files.createTempDirectory("fileharbor-diff-layout").toFile()
        try {
            val source = List(145) { "// line $it" }
            val left = fixture.resolve("left.kt").apply { writeText(source.joinToString("\n")) }
            val right = fixture.resolve("right.kt").apply {
                writeText(source.toMutableList().apply { add(110, "val added = true") }.joinToString("\n"))
            }
            setContent {
                OinkTheme {
                    Box(Modifier.width(360.dp)) {
                        TextDiffScreenContent(left.absolutePath, right.absolutePath) {}
                    }
                }
            }
            waitUntil(timeoutMillis = 10_000) {
                val badge = onAllNodesWithTag(TextDiffTestTags.COUNT_BADGE).fetchSemanticsNodes().singleOrNull()
                badge?.config?.get(SemanticsProperties.Text)?.singleOrNull()?.text == "0/1"
            }
            onNodeWithTag(TextDiffTestTags.PANE_LEFT).assertDoesNotExist()
            onNodeWithTag(TextDiffTestTags.PANE_UNIFIED).assertIsDisplayed()
            onNodeWithTag(TextDiffTestTags.NAV_NEXT).performClick()
            onNodeWithTag("diff_unified_RIGHT_110").assertIsDisplayed()

            onNodeWithContentDescription(getString(Res.string.action_more)).performClick()
            onNodeWithText(getString(Res.string.diff_side_by_side)).performClick()
            onNodeWithTag(TextDiffTestTags.PANE_LEFT).assertIsDisplayed()
        } finally {
            fixture.deleteRecursively()
        }
    }

    @Test
    fun savingAnEditKeepsTheComparisonOpen() = runComposeUiTest {
        val fixture = Files.createTempDirectory("fileharbor-diff-save").toFile()
        try {
            val left = fixture.resolve("left.kt").apply { writeText("val value = 1") }
            val right = fixture.resolve("right.kt").apply { writeText("val value = 2") }
            var exited = false
            setContent {
                OinkTheme {
                    Box(Modifier.width(900.dp)) {
                        TextDiffScreenContent(left.absolutePath, right.absolutePath) { exited = true }
                    }
                }
            }
            waitUntil(timeoutMillis = 10_000) {
                val badge = onAllNodesWithTag(TextDiffTestTags.COUNT_BADGE).fetchSemanticsNodes().singleOrNull()
                badge?.config?.get(SemanticsProperties.Text)?.singleOrNull()?.text == "0/1"
            }
            val newText = "val value = 100"
            onNodeWithTag("diff_edit_RIGHT_0", useUnmergedTree = true).performTextReplacement(newText)
            waitUntil(timeoutMillis = 5_000) {
                val save = onAllNodesWithTag(TextDiffTestTags.SAVE).fetchSemanticsNodes().singleOrNull()
                save != null && SemanticsProperties.Disabled !in save.config
            }
            onNodeWithTag(TextDiffTestTags.SAVE).performClick()
            waitUntil(timeoutMillis = 5_000) { right.readText() == newText }
            onNodeWithTag(TextDiffTestTags.PANE_LEFT).assertIsDisplayed()
            assertFalse(exited)
        } finally {
            fixture.deleteRecursively()
        }
    }
}
