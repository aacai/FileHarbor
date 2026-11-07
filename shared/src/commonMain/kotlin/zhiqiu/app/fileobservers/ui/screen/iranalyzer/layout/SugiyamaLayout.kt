package zhiqiu.app.fileobservers.ui.screen.iranalyzer.layout

import zhiqiu.app.fileobservers.core.util.BasicBlock
import zhiqiu.app.fileobservers.core.util.CfgEdge
import zhiqiu.app.fileobservers.core.structure.DiGraph
import zhiqiu.app.fileobservers.core.util.EdgeType
import kotlin.math.max

data class LayoutConfig(
    val charWidth: Float,
    val lineHeight: Float,
    val nodeHorizontalPadding: Float,
    val nodeVerticalPadding: Float,
    val layerGap: Float,
    val nodeGap: Float,
    val headerHeight: Float,
    val cornerRadius: Float
)

data class LayoutNode(
    val block: BasicBlock,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

data class LayoutEdge(
    val fromId: Int,
    val toId: Int,
    val type: EdgeType,
    val controlPoints: List<Float>
)

data class CfgLayout(
    val nodes: List<LayoutNode>,
    val edges: List<LayoutEdge>,
    val totalWidth: Float,
    val totalHeight: Float
)

object SugiyamaLayout {

    fun layout(blocks: List<BasicBlock>, edges: List<CfgEdge>, config: LayoutConfig): CfgLayout {
        if (blocks.isEmpty()) return CfgLayout(emptyList(), emptyList(), 0f, 0f)
        if (blocks.size == 1) {
            val node = measureNode(blocks[0], config)
            return CfgLayout(
                nodes = listOf(node.copy(x = 0f, y = 0f)),
                edges = emptyList(),
                totalWidth = node.width,
                totalHeight = node.height
            )
        }

        val layers = assignLayers(blocks, edges)
        val orderedLayers = minimizeCrossings(layers, edges)
        val nodes = calculatePositions(orderedLayers, blocks, config)
        val layoutEdges = calculateEdges(nodes, edges)

        val maxX = nodes.maxOf { it.x + it.width }
        val maxY = nodes.maxOf { it.y + it.height }

        return CfgLayout(nodes, layoutEdges, maxX, maxY)
    }

    private fun assignLayers(blocks: List<BasicBlock>, edges: List<CfgEdge>): Map<Int, Int> {
        val layerMap = mutableMapOf<Int, Int>()
        // 用 DiGraph 邻接表替代 O(V*E) 的重复 filter，邻居查询 O(1)
        val g = DiGraph<Int>().apply {
            for (block in blocks) addNode(block.id)
            for (e in edges) addEdge(e.from, e.to)
        }

        val rootId = blocks.first().id
        val visited = mutableSetOf<Int>()
        val queue = ArrayDeque<Int>()
        queue.add(rootId)
        layerMap[rootId] = 0
        visited.add(rootId)

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            val currentLayer = layerMap[current] ?: 0
            val neighbors = g.neighborsValues(current)

            for (neighbor in neighbors) {
                val newLayer = currentLayer + 1
                if (!visited.contains(neighbor) || (layerMap[neighbor] ?: 0) < newLayer) {
                    layerMap[neighbor] = max(layerMap[neighbor] ?: 0, newLayer)
                    if (!visited.contains(neighbor)) {
                        visited.add(neighbor)
                        queue.add(neighbor)
                    }
                }
            }
        }

        for (block in blocks) {
            if (!layerMap.containsKey(block.id)) {
                layerMap[block.id] = 0
            }
        }

        return layerMap
    }

    private fun minimizeCrossings(
        layerMap: Map<Int, Int>,
        edges: List<CfgEdge>
    ): Map<Int, List<Int>> {
        val maxLayer = layerMap.values.maxOrNull() ?: 0
        val layers = mutableMapOf<Int, MutableList<Int>>()

        for ((nodeId, layer) in layerMap) {
            layers.getOrPut(layer) { mutableListOf() }.add(nodeId)
        }

        for (iteration in 0 until 3) {
            for (layer in 1..maxLayer) {
                val currentLayer = layers[layer] ?: continue
                val prevLayer = layers[layer - 1] ?: continue

                val barycenters = currentLayer.map { nodeId ->
                    val upperNeighbors = edges
                        .filter { it.to == nodeId && it.from in prevLayer }
                        .map { prevLayer.indexOf(it.from).toFloat() }
                    if (upperNeighbors.isEmpty()) currentLayer.indexOf(nodeId).toFloat()
                    else upperNeighbors.average().toFloat()
                }

                val paired = currentLayer.zip(barycenters).sortedBy { it.second }
                layers[layer] = paired.map { it.first }.toMutableList()
            }

            for (layer in maxLayer - 1 downTo 0) {
                val currentLayer = layers[layer] ?: continue
                val nextLayer = layers[layer + 1] ?: continue

                val barycenters = currentLayer.map { nodeId ->
                    val lowerNeighbors = edges
                        .filter { it.from == nodeId && it.to in nextLayer }
                        .map { nextLayer.indexOf(it.to).toFloat() }
                    if (lowerNeighbors.isEmpty()) currentLayer.indexOf(nodeId).toFloat()
                    else lowerNeighbors.average().toFloat()
                }

                val paired = currentLayer.zip(barycenters).sortedBy { it.second }
                layers[layer] = paired.map { it.first }.toMutableList()
            }
        }

        return layers.mapValues { it.value.toList() }
    }

    private fun calculatePositions(
        orderedLayers: Map<Int, List<Int>>,
        blocks: List<BasicBlock>,
        config: LayoutConfig
    ): List<LayoutNode> {
        val blockMap = blocks.associateBy { it.id }
        val nodes = mutableListOf<LayoutNode>()
        val measuredNodes = blocks.associateWith { measureNode(it, config) }

        val layerWidths = orderedLayers.mapValues { (_, nodeIds) ->
            nodeIds.map { id -> blockMap[id]?.let { measuredNodes[it]?.width } ?: 100f }
                .sum() + (nodeIds.size - 1) * config.nodeGap
        }

        val maxLayerWidth = layerWidths.values.maxOrNull() ?: 0f
        // Track the max Y of the previous layer to avoid overlap
        var layerStartY = 0f

        for ((layer, nodeIds) in orderedLayers.entries.sortedBy { it.key }) {
            val layerWidth = layerWidths[layer] ?: 0f
            var xOffset = (maxLayerWidth - layerWidth) / 2f

            // Find the max height in this layer
            var maxNodeHeight = 0f
            for (nodeId in nodeIds) {
                val block = blockMap[nodeId] ?: continue
                val measured = measuredNodes[block] ?: continue
                if (measured.height > maxNodeHeight) maxNodeHeight = measured.height
            }

            for (nodeId in nodeIds) {
                val block = blockMap[nodeId] ?: continue
                val measured = measuredNodes[block] ?: continue

                nodes.add(measured.copy(
                    x = xOffset,
                    y = layerStartY
                ))
                xOffset += measured.width + config.nodeGap
            }

            layerStartY += maxNodeHeight + config.layerGap
        }

        return nodes
    }

    private fun calculateEdges(nodes: List<LayoutNode>, edges: List<CfgEdge>): List<LayoutEdge> {
        val nodeMap = nodes.associateBy { it.block.id }
        val layoutEdges = mutableListOf<LayoutEdge>()

        for (edge in edges) {
            val fromNode = nodeMap[edge.from] ?: continue
            val toNode = nodeMap[edge.to] ?: continue

            val fromX = fromNode.x + fromNode.width / 2
            val fromY = fromNode.y + fromNode.height
            val toX = toNode.x + toNode.width / 2
            val toY = toNode.y

            val midY = (fromY + toY) / 2f
            val controlPoints = listOf(
                fromX, fromY,
                fromX, midY,
                toX, midY,
                toX, toY
            )

            layoutEdges.add(LayoutEdge(edge.from, edge.to, edge.type, controlPoints))
        }

        return layoutEdges
    }

    private fun measureNode(block: BasicBlock, config: LayoutConfig): LayoutNode {
        val lines = block.instructions.size + 1
        val maxWidthChars = listOf("BB${block.id}  ·  0x${block.startOffset.toString(16)}")
            .plus(block.instructions.map { "${it.opcode} ${it.registers} ${it.extra}".trim() })
            .maxOf { it.length }

        val width = maxWidthChars * config.charWidth + config.nodeHorizontalPadding * 2
        val height = config.headerHeight + block.instructions.size * config.lineHeight + config.nodeVerticalPadding * 2

        return LayoutNode(block, 0f, 0f, width, height)
    }
}
