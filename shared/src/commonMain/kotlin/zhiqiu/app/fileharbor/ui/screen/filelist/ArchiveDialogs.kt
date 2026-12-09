package zhiqiu.app.fileharbor.ui.screen.filelist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.archive_preview
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.ui.component.ArchivePasswordDialog
import zhiqiu.app.fileharbor.ui.component.ArchiveSaveConfirmDialog
import zhiqiu.app.fileharbor.ui.component.ArchiveTaskDialog

/**
 * 归档操作相关的统一弹窗渲染：任务进度 / 密码请求 / 退出保存确认。
 * FileListScreen（FileListDialogs）共用，避免同一逻辑多处实现漂移。
 */
@Composable
fun ArchiveDialogs(
    viewModel: FileManagerViewModel,
    panels: List<PanelState>,
) {
    val archiveTaskState by viewModel.archiveTaskState.collectAsState()
    val archiveExitRequest by viewModel.archiveExitRequest.collectAsState()
    val archivePasswordRequest by viewModel.archivePasswordRequest.collectAsState()

    archiveTaskState?.let { task ->
        ArchiveTaskDialog(
            title = task.title,
            progress = task.progress,
            onCancel = { viewModel.cancelArchiveTask() }
        )
    }

    archivePasswordRequest?.let {
        ArchivePasswordDialog(
            title = stringResource(Res.string.archive_preview),
            onConfirm = { password -> viewModel.submitArchivePassword(password) },
            onDismiss = { viewModel.cancelArchivePasswordRequest() }
        )
    }

    archiveExitRequest?.let { request ->
        val panelState = panels.getOrElse(request.panelIndex) { null }
        val isApk = panelState?.archivePreview?.archivePath?.lowercase()?.endsWith(".apk") == true
        ArchiveSaveConfirmDialog(
            isApk = isApk,
            hasDeletedEntries = request.hasDeletedEntries,
            modifiedFileNames = request.modifiedFileNames,
            onSave = { createBackup, resign ->
                viewModel.confirmArchiveExitSave(createBackup = createBackup, resign = resign)
            },
            onDiscard = { viewModel.confirmArchiveExitDiscard() },
            onCancel = { viewModel.cancelArchiveExit() }
        )
    }
}
