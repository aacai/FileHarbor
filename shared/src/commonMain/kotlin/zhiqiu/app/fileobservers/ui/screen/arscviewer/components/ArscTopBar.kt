package zhiqiu.app.fileobservers.ui.screen.arscviewer.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.arsc_viewer_title
import org.jetbrains.compose.resources.stringResource

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.SaveAlt
import zhiqiu.app.fileobservers.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.TopAppBar
import zhiqiu.app.fileobservers.ui.m3.TopAppBarDefaults
import androidx.compose.runtime.Composable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArscTopBar(
    onBack: () -> Unit,
    onSave: () -> Unit,
    saveEnabled: Boolean = false
) {
    TopAppBar(
        title = { BasicText(
            text = stringResource(Res.string.arsc_viewer_title),
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        ) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        },
        actions = {
            IconButton(onClick = onSave, enabled = saveEnabled) {
                Icon(
                    Icons.Default.SaveAlt,
                    contentDescription = "Save",
                    tint = if (saveEnabled) OinkTheme.colors.accent
                    else OinkTheme.colors.text.copy(alpha = 0.38f)
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = OinkTheme.colors.surface
        )
    )
}
