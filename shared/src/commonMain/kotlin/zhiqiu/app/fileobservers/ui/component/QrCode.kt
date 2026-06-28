package zhiqiu.app.fileobservers.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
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
    val bitMatrix = remember(content) {
        generateQrCodeMatrix(content)
    }

    if (bitMatrix != null) {
        Canvas(modifier = modifier.size(size)) {
            val cellSize = this.size.width / bitMatrix.width
            for (x in 0 until bitMatrix.width) {
                for (y in 0 until bitMatrix.height) {
                    val color = if (bitMatrix[x, y]) darkColor else lightColor
                    drawRect(
                        color = color,
                        topLeft = Offset(x * cellSize, y * cellSize),
                        size = Size(cellSize, cellSize)
                    )
                }
            }
        }
    }
}

private fun generateQrCodeMatrix(content: String, size: Int = 256): BitMatrix? {
    return try {
        val hints = hashMapOf<EncodeHintType, Any>(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1
        )
        val writer = QRCodeWriter()
        writer.encode(content, BarcodeFormat.QR_CODE, size, size, hints)
    } catch (e: Exception) {
        null
    }
}
