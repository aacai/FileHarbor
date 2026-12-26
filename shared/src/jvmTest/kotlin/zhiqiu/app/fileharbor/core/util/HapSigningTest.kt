package zhiqiu.app.fileharbor.core.util

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class HapSigningTest {

    private fun createUnsignedHap(dir: File, name: String): File {
        val file = File(dir, name)
        ZipOutputStream(file.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("module.json5"))
            zip.write("{\"app\":{\"bundleName\":\"com.example.demo\"}}".encodeToByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("ets/entry.abc"))
            zip.write(ByteArray(2048) { (it % 251).toByte() })
            zip.closeEntry()
        }
        return file
    }

    @Test
    fun signAndVerifyHapSignatureDetails() {
        val dir = File(System.getProperty("java.io.tmpdir"), "hap_sign_test_${System.nanoTime()}")
        assertTrue(dir.mkdirs())
        val unsigned = createUnsignedHap(dir, "demo-unsigned.hap")
        val signed = File(dir, "demo-sign.hap")
        val resigned = File(dir, "demo-resign.hap")

        assertFalse(HapSigner.isHapSigned(unsigned.absolutePath))

        HapSigner.signHap(unsigned.absolutePath, signed.absolutePath, keystoreInfo = null)

        assertTrue(HapSigner.isHapSigned(signed.absolutePath))
        val details = HapSigner.getHapSignatureDetails(signed.absolutePath)
        assertNotNull(details)
        assertEquals("HAP V3", details.hapScheme)
        assertTrue(details.v3Signed)
        assertEquals(1, details.certificates.size)
        assertTrue(details.certificates[0].subjectDn.isNotBlank())
        assertEquals(64, details.certificates[0].sha256Fingerprint.length)
        val fingerprints = HapSigner.getHapCertFingerprints(signed.absolutePath)
        assertNotNull(fingerprints)
        assertEquals(details.certificates[0].sha256Fingerprint, fingerprints)

        // 签名块插入后 ZIP 仍应可被标准 ZipFile 正常读取
        ZipFile(signed).use { zip ->
            assertNotNull(zip.getEntry("module.json5"))
            assertNotNull(zip.getEntry("ets/entry.abc"))
        }

        // 对已签名 HAP 再次签名：应剥离旧签名块并保留有效 ZIP
        HapSigner.signHap(signed.absolutePath, resigned.absolutePath, keystoreInfo = null)
        assertTrue(HapSigner.isHapSigned(resigned.absolutePath))
        assertNotNull(HapSigner.getHapSignatureDetails(resigned.absolutePath))
        ZipFile(resigned).use { zip ->
            assertNotNull(zip.getEntry("module.json5"))
        }
    }
}
