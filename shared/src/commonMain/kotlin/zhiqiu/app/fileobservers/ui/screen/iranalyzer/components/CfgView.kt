package zhiqiu.app.fileobservers.ui.screen.iranalyzer.components
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.basic.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
import kotlin.math.cos
import kotlin.math.sin

private val EdgeTrue = Color(0xFF2E7D32)
private val EdgeFalse = Color(0xFFC62828)
private val EdgeGoto = Color(0xFF607D8B)
private val EdgeFall = Color(0xFF90A4AE)
private val EdgeSwitch = Color(0xFF6A1B9A)
private val EdgeExc = Color(0xFFEF6C00)

@Composable
fun CfgView(
    blocks: List<BasicBlock>,
    edges: List<CfgEdge>,
    selectedBlockId: Int?,
    onBlockClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val scheme = MaterialTheme.colorScheme

    val canvasBg = scheme.surfaceContainerLowest
    val gridColor = scheme.outlineVariant.copy(alpha = 0.35f)
    val nodeFill = scheme.surface
    val nodeFillSelected = scheme.primaryContainer.copy(alpha = 0.35f)
    val headerFill = scheme.surfaceContainerHigh
    val headerFillSelected = scheme.primary.copy(alpha = 0.88f)
    val headerText = scheme.onSurface
    val headerTextSelected = scheme.onPrimary
    val bodyText = scheme.onSurface.copy(alpha = 0.88f)
    val borderDefault = scheme.outlineVariant
    val borderSelected = scheme.primary
    val shadow = scheme.scrim.copy(alpha = 0.08f)

    val config = remember(density) {
        LayoutConfig(
            charWidth = with(density) { 7.2.dp.toPx() },
            lineHeight = with(density) { 15.dp.toPx() },
            nodeHorizontalPadding = with(density) { 14.dp.toPx() },
            nodeVerticalPadding = with(density) { 10.dp.toPx() },
            layerGap = with(density) { 72.dp.toPx() },
            nodeGap = with(density) { 28.dp.toPx() },
            headerHeight = with(density) { 24.dp.toPx() },
            cornerRadius = with(density) { 10.dp.toPx() }
        )
    }

    val layout = remember(blocks, edges, config) {
        SugiyamaLayout.layout(blocks, edges, config)
    }

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val textMeasurer = rememberTextMeasurer()
    val headerStyle = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = FontFamily.Monospace
    )
    val bodyStyle = TextStyle(
        fontSize = 11.sp,
        fontFamily = FontFamily.Monospace
    )
    val edgeLabelStyle = TextStyle(
        fontSize = 9.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = FontFamily.Monospace
    )

    val contentPadding = with(density) { 28.dp.toPx() }

    Box(
        modifier = modifier
            .background(canvasBg)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(layout, contentPadding) {
                    detectTapGestures { tap ->
                        val worldX = (tap.x - offsetX) / scale - contentPadding
                        val worldY = (tap.y - offsetY) / scale - contentPadding
                        val hit = layout.nodes.lastOrNull { node ->
                            worldX >= node.x && worldX <= node.x + node.width &&
                                worldY >= node.y && worldY <= node.y + node.height
                        }
                        if (hit != null) {
                            onBlockClick(hit.block.id)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.2f, 5f)
                        offsetX += pan.x
                        offsetY += pan.y
                    }
                }
        ) {
            drawGrid(gridColor, scale, offsetX, offsetY)

            drawContext.canvas.nativeCanvas.save()
            drawContext.canvas.nativeCanvas.translate(offsetX, offsetY)
            drawContext.canvas.nativeCanvas.scale(scale, scale)

            val visibleLeft = -offsetX / scale - contentPadding * 2
            val visibleTop = -offsetY / scale - contentPadding * 2
            val visibleRight = (size.width - offsetX) / scale + contentPadding * 2
            val visibleBottom = (size.height - offsetY) / scale + contentPadding * 2

            for (edge in layout.edges) {
                drawEdge(
                    edge = edge,
                    layout = layout,
                    padding = contentPadding,
                    labelStyle = edgeLabelStyle,
                    textMeasurer = textMeasurer
                )
            }

            for (node in layout.nodes) {
                val nodeLeft = node.x + contentPadding
                val nodeTop = node.y + contentPadding
                val nodeRight = nodeLeft + node.width
                val nodeBottom = nodeTop + node.height

                if (nodeRight < visibleLeft || nodeLeft > visibleRight ||
                    nodeBottom < visibleTop || nodeTop > visibleBottom
                ) continue

                val isSelected = node.block.id == selectedBlockId
                drawNode(
                    node = node,
                    isSelected = isSelected,
                    fill = if (isSelected) nodeFillSelected else nodeFill,
                    headerFill = if (isSelected) headerFillSelected else headerFill,
                    headerTextColor = if (isSelected) headerTextSelected else headerText,
                    bodyTextColor = bodyText,
                    borderColor = if (isSelected) borderSelected else borderDefault,
                    shadowColor = shadow,
                    textMeasurer = textMeasurer,
                    headerStyle = headerStyle,
                    bodyStyle = bodyStyle,
                    padding = contentPadding,
                    config = config
                )
            }

            drawContext.canvas.nativeCanvas.restore()
        }

        CfgLegend(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        )
    }
}

