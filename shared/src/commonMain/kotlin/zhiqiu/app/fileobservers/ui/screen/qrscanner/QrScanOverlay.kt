package zhiqiu.app.fileobservers.ui.screen.qrscanner

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.m3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.qr_scan_hint
import org.jetbrains.compose.resources.stringResource

@Composable
fun QrScanOverlay(
    modifier: Modifier = Modifier,
    scanBoxSize: Dp = 280.dp,
    cornerLength: Dp = 32.dp,
    cornerStrokeWidth: Dp = 4.dp,
    scanLineColor: Color = Color(0xFF00E676),
    maskColor: Color = Color.Black.copy(alpha = 0.6f),
    cornerColor: Color = Color(0xFF00E676)
) {
    val density = LocalDensity.current
    val scanBoxSizePx = with(density) { scanBoxSize.toPx() }
    val cornerLengthPx = with(density) { cornerLength.toPx() }
    val cornerStrokeWidthPx = with(density) { cornerStrokeWidth.toPx() }

    val infiniteTransition = rememberInfiniteTransition(label = "scan_line")
    val scanLineY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scan_line_y"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val boxLeft = (size.width - scanBoxSizePx) / 2f
            val boxTop = (size.height - scanBoxSizePx) / 2f
            val boxRight = boxLeft + scanBoxSizePx
            val boxBottom = boxTop + scanBoxSizePx

            val cornerRadius = 8.dp.toPx()

            val clipPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(
                            left = boxLeft,
                            top = boxTop,
                            right = boxRight,
                            bottom = boxBottom
                        ),
                        cornerRadius = CornerRadius(cornerRadius, cornerRadius)
                    )
                )
            }

            clipPath(clipPath, clipOp = ClipOp.Difference) {
                drawRect(color = maskColor)
            }

            drawCorners(
                boxLeft = boxLeft,
                boxTop = boxTop,
                boxRight = boxRight,
                boxBottom = boxBottom,
                cornerLength = cornerLengthPx,
                strokeWidth = cornerStrokeWidthPx,
                color = cornerColor,
                cornerRadius = cornerRadius
            )

            val lineY = boxTop + scanLineY * scanBoxSizePx
            drawScanLine(
                x = boxLeft + cornerRadius,
                y = lineY,
                width = scanBoxSizePx - cornerRadius * 2,
                color = scanLineColor
            )
        }

        Text(
            text = stringResource(Res.string.qr_scan_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.9f),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 64.dp)
        )
    }
}

private fun DrawScope.drawCorners(
    boxLeft: Float,
    boxTop: Float,
    boxRight: Float,
    boxBottom: Float,
    cornerLength: Float,
    strokeWidth: Float,
    color: Color,
    cornerRadius: Float
) {
    val halfStroke = strokeWidth / 2f

    drawLine(
        color = color,
        start = Offset(boxLeft + cornerRadius, boxTop + halfStroke),
        end = Offset(boxLeft + cornerLength, boxTop + halfStroke),
        strokeWidth = strokeWidth
    )
    drawLine(
        color = color,
        start = Offset(boxLeft + halfStroke, boxTop + cornerRadius),
        end = Offset(boxLeft + halfStroke, boxTop + cornerLength),
        strokeWidth = strokeWidth
    )

    drawLine(
        color = color,
        start = Offset(boxRight - cornerLength, boxTop + halfStroke),
        end = Offset(boxRight - cornerRadius, boxTop + halfStroke),
        strokeWidth = strokeWidth
    )
    drawLine(
        color = color,
        start = Offset(boxRight - halfStroke, boxTop + cornerRadius),
        end = Offset(boxRight - halfStroke, boxTop + cornerLength),
        strokeWidth = strokeWidth
    )

    drawLine(
        color = color,
        start = Offset(boxLeft + cornerRadius, boxBottom - halfStroke),
        end = Offset(boxLeft + cornerLength, boxBottom - halfStroke),
        strokeWidth = strokeWidth
    )
    drawLine(
        color = color,
        start = Offset(boxLeft + halfStroke, boxBottom - cornerLength),
        end = Offset(boxLeft + halfStroke, boxBottom - cornerRadius),
        strokeWidth = strokeWidth
    )

    drawLine(
        color = color,
        start = Offset(boxRight - cornerLength, boxBottom - halfStroke),
        end = Offset(boxRight - cornerRadius, boxBottom - halfStroke),
        strokeWidth = strokeWidth
    )
    drawLine(
        color = color,
        start = Offset(boxRight - halfStroke, boxBottom - cornerLength),
        end = Offset(boxRight - halfStroke, boxBottom - cornerRadius),
        strokeWidth = strokeWidth
    )
}

private fun DrawScope.drawScanLine(
    x: Float,
    y: Float,
    width: Float,
    color: Color
) {
    val lineHeight = 2.dp.toPx()
    val shadowHeight = 12.dp.toPx()

    drawRect(
        color = color.copy(alpha = 0.15f),
        topLeft = Offset(x, y - shadowHeight / 2),
        size = Size(width, shadowHeight)
    )

    drawRect(
        color = color,
        topLeft = Offset(x, y - lineHeight / 2),
        size = Size(width, lineHeight)
    )
}
