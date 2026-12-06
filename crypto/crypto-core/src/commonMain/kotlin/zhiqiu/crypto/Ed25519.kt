@file:OptIn(kotlin.ExperimentalUnsignedTypes::class)

package zhiqiu.crypto

// Ed25519（RFC 8032）纯 Kotlin 实现。
// 256 位整数用 8×UInt32 limb（小端）；域运算模 p = 2^255-19。

private const val NL = 8

private class B(val l: UIntArray) {
    fun copy(): B = B(l.copyOf())
    fun cmp(o: B): Int {
        for (i in NL - 1 downTo 0) if (l[i] != o.l[i]) return if (l[i] > o.l[i]) 1 else -1
        return 0
    }

    fun add(o: B): B {
        val r = UIntArray(NL); var c = 0UL
        for (i in 0 until NL) {
            val s = l[i].toULong() + o.l[i].toULong() + c
            r[i] = s.toUInt(); c = s shr 32
        }
        return B(r)
    }

    fun sub(o: B): B {
        val r = UIntArray(NL); var bw = 0UL
        for (i in 0 until NL) {
            val x = l[i].toULong(); val y = o.l[i].toULong() + bw
            r[i] = (x - y).toUInt(); bw = if (x < y) 1UL else 0UL
        }
        return B(r)
    }

    fun bit(i: Int): Int = (l[i / 32].toInt() ushr (i % 32)) and 1

    fun toBytes(): ByteArray {
        val out = ByteArray(32)
        for (i in 0 until NL) for (j in 0..3) out[i * 4 + j] = ((l[i] shr (8 * j)) and 0xFFu).toByte()
        return out
    }

    companion object {
        val ZERO = B(UIntArray(NL))
        val ONE = B(UIntArray(NL).also { it[0] = 1u })
        fun fromHexLE(hex: String): B {
            val b = hex.fromHex()
            require(b.size == 32)
            return B(UIntArray(NL) { i ->
                var v = 0u
                for (j in 0..3) v = v or ((b[i * 4 + j].toUInt() and 0xFFu) shl (8 * j))
                v
            })
        }

        fun fromBytes(b: ByteArray): B {
            require(b.size == 32)
            return B(UIntArray(NL) { i ->
                var v = 0u
                for (j in 0..3) v = v or ((b[i * 4 + j].toUInt() and 0xFFu) shl (8 * j))
                v
            })
        }
    }
}

private val P = B.fromHexLE("edffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff7f")
private val L = B.fromHexLE("edd3f55c1a631258d69cf7a2def9de1400000000000000000000000000000010")
private val PM2 = B.fromHexLE("ebffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff7f")
private val PEXP = B.fromHexLE("feffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff0f")
private val D = B.fromHexLE("a3785913ca4deb75abd841414d0a700098e879777940c78c73fe6f2bee6c0352")
private val SQRTM1 = B.fromHexLE("b0a00e4a271beec478e42fad0618432fa7d7fb3d99004d2b0bdfc14f8024832b")
private val BY = B.fromHexLE("58" + "66".repeat(31))

private fun modP(a: B): B {
    var r = a
    while (r.cmp(P) >= 0) r = r.sub(P)
    return r
}

private fun fAdd(a: B, b: B): B = modP(a.add(b))
private fun fSub(a: B, b: B): B = if (a.cmp(b) >= 0) a.sub(b) else modP(a.add(P).sub(b))

private const val WL = 9
private val P_WIDE = UIntArray(WL).also {
    for (i in 0 until 8) it[i] = 0xFFFFFFFFu
    it[0] = 0xFFFFFFEDu
    it[7] = 0x7FFFFFFFu
    it[8] = 0u
}

private fun cmpWide(r: UIntArray, w: UIntArray): Int {
    for (i in WL - 1 downTo 0) if (r[i] != w[i]) return if (r[i] > w[i]) 1 else -1
    return 0
}

private fun subWide(r: UIntArray, w: UIntArray) {
    var bw = 0UL
    for (i in 0 until WL) {
        val x = r[i].toULong()
        val y = w[i].toULong() + bw
        r[i] = (x - y).toUInt()
        bw = if (x < y) 1UL else 0UL
    }
}