@Composable
private fun CfgLegend(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = OinkTheme.colors.surface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(10.dp),
        tonalElevation = 1.dp,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            LegendRow(EdgeTrue, "true")
            LegendRow(EdgeFalse, "false")
            LegendRow(EdgeGoto, "goto")
            LegendRow(EdgeExc, "exc", dashed = true)
        }
    }
}

@Composable
private fun LegendRow(color: Color, label: String, dashed: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Canvas(modifier = Modifier.size(width = 18.dp, height = 3.dp)) {
            drawLine(
                color = color,
                start = Offset(0f, size.height / 2),
                end = Offset(size.width, size.height / 2),
                strokeWidth = size.height,
                pathEffect = if (dashed) {
                    PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
                } else null
            )
        }
        Spacer(Modifier.width(6.dp))
        BasicText(
            text = label,
            style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2)
        )
    }
}

private fun DrawScope.drawGrid(color: Color, scale: Float, offsetX: Float, offsetY: Float) {
    val step = 24f * scale
    if (step < 8f) return
    val startX = offsetX % step
    val startY = offsetY % step
    var x = startX
    while (x < size.width) {
        drawLine(color, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += step
    }
    var y = startY
    while (y < size.height) {
        drawLine(color, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += step
    }
}

private fun edgeColor(type: EdgeType): Color = when (type) {
    EdgeType.CONDITIONAL_TRUE -> EdgeTrue
    EdgeType.CONDITIONAL_FALSE -> EdgeFalse
    EdgeType.UNCONDITIONAL -> EdgeGoto
    EdgeType.FALL_THROUGH -> EdgeFall
    EdgeType.SWITCH -> EdgeSwitch
    EdgeType.EXCEPTION -> EdgeExc
}

private fun edgeShortLabel(type: EdgeType): String? = when (type) {
    EdgeType.CONDITIONAL_TRUE -> "T"
    EdgeType.CONDITIONAL_FALSE -> "F"
    EdgeType.EXCEPTION -> "E"
    EdgeType.SWITCH -> "S"
    else -> null
}

private fun DrawScope.drawEdge(
    edge: LayoutEdge,
    layout: CfgLayout,
    padding: Float,
    labelStyle: TextStyle,
    textMeasurer: androidx.compose.ui.text.TextMeasurer
) {
    val fromNode = layout.nodes.find { it.block.id == edge.fromId } ?: return
    val toNode = layout.nodes.find { it.block.id == edge.toId } ?: return

    val startX = fromNode.x + fromNode.width / 2 + padding
    val startY = fromNode.y + fromNode.height + padding
    val endX = toNode.x + toNode.width / 2 + padding
    val endY = toNode.y + padding

    val color = edgeColor(edge.type)
    val strokeWidth = when (edge.type) {
        EdgeType.EXCEPTION, EdgeType.FALL_THROUGH -> 1.4f
        else -> 1.8f
    }
    val pathEffect = when (edge.type) {
        EdgeType.EXCEPTION -> PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        else -> null
    }

    val midY = (startY + endY) / 2f
    val path = Path().apply {
        moveTo(startX, startY)
        cubicTo(startX, midY, endX, midY, endX, endY)
    }

    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, pathEffect = pathEffect)
    )

    // Approach direction is mostly vertical into the target top center.
    val arrowAngle = (-Math.PI / 2).toFloat()
    val arrowSize = 9f
    val arrowPath = Path().apply {
        moveTo(endX, endY)
        lineTo(
            endX + arrowSize * cos(arrowAngle + 0.45f),
            endY + arrowSize * sin(arrowAngle + 0.45f)
        )
        lineTo(
            endX + arrowSize * cos(arrowAngle - 0.45f),
            endY + arrowSize * sin(arrowAngle - 0.45f)
        )
        close()
    }
    drawPath(arrowPath, color)

    edgeShortLabel(edge.type)?.let { label ->
        val labelX = (startX + endX) / 2f
        val labelY = midY - 10f
        drawText(
            textMeasurer = textMeasurer,
            text = label,
            topLeft = Offset(labelX - 4f, labelY),
            style = labelStyle.copy(color = color),
            softWrap = false,
            overflow = TextOverflow.Visible
        )
    }
}

