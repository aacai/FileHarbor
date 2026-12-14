package zhiqiu.app.fileharbor.ui.screen.apkextractor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.apk_extractor_done_title
import fileharbor.shared.generated.resources.apk_extractor_locate
import fileharbor.shared.generated.resources.close
import org.jetbrains.compose.resources.stringResource
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.app.fileharbor.ui.component.AppDialog
import zhiqiu.app.fileharbor.ui.component.DialogPrimaryButton
import zhiqiu.app.fileharbor.ui.component.DialogTextButton
import zhiqiu.app.fileharbor.ui.component.DialogTitle
import zhiqiu.app.fileharbor.ui.m3.Icon
import java.io.File

@Composable
fun ExtractionResultDialog(
    filePath: String,
    onLocate: () -> Unit,
    onDismiss: () -> Unit
) {
    val file = remember(filePath) { File(filePath) }

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.apk_extractor_done_title)) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.close), onClick = onDismiss)
            DialogPrimaryButton(
                label = stringResource(Res.string.apk_extractor_locate),
                onClick = onLocate
            )
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(OinkTheme.colors.successSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = OinkTheme.colors.successText,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(OinkMetrics.Space3))
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = file.name,
                    style = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.text),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                BasicText(
                    text = file.parent ?: filePath,
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
