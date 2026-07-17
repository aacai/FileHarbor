package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CodeFoldingTest {

    @Test
    fun detectImportBlock() {
        val lines = listOf(
            "package a.b",
            "import a.A",
            "import a.B",
            "",
            "class C {"
        )
        val regions = CodeFolding.detect(lines, EditorLanguage.Kotlin)
        assertTrue(regions.any { it.kind == FoldKind.Imports && it.startLine == 0 && it.endLine >= 2 })
    }

    @Test
    fun detectBlockComment() {
        val lines = listOf(
            "/* start",
            " * mid",
            " */",
            "fun x() {}"
        )
        val regions = CodeFolding.detect(lines, EditorLanguage.Kotlin)
        assertTrue(regions.any { it.kind == FoldKind.Comment && it.startLine == 0 && it.endLine == 2 })
    }

    @Test
    fun visibleLinesHidesCollapsedInterior() {
        val regions = listOf(FoldRegion(1, 4, FoldKind.Method))
        val visible = CodeFolding.visibleLines(6, regions, setOf(1))
        assertEquals(listOf(0, 1, 5), visible)
    }

    @Test
    fun viewportIdentityDoesNotAllocateMapping() {
        val vp = CodeFolding.viewport(1000, emptyList(), emptySet())
        assertEquals(1000, vp.visibleCount)
        assertEquals(500, vp.logicalAt(500))
        assertEquals(500, vp.visibleAt(500))
    }

    @Test
    fun viewportMapsCollapsedRegion() {
        val regions = listOf(FoldRegion(1, 4, FoldKind.Method))
        val vp = CodeFolding.viewport(6, regions, setOf(1))
        assertEquals(3, vp.visibleCount)
        assertEquals(0, vp.logicalAt(0))
        assertEquals(1, vp.logicalAt(1))
        assertEquals(5, vp.logicalAt(2))
        assertEquals(-1, vp.visibleAt(2))
        assertEquals(1, vp.nearestVisibleAtOrBefore(3))
    }

    @Test
    fun braceMethodFold() {
        val lines = listOf(
            "class A {",
            "  fun foo() {",
            "    val x = 1",
            "  }",
            "}"
        )
        val regions = CodeFolding.detect(lines, EditorLanguage.Kotlin)
        assertTrue(regions.any { it.startLine == 1 && it.endLine == 3 })
    }
}
