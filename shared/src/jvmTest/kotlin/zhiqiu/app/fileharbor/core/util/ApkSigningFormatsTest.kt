package zhiqiu.app.fileharbor.core.util

import com.android.apksig.ApkVerifier
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import zhiqiu.app.fileharbor.data.KeystoreInfo
import zhiqiu.app.fileharbor.data.KeystoreType
import java.io.File
import java.math.BigInteger
import java.nio.file.Files
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.util.Date
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ApkSigningFormatsTest {
    @Test
    fun signsUsingJksBksAndPk8WithX509() {
        val directory = Files.createTempDirectory("fileharbor-signing-test-").toFile()
        try {
            val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
            val now = System.currentTimeMillis()
            val subject = X500Name("CN=FileHarbor test")
            val cert = JcaX509CertificateConverter().getCertificate(
                JcaX509v3CertificateBuilder(
                    subject, BigInteger.ONE, Date(now - 60_000), Date(now + 86_400_000), subject, pair.public,
                ).build(JcaContentSignerBuilder("SHA256withRSA").build(pair.private)),
            )
            val apk = File(directory, "unsigned.apk")
            val manifest = """<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="test.fileharbor"><uses-sdk android:minSdkVersion="28" /><application /></manifest>"""
            ZipOutputStream(apk.outputStream()).use { zip ->
                zip.putNextEntry(ZipEntry("AndroidManifest.xml"))
                zip.write(BinaryXmlEncoder.encodeXml(manifest))
                zip.closeEntry()
            }
            val password = "test-password"
            for (type in listOf(KeystoreType.JKS, KeystoreType.BKS, KeystoreType.PK8_PEM)) {
                val keyFile = File(directory, type.name)
                val info = if (type == KeystoreType.PK8_PEM) {
                    keyFile.writeBytes(pair.private.encoded)
                    val certificate = File(directory, "certificate.x509").apply { writeBytes(cert.encoded) }
                    KeystoreInfo(type.name, type.name, keyFile.path, "test", "", "", type = type,
                        certificatePath = certificate.path)
                } else {
                    val store = if (type == KeystoreType.JKS) KeyStore.getInstance("JKS")
                                else KeyStore.getInstance("BKS", BouncyCastleProvider())
                    store.load(null, password.toCharArray())
                    store.setKeyEntry("test", pair.private, password.toCharArray(), arrayOf(cert))
                    keyFile.outputStream().use { store.store(it, password.toCharArray()) }
                    if (type == KeystoreType.JKS) {
                        assertContentEquals(pair.private.encoded, JksKeyReader.read(keyFile, "test", password, password).privateKey.encoded)
                        assertFailsWith<IllegalStateException> { JksKeyReader.read(keyFile, "test", password, "wrong") }
                    }
                    KeystoreInfo(type.name, type.name, keyFile.path, "test", password, password, type = type)
                }
                val signed = File(directory, "${type.name}.apk")
                ApkSigner.signApk(apk.path, signed.path, info, false, true, false)
                val result = ApkVerifier.Builder(signed).setMinCheckedPlatformVersion(28).build().verify()
                assertTrue(result.isVerifiedUsingV2Scheme && result.isVerified, "${type.name}: ${result.errors}")
                assertContentEquals(cert.encoded, result.signerCertificates.single().encoded)
            }
        } finally {
            directory.deleteRecursively()
        }
    }
}
