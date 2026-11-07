package zhiqiu.app.fileobservers.core.util

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CfgDotExporterTest {

    @Test
    fun toDot_includesBlocksEdgesAndStyledGraph() {
        val method = IrMethodData(
            methodName = "foo\"bar",
            methodSignature = "foo\"bar()V",
            basicBlocks = listOf(
                BasicBlock(
                    id = 0,
                    startOffset = 0,
                    endOffset = 4,
                    instructions = listOf(
                        InstructionInfo(0, "const/4", "v0", ""),
                        InstructionInfo(2, "if-eqz", "v0", "→ 0x8")
                    )
                ),
                BasicBlock(
                    id = 1,
                    startOffset = 4,
                    endOffset = 6,
                    instructions = listOf(InstructionInfo(4, "return-void", "", ""))
                ),
                BasicBlock(
                    id = 2,
                    startOffset = 8,
                    endOffset = 10,
                    instructions = listOf(InstructionInfo(8, "return-void", "", ""))
                )
            ),
            edges = listOf(
                CfgEdge(0, 2, EdgeType.CONDITIONAL_TRUE),
                CfgEdge(0, 1, EdgeType.CONDITIONAL_FALSE),
                CfgEdge(1, 1, EdgeType.EXCEPTION)
            ),
            instructionStats = emptyMap(),
            totalInstructions = 4,
            registerCount = 1
        )

        val dot = CfgDotExporter.toDot(method)

        assertTrue(dot.startsWith("digraph "))
        assertContains(dot, "bgcolor=\"#F5F7FA\"")
        assertContains(dot, "style=\"rounded,filled\"")
        assertContains(dot, "fillcolor=\"#FAFBFC\"")
        assertContains(dot, "BB0 -> BB2")
        assertContains(dot, "label=\"true\"")
        assertContains(dot, "color=\"#2E7D32\"")
        assertContains(dot, "BB0 -> BB1")
        assertContains(dot, "label=\"false\"")
        assertContains(dot, "color=\"#C62828\"")
        assertContains(dot, "style=\"dashed\"")
        assertContains(dot, "color=\"#EF6C00\"")
        assertContains(dot, "foo\\\"bar")
        assertContains(dot, "const/4")
        assertContains(dot, "BB0  ·  0x0")
        assertEquals("cfg_foo_bar.dot", CfgDotExporter.suggestedFileName(method))
    }
}
