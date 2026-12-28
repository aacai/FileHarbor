package zhiqiu.app.fileharbor.ohos.icons

import com.tencent.kuikly.core.base.Color
import com.tencent.kuikly.core.base.ViewContainer
import com.tencent.kuikly.core.views.Canvas
import com.tencent.kuikly.core.views.CanvasContext

/**
 * 鸿蒙端真矢量图标渲染（Kuikly DSL）：供传统 ViewContainer 页面（签名管理等）使用，
 * 与 Compose 版 VectorIcon 共用 [parseSvgPath] 与 [VectorGlyphs] 的开源 path 数据。
 */
fun ViewContainer<*, *>.dslVectorIcon(glyph: VectorGlyph, color: Color, size: Float) {
    Canvas({
        attr {
            width(size)
            height(size)
        }
    }) { context, width, height ->
        drawGlyph(context, glyph, color, width, height)
    }
}

private fun drawGlyph(context: CanvasContext, glyph: VectorGlyph, color: Color, width: Float, height: Float) {
    val scale = width / glyph.viewport
    context.beginPath()
    for (op in glyph.paths.flatMap { parseSvgPath(it, scale) }) {
        when (op) {
            is PathOp.MoveTo -> context.moveTo(op.x, op.y)
            is PathOp.LineTo -> context.lineTo(op.x, op.y)
            is PathOp.QuadTo -> context.quadraticCurveTo(op.x1, op.y1, op.x2, op.y2)
            is PathOp.CubicTo -> context.bezierCurveTo(op.x1, op.y1, op.x2, op.y2, op.x3, op.y3)
            PathOp.Close -> context.closePath()
        }
    }
    if (glyph.fill) {
        context.fillStyle(color)
        context.fill()
    } else {
        context.strokeStyle(color)
        context.lineWidth(glyph.strokeWidth * scale)
        context.stroke()
    }
}
