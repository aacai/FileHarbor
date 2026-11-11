package zhiqiu.app.fileobservers.ui.component

import androidx.compose.runtime.Composable

/**
 * 请求用户通过系统文档树授权访问受限目录（如 Android/data）。
 * [onResult] 的 treeUri 为 null 表示用户取消。
 */
data class SafFolderRequest(
    val panelIndex: Int,
    val targetFilePath: String,
    val initialUri: String? = null,
)

@Composable
expect fun RememberSafFolderPicker(
    onResult: (request: SafFolderRequest, treeUri: String?) -> Unit,
): (SafFolderRequest) -> Unit
