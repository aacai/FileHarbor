package zhiqiu.app.fileobservers.ui.screen.iranalyzer.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import zhiqiu.app.fileobservers.core.util.BasicBlock
import zhiqiu.app.fileobservers.core.util.CfgEdge
import zhiqiu.app.fileobservers.core.util.EdgeType
import zhiqiu.app.fileobservers.ui.screen.iranalyzer.layout.CfgLayout
import zhiqiu.app.fileobservers.ui.screen.iranalyzer.layout.LayoutConfig
import zhiqiu.app.fileobservers.ui.screen.iranalyzer.layout.LayoutEdge
import zhiqiu.app.fileobservers.ui.screen.iranalyzer.layout.LayoutNode
import zhiqiu.app.fileobservers.ui.screen.iranalyzer.layout.SugiyamaLayout

@Composable
fun CfgView(
    blocks: List<BasicBlock>,
    edges: List<CfgEdge>,
    selectedBlockId: Int?,
    onBlockClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    val config = remember(density) {
        LayoutConfig(
            charWidth = with(density) { 7.dp.toPx() },
            lineHeight = with(density) { 16.dp.toPx() },
            nodeHorizontalPadding = with(density) { 16.dp.toPx() },
            nodeVerticalPadding = with(density) { 8.dp.toPx() },
            layerGap = with(density) { 60.dp.toPx() },
            nodeGap = with(density) { 24.dp.toPx() },
            headerHeight = with(density) { 22.dp.toPx() },
            cornerRadius = with(density) { 8.dp.toPx() }
        )
    }

    val layout = remember(blocks, edges, config) {
        SugiyamaLayout.layout(blocks, edges, config)
    }

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val textMeasurer = rememberTextMeasurer()
    val textStyle = TextStyle(fontSize = 11.sp)

    val nodeColor = Color(0xFF1E88E5)
    val selectedNodeColor = Color(0xFFFF6D00)
    val headerColor = Color(0xFF1565C0)
    val selectedHeaderColor = Color(0xFFBF360C)
    val textColor = Color.White
    val bgColor = Color(0xFFE3F2FD)
    val selectedBgColor = Color(0xFFFFF3E0)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(0.2f, 5f)
                    offsetX += pan.x
                    offsetY += pan.y
                }
            }
    ) {
        drawContext.canvas.nativeCanvas.save()
        drawContext.canvas.nativeCanvas.translate(offsetX, offsetY)
        drawContext.canvas.nativeCanvas.scale(scale, scale)

        val padding = with(density) { 24.dp.toPx() }

        val visibleLeft = -offsetX / scale - padding * 2
        val visibleTop = -offsetY / scale - padding * 2
        val visibleRight = (size.width - offsetX) / scale + padding * 2
        val visibleBottom = (size.height - offsetY) / scale + padding * 2

        for (edge in layout.edges) {
            drawEdge(edge, layout, padding)
        }

        for (node in layout.nodes) {
            val nodeLeft = node.x + padding
            val nodeTop = node.y + padding
            val nodeRight = nodeLeft + node.width
            val nodeBottom = nodeTop + node.height

            if (nodeRight < visibleLeft || nodeLeft > visibleRight ||
                nodeBottom < visibleTop || nodeTop > visibleBottom
            ) continue

            val isSelected = node.block.id == selectedBlockId
            drawNode(
                node = node,
                isSelected = isSelected,
                nodeColor = if (isSelected) selectedNodeColor else nodeColor,
                headerColor = if (isSelected) selectedHeaderColor else headerColor,
                bgColor = if (isSelected) selectedBgColor else bgColor,
                textColor = textColor,
                textMeasurer = textMeasurer,
                textStyle = textStyle,
                padding = padding,
                config = config,
                onClick = onBlockClick
            )
        }

        drawContext.canvas.nativeCanvas.restore()
    }
}

