package zhiqiu.app.fileharbor.ui.component

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.storage_access_all_files
import fileharbor.shared.generated.resources.storage_access_body
import fileharbor.shared.generated.resources.storage_access_choose_folder
import fileharbor.shared.generated.resources.storage_access_title
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.app.fileharbor.core.saf.hasSafTreeAccess
import zhiqiu.app.fileharbor.core.saf.persistSafTreeForFilePath
import zhiqiu.app.fileharbor.hasStoragePermission
import zhiqiu.app.fileharbor.ui.platform.OnAppResume

/** 打开系统「全部文件访问」设置页；桌面端为空实现。 */
expect fun openSystemStorageAccessSettings()

data class StorageAccessState(
    val hasAccess: Boolean,
    val refresh: () -> Unit,
    val requestAccess: () -> Unit,
)

/**
 * 存储访问状态与授权入口。
 *
 * 授权对话框走 AppDialog，因此自动跟随 FileHarborTheme 的明暗主题；
 * 不再像旧门禁页那样渲染在主题之外。
 */
@Composable
fun rememberStorageAccess(): StorageAccessState {
    val hasAccessNow = hasStoragePermission() || hasSafTreeAccess()
    var hasAccess by remember { mutableStateOf(hasAccessNow) }
    // 首次进入且无权限时主动拦截；不提供「关闭」，只能选一种授权方式
    var showDialog by remember { mutableStateOf(!hasAccessNow) }
    val scope = rememberCoroutineScope()

    val refresh = remember {
        {
            hasAccess = hasStoragePermission() || hasSafTreeAccess()
            Unit
        }
    }

    OnAppResume { refresh() }

    val launchPicker = RememberSafFolderPicker { _, treeUri ->
        if (!treeUri.isNullOrBlank()) {
            scope.launch(Dispatchers.IO) {
                persistSafTreeForFilePath(
                    filePath = "",
                    treeUri = treeUri,
                    asDefaultRoot = true,
                )
                refresh()
            }
        }
    }

    if (showDialog) {
        StorageAccessDialog(
            onDismiss = { showDialog = false },
            onChooseFolder = {
                showDialog = false
                launchPicker(SafFolderRequest(panelIndex = 0, targetFilePath = ""))
            },
        )
    }

    return remember(hasAccess, refresh) {
        StorageAccessState(
            hasAccess = hasAccess,
            refresh = refresh,
            requestAccess = { showDialog = true },
        )
    }
}

@Composable
private fun StorageAccessDialog(
    onDismiss: () -> Unit,
    onChooseFolder: () -> Unit,
) {
    AppDialog(
        onDismiss = onDismiss,
        dismissible = false,
        title = { DialogTitle(stringResource(Res.string.storage_access_title)) },
        buttons = {
            DialogOutlinedButton(
                label = stringResource(Res.string.storage_access_choose_folder),
                onClick = onChooseFolder,
            )
            DialogPrimaryButton(
                label = stringResource(Res.string.storage_access_all_files),
                onClick = {
                    onDismiss()
                    openSystemStorageAccessSettings()
                },
            )
        },
    ) {
        BasicText(
            text = stringResource(Res.string.storage_access_body),
            style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2),
        )
    }
}
