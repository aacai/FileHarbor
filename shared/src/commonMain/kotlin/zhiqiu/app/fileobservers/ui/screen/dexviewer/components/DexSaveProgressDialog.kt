package zhiqiu.app.fileobservers.ui.screen.dexviewer.components
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
            BasicText(
                text = stringResource(Res.string.archive_progress, progress),
                modifier = Modifier.padding(top = 8.dp),
                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
            )
        } else {
            MacProgressIndicator(progress = null, modifier = Modifier.fillMaxWidth())
        }
    }
}