private fun fMul(a: B, b: B): B {
    val prod = UIntArray(16)
    for (i in 0 until NL) {
        var carry = 0UL
        for (j in 0 until NL) {
            val t = prod[i + j].toULong() + a.l[i].toULong() * b.l[j].toULong() + carry
            prod[i + j] = t.toUInt()
            carry = t shr 32
        }
        prod[i + NL] = (prod[i + NL].toULong() + carry).toUInt()
    }
    // 2^256 ≡ 38 (mod p)，把高 8 limb 折回低位；用 ULong 存中间值避免溢出
    val acc = ULongArray(WL)
    for (i in 0 until NL) acc[i] = prod[i].toULong()
    for (i in 0 until NL) {
        val v = prod[NL + i].toULong() * 38UL
        acc[i] += v and 0xFFFFFFFFUL
        acc[i + 1] += v shr 32
    }
    val r = UIntArray(WL)
    for (i in 0 until WL - 1) {
        r[i] = acc[i].toUInt()
        acc[i + 1] += acc[i] shr 32
    }
    r[WL - 1] = acc[WL - 1].toUInt()
    while (cmpWide(r, P_WIDE) >= 0) subWide(r, P_WIDE)
    return B(UIntArray(NL) { r[it] })
}

private fun fPow(a: B, exp: B): B {
    var r = B.ONE
    for (i in 255 downTo 0) {
        r = fMul(r, r)
        if (exp.bit(i) != 0) r = fMul(r, a)
    }
    return r
}

private fun fInv(a: B): B = fPow(a, PM2)

private data class Pt(val x: B, val y: B)

private val BX: B = run {
    val y2 = fMul(BY, BY)
    val num = fSub(y2, B.ONE)
    val den = fAdd(B.ONE, fMul(D, y2))
    var x = fMul(num, fInv(den))
    x = fPow(x, PEXP)
    if (fMul(fMul(x, x), den).cmp(num) != 0) x = fMul(x, SQRTM1)
    if ((x.l[0] and 1u) != 0u) x = fSub(P, x)
    x
}

private val BASE = Pt(BX, BY)

private fun ptAdd(p: Pt, q: Pt): Pt {
    val k = fMul(fMul(fMul(D, p.x), q.x), fMul(p.y, q.y))
    val i1 = fInv(fAdd(B.ONE, k))
    val i2 = fInv(fSub(B.ONE, k))
    return Pt(
        fMul(fAdd(fMul(p.x, q.y), fMul(q.x, p.y)), i1),
        fMul(fAdd(fMul(p.y, q.y), fMul(p.x, q.x)), i2),
    )
}

private fun ptMul(s: B, p: Pt): Pt {
    var r = Pt(B.ZERO, B.ONE)
    for (i in 255 downTo 0) {
        r = ptAdd(r, r)
        if (s.bit(i) != 0) r = ptAdd(r, p)
    }
    return r
}

private fun ptEncode(p: Pt): ByteArray {
    val out = p.y.toBytes()
    if ((p.x.l[0] and 1u) != 0u) out[31] = (out[31].toInt() or 0x80).toByte()
    return out
}

private fun ptDecode(enc: ByteArray): Pt? {
    if (enc.size != 32) return null
    val sign = (enc[31].toInt() ushr 7) and 1
    val yb = enc.copyOf().also { it[31] = (it[31].toInt() and 0x7f).toByte() }
    val y = B.fromBytes(yb)
    if (y.cmp(P) >= 0) return null
    val y2 = fMul(y, y)
    val num = fSub(y2, B.ONE)
    val den = fAdd(B.ONE, fMul(D, y2))
    var x = fMul(num, fInv(den))
    x = fPow(x, PEXP)
    if (fMul(fMul(x, x), den).cmp(num) != 0) {
        x = fMul(x, SQRTM1)
        if (fMul(fMul(x, x), den).cmp(num) != 0) return null
    }
    if (((x.l[0].toInt() and 1)) != sign) x = fSub(P, x)
    return Pt(x, y)
}

