package zhiqiu.crypto

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CryptoExtendedTest {

    // ---------------- SHA-1 / HMAC-SHA1 ----------------

    @Test
    fun sha1KnownVectors() {
        assertEquals("da39a3ee5e6b4b0d3255bfef95601890afd80709", sha1(ByteArray(0)).toHex())
        assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", sha1("abc".encodeToByteArray()).toHex())
        assertEquals(
            "84983e441c3bd26ebaae4aa1f95129e5e54670f1",
            sha1("abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq".encodeToByteArray()).toHex(),
        )
        assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", "abc".sha1Hex())
    }

    @Test
    fun hmacSha1Rfc4231Case1() {
        val key = ByteArray(20) { 0x0b }
        assertEquals("b617318655057264e28bc0b6fb378c8ef146be00", hmacSha1(key, "Hi There".encodeToByteArray()).toHex())
    }

    // ---------------- SHA-3 / SHAKE (FIPS 202) ----------------

    @Test
    fun sha3KnownVectors() {
        assertEquals(
            "3a985da74fe225b2045c172d6bd390bd855f086e3e9d525b46bfe24511431532",
            sha3_256("abc".encodeToByteArray()).toHex(),
        )
        assertEquals(
            "b751850b1a57168a5693cd924b6b096e08f621827444f70d884f5d0240d2712e" +
                "10e116e9192af3c91a7ec57647e3934057340b4cf408d5a56592f8274eec53f0",
            sha3_512("abc".encodeToByteArray()).toHex(),
        )
        assertEquals(
            "3a985da74fe225b2045c172d6bd390bd855f086e3e9d525b46bfe24511431532",
            "abc".sha3_256Hex(),
        )
    }

    @Test
    fun shakeKnownVectors() {
        assertEquals(
            "5881092dd818bf5cf8a3ddb793fbcba74097d5c526a6d35f97b83351940f2cc8",
            shake128("abc".encodeToByteArray(), 32).toHex(),
        )
        assertEquals(
            "483366601360a8771c6863080cc4114d8db44530f8f1e1ee4f94ea37e78b5739",
            shake256("abc".encodeToByteArray(), 32).toHex(),
        )
    }

    // ---------------- HKDF / PBKDF2 ----------------

    @Test
    fun hkdfRfc5869AndCrossCheck() {
        val ikm = "0b".repeat(22).fromHex()
        val salt = "000102030405060708090a0b0c".fromHex()
        val info = "f0f1f2f3f4f5f6f7f8f9".fromHex()
        assertEquals(
            "3cb25f25faacd57a90434f64d0362f2a2d2d0a90cf1a5a4c5db02d56ecc4c5bf34007208d5b887185865",
            hkdfSha256(ikm, salt, info, 42).toHex(),
        )
        // 与 Python hmac/hashlib 交叉验证
        assertEquals(
            "832390086cda71fb47625bb5ceb168e4c8e26a1a16ed34d9fc7fe92c1481579338da362cb8d9f925d7cb",
            hkdfSha512(ikm, salt, info, 42).toHex(),
        )
    }

    @Test
    fun pbkdf2Sha1Rfc6070AndSha512CrossCheck() {
        val password = "password".encodeToByteArray()
        val salt = "salt".encodeToByteArray()
        assertEquals(
            "0c60c80f961f0e71f3a9b524af6012062fe037a6",
            pbkdf2HmacSha1(password, salt, 1, 20).toHex(),
        )
        assertEquals(
            "867f70cf1ade02cff3752599a3a53dc4af34c7a669815ae5d513554e1c8cf252c0" +
                "2d470a285a0501bad999bfe943c08f050235d7d68b1da55e63f73b60a57fce",
            pbkdf2HmacSha512(password, salt, 1, 64).toHex(),
        )
    }

    // ---------------- HOTP / TOTP ----------------

    @Test
    fun hotpRfc4226Vectors() {
        val secret = "12345678901234567890".encodeToByteArray()
        val expected = listOf(755224, 287082, 359152, 969429, 338314, 254676, 287922, 162583, 399871, 520489)
        expected.forEachIndexed { counter, otp ->
            assertEquals(otp, hotp(secret, counter.toLong()), "counter=$counter")
        }
    }

    @Test
    fun totpRfc6238Vectors() {
        val times = listOf(59L, 1111111109L, 1111111111L, 1234567890L, 2000000000L, 20000000000L)
        val sha1 = "12345678901234567890".encodeToByteArray()
        val sha256 = "12345678901234567890123456789012".encodeToByteArray()
        val sha512 = "1234567890123456789012345678901234567890123456789012345678901234".encodeToByteArray()
        val expSha1 = listOf("94287082", "07081804", "14050471", "89005924", "69279037", "65353130")
        val expSha256 = listOf("46119246", "68084774", "67062674", "91819424", "90698825", "77737706")
        val expSha512 = listOf("90693936", "25091201", "99943326", "93441116", "38618901", "47863826")
        times.forEachIndexed { i, t ->
            val millis = t * 1000
            assertEquals(expSha1[i], totp(sha1, millis, digits = 8, hash = OtpHash.SHA1).otpString(8), "SHA1 $t")
            assertEquals(expSha256[i], totp(sha256, millis, digits = 8, hash = OtpHash.SHA256).otpString(8), "SHA256 $t")
            assertEquals(expSha512[i], totp(sha512, millis, digits = 8, hash = OtpHash.SHA512).otpString(8), "SHA512 $t")
        }
    }

    // ---------------- Base64 ----------------

    @Test
    fun base64Rfc4648Vectors() {
        val cases = mapOf(
            "" to "",
            "f" to "Zg==",
            "fo" to "Zm8=",
            "foo" to "Zm9v",
            "foob" to "Zm9vYg==",
            "fooba" to "Zm9vYmE=",
            "foobar" to "Zm9vYmFy",
        )
        cases.forEach { (plain, encoded) ->
            assertEquals(encoded, plain.encodeToByteArray().toBase64(), "encode $plain")
            assertEquals(plain, encoded.fromBase64().decodeToString(), "decode $encoded")
        }
        val bytes = ByteArray(256) { it.toByte() }
        assertTrue(bytes.contentEquals(bytes.toBase64().fromBase64()))
    }

    // ---------------- AES-CMAC ----------------

    @Test
    fun aesCmacRfc4493Vectors() {
        val key = "2b7e151628aed2a6abf7158809cf4f3c".fromHex()
        val m1 = "6bc1bee22e409f96e93d7e117393172a".fromHex()
        val m2 = "ae2d8a571e03ac9c9eb76fac45af8e51".fromHex()
        val m3 = "30c81c46a35ce411e5fbc1191a0a52ef".fromHex()
        val m4 = "f69f2445df4f9b17ad2b417be66c3710".fromHex()
        assertEquals("bb1d6929e95937287fa37d129b756746", aesCmac(key, ByteArray(0)).toHex())
        assertEquals("070a16b46b4d4144f79bdd9dd04a287c", aesCmac(key, m1).toHex())
        assertEquals("dfa66747de9ae63030ca32611497c827", aesCmac(key, m1 + m2 + m3.copyOfRange(0, 8)).toHex())
        assertEquals("51f0bebf7e3b9d92fc49741779363cfe", aesCmac(key, m1 + m2 + m3 + m4).toHex())
    }

    // ---------------- AES-128 / 192 / 256 通用模式 ----------------

    @Test
    fun aes128CtrNistVector() {
        val key = "2b7e151628aed2a6abf7158809cf4f3c".fromHex()
        val iv = "f0f1f2f3f4f5f6f7f8f9fafbfcfdfeff".fromHex()
        val pt = ("6bc1bee22e409f96e93d7e117393172a" + "ae2d8a571e03ac9c9eb76fac45af8e51" +
            "30c81c46a35ce411e5fbc1191a0a52ef" + "f69f2445df4f9b17ad2b417be66c3710").fromHex()
        assertEquals(
            ("874d6191b620e3261bef6864990db6ce" + "9806f66b7970fdff8617187bb9fffdff" +
                "5ae4df3edbd5d35e5b4f09020db03eab" + "1e031dda2fbe03d1792170a0f3009cee"),
            aesCtr(key, iv, pt).toHex(),
        )
    }

    @Test
    fun aes128CbcNistVector() {
        val key = "2b7e151628aed2a6abf7158809cf4f3c".fromHex()
        val iv = "000102030405060708090a0b0c0d0e0f".fromHex()
        val pt = ("6bc1bee22e409f96e93d7e117393172a" + "ae2d8a571e03ac9c9eb76fac45af8e51" +
            "30c81c46a35ce411e5fbc1191a0a52ef" + "f69f2445df4f9b17ad2b417be66c3710").fromHex()
        assertEquals(
            ("7649abac8119b246cee98e9b12e9197d" + "5086cb9b507219ee95db113a917678b2" +
                "73bed6b8e3c1743b7116e69e22229516" + "3ff1caa1681fac09120eca307586e1a7"),
            aesCbcEncryptRaw(key, iv, pt).toHex(),
        )
    }

    @Test
    fun aes128GcmNistVector() {
        val key = ByteArray(16)
        val iv = ByteArray(12)
        val pt = ByteArray(16)
        val (ct, tag) = aesGcmEncrypt(key, iv, pt)
        assertEquals("0388dace60b6a392f328c2b971b2fe78", ct.toHex())
        assertEquals("ab6e47d42cec13bdf53a67b21257bddf", tag.toHex())
        assertTrue(pt.contentEquals(aesGcmDecrypt(key, iv, ct, tag)))
        assertNull(aesGcmDecryptOrNull(key, iv, ct, ByteArray(16)))
    }

    @Test
    fun aes192And256RoundTrips() {
        for (keySize in listOf(16, 24, 32)) {
            val key = ByteArray(keySize) { (it * 7 + 1).toByte() }
            val iv = ByteArray(16) { (it * 11).toByte() }
            val pt = "混合明文 AES-$keySize 🔐".encodeToByteArray()
            assertTrue(pt.contentEquals(aesCtr(key, iv, aesCtr(key, iv, pt))), "CTR $keySize")
            val ct = aesCbcEncrypt(key, iv, pt)
            assertTrue(pt.contentEquals(aesCbcDecrypt(key, iv, ct)), "CBC $keySize")
            val gcmIv = ByteArray(12) { (it * 3).toByte() }
            val (gcmCt, tag) = aesGcmEncrypt(key, gcmIv, pt, "aad".encodeToByteArray())
            assertTrue(pt.contentEquals(aesGcmDecrypt(key, gcmIv, gcmCt, tag, "aad".encodeToByteArray())), "GCM $keySize")
        }
    }

    // ---------------- HChaCha20 / XChaCha20-Poly1305 ----------------

    @Test
    fun hChaCha20DraftVector() {
        val key = "000102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f".fromHex()
        val nonce = "000000090000004a0000000031415927".fromHex()
        assertEquals(
            "82413b4227b27bfed30e42508a877d73a0f9e4d58a74a853c12ec41326d3ecdc",
            hChaCha20(key, nonce).toHex(),
        )
    }

    @Test
    fun xchacha20Poly1305DraftVector() {
        val key = "808182838485868788898a8b8c8d8e8f909192939495969798999a9b9c9d9e9f".fromHex()
        val nonce = "404142434445464748494a4b4c4d4e4f5051525354555657".fromHex()
        val aad = "50515253c0c1c2c3c4c5c6c7".fromHex()
        val pt = ("Ladies and Gentlemen of the class of '99: If I could offer you only one tip " +
            "for the future, sunscreen would be it.").encodeToByteArray()
        val sealed = xchacha20Poly1305Seal(key, nonce, pt, aad)
        assertEquals(
            ("bd6d179d3e83d43b9576579493c0e939572a1700252bfaccbed2902c21396cbb" +
                "731c7f1b0b4aa6440bf3a82f4eda7e39ae64c6708c54c216cb96b72e1213b4522f" +
                "8c9ba40db5d945b11b69b982c1bb9e3f3fac2bc369488f76b2383565d3fff921f" +
                "9664c97637da9768812f615c68b13b52e" + "c0875924c1c7987947deafd8780acf49"),
            sealed.toHex(),
        )
        assertTrue(pt.contentEquals(xchacha20Poly1305Open(key, nonce, sealed, aad)))
        assertFailsWith<IllegalArgumentException> {
            xchacha20Poly1305Open(key, nonce, sealed.copyOf().also { it[0] = (it[0].toInt() xor 1).toByte() }, aad)
        }
    }
}
