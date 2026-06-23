package zhiqiu.app.fileobservers.domain.model

import zhiqiu.app.fileobservers.domain.model.FileInfo

sealed interface FileListState {
    data object Loading : FileListState
    data class Success(val files: List<FileInfo>) : FileListState
    data class Error(val message: String) : FileListState
    data object Empty : FileListState
}
