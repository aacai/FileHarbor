package zhiqiu.app.fileobservers.core.structure

/**
 * 通用有向图。节点以整数 id 标识，附带用户值 [T]。
 * 维护出边/入边双向邻接（反向索引），提供拓扑排序、DFS/BFS 与可达性。
 *
 * 边本身不带负载（类型/权重）。若业务需要带类型的边（如 CFG 的边类型），
 * 请在 [T] 之外另行维护「边 id → 负载」映射，或用 [DiGraph] 作为结构底座自建。
 */
class DiGraph<T> {
    private val nodeValues = mutableListOf<T>()
    private val outgoing = mutableListOf<MutableList<Int>>()
    private val incoming = mutableListOf<MutableList<Int>>()
    private val valueToId = mutableMapOf<T, Int>()

    val size: Int get() = nodeValues.size

    fun nodes(): List<T> = nodeValues.toList()

    fun nodeId(value: T): Int? = valueToId[value]

    fun valueOf(id: Int): T = nodeValues[id]

    /** 添加节点；值已存在则复用其 id（去重）。 */
    fun addNode(value: T): Int {
        val existing = valueToId[value]
        if (existing != null) return existing
        val id = nodeValues.size
        nodeValues.add(value)
        outgoing.add(mutableListOf())
        incoming.add(mutableListOf())
        valueToId[value] = id
        return id
    }

    fun addEdge(from: Int, to: Int) {
        require(from in outgoing.indices && to in outgoing.indices) { "node id out of range" }
        if (to !in outgoing[from]) {
            outgoing[from].add(to)
            incoming[to].add(from)
        }
    }

    /** 按用户值加边（自动建节点）。名为 addEdgeValues 以避免与 [addEdge] 在 T=Int 时产生重载歧义。 */
    fun addEdgeValues(from: T, to: T) = addEdge(addNode(from), addNode(to))

    fun neighbors(id: Int): List<Int> = outgoing[id].toList()
    fun predecessors(id: Int): List<Int> = incoming[id].toList()
    /** 返回邻居节点的用户值（[T]），屏蔽内部 id。 */
    fun neighborsValues(id: Int): List<T> = outgoing[id].map { nodeValues[it] }
    fun predecessorsValues(id: Int): List<T> = incoming[id].map { nodeValues[it] }
    fun outDegree(id: Int): Int = outgoing[id].size
    fun inDegree(id: Int): Int = incoming[id].size

    /** Kahn 拓扑排序；若存在环返回空列表。 */
    fun topologicalSort(): List<Int> {
        val indeg = IntArray(size) { incoming[it].size }
        val queue = ArrayDeque<Int>().apply {
            for (i in 0 until size) if (indeg[i] == 0) add(i)
        }
        val order = mutableListOf<Int>()
        while (queue.isNotEmpty()) {
            val u = queue.removeFirst()
            order.add(u)
            for (v in outgoing[u]) {
                if (--indeg[v] == 0) queue.add(v)
            }
        }
        return if (order.size == size) order else emptyList()
    }

    fun hasCycle(): Boolean = size > 0 && topologicalSort().isEmpty()

    fun dfs(start: Int): List<Int> {
        if (start !in outgoing.indices) return emptyList()
        val visited = BooleanArray(size)
        val result = mutableListOf<Int>()
        val stack = ArrayDeque<Int>().apply { add(start) }
        while (stack.isNotEmpty()) {
            val u = stack.removeLast()
            if (visited[u]) continue
            visited[u] = true
            result.add(u)
            for (v in outgoing[u].asReversed()) stack.add(v)
        }
        return result
    }

    fun bfs(start: Int): List<Int> {
        if (start !in outgoing.indices) return emptyList()
        val visited = BooleanArray(size)
        val result = mutableListOf<Int>()
        val queue = ArrayDeque<Int>().apply { add(start) }
        visited[start] = true
        while (queue.isNotEmpty()) {
            val u = queue.removeFirst()
            result.add(u)
            for (v in outgoing[u]) if (!visited[v]) {
                visited[v] = true
                queue.add(v)
            }
        }
        return result
    }

    fun reachableFrom(start: Int): Set<Int> = dfs(start).toSet()
}
