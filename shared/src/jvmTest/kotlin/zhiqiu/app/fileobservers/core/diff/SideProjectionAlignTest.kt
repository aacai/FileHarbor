package zhiqiu.app.fileobservers.core.diff

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SideProjectionAlignTest {

    @Test
    fun singleModify_leftAndRightMergeToSameDisplayLine_TR1_1() {
        val left = listOf("A", "hello old", "C")
        val right = listOf("A", "hello new", "C")

        val ops = MyersDiff.diff(left, right).ops
        val (leftProj, rightProj) = buildSideProjections(ops, left, right)

        assertEquals(3, leftProj.displayLines.size)
        assertEquals(leftProj.displayLines.size, rightProj.displayLines.size)

        assertEquals("A", leftProj.displayLines[0])
        assertEquals("A", rightProj.displayLines[0])

        assertEquals("hello old", leftProj.displayLines[1])
        assertEquals("hello new", rightProj.displayLines[1])
        assertNotNull(leftProj.displayLines[1])
        assertNotNull(rightProj.displayLines[1])

        assertEquals(leftProj.realToDisplay[1], rightProj.realToDisplay[1])

        assertEquals("C", leftProj.displayLines[2])
        assertEquals("C", rightProj.displayLines[2])
    }

    @Test
    fun pureDelete_rightSideHasGap_TR1_2() {
        val left = listOf("A", "B", "C")
        val right = listOf("A", "C")

        val ops = MyersDiff.diff(left, right).ops
        val (leftProj, rightProj) = buildSideProjections(ops, left, right)

        assertEquals(3, leftProj.displayLines.size)
        assertEquals(leftProj.displayLines.size, rightProj.displayLines.size)

        assertEquals("A", leftProj.displayLines[0])
        assertEquals("A", rightProj.displayLines[0])

        assertEquals("B", leftProj.displayLines[1])
        assertNull(rightProj.displayLines[1])

        assertEquals("C", leftProj.displayLines[2])
        assertEquals("C", rightProj.displayLines[2])
    }

    @Test
    fun pureInsert_leftSideHasGap_TR1_3() {
        val left = listOf("A", "C")
        val right = listOf("A", "B", "C")

        val ops = MyersDiff.diff(left, right).ops
        val (leftProj, rightProj) = buildSideProjections(ops, left, right)

        assertEquals(3, leftProj.displayLines.size)
        assertEquals(leftProj.displayLines.size, rightProj.displayLines.size)

        assertEquals("A", leftProj.displayLines[0])
        assertEquals("A", rightProj.displayLines[0])

        assertNull(leftProj.displayLines[1])
        assertEquals("B", rightProj.displayLines[1])

        assertEquals("C", leftProj.displayLines[2])
        assertEquals("C", rightProj.displayLines[2])
    }

    @Test
    fun mixedModifyDeleteInsert_TR1_4() {
        val left = listOf("A", "old1", "old2", "del_only", "F")
        val right = listOf("A", "new1", "new2", "F", "ins_only", "G")

        val ops = MyersDiff.diff(left, right).ops
        val (leftProj, rightProj) = buildSideProjections(ops, left, right)

        assertEquals(leftProj.displayLines.size, rightProj.displayLines.size)

        assertEquals("A", leftProj.displayLines[0])
        assertEquals("A", rightProj.displayLines[0])

        assertEquals("old1", leftProj.displayLines[1])
        assertEquals("new1", rightProj.displayLines[1])
        assertNotNull(leftProj.displayLines[1])
        assertNotNull(rightProj.displayLines[1])
        assertEquals(leftProj.realToDisplay[1], rightProj.realToDisplay[1])

        assertEquals("old2", leftProj.displayLines[2])
        assertEquals("new2", rightProj.displayLines[2])
        assertNotNull(leftProj.displayLines[2])
        assertNotNull(rightProj.displayLines[2])
        assertEquals(leftProj.realToDisplay[2], rightProj.realToDisplay[2])

        val delOnlyRealLine = 3
        val delOnlyDisplayLine = leftProj.realToDisplay[delOnlyRealLine]
        assertEquals("del_only", leftProj.displayLines[delOnlyDisplayLine])
        assertNull(rightProj.displayLines[delOnlyDisplayLine])

        val insOnlyRealLine = 4
        val insOnlyDisplayLine = rightProj.realToDisplay[insOnlyRealLine]
        assertNull(leftProj.displayLines[insOnlyDisplayLine])
        assertEquals("ins_only", rightProj.displayLines[insOnlyDisplayLine])

        val fLeftDisp = leftProj.realToDisplay[4]
        val fRightDisp = rightProj.realToDisplay[3]
        assertEquals(fLeftDisp, fRightDisp)
        assertEquals("F", leftProj.displayLines[fLeftDisp])
        assertEquals("F", rightProj.displayLines[fRightDisp])

        val gRealLine = 5
        val gDisplayLine = rightProj.realToDisplay[gRealLine]
        assertNull(leftProj.displayLines[gDisplayLine])
        assertEquals("G", rightProj.displayLines[gDisplayLine])
    }

    @Test
    fun multiModifyPlusExtraDelete_pairs2Leftover1() {
        val left = listOf("A", "L1", "L2", "L3_only", "B")
        val right = listOf("A", "R1", "R2", "B")

        val ops = MyersDiff.diff(left, right).ops

        var delsInSegment = 0
        var inssInSegment = 0
        var i = 0
        while (i < ops.size) {
            if (ops[i] != DiffOp.EQUAL) {
                while (i < ops.size && ops[i] != DiffOp.EQUAL) {
                    if (ops[i] == DiffOp.DELETE) delsInSegment++ else inssInSegment++
                    i++
                }
                break
            }
            i++
        }
        val expectedPairs = minOf(delsInSegment, inssInSegment)
        assertEquals(3, delsInSegment)
        assertEquals(2, inssInSegment)
        assertEquals(2, expectedPairs)

        val (leftProj, rightProj) = buildSideProjections(ops, left, right)

        assertEquals(leftProj.displayLines.size, rightProj.displayLines.size)

        assertEquals("A", leftProj.displayLines[0])
        assertEquals("A", rightProj.displayLines[0])

        assertEquals("L1", leftProj.displayLines[1])
        assertEquals("R1", rightProj.displayLines[1])
        assertNotNull(leftProj.displayLines[1])
        assertNotNull(rightProj.displayLines[1])

        assertEquals("L2", leftProj.displayLines[2])
        assertEquals("R2", rightProj.displayLines[2])
        assertNotNull(leftProj.displayLines[2])
        assertNotNull(rightProj.displayLines[2])

        val l3Disp = leftProj.realToDisplay[3]
        assertEquals("L3_only", leftProj.displayLines[l3Disp])
        assertNull(rightProj.displayLines[l3Disp])

        val bLeftDisp = leftProj.realToDisplay[4]
        val bRightDisp = rightProj.realToDisplay[3]
        assertEquals(bLeftDisp, bRightDisp)
        assertEquals("B", leftProj.displayLines[bLeftDisp])
        assertEquals("B", rightProj.displayLines[bRightDisp])
    }
}
