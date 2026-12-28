package com.google.zxing.common

/** 二维码位矩阵。 */
class BitMatrix(private val _width: Int, private val _height: Int) {
    private val bits = BooleanArray(_width * _height)
    val width: Int get() = _width
    val height: Int get() = _height
    fun getWidth(): Int = _width
    fun getHeight(): Int = _height
    operator fun get(x: Int, y: Int): Boolean = bits[y * _width + x]
    fun set(x: Int, y: Int) { bits[y * _width + x] = true }
    fun unset(x: Int, y: Int) { bits[y * _width + x] = false }
    fun set(x: Int, y: Int, value: Boolean) { bits[y * _width + x] = value }
}
