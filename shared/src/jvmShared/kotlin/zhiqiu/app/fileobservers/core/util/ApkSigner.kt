package zhiqiu.app.fileobservers.core.util

import com.android.apksig.ApkSigner as AndroidApkSigner
import com.android.apksig.ApkSigner.SignerConfig
import com.android.apksig.ApkVerifier
import zhiqiu.app.fileobservers.data.KeystoreInfo
import zhiqiu.app.fileobservers.data.KeystoreType
import java.io.File
import java.io.FileInputStream
import java.util.zip.ZipFile
import java.security.KeyFactory
import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.PKCS8EncodedKeySpec
import kotlin.io.encoding.Base64

actual object ApkSigner {

    private const val DEFAULT_PK8_BASE64 = "MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQDWkxkE3sYLJLHtx2Lg2dglPj7NbOsd4v8GjKjovKjNa9N4bqcKp2zmDrsPmTVZ/9k+d6lD5+g9S2S45P6i0+ZW8eJnqBu/sjC1eMIEQ75Mchi4RvUhFYbwOKFOicK+OH+Ovs+PysPaHuMwyeqT0KfD3ErzUCINUAgHMuCAlxfuagUzWeamlOwss/KEoKRmyHqU2DsxCTpnNy4vZBLAbm1C8VgY3/4DgcwM1ETabN3DuCRYGUgBsyVkE0+/3pjJKHdI2/VnalQNgVTIu8oHueJHVTMRxGua92/e7MyOaefIotCOeCYglD+Zcn08BP5ymR2Z35uuOKCyF3+jHVtq/ukfAgEDAoIBAQCPDLtYlIQHbcvz2kHrO+VuKX8znfIT7KoEXcXwfcXeR+JQScSxxPNECdIKZiORVTt++nDX7/Ao3O3QmKnB4pmPS+xFGr0qdssjpdatgn7doWXQL04WDln1exY0W9cpev+0fzUKhy08FJd12/G34G/X6DH3isFeNVqvd0BVug/0RXWihnmONcUztAJ25E5YNqHadWSt+vU4pJOpvxDyE6ZXrBIpHBvlaZf8atJ7maf8iXfSZUzrqnx1O5zaTGRnGo7o/UdrfuLDfpVXnXBEHm+rk6QTq2ZKyZj6JZQ/K1LB+cXqZO9KG8oBSecXohQBeJYIDEikB9xHdsvelr1MoYR7AoGBAOrAmRccm5UnjAe/npdFGIVXkXaep7Ur9rqT4NaoSMSnDRim6Kii2lNoZ2szvvKYuxRNmvi1u60iRvQsLM10duqyG+FKdx+S5632ALWTKvdH97l3VYcRCrDYAyMYdotYavF8bcT9QKgYHoWHb18KLL27A4afIXmrVXCnWXp1e2GbAoGBAOn+9xk0qK83mecSq5edXgJ1lq2NaRVmSZYc5KKtCC8YYiQ0TSuIiRSpzJ3tR28wLtxO5lvqd72R8vBMPzS6CbY5RCj7tOBVW8bPTuwOYUN+AAN87csZvlmPsUsXMmBNQTYycvo0Keh/ZR0RIoFmN37SyagZC1ybj90t4cUCkUDNAoGBAJyAZg9oZ7jFCAUqabouEFjlC6RpxSNypHxileRwMIMaCLsZ8HBskYzwRPIif0xl0g2JEfsj0nNsL01yyIj4T0chZ+uG+hUMmnP5Vc5iHKTapSZPjloLXHXlV2y6+bI68fZS89io1cVlaa5aSj9cHdPSAlm/a6ZyOPXE5lGjp5ZnAoGBAJv/T2YjGx96ZpoMcmUTlAGjuckI8Lju27lomGxzWsoQQW14M3JbBg3GiGlI2kogHz2J7ufxpSkL90rdf3h8Bnl7gsX9I0A459nfifK0QNepVVeonodmfuZfy4dkzEAzgM7MTKbNcUWqQ2i2FwDuz6nh28VmB5MSX+jJQS4BtiszAoGAYyqt2RrdpGLZlaZyYlsFzalGIfTpWXPuj5ot63Ghwawb0xoN1qKJdYcbanvrblVhtKEsYKOkae96d1grNcf4Vbm3bMrPwHdIRf6pRS+x46mMBfuap1JoGcXESY4NwdsbpYo71PuBgykeNHaO2nq0BYcm/RyNFHuJZd+PFfOevDc="

    private const val DEFAULT_PEM_BASE64 = "LS0tLS1CRUdJTiBDRVJUSUZJQ0FURS0tLS0tCk1JSUVxRENDQTVDZ0F3SUJBZ0lKQUpOdXJMNEg4Z0hmTUEwR0NTcUdTSWIzRFFFQkJRVUFNSUdVTVFzd0NRWUQKVlFRR0V3SlZVekVUTUJFR0ExVUVDQk1LUTJGc2FXWnZjbTVwWVRFV01CUUdBMVVFQnhNTlRXOTFiblJoYVc0ZwpWbWxsZHpFUU1BNEdBMVVFQ2hNSFFXNWtjbTlwWkRFUU1BNEdBMVVFQ3hNSFFXNWtjbTlwWkRFUU1BNEdBMVVFCkF4TUhRVzVrY205cFpERWlNQ0FHQ1NxR1NJYjNEUUVKQVJZVFlXNWtjbTlwWkVCaGJtUnliMmxrTG1OdmJUQWUKRncwd09EQXlNamt3TVRNek5EWmFGdzB6TlRBM01UY3dNVE16TkRaYU1JR1VNUXN3Q1FZRFZRUUdFd0pWVXpFVApNQkVHQTFVRUNCTUtRMkZzYVdadmNtNXBZVEVXTUJRR0ExVUVCeE1OVFc5MWJuUmhhVzRnVm1sbGR6RVFNQTRHCkExVUVDaE1IUVc1a2NtOXBaREVRTUE0R0ExVUVDeE1IUVc1a2NtOXBaREVRTUE0R0ExVUVBeE1IUVc1a2NtOXAKWkRFaU1DQUdDU3FHU0liM0RRRUpBUllUWVc1a2NtOXBaRUJoYm1SeWIybGtMbU52YlRDQ0FTQXdEUVlKS29aSQpodmNOQVFFQkJRQURnZ0VOQURDQ0FRZ0NnZ0VCQU5hVEdRVGV4Z3Nrc2UzSFl1RFoyQ1UrUHMxczZ4M2kvd2FNCnFPaThxTTFyMDNodXB3cW5iT1lPdXcrWk5Wbi8yVDUzcVVQbjZEMUxaTGprL3FMVDVsYng0bWVvRzcreU1MVjQKd2dSRHZreHlHTGhHOVNFVmh2QTRvVTZKd3I0NGY0Nit6NC9LdzlvZTR6REo2cFBRcDhQY1N2TlFJZzFRQ0FjeQo0SUNYRis1cUJUTlo1cWFVN0N5ejhvU2dwR2JJZXBUWU96RUpPbWMzTGk5a0VzQnViVUx4V0JqZi9nT0J6QXpVClJOcHMzY080SkZnWlNBR3pKV1FUVDcvZW1Na29kMGpiOVdkcVZBMkJWTWk3eWdlNTRrZFZNeEhFYTVyM2I5N3MKekk1cDU4aWkwSTU0SmlDVVA1bHlmVHdFL25LWkhabmZtNjQ0b0xJWGY2TWRXMnIrNlI4Q0FRT2pnZnd3Z2ZrdwpIUVlEVlIwT0JCWUVGRWhaQUZZOUp5eEdyaEdHQmFSMEdhd0p5b3dSTUlISkJnTlZIU01FZ2NFd2diNkFGRWhaCkFGWTlKeXhHcmhHR0JhUjBHYXdKeW93Um9ZR2FwSUdYTUlHVU1Rc3dDUVlEVlFRR0V3SlZVekVUTUJFR0ExVUUKQ0JNS1EyRnNhV1p2Y201cFlURVdNQlFHQTFVRUJ4TU5UVzkxYm5SaGFXNGdWbWxsZHpFUU1BNEdBMVVFQ2hNSApRVzVrY205cFpERVFNQTRHQTFVRUN4TUhRVzVrY205cFpERVFNQTRHQTFVRUF4TUhRVzVrY205cFpERWlNQ0FHCkNTcUdTSWIzRFFFSkFSWVRZVzVrY205cFpFQmhibVJ5YjJsa0xtTnZiWUlKQUpOdXJMNEg4Z0hmTUF3R0ExVWQKRXdRRk1BTUJBZjh3RFFZSktvWklodmNOQVFFRkJRQURnZ0VCQUhxdmxvenJVTVJCQlZFWTBOcXJyd0ZiaW5aYQpKNmNWb3NLMFR5SVVGZi9hemdNSldyK2tMZmNIQ0hKc0lHbmx3MjdkcmdRQXZpbEZMQWhMd242Mm9YNnNuYjRZCkxDQk9zVk1SOUZYWUpMWlcyK1RjSWtDUkxYV0cvb2lWSFFHby9yV3VXa0pnVTEzNE5ERUZKQ0pHakRiaUxDcGUKK1pUV0hkY3dhdVRKOXBVYm84RXZIUmtVM2NZZkdtTGFMZmduOWdQK3BXQTdMRlFOdlh3Qm5EYTZzcHBDY2NFWAozMUk4MjhYemdYcEo0TyttREwxL2RCZCtlazhaUFVQMElnZHlabTVNVFlQaHZWcUdDSHp6VHkzc0llSkZ5bXdyCnNCYm1nMk9BVU5MRU1PNm53bW9jU2ROMkNsaXJmeHFDekpPTFNERTRReVM5QkFINkVoWTZVRmNPYUUwPQotLS0tLUVORCBDRVJUSUZJQ0FURS0tLS0tCg=="

    actual fun isApkSigned(apkPath: String): Boolean {
        return runCatching { verifyContainerAware(apkPath)?.isVerified == true }.getOrDefault(false)
    }

    actual fun getApkCertFingerprints(apkPath: String): String? {
        return runCatching {
            val result = verifyContainerAware(apkPath) ?: return null
            result.signerCertificates
                .map { cert ->
                    val md = MessageDigest.getInstance("SHA-256")
                    md.digest(cert.encoded).joinToString("") { "%02x".format(it) }
                }
                .sorted()
                .joinToString()
        }.getOrNull()
    }

    actual fun getApkSignatureDetails(apkPath: String): ApkSignatureDetails? {
        return runCatching {
            val result = verifyContainerAware(apkPath) ?: return null
            if (!result.isVerified) return null

            val certificates = result.signerCertificates.map { cert ->
                val sha256 = MessageDigest.getInstance("SHA-256")
                    .digest(cert.encoded)
                    .joinToString("") { "%02x".format(it) }
                ApkCertDetails(
                    subjectDn = cert.subjectX500Principal.name,
                    issuerDn = cert.issuerX500Principal.name,
                    sha256Fingerprint = sha256,
                    notBefore = cert.notBefore.toString(),
                    notAfter = cert.notAfter.toString(),
                )
            }

            ApkSignatureDetails(
                v1Signed = result.v1SchemeSigners.isNotEmpty(),
                v2Signed = result.v2SchemeSigners.isNotEmpty(),
                v3Signed = result.v3SchemeSigners.isNotEmpty(),
                certificates = certificates,
            )
        }.getOrNull()
    }

    /**
     * 容器（.apks/.xapk）解压出内部所有 .apk 到临时目录；单 APK 直接返回。
     * 返回（文件列表, 临时目录?）；临时目录在使用后清理。
     */
    private fun resolveApkFiles(apkPath: String): Pair<List<File>, File?> {
        val file = File(apkPath)
        if (!file.exists()) return emptyList<File>() to null
        val ext = file.extension.lowercase()
        if (ext != "apks" && ext != "xapk") return listOf(file) to null
        val dir = File(System.getProperty("java.io.tmpdir"), "apksig_extract_" + System.nanoTime())
        if (!dir.mkdirs()) return emptyList<File>() to null
        val out = mutableListOf<File>()
        try {
            ZipFile(file).use { zip ->
                for (entry in zip.entries()) {
                    if (entry.isDirectory) continue
                    if (entry.name.lowercase().endsWith(".apk")) {
                        val target = File(dir, File(entry.name).name)
                        zip.getInputStream(entry).use { input -> target.outputStream().use { input.copyTo(it) } }
                        out.add(target)
                    }
                }
            }
        } catch (t: Throwable) {
            dir.deleteRecursively()
            return emptyList<File>() to null
        }
        if (out.isEmpty()) {
            dir.deleteRecursively()
            return emptyList<File>() to null
        }
        return out to dir
    }

    private fun verifyContainerAware(apkPath: String): ApkVerifier.Result? {
        val (files, tempDir) = resolveApkFiles(apkPath)
        try {
            if (files.isEmpty()) return null
            // apksig 旧版本无 setApkFiles：逐 APK 单独验签，拆分包各文件共用同一签名
            val results = files.map { ApkVerifier.Builder(it).build().verify() }
            if (results.any { !it.isVerified }) return null
            return results.first()
        } catch (t: Throwable) {
            return null
        } finally {
            tempDir?.deleteRecursively()
        }
    }

    actual fun signApk(
        inputApk: String,
        outputApk: String,
        keystoreInfo: KeystoreInfo?,
        v1SigningEnabled: Boolean,
        v2SigningEnabled: Boolean,
        v3SigningEnabled: Boolean
    ) {
        val input = File(inputApk)
        val output = File(outputApk)
        val signerConfig = if (keystoreInfo != null && keystoreInfo.type == KeystoreType.PK8_PEM) {
            createPk8PemSignerConfig(keystoreInfo)
        } else if (keystoreInfo != null) {
            createJksSignerConfig(keystoreInfo)
        } else {
            createDefaultSignerConfig()
        }

        val builder = AndroidApkSigner.Builder(listOf(signerConfig))
            .setInputApk(input)
            .setOutputApk(output)
            .setV1SigningEnabled(v1SigningEnabled)
            .setV2SigningEnabled(v2SigningEnabled)
            .setV3SigningEnabled(v3SigningEnabled)
            .setMinSdkVersion(21)

        builder.build().sign()
    }

    actual fun importKeystore(
        sourcePath: String,
        id: String,
        name: String,
        alias: String,
        storePassword: String,
        keyPassword: String
    ): KeystoreInfo? {
        return runCatching {
            val sourceFile = File(sourcePath)
            val keyStore = KeyStore.getInstance("JKS")
            keyStore.load(FileInputStream(sourceFile), storePassword.toCharArray())
            val entry = keyStore.getEntry(alias, KeyStore.PasswordProtection(keyPassword.toCharArray()))
            if (entry is KeyStore.PrivateKeyEntry) {
                KeystoreInfo(
                    id = id,
                    name = name,
                    filePath = sourceFile.absolutePath,
                    alias = alias,
                    storePassword = storePassword,
                    keyPassword = keyPassword,
                    type = KeystoreType.JKS
                )
            } else null
        }.getOrNull()
    }

    private fun createDebugSignerConfig(): SignerConfig {
        val keyStore = KeyStore.getInstance("JKS")
        val debugKs = createDebugKeystore()
        keyStore.load(FileInputStream(debugKs), "android".toCharArray())
        val entry = keyStore.getEntry("androiddebugkey", KeyStore.PasswordProtection("android".toCharArray()))
        val privateKey = (entry as KeyStore.PrivateKeyEntry).privateKey
        val cert = entry.certificate as X509Certificate
        return SignerConfig.Builder("debug", privateKey, listOf(cert)).build()
    }

    private fun createDefaultSignerConfig(): SignerConfig {
        val keyBytes = Base64.decode(DEFAULT_PK8_BASE64)
        val privateKey = KeyFactory.getInstance("RSA")
            .generatePrivate(PKCS8EncodedKeySpec(keyBytes))
        val certBytes = Base64.decode(DEFAULT_PEM_BASE64)
        val cert = CertificateFactory.getInstance("X.509")
            .generateCertificate(certBytes.inputStream()) as X509Certificate

        return SignerConfig.Builder("testkey", privateKey, listOf(cert)).build()
    }

    private fun createJksSignerConfig(info: KeystoreInfo): SignerConfig {
        val keyStore = KeyStore.getInstance("JKS")
        val ksFile = File(info.filePath)
        keyStore.load(FileInputStream(ksFile), info.storePassword.toCharArray())
        val entry = keyStore.getEntry(info.alias, KeyStore.PasswordProtection(info.keyPassword.toCharArray()))
        val privateKey = (entry as KeyStore.PrivateKeyEntry).privateKey
        val cert = entry.certificate as X509Certificate
        return SignerConfig.Builder(info.alias, privateKey, listOf(cert)).build()
    }

    private fun createPk8PemSignerConfig(info: KeystoreInfo): SignerConfig {
        val pk8File = File(info.filePath)
        val pemFile = File(info.filePath.removeSuffix(".pk8") + ".pem")
        val keyBytes = pk8File.readBytes()
        val privateKey = KeyFactory.getInstance("RSA")
            .generatePrivate(PKCS8EncodedKeySpec(keyBytes))
        val cert = CertificateFactory.getInstance("X.509")
            .generateCertificate(pemFile.inputStream()) as X509Certificate
        return SignerConfig.Builder(info.alias, privateKey, listOf(cert)).build()
    }

    private fun createDebugKeystore(): File {
        val debugKs = File(System.getProperty("user.home"), ".android/debug.keystore")
        if (!debugKs.exists()) {
            debugKs.parentFile?.mkdirs()
            val cmd = listOf(
                "keytool", "-genkeypair", "-v",
                "-keystore", debugKs.absolutePath,
                "-storepass", "android",
                "-alias", "androiddebugkey",
                "-keypass", "android",
                "-keyalg", "RSA",
                "-keysize", "2048",
                "-validity", "10000",
                "-dname", "CN=Android Debug,O=Android,C=US"
            )
            ProcessBuilder(cmd).start().waitFor()
        }
        return debugKs
    }

    fun copyKeystoreToInternal(sourcePath: String, id: String): String {
        val sourceFile = File(sourcePath)
        val destDir = File(System.getProperty("user.home"), ".fileobservers/keystores")
        destDir.mkdirs()
        val destFile = File(destDir, "$id.jks")
        sourceFile.copyTo(destFile, overwrite = true)
        return destFile.absolutePath
    }
}