package zhiqiu.crypto

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Ed25519 单测：全部使用标准算法向量（RFC 8032 / NIST CAVP / OpenSSL）。
 * 每个向量同时验证三件事：公钥派生、签名确定性、验签通过。
 */
class Ed25519Test {

    private data class Vector(val seed: String, val messageHex: String, val public: String, val signature: String)

    // RFC 8032 Section 7.1 — Ed25519 TEST 1/2/3（PureEdDSA, SHA-512）
    private val rfc8032Vectors = listOf(
        Vector(
            seed = "9d61b19deffd5a60ba844af492ec2cc44449c5697b326919703bac031cae7f60",
            messageHex = "",
            public = "d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a",
            signature = "e5564300c360ac729086e2cc806e828a84877f1eb8e5d974d873e065224901555" +
                "fb8821590a33bacc61e39701cf9b46bd25bf5f0595bbe24655141438e7a100b",
        ),
        Vector(
            seed = "4ccd089b28ff96da9db6c346ec114e0f5b8a319f35aba624da8cf6ed4fb8a6fb",
            messageHex = "72",
            public = "3d4017c3e843895a92b70aa74d1b7ebc9c982ccf2ec4968cc0cd55f12af4660c",
            signature = "92a009a9f0d4cab8720e820b5f642540a2b27b5416503f8fb3762223ebdb69da" +
                "085ac1e43e15996e458f3613d0f11d8c387b2eaeb4302aeeb00d291612bb0c00",
        ),
        Vector(
            seed = "c5aa8df43f9f837bedb7442f31dcb7b166d38535076f094b85ce3a2e0b4458f7",
            messageHex = "af82",
            public = "fc51cd8e6218a1a38da47ed00230f0580816ed13ba3303ac5deb911548908025",
            signature = "6291d657deec24024827e69c3abe01a30ce548a284743a445e3680d7db5ac3ac" +
                "18ff9b538d16f290ae67f760984dc6594a7c15e9716ed28dc027beceea1ec40a",
        ),
    )

    @Test
    fun rfc8032PublicKeyVectors() {
        rfc8032Vectors.forEachIndexed { index, v ->
            assertEquals(v.public, ed25519PublicKeyFromSeed(v.seed.fromHex()).toHex(), "RFC8032 TEST ${index + 1} 公钥")
        }
    }

    @Test
    fun rfc8032DeterministicSignatureVectors() {
        rfc8032Vectors.forEachIndexed { index, v ->
            val msg = v.messageHex.fromHex()
            val sig = ed25519Sign(v.seed.fromHex(), msg)
            assertEquals(v.signature, sig.toHex(), "RFC8032 TEST ${index + 1} 签名")
            assertEquals(sig.toHex(), ed25519Sign(v.seed.fromHex(), msg).toHex(), "RFC8032 TEST ${index + 1} 确定性")
        }
    }

    @Test
    fun rfc8032VerificationVectors() {
        rfc8032Vectors.forEachIndexed { index, v ->
            assertTrue(
                ed25519Verify(v.public.fromHex(), v.messageHex.fromHex(), v.signature.fromHex()),
                "RFC8032 TEST ${index + 1} 验签应通过",
            )
        }
    }

    @Test
    fun verificationRejectsTampering() {
        val v = rfc8032Vectors[1]
        val public = v.public.fromHex()
        val msg = v.messageHex.fromHex()
        val sig = v.signature.fromHex()

        assertFalse(ed25519Verify(public, ByteArray(0), sig), "篡改消息")
        assertFalse(ed25519Verify(public, msg, sig.copyOf().also { it[0] = (it[0].toInt() xor 1).toByte() }), "篡改 R")
        assertFalse(ed25519Verify(public, msg, sig.copyOf().also { it[40] = (it[40].toInt() xor 1).toByte() }), "篡改 S")
        assertFalse(ed25519Verify(public.copyOf().also { it[0] = (it[0].toInt() xor 1).toByte() }, msg, sig), "篡改公钥")
        assertFalse(ed25519Verify(public, msg, ByteArray(63)), "签名长度非法")
        assertFalse(ed25519Verify(ByteArray(31), msg, sig), "公钥长度非法")
    }