private fun DrawScope.drawNode(
    node: LayoutNode,
    isSelected: Boolean,
    fill: Color,
    headerFill: Color,
    headerTextColor: Color,
    bodyTextColor: Color,
    borderColor: Color,
    shadowColor: Color,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    headerStyle: TextStyle,
    bodyStyle: TextStyle,
    padding: Float,
    config: LayoutConfig
) {
    val x = node.x + padding
    val y = node.y + padding
    val width = node.width
    val height = node.height
    val cornerRadius = config.cornerRadius
    val corner = CornerRadius(cornerRadius)

    drawRoundRect(
        color = shadowColor,
        topLeft = Offset(x + 1.5f, y + 2.5f),
        size = Size(width, height),
        cornerRadius = corner
    )

    drawRoundRect(
        color = fill,
        topLeft = Offset(x, y),
        size = Size(width, height),
        cornerRadius = corner
    )

    val headerHeight = config.headerHeight
    drawRoundRect(
        color = headerFill,
        topLeft = Offset(x, y),
        size = Size(width, headerHeight),
        cornerRadius = corner
    )
    drawRect(
        color = headerFill,
        topLeft = Offset(x, y + headerHeight - cornerRadius),
        size = Size(width, cornerRadius)
    )

    drawRoundRect(
        color = borderColor,
        topLeft = Offset(x, y),
        size = Size(width, height),
        cornerRadius = corner,
        style = Stroke(width = if (isSelected) 2.2f else 1.1f)
    )

    val headerText = "BB${node.block.id}  ·  0x${node.block.startOffset.toString(16)}"
    drawText(
        textMeasurer = textMeasurer,
        text = headerText,
        topLeft = Offset(x + 8, y + 4),
        style = headerStyle.copy(color = headerTextColor),
        softWrap = false,
        overflow = TextOverflow.Visible
    )

    val lineSpacing = config.lineHeight
    node.block.instructions.forEachIndexed { index, inst ->
        val text = "${inst.opcode} ${inst.registers} ${inst.extra}".trim()
        drawText(
            textMeasurer = textMeasurer,
            text = text,
            topLeft = Offset(x + 8, y + headerHeight + 6 + index * lineSpacing),
            style = bodyStyle.copy(color = bodyTextColor),
            softWrap = false,
            overflow = TextOverflow.Visible
        )
    }
}