private fun modL512(hash: ByteArray): B {
    val w = UIntArray(16)
    for (i in 0 until 64) w[i / 4] = w[i / 4] or ((hash[i].toUInt() and 0xFFu) shl (8 * (i % 4)))
    var r = B.ZERO
    for (bit in 511 downTo 0) {
        var c = 0u
        val nl = UIntArray(NL)
        for (i in 0 until NL) {
            val v = (r.l[i] shl 1) or c
            c = r.l[i] shr 31
            nl[i] = v
        }
        r = B(nl)
        if (((w[bit / 32].toInt() ushr (bit % 32)) and 1) != 0) r = r.add(B.ONE)
        if (r.cmp(L) >= 0) r = r.sub(L)
    }
    return r
}

private fun mulModL(a: B, b: B): B {
    val prod = UIntArray(16)
    for (i in 0 until NL) {
        var carry = 0UL
        for (j in 0 until NL) {
            val t = prod[i + j].toULong() + a.l[i].toULong() * b.l[j].toULong() + carry
            prod[i + j] = t.toUInt(); carry = t shr 32
        }
        prod[i + NL] = (prod[i + NL].toULong() + carry).toUInt()
    }
    var r = B.ZERO
    for (bit in 511 downTo 0) {
        var c = 0u
        val nl = UIntArray(NL)
        for (i in 0 until NL) {
            val v = (r.l[i] shl 1) or c
            c = r.l[i] shr 31
            nl[i] = v
        }
        r = B(nl)
        if (((prod[bit / 32].toInt() ushr (bit % 32)) and 1) != 0) r = r.add(B.ONE)
        if (r.cmp(L) >= 0) r = r.sub(L)
    }
    return r
}

private fun addModL(a: B, b: B): B {
    val s = a.add(b)
    return if (s.cmp(L) >= 0) s.sub(L) else s
}

private fun clamped(seed: ByteArray): B {
    val h = sha512(seed)
    val a = h.copyOfRange(0, 32)
    a[0] = (a[0].toInt() and 0xF8).toByte()
    a[31] = ((a[31].toInt() and 0x7F) or 0x40).toByte()
    return B.fromBytes(a)
}

/** 从 32 字节 seed 派生 Ed25519 公钥（32 字节）。 */
fun ed25519PublicKeyFromSeed(seed: ByteArray): ByteArray {
    require(seed.size == 32) { "Ed25519 seed 须为 32 字节" }
    return ptEncode(ptMul(clamped(seed), BASE))
}

/** Ed25519 签名（RFC 8032），返回 64 字节 `R || S`。 */
fun ed25519Sign(seed: ByteArray, message: ByteArray): ByteArray {
    require(seed.size == 32) { "Ed25519 seed 须为 32 字节" }
    val h = sha512(seed)
    val aBytes = h.copyOfRange(0, 32).also {
        it[0] = (it[0].toInt() and 0xF8).toByte()
        it[31] = ((it[31].toInt() and 0x7F) or 0x40).toByte()
    }
    val a = B.fromBytes(aBytes)
    val prefix = h.copyOfRange(32, 64)
    val publicKey = ptEncode(ptMul(a, BASE))
    val r = modL512(sha512(prefix + message))
    val R = ptEncode(ptMul(r, BASE))
    val k = modL512(sha512(R + publicKey + message))
    val s = addModL(r, mulModL(k, a))
    return R + s.toBytes()
}

/** Ed25519 验签（RFC 8032，cofactorless）。 */
fun ed25519Verify(publicKey: ByteArray, message: ByteArray, signature: ByteArray): Boolean {
    if (publicKey.size != 32 || signature.size != 64) return false
    val A = ptDecode(publicKey) ?: return false
    val R = ptDecode(signature.copyOfRange(0, 32)) ?: return false
    val s = B.fromBytes(signature.copyOfRange(32, 64))
    if (s.cmp(L) >= 0) return false
    val k = modL512(sha512(signature.copyOfRange(0, 32) + publicKey + message))
    val lhs = ptEncode(ptMul(s, BASE))
    val rhs = ptEncode(ptAdd(R, ptMul(k, A)))
    return constantTimeEquals(lhs, rhs)
}
