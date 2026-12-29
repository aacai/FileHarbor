package zhiqiu.app.fileharbor.ui.screen.filelist

internal enum class FileTap { Open, Focus, Toggle, Range }

internal fun fileTap(
    selecting: Boolean,
    clickToSelect: Boolean,
    toggleModifier: Boolean = false,
    rangeModifier: Boolean = false,
): FileTap = when {
    toggleModifier -> FileTap.Toggle
    rangeModifier -> FileTap.Range
    clickToSelect -> FileTap.Focus
    selecting -> FileTap.Toggle
    else -> FileTap.Open
}

internal fun togglePath(current: Set<String>, path: String): Set<String> =
    if (path in current) current - path else current + path

internal fun <T> selectionTargets(
    visible: List<T>, selected: Set<String>, pressed: T?, pathOf: (T) -> String,
): List<T> = if (selected.isEmpty()) listOfNotNull(pressed)
else visible.filter { pathOf(it) in selected }
