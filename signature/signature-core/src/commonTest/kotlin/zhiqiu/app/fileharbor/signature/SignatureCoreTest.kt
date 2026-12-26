package zhiqiu.app.fileharbor.signature

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SignatureCoreTest {

    private class MemoryKv {
        private val map = mutableMapOf<String, String>()
        fun get(key: String): String? = map[key]
        fun put(key: String, value: String) { map[key] = value }
        fun remove(key: String) { map.remove(key) }
    }

    private fun persist(manager: SignatureManager, kv: MemoryKv) {
        kv.put(SignatureManager.KEY_KEYSTORES, manager.currentKeysJson())
        manager.currentActiveId()?.let { kv.put(SignatureManager.KEY_ACTIVE_KEYSTORE, it) }
            ?: kv.remove(SignatureManager.KEY_ACTIVE_KEYSTORE)
    }

    private fun reload(kv: MemoryKv): SignatureManager = SignatureManager().also {
        it.load(kv.get(SignatureManager.KEY_KEYSTORES), kv.get(SignatureManager.KEY_ACTIVE_KEYSTORE))
    }

    @Test
    fun jsonRoundTrip() {
        val original = mapOf(
            "name" to "key\"with\\quotes\n和中文",
            "count" to 42L,
            "ok" to true,
            "nothing" to null,
            "items" to listOf("a", "b", mapOf("nested" to 1)),
        )
        val encoded = SignatureJson.encode(original)
        val decoded = SignatureJson.parseObject(encoded)
        assertEquals("key\"with\\quotes\n和中文", decoded["name"])
        assertEquals(42L, decoded["count"])
        assertEquals(true, decoded["ok"])
        assertEquals(null, decoded["nothing"])
        assertEquals("a", SignatureJson.asList(decoded["items"])?.first())
        assertEquals(1L, SignatureJson.asMap(SignatureJson.asList(decoded["items"])?.get(2))?.get("nested"))
    }

    @Test
    fun managerCrudAndPasswordSanitization() {
        val kv = MemoryKv()
        val manager = SignatureManager().also { it.load(null, null) }
        assertTrue(manager.list().isEmpty())

        val key = SignatureKey(
            id = "k1",
            name = "发布密钥",
            filePath = "/keys/release.jks",
            alias = "release",
            storePassword = "secret-store",
            keyPassword = "secret-key",
            type = SignatureKeyType.JKS,
        )
        manager.upsert(key)
        persist(manager, kv)
        val stored = SignatureJson.asList(SignatureJson.parse(kv.get(SignatureManager.KEY_KEYSTORES)!!))
        val item = stored?.first()?.let { SignatureJson.asMap(it) }
        assertEquals("", item?.get("storePassword"))
        assertEquals("", item?.get("keyPassword"))
        assertEquals(true, item?.get("locked"))

        // 重新加载后应锁定且密码为空
        val reloaded = reload(kv)
        assertEquals("发布密钥", reloaded.find("k1")?.name)
        assertEquals(true, reloaded.find("k1")?.locked)
        assertEquals("k1", reloaded.active()?.id)

        // 编辑名称
        val edited = reloaded.update("k1") { it.copy(name = "新名称", alias = "newalias") }
        assertEquals("新名称", edited?.name)
        assertEquals("newalias", edited?.alias)

        // 解锁
        val unlocked = reloaded.unlock("k1", "pw1", "pw2")
        assertEquals(false, unlocked?.locked)
        assertEquals("pw1", unlocked?.storePassword)

        // 删除
        val removed = reloaded.remove("k1")
        assertEquals("k1", removed?.id)
        assertNull(reloaded.active())
        assertTrue(reloaded.list().isEmpty())
    }

    @Test
    fun parseHapSigningBlockAndCertificates() {
        val certDer = buildFakeX509(subject = "CN=Test App, O=Demo, C=CN", issuer = "CN=Test CA, O=Demo, C=CN")
        val cms = buildFakeCms(certDer)
        val profile = """{"type":"release","bundle-info":{"bundle-name":"com.example.demo"}}""".encodeToByteArray()

        val hap = buildFakeHap(
            version = 3,
            blocks = mapOf(
                HapBlockIds.PROFILE to profile,
                HapBlockIds.SIGNATURE_SCHEME_V1 to cms,
            ),
        )
        assertTrue(HapSignatureInspector.isSigned(hap))
        val details = HapSignatureInspector.inspect(hap)
        assertNotNull(details)
        assertEquals(listOf("HAP V3"), details.schemes)
        assertEquals("release", details.profileType)
        assertEquals("com.example.demo", details.bundleName)
        assertEquals(1, details.certificates.size)
        assertEquals("CN=Test App, O=Demo, C=CN", details.certificates[0].subjectDn)
        assertEquals("CN=Test CA, O=Demo, C=CN", details.certificates[0].issuerDn)
        assertEquals(64, details.certificates[0].sha256Fingerprint.length)
        assertNotNull(HapSignatureInspector.certFingerprints(hap))
    }

    @Test
    fun unsignedZipIsNotSigned() {
        val zip = buildFakeHap(version = 3, blocks = emptyMap(), includeSignature = false)
        assertFalse(HapSignatureInspector.isSigned(zip))
        assertNull(HapSignatureInspector.inspect(zip))
    }

    @Test
    fun builderRoundTripAndContentDigest() {
        val certDer = buildFakeX509(subject = "CN=Builder, O=Demo, C=CN", issuer = "CN=Builder CA, O=Demo, C=CN")
        val cms = buildFakeCms(certDer)
        val profile = """{"type":"debug","bundle-info":{"bundle-name":"com.example.builder"}}""".encodeToByteArray()
        val blocks = listOf(HapBlockIds.PROFILE to profile, HapBlockIds.SIGNATURE_SCHEME_V1 to cms)
        val block = HapSignBlockBuilder.build(blocks, version = 3)
        val entries = byteArrayOf(0x50, 0x4B, 0x03, 0x04) + ByteArray(26)
        val eocd = ByteArray(22)
        putU32le(eocd, 0, 0x06054b50.toInt())
        putU32le(eocd, 12, 0)
        putU32le(eocd, 16, entries.size + block.size)
        val hap = entries + block + eocd
        val parsed = HapSignBlockParser.parse(hap)
        assertNotNull(parsed)
        assertEquals(3, parsed.version)
        assertEquals(2, parsed.blockCount)
        assertTrue(parsed.blocks[HapBlockIds.SIGNATURE_SCHEME_V1]!!.contentEquals(cms))
        assertTrue(parsed.blocks[HapBlockIds.PROFILE]!!.contentEquals(profile))
        assertTrue(HapSignatureInspector.isSigned(hap))

        val digest = HapSignBlockBuilder.computeContentDigest(
            segments = listOf("hello".encodeToByteArray(), "world".encodeToByteArray()),
            optionalBlockValues = listOf(profile),
        )
        assertEquals(32, digest.size)
        val pairs = HapSignBlockBuilder.encodeDigestPairs(listOf(0x201 to digest))
        assertEquals(8 + 12 + 32, pairs.size)
    }

    // ---- 测试夹具：构造最小 DER / ZIP 结构 ----

    private fun bytes(vararg values: Int): ByteArray = ByteArray(values.size) { values[it].toByte() }

    private fun der(tag: Int, content: ByteArray): ByteArray =
        byteArrayOf(tag.toByte()) + derLength(content.size) + content

    private fun derLength(len: Int): ByteArray = when {
        len < 0x80 -> byteArrayOf(len.toByte())
        len < 0x100 -> byteArrayOf(0x81.toByte(), len.toByte())
        else -> byteArrayOf(0x82.toByte(), (len ushr 8).toByte(), len.toByte())
    }

    private fun oid(bytes: ByteArray): ByteArray = der(0x06, bytes)

    private fun utf8(s: String): ByteArray = der(0x0C, s.encodeToByteArray())

    private fun dn(s: String): ByteArray {
        val parts = s.split(",").map { entry ->
            val (k, v) = entry.trim().split("=", limit = 2)
            val oidBytes = when (k) {
                "CN" -> byteArrayOf(0x55, 0x04, 0x03)
                "O" -> byteArrayOf(0x55, 0x04, 0x0A)
                "C" -> byteArrayOf(0x55, 0x04, 0x06)
                else -> byteArrayOf(0x55, 0x04, 0x03)
            }
            der(0x30, oid(oidBytes) + utf8(v))
        }
        return der(0x30, parts.fold(byteArrayOf()) { acc, part -> acc + der(0x31, part) })
    }

    private fun buildFakeX509(subject: String, issuer: String): ByteArray {
        val validity = der(
            0x30,
            der(0x17, "240101000000Z".encodeToByteArray()) + der(0x17, "340101000000Z".encodeToByteArray()),
        )
        val tbs = der(
            0x30,
            der(0xA0, der(0x02, byteArrayOf(0x02))) +
                der(0x02, byteArrayOf(0x01)) +
                der(0x30, oid(bytes(0x2A, 0x86, 0x48, 0xCE, 0x3D, 0x04, 0x03, 0x02))) +
                dn(issuer) +
                validity +
                dn(subject),
        )
        return der(0x30, tbs + der(0x30, oid(bytes(0x2A, 0x86, 0x48, 0xCE, 0x3D, 0x04, 0x03, 0x02))))
    }

    private fun buildFakeCms(certDer: ByteArray): ByteArray {
        val signedData = der(
            0x30,
            der(0x02, byteArrayOf(0x01)) +
                der(0x31, byteArrayOf()) +
                der(0x30, byteArrayOf()) +
                der(0xA0, certDer) +
                der(0x31, byteArrayOf()),
        )
        return der(
            0x30,
            oid(bytes(0x2A, 0x86, 0x48, 0x86, 0xF7, 0x0D, 0x01, 0x07, 0x02)) +
                der(0xA0, signedData),
        )
    }

    private fun buildFakeHap(
        version: Int,
        blocks: Map<Int, ByteArray>,
        includeSignature: Boolean = true,
    ): ByteArray {
        val list = blocks.toList().let { if (includeSignature) it else emptyList() }
        val descriptorSize = 12 * list.size
        val values = list.fold(byteArrayOf()) { acc, (_, v) -> acc + v }
        val blockSize = descriptorSize + values.size + 32
        val out = ByteArray(blockSize)
        var valueOffset = descriptorSize
        list.forEachIndexed { i, (type, value) ->
            putU32le(out, i * 12, type)
            putU32le(out, i * 12 + 4, value.size)
            putU32le(out, i * 12 + 8, valueOffset)
            value.copyInto(out, valueOffset)
            valueOffset += value.size
        }
        val footer = blockSize - 32
        putU32le(out, footer, list.size)
        putU64le(out, footer + 4, blockSize.toLong())
        val magic = if (version == 3) "<hap sign block>" else "HAP Sig Block 42"
        magic.encodeToByteArray().copyInto(out, footer + 12)
        putU32le(out, footer + 28, version)

        // ZIP：两个本地文件条目占位 + signingBlock + 空 CD + EOCD
        val fileEntries = byteArrayOf(0x50, 0x4B, 0x03, 0x04) + ByteArray(26)
        val cdOffset = fileEntries.size + out.size
        val eocd = ByteArray(22)
        putU32le(eocd, 0, 0x06054b50.toInt())
        // CD size = 0（测试夹具不写真实 CD，仅验证签名块定位）
        putU32le(eocd, 12, 0)
        putU32le(eocd, 16, cdOffset)
        return fileEntries + out + eocd
    }
}
