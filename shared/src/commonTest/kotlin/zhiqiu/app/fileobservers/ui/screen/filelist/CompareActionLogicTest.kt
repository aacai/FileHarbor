package zhiqiu.app.fileobservers.ui.screen.filelist

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * 文本对比入口的纯逻辑测试（docs/ui-test-spec.md 模式 C：纯逻辑层 UI 状态推导）。
 * 直接验证 decideCompareAction 的决策结果，不依赖本地化资源，可跨平台运行。
 *
 * 覆盖需求：
 *  - 同窗口有且仅有 2 个文件被选中 → Compare(a, b)
 *  - 左窗口选 1 个 + 右窗口选 1 个 → Compare(a, b)
 *  - 其他选中状态 → null（不显示对比按钮）
 */
class CompareActionLogicTest {

    private val a = "/sdcard/a.txt"
    private val b = "/sdcard/b.txt"

    @Test
    fun localTwoSelected_returnsCompare() {
        val r = decideCompareAction(a, setOf(a, b), emptySet())
        assertEquals(CompareAction(a, b), r)
    }

    @Test
    fun crossPanelSelected_returnsCompare() {
        val r = decideCompareAction(a, setOf(a), setOf(b))
        assertEquals(CompareAction(a, b), r)
    }

    @Test
    fun noSelection_returnsNull() {
        assertNull(decideCompareAction(a, emptySet(), emptySet()))
    }

    @Test
    fun singleLocalSelection_returnsNull() {
        assertNull(decideCompareAction(a, setOf(a), emptySet()))
    }

    @Test
    fun threeLocalSelected_returnsNull() {
        val c = "/sdcard/c.txt"
        assertNull(decideCompareAction(a, setOf(a, b, c), emptySet()))
    }

    @Test
    fun crossPanelWithExtraLocalSelection_returnsNull() {
        assertNull(decideCompareAction(a, setOf(a, b), setOf(b)))
    }

    @Test
    fun longPressUnselectedFile_returnsNull() {
        assertNull(decideCompareAction(a, setOf(b), emptySet()))
    }
}
