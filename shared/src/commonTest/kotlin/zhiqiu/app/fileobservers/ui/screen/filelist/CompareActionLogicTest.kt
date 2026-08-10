package zhiqiu.app.fileobservers.ui.screen.filelist

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 文本对比入口的纯逻辑测试（docs/ui-test-spec.md 模式 C：纯逻辑层 UI 状态推导）。
 * 直接验证 decideCompareAction 的决策结果，不依赖本地化资源，可跨平台运行。
 *
 * 覆盖需求：
 *  - 同窗口选中 2 个文件 → Compare(a, b)
 *  - 左窗口选 1 个 + 右窗口选 1 个 → Compare(a, b)
 *  - 无选中时长按 → Pick(a)
 *  - 两步式再次长按已选源 → Cancel
 *  - 两步式长按另一个 → CompareWith(src, target)
 */
class CompareActionLogicTest {

    private val a = "/sdcard/a.txt"
    private val b = "/sdcard/b.txt"

    @Test
    fun localTwoSelected_returnsCompare() {
        val r = decideCompareAction(a, setOf(a, b), emptySet(), null)
        assertEquals(CompareAction.Compare(a, b), r)
    }

    @Test
    fun crossPanelSelected_returnsCompare() {
        val r = decideCompareAction(a, setOf(a), setOf(b), null)
        assertEquals(CompareAction.Compare(a, b), r)
    }

    @Test
    fun noSelection_returnsPick() {
        val r = decideCompareAction(a, emptySet(), emptySet(), null)
        assertTrue(r is CompareAction.Pick)
        assertEquals(a, (r as CompareAction.Pick).path)
    }

    @Test
    fun pickSameFile_returnsCancel() {
        val r = decideCompareAction(a, emptySet(), emptySet(), a)
        assertEquals(CompareAction.Cancel, r)
    }

    @Test
    fun pickOtherFile_returnsCompareWith() {
        val r = decideCompareAction(b, emptySet(), emptySet(), a)
        assertEquals(CompareAction.CompareWith(a, b), r)
    }

    @Test
    fun threeSelected_usesFirstOtherAsPair() {
        val c = "/sdcard/c.txt"
        val r = decideCompareAction(a, setOf(a, b, c), emptySet(), null)
        assertEquals(CompareAction.Compare(a, b), r)
    }
}
