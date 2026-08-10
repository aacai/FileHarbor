package zhiqiu.app.fileobservers.ui.screen.filelist.uitest

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.MaterialTheme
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
import zhiqiu.app.fileobservers.ui.screen.filelist.CompareAction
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
 *  - 同窗口选中 2 个文件 → 出现 action_compare 并点击打开 Diff(a, b)
 *  - 左窗口选 1 个 + 右窗口选 1 个 → 出现 action_compare 并点击打开 Diff(a, b)
 *  - 无选中时长按 → 出现 action_compare_pick
 *  - 两步式再次长按已选源 → 出现 action_compare_cancel
 *  - 两步式长按另一个 → 出现 action_compare_with 并点击打开 Diff(src, target)
 */
@OptIn(ExperimentalTestApi::class)
class CompareActionUiTest {

    private fun buildActions(
        file: String,
        local: Set<String>,
        other: Set<String>,
        pending: String?,
        recorded: MutableList<Pair<String, String>>,
    ): List<ActionItem> {
        val action = decideCompareAction(file, local, other, pending) ?: return emptyList()
        val item = when (action) {
            is CompareAction.Compare -> ActionItem(Icons.Default.SwapHoriz, "Compare", testTag = action.tag) {
                recorded.add(action.left to action.right)
            }
            is CompareAction.Pick -> ActionItem(Icons.Default.SwapHoriz, "Pick", testTag = action.tag) {
                recorded.add(action.path to "")
            }
            is CompareAction.Cancel -> ActionItem(Icons.Default.SwapHoriz, "Cancel", testTag = action.tag) {
                recorded.add("" to "")
            }
            is CompareAction.CompareWith -> ActionItem(Icons.Default.SwapHoriz, "With", testTag = action.tag) {
                recorded.add(action.src to action.target)
            }
        }
        return listOf(item)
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
                    actions = buildActions(a, setOf(a, b), emptySet(), null, recorded),
                    onDismiss = {}
                )
            }
        }
        awaitIdle()
        mainClock.advanceTimeBy(2000)

        onAllNodesWithTag("action_compare").assertCountEquals(1)
        onAllNodesWithTag("action_compare_pick").assertCountEquals(0)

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
                    actions = buildActions(a, setOf(a), setOf(b), null, recorded),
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
    fun noSelection_longPress_showsSelectForCompare() = runComposeUiTest {
        val x = "/sdcard/x.txt"
        val recorded = mutableListOf<Pair<String, String>>()
        setContent {
            MaterialTheme {
                ActionGridDialog(
                    title = "",
                    actions = buildActions(x, emptySet(), emptySet(), null, recorded),
                    onDismiss = {}
                )
            }
        }
        awaitIdle()
        mainClock.advanceTimeBy(2000)

        onAllNodesWithTag("action_compare_pick").assertCountEquals(1)
        onAllNodesWithTag("action_compare").assertCountEquals(0)
    }

    @Test
    fun twoStep_pickSameFile_showsCancel() = runComposeUiTest {
        val x = "/sdcard/x.txt"
        val recorded = mutableListOf<Pair<String, String>>()
        setContent {
            MaterialTheme {
                ActionGridDialog(
                    title = "",
                    actions = buildActions(x, emptySet(), emptySet(), x, recorded),
                    onDismiss = {}
                )
            }
        }
        awaitIdle()
        mainClock.advanceTimeBy(2000)

        onAllNodesWithTag("action_compare_cancel").assertCountEquals(1)
    }

    @Test
    fun twoStep_pickOtherFile_showsCompareWithAndOpensDiff() = runComposeUiTest {
        val a = "/sdcard/a.txt"
        val b = "/sdcard/b.txt"
        val recorded = mutableListOf<Pair<String, String>>()
        setContent {
            MaterialTheme {
                ActionGridDialog(
                    title = "",
                    actions = buildActions(b, emptySet(), emptySet(), a, recorded),
                    onDismiss = {}
                )
            }
        }
        awaitIdle()
        mainClock.advanceTimeBy(2000)

        onAllNodesWithTag("action_compare_with").assertCountEquals(1)

        onNodeWithTag("action_compare_with").performClick()
        awaitIdle()
        assertEquals(listOf(a to b), recorded)
    }
}
