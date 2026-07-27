package zhiqiu.app.fileobservers.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import zhiqiu.app.fileobservers.ui.platform.PlatformBackHandler
import zhiqiu.app.fileobservers.ui.screen.smalieditor.components.UnsavedChangesDialog

/**
 * 统一的"返回/退出"处理：拦截系统返回手势（安卓手势与预测返回）与顶部栏返回按钮，
 * 若内容有未保存修改则弹确认框，否则直接退出。
 *
 * @param isModified 是否存在未保存修改
 * @param onBack 由页面实现的返回逻辑（如先退出选择模式）。返回 true 表示需要走未保存确认流程
 * @param onSaveAndExit 保存并退出
 * @param onDiscardAndExit 丢弃并退出
 * @param modifiedItems 可选，确认框中展示的被修改文件名列表
 * @param enabled 是否启用拦截（如保存进行中应置 false 避免冲突）
 * @return 供顶部栏 onBack 调用的 lambda
 */
@Composable
fun rememberUnsavedExitHandler(
    isModified: Boolean,
    onBack: () -> Boolean,
    onSaveAndExit: () -> Unit,
    onDiscardAndExit: () -> Unit,
    modifiedItems: List<String> = emptyList(),
    enabled: Boolean = true
): () -> Unit {
    var showDialog by remember { mutableStateOf(false) }

    PlatformBackHandler(enabled = enabled) {
        if (onBack()) showDialog = true
    }

    if (showDialog) {
        UnsavedChangesDialog(
            onDismiss = { showDialog = false },
            onSaveAndExit = {
                showDialog = false
                onSaveAndExit()
            },
            onDiscardAndExit = {
                showDialog = false
                onDiscardAndExit()
            },
            modifiedItems = modifiedItems
        )
    }

    return {
        if (isModified) showDialog = true else onBack()
    }
}
