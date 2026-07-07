package zhiqiu.app.fileobservers.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Canvas as GraphicsCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

@Composable
fun QrCode(
    content: String,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp,
    darkColor: Color = Color.Black,
    lightColor: Color = Color.White
) {
    // 将二维码一次性渲染为位图并缓存，重绘时仅做一次 drawImage，
    // 避免每帧用双重循环逐格绘制数万个 drawRect 导致的卡顿。
    val bitmap = remember(content, darkColor, lightColor) {
        generateQrBitmap(content, darkColor, lightColor)
    }

    if (bitmap != null) {
        Canvas(modifier = modifier.size(size)) {
            drawImage(
                image = bitmap,
                dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt())
            )
        }
    }
}

private fun generateQrBitmap(content: String, darkColor: Color, lightColor: Color): ImageBitmap? {
    return try {
        val hints = hashMapOf<EncodeHintType, Any>(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1
        )
        val writer = QRCodeWriter()
        val bitMatrix: BitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, 256, 256, hints)
        val width = bitMatrix.width
        val height = bitMatrix.height

        val imageBitmap = ImageBitmap(width, height)
        val canvas = GraphicsCanvas(imageBitmap)
        val paint = Paint().apply { this.color = lightColor }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.color = darkColor
        for (x in 0 until width) {
            for (y in 0 until height) {
                if (bitMatrix[x, y]) {
                    canvas.drawRect(
                        x.toFloat(), y.toFloat(), (x + 1).toFloat(), (y + 1).toFloat(), paint
                    )
                }
            }
        }
        imageBitmap
    } catch (e: Exception) {
        null
    }
}
