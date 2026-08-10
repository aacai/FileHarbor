package zhiqiu.app.fileobservers.core.diff

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DiffEngineTest {

    @Test
    fun ac001_basicDiff_countsBlocksAndMapsEqualLine() {
        val left = listOf("a", "b", "c")
        val right = listOf("a", "x", "c", "d")
        val r = MyersDiff.diff(left, right)
        // 1 个 MODIFY(b->x) + 1 个 INSERT(d)
        assertEquals(2, r.blocks.size)
        assertEquals(DiffType.MODIFY, r.blocks[0].type)
        assertEquals(DiffType.INSERT, r.blocks[1].type)
        // 行 c 左右对齐：left[2] -> right[2]
        assertEquals(2, r.mapping.leftToRight(2))
    }

    @Test
    fun equalFiles_haveNoDiffBlocks_andIdentityMapping() {
        val lines = listOf("l1", "l2", "l3", "l4")
        val r = MyersDiff.diff(lines, lines)
        assertEquals(0, r.blocks.size)
        for (i in lines.indices) {
            assertEquals(i, r.mapping.leftToRight(i))
            assertEquals(i, r.mapping.rightToLeft(i))
        }
    }

    @Test
    fun ignoreWhitespace_collapsesSpaceDifferences() {
        val left = listOf("a b", "c")
        val right = listOf("a  b", "c")
        val r = MyersDiff.diff(left, right, ignoreWhitespace = true)
        assertEquals(0, r.blocks.size)
    }

    @Test
    fun pureInsertAndDelete_blocks() {
        val left = listOf("a", "b", "c")
        val right = listOf("a", "c")
        val r = MyersDiff.diff(left, right)
        assertEquals(1, r.blocks.size)
        assertEquals(DiffType.DELETE, r.blocks[0].type)
    }

    @Test
    fun modifyBlock_hasInlineSpans_whenSimilar() {
        val left = listOf("abc")
        val right = listOf("axc")
        val r = MyersDiff.diff(left, right)
        assertEquals(1, r.blocks.size)
        assertEquals(DiffType.MODIFY, r.blocks[0].type)
        val la = r.blocks[0].leftInline[0]!!
        val ra = r.blocks[0].rightInline[0]!!
        assertEquals(listOf(1..1), la) // 索引 1 处的 'b' 被替换
        assertEquals(listOf(1..1), ra)
    }

    @Test
    fun dissimilarModify_hasNoInlineSpans() {
        val left = listOf("hello world")
        val right = listOf("zzz")
        val r = MyersDiff.diff(left, right)
        assertEquals(1, r.blocks.size)
        assertTrue(r.blocks[0].leftInline.values.all { it.isEmpty() })
    }

    @Test
    fun mapping_deleteAnchorsToNextRightLine() {
        val left = listOf("a", "b", "c", "d")
        val right = listOf("a", "c", "d")
        val r = MyersDiff.diff(left, right)
        // 左行 1 (b) 被删，应映射到右行 1 (c)
        assertEquals(1, r.mapping.leftToRight(1))
    }

    @Test
    fun property_randomEqualSequences_haveZeroBlocks() {
        val rand = Random(42)
        repeat(50) {
            val len = rand.nextInt(0, 30)
            val lines = List(len) { "line-$it" }
            val r = MyersDiff.diff(lines, lines)
            assertEquals(0, r.blocks.size, "equal seq len=$len should have no blocks")
        }
    }

    @Test
    fun inlineDiff_complementIsCorrect() {
        val (a, b) = InlineDiff.compute("the quick brown fox", "the slow brown fox")
        // 变更区间应覆盖 "quick" / "slow"
        assertEquals(listOf(4..8), a)
        assertEquals(listOf(4..7), b)
    }
}
