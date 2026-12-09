package zhiqiu.app.fileharbor.ui.screen.filelist

import zhiqiu.app.fileharbor.domain.model.FileListState

/**
 * 面板文件选择的纯逻辑（不依赖 ViewModel / Compose，便于单元测试）。
 * 所有函数都是 `(PanelState) -> PanelState` 的纯变换，由 FileManagerViewModel 委托给 updatePanel。
 */
internal fun toggleSelection(panel: PanelState, path: String): PanelState {
    val current = panel.selectedFiles
    val selectedFiles = if (path in current) current - path else current + path
    return panel.copy(
        selectedFiles = selectedFiles,
        isMultiSelectMode = selectedFiles.isNotEmpty(),
        swipeAnchorPath = panel.swipeAnchorPath.takeIf { selectedFiles.isNotEmpty() },
        lastOpenedPath = null
    )
}

/**
 * 滑动范围选择：以 swipeAnchorPath 为锚点，命中范围内连续选中/取消；
 * 中间项状态不一致时退化为仅切换目标项（与移动端选择语义一致）。
 */
internal fun toggleSelectionBySwipe(panel: PanelState, path: String): PanelState {
    val files = (panel.fileListState as? FileListState.Success)?.files ?: return panel
    val current = panel.selectedFiles
    val targetIndex = files.indexOfFirst { it.path == path }
    if (targetIndex == -1) return panel

    val shouldSelect = path !in current
    val anchorIndex = panel.swipeAnchorPath
        ?.let { anchor -> files.indexOfFirst { it.path == anchor } }
        ?.takeIf { it != -1 }

    val selectedFiles = if (anchorIndex != null && anchorIndex != targetIndex) {
        val range = if (anchorIndex <= targetIndex) anchorIndex..targetIndex else targetIndex..anchorIndex
        val pathsInRange = files.slice(range).map { it.path }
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

    return panel.copy(
        selectedFiles = selectedFiles,
        swipeAnchorPath = path.takeIf { selectedFiles.isNotEmpty() },
        isMultiSelectMode = selectedFiles.isNotEmpty(),
        lastOpenedPath = null
    )
}

/** 从 fromPath 到 toPath 的连续区间全选 */
internal fun selectRange(panel: PanelState, fromPath: String, toPath: String): PanelState {
    val files = (panel.fileListState as? FileListState.Success)?.files ?: return panel
    val from = files.indexOfFirst { it.path == fromPath }
    val to = files.indexOfFirst { it.path == toPath }
    if (from == -1 || to == -1) return panel
    val range = if (from <= to) from..to else to..from
    return panel.copy(
        selectedFiles = files.slice(range).map { it.path }.toSet(),
        isMultiSelectMode = true,
        lastOpenedPath = null,
    )
}

/** 全选当前面板所有文件 */
internal fun selectAll(panel: PanelState): PanelState {
    val files = (panel.fileListState as? FileListState.Success)?.files ?: return panel
    return panel.copy(
        selectedFiles = files.map { it.path }.toSet(),
        isMultiSelectMode = true,
        lastOpenedPath = null,
    )
}

/** 桌面端单击聚焦：只保留目标项作为当前选中，退出多选与锚点状态。 */
internal fun focusEntry(panel: PanelState, path: String): PanelState =
    panel.copy(
        selectedFiles = setOf(path),
        isMultiSelectMode = false,
        swipeAnchorPath = null,
        lastOpenedPath = null,
    )

internal fun clearSelection(panel: PanelState): PanelState {
    return panel.copy(
        selectedFiles = emptySet(),
        isMultiSelectMode = false,
        swipeAnchorPath = null,
        lastOpenedPath = null,
    )
}

/**
 * 键盘方向键移动选择：无选中时移到列表头/尾，否则相对当前项移动；
 * 列表为空或非 Success 状态时返回原状态。
 */
internal fun moveSelection(panel: PanelState, delta: Int): PanelState {
    val files = (panel.fileListState as? FileListState.Success)?.files ?: return panel
    if (files.isEmpty()) return panel
    val currentIndex = panel.selectedFiles.firstOrNull()
        ?.let { selected -> files.indexOfFirst { it.path == selected } }
        ?.takeIf { it != -1 }
    val nextIndex = when {
        currentIndex == null -> if (delta > 0) 0 else files.lastIndex
        else -> (currentIndex + delta).coerceIn(0, files.lastIndex)
    }
    return panel.copy(
        selectedFiles = setOf(files[nextIndex].path),
        isMultiSelectMode = false,
        swipeAnchorPath = null,
        lastOpenedPath = null,
    )
}
