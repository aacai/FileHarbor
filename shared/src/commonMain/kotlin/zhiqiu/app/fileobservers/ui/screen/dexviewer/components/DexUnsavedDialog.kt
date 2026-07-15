package zhiqiu.app.fileobservers.ui.screen.dexviewer.components

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.dex_discard_exit
import fileobserverskm.shared.generated.resources.dex_save_exit
import fileobserverskm.shared.generated.resources.dex_unsaved_message
import fileobserverskm.shared.generated.resources.dex_unsaved_title
import fileobserverskm.shared.generated.resources.archive_progress
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.io.File
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.DialogTextButton
import zhiqiu.app.fileobservers.ui.component.DialogTitle
import zhiqiu.app.fileobservers.ui.component.MacProgressIndicator

@Composable
fun DexUnsavedChangesDialog(
    modifiedDexPaths: Set<String>,
    onDismiss: () -> Unit,
    onSaveAndExit: () -> Unit,
    onDiscardAndExit: () -> Unit
) {
    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.dex_unsaved_title)) },
        buttons = {
            DialogTextButton(
                label = stringResource(Res.string.dex_discard_exit),
                onClick = onDiscardAndExit,
                isDestructive = true
            )
            DialogTextButton(label = stringResource(Res.string.dex_save_exit), onClick = onSaveAndExit)
        }
    ) {
        Text(stringResource(Res.string.dex_unsaved_message))
        modifiedDexPaths.forEach { path ->
            Text(
                text = "• ${File(path).name}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

@Composable
fun DexSaveProgressDialog(
    title: String,
    progress: Int
) {
    AppDialog(
        onDismiss = {},
        title = { DialogTitle(title) }
    ) {
        if (progress >= 0) {
            MacProgressIndicator(
                progress = progress / 100f,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = stringResource(Res.string.archive_progress, progress),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        } else {
            MacProgressIndicator(progress = null, modifier = Modifier.fillMaxWidth())
        }
    }
}
