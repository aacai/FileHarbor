package zhiqiu.app.fileobservers.core.structure

/**
 * 通用树枝结构（主干→枝桠→枝叶」与反向索引设计， 并泛化为任意深度的多叉树，供 dex 包树、文件树等场景复用）。
 *
 * 每个节点持有：
 * - [key]：节点键（如包名分段、路径段）
 * - [value]：节点负载（目录型节点可为 null）
 * - [parent]：父节点反向引用
 * - [children]：子节点列表（保持插入/排序顺序）
 *
 * 配合 [Tree] 维护「路径 → 节点」反向索引，可按完整路径 O(深度) 定位节点。
 *
 * @param K 节点键类型
 * @param V 节点负载类型
 */
class TreeNode<K, V>(
        val key: K,
        var value: V? = null,
        var parent: TreeNode<K, V>? = null,
        val children: MutableList<TreeNode<K, V>> = mutableListOf()
) {
    val isLeaf: Boolean
        get() = children.isEmpty()
    val isRoot: Boolean
        get() = parent == null

    /** 由根到当前节点的键路径（含自身 key）。 */
    fun pathKeys(): List<K> {
        val out = mutableListOf<K>()
        var n: TreeNode<K, V>? = this
        while (n != null) {
            out.add(0, n.key)
            n = n.parent
        }
        return out
    }

    /** 当前节点深度（根节点为 0）。 */
    val depth: Int
        get() {
            var d = 0
            var n = parent
            while (n != null) {
                d++
                n = n.parent
            }
            return d
        }

    /** 深度优先遍历（父节点先于子节点）。 */
    fun forEachDepthFirst(action: (TreeNode<K, V>) -> Unit) {
        action(this)
        for (child in children) child.forEachDepthFirst(action)
    }
}

/** 通用树枝树的容器：持有根节点，并维护「路径 → 节点」反向索引， 使 [getOrCreate] / [find] 按完整路径定位为 O(深度)。 */
class Tree<K, V>(val root: TreeNode<K, V>) {
    private val pathIndex = LinkedHashMap<List<K>, TreeNode<K, V>>()

    init {
        pathIndex[root.pathKeys()] = root
    }

    /** 按路径获取或创建节点（O(深度)），并刷新反向索引。 */
    fun getOrCreate(path: List<K>): TreeNode<K, V> {
        pathIndex[path]?.let {
            return it
        }
        var current = root
        val prefix = ArrayList<K>(path.size)
        for (seg in path) {
            prefix.add(seg)
            val cached = pathIndex[prefix]
            if (cached != null) {
                current = cached
                continue
            }
            val existing = current.children.firstOrNull { it.key == seg }
            current =
                    existing
                            ?: TreeNode<K, V>(key = seg, parent = current).also {
                                current.children.add(it)
                            }
            pathIndex[prefix.toList()] = current
        }
        return current
    }

    /** 按路径查找（依赖反向索引，O(1) 命中 / O(深度) 未命中）。 */
    fun find(path: List<K>): TreeNode<K, V>? = pathIndex[path]

    /** 不依赖索引的逐级查找（用于索引未覆盖的场景）。 */
    fun findByWalk(path: List<K>): TreeNode<K, V>? {
        var current: TreeNode<K, V>? = root
        for (seg in path) {
            current = current?.children?.firstOrNull { it.key == seg } ?: return null
        }
        return current
    }

    /** 深度优先遍历整棵树。 */
    fun forEachDepthFirst(action: (TreeNode<K, V>) -> Unit) = root.forEachDepthFirst(action)
}
