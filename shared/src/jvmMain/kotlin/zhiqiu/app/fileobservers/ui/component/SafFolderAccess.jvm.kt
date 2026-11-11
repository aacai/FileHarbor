package zhiqiu.app.fileobservers.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun RememberSafFolderPicker(
    onResult: (request: SafFolderRequest, treeUri: String?) -> Unit,
): (SafFolderRequest) -> Unit = remember(onResult) { { _ -> } }
