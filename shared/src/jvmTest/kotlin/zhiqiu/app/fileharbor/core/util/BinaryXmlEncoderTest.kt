package zhiqiu.app.fileharbor.core.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import java.io.File
import java.util.zip.ZipFile

class BinaryXmlEncoderTest {

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    @Test
    fun encodeProducesParseableBinaryXml() {
        val xml = """<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical">
    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="@string/app_name"
        android:textColor="#ff0000" />
</LinearLayout>"""
        val bytes = BinaryXmlEncoder.encodeXml(xml, apkPath = null)
        assertTrue(bytes.size > 50, "encodeXml 输出过小: ${bytes.size} 字节, hex=${bytes.toHex()}")

        val tmp = File.createTempFile("enc_", ".xml")
        try {
            tmp.writeBytes(bytes)
            val decoded = AndroidResourceDecoder.decodeBinaryXml(tmp, null)
            assertFalse(decoded.startsWith("Failed to decode"),
                "hex=${bytes.toHex()}\n解码失败: $decoded")
            assertTrue(decoded.contains("LinearLayout"), "缺少根元素: $decoded")
            assertTrue(decoded.contains("layout_width"), "缺少属性名: $decoded")
            assertTrue(decoded.contains("@string/app_name"), "引用未保留: $decoded")
            assertTrue(decoded.contains("#ff0000"), "颜色字面量未保留: $decoded")
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun encodeHandlesElementText() {
        val xml = """<?xml version="1.0" encoding="utf-8"?>
<resources xmlns:android="http://schemas.android.com/apk/res/android">
    <string name="hello">Hello World</string>
</resources>"""
        val bytes = BinaryXmlEncoder.encodeXml(xml, apkPath = null)
        assertTrue(bytes.size > 50, "encodeXml 输出过小: ${bytes.size} 字节, hex=${bytes.toHex()}")

        val tmp = File.createTempFile("enc_", ".xml")
        try {
            tmp.writeBytes(bytes)
            val decoded = AndroidResourceDecoder.decodeBinaryXml(tmp, null)
            assertFalse(decoded.startsWith("Failed to decode"),
                "hex=${bytes.toHex()}\n解码失败: $decoded")
            // apk-parser 的 CDATA 回调被注释，元素文本不会出现在解码结果里；至少结构应可解
            assertTrue(decoded.contains("resources"), "缺少根元素: $decoded")
            assertTrue(decoded.contains("hello"), "缺少 name 属性: $decoded")
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun decodeRestoresIntegerFlagsAsPlainNames() {
        val xml = """<?xml version="1.0" encoding="utf-8"?>
<activity xmlns:android="http://schemas.android.com/apk/res/android"
    android:configChanges="0x40000db0"
    android:windowSoftInputMode="0x12" />"""
        val bytes = BinaryXmlEncoder.encodeXml(xml, apkPath = null)
        val tmp = File.createTempFile("flags_", ".xml")
        try {
            tmp.writeBytes(bytes)
            val decoded = AndroidResourceDecoder.decodeBinaryXml(tmp, null)
            assertFalse(decoded.startsWith("Failed to decode"), "解码失败: $decoded")
            assertTrue(
                decoded.contains(
                    "configChanges=\"keyboard|keyboardHidden|orientation|screenLayout|screenSize|smallestScreenSize|fontScale\""
                ),
                "configChanges 应还原为明文: $decoded",
            )
            assertTrue(
                decoded.contains("windowSoftInputMode=\"adjustResize|stateHidden\""),
                "windowSoftInputMode 应还原为明文: $decoded",
            )
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun encodeUnknownRefWithApkThrows() {
        val apk = resolveTestApk() ?: run {
            println("SKIP: 未找到测试 APK，设置 APK_DECOMPILE_TEST_FILE 后重跑")
            return
        }
        val xml = """<?xml version="1.0" encoding="utf-8"?>
<TextView xmlns:android="http://schemas.android.com/apk/res/android"
    android:text="@string/__fo_missing_ref_never_exists__" />"""
        val ex = assertFailsWith<IllegalStateException> {
            BinaryXmlEncoder.encodeXml(xml, apkPath = apk.absolutePath)
        }
        assertTrue(
            ex.message.orEmpty().contains("@string/__fo_missing_ref_never_exists__"),
            "错误应带上未解析引用: ${ex.message}",
        )
    }

    @Test
    fun encodeKnownStringRefAsReferenceRoundTrip() {
        val apk = resolveTestApk() ?: run {
            println("SKIP: 未找到测试 APK，设置 APK_DECOMPILE_TEST_FILE 后重跑")
            return
        }
        val strings = ResourceIdResolver.resolveFromApk(apk.absolutePath)
            .values
            .filter { it.typeName == "string" }
            .distinctBy { it.entryName }
        assertTrue(strings.size >= 2, "样例 APK 至少需要 2 个 string 资源")
        val first = strings[0]
        val second = strings[1]

        val xml = """<?xml version="1.0" encoding="utf-8"?>
<TextView xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:text="@string/${first.entryName}" />"""

        val bytes = BinaryXmlEncoder.encodeXml(xml, apkPath = apk.absolutePath)
        // TYPE_REFERENCE = 0x01，出现在属性 Res_value 的 type 字节位置
        assertTrue(
            bytesContainsAttrType(bytes, type = 0x01),
            "有 apk 时应编码为 TYPE_REFERENCE(0x01)",
        )

        val table = ResourceIdResolver.getResourceTable(apk.absolutePath)
        assertNotNull(table)
        val tmp = File.createTempFile("enc_ref_", ".xml")
        try {
            tmp.writeBytes(bytes)
            val decoded = AndroidResourceDecoder.decodeBinaryXml(tmp, table)
            assertFalse(decoded.startsWith("Failed to decode"), "解码失败: $decoded")
            assertTrue(
                decoded.contains("@string/${first.entryName}"),
                "应解出符号引用 @string/${first.entryName}: $decoded",
            )

            // 手写换名后的 XML（避免 apk-parser 输出 xmlns:null 无法再被 DOM 解析）
            val edited = """<?xml version="1.0" encoding="utf-8"?>
<TextView xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:text="@string/${second.entryName}" />"""
            val bytes2 = BinaryXmlEncoder.encodeXml(edited, apkPath = apk.absolutePath)
            assertTrue(bytesContainsAttrType(bytes2, type = 0x01))
            tmp.writeBytes(bytes2)
            val decoded2 = AndroidResourceDecoder.decodeBinaryXml(tmp, table)
            assertTrue(
                decoded2.contains("@string/${second.entryName}"),
                "换名后应解出 @string/${second.entryName}: $decoded2",
            )
            assertFalse(
                decoded2.contains("@string/${first.entryName}"),
                "不应再保留旧引用 @string/${first.entryName}: $decoded2",
            )

            val id1 = ResourceIdResolver.findResourceIdByName(apk.absolutePath, "string", first.entryName)
            val id2 = ResourceIdResolver.findResourceIdByName(apk.absolutePath, "string", second.entryName)
            assertNotNull(id1)
            assertNotNull(id2)
            assertEquals(id1, first.resourceId)
            assertEquals(id2, second.resourceId)
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun decodeManifestWithArscShowsSymbolicStringRefs() {
        val apk = resolveTestApk() ?: run {
            println("SKIP: 未找到测试 APK，设置 APK_DECOMPILE_TEST_FILE 后重跑")
            return
        }
        val table = ResourceIdResolver.getResourceTable(apk.absolutePath)
        assertNotNull(table)
        val tmp = File.createTempFile("manifest_", ".xml")
        try {
            ZipFile(apk).use { zip ->
                val entry = zip.getEntry("AndroidManifest.xml")
                assertNotNull(entry)
                tmp.writeBytes(zip.getInputStream(entry).readBytes())
            }
            val decoded = AndroidResourceDecoder.decodeBinaryXml(tmp, table)
            assertFalse(decoded.startsWith("Failed to decode"), "解码失败: $decoded")
            // 有 arsc 时应出现 @type/name，而不是 resourceId:0x… 或纯 hex
            assertFalse(decoded.contains("resourceId:0x"), "不应残留 resourceId:0x: $decoded")
            val hasSymbolic = Regex("""@[a-zA-Z]+/[A-Za-z0-9_.]+""").containsMatchIn(decoded)
            assertTrue(hasSymbolic, "Manifest 应含 @type/name 引用: $decoded")
        } finally {
            tmp.delete()
        }
    }

    /**
     * 粗扫 AXML：在 20 字节属性结构中查找 dataType==type 的 Res_value
     * （attribute: ns,name,raw,size,res0,dataType,data）。
     */
    private fun bytesContainsAttrType(bytes: ByteArray, type: Int): Boolean {
        var i = 0
        while (i + 20 <= bytes.size) {
            // Res_value 起始于属性偏移 +12：size(u16), res0(u8), dataType(u8), data(u32)
            val size = (bytes[i + 12].toInt() and 0xff) or ((bytes[i + 13].toInt() and 0xff) shl 8)
            val dataType = bytes[i + 15].toInt() and 0xff
            if (size == 8 && dataType == type) return true
            i++
        }
        return false
    }

    private fun resolveTestApk(): File? {
        System.getenv("APK_DECOMPILE_TEST_FILE")?.let { File(it).takeIf { f -> f.isFile } }?.let { return it }
        val candidates = listOf(
            File("/tmp/fo_decompile_sample.apk"),
            File(System.getProperty("user.home"), "Downloads/fo_decompile_sample.apk"),
        )
        return candidates.firstOrNull { it.isFile }
    }
}
