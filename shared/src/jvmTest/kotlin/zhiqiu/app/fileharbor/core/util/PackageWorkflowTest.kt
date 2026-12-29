package zhiqiu.app.fileharbor.core.util

import java.io.File
import java.nio.file.Files
import java.util.zip.*
import kotlin.test.*

class PackageWorkflowTest {
    @Test fun previewAndReplace() {
        val dir = Files.createTempDirectory("fh-workflow").toFile()
        try {
            val input = File(dir, "Calculator.smali").apply {
                writeText(""".class public Ldemo/Calculator;
.super Ljava/lang/Object;
.method public static add(II)I
    .registers 3
    add-int v0, p0, p1
    return v0
.end method
""")
            }
            val source = PackageWorkflow.javaPreview(input, dir).readText()
            assertTrue("add(" in source && "+" in source, source)
            val hap = File(dir, "sample.hap")
            ZipOutputStream(hap.outputStream()).use {
                for (name in listOf("module.json", "res/demo.txt")) {
                    it.putNextEntry(ZipEntry(name))
                    it.write("original".toByteArray())
                    it.closeEntry()
                }
            }
            val original = hap.readBytes()
            val result = PackageWorkflow.replaceHapEntry(hap, "res/demo.txt", input)
            ZipFile(result).use {
                assertEquals(input.readText(), it.getInputStream(it.getEntry("res/demo.txt")).reader().readText())
                assertEquals("original", it.getInputStream(it.getEntry("module.json")).reader().readText())
            }
            assertFails { PackageWorkflow.replaceHapEntry(hap, "res/demo.txt", input) }
            assertContentEquals(original, hap.readBytes())
        } finally { dir.deleteRecursively() }
    }
}
