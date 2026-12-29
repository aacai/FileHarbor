package zhiqiu.app.fileharbor.core.util

enum class SortField {
    NAME, SIZE, LAST_MODIFIED
}

enum class SortOrder {
    ASCENDING, DESCENDING
}

data class SortConfig(
    val field: SortField = SortField.NAME,
    val order: SortOrder = SortOrder.ASCENDING
)


/** Keep directories first even when reversing the selected field. */
internal fun <T> fileOrdering(
    config: SortConfig,
    directory: (T) -> Boolean,
    name: (T) -> String,
    size: (T) -> Long,
    modified: (T) -> Long,
): Comparator<T> {
    val byField = when (config.field) {
        SortField.NAME -> compareBy<T> { name(it).lowercase() }.thenBy(name)
        SortField.SIZE -> compareBy(size)
        SortField.LAST_MODIFIED -> compareBy(modified)
    }
    return compareBy<T> { !directory(it) }.then(
        if (config.order == SortOrder.DESCENDING) byField.reversed() else byField
    )
}
