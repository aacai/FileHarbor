package zhiqiu.app.fileobservers.ui.component.liquidglass

import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.random.Random

/**
 * 磨砂档位。
 */
enum class LiquidGlassStyle {
    Crisp,
    Frosted,
    Overlay,
}

private const val NOISE_SIZE = 256

/**
 * 先生成高对比灰度噪点，再做近似高斯的三次盒式模糊，得到云状磨砂颗粒。
 */
private val FrostNoise: ImageBitmap by lazy {
    val rnd = Random(20240816)
    val n = NOISE_SIZE * NOISE_SIZE
    var lum = FloatArray(n) { 0.25f + rnd.nextFloat() * 0.75f }
    lum = boxBlur(lum, NOISE_SIZE, NOISE_SIZE, radius = 6)
    lum = boxBlur(lum, NOISE_SIZE, NOISE_SIZE, radius = 6)
    lum = boxBlur(lum, NOISE_SIZE, NOISE_SIZE, radius = 6)
    val bitmap = ImageBitmap(NOISE_SIZE, NOISE_SIZE, ImageBitmapConfig.Argb8888)
    val canvas = Canvas(bitmap)
    val paint = Paint()
    for (y in 0 until NOISE_SIZE) {
        for (x in 0 until NOISE_SIZE) {
            val v = lum[y * NOISE_SIZE + x].coerceIn(0f, 1f)
            paint.color = Color(v, v, v, 0.55f)
            canvas.drawRect(
                x.toFloat(),
                y.toFloat(),
                (x + 1).toFloat(),
                (y + 1).toFloat(),
                paint,
            )
        }
    }
    bitmap
}

private fun boxBlur(src: FloatArray, w: Int, h: Int, radius: Int): FloatArray {
    val tmp = FloatArray(src.size)
    val out = FloatArray(src.size)
    val span = radius * 2 + 1
    val inv = 1f / span
    for (y in 0 until h) {
        val row = y * w
        var sum = 0f
        for (i in -radius..radius) {
            sum += src[row + i.coerceIn(0, w - 1)]
        }
        for (x in 0 until w) {
            tmp[row + x] = sum * inv
            val drop = src[row + (x - radius).coerceIn(0, w - 1)]
            val add = src[row + (x + radius + 1).coerceIn(0, w - 1)]
            sum += add - drop
        }
    }
    for (x in 0 until w) {
        var sum = 0f
        for (i in -radius..radius) {
            sum += tmp[i.coerceIn(0, h - 1) * w + x]
        }
        for (y in 0 until h) {
            out[y * w + x] = sum * inv
            val drop = tmp[(y - radius).coerceIn(0, h - 1) * w + x]
            val add = tmp[(y + radius + 1).coerceIn(0, h - 1) * w + x]
            sum += add - drop
        }
    }
    return out
}

private fun frostFillColor(
    surfaceTint: Color,
    fillAlpha: Float?,
): Color {
    val fill = if (surfaceTint.isSpecified) {
        surfaceTint
    } else {
        Color.White.copy(alpha = 0.90f)
    }
    return if (fillAlpha != null) fill.copy(alpha = fillAlpha) else fill
}

private fun frostGrainAlpha(style: LiquidGlassStyle): Float = when (style) {
    LiquidGlassStyle.Frosted -> 0.32f
    LiquidGlassStyle.Overlay -> 0.16f
    LiquidGlassStyle.Crisp -> 0.10f
}

private fun frostElevation(style: LiquidGlassStyle): Float = when (style) {
    LiquidGlassStyle.Crisp -> 2f
    LiquidGlassStyle.Frosted -> 6f
    LiquidGlassStyle.Overlay -> 1f
}

private fun DrawScope.shapeClipPath(shape: Shape): Path {
    val path = Path()
    when (val outline = shape.createOutline(size, layoutDirection, this)) {
        is Outline.Rectangle -> path.addRect(outline.rect)
        is Outline.Rounded -> path.addRoundRect(outline.roundRect)
        is Outline.Generic -> path.addPath(outline.path)
    }
    return path
}

private fun DrawScope.drawFrostSurface(fill: Color, grainAlpha: Float) {
    drawRect(color = fill)
    drawRect(
        brush = Brush.linearGradient(
            0.0f to Color.White.copy(alpha = 0.28f),
            0.40f to Color.White.copy(alpha = 0.08f),
            1.0f to Color.Transparent,
            start = Offset.Zero,
            end = Offset(0f, size.height * 0.6f),
        ),
        size = size,
    )
    val step = NOISE_SIZE
    var y = 0
    while (y < size.height.toInt()) {
        var x = 0
        while (x < size.width.toInt()) {
            drawImage(
                image = FrostNoise,
                dstOffset = IntOffset(x, y),
                dstSize = IntSize(step, step),
                alpha = grainAlpha,
            )
            x += step
        }
        y += step
    }
}

private fun Modifier.frostClipAndShadow(style: LiquidGlassStyle, shape: Shape): Modifier {
    val elevation = frostElevation(style)
    return graphicsLayer {
        shadowElevation = elevation
        this.shape = shape
        clip = true
    }
}

private fun Modifier.frostBorder(shape: Shape): Modifier = border(
    width = 1.dp,
    brush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.45f),
            Color.White.copy(alpha = 0.08f),
        )
    ),
    shape = shape,
)

/**
 * 磨砂玻璃：底色 + 高斯化噪点 + 内高光 + 轻阴影。
 * 内容（字/图标）画在磨砂之上，不会被糊掉。
 */
fun Modifier.liquidGlass(
    style: LiquidGlassStyle = LiquidGlassStyle.Crisp,
    shape: Shape,
    surfaceTint: Color = Color.Unspecified,
    fillAlpha: Float? = null,
): Modifier {
    val fill = frostFillColor(surfaceTint, fillAlpha)
    val grainAlpha = frostGrainAlpha(style)
    return this
        .frostClipAndShadow(style, shape)
        .drawWithContent {
            clipPath(shapeClipPath(shape)) {
                drawFrostSurface(fill, grainAlpha)
                this@drawWithContent.drawContent()
            }
        }
        .frostBorder(shape)
}

/**
 * 下拉菜单专用：不走 graphicsLayer 阴影。
 * 桌面 Skiko 上 shadowElevation + 直角 fill + 圆角描边会叠成「灰框套白块」。
 */
fun Modifier.liquidGlassMenu(
    shape: Shape,
    surfaceTint: Color = Color.Unspecified,
): Modifier {
    val fill = frostFillColor(surfaceTint, null)
    val grainAlpha = frostGrainAlpha(LiquidGlassStyle.Frosted)
    return this
        .drawWithContent {
            clipPath(shapeClipPath(shape)) {
                drawFrostSurface(fill, grainAlpha)
                this@drawWithContent.drawContent()
            }
        }
        .frostBorder(shape)
}

@Composable
internal fun glassSurfaceTint(isDark: Boolean = isSystemInDarkTheme()): Color {
    val scheme = MaterialTheme.colorScheme
    return if (isDark) {
        scheme.surface.copy(alpha = 0.88f)
    } else {
        Color.White.copy(alpha = 0.90f)
    }
}
