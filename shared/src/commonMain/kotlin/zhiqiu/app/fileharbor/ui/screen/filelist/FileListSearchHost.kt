package zhiqiu.app.fileharbor.ui.screen.filelist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.search_scope_archive
import fileharbor.shared.generated.resources.search_scope_archive_inner
import java.io.File
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.core.saf.isSafPath
import zhiqiu.app.fileharbor.core.util.FileUtils
import zhiqiu.app.fileharbor.core.util.FtpPathUtils
import zhiqiu.app.fileharbor.core.util.SearchCriteria
import zhiqiu.app.fileharbor.core.util.isEditableTextFile
import zhiqiu.app.fileharbor.ui.screen.filelist.components.FileSearchDialog

@Composable
internal fun FileListSearchHost(
    visible: Boolean,
    activePanel: Int,
    activePanelState: PanelState,
    viewModel: FileManagerViewModel,
    navCallbacks: FileListNavCallbacks,
    onDismiss: () -> Unit,
) {
    val fileSearchHistory by viewModel.fileSearchHistory.collectAsState()
    val savedSearches by viewModel.savedSearches.collectAsState()
    val panelSearchCriteria by viewModel.panelSearchCriteria.collectAsState()
    if (!visible) return

    val deepSearchResults by viewModel.deepSearchResults.collectAsState()
    val deepSearchState by viewModel.deepSearchState.collectAsState()
    val deepSearchProgress by viewModel.deepSearchProgress.collectAsState()
    val rememberedCriteria = panelSearchCriteria[activePanel] ?: SearchCriteria()
    val isFtpScope = FtpPathUtils.isFtpPath(activePanelState.path)
    val scopeLabel = run {
        val ap = activePanelState.archivePreview
        if (ap != null) {
            val name = ap.archivePath.substringAfterLast('/').substringAfterLast('\\')
            val inner = ap.innerPath.takeIf { it.isNotBlank() } ?: ""
            if (inner.isNotBlank()) {
                stringResource(Res.string.search_scope_archive_inner, name, inner)
            } else {
                stringResource(Res.string.search_scope_archive, name)
            }
        } else {
            activePanelState.path
        }
    }
    val scopePickerInitialPath = when {
        FtpPathUtils.isFtpPath(activePanelState.path) -> FileUtils.getExternalStoragePath()
        activePanelState.archivePreview != null -> {
            val archivePath = activePanelState.archivePreview.archivePath
            val archiveDir = archivePath.substringBeforeLast('/').substringBeforeLast('\\')
            archiveDir.takeIf { it.isNotBlank() && it != archivePath }
                ?: FileUtils.getExternalStoragePath()
        }
        else -> activePanelState.path
    }
    FileSearchDialog(
            initialQuery = rememberedCriteria.nameQuery.ifBlank { activePanelState.searchQuery },
            searchHistory = fileSearchHistory,
            savedSearches = savedSearches,
            isCaseSensitive = rememberedCriteria.caseSensitive,
            isUseRegex = rememberedCriteria.useRegex,
            searchResults = deepSearchResults,
            searchState = deepSearchState,
            searchProgress = deepSearchProgress,
            searchScopeLabel = scopeLabel,
            isFtpScope = isFtpScope,
            initialScopePath = scopePickerInitialPath,
            initialScopeRoot = rememberedCriteria.scopeRoot,
            initialContentQuery = rememberedCriteria.contentQuery,
            initialOnlyTextFiles = rememberedCriteria.onlyTextFiles,
            onDismiss = onDismiss,
            onStartSearch = { query, caseSensitive, useRegex, content, onlyTextFiles, scopeRoot ->
                if (query.isNotBlank()) {
                    viewModel.addFileSearchHistory(query)
                }
                viewModel.startDeepSearch(query, caseSensitive, useRegex, content, onlyTextFiles, scopeRoot, activePanel)
            },
            onCancelSearch = { viewModel.cancelDeepSearch() },
            onResultClick = { file ->
                val highlight = viewModel.deepSearchHighlight.value
                val localPath = file.path
                // 本地可编辑文本：直接打开编辑器并高亮、定位关键词；其余（压缩包条目/FTP/非文本）保留定位父目录
                val canOpenInEditor = !file.isDirectory &&
                    !FtpPathUtils.isFtpPath(localPath) &&
                    !isSafPath(localPath) &&
                    isEditableTextFile(file.mimeType, file.name) &&
                    File(localPath).let { it.isAbsolute && it.isFile }
                if (highlight != null && canOpenInEditor) {
                    navCallbacks.onOpenTextFileWithHighlight(
                        localPath,
                        highlight.query,
                        highlight.caseSensitive,
                        highlight.useRegex,
                    )
                } else {
                    viewModel.navigateToSearchResult(file)
                }
                onDismiss()
            },
            onClear = {
                viewModel.clearDeepSearch()
                viewModel.updateSearchQuery(activePanel, "", false, false)
                onDismiss()
            },
            onSaveSearch = { name, criteria -> viewModel.saveSearch(name, criteria) }
    )
}
