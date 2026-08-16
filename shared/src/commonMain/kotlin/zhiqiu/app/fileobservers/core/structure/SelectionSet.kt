package zhiqiu.app.fileobservers.core.structure

/**
 * 通用多选集合（不可变）。封装 [Set]，提供切换/全选/反选/是否全集等组合操作，
 * 每个操作返回新的 [SelectionSet] 实例，便于配合 Compose 的 mutableStateOf 使用。
 * 供列表、树、对话框的勾选态统一复用，避免各处重复实现同一套选择语义。
 */
class SelectionSet<K> private constructor(private val selected: Set<K>) {
    constructor(initial: Collection<K> = emptyList()) : this(initial.toSet())

    val size: Int get() = selected.size
    fun isEmpty(): Boolean = selected.isEmpty()
    fun isSelected(key: K): Boolean = key in selected
    fun selectedKeys(): Set<K> = selected

    fun select(key: K): SelectionSet<K> = SelectionSet(selected + key)
    fun deselect(key: K): SelectionSet<K> = SelectionSet(selected - key)
    fun toggle(key: K): SelectionSet<K> = if (key in selected) deselect(key) else select(key)

    fun selectAll(keys: Iterable<K>): SelectionSet<K> = SelectionSet(selected + keys)
    fun clear(): SelectionSet<K> = SelectionSet(emptySet())

    /** 在 [universe] 范围内是否全部选中。 */
    fun isAllSelected(universe: Collection<K>): Boolean =
        universe.isNotEmpty() && universe.all { it in selected }

    /** 反选：返回 [universe] 中未选中的部分（已选中的被取消）。 */
    fun invert(universe: Collection<K>): SelectionSet<K> = SelectionSet(universe - selected)
}
