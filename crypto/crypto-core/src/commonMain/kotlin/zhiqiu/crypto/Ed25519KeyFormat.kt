package zhiqiu.crypto

// Ed25519 密钥的 DER / PEM 编解码（PKCS#8 PrivateKeyInfo 与 SPKI SubjectPublicKeyInfo）

private fun derLen(len: Int): ByteArray = when {
    len < 128 -> byteArrayOf(len.toByte())
    len < 256 -> byteArrayOf(0x81.toByte(), len.toByte())
    else -> byteArrayOf(0x82.toByte(), (len ushr 8).toByte(), len.toByte())
}

private fun derTlv(tag: Int, content: ByteArray): ByteArray =
    byteArrayOf(tag.toByte()) + derLen(content.size) + content

private fun derSequence(vararg parts: ByteArray): ByteArray =
    derTlv(0x30, parts.fold(ByteArray(0)) { acc, part -> acc + part })

private val ED25519_ALG_ID: ByteArray by lazy {
    derSequence(derTlv(0x06, byteArrayOf(0x2B, 0x65, 0x70))) // OID 1.3.101.112
}

/** 32 字节 seed 编码为 PKCS#8 DER（PrivateKeyInfo）。 */
fun ed25519PrivateKeyToPkcs8Der(seed: ByteArray): ByteArray {
    require(seed.size == 32) { "Ed25519 seed 须为 32 字节" }
    val version = derTlv(0x02, byteArrayOf(0))
    val privateKey = derTlv(0x04, derTlv(0x04, seed)) // OCTET STRING 包裹 OCTET STRING(seed)
    return derSequence(version, ED25519_ALG_ID, privateKey)
}

/** 32 字节公钥编码为 SPKI DER（SubjectPublicKeyInfo）。 */
fun ed25519PublicKeyToSpkiDer(publicKey: ByteArray): ByteArray {
    require(publicKey.size == 32) { "Ed25519 公钥须为 32 字节" }
    val bitString = derTlv(0x03, byteArrayOf(0) + publicKey) // BIT STRING，未用位数 0
    return derSequence(ED25519_ALG_ID, bitString)
}

private class DerReader(private val data: ByteArray) {
    private var pos = 0

    fun readTlv(expectedTag: Int? = null): ByteArray {
        require(pos < data.size) { "DER 数据提前结束" }
        val tag = data[pos++].toInt() and 0xFF
        if (expectedTag != null) require(tag == expectedTag) { "DER 标签不匹配: 期望 $expectedTag，实际 $tag" }
        require(pos < data.size) { "DER 长度缺失" }
        val b0 = data[pos++].toInt() and 0xFF
        val len = if (b0 < 128) b0 else {
            val n = b0 and 0x7F
            require(n in 1..4) { "不支持的 DER 长度" }
            var v = 0
            repeat(n) { v = (v shl 8) or (data[pos++].toInt() and 0xFF) }
            v
        }
        require(pos + len <= data.size) { "DER 内容越界" }
        val out = data.copyOfRange(pos, pos + len)
        pos += len
        return out
    }

    fun remaining(): Int = data.size - pos
}

/** PKCS#8 DER 解码为 32 字节 seed（仅接受 Ed25519 算法 OID）。 */
fun ed25519Pkcs8DerToSeed(der: ByteArray): ByteArray {
    val reader = DerReader(der)
    val seq = reader.readTlv(0x30)
    require(reader.remaining() == 0) { "PKCS#8 后有多余数据" }
    val r = DerReader(seq)
    r.readTlv(0x02) // version
    val alg = DerReader(r.readTlv(0x30))
    val oid = alg.readTlv(0x06)
    require(oid.contentEquals(byteArrayOf(0x2B, 0x65, 0x70))) { "不是 Ed25519 私钥（OID 不匹配）" }
    val inner = DerReader(r.readTlv(0x04))
    val seed = inner.readTlv(0x04)
    require(seed.size == 32) { "Ed25519 seed 须为 32 字节" }
    return seed
}

/** SPKI DER 解码为 32 字节公钥（仅接受 Ed25519 算法 OID）。 */
fun ed25519SpkiDerToPublicKey(der: ByteArray): ByteArray {
    val reader = DerReader(der)
    val seq = reader.readTlv(0x30)
    require(reader.remaining() == 0) { "SPKI 后有多余数据" }
    val r = DerReader(seq)
    val alg = DerReader(r.readTlv(0x30))
    val oid = alg.readTlv(0x06)
    require(oid.contentEquals(byteArrayOf(0x2B, 0x65, 0x70))) { "不是 Ed25519 公钥（OID 不匹配）" }
    val bits = r.readTlv(0x03)
    require(bits.isNotEmpty() && bits[0].toInt() == 0) { "BIT STRING 格式非法" }
    val pk = bits.copyOfRange(1, bits.size)
    require(pk.size == 32) { "Ed25519 公钥须为 32 字节" }
    return pk
}

private fun pemWrap(label: String, der: ByteArray): String {
    val b64 = der.toBase64()
    return buildString {
        appendLine("-----BEGIN $label-----")
        for (i in b64.indices step 64) appendLine(b64.substring(i, minOf(i + 64, b64.length)))
        append("-----END $label-----")
    }
}

private fun pemUnwrap(pem: String, label: String): ByteArray {
    val begin = "-----BEGIN $label-----"
    val end = "-----END $label-----"
    val start = pem.indexOf(begin)
    require(start >= 0) { "缺少 PEM 开始标记: $label" }
    val bodyStart = start + begin.length
    val stop = pem.indexOf(end, bodyStart)
    require(stop >= 0) { "缺少 PEM 结束标记: $label" }
    return pem.substring(bodyStart, stop).filter { !it.isWhitespace() }.fromBase64()
}

/** PKCS#8 DER 转 PEM（`BEGIN PRIVATE KEY`）。 */
fun ed25519Pkcs8DerToPem(der: ByteArray): String = pemWrap("PRIVATE KEY", der)

/** PEM 转 PKCS#8 DER。 */
fun ed25519PemToPkcs8Der(pem: String): ByteArray = pemUnwrap(pem, "PRIVATE KEY")

/** SPKI DER 转 PEM（`BEGIN PUBLIC KEY`）。 */
fun ed25519SpkiDerToPem(der: ByteArray): String = pemWrap("PUBLIC KEY", der)

/** PEM 转 SPKI DER。 */
fun ed25519PemToSpkiDer(pem: String): ByteArray = pemUnwrap(pem, "PUBLIC KEY")

/** 32 字节 seed 直接编码为 PKCS#8 PEM。 */
fun ed25519PrivateKeyToPem(seed: ByteArray): String = ed25519Pkcs8DerToPem(ed25519PrivateKeyToPkcs8Der(seed))

/** 32 字节公钥直接编码为 SPKI PEM。 */
fun ed25519PublicKeyToPem(publicKey: ByteArray): String = ed25519SpkiDerToPem(ed25519PublicKeyToSpkiDer(publicKey))

/** PKCS#8 PEM 直接解码为 32 字节 seed。 */
fun ed25519PemToSeed(pem: String): ByteArray = ed25519Pkcs8DerToSeed(ed25519PemToPkcs8Der(pem))

/** SPKI PEM 直接解码为 32 字节公钥。 */
fun ed25519PemToPublicKey(pem: String): ByteArray = ed25519SpkiDerToPublicKey(ed25519PemToSpkiDer(pem))
