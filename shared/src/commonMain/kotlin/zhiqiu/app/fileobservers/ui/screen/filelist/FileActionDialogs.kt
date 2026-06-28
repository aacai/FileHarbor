package zhiqiu.app.fileobservers.ui.screen.filelist

import androidx.compose.runtime.Composable

/**
 * 渲染 FileActionDispatcher 管理的所有对话框
 * 从 FileListScreenContent 中提取，减少主 composable 的复杂度
 */
@Composable
fun FileActionDialogs(
    dispatcher: FileActionDispatcher,
    panelState: PanelState,
    onImportKeystore: (zhiqiu.app.fileobservers.data.KeystoreInfo) -> Unit
) {
    dispatcher.FileActionDialog(panelState = panelState)
    dispatcher.DexActionDialog()
    dispatcher.RegularFileActionDialog()
    dispatcher.JksPk8Dialogs(onImportKeystore = onImportKeystore)
}
