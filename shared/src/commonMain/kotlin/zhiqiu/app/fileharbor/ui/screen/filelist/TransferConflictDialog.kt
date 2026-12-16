package zhiqiu.app.fileharbor.ui.screen.filelist

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.cancel
import fileharbor.shared.generated.resources.transfer_conflict_apply_remaining
import fileharbor.shared.generated.resources.transfer_conflict_keep_both
import fileharbor.shared.generated.resources.transfer_conflict_message
import fileharbor.shared.generated.resources.transfer_conflict_replace
import fileharbor.shared.generated.resources.transfer_conflict_skip
import fileharbor.shared.generated.resources.transfer_conflict_title
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.core.util.LocalConflictChoice
import zhiqiu.app.fileharbor.ui.component.AppDialog
import zhiqiu.app.fileharbor.ui.component.DialogTextButton
import zhiqiu.app.fileharbor.ui.component.DialogTitle
import zhiqiu.applewidgets.kmp.oink.basic.OinkText
import zhiqiu.applewidgets.kmp.preference.CheckboxPreference

@Composable
internal fun TransferConflictDialog(request: FileOperationManager.TransferConflict) {
    var applyRemaining by remember(request) { mutableStateOf(false) }
    val cancel = { request.answer.complete(null); Unit }
    AppDialog(
        onDismiss = cancel,
        title = { DialogTitle(stringResource(Res.string.transfer_conflict_title)) },
        contextLine = request.target.name,
        scrollContent = true,
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = cancel)
            DialogTextButton(
                label = stringResource(Res.string.transfer_conflict_skip),
                onClick = { request.answer.complete(LocalConflictChoice.SKIP to applyRemaining) },
            )
            DialogTextButton(
                label = stringResource(Res.string.transfer_conflict_keep_both),
                onClick = { request.answer.complete(LocalConflictChoice.KEEP_BOTH to applyRemaining) },
            )
            if (request.canReplace) {
                DialogTextButton(
                    label = stringResource(Res.string.transfer_conflict_replace),
                    onClick = { request.answer.complete(LocalConflictChoice.REPLACE to applyRemaining) },
                )
            }
        },
    ) {
        OinkText(text = stringResource(Res.string.transfer_conflict_message))
        CheckboxPreference(
            onCheckedChange = { applyRemaining = it },
            checked = applyRemaining,
            title = stringResource(Res.string.transfer_conflict_apply_remaining),
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(0.dp),
        )
    }
}
