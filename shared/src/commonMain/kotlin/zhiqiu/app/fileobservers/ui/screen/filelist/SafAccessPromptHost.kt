package zhiqiu.app.fileobservers.ui.screen.filelist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.storage_access_android_data_body
import fileobserverskm.shared.generated.resources.storage_access_android_data_continue
import fileobserverskm.shared.generated.resources.storage_access_android_data_title
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.ui.component.ConfirmDialog
import zhiqiu.app.fileobservers.ui.component.RememberSafFolderPicker

/**
 * 订阅 [FileManagerViewModel.safAccessPrompt]：先说明再调系统选目录。
 */
@Composable
fun SafAccessPromptHost(viewModel: FileManagerViewModel) {
    val prompt by viewModel.safAccessPrompt.collectAsState()
    val launchPicker =
        RememberSafFolderPicker { request, treeUri ->
            viewModel.onSafTreePicked(request, treeUri)
        }
    val current = prompt ?: return
    ConfirmDialog(
        title = stringResource(Res.string.storage_access_android_data_title),
        message = stringResource(Res.string.storage_access_android_data_body),
        confirmLabel = stringResource(Res.string.storage_access_android_data_continue),
        onConfirm = {
            viewModel.dismissSafAccessPrompt()
            launchPicker(current)
        },
        onDismiss = { viewModel.dismissSafAccessPrompt() },
    )
}
