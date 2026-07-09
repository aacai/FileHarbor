package zhiqiu.app.fileobservers.ui.screen.lan.components

import androidx.compose.runtime.Composable
import zhiqiu.app.fileobservers.domain.model.FileInfo

interface FilePickerLauncher {
    fun launch()
}

/**
 * 平台文件选择器：Android 跳系统 SAF 选择器，桌面跳系统文件对话框。
 * 回调返回 [FileInfo]（已落地到可读路径），取消则为 null。
 */
@Composable
expect fun rememberFilePickerLauncher(
    onFilePicked: (FileInfo?) -> Unit
): FilePickerLauncher
