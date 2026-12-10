package zhiqiu.app.fileharbor.core.util

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import org.jf.smali.Smali
import org.jf.smali.SmaliOptions

class AndroidRecompileGuardTest {
    @Test
    fun xmlKeepsTypedValuesAndNumericStrings() {
        val initial = """<root enabled="true" size="16dp" title="123"/>"""
        val original = BinaryXmlEncoder.encodeXml(initial)
        val bytes = ByteBuffer.wrap(original).order(ByteOrder.LITTLE_ENDIAN)
        val start = firstAttribute(original)
        bytes.put(start + 15, 0x12)
        bytes.putInt(start + 16, -1)
        bytes.put(start + 20 + 15, 0x05)
        bytes.putInt(start + 20 + 16, 0x1001)
        val changed = BinaryXmlEncoder.encodeXml(
            """<root enabled="false" size="24dp" title="456"/>""", originalBytes = original,
        )
        val values = ByteBuffer.wrap(changed).order(ByteOrder.LITTLE_ENDIAN)
        val offset = firstAttribute(changed)
        assertEquals(0x12, values.get(offset + 15).toInt())
        assertEquals(0, values.getInt(offset + 16))
        assertEquals(0x05, values.get(offset + 35).toInt())
        assertEquals(0x1801, values.getInt(offset + 36))
        assertEquals(0x03, values.get(offset + 55).toInt())

        val apk = File.createTempFile("typed-xml-", ".apk")
        try {
            ZipOutputStream(apk.outputStream()).use { zip ->
                zip.putNextEntry(ZipEntry("res/layout/test.xml"))
                zip.write(original)
                zip.closeEntry()
            }
            val before = apk.readBytes()
            val result = ApkXmlRecompiler.recompile(
                apk.path, "res/layout/test.xml", """<root enabled="maybe" size="24dp" title="456"/>""",
                resign = false,
            )
            assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("enabled"))
            assertContentEquals(before, apk.readBytes())
        } finally {
            apk.delete()
        }
    }

    @Test
    fun rejectsManifestFlagTyposEvenWhenOldApkStoredThemAsStrings() {
        val originalText = """<activity xmlns:a="http://schemas.android.com/apk/res/android" a:windowSoftInputMode="stateHidden|adjustNothing" legacy="stateHidden|adjustNothing"/>"""
        val original = BinaryXmlEncoder.encodeXml(originalText)
        val buffer = ByteBuffer.wrap(original).order(ByteOrder.LITTLE_ENDIAN)
        val start = firstAttribute(original)
        val originalTyped = listOf(start, start + 20).single { buffer.get(it + 15).toInt() == 0x11 }
        val originalString = listOf(start, start + 20).single { buffer.get(it + 15).toInt() == 3 }
        buffer.put(originalTyped + 15, 3)
        buffer.putInt(originalTyped + 16, buffer.getInt(originalString + 16))
        val misspelled = originalText.replace("adjustNothing", "adjustNothig")
        assertFailsWith<IllegalStateException> {
            BinaryXmlEncoder.encodeXml(misspelled, originalBytes = original)
        }
        val fixed = BinaryXmlEncoder.encodeXml(originalText, originalBytes = original)
        assertEquals(0x11, ByteBuffer.wrap(fixed).get(firstAttribute(fixed) + 15).toInt())
        assertFailsWith<IllegalStateException> {
            BinaryXmlEncoder.encodeXml(originalText.replace("stateHidden|adjustNothing", "stateHidden|stateVisible"))
        }
        assertFailsWith<IllegalStateException> {
            BinaryXmlEncoder.encodeXml(originalText.replace("windowSoftInputMode", "configChanges"))
        }
    }

    @Test
    fun validatesBeforeCommittingAndLeavesArchiveIntactIfSigningFails() {
        val path = "AndroidManifest.xml"
        val beforeText = """<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="test.app"><application android:label="before" /></manifest>"""
        val afterText = beforeText.replace("before", "after")
        val apk = File.createTempFile("archive-update-", ".apk")
        try {
            ZipOutputStream(apk.outputStream()).use { zip ->
                zip.putNextEntry(ZipEntry(path))
                zip.write(BinaryXmlEncoder.encodeXml(beforeText))
                zip.closeEntry()
            }
            val before = apk.readBytes()
            ApkXmlRecompiler.validate(apk.path, path, afterText).getOrThrow()
            assertContentEquals(before, apk.readBytes())
            val locked = zhiqiu.app.fileharbor.data.KeystoreInfo("locked", "locked", "", "", "", "", locked = true)
            assertTrue(ApkXmlRecompiler.recompile(apk.path, path, afterText, keystore = locked).isFailure)
            assertContentEquals(before, apk.readBytes())
            ApkXmlRecompiler.recompile(apk.path, path, afterText, resign = false).getOrThrow()
            val bytes = java.util.zip.ZipFile(apk).use { zip ->
                zip.getInputStream(zip.getEntry(path)).use { it.readBytes() }
            }
            assertTrue(AndroidResourceDecoder.decodeBinaryXml(bytes, null).contains("after"))
        } finally {
            apk.delete()
        }
    }

    @Test
    fun arscValidatesTypedValuesAndAddsNumericTextAsAString() {
        val strings = BinaryXmlEncoder.encodeStringPool(listOf("123"))
        val packageSize = 288 + 24 + 2 * 16
        val buffer = ByteBuffer.allocate(12 + strings.size + packageSize).order(ByteOrder.LITTLE_ENDIAN)
        buffer.putShort(2).putShort(12).putInt(buffer.capacity()).putInt(1).put(strings)
        val pkg = buffer.position()
        buffer.putShort(0x200).putShort(288).putInt(packageSize).putInt(0x7f)
        buffer.position(pkg + 288)
        buffer.putShort(0x201).putShort(20).putInt(24 + 2 * 16)
        buffer.put(1).put(2).putShort(0).putInt(2).putInt(24)
        buffer.putShort(0).putShort(4)
        buffer.putShort(8).putShort(0).putInt(0).putShort(8).put(0).put(0x12).putInt(-1)
        buffer.putShort(8).putShort(0).putInt(1).putShort(8).put(0).put(3).putInt(0)
        val file = File.createTempFile("guard-", ".arsc")
        try {
            file.writeBytes(buffer.array())
            val bad = ArscBinaryEditor.applyEdits(file.path, listOf(
                ArscBinaryEditor.Edit(0x7f010001, "123", "456"),
                ArscBinaryEditor.Edit(0x7f010000, "true", "maybe"),
            ))
            assertTrue(bad.isFailure)
            assertContentEquals(buffer.array(), file.readBytes())
            ArscBinaryEditor.applyEdits(file.path, listOf(
                ArscBinaryEditor.Edit(0x7f010001, "123", "456"),
                ArscBinaryEditor.Edit(0x7f010000, "true", "false"),
            )).getOrThrow()
            val saved = ByteBuffer.wrap(file.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
            val values = 12 + saved.getInt(16) + 288 + 24
            assertEquals(0x12, saved.get(values + 11).toInt())
            assertEquals(0, saved.getInt(values + 12))
            assertEquals(3, saved.get(values + 27).toInt())
            assertEquals(1, saved.getInt(values + 28))
        } finally {
            file.delete()
        }
    }

    @Test
    fun smaliCannotReplaceADifferentClass() {
        val source = File.createTempFile("class-", ".smali")
        val dex = File.createTempFile("class-", ".dex")
        try {
            val content = ".class public Ltest/Original;\n.super Ljava/lang/Object;\n"
            source.writeText(content)
            val options = SmaliOptions().apply { outputDexFile = dex.path }
            assertTrue(Smali.assemble(options, source.path))
            val before = dex.readBytes()
            val failure = assertFailsWith<IllegalStateException> {
                DexParser.saveSmaliToDex(dex, "test.Original", content.replace("Original", "Other"))
            }
            assertTrue(failure.message.orEmpty().contains("Ltest/Original;"))
            assertContentEquals(before, dex.readBytes())
        } finally {
            DexParser.clearDexEditContext(dex.absolutePath)
            source.delete()
            dex.delete()
        }
    }

    private fun firstAttribute(bytes: ByteArray): Int {
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        var offset = 8
        while (offset < bytes.size) {
            if (buffer.getShort(offset).toInt() == 0x102) return offset + 36
            offset += buffer.getInt(offset + 4)
        }
        error("No XML element")
    }
}
