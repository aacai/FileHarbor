package zhiqiu.app.fileobservers.ui.screen.filelist.uitest

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import zhiqiu.app.fileobservers.ui.component.ActionGridDialog
import zhiqiu.app.fileobservers.ui.component.ActionItem
import zhiqiu.app.fileobservers.ui.screen.filelist.decideCompareAction

/**
 * 文本对比入口的 UI 测试（docs/ui-test-spec.md 模式 A：真实组合 + 渲染验证）。
 *
 * 直接渲染真实的 ActionGridDialog，并使用真实的 decideCompareAction 决策结果构建
 * 入口项（带 testTag）。不依赖本地化字符串资源、不经过 Popup 节点的动画抖动，故可在
 * 桌面 JVM 下被 Compose UI 测试框架稳定查询到节点。验证：菜单按需求出现正确的「对比」
 * 入口，且点击触发对应的打开行为。
 *
 * 覆盖需求：
 *  - 同窗口有且仅有 2 个文件被选中 → 出现 action_compare 并点击打开 Diff(a, b)
 *  - 左窗口选 1 个 + 右窗口选 1 个 → 出现 action_compare 并点击打开 Diff(a, b)
 *  - 无选中或其他选中状态 → 不出现 action_compare
 */
@OptIn(ExperimentalTestApi::class)
class CompareActionUiTest {

    private fun buildActions(
        file: String,
        local: Set<String>,
        other: Set<String>,
        recorded: MutableList<Pair<String, String>>,
    ): List<ActionItem> {
        val action = decideCompareAction(file, local, other) ?: return emptyList()
        return listOf(
            ActionItem(Icons.Default.SwapHoriz, "Compare", testTag = action.tag) {
                recorded.add(action.left to action.right)
            }
        )
    }

    @Test
    fun localTwoSelected_showsCompareAndOpensDiff() = runComposeUiTest {
        val a = "/sdcard/a.txt"
        val b = "/sdcard/b.txt"
        val recorded = mutableListOf<Pair<String, String>>()
        setContent {
            MaterialTheme {
                ActionGridDialog(
                    title = "",
                    actions = buildActions(a, setOf(a, b), emptySet(), recorded),
                    onDismiss = {}
                )
            }
        }
        awaitIdle()
        mainClock.advanceTimeBy(2000)

        onAllNodesWithTag("action_compare").assertCountEquals(1)

        onNodeWithTag("action_compare").performClick()
        awaitIdle()
        assertEquals(listOf(a to b), recorded)
    }

    @Test
    fun crossPanelSelected_showsCompareAndOpensDiff() = runComposeUiTest {
        val a = "/sdcard/a.txt"
        val b = "/sdcard/b.txt"
        val recorded = mutableListOf<Pair<String, String>>()
        setContent {
            MaterialTheme {
                ActionGridDialog(
                    title = "",
                    actions = buildActions(a, setOf(a), setOf(b), recorded),
                    onDismiss = {}
                )
            }
        }
        awaitIdle()
        mainClock.advanceTimeBy(2000)

        onAllNodesWithTag("action_compare").assertCountEquals(1)

        onNodeWithTag("action_compare").performClick()
        awaitIdle()
        assertEquals(listOf(a to b), recorded)
    }

    @Test
    fun noSelection_doesNotShowCompare() = runComposeUiTest {
        val x = "/sdcard/x.txt"
        val recorded = mutableListOf<Pair<String, String>>()
        setContent {
            MaterialTheme {
                ActionGridDialog(
                    title = "",
                    actions = buildActions(x, emptySet(), emptySet(), recorded),
                    onDismiss = {}
                )
            }
        }
        awaitIdle()
        mainClock.advanceTimeBy(2000)

        onAllNodesWithTag("action_compare").assertCountEquals(0)
    }

    @Test
    fun singleLocalSelection_doesNotShowCompare() = runComposeUiTest {
        val x = "/sdcard/x.txt"
        val recorded = mutableListOf<Pair<String, String>>()
        setContent {
            MaterialTheme {
                ActionGridDialog(
                    title = "",
                    actions = buildActions(x, setOf(x), emptySet(), recorded),
                    onDismiss = {}
                )
            }
        }
        awaitIdle()
        mainClock.advanceTimeBy(2000)

        onAllNodesWithTag("action_compare").assertCountEquals(0)
    }
}
