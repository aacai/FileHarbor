package zhiqiu.app.fileharbor.ui.screen.dexviewer.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.action_more
import fileharbor.shared.generated.resources.dex_option_strip_line_info
import fileharbor.shared.generated.resources.dex_viewer_title
import org.jetbrains.compose.resources.stringResource

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SaveAlt
import zhiqiu.app.fileharbor.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileharbor.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import androidx.compose.foundation.layout.Box
import zhiqiu.app.fileharbor.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.IconButton
import zhiqiu.app.fileharbor.ui.m3.TopAppBar
import zhiqiu.app.fileharbor.ui.m3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DexTopBar(
    onBack: () -> Unit,
    onSave: () -> Unit,
    saveEnabled: Boolean = false,
    stripLineInfo: Boolean = false,
    onStripLineInfoChanged: (Boolean) -> Unit = {}
) {
    var showOverflow by remember { mutableStateOf(false) }
    TopAppBar(
        title = { BasicText(
            text = stringResource(Res.string.dex_viewer_title),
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
            Box {
                IconButton(onClick = { showOverflow = true }) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = stringResource(Res.string.action_more),
                        tint = OinkTheme.colors.text
                    )
                }
                LiquidGlassDropdownMenu(
                    expanded = showOverflow,
                    onDismissRequest = { showOverflow = false }
                ) {
                    LiquidGlassDropdownMenuItem(
                        text = { BasicText(
                            text = stringResource(Res.string.dex_option_strip_line_info),
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        ) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = if (stripLineInfo) OinkTheme.colors.accent
                                else OinkTheme.colors.text.copy(alpha = 0.38f)
                            )
                        },
                        onClick = {
                            showOverflow = false
                            onStripLineInfoChanged(!stripLineInfo)
                        }
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = OinkTheme.colors.surface
        )
    )
}
