package zhiqiu.app.fileobservers.ui.screen.soviewer.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.SaveAlt
import zhiqiu.app.fileobservers.ui.m3.Badge
import zhiqiu.app.fileobservers.ui.m3.BadgedBox
import zhiqiu.app.fileobservers.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.TopAppBar
import zhiqiu.app.fileobservers.ui.m3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.so_patches_badge
import fileobserverskm.shared.generated.resources.so_save
import fileobserverskm.shared.generated.resources.so_viewer_title
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoTopBar(
    fileName: String,
    patchCount: Int,
    isSaving: Boolean,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onSave: () -> Unit,
) {
    val modified = patchCount > 0
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    text = fileName.ifBlank { stringResource(Res.string.so_viewer_title) },
                    style = OinkTheme.textStyles.label.copy(fontSize = 14.sp).copy(color = LocalContentColor.current),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (modified) {
                    Spacer(modifier = Modifier.width(8.dp))
                    BasicText(
                        text = "*",
                        style = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.accent)
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack, enabled = !isSaving) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        },
        actions = {
            IconButton(
                onClick = onUndo,
                enabled = modified && !isSaving,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Undo,
                    contentDescription = "Undo",
                    tint =
                        if (modified && !isSaving) {
                            OinkTheme.colors.text
                        } else {
                            OinkTheme.colors.text.copy(alpha = 0.38f)
                        },
                )
            }
            IconButton(
                onClick = onSave,
                enabled = modified && !isSaving,
            ) {
                BadgedBox(
                    badge = {
                        if (modified) {
                            Badge {
                                BasicText(
                                    text = stringResource(Res.string.so_patches_badge, patchCount),
                                    style = OinkTheme.textStyles.body.copy(fontSize = 10.sp).copy(color = LocalContentColor.current)
                                )
                            }
                        }
                    },
                ) {
                    Icon(
                        Icons.Default.SaveAlt,
                        contentDescription = stringResource(Res.string.so_save),
                        tint =
                            if (modified && !isSaving) {
                                OinkTheme.colors.accent
                            } else {
                                OinkTheme.colors.text.copy(alpha = 0.38f)
                            },
                    )
                }
            }
        },
        colors =
            TopAppBarDefaults.topAppBarColors(
                containerColor = OinkTheme.colors.surface,
            ),
    )
}
