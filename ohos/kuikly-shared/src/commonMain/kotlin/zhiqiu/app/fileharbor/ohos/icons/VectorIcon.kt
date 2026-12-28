package zhiqiu.app.fileharbor.ohos.icons

import androidx.compose.runtime.Composable
import com.tencent.kuikly.compose.foundation.Canvas
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.graphics.Color
import com.tencent.kuikly.compose.ui.graphics.Path
import com.tencent.kuikly.compose.ui.graphics.StrokeCap
import com.tencent.kuikly.compose.ui.graphics.StrokeJoin
import com.tencent.kuikly.compose.ui.graphics.drawscope.Fill
import com.tencent.kuikly.compose.ui.graphics.drawscope.Stroke

/**
 * 鸿蒙端真矢量图标渲染（Kuikly Compose）：把开源 SVG path 数据解析为 Kuikly [Path]，
 * 经 Canvas.drawPath 描边/填充。数据取自主应用 okui/oink 的 OinkIcons（20x20 描线）与
 * Material Icons（24x24 填充），与 FileTypeIcons 的类型映射保持一致，替代字符占位。
 */
data class VectorGlyph(
    val paths: List<String>,
    val viewport: Float = 20f,
    val fill: Boolean = false,
    val strokeWidth: Float = 1.8f,
)

@Composable
fun VectorIcon(
    glyph: VectorGlyph,
    tint: Color,
    modifier: Modifier,
) {
    Canvas(modifier = modifier) {
        val scale = size.width / glyph.viewport
        val path = Path()
        for (op in glyph.paths.flatMap { parseSvgPath(it, scale) }) {
            when (op) {
                is PathOp.MoveTo -> path.moveTo(op.x, op.y)
                is PathOp.LineTo -> path.lineTo(op.x, op.y)
                is PathOp.QuadTo -> path.quadraticBezierTo(op.x1, op.y1, op.x2, op.y2)
                is PathOp.CubicTo -> path.cubicTo(op.x1, op.y1, op.x2, op.y2, op.x3, op.y3)
                PathOp.Close -> path.close()
            }
        }
        val style = if (glyph.fill) {
            Fill
        } else {
            Stroke(
                width = glyph.strokeWidth * scale,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            )
        }
        drawPath(path = path, color = tint, style = style)
    }
}
