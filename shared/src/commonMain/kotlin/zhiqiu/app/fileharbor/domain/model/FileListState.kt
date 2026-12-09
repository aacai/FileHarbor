package zhiqiu.app.fileharbor.domain.model

import zhiqiu.app.fileharbor.domain.model.FileInfo

sealed interface FileListState {
    data object Loading : FileListState
    data class Success(val files: List<FileInfo>) : FileListState
    data class Error(val message: String, val command: String? = null) : FileListState
    data object Empty : FileListState
}
