package com.google.zxing

/** 鸿蒙侧 zxing 兼容层：QRCodeWriter 生成真二维码 BitMatrix（纯 Kotlin 算法实现）。 */

enum class BarcodeFormat { QR_CODE }

enum class EncodeHintType { ERROR_CORRECTION, CHARACTER_SET, MARGIN }