    @Test
    fun verificationRejectsNonCanonicalAndInvalidPoints() {
        val v = rfc8032Vectors[0]
        val public = v.public.fromHex()
        val msg = v.messageHex.fromHex()
        val sig = v.signature.fromHex()

        // S >= L（非规范标量）必须拒绝
        val groupL = "edd3f55c1a631258d69cf7a2def9de1400000000000000000000000000000010".fromHex()
        val badSig = sig.copyOfRange(0, 32) + groupL
        assertFalse(ed25519Verify(public, msg, badSig), "非规范 S 应拒绝")

        // 无法解码的公钥点（全 0xFF）应拒绝
        val invalidPoint = ByteArray(32) { 0xFF.toByte() }
        assertFalse(ed25519Verify(invalidPoint, msg, sig), "非法公钥点应拒绝")
    }

    @Test
    fun signAndVerifyRoundTrip() {
        val seed = ByteArray(32) { (it * 37 + 11).toByte() }
        val public = ed25519PublicKeyFromSeed(seed)
        val messages = listOf(
            ByteArray(0),
            "a".encodeToByteArray(),
            "中文与 emoji 🔐 混合消息".encodeToByteArray(),
            ByteArray(1024) { it.toByte() },
        )
        messages.forEach { msg ->
            val sig = ed25519Sign(seed, msg)
            assertEquals(64, sig.size)
            assertTrue(ed25519Verify(public, msg, sig), "round-trip 长度=${msg.size}")
        }
    }

    @Test
    fun parameterValidation() {
        assertFailsWith<IllegalArgumentException> { ed25519PublicKeyFromSeed(ByteArray(31)) }
        assertFailsWith<IllegalArgumentException> { ed25519Sign(ByteArray(33), ByteArray(0)) }
    }

    // ----- PKCS#8 / SPKI 标准向量（OpenSSL 3.x 生成，DER 与 PEM 均为标准结构）-----

    private val opensslSeed = ("9dacb79fc17b9c8fa42e855bb2f5" +
        "3684d436fe27118e3bcd9299bda8a17d07a5").fromHex()
    private val opensslPublic = ("bfc3198452584c950971d00a12c8aa35ac36" +
        "57ae7f4ff6cb13686513397eb95c").fromHex()
    private val opensslPrivDer = (
        "302e020100300506032b6570042204209dacb79fc17b9c8fa42e855bb2f5" +
            "3684d436fe27118e3bcd9299bda8a17d07a5"
        ).fromHex()
    private val opensslPubDer = (
        "302a300506032b6570032100bfc3198452584c950971d00a12c8aa35ac36" +
            "57ae7f4ff6cb13686513397eb95c"
        ).fromHex()
    private val opensslPrivPem = """
        -----BEGIN PRIVATE KEY-----
        MC4CAQAwBQYDK2VwBCIEIJ2st5/Be5yPpC6FW7L1NoTUNv4nEY47zZKZvaihfQel
        -----END PRIVATE KEY-----
    """.trimIndent()
    private val opensslPubPem = """
        -----BEGIN PUBLIC KEY-----
        MCowBQYDK2VwAyEAv8MZhFJYTJUJcdAKEsiqNaw2V65/T/bLE2hlEzl+uVw=
        -----END PUBLIC KEY-----
    """.trimIndent()

    @Test
    fun opensslPkcs8SpkiDerVectors() {
        assertEquals(opensslPrivDer.toHex(), ed25519PrivateKeyToPkcs8Der(opensslSeed).toHex())
        assertEquals(opensslPubDer.toHex(), ed25519PublicKeyToSpkiDer(opensslPublic).toHex())
        assertTrue(opensslSeed.contentEquals(ed25519Pkcs8DerToSeed(opensslPrivDer)))
        assertTrue(opensslPublic.contentEquals(ed25519SpkiDerToPublicKey(opensslPubDer)))
    }

    @Test
    fun opensslPemVectors() {
        assertEquals(opensslPrivPem, ed25519PrivateKeyToPem(opensslSeed))
        assertEquals(opensslPubPem, ed25519PublicKeyToPem(opensslPublic))
        assertTrue(opensslSeed.contentEquals(ed25519PemToSeed(opensslPrivPem)))
        assertTrue(opensslPublic.contentEquals(ed25519PemToPublicKey(opensslPubPem)))
    }

    @Test
    fun opensslSignatureVector() {
        val msg = "Hello, Ed25519!\n".encodeToByteArray()
        val sig = (
            "8e1b22e52f88858c7814c2281f5a37895f1b40dfe339b1a5a90f23221cee" +
                "063e3fedbeaa847789a7ec693e849827f25c1e059eff1add38b1028d3cff" +
                "8d4cf30c"
            ).fromHex()
        assertEquals(sig.toHex(), ed25519Sign(opensslSeed, msg).toHex())
        assertTrue(ed25519Verify(opensslPublic, msg, sig))
    }
}
