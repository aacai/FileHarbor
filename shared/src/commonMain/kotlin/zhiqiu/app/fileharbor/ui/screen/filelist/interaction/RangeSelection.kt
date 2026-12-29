package zhiqiu.app.fileharbor.ui.screen.filelist

internal fun <T> toggleRange(
    files: List<T>, current: Set<String>, anchor: String?, path: String, pathOf: (T) -> String,
): Set<String> {
    val targetIndex = files.indexOfFirst { pathOf(it) == path }
    if (targetIndex == -1) return current

    val shouldSelect = path !in current
    val anchorIndex = anchor
        ?.let { anchor -> files.indexOfFirst { pathOf(it) == anchor } }
        ?.takeIf { it != -1 }

    val selectedFiles = if (anchorIndex != null && anchorIndex != targetIndex) {
        val range = if (anchorIndex <= targetIndex) anchorIndex..targetIndex else targetIndex..anchorIndex
        val pathsInRange = files.slice(range).map { pathOf(it) }
        val middlePaths = pathsInRange.drop(1).dropLast(1)
        val hasSameStateInMiddle = if (shouldSelect) {
            middlePaths.any { it in current }
        } else {
            middlePaths.any { it !in current }
        }

        if (hasSameStateInMiddle) {
            if (shouldSelect) current + path else current - path
        } else {
            if (shouldSelect) current + pathsInRange else current - pathsInRange.toSet()
        }
    } else {
        if (shouldSelect) current + path else current - path
    }

    return selectedFiles
}
