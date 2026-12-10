package zhiqiu.app.fileharbor.ui.screen.textdiff

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.v2.runComposeUiTest
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.codeeditor.render.EditorTheme

@OptIn(ExperimentalTestApi::class)
class TextDiffHighlightUiTest {
    @Test
    fun kotlinSyntaxSurvivesInlineDifferencesAfterScrollingInBothViews() = runComposeUiTest {
        val fixture = Files.createTempDirectory("fileharbor-diff-highlight").toFile()
        val lineIndex = 110
        val before = "fun matchBefore(names: List<String>) = names.filter { it.isNotBlank() }"
        val after = before.replace("matchBefore", "matchAfter")
        val prefix = List(lineIndex) { "// line $it" }.joinToString("\n")
        val oldFile = File(fixture, "original.kt").apply { writeText("$prefix\n$before\n") }
        val newFile = File(fixture, "revised.kt").apply { writeText("$prefix\n$after\n") }
        val functionColors = setOf(EditorTheme.light().function, EditorTheme.dark().function)
        val typeColors = setOf(EditorTheme.light().type, EditorTheme.dark().type)

        // Check the text actually sent to BasicText, including foreground styles and the diff background.
        fun isHighlighted(tag: String): Boolean {
            val node = onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().singleOrNull()
                ?: return false
            val text = node.config[SemanticsProperties.Text].single()
            return text.spanStyles.any { it.item.color in functionColors && it.start == 4 && it.end == 14 } &&
                text.spanStyles.any { it.item.color in typeColors } &&
                text.spanStyles.any { it.item.background != androidx.compose.ui.graphics.Color.Unspecified }
        }

        try {
            setContent {
                OinkTheme {
                    TextDiffScreenContent(oldFile.absolutePath, newFile.absolutePath) {}
                }
            }
            waitUntil(timeoutMillis = 10_000) {
                val count = onAllNodesWithTag(TextDiffTestTags.COUNT_BADGE).fetchSemanticsNodes().singleOrNull()
                count?.config?.get(SemanticsProperties.Text)?.singleOrNull()?.text == "0/1"
            }
            onNodeWithTag(TextDiffTestTags.PANE_LEFT).performScrollToIndex(lineIndex)
            waitUntil(timeoutMillis = 10_000) { isHighlighted("diff_annot_RIGHT_$lineIndex") }

            onNodeWithTag(TextDiffTestTags.TOGGLE_VIEW).performClick()
            onNodeWithTag(TextDiffTestTags.PANE_UNIFIED).performScrollToIndex(lineIndex)
            waitUntil(timeoutMillis = 10_000) { isHighlighted("diff_unified_RIGHT_$lineIndex") }
        } finally {
            fixture.deleteRecursively()
        }
    }
}