private fun DrawScope.drawEdge(
    edge: LayoutEdge,
    layout: CfgLayout,
    padding: Float
) {
    val fromNode = layout.nodes.find { it.block.id == edge.fromId } ?: return
    val toNode = layout.nodes.find { it.block.id == edge.toId } ?: return

    val startX = fromNode.x + fromNode.width / 2 + padding
    val startY = fromNode.y + fromNode.height + padding
    val endX = toNode.x + toNode.width / 2 + padding
    val endY = toNode.y + padding

    val color = when (edge.type) {
        EdgeType.CONDITIONAL_TRUE -> Color(0xFF4CAF50)
        EdgeType.CONDITIONAL_FALSE -> Color(0xFFF44336)
        EdgeType.UNCONDITIONAL -> Color(0xFF9E9E9E)
        EdgeType.FALL_THROUGH -> Color(0xFF90A4AE)
        EdgeType.SWITCH -> Color(0xFFFF9800)
        EdgeType.EXCEPTION -> Color(0xFFE91E63)
    }

    val strokeWidth = when (edge.type) {
        EdgeType.EXCEPTION -> 1.5f
        EdgeType.FALL_THROUGH -> 1.5f
        else -> 2f
    }

    val pathEffect = when (edge.type) {
        EdgeType.EXCEPTION -> PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        else -> null
    }

    val path = Path()
    path.moveTo(startX, startY)

    val midY = (startY + endY) / 2f
    path.cubicTo(
        startX, midY,
        endX, midY,
        endX, endY
    )

    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = strokeWidth,
            pathEffect = pathEffect
        )
    )

    val arrowSize = 8f
    val arrowPath = Path()
    arrowPath.moveTo(endX, endY)
    arrowPath.lineTo(endX - arrowSize / 2, endY - arrowSize)
    arrowPath.lineTo(endX + arrowSize / 2, endY - arrowSize)
    arrowPath.close()
    drawPath(arrowPath, color)
}

private fun DrawScope.drawNode(
    node: LayoutNode,
    isSelected: Boolean,
    nodeColor: Color,
    headerColor: Color,
    bgColor: Color,
    textColor: Color,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    textStyle: TextStyle,
    padding: Float,
    config: LayoutConfig,
    onClick: (Int) -> Unit
) {
    val x = node.x + padding
    val y = node.y + padding
    val width = node.width
    val height = node.height
    val cornerRadius = config.cornerRadius

    drawRoundRect(
        color = Color(0x33000000),
        topLeft = Offset(x + 2, y + 2),
        size = Size(width, height),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius)
    )

    drawRoundRect(
        color = bgColor,
        topLeft = Offset(x, y),
        size = Size(width, height),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius)
    )

    val headerHeight = config.headerHeight
    drawRoundRect(
        color = headerColor,
        topLeft = Offset(x, y),
        size = Size(width, headerHeight),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius)
    )
    drawRect(
        color = headerColor,
        topLeft = Offset(x, y + headerHeight - cornerRadius),
        size = Size(width, cornerRadius)
    )

    drawRoundRect(
        color = if (isSelected) nodeColor else Color(0xFFB0BEC5),
        topLeft = Offset(x, y),
        size = Size(width, height),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius),
        style = Stroke(width = if (isSelected) 2.5f else 1f)
    )

    val headerText = "BB${node.block.id}"
    drawText(
        textMeasurer = textMeasurer,
        text = headerText,
        topLeft = Offset(x + 6, y + 2),
        style = textStyle.copy(color = textColor),
        softWrap = false,
        overflow = TextOverflow.Visible
    )

    val lineSpacing = config.lineHeight
    node.block.instructions.forEachIndexed { index, inst ->
        val text = "${inst.opcode} ${inst.registers} ${inst.extra}".trim()
        drawText(
            textMeasurer = textMeasurer,
            text = text,
            topLeft = Offset(x + 6, y + headerHeight + 4 + index * lineSpacing),
            style = textStyle.copy(color = Color(0xFF212121)),
            softWrap = false,
            overflow = TextOverflow.Visible
        )
    }
}
