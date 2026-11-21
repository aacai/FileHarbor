package zhiqiu.app.fileobservers.ui.screen.dexviewer.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.m3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.archive_progress
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.DialogTitle
import zhiqiu.app.fileobservers.ui.component.MacProgressIndicator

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
